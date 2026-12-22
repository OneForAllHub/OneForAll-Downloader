package video.ofah.downloader.download

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import video.ofah.downloader.core.fileNameFromTitle
import video.ofah.downloader.core.sanitizeFileName
import video.ofah.downloader.core.uniqueBaseName
import video.ofah.downloader.data.AppContainer
import video.ofah.downloader.model.DirectDownloadRequest
import video.ofah.downloader.model.DownloadListener
import video.ofah.downloader.model.DownloadTask
import video.ofah.downloader.model.NewDownload
import video.ofah.downloader.model.TaskEngine
import video.ofah.downloader.model.TaskStatus
import video.ofah.downloader.platform.newId
import video.ofah.downloader.platform.nowMillis

enum class DownloadEventType { COMPLETED, FAILED }

data class DownloadEvent(
    val type: DownloadEventType,
    val taskId: String,
    val title: String,
    val error: String? = null,
)

/**
 * Queue + lifecycle manager for downloads. Engines do the heavy lifting; the manager handles
 * concurrency limits, persistence, pause / resume / cancel, final file placement and events.
 */
class DownloadManager(private val container: AppContainer) {

    private val scope get() = container.scope
    private val jobs = HashMap<String, Job>()
    private val pumpMutex = Mutex()

    val events = MutableSharedFlow<DownloadEvent>(extraBufferCapacity = 32)

    // ------------------------------------------------------------------ public API

    fun enqueue(req: NewDownload): String {
        val id = newId()
        val now = nowMillis()
        val settings = container.settings.value
        val outputDir = req.outputDir
            ?: if (req.inVault) container.paths.vaultDir else (settings.downloadDir ?: container.paths.defaultDownloadDir)
        container.storage.mkdirs(outputDir)
        container.storage.mkdirs(container.paths.workDir)

        val baseName = sanitizeFileName(fileNameFromTitle(req.title, req.url))
        val tempPath = when (req.engine) {
            TaskEngine.HLS -> "${container.paths.workDir}/hls_$id"
            TaskEngine.YTDLP -> "${container.paths.workDir}/ytdlp_$id"
            TaskEngine.DIRECT -> "${container.paths.workDir}/$id.part"
        }
        val task = DownloadTask(
            id = id,
            url = req.url.trim(),
            pageUrl = req.pageUrl,
            title = req.title.ifBlank { baseName },
            engine = req.engine,
            mediaType = req.mediaType,
            qualityLabel = req.qualityLabel,
            formatSelector = req.formatSelector,
            audioOnly = req.audioOnly,
            audioFormat = req.audioFormat,
            fileName = baseName,
            outputDir = outputDir,
            tempPath = tempPath,
            headers = req.headers,
            ext = req.ext,
            thumbnailUrl = req.thumbnailUrl,
            durationSec = req.durationSec,
            site = req.site,
            status = TaskStatus.QUEUED,
            createdAt = now,
            inVault = req.inVault,
        )
        container.updateTasks { listOf(task) + it }
        container.persistTasks()
        pump()
        return id
    }

    fun pump() {
        scope.launch {
            pumpMutex.withLock {
                val max = container.settings.value.maxConcurrent.coerceIn(1, 6)
                if (container.settings.value.wifiOnly && !container.actions.isOnWifi()) return@withLock
                val snapshot = container.tasks.value
                val running = snapshot.count { it.status == TaskStatus.RUNNING }
                val slots = max - running
                if (slots <= 0) return@withLock
                val next = snapshot.filter { it.status == TaskStatus.QUEUED }.sortedBy { it.createdAt }.take(slots)
                for (t in next) startTask(t)
            }
        }
    }

    fun pause(id: String) {
        val t = currentTask(id) ?: return
        when (t.status) {
            TaskStatus.QUEUED -> updateTask(id) { it.copy(status = TaskStatus.PAUSED) }
            TaskStatus.RUNNING -> {
                updateTask(id) { it.copy(status = TaskStatus.PAUSED, speedBps = 0, etaSeconds = -1, stage = null) }
                container.ytdlp.cancel(id)
                scope.launch { pumpMutex.withLock { jobs[id]?.cancel() } }
            }
            else -> {}
        }
    }

    fun resume(id: String) {
        val t = currentTask(id) ?: return
        if (t.status == TaskStatus.PAUSED || t.status == TaskStatus.FAILED) {
            updateTask(id) {
                it.copy(
                    status = TaskStatus.QUEUED,
                    error = null,
                    progress = 0f,
                    downloadedBytes = 0,
                    totalBytes = 0,
                    speedBps = 0,
                    etaSeconds = -1,
                    stage = null,
                )
            }
            pump()
        }
    }

    fun retry(id: String) = resume(id)

    /** Cancels an active/queued task and removes it from the list. Partial data is deleted. */
    fun cancel(id: String) {
        val t = currentTask(id) ?: return
        container.ytdlp.cancel(id)
        scope.launch { pumpMutex.withLock { jobs[id]?.cancel() } }
        container.updateTasks { list -> list.filterNot { it.id == t.id } }
        container.persistTasks()
        scope.launch {
            delay(900)
            cleanupTemp(t)
        }
        pump()
    }

    /** Removes a finished/failed/paused task record. Partial data is deleted, final files are kept. */
    fun remove(id: String) {
        val t = currentTask(id) ?: return
        if (t.status == TaskStatus.RUNNING) return
        container.updateTasks { list -> list.filterNot { it.id == t.id } }
        container.persistTasks()
        if (t.status != TaskStatus.COMPLETED) cleanupTemp(t)
    }

    fun cleanupTemp(task: DownloadTask) {
        try {
            if (task.engine == TaskEngine.DIRECT) {
                if (task.finalPath != task.tempPath) container.storage.delete(task.tempPath)
            } else {
                if (!task.tempPath.isBlank()) container.storage.delete(task.tempPath)
            }
            if (task.engine == TaskEngine.YTDLP && task.fileName.isNotBlank()) {
                // yt-dlp writes its partial files (.part / .ytdl / .temp) next to the final output.
                val base = task.fileName
                for (f in container.storage.list(task.outputDir)) {
                    if (f.isDirectory) continue
                    val n = f.name
                    if (n.startsWith("$base.") && (n.endsWith(".part") || n.endsWith(".ytdl") || n.endsWith(".temp"))) {
                        container.storage.delete(f.path)
                    }
                }
            }
        } catch (_: Exception) {
        }
    }

    // ------------------------------------------------------------------ internals

    private fun currentTask(id: String): DownloadTask? = container.tasks.value.firstOrNull { it.id == id }

    private fun updateTask(id: String, persist: Boolean = true, transform: (DownloadTask) -> DownloadTask) {
        container.updateTasks { list -> list.map { if (it.id == id) transform(it) else it } }
        if (persist) container.persistTasks()
    }

    private fun startTask(task: DownloadTask) {
        val running = task.copy(
            status = TaskStatus.RUNNING,
            error = null,
            progress = 0f,
            downloadedBytes = 0,
            totalBytes = 0,
            speedBps = 0,
            etaSeconds = -1,
            stage = null,
        )
        updateTask(running.id, persist = false) { running }
        container.persistTasks()
        val job = scope.launch {
            try {
                runTask(running)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                failTask(running.id, e.message ?: e.javaClass.simpleName)
            }
        }
        jobs[running.id] = job
        job.invokeOnCompletion {
            scope.launch {
                pumpMutex.withLock { jobs.remove(running.id) }
                pump()
            }
        }
    }

    private suspend fun runTask(task: DownloadTask) {
        val storage = container.storage
        storage.mkdirs(task.outputDir)
        storage.mkdirs(container.paths.workDir)
        if (task.engine != TaskEngine.DIRECT) storage.mkdirs(task.tempPath)

        // Unique base name against files already in the destination folder and sibling active tasks.
        val activeNames = container.tasks.value
            .filter { it.id != task.id && it.status == TaskStatus.RUNNING && it.outputDir == task.outputDir }
            .map { it.fileName }
        val existing = container.existingBaseNames(task.outputDir) + activeNames
        val uniqueBase = uniqueBaseName(existing, task.fileName)
        val current = task.copy(fileName = uniqueBase)
        if (uniqueBase != task.fileName) {
            updateTask(task.id, persist = true) { it.copy(fileName = uniqueBase) }
        }

        var lastPersist = 0L
        val listener = object : DownloadListener {
            override fun onProgress(downloaded: Long, total: Long, speedBps: Long, etaSeconds: Long) {
                container.updateTasks { list ->
                    list.map { t ->
                        if (t.id == current.id && t.status == TaskStatus.RUNNING) {
                            val tot = if (total > 0) total else t.totalBytes
                            val prog = when {
                                tot > 0 -> (downloaded.toFloat() / tot.toFloat()).coerceIn(0f, 1f)
                                downloaded > 0 -> -1f
                                else -> 0f
                            }
                            t.copy(
                                downloadedBytes = downloaded,
                                totalBytes = tot,
                                progress = prog,
                                speedBps = speedBps,
                                etaSeconds = etaSeconds,
                            )
                        } else t
                    }
                }
                val now = nowMillis()
                if (now - lastPersist > 1500) {
                    lastPersist = now
                    container.persistTasks()
                }
            }

            override fun onStage(stage: String) {
                container.updateTasks { list -> list.map { if (it.id == current.id) it.copy(stage = stage) else it } }
            }
        }

        val produced: String = when (current.engine) {
            TaskEngine.DIRECT -> {
                val req = DirectDownloadRequest(
                    taskId = current.id,
                    url = current.url,
                    tempPath = current.tempPath,
                    workDir = container.paths.workDir,
                    headers = current.headers,
                    isHls = false,
                )
                container.http.download(req, listener)
            }
            TaskEngine.HLS -> {
                val req = DirectDownloadRequest(
                    taskId = current.id,
                    url = current.url,
                    tempPath = current.tempPath,
                    workDir = current.tempPath,
                    headers = current.headers,
                    isHls = true,
                )
                container.http.download(req, listener)
            }
            TaskEngine.YTDLP -> {
                val template = "${current.outputDir}/${current.fileName}.%(ext)s"
                container.ytdlp.download(current.copy(formatSelector = current.formatSelector, headers = current.headers), listener, template)
            }
        }
        completeTask(current, produced)
    }

    private suspend fun completeTask(task: DownloadTask, producedPath: String) {
        val storage = container.storage
        val existingTask = currentTask(task.id)
        if (existingTask == null) {
            // Task was cancelled while finalising.
            storage.delete(producedPath)
            return
        }
        if (existingTask.status == TaskStatus.PAUSED) {
            // Paused right at the end: keep completed result anyway only if produced file exists.
        }

        var produced = producedPath
        var ext = produced.substringAfterLast('/').substringAfterLast('.', "").lowercase()
        var finalPath: String
        var baseName = task.fileName

        when (task.engine) {
            TaskEngine.DIRECT -> {
                // The temp file always ends in ".part", so the real extension comes from the task.
                ext = task.ext?.lowercase()?.takeIf { it.isNotBlank() && it != "part" }
                    ?: video.ofah.downloader.core.UrlUtils.ext(task.url)
                    ?: "bin"
                val unique = uniqueBaseName(container.existingBaseNames(task.outputDir), task.fileName)
                baseName = unique
                finalPath = "${task.outputDir}/$baseName.$ext"
                if (!storage.move(produced, finalPath)) {
                    throw IllegalStateException("Could not save file to destination folder")
                }
            }
            TaskEngine.HLS -> {
                if (ext == "ts") {
                    val remuxed = "${task.tempPath}/remuxed.mp4"
                    val ok = try {
                        container.muxer.remuxToMp4(produced, remuxed)
                    } catch (e: Exception) {
                        false
                    }
                    if (ok && storage.exists(remuxed) && storage.size(remuxed) > 0) {
                        produced = remuxed
                        ext = "mp4"
                    }
                }
                if (ext.isBlank()) ext = "ts"
                val unique = uniqueBaseName(container.existingBaseNames(task.outputDir), task.fileName)
                baseName = unique
                finalPath = "${task.outputDir}/$baseName.$ext"
                if (!storage.move(produced, finalPath)) {
                    throw IllegalStateException("Could not save file to destination folder")
                }
            }
            TaskEngine.YTDLP -> {
                if (!storage.exists(produced)) {
                    // Try to locate the freshest matching output file in the destination folder.
                    val match = storage.list(task.outputDir)
                        .filter {
                            !it.isDirectory && it.name.startsWith("${task.fileName}.") &&
                                !it.name.endsWith(".part") && !it.name.endsWith(".ytdl") && it.size > 0
                        }
                        .maxByOrNull { it.lastModified }
                        ?: throw IllegalStateException("yt-dlp finished but the output file was not found")
                    produced = match.path
                    ext = match.name.substringAfterLast('.', "").lowercase()
                }
                finalPath = produced
                baseName = produced.substringAfterLast('/').substringBeforeLast('.', task.fileName)
                if (ext.isBlank()) ext = if (task.audioOnly) task.audioFormat else "mp4"
            }
        }

        val size = storage.size(finalPath).takeIf { it > 0 } ?: existingTask.downloadedBytes.coerceAtLeast(1)
        val now = nowMillis()
        container.updateTasks { list ->
            list.map {
                if (it.id == task.id) {
                    it.copy(
                        status = TaskStatus.COMPLETED,
                        progress = 1f,
                        downloadedBytes = size,
                        totalBytes = size,
                        speedBps = 0,
                        etaSeconds = 0,
                        stage = null,
                        error = null,
                        finalPath = finalPath,
                        fileName = baseName,
                        ext = ext,
                        completedAt = now,
                    )
                } else it
            }
        }
        container.persistTasks()
        cleanupTemp(task)
        events.tryEmit(DownloadEvent(DownloadEventType.COMPLETED, task.id, task.title))
        if (container.settings.value.syncToGallery && !task.inVault) {
            val done = container.tasks.value.firstOrNull { it.id == task.id }
            if (done != null) {
                scope.launch {
                    try {
                        container.actions.exportToGallery(done)
                    } catch (_: Exception) {
                    }
                }
            }
        }
    }

    private fun failTask(id: String, rawMessage: String) {
        val t = currentTask(id) ?: return
        if (t.status == TaskStatus.PAUSED || t.status == TaskStatus.COMPLETED) return
        val message = rawMessage.trim().ifBlank { "Download failed" }.take(400)
        updateTask(id) {
            it.copy(status = TaskStatus.FAILED, error = message, speedBps = 0, etaSeconds = -1, stage = null)
        }
        events.tryEmit(DownloadEvent(DownloadEventType.FAILED, id, t.title, message))
    }
}
