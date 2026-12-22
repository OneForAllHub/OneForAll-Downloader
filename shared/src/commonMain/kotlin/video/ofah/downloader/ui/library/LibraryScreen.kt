package video.ofah.downloader.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Feedback
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import video.ofah.downloader.core.Fmt
import video.ofah.downloader.core.mimeForExtension
import video.ofah.downloader.data.AppContainer
import video.ofah.downloader.i18n.Strings
import video.ofah.downloader.model.DownloadTask
import video.ofah.downloader.model.TaskStatus
import video.ofah.downloader.ui.components.ConfirmDialog
import video.ofah.downloader.ui.components.EmptyBox
import video.ofah.downloader.ui.components.HowToPill
import video.ofah.downloader.ui.components.InfoDialog
import video.ofah.downloader.ui.components.OfahBottomSheet
import video.ofah.downloader.ui.components.PinSetupDialog
import video.ofah.downloader.ui.components.PinVerifyDialog
import video.ofah.downloader.ui.components.SoftButton
import video.ofah.downloader.ui.components.ltrIsolate
import video.ofah.downloader.ui.theme.Brand
import video.ofah.downloader.ui.theme.OfahTheme
import video.ofah.downloader.ui.theme.OfahTheme.palette

private enum class SortMode { NEWEST, OLDEST, NAME }

@Composable
fun LibraryScreen(
    container: AppContainer,
    strings: Strings,
    vaultUnlocked: Boolean,
    onVaultUnlockedChange: (Boolean) -> Unit,
    onGoBrowser: () -> Unit,
    onShowTutorial: () -> Unit,
) {
    val pal = OfahTheme.palette
    val scope = rememberCoroutineScope()
    val tasks by container.tasks.collectAsState()
    val isAndroid = container.actions.isAndroid
    val vaultConfigured = container.isVaultConfigured()

    var sortMode by remember { mutableStateOf(SortMode.NEWEST) }
    var sortMenuOpen by remember { mutableStateOf(false) }
    var showVaultSheet by remember { mutableStateOf(false) }
    var showPinSetup by remember { mutableStateOf(false) }
    var showPinVerify by remember { mutableStateOf(false) }
    var pendingVaultMove by remember { mutableStateOf<DownloadTask?>(null) }
    var deleteTarget by remember { mutableStateOf<DownloadTask?>(null) }
    var busyTaskId by remember { mutableStateOf<String?>(null) }
    var showFeedback by remember { mutableStateOf(false) }

    val completed = tasks.filter { it.status == TaskStatus.COMPLETED }
    val libraryItems = when (sortMode) {
        SortMode.NEWEST -> completed.filter { !it.inVault }.sortedByDescending { it.completedAt ?: it.createdAt }
        SortMode.OLDEST -> completed.filter { !it.inVault }.sortedBy { it.completedAt ?: it.createdAt }
        SortMode.NAME -> completed.filter { !it.inVault }.sortedBy { it.title.ifBlank { it.fileName }.lowercase() }
    }
    val vaultItems = completed.filter { it.inVault }.sortedByDescending { it.completedAt ?: it.createdAt }

    fun play(task: DownloadTask) {
        val path = task.finalPath
        if (path.isNullOrBlank() || !container.storage.exists(path)) {
            container.toast(strings.fileMissing)
            return
        }
        container.actions.playMedia(path, task.title.ifBlank { task.fileName }, mimeForExtension(task.ext))
    }

    fun openVault() {
        when {
            !container.isVaultConfigured() -> showPinSetup = true
            !vaultUnlocked -> showPinVerify = true
            else -> showVaultSheet = true
        }
    }

    fun moveToVault(task: DownloadTask) {
        if (container.isVaultConfigured()) {
            scope.launch {
                busyTaskId = task.id
                val res = container.moveToVault(task.id)
                busyTaskId = null
                container.toast(if (res.isSuccess) strings.movedToVault else strings.moveFailed)
            }
        } else {
            pendingVaultMove = task
            showPinSetup = true
        }
    }

    fun restore(task: DownloadTask) {
        scope.launch {
            busyTaskId = task.id
            val res = container.restoreFromVault(task.id)
            busyTaskId = null
            container.toast(if (res.isSuccess) strings.restoredFromVault else strings.moveFailed)
        }
    }

    Box(Modifier.fillMaxSize().background(pal.bg)) {
        Column(Modifier.fillMaxSize()) {
            // ---- Header: FINISHED + vault + sort + feedback -------------------
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 6.dp, top = 10.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    strings.finishedTitle,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold, fontSize = 20.sp, letterSpacing = 1.sp),
                    color = pal.text,
                    modifier = Modifier.weight(1f),
                )
                // Vault button with red notification dot
                Box {
                    IconButton(onClick = { openVault() }) {
                        Icon(
                            if (vaultUnlocked && vaultConfigured) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                            contentDescription = strings.vaultSection,
                            tint = if (vaultUnlocked && vaultConfigured) Brand.Blue else pal.textSecondary,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    if (vaultConfigured && vaultItems.isNotEmpty() && !vaultUnlocked) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 9.dp, end = 9.dp)
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(Brand.Red),
                        )
                    }
                }
                // Sort button
                Box {
                    IconButton(onClick = { sortMenuOpen = true }) {
                        Icon(Icons.Rounded.Sort, contentDescription = strings.sortNewest, tint = pal.textSecondary, modifier = Modifier.size(22.dp))
                    }
                    DropdownMenu(
                        expanded = sortMenuOpen,
                        onDismissRequest = { sortMenuOpen = false },
                        containerColor = pal.surface,
                    ) {
                        listOf(
                            SortMode.NEWEST to strings.sortNewest,
                            SortMode.OLDEST to strings.sortOldest,
                            SortMode.NAME to strings.sortName,
                        ).forEach { (mode, label) ->
                            DropdownMenuItem(
                                text = { Text(label, color = if (sortMode == mode) Brand.Blue else pal.text) },
                                onClick = {
                                    sortMode = mode
                                    sortMenuOpen = false
                                },
                            )
                        }
                    }
                }
                // Feedback button
                IconButton(onClick = { showFeedback = true }) {
                    Icon(Icons.Rounded.Feedback, contentDescription = strings.feedbackLabel, tint = pal.textSecondary, modifier = Modifier.size(22.dp))
                }
            }

            if (libraryItems.isEmpty()) {
                // ---- Empty state -------------------------------------------------
                Column(
                    modifier = Modifier.fillMaxWidth().weight(1f).padding(horizontal = 14.dp).padding(top = 12.dp, bottom = 14.dp),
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
                        strings.emptyLibraryHint,
                        style = MaterialTheme.typography.bodyMedium,
                        color = pal.textMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 26.dp),
                    )
                    Spacer(Modifier.weight(1f))
                    HowToPill(text = strings.howToDownload, onClick = onShowTutorial)
                }
            } else {
                // ---- Finished list ----------------------------------------------
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp)
                        .padding(top = 8.dp, bottom = 16.dp),
                ) {
                    libraryItems.forEach { task ->
                        FinishedRow(
                            task = task,
                            strings = strings,
                            isAndroid = isAndroid,
                            busy = busyTaskId == task.id,
                            onPlay = { play(task) },
                            onMoveToVault = { moveToVault(task) },
                            onRestore = { restore(task) },
                            onExport = {
                                scope.launch {
                                    busyTaskId = task.id
                                    val res = container.actions.exportToGallery(task)
                                    busyTaskId = null
                                    container.toast(res.getOrElse { strings.exportFailed })
                                }
                            },
                            onReveal = { task.finalPath?.let { container.actions.revealInFolder(it) } },
                            onShare = { task.finalPath?.let { container.actions.shareFile(it, mimeForExtension(task.ext)) } },
                            onDelete = { deleteTarget = task },
                        )
                        Box(Modifier.fillMaxWidth().padding(vertical = 2.dp).height(1.dp).background(if (pal.dark) pal.border else Color(0xFFF1F2F6)))
                    }
                }
            }
        }

        // ---- Vault sheet --------------------------------------------------------
        if (showVaultSheet) {
            OfahBottomSheet(onDismiss = { showVaultSheet = false }) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 18.dp, end = 8.dp, top = 4.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = Brand.Blue, modifier = Modifier.size(19.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        strings.vaultSection,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold, fontSize = 18.sp),
                        color = pal.text,
                        modifier = Modifier.weight(1f),
                    )
                    SoftButton(
                        text = strings.lock,
                        onClick = {
                            showVaultSheet = false
                            onVaultUnlockedChange(false)
                        },
                        icon = Icons.Rounded.Lock,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        fontSize = 12.sp,
                    )
                    IconButton(onClick = { showVaultSheet = false }) {
                        Icon(Icons.Rounded.Close, contentDescription = strings.close, tint = pal.textSecondary, modifier = Modifier.size(20.dp))
                    }
                }
                if (vaultItems.isEmpty()) {
                    Column(Modifier.fillMaxWidth().padding(vertical = 30.dp, horizontal = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Rounded.LockOpen, contentDescription = null, modifier = Modifier.size(38.dp), tint = Brand.MutedIcon)
                        Spacer(Modifier.height(10.dp))
                        Text(strings.vaultEmpty, style = MaterialTheme.typography.titleMedium, color = pal.textSecondary)
                        Spacer(Modifier.height(4.dp))
                        Text(strings.vaultEmptyHint, style = MaterialTheme.typography.bodySmall, color = pal.textMuted, textAlign = TextAlign.Center)
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 14.dp)
                            .padding(bottom = 14.dp),
                    ) {
                        vaultItems.forEach { task ->
                            FinishedRow(
                                task = task,
                                strings = strings,
                                isAndroid = isAndroid,
                                busy = busyTaskId == task.id,
                                onPlay = { play(task) },
                                onMoveToVault = { moveToVault(task) },
                                onRestore = { restore(task) },
                                onExport = {
                                    scope.launch {
                                        busyTaskId = task.id
                                        val res = container.actions.exportToGallery(task)
                                        busyTaskId = null
                                        container.toast(res.getOrElse { strings.exportFailed })
                                    }
                                },
                                onReveal = { task.finalPath?.let { container.actions.revealInFolder(it) } },
                                onShare = { task.finalPath?.let { container.actions.shareFile(it, mimeForExtension(task.ext)) } },
                                onDelete = { deleteTarget = task },
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }

    // ---- Dialogs ---------------------------------------------------------------
    deleteTarget?.let { task ->
        ConfirmDialog(
            title = strings.deleteFileTitle,
            message = strings.deleteFileMessage(task.title.ifBlank { task.fileName }),
            confirmText = strings.delete,
            cancelText = strings.cancel,
            danger = true,
            icon = Icons.Rounded.Delete,
            onDismiss = { deleteTarget = null },
            onConfirm = {
                deleteTarget = null
                scope.launch {
                    container.deleteTask(task.id, deleteFile = true)
                }
            },
        )
    }

    if (showPinSetup) {
        PinSetupDialog(
            strings = strings,
            title = strings.pinTitleSetup,
            onDismiss = {
                showPinSetup = false
                pendingVaultMove = null
            },
            onDone = { pin ->
                container.setVaultPin(pin)
                container.toast(strings.pinSetSuccess)
                showPinSetup = false
                onVaultUnlockedChange(true)
                val moving = pendingVaultMove
                pendingVaultMove = null
                if (moving != null) {
                    scope.launch {
                        val res = container.moveToVault(moving.id)
                        container.toast(if (res.isSuccess) strings.movedToVault else strings.moveFailed)
                    }
                } else {
                    showVaultSheet = true
                }
            },
        )
    }

    if (showPinVerify) {
        PinVerifyDialog(
            strings = strings,
            title = strings.pinTitleUnlock,
            verify = { container.verifyVaultPin(it) },
            onSuccess = {
                showPinVerify = false
                onVaultUnlockedChange(true)
                showVaultSheet = true
            },
            onDismiss = { showPinVerify = false },
        )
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

@Composable
private fun FinishedRow(
    task: DownloadTask,
    strings: Strings,
    isAndroid: Boolean,
    busy: Boolean,
    onPlay: () -> Unit,
    onMoveToVault: () -> Unit,
    onRestore: () -> Unit,
    onExport: () -> Unit,
    onReveal: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
) {
    val pal = OfahTheme.palette
    var menuOpen by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Thumbnail + play overlay
        Box(
            modifier = Modifier
                .size(width = 92.dp, height = 60.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(pal.surfaceSunken)
                .clickable(onClick = onPlay),
            contentAlignment = Alignment.Center,
        ) {
            MediaThumbnail(task, Modifier.fillMaxSize())
            Box(
                modifier = Modifier.size(28.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.45f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = strings.play, tint = Color.White, modifier = Modifier.size(18.dp))
            }
            task.durationSec.takeIf { it > 0 }?.let { dur ->
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.Black.copy(alpha = 0.6f))
                        .padding(horizontal = 5.dp, vertical = 1.dp),
                ) {
                    Text(ltrIsolate(Fmt.duration(dur)), style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold), color = Color.White)
                }
            }
        }
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Text(
                task.title.ifBlank { task.fileName },
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontSize = 14.sp),
                color = pal.text,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(3.dp))
            val meta = listOfNotNull(
                Fmt.bytes(task.totalBytes.takeIf { it > 0 } ?: task.downloadedBytes).takeIf { it != "—" },
                task.qualityLabel.takeIf { it.isNotBlank() },
                task.site?.takeIf { it.isNotBlank() },
            ).joinToString(" • ")
            Text(
                ltrIsolate(meta.ifBlank { strings.mediaTypeLabel(task.mediaType) }),
                style = MaterialTheme.typography.bodySmall,
                color = pal.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(6.dp))
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(Brand.Blue)
                .clickable(onClick = onPlay),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.PlayArrow, contentDescription = strings.play, tint = Color.White, modifier = Modifier.size(20.dp))
        }
        Box {
            IconButton(onClick = { menuOpen = true }, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Rounded.MoreVert, contentDescription = null, tint = pal.textMuted, modifier = Modifier.size(20.dp))
            }
            DropdownMenu(
                expanded = menuOpen,
                onDismissRequest = { menuOpen = false },
                containerColor = pal.surface,
            ) {
                DropdownMenuItem(
                    text = { Text(strings.play) },
                    leadingIcon = { Icon(Icons.Rounded.PlayArrow, null, tint = Brand.Blue) },
                    onClick = { menuOpen = false; onPlay() },
                )
                if (task.inVault) {
                    DropdownMenuItem(
                        text = { Text(strings.removeFromVault) },
                        leadingIcon = { Icon(Icons.Rounded.FolderOpen, null, tint = Brand.Orange) },
                        onClick = { menuOpen = false; onRestore() },
                        enabled = !busy,
                    )
                } else {
                    DropdownMenuItem(
                        text = { Text(strings.moveToVault) },
                        leadingIcon = { Icon(Icons.Rounded.Lock, null, tint = Brand.Orange) },
                        onClick = { menuOpen = false; onMoveToVault() },
                        enabled = !busy,
                    )
                }
                if (isAndroid) {
                    DropdownMenuItem(
                        text = { Text(if (busy) strings.exporting else strings.exportToGallery) },
                        leadingIcon = { Icon(Icons.Rounded.SaveAlt, null, tint = Brand.Blue) },
                        onClick = { menuOpen = false; onExport() },
                        enabled = !busy,
                    )
                    DropdownMenuItem(
                        text = { Text(strings.shareFile) },
                        leadingIcon = { Icon(Icons.Rounded.IosShare, null, tint = pal.textSecondary) },
                        onClick = { menuOpen = false; onShare() },
                    )
                } else {
                    DropdownMenuItem(
                        text = { Text(strings.revealInFolder) },
                        leadingIcon = { Icon(Icons.Rounded.FolderOpen, null, tint = pal.textSecondary) },
                        onClick = { menuOpen = false; onReveal() },
                    )
                }
                DropdownMenuItem(
                    text = { Text(strings.delete, color = pal.danger) },
                    leadingIcon = { Icon(Icons.Rounded.Delete, null, tint = pal.danger) },
                    onClick = { menuOpen = false; onDelete() },
                )
            }
        }
    }
}
