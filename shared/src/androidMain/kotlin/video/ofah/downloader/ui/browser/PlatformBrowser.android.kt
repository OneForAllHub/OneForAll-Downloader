package video.ofah.downloader.ui.browser

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView

@Composable
actual fun PlatformBrowserContent(controller: BrowserController, modifier: Modifier) {
    val android = controller as? AndroidBrowserController ?: return
    AndroidView(
        factory = { ctx -> android.obtainWebView(ctx) },
        modifier = modifier,
        update = {},
    )
}
