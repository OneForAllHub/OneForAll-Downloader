package video.ofah.downloader.desktop

import androidx.compose.runtime.remember
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import video.ofah.downloader.App
import video.ofah.downloader.platform.createDesktopContainer

fun main() {
    val container = createDesktopContainer()
    application {
        val state = rememberWindowState(width = 1280.dp, height = 840.dp)
        Window(
            onCloseRequest = {
                container.shutdown()
                exitApplication()
            },
            title = "OneForAll Downloader",
            icon = painterResource("icon.png"),
            state = state,
        ) {
            App(container)
        }
    }
}
