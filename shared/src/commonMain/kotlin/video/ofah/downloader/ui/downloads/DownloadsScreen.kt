package video.ofah.downloader.ui.downloads

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Feedback
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import video.ofah.downloader.core.Fmt
import video.ofah.downloader.data.AppContainer
import video.ofah.downloader.i18n.Strings
import video.ofah.downloader.model.DownloadTask
import video.ofah.downloader.model.MediaType
import video.ofah.downloader.model.TaskStatus
import video.ofah.downloader.ui.components.EmptyBox
import video.ofah.downloader.ui.components.GlassCard
import video.ofah.downloader.ui.components.GradientButton
import video.ofah.downloader.ui.components.HowToPill
import video.ofah.downloader.ui.components.IconDisc
import video.ofah.downloader.ui.components.InfoDialog
import video.ofah.downloader.ui.components.OfahProgressBar
import video.ofah.downloader.ui.components.Pill
import video.ofah.downloader.ui.components.SoftButton
import video.ofah.downloader.ui.components.ltrIsolate
import video.ofah.downloader.ui.theme.Brand
import video.ofah.downloader.ui.theme.OfahTheme
import video.ofah.downloader.ui.theme.OfahTheme.palette

@Composable
fun DownloadsScreen(
    container: AppContainer,
    strings: Strings,
    onGoBrowser: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenSettings: () -> Unit,
    onShowTutorial: () -> Unit,
) {
    val pal = OfahTheme.palette
    val tasks by container.tasks.collectAsState()
    val settings by container.settings.collectAsState()
    val active = tasks.filter { it.status == TaskStatus.RUNNING || it.status == TaskStatus.QUEUED || it.status == TaskStatus.PAUSED }
    val failed = tasks.filter { it.status == TaskStatus.FAILED }
    val completedCount = tasks.count { it.status == TaskStatus.COMPLETED && !it.inVault }
    var showFeedback by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().background(pal.bg)) {
        // ---- Header: PROGRESS + feedback icon --------------------------------
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                strings.progressTitle,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold, fontSize = 20.sp, letterSpacing = 1.sp),
                color = pal.text,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = { showFeedback = true }) {
                Icon(Icons.Rounded.Feedback, contentDescription = strings.feedbackLabel, tint = pal.textSecondary, modifier = Modifier.size(22.dp))
            }
        }

        Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp)) {
            // ---- Pink stability banner ---------------------------------------
            val waitingWifi = settings.wifiOnly && !container.actions.isOnWifi() && (active.isNotEmpty() || tasks.any { it.status == TaskStatus.QUEUED })
            val bannerShape = RoundedCornerShape(12.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(bannerShape)
                    .background(if (pal.dark) Brand.BannerPink.copy(alpha = 0.14f) else Brand.BannerPink)
                    .clickable(onClick = onOpenSettings)
                    .padding(horizontal = 12.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Info, contentDescription = null, tint = Brand.Red, modifier = Modifier.size(19.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    if (waitingWifi) strings.waitingWifiBanner else strings.improveStability,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontSize = 14.sp),
                    color = if (pal.dark) pal.text else Color(0xFF2A1B19),
                    modifier = Modifier.weight(1f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = if (pal.dark) pal.textSecondary else Color(0xFF3A2A28), modifier = Modifier.size(18.dp))
            }

            if (active.isEmpty() && failed.isEmpty()) {
                // ---- Empty state (orange open box + "No history" + How-to pill) ----
                Column(
                    modifier = Modifier.fillMaxWidth().weight(1f).padding(top = 12.dp, bottom = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Spacer(Modifier.weight(1f))
                    EmptyBox()
                    Spacer(Modifier.height(10.dp))
                    Text(
                        strings.noHistory,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold, fontSize = 18.sp),
                        color = pal.textSecondary,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        strings.noActiveHint,
                        style = MaterialTheme.typography.bodyMedium,
                        color = pal.textMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 26.dp),
                    )
                    Spacer(Modifier.weight(1f))
                    if (completedCount > 0) {
                        SoftButton(
                            text = strings.librarySummary(completedCount),
                            onClick = onOpenLibrary,
                            icon = Icons.Rounded.VideoLibrary,
                            modifier = Modifier.padding(bottom = 10.dp),
                        )
                    }
                    HowToPill(text = strings.howToDownload, onClick = onShowTutorial)
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).padding(top = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (completedCount > 0) {
                        GlassCard(
                            onClick = onOpenLibrary,
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconDisc(Icons.Rounded.VideoLibrary, size = 36.dp, iconSize = 18.dp, brush = Brush.linearGradient(Brand.GradientPrimary))
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(strings.librarySummary(completedCount), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontSize = 14.sp))
                                    Text(strings.openLibrary, style = MaterialTheme.typography.bodySmall, color = pal.textMuted)
                                }
                                Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, Modifier.size(18.dp), tint = pal.textMuted)
                            }
                        }
                    }

                    if (active.isNotEmpty()) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                            Text(
                                strings.activeSection,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontSize = 13.5.sp),
                                color = Brand.Blue,
                                modifier = Modifier.weight(1f),
                            )
                            Text(strings.filesCount(active.size), style = MaterialTheme.typography.labelSmall, color = pal.textMuted)
                        }
                        active.forEach { task ->
                            TaskCard(
                                task = task,
                                strings = strings,
                                onPause = { container.downloads.pause(task.id) },
                                onResume = { container.downloads.resume(task.id) },
                                onRetry = { container.downloads.retry(task.id) },
                                onCancel = { container.downloads.cancel(task.id) },
                                onRemove = { container.downloads.remove(task.id) },
                            )
                        }
                    }

                    if (failed.isNotEmpty()) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                            Text(
                                strings.failedSection,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontSize = 13.5.sp),
                                color = pal.danger,
                                modifier = Modifier.weight(1f),
                            )
                            Text(strings.filesCount(failed.size), style = MaterialTheme.typography.labelSmall, color = pal.textMuted)
                        }
                        failed.forEach { task ->
                            TaskCard(
                                task = task,
                                strings = strings,
                                onPause = { container.downloads.pause(task.id) },
                                onResume = { container.downloads.resume(task.id) },
                                onRetry = { container.downloads.retry(task.id) },
                                onCancel = { container.downloads.cancel(task.id) },
                                onRemove = { container.downloads.remove(task.id) },
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                }
            }
        }
    }

    if (showFeedback) {
        InfoDialog(
            title = strings.feedbackLabel,
            message = strings.feedbackMessage,
            confirmText = strings.ok,
            onDismiss = { showFeedback = false },
            icon = Icons.Rounded.Feedback,
        )
    }
}

private fun mediaIcon(type: MediaType): ImageVector = when (type) {
    MediaType.VIDEO -> Icons.Rounded.Movie
    MediaType.AUDIO -> Icons.Rounded.MusicNote
    MediaType.IMAGE -> Icons.Rounded.Image
    MediaType.DOCUMENT -> Icons.Rounded.Description
    MediaType.OTHER -> Icons.Rounded.InsertDriveFile
}

private fun mediaGradient(type: MediaType): List<Color> = when (type) {
    MediaType.VIDEO -> listOf(Color(0xFF4A8DFF), Color(0xFF067EFF))
    MediaType.AUDIO -> listOf(Color(0xFFFFB020), Color(0xFFFF8A00))
    MediaType.IMAGE -> listOf(Color(0xFF22C1A4), Color(0xFF4DA3FF))
    MediaType.DOCUMENT -> listOf(Color(0xFF64748B), Color(0xFF94A3B8))
    MediaType.OTHER -> listOf(Color(0xFF4A8DFF), Color(0xFF067EFF))
}

@Composable
private fun TaskCard(
    task: DownloadTask,
    strings: Strings,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onRetry: () -> Unit,
    onCancel: () -> Unit,
    onRemove: () -> Unit,
) {
    val pal = OfahTheme.palette
    GlassCard(contentPadding = PaddingValues(14.dp), shape = RoundedCornerShape(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconDisc(
                icon = mediaIcon(task.mediaType),
                size = 42.dp,
                iconSize = 21.dp,
                brush = Brush.linearGradient(mediaGradient(task.mediaType)),
            )
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    task.title.ifBlank { task.fileName },
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontSize = 14.5.sp),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    val (statusColor, statusIcon) = when (task.status) {
                        TaskStatus.RUNNING -> Brand.Blue to null
                        TaskStatus.QUEUED -> pal.textSecondary to null
                        TaskStatus.PAUSED -> Brand.Orange to null
                        TaskStatus.FAILED -> pal.danger to Icons.Rounded.ErrorOutline
                        TaskStatus.COMPLETED -> Brand.Mint to Icons.Rounded.CheckCircle
                    }
                    Pill(strings.statusLabel(task.status), statusColor, icon = statusIcon)
                    task.qualityLabel.takeIf { it.isNotBlank() }?.let { Pill(it, Brand.Blue) }
                    task.site?.takeIf { it.isNotBlank() }?.let {
                        Text(it, style = MaterialTheme.typography.labelSmall, color = pal.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        if (task.status == TaskStatus.RUNNING || task.status == TaskStatus.PAUSED) {
            Spacer(Modifier.height(12.dp))
            OfahProgressBar(
                progress = if (task.status == TaskStatus.PAUSED) task.progress.coerceAtLeast(0f) else task.progress,
                modifier = Modifier.fillMaxWidth(),
                height = 6.dp,
                indeterminate = task.status == TaskStatus.RUNNING && task.progress < 0f,
            )
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                val synthetic = task.totalBytes in 1..1000 && task.downloadedBytes <= 1000
                val left = buildString {
                    if (task.progress >= 0f && task.status == TaskStatus.RUNNING) append(Fmt.percent(task.progress))
                    if (task.downloadedBytes > 0 && !synthetic) {
                        if (isNotEmpty()) append(" • ")
                        append(Fmt.bytes(task.downloadedBytes))
                        if (task.totalBytes > 0) append(" / ${Fmt.bytes(task.totalBytes)}")
                    }
                }.ifBlank { strings.statusLabel(task.status) }
                Text(ltrIsolate(left), style = MaterialTheme.typography.labelMedium, color = pal.textSecondary)
                Spacer(Modifier.weight(1f))
                if (task.status == TaskStatus.RUNNING) {
                    val right = buildString {
                        Fmt.speed(task.speedBps).takeIf { it.isNotBlank() }?.let { append(it) }
                        if (task.etaSeconds >= 0) {
                            if (isNotEmpty()) append(" • ")
                            append("ETA ${Fmt.eta(task.etaSeconds)}")
                        }
                    }
                    if (right.isNotBlank()) {
                        Text(ltrIsolate(right), style = MaterialTheme.typography.labelMedium, color = pal.textMuted, maxLines = 1)
                    }
                }
            }
            task.stage?.takeIf { it.isNotBlank() }?.let { stage ->
                Spacer(Modifier.height(4.dp))
                Text(stageLabel(stage, strings), style = MaterialTheme.typography.labelSmall, color = Brand.Blue)
            }
        }

        if (task.status == TaskStatus.FAILED && !task.error.isNullOrBlank()) {
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.Top) {
                Icon(Icons.Rounded.ErrorOutline, null, Modifier.size(16.dp), tint = pal.danger)
                Spacer(Modifier.width(6.dp))
                Text(task.error!!, style = MaterialTheme.typography.bodySmall, color = pal.danger, maxLines = 3, overflow = TextOverflow.Ellipsis)
            }
        }

        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            when (task.status) {
                TaskStatus.RUNNING -> {
                    SoftButton(text = strings.pause, onClick = onPause, icon = Icons.Rounded.Pause, modifier = Modifier.weight(1f), contentPadding = PaddingValues(vertical = 10.dp))
                    SoftButton(
                        text = strings.cancel,
                        onClick = onCancel,
                        icon = Icons.Rounded.Delete,
                        tint = pal.danger,
                        modifier = Modifier.weight(0.8f),
                        contentPadding = PaddingValues(vertical = 10.dp),
                    )
                }
                TaskStatus.QUEUED, TaskStatus.PAUSED -> {
                    GradientButton(text = strings.resume, onClick = onResume, icon = Icons.Rounded.PlayArrow, modifier = Modifier.weight(1f), contentPadding = PaddingValues(vertical = 10.dp))
                    SoftButton(
                        text = strings.cancel,
                        onClick = onCancel,
                        icon = Icons.Rounded.Delete,
                        tint = pal.danger,
                        modifier = Modifier.weight(0.8f),
                        contentPadding = PaddingValues(vertical = 10.dp),
                    )
                }
                TaskStatus.FAILED -> {
                    GradientButton(text = strings.retry, onClick = onRetry, icon = Icons.Rounded.Refresh, modifier = Modifier.weight(1f), contentPadding = PaddingValues(vertical = 10.dp))
                    SoftButton(
                        text = strings.remove,
                        onClick = onRemove,
                        icon = Icons.Rounded.Delete,
                        tint = pal.danger,
                        modifier = Modifier.weight(0.9f),
                        contentPadding = PaddingValues(vertical = 10.dp),
                    )
                }
                else -> {}
            }
        }
    }
}

fun stageLabel(stage: String, strings: Strings): String {
    return when {
        stage.startsWith("segments:") -> {
            val parts = stage.removePrefix("segments:").split("/")
            val done = parts.getOrNull(0)?.toIntOrNull() ?: 0
            val total = parts.getOrNull(1)?.toIntOrNull() ?: 0
            strings.segmentsStage(done, total)
        }
        stage == "merging" || stage == "merge" -> strings.mergingStage
        stage == "extract" -> strings.extractingAudioStage
        stage == "postprocess" -> strings.postProcessStage
        else -> stage
    }
}
