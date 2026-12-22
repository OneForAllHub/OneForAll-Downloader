package video.ofah.downloader.download

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import video.ofah.downloader.core.M3u8Parser
import video.ofah.downloader.core.UrlUtils
import video.ofah.downloader.model.ExtractionResult
import video.ofah.downloader.model.FormatOption
import java.util.concurrent.TimeUnit
import kotlin.math.roundToLong

/**
 * Fills in missing format sizes (and the duration when it is unknown) for extraction results
 * where yt-dlp could not report them — typically the generic extractor and HLS pages:
 *  - direct files: a one-byte Range request reveals the exact Content-Length;
 *  - HLS (.m3u8): the media playlist gives the duration and the master playlist / first segment
 *    give a bitrate estimate for the size ("~ 18 MB").
 * Everything is best-effort and time-boxed; failures are silently ignored.
 */
object FormatSizeProbe {

    private data class PlaylistInfo(
        val durationSec: Int,
        val bandwidthKbps: Int?,
        val firstSegmentUrl: String?,
        val firstSegmentDuration: Float,
    )

    suspend fun enrich(
        client: OkHttpClient,
        result: ExtractionResult,
        headers: Map<String, String> = emptyMap(),
        userAgent: String = DESKTOP_BROWSER_UA,
    ): ExtractionResult = withContext(Dispatchers.IO) {
        if (result.isPlaylist || result.formats.isEmpty()) return@withContext result
        val needsProbe = result.formats.any { it.filesize == null && !it.needsConversion && !it.merged && !it.probeUrl.isNullOrBlank() }
        val needsDuration = result.durationSec <= 0 && result.formats.any { it.filesize == null }
        if (!needsProbe && !needsDuration) return@withContext result

        val probeClient = client.newBuilder()
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .callTimeout(10, TimeUnit.SECONDS)
            .build()

        var duration = result.durationSec
        val playlistCache = HashMap<String, PlaylistInfo?>()
        val sizeCache = HashMap<String, Pair<Long, Boolean>?>()
        var probes = 0

        val updated = ArrayList<FormatOption>(result.formats.size)
        for (f in result.formats) {
            var out = f
            val probeUrl = out.probeUrl?.takeIf { UrlUtils.isHttp(it) }
            val wantsSize = out.filesize == null && !out.needsConversion && !out.merged
            if (wantsSize && probeUrl != null && probes < 6) {
                probes++
                if (isHls(probeUrl, out)) {
                    val info = playlistCache.getOrPut(probeUrl) { probePlaylist(probeClient, probeUrl, headers, userAgent) }
                    if (info != null) {
                        if (duration <= 0 && info.durationSec > 0) duration = info.durationSec
                        var size: Long? = null
                        val kbps = info.bandwidthKbps?.toDouble() ?: out.bitrateKbps?.toDouble() ?: 0.0
                        if (kbps > 0 && duration > 0) {
                            size = (kbps * 1000.0 / 8.0 * duration).roundToLong()
                        }
                        if ((size == null || size <= 0) && info.firstSegmentUrl != null && info.firstSegmentDuration > 0f && duration > 0) {
                            val seg = probeSize(probeClient, info.firstSegmentUrl, headers, userAgent)
                            if (seg != null && seg.first > 0) {
                                size = (seg.first * (duration / info.firstSegmentDuration)).roundToLong()
                            }
                        }
                        if (size != null && size > 0) {
                            out = out.copy(
                                filesize = size,
                                filesizeApprox = true,
                                bitrateKbps = out.bitrateKbps ?: info.bandwidthKbps,
                            )
                        }
                    }
                } else {
                    val cached = sizeCache.getOrPut(probeUrl) { probeSize(probeClient, probeUrl, headers, userAgent) }
                    if (cached != null && cached.first > 0) {
                        out = out.copy(filesize = cached.first, filesizeApprox = cached.second)
                    }
                }
            }
            updated += out
        }

        // Once the duration is known, every remaining option (including MP3 / M4A conversions)
        // can get an estimate from its bitrate.
        val finalDuration = duration
        val finalFormats = updated.map { f ->
            when {
                finalDuration <= 0 || f.filesize != null -> f
                f.needsConversion -> f.copy(filesize = conversionEstimate(f, finalDuration), filesizeApprox = true)
                f.bitrateKbps != null && f.bitrateKbps > 0 ->
                    f.copy(filesize = (f.bitrateKbps * 1000.0 / 8.0 * finalDuration).roundToLong().takeIf { it > 0 }, filesizeApprox = true)
                else -> f
            }
        }
        if (finalDuration == result.durationSec && finalFormats == result.formats) result
        else result.copy(durationSec = finalDuration, formats = finalFormats)
    }

    private fun isHls(url: String, format: FormatOption): Boolean {
        val path = url.substringBefore('?').lowercase()
        return path.contains(".m3u8") || format.protocol?.contains("m3u8", ignoreCase = true) == true
    }

    private fun conversionEstimate(f: FormatOption, durationSec: Int): Long? {
        if (durationSec <= 0) return null
        val kbps = if (f.audioFormat == "m4a") 128.0 else 192.0
        return (kbps * 1000.0 / 8.0 * durationSec).roundToLong().takeIf { it > 0 }
    }

    /** Probes the total size of a direct file with `Range: bytes=0-0`. Returns (bytes, approx). */
    private fun probeSize(client: OkHttpClient, url: String, headers: Map<String, String>, userAgent: String): Pair<Long, Boolean>? {
        return try {
            val builder = Request.Builder().url(url).header("Range", "bytes=0-0")
            Http.applyHeaders(builder, headers, userAgent)
            client.newCall(builder.build()).execute().use { resp ->
                val contentRange = resp.header("Content-Range")
                val total = contentRange?.substringAfterLast('/', "")?.trim()?.toLongOrNull()
                when {
                    total != null && total > 0 -> total to false
                    resp.code == 200 -> resp.body.contentLength().takeIf { it > 1 }?.let { it to false }
                    else -> null
                }
            }
        } catch (_: Throwable) {
            null
        }
    }

    /** Reads an HLS master/media playlist and extracts duration, bandwidth and first segment info. */
    private fun probePlaylist(client: OkHttpClient, url: String, headers: Map<String, String>, userAgent: String, depth: Int = 0): PlaylistInfo? {
        if (depth > 2) return null
        val text = try {
            Http.getText(client, url, headers, userAgent, maxBytes = 1_500_000).body
        } catch (_: Throwable) {
            return null
        }
        if (!M3u8Parser.isPlaylist(text)) return null
        if (M3u8Parser.isMaster(text)) {
            val pick = M3u8Parser.parseMaster(text, url).firstOrNull() ?: return null
            val media = probePlaylist(client, pick.url, headers, userAgent, depth + 1) ?: return null
            val bandwidthKbps = media.bandwidthKbps ?: (pick.bandwidth / 1000).takeIf { it > 0 }
            return media.copy(bandwidthKbps = bandwidthKbps)
        }
        val playlist = M3u8Parser.parseMedia(text, url)
        if (playlist.segments.isEmpty()) return null
        val totalDur = playlist.segments.sumOf { it.duration.toDouble() }.toInt()
        val first = playlist.segments.first()
        return PlaylistInfo(
            durationSec = totalDur,
            bandwidthKbps = null,
            firstSegmentUrl = first.uri,
            firstSegmentDuration = first.duration,
        )
    }
}
