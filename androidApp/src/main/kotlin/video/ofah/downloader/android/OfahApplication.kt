package video.ofah.downloader.android

import android.app.Application
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import video.ofah.downloader.data.AppContainer
import video.ofah.downloader.i18n.Strings
import video.ofah.downloader.model.TaskStatus
import video.ofah.downloader.platform.AndroidBridge
import video.ofah.downloader.platform.createAndroidContainer
import java.io.File

class OfahApplication : Application() {

    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        Notifications.ensureChannels(this)
        container = createAndroidContainer(this)

        AndroidBridge.setDownloadServiceActive = { active ->
            try {
                val intent = Intent(this, DownloadService::class.java)
                if (active) {
                    ContextCompat.startForegroundService(this, intent)
                } else {
                    stopService(intent)
                }
            } catch (_: Exception) {
            }
        }

        AndroidBridge.playFile = { path, title, mime ->
            try {
                if (File(path).exists()) {
                    startActivity(
                        Intent(this, PlayerActivity::class.java)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            .putExtra(PlayerActivity.EXTRA_PATH, path)
                            .putExtra(PlayerActivity.EXTRA_TITLE, title)
                            .putExtra(PlayerActivity.EXTRA_MIME, mime),
                    )
                }
            } catch (_: Exception) {
            }
        }

        AndroidBridge.shareFile = { path, mime ->
            try {
                val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", File(path))
                val send = Intent(Intent.ACTION_SEND).apply {
                    type = mime ?: "*/*"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                startActivity(
                    Intent.createChooser(send, null)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION),
                )
            } catch (_: Exception) {
            }
        }

        // Completion / failure notifications (also posted while the app is in the background).
        appScope.launch {
            val previous = HashMap<String, TaskStatus>()
            container.tasks.collect { tasks ->
                val strings = Strings(container.settings.value.language)
                for (t in tasks) {
                    val old = previous[t.id]
                    if (old != t.status) {
                        previous[t.id] = t.status
                        if (old != null && (t.status == TaskStatus.COMPLETED || t.status == TaskStatus.FAILED)) {
                            val title = t.title.ifBlank { t.fileName }
                            val text = if (t.status == TaskStatus.COMPLETED) {
                                "${strings.downloadCompletedToast}: ${t.fileName}"
                            } else {
                                "${strings.downloadFailedToast}: ${t.error.orEmpty()}"
                            }
                            val notification = Notifications.resultNotification(
                                this@OfahApplication,
                                t.id,
                                title,
                                text,
                                t.status == TaskStatus.COMPLETED,
                                t.finalPath,
                            )
                            try {
                                NotificationManagerCompat.from(this@OfahApplication).notify(t.id.hashCode(), notification)
                            } catch (_: SecurityException) {
                            }
                        }
                    }
                }
                val ids = tasks.map { it.id }.toSet()
                previous.keys.retainAll(ids)
            }
        }
    }
}
