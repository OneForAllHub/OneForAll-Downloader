package video.ofah.downloader.android

import android.app.Service
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import video.ofah.downloader.core.Fmt
import video.ofah.downloader.i18n.Strings
import video.ofah.downloader.model.TaskStatus

/** Keeps the process alive while downloads run and mirrors progress in a foreground notification. */
class DownloadService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var lastNotify = 0L

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        Notifications.ensureChannels(this)
        startForeground(
            Notifications.PROGRESS_ID,
            Notifications.progressNotification(this, "OneForAll Downloader", "…", 0, true),
        )
        val app = application as OfahApplication
        scope.launch {
            app.container.tasks.collect { tasks ->
                val active = tasks.filter { it.status == TaskStatus.RUNNING || it.status == TaskStatus.QUEUED }
                if (active.isEmpty()) {
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                    return@collect
                }
                val now = System.currentTimeMillis()
                if (now - lastNotify < 700) return@collect
                lastNotify = now

                val strings = Strings(app.container.settings.value.language)
                val running = active.filter { it.status == TaskStatus.RUNNING }
                val avg = running.map { if (it.progress > 0f) it.progress else 0f }.average().let { if (it.isNaN()) 0.0 else it }
                val indeterminate = running.isEmpty() || running.any { it.progress < 0f }
                val title = if (running.size == 1) {
                    running.first().title.ifBlank { running.first().fileName }
                } else {
                    "${strings.runningStatus} (${active.size})"
                }
                val text = if (running.size == 1) {
                    val t = running.first()
                    buildString {
                        if (t.progress >= 0f) append(Fmt.percent(t.progress)) else append(strings.runningStatus)
                        Fmt.speed(t.speedBps).takeIf { it.isNotBlank() }?.let { append(" • ").append(it) }
                        if (t.etaSeconds >= 0) append(" • ETA ").append(Fmt.eta(t.etaSeconds))
                    }
                } else {
                    strings.filesCount(active.size)
                }
                val notification = Notifications.progressNotification(
                    this@DownloadService,
                    title,
                    text,
                    (avg * 100).toInt(),
                    indeterminate,
                )
                try {
                    NotificationManagerCompat.from(this@DownloadService).notify(Notifications.PROGRESS_ID, notification)
                } catch (_: SecurityException) {
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_NOT_STICKY

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }
}
