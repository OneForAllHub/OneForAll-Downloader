package video.ofah.downloader.tools

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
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

/** Desktop yt-dlp engine: spawns the provisioned yt-dlp binary and parses its output. */
class DesktopYtDlpEngine(
    private val tools: DesktopToolsManager,
    private val scope: CoroutineScope,
    private val proxyProvider: () -> String = { "" },
) : YtDlpEngine {

    override val status: StateFlow<ToolStatus> = tools.status
    private val processes = ConcurrentHashMap<String, Process>()

    init {
        // Never leave yt-dlp / ffmpeg children running after the desktop app closes.
        Runtime.getRuntime().addShutdownHook(Thread {
            for (p in processes.values) {
                try {
                    if (p.isAlive) destroyProcessTree(p, force = true)
                } catch (_: Exception) {
                }
            }
        })
    }

    override suspend fun refreshStatus() = tools.refreshStatus()

    override suspend fun update(): ToolUpdateResult = tools.update()

    private suspend fun ensureReady() {
        if (!tools.status.value.ytDlpAvailable) {
            tools.ensureProvisioned()
        }
        if (!tools.status.value.ytDlpAvailable) {
            throw IOException(tools.status.value.error ?: "yt-dlp is not available")
        }
    }

    override suspend fun extract(url: String, headers: Map<String, String>): ExtractionResult = withContext(Dispatchers.IO) {
        ensureReady()
        val args = YtDlpParser.extractArgs(url, headers, proxyProvider())
        val res = runProcessCapture(listOf(tools.ytDlpPath) + args, timeoutMs = 90_000)
        if (res.timedOut) throw IOException("yt-dlp timed out while extracting this link")
        if (res.exitCode != 0) {
            throw IOException(friendlyError(res.stderr.ifBlank { res.stdout }))
        }
        try {
            YtDlpParser.parseJson(res.stdout, url)
        } catch (e: Exception) {
            throw IOException("Could not parse yt-dlp output: ${e.message}")
        }
    }

    override suspend fun download(task: DownloadTask, listener: DownloadListener, outputTemplate: String): String =
        withContext(Dispatchers.IO) {
            ensureReady()
            val rawArgs = YtDlpParser.downloadArgs(task, outputTemplate, proxyProvider())
            val ffLoc = tools.ffmpegLocation
            val args = if (ffLoc != null && rawArgs.isNotEmpty()) {
                rawArgs.dropLast(1) + listOf("--ffmpeg-location", ffLoc) + rawArgs.last()
            } else rawArgs

            val pb = ProcessBuilder(listOf(tools.ytDlpPath) + args)
            pb.redirectErrorStream(true)
            val process = pb.start()
            processes[task.id] = process
            try {
                try {
                    process.outputStream.close()
                } catch (_: Exception) {
                }
                val tail = ArrayDeque<String>()
                process.inputStream.bufferedReader().use { reader ->
                    while (true) {
                        val line = reader.readLine() ?: break
                        tail.addLast(line)
                        if (tail.size > 40) tail.removeFirst()
                        val parsed = YtDlpParser.parseProgressLine(line) ?: continue
                        when (parsed.stage) {
                            "download", "done" -> {
                                val percent = parsed.percent
                                if (percent != null) {
                                    val totalOut = parsed.total ?: 1000L
                                    val downloadedOut = parsed.downloaded ?: (percent * totalOut).toLong()
                                    listener.onProgress(downloadedOut, totalOut, parsed.speedBps ?: 0L, parsed.etaSec ?: -1L)
                                }
                            }
                            "merge", "extract", "postprocess" -> listener.onStage(parsed.stage)
                            else -> {}
                        }
                    }
                }
                val exit = process.waitFor()
                currentCoroutineContext().ensureActive()
                if (exit != 0) {
                    throw IOException(friendlyError(tail.joinToString("\n")))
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
            } finally {
                processes.remove(task.id)
                destroyProcessTree(process, force = true)
            }
        }

    override fun cancel(taskId: String) {
        val process = processes[taskId] ?: return
        if (!process.isAlive) return
        val descendants = try {
            process.descendants().toList()
        } catch (_: Exception) {
            emptyList()
        }
        destroyProcessTree(process, force = false)
        scope.launch {
            delay(1200)
            for (child in descendants) {
                try {
                    if (child.isAlive) child.destroyForcibly()
                } catch (_: Exception) {
                }
            }
            try {
                if (process.isAlive) process.destroyForcibly()
            } catch (_: Exception) {
            }
        }
    }

    private fun friendlyError(raw: String): String {
        val lines = raw.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val errorLine = lines.lastOrNull { it.startsWith("ERROR:") } ?: lines.lastOrNull() ?: "yt-dlp failed"
        return errorLine.removePrefix("ERROR:").trim().take(300).ifBlank { "yt-dlp failed" }
    }
}
