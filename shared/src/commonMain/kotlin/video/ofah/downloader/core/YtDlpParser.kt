package video.ofah.downloader.core

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.longOrNull
import video.ofah.downloader.model.DownloadTask
import video.ofah.downloader.model.ExtractionResult
import video.ofah.downloader.model.FormatKind
import video.ofah.downloader.model.FormatOption
import video.ofah.downloader.model.PlaylistEntry
import kotlin.math.roundToLong

/** One parsed line of yt-dlp's console output. */
data class YtDlpLine(
    val percent: Float? = null,
    val downloaded: Long? = null,
    val total: Long? = null,
    val speedBps: Long? = null,
    val etaSec: Long? = null,
    val stage: String? = null,
    val message: String? = null,
)

object YtDlpParser {

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    private val VIDEO_EXTS = setOf("mp4", "m4v", "webm", "mov", "mkv", "flv", "3gp", "ts")
    private val AUDIO_EXTS = setOf("m4a", "mp3", "aac", "ogg", "oga", "opus", "wav", "flac")

    // -----------------------------------------------------------------------
    // JSON -> ExtractionResult
    // -----------------------------------------------------------------------

    fun parseJson(jsonText: String, sourceUrl: String = ""): ExtractionResult {
        val text = jsonText.trim()
        val start = text.indexOf('{')
        if (start < 0) throw IllegalArgumentException("yt-dlp did not return JSON")
        val root = json.parseToJsonElement(text.substring(start)).jsonObject
        return parseInfo(root, sourceUrl)
    }

    fun parseInfo(root: JsonObject, sourceUrl: String = ""): ExtractionResult {
        val entries = root.arr("entries")
        val formats = root.arr("formats")
        val isPlaylist = (root.str("_type") == "playlist" || (root.str("_type") == "multi_video")) ||
            (entries != null && entries.isNotEmpty() && formats.isNullOrEmpty())

        val title = root.str("fulltitle") ?: root.str("title") ?: ""
        val uploader = root.str("uploader") ?: root.str("channel") ?: root.str("uploader_id")
        val thumbnail = root.str("thumbnail") ?: root.arr("thumbnails")?.lastOrNull()?.objOrNull()?.str("url")
        val duration = root.int("duration") ?: 0
        val site = root.str("extractor_key") ?: root.str("extractor") ?: root.str("ie_key")
        val webpage = root.str("webpage_url") ?: root.str("original_url") ?: sourceUrl

        if (isPlaylist) {
            val list = (entries ?: JsonArray(emptyList())).mapNotNull { el ->
                val o = el.objOrNull() ?: return@mapNotNull null
                val entryUrl = resolveEntryUrl(o) ?: return@mapNotNull null
                PlaylistEntry(
                    url = entryUrl,
                    title = o.str("title") ?: "video",
                    thumbnailUrl = o.str("thumbnail") ?: o.arr("thumbnails")?.lastOrNull()?.objOrNull()?.str("url"),
                    durationSec = o.int("duration") ?: 0,
                    uploader = o.str("uploader") ?: o.str("channel"),
                )
            }
            return ExtractionResult(
                url = sourceUrl.ifBlank { webpage },
                webpageUrl = webpage,
                title = title.ifBlank { "Playlist" },
                uploader = uploader,
                thumbnail = thumbnail,
                durationSec = duration,
                site = site,
                entries = list,
                isPlaylist = true,
            )
        }

        val options = buildFormats(formats, root, duration)
        val ext = root.str("ext")?.lowercase() ?: options.firstOrNull()?.ext ?: "mp4"
        return ExtractionResult(
            url = sourceUrl.ifBlank { webpage },
            webpageUrl = webpage,
            title = title.ifBlank { "video" },
            uploader = uploader,
            thumbnail = thumbnail,
            durationSec = duration,
            ext = ext,
            site = site,
            formats = options,
            isPlaylist = false,
        )
    }

    private fun resolveEntryUrl(o: JsonObject): String? {
        o.str("webpage_url")?.takeIf { UrlUtils.isHttp(it) }?.let { return it }
        o.str("original_url")?.takeIf { UrlUtils.isHttp(it) }?.let { return it }
        val raw = o.str("url")
        if (raw != null) {
            if (UrlUtils.isHttp(raw)) return raw
            val ie = (o.str("ie_key") ?: o.str("extractor_key") ?: "").lowercase()
            if ("youtube" in ie && raw.length == 11) return "https://www.youtube.com/watch?v=$raw"
        }
        val id = o.str("id")
        val ie = (o.str("ie_key") ?: "").lowercase()
        if (id != null && "youtube" in ie && id.length == 11) return "https://www.youtube.com/watch?v=$id"
        return null
    }

    // -----------------------------------------------------------------------
    // Format mapping
    // -----------------------------------------------------------------------

    private data class RawFormat(
        val id: String,
        val ext: String,
        val width: Int?,
        val height: Int?,
        val fps: Int?,
        val vcodec: String?,
        val acodec: String?,
        val filesize: Long?,
        val approx: Boolean,
        val tbr: Double?,
        val abr: Double?,
        val note: String?,
        val hasVideo: Boolean,
        val hasAudio: Boolean,
        val url: String?,
        val protocol: String?,
    )

    private fun buildFormats(formats: JsonArray?, root: JsonObject, durationSec: Int): List<FormatOption> {
        val raws = ArrayList<RawFormat>()
        val seenIds = HashSet<String>()
        formats?.forEach { el ->
            val o = el.objOrNull() ?: return@forEach
            val id = o.str("format_id") ?: return@forEach
            if (!seenIds.add(id)) return@forEach
            var ext = (o.str("ext") ?: "mp4").lowercase()
            val note = o.str("format_note")
            if (ext == "mhtml" || note?.contains("storyboard", ignoreCase = true) == true || id.startsWith("sb")) {
                return@forEach
            }
            if (ext !in VIDEO_EXTS && ext !in AUDIO_EXTS && ext != "m3u8") return@forEach
            // yt-dlp handles HLS/DASH formats natively and remuxes them; present them as mp4.
            if (ext == "m3u8") ext = "mp4"
            val v = o.str("vcodec")?.takeIf { it != "none" }
            val a = o.str("acodec")?.takeIf { it != "none" }
            var hasVideo = v != null
            var hasAudio = a != null
            if (!hasVideo && !hasAudio) {
                // Some HLS / generic extractors omit codec info entirely.
                if (ext in VIDEO_EXTS) {
                    hasVideo = true
                    hasAudio = true
                } else {
                    hasAudio = true
                }
            }
            val exact = o.long("filesize")?.takeIf { it > 0 }
            val approxSize = o.long("filesize_approx")?.takeIf { it > 0 }
            val (resW, resH) = parseResolution(o.str("resolution"))
            raws += RawFormat(
                id = id,
                ext = ext,
                width = o.int("width")?.takeIf { it in 1..12000 } ?: resW,
                height = o.int("height")?.takeIf { it in 1..6000 } ?: resH,
                fps = o.int("fps")?.takeIf { it in 1..240 },
                vcodec = v,
                acodec = a,
                filesize = exact ?: approxSize,
                approx = exact == null && approxSize != null,
                tbr = o.double("tbr")?.takeIf { it > 0 },
                abr = o.double("abr")?.takeIf { it > 0 },
                note = note,
                hasVideo = hasVideo,
                hasAudio = hasAudio,
                url = o.str("url"),
                protocol = o.str("protocol"),
            )
        }

        val result = ArrayList<FormatOption>()
        val videoFormats = raws.filter { it.hasVideo && it.ext in VIDEO_EXTS }
        val audioOnly = raws.filter { it.hasAudio && !it.hasVideo }
        val sortedAudio = audioOnly.sortedByDescending { audioScore(it) }
        val bestAudio = sortedAudio.firstOrNull()

        // --- Video options: EVERY available video format/quality ------------
        // Sorted best-first (height, fps, codec, bitrate). Video-only streams are paired with
        // the best audio stream so the resulting download always has sound.
        val sortedVideo = videoFormats.sortedWith(
            compareByDescending<RawFormat> { it.height ?: -1 }
                .thenByDescending { it.fps ?: 0 }
                .thenByDescending { videoScore(it) }
                .thenByDescending { it.tbr ?: 0.0 },
        )
        val availableHeights = sortedVideo.mapNotNull { it.height }
        val recommendedHeight = availableHeights.filter { it <= 1080 }.maxOrNull() ?: availableHeights.maxOrNull()
        val recommendedRaw = sortedVideo
            .filter { it.height == recommendedHeight }
            .maxByOrNull { videoScore(it) }

        for (raw in sortedVideo) {
            val videoOnly = !raw.hasAudio
            val selector = if (videoOnly) {
                if (bestAudio != null) "${raw.id}+${bestAudio.id}/${raw.id}" else "${raw.id}+bestaudio/${raw.id}"
            } else {
                raw.id
            }
            var totalSize: Long?
            var approx: Boolean
            if (videoOnly) {
                val ba = bestAudio
                if (raw.filesize != null && ba?.filesize != null) {
                    totalSize = raw.filesize + ba.filesize
                    approx = raw.approx || ba.approx
                } else {
                    totalSize = null
                    approx = true
                }
            } else {
                totalSize = raw.filesize
                approx = raw.approx
            }
            val combinedKbps = (raw.tbr ?: 0.0) + (if (videoOnly) (bestAudio?.tbr ?: 0.0) else 0.0)
            if (totalSize == null) {
                // HLS / generic extractors often report only a bitrate: estimate the size.
                estimateBytes(combinedKbps, durationSec)?.let {
                    totalSize = it
                    approx = true
                }
            }
            result += FormatOption(
                id = "video-${raw.id}",
                kind = FormatKind.VIDEO,
                ext = raw.ext,
                width = raw.width,
                height = raw.height,
                fps = raw.fps,
                vcodec = raw.vcodec,
                acodec = if (videoOnly) (bestAudio?.acodec ?: "audio") else raw.acodec,
                filesize = totalSize,
                filesizeApprox = approx,
                selector = selector,
                protocol = raw.protocol,
                hasAudio = true,
                audioOnly = false,
                note = raw.note,
                isRecommended = raw === recommendedRaw,
                merged = videoOnly,
                bitrateKbps = combinedKbps.toInt().takeIf { it > 0 },
                probeUrl = raw.url,
            )
        }

        // --- Audio options: every distinct audio-only stream ----------------
        sortedAudio.forEachIndexed { index, raw ->
            val isBest = index == 0
            var aSize = raw.filesize
            var aApprox = raw.approx
            if (aSize == null) {
                estimateBytes(raw.abr ?: raw.tbr ?: 0.0, durationSec)?.let {
                    aSize = it
                    aApprox = true
                }
            }
            result += FormatOption(
                id = if (isBest) "audio-original" else "audio-${raw.id}",
                kind = FormatKind.AUDIO,
                ext = raw.ext,
                vcodec = null,
                acodec = raw.acodec,
                filesize = aSize,
                filesizeApprox = aApprox,
                selector = if (isBest) "${raw.id}/bestaudio/best" else raw.id,
                protocol = raw.protocol,
                hasAudio = true,
                audioOnly = true,
                note = raw.note,
                isRecommended = isBest,
                bitrateKbps = (raw.abr ?: raw.tbr)?.toInt()?.takeIf { it > 0 },
                probeUrl = raw.url,
            )
        }
        val hasAnySound = result.isNotEmpty() || bestAudio != null
        if (hasAnySound) {
            val audioSelector = if (bestAudio != null) "${bestAudio.id}/bestaudio/best" else "bestaudio/best"
            result += FormatOption(
                id = "audio-mp3",
                kind = FormatKind.AUDIO,
                ext = "mp3",
                selector = audioSelector,
                hasAudio = true,
                audioOnly = true,
                needsConversion = true,
                audioFormat = "mp3",
                filesize = estimateBytes(192.0, durationSec),
                filesizeApprox = true,
                note = if (durationSec > 0) "≈ ${durationSec / 60 + 1} min" else null,
                probeUrl = bestAudio?.url,
            )
            if (bestAudio?.ext != "m4a" && bestAudio?.ext != "mp3") {
                result += FormatOption(
                    id = "audio-m4a",
                    kind = FormatKind.AUDIO,
                    ext = "m4a",
                    selector = audioSelector,
                    hasAudio = true,
                    audioOnly = true,
                    needsConversion = true,
                    audioFormat = "m4a",
                    filesize = estimateBytes(128.0, durationSec),
                    filesizeApprox = true,
                    note = null,
                    probeUrl = bestAudio?.url,
                )
            }
        }

        // --- Fallback: top-level single format -------------------------------
        if (result.isEmpty()) {
            val topExt = root.str("ext")?.lowercase() ?: "mp4"
            val topUrl = root.str("url")
            if (topUrl != null || formats.isNullOrEmpty()) {
                val isAudio = topExt in AUDIO_EXTS
                val topExact = root.long("filesize")?.takeIf { it > 0 }
                val topApprox = root.long("filesize_approx")?.takeIf { it > 0 }
                var topSize = topExact ?: topApprox
                if (topSize == null) {
                    estimateBytes(root.double("tbr") ?: 0.0, durationSec)?.let { topSize = it }
                }
                result += FormatOption(
                    id = "best",
                    kind = if (isAudio) FormatKind.AUDIO else FormatKind.VIDEO,
                    ext = topExt,
                    width = root.int("width")?.takeIf { it > 0 },
                    height = root.int("height")?.takeIf { it > 0 },
                    vcodec = root.str("vcodec")?.takeIf { it != "none" },
                    acodec = root.str("acodec")?.takeIf { it != "none" },
                    filesize = topSize,
                    filesizeApprox = topExact == null,
                    selector = "best",
                    protocol = root.str("protocol"),
                    hasAudio = true,
                    audioOnly = isAudio,
                    isRecommended = true,
                    note = root.str("format_note") ?: root.str("format"),
                    bitrateKbps = root.double("tbr")?.toInt()?.takeIf { it > 0 },
                    probeUrl = topUrl,
                )
            }
        }
        return result
    }

    /** Approximate byte size from a bitrate in kbit/s multiplied by the duration. */
    private fun estimateBytes(kbps: Double, durationSec: Int): Long? {
        if (kbps <= 0.0 || durationSec <= 0) return null
        return (kbps * 1000.0 / 8.0 * durationSec).toLong().takeIf { it > 0 }
    }

    private fun parseResolution(res: String?): Pair<Int?, Int?> {
        if (res.isNullOrBlank()) return null to null
        val parts = res.lowercase().split('x')
        if (parts.size != 2) return null to null
        val w = parts[0].trim().toIntOrNull()?.takeIf { it in 1..12000 }
        val h = parts[1].trim().toIntOrNull()?.takeIf { it in 1..6000 }
        return w to h
    }

    private fun codecRank(vcodec: String?): Double {
        val v = vcodec?.lowercase() ?: return 1.0
        return when {
            v.startsWith("avc") || "h264" in v -> 4.0
            v.startsWith("hev") || v.startsWith("hvc") || "h265" in v || "hevc" in v -> 3.0
            v.startsWith("vp9") || v.startsWith("vp09") -> 2.0
            v.startsWith("av01") || v.startsWith("av1") -> 1.5
            else -> 1.0
        }
    }

    private fun videoScore(r: RawFormat): Double {
        val extScore = when (r.ext) {
            "mp4", "m4v", "mov" -> 2.0
            "webm" -> 1.0
            else -> 0.5
        }
        return codecRank(r.vcodec) * 10000.0 + extScore * 1000.0 + (r.fps ?: 30) + (r.tbr ?: 0.0) / 100.0
    }

    private fun audioScore(r: RawFormat): Double {
        val extBonus = when (r.ext) {
            "m4a" -> 100.0
            "mp3" -> 70.0
            "opus", "ogg", "oga" -> 30.0
            "webm" -> 10.0
            else -> 0.0
        }
        return (r.abr ?: r.tbr ?: 0.0) * 2.0 + extBonus + if (r.filesize != null) 0.5 else 0.0
    }

    // -----------------------------------------------------------------------
    // Command line arguments (shared by desktop CLI and Android request builder)
    // -----------------------------------------------------------------------

    fun extractArgs(url: String, headers: Map<String, String>, proxy: String = ""): List<String> {
        val args = ArrayList<String>()
        args += "--dump-single-json"
        args += "--flat-playlist"
        args += "--no-warnings"
        args += "--skip-download"
        val clean = url.trim()
        if ("youtube.com/watch" in clean && "v=" in clean && "list=" in clean) args += "--no-playlist"
        if (proxy.isNotBlank()) {
            args += "--proxy"
            args += proxy.trim()
        }
        // Only the Referer is forwarded. Browser cookies and the WebView User-Agent are NOT sent to
        // yt-dlp: raw "Cookie:" headers are deprecated by yt-dlp, and several extractors (e.g.
        // SoundCloud behind DataDome, Instagram) answer with empty/degraded responses when a
        // foreign mobile User-Agent or session cookie is attached to yt-dlp's own requests.
        headerIgnoreCase(headers, "referer")?.let {
            args += "--referer"
            args += it
        }
        args += clean
        return args
    }

    private fun headerIgnoreCase(headers: Map<String, String>, name: String): String? =
        headers.entries.firstOrNull { it.key.equals(name, ignoreCase = true) }?.value?.trim()?.takeIf { it.isNotEmpty() }

    fun downloadArgs(task: DownloadTask, outputTemplate: String, proxy: String = ""): List<String> {
        val args = ArrayList<String>()
        args += "--newline"
        args += "--no-warnings"
        args += "--no-mtime"
        args += "--no-playlist"
        args += "--no-color"
        if (proxy.isNotBlank()) {
            args += "--proxy"
            args += proxy.trim()
        }
        val selector = task.formatSelector?.takeIf { it.isNotBlank() }
            ?: if (task.audioOnly) "bestaudio/best" else "best"
        args += "-f"
        args += selector
        if (task.audioOnly && task.audioFormat.isNotBlank()) {
            args += "-x"
            args += "--audio-format"
            args += task.audioFormat
            args += "--audio-quality"
            args += "0"
        }
        // Same policy as extractArgs: never forward cookies or the mobile WebView User-Agent.
        headerIgnoreCase(task.headers, "referer")?.let {
            args += "--referer"
            args += it
        }
        args += "-o"
        args += outputTemplate
        args += task.url
        return args
    }

    // -----------------------------------------------------------------------
    // Progress line parsing
    // -----------------------------------------------------------------------

    private val PERCENT_RE = Regex("""(\d+(?:\.\d+)?)%""")
    private val TOTAL_RE = Regex("""of\s+~?\s*([\d.]+)\s*([KMGTP]?i?B)""")
    private val SPEED_RE = Regex("""at\s+~?\s*([\d.]+)\s*([KMGTP]?i?B)/s""")
    private val ETA_RE = Regex("""ETA\s+(\d+):(\d+)(?::(\d+))?""")

    fun parseProgressLine(line: String): YtDlpLine? {
        val s = line.trim()
        if (s.isEmpty()) return null
        if (s.startsWith("[download]")) {
            if ("Destination:" in s) return YtDlpLine(stage = "destination", message = s)
            val already = "has already been downloaded" in s
            val percent = PERCENT_RE.find(s)?.groupValues?.get(1)?.toFloatOrNull()?.div(100f)
            val totalM = TOTAL_RE.find(s)
            val total = totalM?.let { parseSize(it.groupValues[1], it.groupValues[2]) }
            val speedM = SPEED_RE.find(s)
            val speed = speedM?.let { parseSize(it.groupValues[1], it.groupValues[2]) }
            val etaM = ETA_RE.find(s)
            val eta = etaM?.let { m ->
                val a = m.groupValues[1].toLongOrNull() ?: 0
                val b = m.groupValues[2].toLongOrNull() ?: 0
                val c = m.groupValues[3].toLongOrNull()
                if (c != null) a * 3600 + b * 60 + c else a * 60 + b
            }
            val downloaded = if (percent != null && total != null) (percent * total).roundToLong() else null
            if (already) {
                return YtDlpLine(percent = 1f, downloaded = total, total = total, speedBps = 0, etaSec = 0, stage = "done", message = s)
            }
            if (percent == null && total == null && speed == null) return null
            return YtDlpLine(
                percent = percent,
                downloaded = downloaded,
                total = total,
                speedBps = speed,
                etaSec = eta,
                stage = "download",
                message = s,
            )
        }
        return when {
            s.startsWith("[Merger]") || s.startsWith("[VideoRemuxer]") || s.startsWith("[VideoConvertor]") ->
                YtDlpLine(stage = "merge", message = s)
            s.startsWith("[ExtractAudio]") -> YtDlpLine(stage = "extract", message = s)
            s.startsWith("[ffmpeg]") || s.startsWith("[Fixup") || s.startsWith("[Metadata]") || s.startsWith("[EmbedThumbnail]") ->
                YtDlpLine(stage = "postprocess", message = s)
            else -> null
        }
    }

    fun parseSize(num: String, unit: String): Long? {
        val value = num.toDoubleOrNull() ?: return null
        val mult: Double = when (unit.lowercase()) {
            "b" -> 1.0
            "kb", "kib" -> 1024.0
            "mb", "mib" -> 1024.0 * 1024.0
            "gb", "gib" -> 1024.0 * 1024.0 * 1024.0
            "tb", "tib" -> 1024.0 * 1024.0 * 1024.0 * 1024.0
            "pb", "pib" -> 1024.0 * 1024.0 * 1024.0 * 1024.0 * 1024.0
            else -> 1.0
        }
        val bytes = (value * mult).roundToLong()
        return bytes.takeIf { it >= 0 }
    }
}

// ---------------------------------------------------------------------------
// Small JSON helpers
// ---------------------------------------------------------------------------

private fun JsonElement?.objOrNull(): JsonObject? = if (this is JsonObject) this else null

private fun JsonObject.prim(key: String): JsonPrimitive? {
    val el = this[key] ?: return null
    if (el is JsonNull) return null
    return el as? JsonPrimitive
}

internal fun JsonObject.str(key: String): String? {
    val c = prim(key)?.contentOrNull ?: return null
    return c.takeIf { it.isNotEmpty() && it != "null" }
}

internal fun JsonObject.long(key: String): Long? = prim(key)?.let { it.longOrNull ?: it.doubleOrNull?.toLong() ?: it.content.toLongOrNull() }

internal fun JsonObject.int(key: String): Int? = long(key)?.toInt()

internal fun JsonObject.double(key: String): Double? = prim(key)?.let { it.doubleOrNull ?: it.content.toDoubleOrNull() }

internal fun JsonObject.bool(key: String): Boolean? = prim(key)?.booleanOrNull

internal fun JsonObject.arr(key: String): JsonArray? = this[key] as? JsonArray
