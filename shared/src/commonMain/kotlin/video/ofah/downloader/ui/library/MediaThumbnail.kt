package video.ofah.downloader.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import video.ofah.downloader.model.DownloadTask
import video.ofah.downloader.model.MediaType

/** Android: real video/image thumbnail. Desktop: branded gradient placeholder. */
@Composable
expect fun MediaThumbnail(task: DownloadTask, modifier: Modifier = Modifier)

@Composable
fun ThumbnailFallback(task: DownloadTask, modifier: Modifier = Modifier) {
    val colors = when (task.mediaType) {
        MediaType.VIDEO -> listOf(Color(0xFF6D3BFF), Color(0xFFDB3A7B))
        MediaType.AUDIO -> listOf(Color(0xFFF59E0B), Color(0xFFDB3A7B))
        MediaType.IMAGE -> listOf(Color(0xFF0EA5A0), Color(0xFF3B82F6))
        MediaType.DOCUMENT -> listOf(Color(0xFF475569), Color(0xFF7C8BA1))
        MediaType.OTHER -> listOf(Color(0xFF6D3BFF), Color(0xFFDB3A7B))
    }
    val icon = when (task.mediaType) {
        MediaType.VIDEO -> Icons.Rounded.Movie
        MediaType.AUDIO -> Icons.Rounded.MusicNote
        MediaType.IMAGE -> Icons.Rounded.PhotoLibrary
        MediaType.DOCUMENT -> Icons.Rounded.Description
        MediaType.OTHER -> Icons.Rounded.InsertDriveFile
    }
    Box(
        modifier = modifier.background(Brush.linearGradient(colors)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(38.dp), tint = Color.White.copy(alpha = 0.92f))
    }
}
