package video.ofah.downloader.ui.library

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import video.ofah.downloader.model.DownloadTask

@Composable
actual fun MediaThumbnail(task: DownloadTask, modifier: Modifier) {
    ThumbnailFallback(task, modifier)
}
