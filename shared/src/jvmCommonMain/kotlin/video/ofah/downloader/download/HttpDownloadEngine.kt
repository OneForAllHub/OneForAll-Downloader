package video.ofah.downloader.download

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import video.ofah.downloader.model.DirectDownloadRequest
import video.ofah.downloader.model.DirectHttpEngine
import video.ofah.downloader.model.DownloadListener
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

/**
 * Native OkHttp downloader used on both Android and desktop.
 *  - Direct files: resumable via HTTP Range, writes to `tempPath`.
 *  - HLS streams: parses the playlist, downloads (and decrypts) segments in parallel and merges them.
 */
class HttpDownloadEngine(
    private val userAgent: String,
    private val client: OkHttpClient = createHttpClient(),
) : DirectHttpEngine {

    override suspend fun download(request: DirectDownloadRequest, listener: DownloadListener): String =
        withContext(Dispatchers.IO) {
            if (request.isHls) {
                HlsDownloader(client, userAgent).download(request, listener)
            } else {
                downloadDirect(request, listener)
            }
        }

    private suspend fun downloadDirect(request: DirectDownloadRequest, listener: DownloadListener): String {
        val temp = File(request.tempPath)
        temp.parentFile?.mkdirs()
        var existing = if (temp.exists()) temp.length() else 0L

        val builder = Request.Builder().url(request.url)
        Http.applyHeaders(builder, request.headers, userAgent)
        if (existing > 0) builder.header("Range", "bytes=$existing-")

        val call = client.newCall(builder.build())
        val job = currentCoroutineContext()[Job]
        val handle = job?.invokeOnCompletion { if (it != null) call.cancel() }
        try {
            val response = try {
                call.execute()
            } catch (e: IOException) {
                currentCoroutineContext().ensureActive()
                throw IOException("Network error: ${e.message ?: e.javaClass.simpleName}")
            }
            response.use { resp ->
                if (resp.code == 416 && existing > 0) {
                    // The partial file already holds the whole resource.
                    listener.onProgress(existing, existing, 0, 0)
                    return temp.absolutePath
                }
                if (!resp.isSuccessful) throw IOException("HTTP ${resp.code}")
                val body = resp.body
                val append = existing > 0 && resp.code == 206
                if (!append) existing = 0L
                val total: Long = if (resp.code == 206) {
                    parseTotalFromContentRange(resp.header("Content-Range"))
                        ?: body.contentLength().takeIf { it > 0 }?.plus(existing)
                        ?: -1L
                } else {
                    body.contentLength().takeIf { it >= 0 } ?: -1L
                }
                FileOutputStream(temp, append).use { out ->
                    val buf = ByteArray(64 * 1024)
                    var downloaded = existing
                    var lastTick = System.currentTimeMillis()
                    var lastBytes = downloaded
                    listener.onProgress(downloaded, total, 0, -1)
                    body.byteStream().use { input ->
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val n = input.read(buf)
                            if (n < 0) break
                            out.write(buf, 0, n)
                            downloaded += n
                            val now = System.currentTimeMillis()
                            val dt = now - lastTick
                            if (dt >= 400) {
                                val speed = ((downloaded - lastBytes) * 1000L / dt).coerceAtLeast(0)
                                val eta = if (total > 0 && speed > 0) ((total - downloaded) / speed).coerceAtLeast(0) else -1
                                listener.onProgress(downloaded, total, speed, eta)
                                lastTick = now
                                lastBytes = downloaded
                            }
                        }
                    }
                    out.flush()
                    val finalTotal = if (total > 0) total else downloaded
                    listener.onProgress(downloaded, finalTotal, 0, 0)
                }
            }
            return temp.absolutePath
        } catch (e: IOException) {
            currentCoroutineContext().ensureActive()
            throw e
        } finally {
            handle?.dispose()
        }
    }

    companion object {
        fun parseTotalFromContentRange(header: String?): Long? {
            if (header == null) return null
            val slash = header.lastIndexOf('/')
            if (slash < 0) return null
            return header.substring(slash + 1).trim().toLongOrNull()
        }
    }
}
