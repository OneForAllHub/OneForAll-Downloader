package video.ofah.downloader.platform

import android.content.Context
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/** Hooks that let the shared module talk to Android-only components living in the app module. */
object AndroidBridge {
    @Volatile
    var appContext: Context? = null

    /** Opens the built-in Media3 player activity. */
    var playFile: ((path: String, title: String, mime: String?) -> Unit)? = null

    /** Shares a file using a FileProvider. */
    var shareFile: ((path: String, mime: String?) -> Unit)? = null

    /** Hardware back button interceptor registered by the Compose UI. */
    var backHandler: (() -> Boolean)? = null

    /** Destroys the WebView when the activity is finishing. */
    var destroyBrowser: (() -> Unit)? = null

    /** MainActivity hook: switches status / navigation bar icon colours. */
    var applySystemBars: ((dark: Boolean) -> Unit)? = null

    /** Starts / stops the foreground download service. */
    var setDownloadServiceActive: ((Boolean) -> Unit)? = null

    @Volatile
    private var pendingUrl: String? = null

    private val _incomingUrls = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val incomingUrls: SharedFlow<String> = _incomingUrls.asSharedFlow()

    fun emitIncomingUrl(url: String) {
        pendingUrl = url
        _incomingUrls.tryEmit(url)
    }

    fun takePendingUrl(): String? {
        val u = pendingUrl
        pendingUrl = null
        return u
    }
}
