package video.ofah.downloader.tools

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import org.apache.commons.compress.compressors.xz.XZCompressorInputStream
import video.ofah.downloader.download.createHttpClient
import video.ofah.downloader.model.ToolStatus
import video.ofah.downloader.model.ToolUpdateResult
import java.io.BufferedInputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.util.zip.ZipInputStream

/**
 * Provisions yt-dlp and FFmpeg on desktop platforms (downloads on first run, keeps them in the
 * app data tools directory, reuses a system FFmpeg if one is already installed).
 */
class DesktopToolsManager(private val toolsDir: String, private val scope: CoroutineScope) {

    private val client: OkHttpClient = createHttpClient()
    // Some CDNs stall HTTP/2 response bodies for plain JVM clients (no DATA frames, no timeout);
    // tool downloads are large one-off files, so plain HTTP/1.1 is the reliable choice here.
    private val downloadClient: OkHttpClient = createHttpClient().newBuilder()
        .protocols(listOf(Protocol.HTTP_1_1))
        .build()
    private val mutex = Mutex()
    private val osName = System.getProperty("os.name").orEmpty().lowercase()
    private val osArch = System.getProperty("os.arch").orEmpty().lowercase()
    private val isWindows = "win" in osName
    private val isMac = "mac" in osName || "darwin" in osName

    private val _status = MutableStateFlow(ToolStatus())
    val status: StateFlow<ToolStatus> = _status.asStateFlow()

    /** Directory passed to yt-dlp's --ffmpeg-location (null means "ffmpeg is on PATH" or missing). */
    @Volatile
    var ffmpegLocation: String? = null
        private set

    /** Absolute path of a usable ffmpeg binary, or null. */
    @Volatile
    var ffmpegBinary: String? = null
        private set

    @Volatile
    private var lastError: String? = null

    val ytDlpPath: String get() = File(toolsDir, if (isWindows) "yt-dlp.exe" else "yt-dlp").absolutePath
    private val ffmpegFileName: String get() = if (isWindows) "ffmpeg.exe" else "ffmpeg"
    private val ffprobeFileName: String get() = if (isWindows) "ffprobe.exe" else "ffprobe"

    private val ytDlpDownloadUrl: String
        get() = when {
            isWindows -> "https://github.com/yt-dlp/yt-dlp/releases/latest/download/yt-dlp.exe"
            isMac -> "https://github.com/yt-dlp/yt-dlp/releases/latest/download/yt-dlp_macos"
            "aarch64" in osArch || "arm64" in osArch -> "https://github.com/yt-dlp/yt-dlp/releases/latest/download/yt-dlp_linux_aarch64"
            else -> "https://github.com/yt-dlp/yt-dlp/releases/latest/download/yt-dlp_linux"
        }

    init {
        File(toolsDir).mkdirs()
    }

    fun launchInitialSetup() {
        scope.launch { ensureProvisioned() }
    }

    suspend fun ensureProvisioned() = withContext(Dispatchers.IO) {
        mutex.withLock { provisionLocked() }
    }

    private fun provisionLocked() {
        val ytFile = File(ytDlpPath)
        var errors = ArrayList<String>()
        if (!ytFile.exists() || ytFile.length() < 100_000) {
            _status.update { it.copy(provisioning = true, progress = 0.01f, error = null) }
            try {
                downloadYtDlp()
            } catch (e: Exception) {
                errors += "yt-dlp: ${e.message ?: e.javaClass.simpleName}"
            }
        }
        detectSystemFfmpeg()
        val bundledFfmpeg = File(toolsDir, ffmpegFileName)
        if (ffmpegBinary == null && (!bundledFfmpeg.exists() || bundledFfmpeg.length() < 100_000)) {
            if (isMac) {
                errors += "FFmpeg: please install it with Homebrew (brew install ffmpeg)"
            } else {
                _status.update { it.copy(provisioning = true, progress = it.progress.coerceAtLeast(0.25f)) }
                try {
                    downloadFfmpeg()
                } catch (e: Exception) {
                    errors += "FFmpeg: ${e.message ?: e.javaClass.simpleName}"
                }
            }
        }
        lastError = errors.takeIf { it.isNotEmpty() }?.joinToString(" | ")
        _status.update { it.copy(provisioning = false, progress = -1f) }
        refreshStatusLocked()
    }

    suspend fun refreshStatus() = withContext(Dispatchers.IO) {
        mutex.withLock { refreshStatusLocked() }
    }

    private fun refreshStatusLocked() {
        val ytFile = File(ytDlpPath)
        var version: String? = null
        if (ytFile.exists() && ytFile.length() > 100_000) {
            val res = runProcessCapture(listOf(ytDlpPath, "--version"), 20_000)
            version = res.stdout.trim().lineSequence().firstOrNull()?.trim()?.takeIf { it.isNotEmpty() && res.exitCode == 0 }
        }
        detectSystemFfmpeg()
        val ytOk = version != null
        _status.update {
            it.copy(
                ytDlpAvailable = ytOk,
                ytDlpVersion = version,
                ffmpegAvailable = ffmpegBinary != null,
                error = when {
                    ytOk && ffmpegBinary != null -> null
                    else -> lastError ?: listOfNotNull(
                        if (!ytOk) "yt-dlp is not available" else null,
                        if (ffmpegBinary == null) "FFmpeg is not available" else null,
                    ).joinToString(" | ")
                },
            )
        }
    }

    suspend fun update(): ToolUpdateResult = withContext(Dispatchers.IO) {
        mutex.withLock {
            _status.update { it.copy(provisioning = true, progress = 0.01f, error = null) }
            try {
                if (!isWindows) {
                    // Remove old binary first so the download cannot fail on a busy executable.
                    File(ytDlpPath).delete()
                } else {
                    File(ytDlpPath).delete()
                }
                downloadYtDlp()
                detectSystemFfmpeg()
                if (ffmpegBinary == null) {
                    try {
                        downloadFfmpeg()
                    } catch (e: Exception) {
                        lastError = "FFmpeg: ${e.message}"
                    }
                }
                lastError = null
                _status.update { it.copy(provisioning = false, progress = -1f) }
                refreshStatusLocked()
                val v = _status.value.ytDlpVersion
                if (v != null) ToolUpdateResult(true, v) else ToolUpdateResult(false, lastError ?: "yt-dlp could not be started")
            } catch (e: Exception) {
                lastError = "yt-dlp: ${e.message ?: e.javaClass.simpleName}"
                _status.update { it.copy(provisioning = false, progress = -1f, error = lastError) }
                refreshStatusLocked()
                ToolUpdateResult(false, lastError ?: "update failed")
            }
        }
    }

    // ------------------------------------------------------------------ system ffmpeg

    private fun detectSystemFfmpeg() {
        val bundled = File(toolsDir, ffmpegFileName)
        if (bundled.exists() && bundled.length() > 100_000) {
            ensureExecutable(bundled)
            ffmpegBinary = bundled.absolutePath
            ffmpegLocation = toolsDir
            return
        }
        if (ffmpegBinary != null && ffmpegLocation == null && ffmpegBinary != "ffmpeg") return
        // Look for a system-wide ffmpeg on PATH.
        val probe = try {
            runProcessCapture(listOf("ffmpeg", "-version"), 8_000)
        } catch (e: Exception) {
            null
        }
        if (probe != null && probe.exitCode == 0 && probe.stdout.contains("ffmpeg version", ignoreCase = true)) {
            ffmpegBinary = "ffmpeg"
            ffmpegLocation = null // yt-dlp finds ffmpeg on PATH by itself
        } else if (bundled.exists()) {
            ffmpegBinary = null
            ffmpegLocation = null
        }
    }

    // ------------------------------------------------------------------ downloads

    private fun downloadYtDlp() {
        File(toolsDir).mkdirs()
        val tmp = File(toolsDir, "yt-dlp.download")
        downloadFile(client, ytDlpDownloadUrl, tmp) { p ->
            _status.update { it.copy(progress = (p * 0.25f).coerceIn(0f, 0.25f)) }
        }
        val dest = File(ytDlpPath)
        if (dest.exists()) dest.delete()
        if (!tmp.renameTo(dest)) {
            tmp.copyTo(dest, overwrite = true)
            tmp.delete()
        }
        ensureExecutable(dest)
    }

    private fun downloadFfmpeg() {
        File(toolsDir).mkdirs()
        if (isWindows) {
            val zip = File(toolsDir, "ffmpeg.zip")
            downloadFile(client, "https://www.gyan.dev/ffmpeg/builds/ffmpeg-release-essentials.zip", zip) { p ->
                _status.update { it.copy(progress = 0.25f + p * 0.7f) }
            }
            try {
                extractFromZip(zip)
            } finally {
                zip.delete()
            }
        } else {
            val archive = File(toolsDir, "ffmpeg.tar.xz")
            downloadFile(client, "https://github.com/BtbN/FFmpeg-Builds/releases/download/latest/ffmpeg-master-latest-linux64-gpl.tar.xz", archive) { p ->
                _status.update { it.copy(progress = 0.25f + p * 0.7f) }
            }
            try {
                extractFromTarXz(archive)
            } finally {
                archive.delete()
            }
        }
        val bin = File(toolsDir, ffmpegFileName)
        if (!bin.exists() || bin.length() < 100_000) throw IOException("FFmpeg extraction failed")
        ensureExecutable(bin)
        ensureExecutable(File(toolsDir, ffprobeFileName))
    }

    private fun extractFromZip(zip: File) {
        var foundFfmpeg = false
        ZipInputStream(BufferedInputStream(FileInputStream(zip))).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                val name = entry.name.replace('\\', '/').lowercase()
                if (!entry.isDirectory && (name.endsWith("/bin/ffmpeg.exe") || name.endsWith("/bin/ffprobe.exe"))) {
                    val outName = if (name.endsWith("ffmpeg.exe")) ffmpegFileName else ffprobeFileName
                    FileOutputStream(File(toolsDir, outName)).use { out -> zis.copyTo(out) }
                    if (outName == ffmpegFileName) foundFfmpeg = true
                }
                entry = zis.nextEntry
            }
        }
        if (!foundFfmpeg) throw IOException("ffmpeg.exe not found in archive")
    }

    private fun extractFromTarXz(archive: File) {
        var foundFfmpeg = false
        XZCompressorInputStream(BufferedInputStream(FileInputStream(archive))).use { xz ->
            TarArchiveInputStream(xz).use { tar ->
                var entry = tar.nextEntry
                while (entry != null) {
                    val name = entry.name
                    if (!entry.isDirectory && (name.endsWith("/bin/ffmpeg") || name.endsWith("/bin/ffprobe"))) {
                        val outName = if (name.endsWith("/bin/ffmpeg")) ffmpegFileName else ffprobeFileName
                        FileOutputStream(File(toolsDir, outName)).use { out -> tar.copyTo(out) }
                        if (outName == ffmpegFileName) foundFfmpeg = true
                    }
                    entry = tar.nextEntry
                }
            }
        }
        if (!foundFfmpeg) throw IOException("ffmpeg not found in archive")
    }

    private fun downloadFile(client: OkHttpClient, url: String, dest: File, onProgress: (Float) -> Unit) {
        val request = Request.Builder().url(url).header("User-Agent", "OneForAll-Downloader/1.0").build()
        downloadClient.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) throw IOException("HTTP ${resp.code} while downloading $url")
            val body = resp.body
            val total = body.contentLength()
            dest.parentFile?.mkdirs()
            body.byteStream().use { input ->
                FileOutputStream(dest).use { out ->
                    val buf = ByteArray(64 * 1024)
                    var done = 0L
                    var last = 0L
                    while (true) {
                        val n = input.read(buf)
                        if (n < 0) break
                        out.write(buf, 0, n)
                        done += n
                        val now = System.currentTimeMillis()
                        if (now - last > 300) {
                            last = now
                            if (total > 0) onProgress(done.toFloat() / total.toFloat())
                        }
                    }
                    if (total > 0 && done < total) {
                        throw IOException("Incomplete download: got $done of $total bytes")
                    }
                }
            }
            if (total > 0) onProgress(1f)
        }
    }

    private fun ensureExecutable(file: File) {
        if (file.exists() && !isWindows) {
            try {
                file.setExecutable(true, false)
            } catch (_: Exception) {
            }
        }
    }
}
