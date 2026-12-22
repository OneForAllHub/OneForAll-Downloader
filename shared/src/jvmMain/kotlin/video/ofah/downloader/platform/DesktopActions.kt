package video.ofah.downloader.platform

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import video.ofah.downloader.model.DownloadTask
import video.ofah.downloader.model.PlatformActions
import java.awt.Desktop
import java.io.File
import java.net.URI
import javax.swing.JFileChooser

class DesktopActions : PlatformActions {
    override val isAndroid: Boolean = false
    override val incomingUrls: SharedFlow<String> = MutableSharedFlow()

    override fun copyText(text: String) {
        try {
            val sel = java.awt.datatransfer.StringSelection(text)
            java.awt.Toolkit.getDefaultToolkit().systemClipboard.setContents(sel, sel)
        } catch (_: Exception) {
        }
    }

    override fun openUrl(url: String) {
        try {
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(URI(url))
            }
        } catch (_: Exception) {
        }
    }

    override fun playMedia(path: String, title: String, mime: String?) {
        try {
            val f = File(path)
            if (!f.exists()) return
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.OPEN)) {
                Desktop.getDesktop().open(f)
            }
        } catch (_: Exception) {
        }
    }

    override fun revealInFolder(path: String) {
        try {
            val f = File(path).absoluteFile
            val os = System.getProperty("os.name").orEmpty().lowercase()
            when {
                "win" in os -> ProcessBuilder("explorer.exe", "/select,${f.absolutePath}").start()
                "mac" in os -> ProcessBuilder("open", "-R", f.absolutePath).start()
                else -> Desktop.getDesktop().open(f.parentFile)
            }
        } catch (_: Exception) {
        }
    }

    override suspend fun exportToGallery(task: DownloadTask): Result<String> =
        Result.failure(UnsupportedOperationException("Export to gallery is only available on Android"))

    override fun chooseDirectory(current: String?): String? {
        return try {
            val start = current?.let { File(it) }?.takeIf { it.isDirectory } ?: File(System.getProperty("user.home"))
            val chooser = JFileChooser(start)
            chooser.fileSelectionMode = JFileChooser.DIRECTORIES_ONLY
            chooser.isAcceptAllFileFilterUsed = false
            chooser.dialogTitle = "OneForAll Downloader — Select folder"
            if (chooser.showOpenDialog(null) == JFileChooser.APPROVE_OPTION) {
                chooser.selectedFile?.absolutePath
            } else null
        } catch (e: Exception) {
            null
        }
    }
}
