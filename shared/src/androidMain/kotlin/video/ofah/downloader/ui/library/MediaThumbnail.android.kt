package video.ofah.downloader.ui.library

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import video.ofah.downloader.model.DownloadTask
import video.ofah.downloader.model.MediaType

@Composable
actual fun MediaThumbnail(task: DownloadTask, modifier: Modifier) {
    val path = task.finalPath
    val bitmap by produceState<ImageBitmap?>(initialValue = null, path) {
        value = if (path.isNullOrBlank()) null else withContext(Dispatchers.IO) {
            try {
                when (task.mediaType) {
                    MediaType.VIDEO -> {
                        val mmr = MediaMetadataRetriever()
                        try {
                            mmr.setDataSource(path)
                            // 1s is often a black fade-in frame; grab ~10% into the video (max 10s).
                            val durationMs = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
                            val atUs = if (durationMs > 0) {
                                (durationMs * 1000L * 10L / 100L).coerceIn(1_000_000L, 10_000_000L)
                            } else 1_000_000L
                            val frame = mmr.getFrameAtTime(atUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                                ?: mmr.frameAtTime
                            frame?.let { bmp ->
                                if (bmp.width <= 0 || bmp.height <= 0) null else {
                                    val w = 420
                                    val h = (w * bmp.height / bmp.width).coerceAtLeast(1)
                                    Bitmap.createScaledBitmap(bmp, w, h, true).asImageBitmap()
                                }
                            }
                        } finally {
                            try {
                                mmr.release()
                            } catch (_: Exception) {
                            }
                        }
                    }
                    MediaType.IMAGE -> {
                        val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
                        BitmapFactory.decodeFile(path, opts)?.asImageBitmap()
                    }
                    else -> null
                }
            } catch (e: Exception) {
                null
            }
        }
    }
    val bmp = bitmap
    if (bmp != null) {
        Image(
            bitmap = bmp,
            contentDescription = null,
            modifier = modifier,
            contentScale = ContentScale.Crop,
        )
    } else {
        ThumbnailFallback(task, modifier)
    }
}
