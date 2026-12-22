package video.ofah.downloader.platform

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import video.ofah.downloader.data.AppContainer
import video.ofah.downloader.download.DESKTOP_BROWSER_UA
import video.ofah.downloader.download.HttpDownloadEngine
import video.ofah.downloader.download.createHttpClient
import video.ofah.downloader.model.AppPaths
import video.ofah.downloader.tools.DesktopMuxer
import video.ofah.downloader.tools.DesktopToolsManager
import video.ofah.downloader.tools.DesktopYtDlpEngine
import java.io.File

fun desktopDataDir(): File {
    val os = System.getProperty("os.name").orEmpty().lowercase()
    val home = File(System.getProperty("user.home"))
    return when {
        "win" in os -> File(System.getenv("APPDATA")?.takeIf { it.isNotBlank() } ?: File(home, "AppData/Roaming").path, "OneForAll Downloader")
        "mac" in os -> File(home, "Library/Application Support/OneForAll Downloader")
        else -> File(System.getenv("XDG_CONFIG_HOME")?.takeIf { it.isNotBlank() } ?: File(home, ".config").path, "oneforall-downloader")
    }
}

fun desktopDefaultDownloadDir(): File {
    val home = File(System.getProperty("user.home"))
    val downloads = File(home, "Downloads").takeIf { it.isDirectory } ?: home
    return File(downloads, "OneForAll Downloader")
}

fun createDesktopContainer(): AppContainer {
    val dataDir = desktopDataDir().apply { mkdirs() }
    val paths = AppPaths(
        dataDir = dataDir.absolutePath,
        workDir = File(dataDir, "work").absolutePath,
        defaultDownloadDir = desktopDefaultDownloadDir().absolutePath,
        vaultDir = File(dataDir, "vault").absolutePath,
        toolsDir = File(dataDir, "tools").absolutePath,
        cacheDir = File(dataDir, "cache").absolutePath,
    )
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val storage = JvmStorage()
    val tools = DesktopToolsManager(paths.toolsDir, scope)
    val actions = DesktopActions()

    lateinit var containerRef: AppContainer
    val ytdlp = DesktopYtDlpEngine(tools, scope) { containerRef.settings.value.proxy }
    val http = HttpDownloadEngine(userAgent = DESKTOP_BROWSER_UA, client = createHttpClient())
    val muxer = DesktopMuxer(tools)

    val browser = DesktopBrowserController(
        ytdlp = ytdlp,
        scope = scope,
        autoExtractEnabled = { containerRef.settings.value.autoExtractOnScan },
    )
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
    tools.launchInitialSetup()
    return container
}
