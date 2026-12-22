package video.ofah.downloader.download

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import video.ofah.downloader.core.M3u8Parser
import video.ofah.downloader.core.UrlUtils
import video.ofah.downloader.model.DirectDownloadRequest
import video.ofah.downloader.model.DownloadListener
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.TreeMap
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * HLS (m3u8) downloader: handles master playlists (picks the best variant), media playlists,
 * AES-128 encrypted segments, fMP4 init maps, byte-range segments and live playlists.
 */
internal class HlsDownloader(
    private val client: OkHttpClient,
    private val userAgent: String,
) {
    suspend fun download(request: DirectDownloadRequest, listener: DownloadListener): String = coroutineScope {
        val workDir = File(request.workDir).apply { mkdirs() }
        val headers = request.headers

        var playlistUrl = request.url
        var text = Http.getText(client, playlistUrl, headers, userAgent).body
        if (M3u8Parser.isMaster(text)) {
            val variants = M3u8Parser.parseMaster(text, playlistUrl)
            val chosen = variants.firstOrNull() ?: throw IOException("Empty HLS master playlist")
            playlistUrl = chosen.url
            text = Http.getText(client, playlistUrl, headers, userAgent).body
        }
        var playlist = M3u8Parser.parseMedia(text, playlistUrl)
        if (playlist.segments.isEmpty()) throw IOException("No segments found in HLS playlist")
        validateEncryption(playlist)

        val known = TreeMap<Int, video.ofah.downloader.core.HlsSegment>()
        val completed = ConcurrentHashMap<Int, File>()
        val bytesDownloaded = AtomicLong(0)
        val lastTick = AtomicLong(System.currentTimeMillis())
        val lastBytes = AtomicLong(0)
        val keyCache = ConcurrentHashMap<String, ByteArray>()
        val initFile = File(workDir, "init.bin")

        fun segFile(seq: Int) = File(workDir, "seg_$seq.bin")

        fun addSegments(p: video.ofah.downloader.core.HlsMediaPlaylist) {
            for (s in p.segments) {
                if (known.putIfAbsent(s.sequence, s) == null) {
                    val f = segFile(s.sequence)
                    if (f.exists() && f.length() > 0) completed[s.sequence] = f
                }
            }
        }
        addSegments(playlist)

        // Seed byte counter with resumed data so speed math stays honest.
        bytesDownloaded.addAndGet(completed.values.sumOf { it.length() })

        val progressJob = launch {
            while (isActive) {
                val done = bytesDownloaded.get()
                val now = System.currentTimeMillis()
                val dt = (now - lastTick.get()).coerceAtLeast(1)
                val speed = ((done - lastBytes.get()) * 1000L / dt).coerceAtLeast(0)
                lastTick.set(now)
                lastBytes.set(done)
                listener.onProgress(done, 0, speed, -1)
                val total = known.size
                if (total > 0) listener.onStage("segments:${completed.size}/$total")
                delay(400)
            }
        }

        suspend fun ensureInit() {
            val mapUri = playlist.mapUri ?: return
            if (initFile.exists() && initFile.length() > 0) return
            val data = Http.getBytes(client, mapUri, headers, userAgent, maxBytes = 32 * 1024 * 1024)
            initFile.writeBytes(data)
            bytesDownloaded.addAndGet(data.size.toLong())
        }

        suspend fun downloadSegment(seg: video.ofah.downloader.core.HlsSegment) {
            currentCoroutineContext().ensureActive()
            val target = segFile(seg.sequence)
            if (target.exists() && target.length() > 0) {
                completed[seg.sequence] = target
                return
            }
            val tmp = File(workDir, "seg_${seg.sequence}.part")
            val range = seg.byteRangeLength?.let { len ->
                val offset = seg.byteRangeOffset ?: 0L
                "bytes=$offset-${offset + len - 1}"
            }
            val key = seg.key
            if (key == null || key.method == "NONE") {
                val builder = Request.Builder().url(seg.uri)
                Http.applyHeaders(builder, headers, userAgent)
                if (range != null) builder.header("Range", range)
                client.newCall(builder.build()).execute().use { resp ->
                    if (!resp.isSuccessful) throw IOException("Segment HTTP ${resp.code}")
                    val input = resp.body.byteStream()
                    FileOutputStream(tmp).use { out ->
                        val buf = ByteArray(32 * 1024)
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val n = input.read(buf)
                            if (n < 0) break
                            out.write(buf, 0, n)
                            bytesDownloaded.addAndGet(n.toLong())
                        }
                    }
                    input.close()
                }
            } else {
                if (key.method != "AES-128") throw IOException("Unsupported HLS encryption: ${key.method}")
                val keyUri = key.uri ?: throw IOException("Missing AES key URI")
                val keyBytes = keyCache.getOrPut(keyUri) {
                    Http.getBytes(client, keyUri, headers, userAgent, maxBytes = 1024)
                }
                val encrypted = Http.getBytes(client, seg.uri, headers, userAgent, maxBytes = 256 * 1024 * 1024, range = range)
                val plain = decryptAes128(encrypted, keyBytes, seg.sequence, key.iv)
                tmp.writeBytes(plain)
                bytesDownloaded.addAndGet(plain.size.toLong())
            }
            if (tmp.length() == 0L) {
                tmp.delete()
                throw IOException("Empty segment ${seg.sequence}")
            }
            if (target.exists()) target.delete()
            if (!tmp.renameTo(target)) {
                target.writeBytes(tmp.readBytes())
                tmp.delete()
            }
            completed[seg.sequence] = target
        }

        var passes = 0
        try {
            while (true) {
                val pending = known.values.filter { !completed.containsKey(it.sequence) && !(segFile(it.sequence).exists() && segFile(it.sequence).length() > 0) }
                for (chunk in pending.chunked(4)) {
                    coroutineScope {
                        chunk.map { seg -> async { downloadSegment(seg) } }.awaitAll()
                    }
                }
                if (playlist.endList) break
                if (++passes > 600) break
                delay(1500)
                val refreshedText = Http.getText(client, playlistUrl, headers, userAgent).body
                val refreshed = M3u8Parser.parseMedia(refreshedText, playlistUrl)
                validateEncryption(refreshed)
                playlist = refreshed
                addSegments(refreshed)
            }
        } finally {
            progressJob.cancel()
        }

        currentCoroutineContext().ensureActive()
        listener.onStage("merging")
        ensureInit()

        val ext = playlist.outputExtension
        val output = File(workDir, "output.$ext")
        val outTmp = File(workDir, "output.$ext.part")
        FileOutputStream(outTmp).use { out ->
            val buf = ByteArray(64 * 1024)
            fun append(file: File) {
                file.inputStream().use { input ->
                    while (true) {
                        val n = input.read(buf)
                        if (n < 0) break
                        out.write(buf, 0, n)
                    }
                }
            }
            if (initFile.exists() && initFile.length() > 0) append(initFile)
            for (seq in known.keys) {
                val file = completed[seq] ?: segFile(seq)
                if (!file.exists() || file.length() == 0L) throw IOException("Missing HLS segment $seq")
                append(file)
            }
        }
        if (output.exists()) output.delete()
        if (!outTmp.renameTo(output)) {
            output.writeBytes(outTmp.readBytes())
            outTmp.delete()
        }
        // Remove intermediate segments to free space.
        known.keys.forEach { segFile(it).delete() }
        initFile.delete()
        listener.onProducedPath(output.absolutePath)
        output.absolutePath
    }

    private fun validateEncryption(playlist: video.ofah.downloader.core.HlsMediaPlaylist) {
        val bad = playlist.segments.firstOrNull { it.key != null && it.key.method != "NONE" && it.key.method != "AES-128" }
        if (bad != null) throw IOException("Unsupported HLS encryption: ${bad.key?.method}")
    }

    companion object {
        fun hexToBytes(hex: String): ByteArray {
            val clean = hex.removePrefix("0x").removePrefix("0X").filter { it.isLetterOrDigit() }
            val padded = if (clean.length % 2 == 1) "0$clean" else clean
            val out = ByteArray(padded.length / 2)
            for (i in out.indices) {
                val hi = Character.digit(padded[i * 2], 16)
                val lo = Character.digit(padded[i * 2 + 1], 16)
                if (hi < 0 || lo < 0) throw IOException("Invalid hex IV")
                out[i] = ((hi shl 4) or lo).toByte()
            }
            return out
        }

        fun decryptAes128(data: ByteArray, key: ByteArray, sequence: Int, ivHex: String?): ByteArray {
            val iv: ByteArray = if (!ivHex.isNullOrBlank()) {
                val raw = hexToBytes(ivHex)
                if (raw.size >= 16) raw.copyOfRange(raw.size - 16, raw.size) else ByteArray(16 - raw.size) + raw
            } else {
                val b = ByteArray(16)
                var s = sequence.toLong()
                for (i in 15 downTo 8) {
                    b[i] = (s and 0xFF).toByte()
                    s = s ushr 8
                }
                b
            }
            val spec = SecretKeySpec(key, "AES")
            val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
            cipher.init(Cipher.DECRYPT_MODE, spec, IvParameterSpec(iv))
            return try {
                cipher.doFinal(data)
            } catch (e: javax.crypto.BadPaddingException) {
                val c2 = Cipher.getInstance("AES/CBC/NoPadding")
                c2.init(Cipher.DECRYPT_MODE, spec, IvParameterSpec(iv))
                c2.doFinal(data)
            }
        }
    }
}
