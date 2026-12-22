package video.ofah.downloader.platform

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import video.ofah.downloader.data.AppContainer
import video.ofah.downloader.download.ANDROID_BROWSER_UA
import video.ofah.downloader.download.HttpDownloadEngine
import video.ofah.downloader.download.createHttpClient
import video.ofah.downloader.model.AppPaths
import video.ofah.downloader.model.Muxer
import video.ofah.downloader.model.TaskStatus
import video.ofah.downloader.tools.AndroidYtDlpEngine
import video.ofah.downloader.ui.browser.AndroidBrowserController
import java.io.File

fun createAndroidContainer(context: Context): AppContainer {
    val app = context.applicationContext
    AndroidBridge.appContext = app
    val filesDir = app.filesDir
    val externalBase = app.getExternalFilesDir(null) ?: filesDir
    val dataDir = File(filesDir, "data").apply { mkdirs() }
    val downloadsDir = File(externalBase, "OneForAll Downloader").apply { mkdirs() }
    val paths = AppPaths(
        dataDir = dataDir.absolutePath,
        workDir = File(app.cacheDir, "work").absolutePath,
        defaultDownloadDir = downloadsDir.absolutePath,
        vaultDir = File(filesDir, "vault").absolutePath,
        toolsDir = File(filesDir, "tools").absolutePath,
        cacheDir = File(app.cacheDir, "thumbs").absolutePath,
    )
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val storage = JvmStorage()
    val client = createHttpClient()
    val http = HttpDownloadEngine(userAgent = ANDROID_BROWSER_UA, client = client)
    lateinit var containerRef: AppContainer
    val ytdlp = AndroidYtDlpEngine(app, scope) { containerRef.settings.value.proxy }
    val muxer = object : Muxer {
        override suspend fun remuxToMp4(input: String, output: String): Boolean = false
    }
    val actions = AndroidActions(app)
    val browser = AndroidBrowserController(app, ytdlp, client, scope)
    val container = AppContainer(
        paths = paths,
        storage = storage,
        http = http,
        ytdlp = ytdlp,
        muxer = muxer,
        actions = actions,
        pinHasher = JvmPinHasher(),
        browser = browser,
        scope = scope,
    )
    containerRef = container

    // Initialise the bundled Python + yt-dlp + FFmpeg in the background.
    ytdlp.launchInit()

    // Keep the foreground service in sync with the download queue.
    scope.launch {
        container.tasks
            .map { list -> list.any { it.status == TaskStatus.RUNNING || it.status == TaskStatus.QUEUED } }
            .distinctUntilChanged()
            .collect { active -> AndroidBridge.setDownloadServiceActive?.invoke(active) }
    }
    AndroidBridge.destroyBrowser = { browser.resetWebView() }
    return container
}
