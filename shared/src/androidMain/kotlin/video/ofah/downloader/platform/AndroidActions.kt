package video.ofah.downloader.platform

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.withContext
import video.ofah.downloader.core.mimeForExtension
import video.ofah.downloader.model.DownloadTask
import video.ofah.downloader.model.MediaType
import video.ofah.downloader.model.PlatformActions
import java.io.File

class AndroidActions(private val context: Context) : PlatformActions {
    override val isAndroid: Boolean = true
    override val incomingUrls: SharedFlow<String> = AndroidBridge.incomingUrls
    private var networkCallback: ConnectivityManager.NetworkCallback? = null

    override fun openUrl(url: String) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        } catch (_: Exception) {
        }
    }

    override fun playMedia(path: String, title: String, mime: String?) {
        AndroidBridge.playFile?.invoke(path, title, mime)
    }

    override fun revealInFolder(path: String) {
        // Not used on Android.
    }

    override suspend fun exportToGallery(task: DownloadTask): Result<String> = withContext(Dispatchers.IO) {
        try {
            val srcPath = task.finalPath ?: return@withContext Result.failure(IllegalStateException("File not found"))
            val src = File(srcPath)
            if (!src.exists()) return@withContext Result.failure(IllegalStateException("File not found"))
            val resolver = context.contentResolver
            val name = src.name
            val ext = task.ext ?: src.extension
            val mime = mimeForExtension(ext) ?: "application/octet-stream"

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val (collection, relDir) = when (task.mediaType) {
                    MediaType.VIDEO -> MediaStore.Video.Media.EXTERNAL_CONTENT_URI to Environment.DIRECTORY_MOVIES + "/OneForAll Downloader"
                    MediaType.AUDIO -> MediaStore.Audio.Media.EXTERNAL_CONTENT_URI to Environment.DIRECTORY_MUSIC + "/OneForAll Downloader"
                    MediaType.IMAGE -> MediaStore.Images.Media.EXTERNAL_CONTENT_URI to Environment.DIRECTORY_PICTURES + "/OneForAll Downloader"
                    else -> MediaStore.Downloads.EXTERNAL_CONTENT_URI to Environment.DIRECTORY_DOWNLOADS + "/OneForAll Downloader"
                }
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, name)
                    put(MediaStore.MediaColumns.MIME_TYPE, mime)
                    put(MediaStore.MediaColumns.RELATIVE_PATH, relDir)
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }
                val uri = resolver.insert(collection, values) ?: return@withContext Result.failure(IllegalStateException("Could not create file"))
                try {
                    resolver.openOutputStream(uri)?.use { out -> src.inputStream().use { it.copyTo(out) } }
                        ?: throw IllegalStateException("Could not open output stream")
                    values.clear()
                    values.put(MediaStore.MediaColumns.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                } catch (e: Exception) {
                    resolver.delete(uri, null, null)
                    throw e
                }
                val display = relDir.substringAfter('/', relDir) + "/" + name
                Result.success(display)
            } else {
                // Android 8/9: legacy MediaStore insert (requires WRITE_EXTERNAL_STORAGE which is not requested).
                @Suppress("DEPRECATION")
                val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "OneForAll Downloader")
                if (!dir.exists()) dir.mkdirs()
                val dst = File(dir, name)
                src.copyTo(dst, overwrite = true)
                Result.success("Download/OneForAll Downloader/$name")
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override fun chooseDirectory(current: String?): String? = null

    override fun shareText(text: String) {
        try {
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, text)
            }
            val chooser = Intent.createChooser(send, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
        } catch (_: Exception) {
        }
    }

    override fun shareFile(path: String, mime: String?) {
        AndroidBridge.shareFile?.invoke(path, mime)
    }

    override fun copyText(text: String) {
        try {
            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            cm.setPrimaryClip(ClipData.newPlainText("link", text))
        } catch (_: Exception) {
        }
    }

    override fun setBackHandler(handler: (() -> Boolean)?) {
        AndroidBridge.backHandler = handler
    }

    override fun takePendingIncomingUrl(): String? = AndroidBridge.takePendingUrl()

    override fun isOnWifi(): Boolean {
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) || caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
        } catch (_: Exception) {
            true
        }
    }

    override fun setNetworkListener(listener: (() -> Unit)?) {
        try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            networkCallback?.let { cb -> runCatching { cm.unregisterNetworkCallback(cb) } }
            networkCallback = null
            if (listener == null) return
            val cb = object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    listener()
                }

                override fun onLost(network: Network) {
                    listener()
                }

                override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
                    listener()
                }
            }
            networkCallback = cb
            cm.registerDefaultNetworkCallback(cb)
        } catch (_: Exception) {
        }
    }

    override fun setSystemBarsDark(dark: Boolean) {
        AndroidBridge.applySystemBars?.invoke(dark)
    }
}
