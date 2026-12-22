package video.ofah.downloader.ui.browser

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** Android: hosts the real WebView. Desktop: shows a light placeholder (results are rendered natively). */
@Composable
expect fun PlatformBrowserContent(controller: BrowserController, modifier: Modifier = Modifier)
