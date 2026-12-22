package video.ofah.downloader.tools

import android.content.Context
import android.util.Log
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import video.ofah.downloader.core.YtDlpParser
import video.ofah.downloader.model.DownloadListener
import video.ofah.downloader.model.DownloadTask
import video.ofah.downloader.model.ExtractionResult
import video.ofah.downloader.model.ToolStatus
import video.ofah.downloader.model.ToolUpdateResult
import video.ofah.downloader.model.YtDlpEngine
import java.io.File
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap

/**
 * yt-dlp on Android via the bundled Python/yt-dlp/FFmpeg (youtubedl-android).
 * The same command-line arguments as the desktop engine are used so behaviour stays identical.
 */
class AndroidYtDlpEngine(
    private val context: Context,
    private val scope: CoroutineScope,
    private val proxyProvider: () -> String = { "" },
) : YtDlpEngine {

    private val initMutex = Mutex()
    @Volatile
    private var initialized = false
    @Volatile
    private var ffmpegReady = false
    @Volatile
    private var initError: String? = null
    @Volatile
    private var autoUpdateAttempted = false

    private val _status = MutableStateFlow(ToolStatus(provisioning = true, message = "init"))
    override val status: StateFlow<ToolStatus> = _status.asStateFlow()

    /** taskId -> yt-dlp process id */
    private val running = ConcurrentHashMap<String, String>()

    fun launchInit() {
        scope.launch { refreshStatus() }
    }

    private suspend fun ensureInit(): Boolean = withContext(Dispatchers.IO) {
        if (initialized) return@withContext true
        initMutex.withLock {
            if (initialized) return@withLock true
            _status.update { it.copy(provisioning = true, error = null) }
            try {
                YoutubeDL.getInstance().init(context)
                // The bundled yt-dlp in youtubedl-android ages quickly (extractors for YouTube etc.
                // break within weeks). Pull the latest release from GitHub once per app process;
                // if that fails (offline, blocked) we simply keep using the bundled version.
                if (!autoUpdateAttempted) {
                    autoUpdateAttempted = true
                    try {
                        YoutubeDL.getInstance().updateYoutubeDL(context)
                    } catch (_: Throwable) {
                    }
                    // Make sure the installed binary actually starts on the bundled Python runtime
                    // (a future yt-dlp release may require a newer Python). If it does not, fall
                    // back to the yt-dlp copy that shipped inside the library.
                    if (!ytDlpRuns()) revertBundledYtDlp()
                }
                try {
                    FFmpeg.getInstance().init(context)
                    ffmpegReady = true
                } catch (e: Exception) {
                    ffmpegReady = false
                }
                initialized = true
                initError = null
            } catch (e: Throwable) {
                initError = e.message ?: e.javaClass.simpleName
                initialized = false
            }
            updateStatusLocked()
            initialized
        }
    }

    /** Runs `yt-dlp --version` to verify the executable works on the bundled Python. */
    private fun ytDlpRuns(): Boolean {
        return try {
            val res = YoutubeDL.getInstance().execute(YoutubeDLRequest(listOf("--version")), null, false)
            res.exitCode == 0 && res.out.isNotBlank()
        } catch (_: Throwable) {
            false
        }
    }

    /** Restores the yt-dlp build that is packaged inside the library resources. */
    private fun revertBundledYtDlp() {
        try {
            val dir = File(context.noBackupFilesDir, "${YoutubeDL.baseName}/${YoutubeDL.ytdlpDirName}")
            if (dir.exists()) dir.deleteRecursively()
            dir.mkdirs()
            YoutubeDL.getInstance().init_ytdlp(context, dir)
        } catch (_: Throwable) {
        }
    }

    private fun updateStatusLocked() {
        val version = if (initialized) {
            try {
                YoutubeDL.getInstance().version(context)?.trim()?.removePrefix("yt-dlp")?.trim()?.takeIf { it.isNotEmpty() }
            } catch (e: Throwable) {
                null
            }
        } else null
        _status.update {
            it.copy(
                provisioning = false,
                progress = -1f,
                ytDlpAvailable = initialized,
                ytDlpVersion = version,
                ffmpegAvailable = ffmpegReady,
                message = null,
                error = if (!initialized) initError ?: "yt-dlp could not be initialised" else null,
            )
        }
    }

    override suspend fun refreshStatus() {
        withContext(Dispatchers.IO) {
            if (!initialized) ensureInit() else initMutex.withLock { updateStatusLocked() }
        }
    }

    override suspend fun update(): ToolUpdateResult = withContext(Dispatchers.IO) {
        if (!ensureInit()) {
            return@withContext ToolUpdateResult(false, initError ?: "yt-dlp is not available")
        }
        initMutex.withLock {
            try {
                _status.update { it.copy(provisioning = true, progress = -1f, error = null) }
                val result = YoutubeDL.getInstance().updateYoutubeDL(context)
                if (!ytDlpRuns()) {
                    revertBundledYtDlp()
                    updateStatusLocked()
                    return@withLock ToolUpdateResult(false, "downloaded yt-dlp is incompatible with the bundled Python; kept the bundled version")
                }
                val msg = when (result) {
                    YoutubeDL.UpdateStatus.DONE -> _status.value.ytDlpVersion ?: "updated"
                    YoutubeDL.UpdateStatus.ALREADY_UP_TO_DATE -> "already up to date"
                    null -> "already up to date"
                }
                ToolUpdateResult(true, msg)
            } catch (e: Throwable) {
                _status.update { it.copy(provisioning = false, error = e.message) }
                ToolUpdateResult(false, e.message ?: e.javaClass.simpleName)
            }
        }
    }

    override suspend fun extract(url: String, headers: Map<String, String>): ExtractionResult = withContext(Dispatchers.IO) {
        if (!ensureInit()) throw IOException(initError ?: "yt-dlp is not available")
        val args = YtDlpParser.extractArgs(url, headers, proxyProvider())
        val request = YoutubeDLRequest(listOf(url)).addCommands(args.dropLast(1))
        try {
            val response = YoutubeDL.getInstance().execute(request, null, false)
            if (response.exitCode != 0) {
                val raw = response.err.ifBlank { response.out }
                Log.w(TAG, "extract failed url=$url args=${debugArgs(args)}\n$raw")
                throw IOException(friendlyError(raw))
            }
            try {
                YtDlpParser.parseJson(response.out, url)
            } catch (e: Exception) {
                Log.w(TAG, "parse failed url=$url: ${e.message}")
                throw IOException("Could not parse yt-dlp output: ${e.message}")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            throw e
        } catch (e: Throwable) {
            Log.w(TAG, "extract threw url=$url", e)
            throw IOException(friendlyError(e.message ?: e.javaClass.simpleName))
        }
    }

    override suspend fun download(task: DownloadTask, listener: DownloadListener, outputTemplate: String): String = withContext(Dispatchers.IO) {
        if (!ensureInit()) throw IOException(initError ?: "yt-dlp is not available")
        val args = YtDlpParser.downloadArgs(task, outputTemplate, proxyProvider())
        val request = YoutubeDLRequest(listOf(task.url)).addCommands(args.dropLast(1))
        val processId = task.id
        running[task.id] = processId
        try {
            val response = YoutubeDL.getInstance().execute(request, processId, false) { progress, eta, line ->
                val parsed = YtDlpParser.parseProgressLine(line ?: "")
                when (parsed?.stage) {
                    "merge", "extract", "postprocess" -> listener.onStage(parsed.stage!!)
                    else -> {
                        val hasPercent = progress > 0f || (line?.contains("%") == true)
                        if (hasPercent) {
                            val pct = (progress / 100f).coerceIn(0f, 1f)
                            val totalOut = parsed?.total ?: 1000L
                            val downloadedOut = parsed?.downloaded ?: (totalOut * pct).toLong()
                            val etaOut = if (eta > 0) eta else (parsed?.etaSec ?: -1L)
                            listener.onProgress(downloadedOut, totalOut, parsed?.speedBps ?: 0L, etaOut)
                        }
                    }
                }
            }
            currentCoroutineContext().ensureActive()
            if (response.exitCode != 0) {
                val raw = response.err.ifBlank { response.out }
                Log.w(TAG, "download failed args=${debugArgs(args)}\n$raw")
                throw IOException(friendlyError(raw))
            }
            val dir = File(outputTemplate.substringBeforeLast('/', "."))
            val templateName = outputTemplate.substringAfterLast('/')
            val prefix = templateName.substringBefore(".%(ext)s", templateName)
            val produced = dir.listFiles()
                ?.filter { f ->
                    f.isFile && f.name.startsWith("$prefix.") && !f.name.endsWith(".part") &&
                        !f.name.endsWith(".ytdl") && !f.name.endsWith(".temp") && f.length() > 0
                }
                ?.maxByOrNull { it.lastModified() }
                ?: throw IOException("yt-dlp finished but no output file was found")
            listener.onProgress(produced.length(), produced.length(), 0, 0)
            produced.absolutePath
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            throw e
        } catch (e: Throwable) {
            throw IOException(friendlyError(e.message ?: e.javaClass.simpleName))
        } finally {
            running.remove(task.id)
        }
    }

    override fun cancel(taskId: String) {
        val processId = running[taskId] ?: return
        try {
            YoutubeDL.getInstance().destroyProcessById(processId)
        } catch (_: Throwable) {
        }
    }

    private fun debugArgs(args: List<String>): String =
        args.joinToString(" ") { if (it.startsWith("Cookie:", ignoreCase = true)) "Cookie:<redacted>" else it }

    private fun friendlyError(raw: String): String {
        val lines = raw.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val errorLine = lines.lastOrNull { it.startsWith("ERROR:") } ?: lines.lastOrNull() ?: "yt-dlp failed"
        return errorLine.removePrefix("ERROR:").trim().take(300).ifBlank { "yt-dlp failed" }
    }

    private companion object {
        const val TAG = "OfahYtDlp"
    }
}
