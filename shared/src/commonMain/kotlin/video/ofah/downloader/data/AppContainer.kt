package video.ofah.downloader.data

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import video.ofah.downloader.core.UrlUtils
import video.ofah.downloader.core.sanitizeFileName
import video.ofah.downloader.core.uniqueBaseName
import video.ofah.downloader.download.DownloadManager
import video.ofah.downloader.model.AppPaths
import video.ofah.downloader.model.AppSettings
import video.ofah.downloader.model.AppStorage
import video.ofah.downloader.model.Bookmark
import video.ofah.downloader.model.DirectHttpEngine
import video.ofah.downloader.model.DownloadTask
import video.ofah.downloader.model.HistoryEntry
import video.ofah.downloader.model.Muxer
import video.ofah.downloader.model.PinHasher
import video.ofah.downloader.model.PlatformActions
import video.ofah.downloader.model.TaskStatus
import video.ofah.downloader.model.YtDlpEngine
import video.ofah.downloader.platform.newId
import video.ofah.downloader.platform.nowMillis
import video.ofah.downloader.ui.browser.BrowserController

/**
 * Application-wide state & services, platform independent.
 * Created once per process (Android Application / desktop main) and passed down to the Compose UI.
 */
class AppContainer(
    val paths: AppPaths,
    val storage: AppStorage,
    val http: DirectHttpEngine,
    val ytdlp: YtDlpEngine,
    val muxer: Muxer,
    val actions: PlatformActions,
    val pinHasher: PinHasher,
    val browser: BrowserController,
    val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
) {
    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
        encodeDefaults = true
    }

    private val settingsFile = "${paths.dataDir}/settings.json"
    private val tasksFile = "${paths.dataDir}/tasks.json"
    private val bookmarksFile = "${paths.dataDir}/bookmarks.json"
    private val historyFile = "${paths.dataDir}/history.json"

    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private val _tasks = MutableStateFlow(loadTasks())
    val tasks: StateFlow<List<DownloadTask>> = _tasks.asStateFlow()

    private val _bookmarks = MutableStateFlow(loadBookmarks())
    val bookmarks: StateFlow<List<Bookmark>> = _bookmarks.asStateFlow()

    private val _history = MutableStateFlow(loadHistory())
    val history: StateFlow<List<HistoryEntry>> = _history.asStateFlow()

    /** One-off user facing messages (already localised by the caller). */
    val messages = MutableSharedFlow<String>(extraBufferCapacity = 32)

    val downloads: DownloadManager = DownloadManager(this)

    init {
        storage.mkdirs(paths.dataDir)
        storage.mkdirs(paths.workDir)
        storage.mkdirs(paths.vaultDir)
        storage.mkdirs(paths.cacheDir)
        storage.mkdirs(paths.defaultDownloadDir)
        browser.setBlockAds(_settings.value.blockAds)
        browser.setVisitListener { url, title -> recordVisit(url, title) }
        actions.setNetworkListener { downloads.pump() }
    }

    // ------------------------------------------------------------------ load / persist

    private fun loadSettings(): AppSettings = try {
        storage.readText(settingsFile)?.let { json.decodeFromString(AppSettings.serializer(), it) } ?: AppSettings()
    } catch (e: Exception) {
        AppSettings()
    }

    private fun loadTasks(): List<DownloadTask> = try {
        val raw = storage.readText(tasksFile)?.let { json.decodeFromString(ListSerializer(DownloadTask.serializer()), it) } ?: emptyList()
        // Tasks that were running when the process died come back paused; partial data is kept for resume.
        raw.map {
            if (it.status == TaskStatus.RUNNING || it.status == TaskStatus.QUEUED) {
                it.copy(status = TaskStatus.PAUSED, speedBps = 0, etaSeconds = -1, stage = null, error = null)
            } else it
        }
    } catch (e: Exception) {
        emptyList()
    }

    private fun loadBookmarks(): List<Bookmark> = try {
        storage.readText(bookmarksFile)?.let { json.decodeFromString(ListSerializer(Bookmark.serializer()), it) } ?: emptyList()
    } catch (e: Exception) {
        emptyList()
    }

    private fun loadHistory(): List<HistoryEntry> = try {
        storage.readText(historyFile)?.let { json.decodeFromString(ListSerializer(HistoryEntry.serializer()), it) } ?: emptyList()
    } catch (e: Exception) {
        emptyList()
    }

    internal fun persistSettings() {
        storage.writeText(settingsFile, json.encodeToString(AppSettings.serializer(), _settings.value))
    }

    internal fun persistTasks() {
        storage.writeText(tasksFile, json.encodeToString(ListSerializer(DownloadTask.serializer()), _tasks.value))
    }

    internal fun persistBookmarks() {
        storage.writeText(bookmarksFile, json.encodeToString(ListSerializer(Bookmark.serializer()), _bookmarks.value))
    }

    internal fun persistHistory() {
        storage.writeText(historyFile, json.encodeToString(ListSerializer(HistoryEntry.serializer()), _history.value))
    }

    // ------------------------------------------------------------------ settings

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        val before = _settings.value
        _settings.update(transform)
        persistSettings()
        val after = _settings.value
        if (before.maxConcurrent != after.maxConcurrent || before.wifiOnly != after.wifiOnly) downloads.pump()
        if (before.blockAds != after.blockAds) browser.setBlockAds(after.blockAds)
        if (before.downloadDir != after.downloadDir) {
            (after.downloadDir ?: paths.defaultDownloadDir).let { storage.mkdirs(it) }
        }
    }

    // ------------------------------------------------------------------ browser history

    fun recordVisit(url: String, title: String) {
        val clean = url.trim()
        if (!clean.startsWith("http://", true) && !clean.startsWith("https://", true)) return
        val existing = _history.value.firstOrNull { it.url == clean }
        val entry = HistoryEntry(
            id = existing?.id ?: newId(),
            url = clean,
            title = title.trim().ifBlank { existing?.title ?: UrlUtils.hostLabel(clean) },
            visitedAt = nowMillis(),
        )
        _history.update { list -> (listOf(entry) + list.filterNot { it.url == clean }).take(200) }
        persistHistory()
    }

    fun clearHistory() {
        _history.value = emptyList()
        persistHistory()
    }

    fun toast(message: String) {
        messages.tryEmit(message)
    }

    // ------------------------------------------------------------------ bookmarks

    fun addBookmark(url: String, title: String) {
        val clean = url.trim()
        if (clean.isEmpty()) return
        if (_bookmarks.value.any { it.url == clean }) return
        val bm = Bookmark(id = newId(), url = clean, title = title.trim().ifBlank { clean }, addedAt = nowMillis())
        _bookmarks.update { listOf(bm) + it }
        persistBookmarks()
    }

    fun removeBookmark(id: String) {
        _bookmarks.update { list -> list.filterNot { it.id == id } }
        persistBookmarks()
    }

    // ------------------------------------------------------------------ vault (PIN protected folder)

    fun isVaultConfigured(): Boolean = _settings.value.vaultPinHash != null && _settings.value.vaultSalt != null

    fun setVaultPin(pin: String) {
        val salt = pinHasher.randomSalt()
        val hash = pinHasher.hash(pin, salt)
        updateSettings { it.copy(vaultPinHash = hash, vaultSalt = salt) }
    }

    fun verifyVaultPin(pin: String): Boolean {
        val s = _settings.value
        val salt = s.vaultSalt ?: return false
        val hash = s.vaultPinHash ?: return false
        val candidate = pinHasher.hash(pin, salt)
        // constant time comparison
        if (candidate.length != hash.length) return false
        var diff = 0
        for (i in candidate.indices) diff = diff or (candidate[i].code xor hash[i].code)
        return diff == 0
    }

    suspend fun moveToVault(taskId: String): Result<Unit> = withContext(Dispatchers.Default) {
        val t = _tasks.value.firstOrNull { it.id == taskId }
            ?: return@withContext Result.failure(IllegalStateException("Task not found"))
        if (t.inVault) return@withContext Result.success(Unit)
        val src = t.finalPath ?: return@withContext Result.failure(IllegalStateException("File not found"))
        if (!storage.exists(src)) return@withContext Result.failure(IllegalStateException("File not found"))
        storage.mkdirs(paths.vaultDir)
        val base = uniqueBaseName(existingBaseNames(paths.vaultDir), t.fileName)
        val ext = src.substringAfterLast('/').substringAfterLast('.', "")
        val dst = if (ext.isNotBlank()) "${paths.vaultDir}/$base.$ext" else "${paths.vaultDir}/$base"
        if (!storage.move(src, dst)) return@withContext Result.failure(IllegalStateException("Could not move file"))
        _tasks.update { list ->
            list.map {
                if (it.id == taskId) it.copy(finalPath = dst, outputDir = paths.vaultDir, inVault = true, fileName = base) else it
            }
        }
        persistTasks()
        Result.success(Unit)
    }

    suspend fun restoreFromVault(taskId: String): Result<Unit> = withContext(Dispatchers.Default) {
        val t = _tasks.value.firstOrNull { it.id == taskId }
            ?: return@withContext Result.failure(IllegalStateException("Task not found"))
        if (!t.inVault) return@withContext Result.success(Unit)
        val src = t.finalPath ?: return@withContext Result.failure(IllegalStateException("File not found"))
        if (!storage.exists(src)) return@withContext Result.failure(IllegalStateException("File not found"))
        val dir = _settings.value.downloadDir ?: paths.defaultDownloadDir
        storage.mkdirs(dir)
        val base = uniqueBaseName(existingBaseNames(dir), t.fileName)
        val ext = src.substringAfterLast('/').substringAfterLast('.', "")
        val dst = if (ext.isNotBlank()) "$dir/$base.$ext" else "$dir/$base"
        if (!storage.move(src, dst)) return@withContext Result.failure(IllegalStateException("Could not move file"))
        _tasks.update { list ->
            list.map {
                if (it.id == taskId) it.copy(finalPath = dst, outputDir = dir, inVault = false, fileName = base) else it
            }
        }
        persistTasks()
        Result.success(Unit)
    }

    // ------------------------------------------------------------------ library management

    suspend fun deleteTask(taskId: String, deleteFile: Boolean = true): Boolean = withContext(Dispatchers.Default) {
        val t = _tasks.value.firstOrNull { it.id == taskId } ?: return@withContext false
        if (t.status == TaskStatus.RUNNING || t.status == TaskStatus.QUEUED || t.status == TaskStatus.PAUSED) {
            downloads.cancel(taskId)
            return@withContext true
        }
        if (deleteFile) {
            t.finalPath?.let { storage.delete(it) }
        }
        _tasks.update { list -> list.filterNot { it.id == taskId } }
        persistTasks()
        downloads.cleanupTemp(t)
        true
    }

    /** Replaces the stored tasks list (used by DownloadManager). */
    internal fun updateTasks(transform: (List<DownloadTask>) -> List<DownloadTask>) {
        _tasks.update(transform)
    }

    internal fun existingBaseNames(dir: String): Set<String> {
        val result = HashSet<String>()
        for (f in storage.list(dir)) {
            if (f.isDirectory) continue
            val name = f.name
            if (name.endsWith(".part") || name.endsWith(".tmp")) continue
            result += name.substringBeforeLast('.', name)
        }
        return result
    }

    fun sanitizeNewBaseName(title: String, fallback: String): String = sanitizeFileName(title.ifBlank { fallback })

    fun shutdown() {
        browser.shutdown()
        scope.cancel()
    }
}
