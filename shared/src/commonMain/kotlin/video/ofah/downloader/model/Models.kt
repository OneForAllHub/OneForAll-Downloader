package video.ofah.downloader.model

import kotlinx.serialization.Serializable

// ---------------------------------------------------------------------------
// Settings
// ---------------------------------------------------------------------------

@Serializable
enum class AppLanguage { FA, EN }

@Serializable
enum class ThemeMode { SYSTEM, DARK, LIGHT }

@Serializable
data class AppSettings(
    val language: AppLanguage = AppLanguage.FA,
    val theme: ThemeMode = ThemeMode.LIGHT,
    val maxConcurrent: Int = 2,
    /** "best" | "1080" | "720" | "480" | "audio" */
    val defaultQuality: String = "best",
    /** null = platform default download folder */
    val downloadDir: String? = null,
    val saveToVaultByDefault: Boolean = false,
    val autoExtractOnScan: Boolean = true,
    val vaultPinHash: String? = null,
    val vaultSalt: String? = null,
    val audioFormat: String = "mp3",
    /** Only start queued downloads while connected to Wi-Fi / Ethernet. */
    val wifiOnly: Boolean = false,
    /** Block known ad networks inside the in-app browser. */
    val blockAds: Boolean = true,
    /** Show recently visited websites on the search page. */
    val recentSites: Boolean = true,
    /** "google" | "bing" | "duckduckgo" */
    val searchEngine: String = "google",
    /** Android: copy finished downloads to the system gallery automatically. */
    val syncToGallery: Boolean = false,
    /** Optional proxy for yt-dlp, e.g. "http://127.0.0.1:8080" or "socks5://127.0.0.1:1080". Empty = direct. */
    val proxy: String = "",
    /** False until the user picks فارسی / English in the first-run language chooser. */
    val languageChosen: Boolean = false,
    /** False until the first-run introduction / "support the project" screen was dismissed. */
    val introSeen: Boolean = false,
)

// ---------------------------------------------------------------------------
// Detected media & extraction
// ---------------------------------------------------------------------------

@Serializable
enum class CandidateKind { VIDEO, AUDIO, HLS, DASH, IMAGE, DOCUMENT, PAGE, OTHER }

@Serializable
enum class CandidateSource { BROWSER, PAGE_SCAN, MANUAL, PLAYLIST_ENTRY }

@Serializable
enum class MediaType { VIDEO, AUDIO, IMAGE, DOCUMENT, OTHER }

@Serializable
data class StreamVariant(
    val url: String,
    val bandwidth: Int = 0,
    val width: Int? = null,
    val height: Int? = null,
    val resolution: String? = null,
    val codecs: String? = null,
    val name: String? = null,
    val isAudio: Boolean = false,
)

@Serializable
data class MediaCandidate(
    val id: String,
    val url: String,
    val title: String = "",
    val kind: CandidateKind = CandidateKind.VIDEO,
    val pageUrl: String? = null,
    val pageTitle: String? = null,
    val ext: String? = null,
    val width: Int? = null,
    val height: Int? = null,
    val durationSec: Int = 0,
    val sizeBytes: Long? = null,
    val source: CandidateSource = CandidateSource.BROWSER,
    val site: String? = null,
    val thumbnailUrl: String? = null,
    val headers: Map<String, String> = emptyMap(),
    val variants: List<StreamVariant> = emptyList(),
    val detectedAt: Long = 0,
    val label: String? = null,
) {
    /** Whether this candidate is something we can download directly (or as HLS). */
    val isDirectlyDownloadable: Boolean
        get() = kind != CandidateKind.PAGE
}

@Serializable
enum class FormatKind { VIDEO, AUDIO }

@Serializable
data class FormatOption(
    val id: String,
    val kind: FormatKind,
    val ext: String = "mp4",
    val width: Int? = null,
    val height: Int? = null,
    val fps: Int? = null,
    val vcodec: String? = null,
    val acodec: String? = null,
    val filesize: Long? = null,
    val filesizeApprox: Boolean = false,
    /** yt-dlp format selector (-f) used to download this exact option */
    val selector: String,
    val protocol: String? = null,
    val hasAudio: Boolean = true,
    val audioOnly: Boolean = false,
    val note: String? = null,
    val isRecommended: Boolean = false,
    val needsConversion: Boolean = false,
    /** True when a video-only stream is merged with a separate audio stream on download. */
    val merged: Boolean = false,
    val audioFormat: String? = null,
    val bitrateKbps: Int? = null,
    /**
     * Direct media URL reported by yt-dlp for this format. Only used to probe missing sizes /
     * durations (see FormatSizeProbe); downloads always go through [selector].
     */
    val probeUrl: String? = null,
)

@Serializable
data class PlaylistEntry(
    val url: String,
    val title: String = "",
    val thumbnailUrl: String? = null,
    val durationSec: Int = 0,
    val uploader: String? = null,
)

@Serializable
data class ExtractionResult(
    val url: String,
    val webpageUrl: String = url,
    val title: String = "",
    val uploader: String? = null,
    val thumbnail: String? = null,
    val durationSec: Int = 0,
    val ext: String = "mp4",
    val site: String? = null,
    val formats: List<FormatOption> = emptyList(),
    val entries: List<PlaylistEntry> = emptyList(),
    val isPlaylist: Boolean = false,
)

// ---------------------------------------------------------------------------
// Downloads
// ---------------------------------------------------------------------------

@Serializable
enum class TaskStatus { QUEUED, RUNNING, PAUSED, COMPLETED, FAILED }

@Serializable
enum class TaskEngine { DIRECT, HLS, YTDLP }

@Serializable
data class DownloadTask(
    val id: String,
    val url: String,
    val pageUrl: String? = null,
    val title: String,
    val engine: TaskEngine,
    val mediaType: MediaType = MediaType.VIDEO,
    val qualityLabel: String = "",
    val formatSelector: String? = null,
    val audioOnly: Boolean = false,
    val audioFormat: String = "mp3",
    /** Sanitized base name WITHOUT extension. */
    val fileName: String,
    val outputDir: String,
    /** Work file for DIRECT downloads, or intermediate directory for HLS / YTDLP. */
    val tempPath: String,
    val finalPath: String? = null,
    val headers: Map<String, String> = emptyMap(),
    val ext: String? = null,
    val thumbnailUrl: String? = null,
    val durationSec: Int = 0,
    val site: String? = null,
    val status: TaskStatus = TaskStatus.QUEUED,
    /** 0f..1f, or -1f when total size is unknown. */
    val progress: Float = 0f,
    val downloadedBytes: Long = 0,
    val totalBytes: Long = 0,
    val speedBps: Long = 0,
    val etaSeconds: Long = -1,
    val stage: String? = null,
    val error: String? = null,
    val createdAt: Long = 0,
    val completedAt: Long? = null,
    val inVault: Boolean = false,
)

@Serializable
data class Bookmark(
    val id: String,
    val url: String,
    val title: String = "",
    val addedAt: Long = 0,
)

@Serializable
data class HistoryEntry(
    val id: String,
    val url: String,
    val title: String = "",
    val visitedAt: Long = 0,
)

// ---------------------------------------------------------------------------
// Platform tool status (yt-dlp / ffmpeg)
// ---------------------------------------------------------------------------

data class ToolStatus(
    val ytDlpAvailable: Boolean = false,
    val ytDlpVersion: String? = null,
    val ffmpegAvailable: Boolean = false,
    val provisioning: Boolean = false,
    val progress: Float = -1f,
    val message: String? = null,
    val error: String? = null,
)

data class ToolUpdateResult(val success: Boolean, val message: String = "")

// ---------------------------------------------------------------------------
// Download engine contracts
// ---------------------------------------------------------------------------

data class DirectDownloadRequest(
    val taskId: String,
    val url: String,
    val tempPath: String,
    val workDir: String,
    val headers: Map<String, String> = emptyMap(),
    val isHls: Boolean = false,
)

interface DownloadListener {
    fun onProgress(downloaded: Long, total: Long, speedBps: Long, etaSeconds: Long)
    fun onStage(stage: String) {}
    fun onProducedPath(path: String) {}
}

interface DirectHttpEngine {
    /**
     * Downloads a direct file or an HLS stream. Blocking IO must run on [kotlinx.coroutines.Dispatchers.IO].
     * For direct files the data is written (resumably) to [DirectDownloadRequest.tempPath].
     * For HLS the merged output is written inside [DirectDownloadRequest.workDir] and its path is
     * reported via [DownloadListener.onProducedPath] (and returned).
     */
    suspend fun download(request: DirectDownloadRequest, listener: DownloadListener): String
}

interface YtDlpEngine {
    val status: kotlinx.coroutines.flow.StateFlow<ToolStatus>
    suspend fun refreshStatus()
    suspend fun update(): ToolUpdateResult
    suspend fun extract(url: String, headers: Map<String, String> = emptyMap()): ExtractionResult
    /**
     * Runs yt-dlp for [task]. The output template (e.g. "/out/Name.%(ext)s") is passed to yt-dlp's -o.
     * Returns the absolute path of the produced media file.
     */
    suspend fun download(task: DownloadTask, listener: DownloadListener, outputTemplate: String): String
    fun cancel(taskId: String)
}

interface Muxer {
    /** Optional remux (e.g. HLS .ts -> .mp4). Returns true if [output] was produced. */
    suspend fun remuxToMp4(input: String, output: String): Boolean
}

interface PlatformActions {
    val isAndroid: Boolean
    /** Links sent to the app from other apps (Android share sheet); never emits on desktop. */
    val incomingUrls: kotlinx.coroutines.flow.SharedFlow<String>
    fun openUrl(url: String)
    fun playMedia(path: String, title: String, mime: String? = null)
    fun revealInFolder(path: String)
    suspend fun exportToGallery(task: DownloadTask): Result<String>
    fun chooseDirectory(current: String?): String?
    fun shareText(text: String) {}
    fun shareFile(path: String, mime: String?) {}
    fun copyText(text: String) {}
    /** Android: lets the UI intercept the hardware back button. */
    fun setBackHandler(handler: (() -> Boolean)?) {}
    /** Returns and clears a link that arrived before the UI started collecting [incomingUrls]. */
    fun takePendingIncomingUrl(): String? = null
    /** True while connected through an unmetered Wi-Fi / Ethernet link (always true on desktop). */
    fun isOnWifi(): Boolean = true
    /** Registers a callback fired when connectivity changes (used to resume Wi-Fi-gated downloads). */
    fun setNetworkListener(listener: (() -> Unit)?) {}
    /** Android: switches status/navigation bar icon colour for the active theme. */
    fun setSystemBarsDark(dark: Boolean) {}
}

interface PinHasher {
    fun randomSalt(): String
    fun hash(pin: String, salt: String): String
}

/** Simple platform-agnostic key/value storage for small JSON documents. */
interface AppStorage {
    fun readText(path: String): String?
    fun writeText(path: String, text: String)
    fun exists(path: String): Boolean
    fun isDirectory(path: String): Boolean
    fun mkdirs(path: String)
    fun delete(path: String): Boolean
    fun move(src: String, dst: String): Boolean
    fun copy(src: String, dst: String): Boolean
    fun list(path: String): List<FileInfo>
    fun size(path: String): Long
}

data class FileInfo(
    val path: String,
    val name: String,
    val isDirectory: Boolean,
    val size: Long,
    val lastModified: Long,
)

data class AppPaths(
    val dataDir: String,
    val workDir: String,
    val defaultDownloadDir: String,
    val vaultDir: String,
    val toolsDir: String,
    val cacheDir: String,
)

data class NewDownload(
    val url: String,
    val title: String,
    val engine: TaskEngine,
    val mediaType: MediaType = MediaType.VIDEO,
    val qualityLabel: String = "",
    val formatSelector: String? = null,
    val audioOnly: Boolean = false,
    val audioFormat: String = "mp3",
    val headers: Map<String, String> = emptyMap(),
    val ext: String? = null,
    val pageUrl: String? = null,
    val thumbnailUrl: String? = null,
    val durationSec: Int = 0,
    val site: String? = null,
    val inVault: Boolean = false,
    val outputDir: String? = null,
)
