package video.ofah.downloader.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Hd
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import video.ofah.downloader.core.Fmt
import video.ofah.downloader.core.UrlUtils
import video.ofah.downloader.core.fileNameFromTitle
import video.ofah.downloader.core.sanitizeFileName
import video.ofah.downloader.data.AppContainer
import video.ofah.downloader.i18n.Strings
import video.ofah.downloader.model.CandidateKind
import video.ofah.downloader.model.ExtractionResult
import video.ofah.downloader.model.FormatKind
import video.ofah.downloader.model.FormatOption
import video.ofah.downloader.model.MediaCandidate
import video.ofah.downloader.model.MediaType
import video.ofah.downloader.model.NewDownload
import video.ofah.downloader.model.StreamVariant
import video.ofah.downloader.model.TaskEngine
import video.ofah.downloader.ui.theme.Brand
import video.ofah.downloader.ui.theme.OfahTheme
import kotlin.math.abs

// ---------------------------------------------------------------------------
// Base dialog (rendered as an in-window overlay so it behaves identically on Android & desktop)
// ---------------------------------------------------------------------------

@Composable
fun OfahDialog(
    onDismiss: () -> Unit,
    title: String,
    icon: ImageVector? = null,
    iconBrush: Brush = Brush.linearGradient(Brand.GradientPrimary),
    maxWidth: Dp = 520.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val pal = OfahTheme.palette
    val scrimSource = remember { MutableInteractionSource() }
    val cardSource = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.45f))
            .clickable(interactionSource = scrimSource, indication = null, onClick = onDismiss)
            .imePadding()
            .padding(16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = maxWidth)
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(pal.surface)
                .clickable(interactionSource = cardSource, indication = null) {},
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 14.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (icon != null) {
                    IconDisc(icon, size = 36.dp, iconSize = 18.dp, brush = iconBrush)
                    Spacer(Modifier.width(10.dp))
                }
                Text(title, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), modifier = Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = null, tint = pal.textSecondary)
                }
            }
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 20.dp),
                content = content,
            )
        }
    }
}

@Composable
fun OfahTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    singleLine: Boolean = true,
    isPassword: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Done,
    onImeAction: (() -> Unit)? = null,
    enabled: Boolean = true,
) {
    val pal = OfahTheme.palette
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        enabled = enabled,
        singleLine = singleLine,
        shape = RoundedCornerShape(12.dp),
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = pal.text),
        placeholder = placeholder?.let { { Text(it, style = MaterialTheme.typography.bodyMedium, color = pal.textMuted, maxLines = 1) } },
        visualTransformation = if (isPassword) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction),
        keyboardActions = KeyboardActions(onDone = { onImeAction?.invoke() }, onGo = { onImeAction?.invoke() }, onNext = { onImeAction?.invoke() }, onSend = { onImeAction?.invoke() }),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Brand.Blue,
            unfocusedBorderColor = Color.Transparent,
            disabledBorderColor = Color.Transparent,
            focusedContainerColor = pal.surfaceHi,
            unfocusedContainerColor = pal.surfaceHi,
            disabledContainerColor = pal.surfaceHi,
            cursorColor = Brand.Blue,
            focusedTextColor = pal.text,
            unfocusedTextColor = pal.text,
            disabledTextColor = pal.textMuted,
            focusedPlaceholderColor = pal.textMuted,
            unfocusedPlaceholderColor = pal.textMuted,
        ),
    )
}

@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmText: String,
    cancelText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    danger: Boolean = false,
    icon: ImageVector? = null,
) {
    val pal = OfahTheme.palette
    OfahDialog(
        onDismiss = onDismiss,
        title = title,
        icon = icon,
        iconBrush = if (danger) Brush.linearGradient(listOf(Brand.Red, Brand.Red)) else Brush.linearGradient(Brand.GradientPrimary),
        maxWidth = 420.dp,
    ) {
        Text(message, style = MaterialTheme.typography.bodyLarge, color = pal.textSecondary)
        Spacer(Modifier.height(20.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SoftButton(text = cancelText, onClick = onDismiss, modifier = Modifier.weight(1f), contentPadding = PaddingValues(vertical = 11.dp))
            if (danger) {
                GradientButton(
                    text = confirmText,
                    onClick = onConfirm,
                    modifier = Modifier.weight(1f),
                    colors = listOf(Brand.Red, Brand.Red),
                    contentPadding = PaddingValues(vertical = 11.dp),
                )
            } else {
                GradientButton(text = confirmText, onClick = onConfirm, modifier = Modifier.weight(1f), contentPadding = PaddingValues(vertical = 11.dp))
            }
        }
    }
}

@Composable
fun InfoDialog(
    title: String,
    message: String,
    confirmText: String,
    onDismiss: () -> Unit,
    icon: ImageVector? = null,
) {
    val pal = OfahTheme.palette
    OfahDialog(
        onDismiss = onDismiss,
        title = title,
        icon = icon ?: Icons.Rounded.Info,
        maxWidth = 440.dp,
    ) {
        Text(message, style = MaterialTheme.typography.bodyLarge, color = pal.textSecondary)
        Spacer(Modifier.height(20.dp))
        GradientButton(text = confirmText, onClick = onDismiss, modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(vertical = 12.dp))
    }
}

// ---------------------------------------------------------------------------
// PIN dialogs
// ---------------------------------------------------------------------------

@Composable
fun PinSetupDialog(
    strings: Strings,
    title: String = strings.pinTitleSetup,
    onDone: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val pal = OfahTheme.palette
    var pin1 by remember { mutableStateOf("") }
    var pin2 by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    fun submit() {
        val a = pin1.trim()
        val b = pin2.trim()
        error = when {
            a.length !in 4..8 || !a.all { it.isDigit() } -> strings.pinTooShort
            a != b -> strings.pinMismatch
            else -> null
        }
        if (error == null) onDone(a)
    }

    OfahDialog(
        onDismiss = onDismiss,
        title = title,
        icon = Icons.Rounded.Lock,
        iconBrush = Brush.linearGradient(Brand.GradientVault),
        maxWidth = 420.dp,
    ) {
        Text(strings.vaultNotConfiguredHint, style = MaterialTheme.typography.bodyMedium, color = pal.textSecondary)
        Spacer(Modifier.height(14.dp))
        Text(strings.pinNewLabel, style = MaterialTheme.typography.labelMedium, color = pal.textSecondary)
        Spacer(Modifier.height(6.dp))
        OfahTextField(
            value = pin1,
            onValueChange = { v -> pin1 = v.filter { it.isDigit() }.take(8); error = null },
            placeholder = "••••",
            isPassword = true,
            keyboardType = KeyboardType.NumberPassword,
            imeAction = ImeAction.Next,
        )
        Spacer(Modifier.height(12.dp))
        Text(strings.pinConfirmLabel, style = MaterialTheme.typography.labelMedium, color = pal.textSecondary)
        Spacer(Modifier.height(6.dp))
        OfahTextField(
            value = pin2,
            onValueChange = { v -> pin2 = v.filter { it.isDigit() }.take(8); error = null },
            placeholder = "••••",
            isPassword = true,
            keyboardType = KeyboardType.NumberPassword,
            imeAction = ImeAction.Done,
            onImeAction = { submit() },
        )
        if (error != null) {
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.ErrorOutline, null, Modifier.size(16.dp), tint = pal.danger)
                Spacer(Modifier.width(6.dp))
                Text(error!!, style = MaterialTheme.typography.bodySmall, color = pal.danger)
            }
        }
        Spacer(Modifier.height(18.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SoftButton(text = strings.cancel, onClick = onDismiss, modifier = Modifier.weight(1f), contentPadding = PaddingValues(vertical = 11.dp))
            GradientButton(text = strings.ok, onClick = { submit() }, modifier = Modifier.weight(1f), contentPadding = PaddingValues(vertical = 11.dp))
        }
    }
}

@Composable
fun PinVerifyDialog(
    strings: Strings,
    title: String = strings.pinTitleUnlock,
    verify: (String) -> Boolean,
    onSuccess: () -> Unit,
    onDismiss: () -> Unit,
    onVerifiedPin: ((String) -> Unit)? = null,
) {
    val pal = OfahTheme.palette
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    fun submit() {
        val value = pin.trim()
        when {
            value.length !in 4..8 || !value.all { it.isDigit() } -> error = strings.pinTooShort
            verify(value) -> {
                error = null
                onVerifiedPin?.invoke(value)
                onSuccess()
            }
            else -> {
                error = strings.pinWrong
                pin = ""
            }
        }
    }

    OfahDialog(
        onDismiss = onDismiss,
        title = title,
        icon = Icons.Rounded.Lock,
        iconBrush = Brush.linearGradient(Brand.GradientVault),
        maxWidth = 400.dp,
    ) {
        OfahTextField(
            value = pin,
            onValueChange = { v -> pin = v.filter { it.isDigit() }.take(8); error = null },
            placeholder = strings.pinLabel,
            isPassword = true,
            keyboardType = KeyboardType.NumberPassword,
            imeAction = ImeAction.Done,
            onImeAction = { submit() },
        )
        if (error != null) {
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.ErrorOutline, null, Modifier.size(16.dp), tint = pal.danger)
                Spacer(Modifier.width(6.dp))
                Text(error!!, style = MaterialTheme.typography.bodySmall, color = pal.danger)
            }
        }
        Spacer(Modifier.height(18.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SoftButton(text = strings.cancel, onClick = onDismiss, modifier = Modifier.weight(1f), contentPadding = PaddingValues(vertical = 11.dp))
            GradientButton(text = strings.ok, onClick = { submit() }, modifier = Modifier.weight(1f), contentPadding = PaddingValues(vertical = 11.dp))
        }
    }
}

// ---------------------------------------------------------------------------
// Shared sheet pieces
// ---------------------------------------------------------------------------

@Composable
private fun SheetHeader(
    title: String,
    onDismiss: () -> Unit,
    subtitle: String? = null,
) {
    val pal = OfahTheme.palette
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 18.dp, end = 6.dp, top = 4.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold, fontSize = 18.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = pal.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        IconButton(onClick = onDismiss) {
            Icon(Icons.Rounded.Close, contentDescription = null, tint = pal.textSecondary)
        }
    }
}

@Composable
private fun SectionTitle(title: String, count: String? = null) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontSize = 14.sp), color = Brand.Blue, modifier = Modifier.weight(1f))
        if (count != null) {
            Text(count, style = MaterialTheme.typography.labelSmall, color = OfahTheme.palette.textMuted)
        }
    }
}

@Composable
private fun FieldLabel(text: String) {
    Text(text, style = MaterialTheme.typography.labelMedium, color = OfahTheme.palette.textMuted, modifier = Modifier.padding(bottom = 6.dp))
}

@Composable
private fun DestinationSelector(
    strings: Strings,
    vaultSelected: Boolean,
    vaultAvailable: Boolean,
    onSelect: (Boolean) -> Unit,
) {
    val pal = OfahTheme.palette
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(strings.saveToLabel, style = MaterialTheme.typography.labelMedium, color = pal.textSecondary)
        Spacer(Modifier.width(10.dp))
        SegmentedControl(
            options = listOf(strings.folderDownloads, strings.folderVault),
            selected = if (vaultSelected) 1 else 0,
            onSelect = { idx ->
                if (idx == 1 && !vaultAvailable) return@SegmentedControl
                onSelect(idx == 1)
            },
            modifier = Modifier.weight(1f),
        )
    }
    if (!vaultAvailable) {
        Spacer(Modifier.height(4.dp))
        Text(strings.vaultNeedsPin, style = MaterialTheme.typography.bodySmall, color = pal.textMuted)
    }
}

/** Reference-style filename row: name + ext preview with a lavender "Rename" pill that reveals an input. */
@Composable
private fun FileNameRow(
    strings: Strings,
    fileName: String,
    defaultName: String,
    ext: String,
    onFileNameChange: (String) -> Unit,
) {
    val pal = OfahTheme.palette
    val finalName = "${sanitizeFileName(fileName.ifBlank { defaultName })}.$ext"
    Column(Modifier.fillMaxWidth().padding(top = 12.dp)) {
        if (fileName == defaultName && !fileName.isBlank()) {
            // Still allow editing: show preview + Rename
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    fileName.ifBlank { defaultName },
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontSize = 15.sp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(finalName, style = MaterialTheme.typography.bodySmall, color = pal.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(10.dp))
            SoftButton(
                text = strings.rename,
                onClick = { /* handled by parent toggle */ },
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 7.dp),
                fontSize = 13.sp,
                modifier = Modifier.then(Modifier),
            )
        }
    }
}

@Composable
private fun EditableFileNameRow(
    strings: Strings,
    fileName: String,
    defaultName: String,
    ext: String,
    onFileNameChange: (String) -> Unit,
) {
    val pal = OfahTheme.palette
    var renaming by remember { mutableStateOf(false) }
    val finalName = "${sanitizeFileName(fileName.ifBlank { defaultName })}.$ext"
    Column(Modifier.fillMaxWidth().padding(top = 10.dp)) {
        if (renaming) {
            OfahTextField(
                value = fileName,
                onValueChange = { onFileNameChange(it.take(120)) },
                placeholder = defaultName,
                imeAction = ImeAction.Done,
                onImeAction = { renaming = false },
            )
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(finalName, style = MaterialTheme.typography.bodySmall, color = pal.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                SoftButton(
                    text = strings.doneLabel,
                    onClick = { renaming = false },
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    fontSize = 12.sp,
                )
            }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        fileName.ifBlank { defaultName },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontSize = 15.sp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(finalName, style = MaterialTheme.typography.bodySmall, color = pal.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Spacer(Modifier.width(10.dp))
                SoftButton(
                    text = strings.rename,
                    onClick = { renaming = true },
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 7.dp),
                    fontSize = 13.sp,
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Candidate download sheet (direct files, HLS variants, DASH)
// ---------------------------------------------------------------------------

private data class CandidateOption(val label: String, val detail: String, val url: String)

@Composable
fun DownloadCandidateDialog(
    container: AppContainer,
    strings: Strings,
    candidate: MediaCandidate,
    onDismiss: () -> Unit,
) {
    val pal = OfahTheme.palette
    val settings by container.settings.collectAsState()
    val vaultAvailable = container.isVaultConfigured()
    val variants = candidate.variants
    val options = remember(candidate.id) {
        if (variants.isNotEmpty()) {
            variants.mapIndexed { index, v -> candidateOption(v, index, candidate, strings) }
        } else {
            listOf(
                CandidateOption(
                    label = candidate.height?.let { "${it}p" } ?: strings.originalQuality,
                    detail = listOfNotNull(
                        strings.kindLabel(candidate.kind),
                        (candidate.ext ?: UrlUtils.ext(candidate.url))?.uppercase()?.takeIf { it.isNotBlank() },
                        candidate.sizeBytes?.let { Fmt.bytes(it) },
                    ).joinToString(" • "),
                    url = candidate.url,
                ),
            )
        }
    }
    var selectedIndex by remember(candidate.id) { mutableStateOf(0) }
    val defaultName = remember(candidate.id) { fileNameFromTitle(candidate.pageTitle ?: candidate.title, candidate.url) }
    var fileName by remember(candidate.id) { mutableStateOf(defaultName) }
    var toVault by remember(candidate.id) { mutableStateOf(settings.saveToVaultByDefault && vaultAvailable) }
    val selected = options.getOrNull(selectedIndex) ?: options.firstOrNull()
    val ext = remember(selected?.url, candidate.ext, candidate.kind, settings.audioFormat) {
        val kindExt = UrlUtils.ext(selected?.url ?: candidate.url) ?: candidate.ext
        when {
            candidate.kind == CandidateKind.HLS -> if (container.actions.isAndroid) "ts" else "mp4"
            candidate.kind == CandidateKind.DASH -> "mp4"
            kindExt != null -> kindExt
            candidate.kind == CandidateKind.AUDIO -> settings.audioFormat.ifBlank { "mp3" }
            else -> "mp4"
        }
    }
    val title = candidate.pageTitle ?: candidate.title.ifBlank { strings.unknown }

    OfahBottomSheet(onDismiss = onDismiss) {
        SheetHeader(title = title, onDismiss = onDismiss)
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp),
        ) {
            // Media summary
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                IconDisc(iconForKind(candidate.kind), size = 42.dp, iconSize = 21.dp, brush = Brush.linearGradient(gradientForKind(candidate.kind)))
                Spacer(Modifier.width(11.dp))
                Column(Modifier.weight(1f)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Pill(strings.kindLabel(candidate.kind), colorForKind(candidate.kind))
                        candidate.site?.takeIf { it.isNotBlank() }?.let { Pill(it, pal.textSecondary) }
                        candidate.durationSec.takeIf { it > 0 }?.let { Pill(ltrIsolate(Fmt.duration(it)), pal.textSecondary) }
                    }
                    if (candidate.url.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(candidate.url, style = MaterialTheme.typography.bodySmall, color = pal.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            // Every available quality / HLS variant
            SectionTitle(
                title = if (candidate.kind == CandidateKind.HLS && variants.isNotEmpty()) strings.hlsQualityLabel else strings.qualitySection,
                count = if (options.size > 1) strings.qualityOptionCount(options.size) else null,
            )
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                options.forEachIndexed { index, option ->
                    val isSelected = selectedIndex == index
                    SelectRow(selected = isSelected, onClick = { selectedIndex = index }) {
                        RadioMark(selected = isSelected)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(option.label, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontSize = 15.sp))
                                if (index == 0 && options.size > 1) {
                                    Spacer(Modifier.width(8.dp))
                                    Pill(strings.recommended, Brand.Mint)
                                }
                            }
                            if (option.detail.isNotBlank()) {
                                Spacer(Modifier.height(3.dp))
                                Text(ltrIsolate(option.detail), style = MaterialTheme.typography.bodySmall, color = pal.textSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
            if (options.isEmpty()) {
                Text(strings.noMediaFound, style = MaterialTheme.typography.bodyMedium, color = pal.textMuted, modifier = Modifier.padding(vertical = 8.dp))
            }

            Spacer(Modifier.height(4.dp))
            EditableFileNameRow(
                strings = strings,
                fileName = fileName,
                defaultName = defaultName,
                ext = ext,
                onFileNameChange = { fileName = it },
            )
            DestinationSelector(strings, toVault, vaultAvailable) { toVault = it }
            Spacer(Modifier.height(8.dp))
        }
        Box(Modifier.padding(horizontal = 18.dp).padding(bottom = 6.dp)) {
            SheetFooterActions(
                closeText = strings.close,
                confirmText = strings.download,
                confirmEnabled = selected != null,
                onClose = onDismiss,
                onConfirm = {
                    val option = selected ?: return@SheetFooterActions
                    val name = sanitizeFileName(fileName.ifBlank { defaultName })
                    val engine = when {
                        candidate.kind == CandidateKind.HLS -> TaskEngine.HLS
                        candidate.kind == CandidateKind.DASH -> TaskEngine.YTDLP
                        else -> TaskEngine.DIRECT
                    }
                    val kindExt = UrlUtils.ext(option.url) ?: candidate.ext
                    val outExt = when {
                        engine == TaskEngine.YTDLP -> null
                        engine == TaskEngine.HLS -> if (container.actions.isAndroid) "ts" else "mp4"
                        kindExt != null -> kindExt
                        candidate.kind == CandidateKind.AUDIO -> settings.audioFormat.ifBlank { "mp3" }
                        else -> "mp4"
                    }
                    val mediaType = when (candidate.kind) {
                        CandidateKind.AUDIO -> MediaType.AUDIO
                        CandidateKind.IMAGE -> MediaType.IMAGE
                        CandidateKind.DOCUMENT -> MediaType.DOCUMENT
                        else -> MediaType.VIDEO
                    }
                    container.downloads.enqueue(
                        NewDownload(
                            url = option.url,
                            title = name,
                            engine = engine,
                            mediaType = mediaType,
                            qualityLabel = option.label,
                            headers = candidate.headers,
                            ext = outExt,
                            pageUrl = candidate.pageUrl,
                            thumbnailUrl = candidate.thumbnailUrl,
                            durationSec = candidate.durationSec,
                            site = candidate.site,
                            inVault = toVault,
                        ),
                    )
                    container.toast(strings.startedNamed(name))
                    onDismiss()
                },
            )
        }
    }
}

private fun candidateOption(v: StreamVariant, index: Int, candidate: MediaCandidate, strings: Strings): CandidateOption {
    val label = v.height?.let { "${it}p" } ?: v.name?.takeIf { it.isNotBlank() } ?: v.resolution?.takeIf { it.isNotBlank() } ?: strings.bestQuality
    val parts = ArrayList<String>()
    v.resolution?.takeIf { it.isNotBlank() && v.height != null }?.let { parts += it }
    if (v.bandwidth > 0) parts += "${v.bandwidth / 1000} kbps"
    codecsLabel(v.codecs)?.let { parts += it }
    if (parts.isEmpty() && candidate.ext != null) parts += candidate.ext!!.uppercase()
    return CandidateOption(label = label, detail = parts.joinToString(" • "), url = v.url)
}

// ---------------------------------------------------------------------------
// Format picker sheet for yt-dlp extraction results (also handles playlists)
// ---------------------------------------------------------------------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FormatPickerDialog(
    container: AppContainer,
    strings: Strings,
    result: ExtractionResult,
    onDismiss: () -> Unit,
    onSelectPlaylistEntry: (String) -> Unit,
    onBackToPage: () -> Unit,
) {
    val pal = OfahTheme.palette
    val settings by container.settings.collectAsState()
    val vaultAvailable = container.isVaultConfigured()

    if (result.isPlaylist && result.entries.isNotEmpty()) {
        OfahBottomSheet(onDismiss = onDismiss) {
            SheetHeader(title = result.title.ifBlank { strings.playlistTitle }, onDismiss = onDismiss, subtitle = strings.playlistCount(result.entries.size))
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp),
            ) {
                Text(strings.playlistPickHint, style = MaterialTheme.typography.bodyMedium, color = pal.textSecondary, modifier = Modifier.padding(top = 4.dp, bottom = 8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    result.entries.forEachIndexed { index, entry ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(pal.surfaceSunken)
                                .clickable { onSelectPlaylistEntry(entry.url) }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                Modifier.size(30.dp).clip(RoundedCornerShape(8.dp)).background(Brand.Lavender),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text("${index + 1}", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = Brand.Blue)
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(entry.title.ifBlank { strings.unknown }, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), maxLines = 2, overflow = TextOverflow.Ellipsis)
                                val sub = listOfNotNull(entry.uploader, entry.durationSec.takeIf { it > 0 }?.let { Fmt.duration(it) }).joinToString(" • ")
                                if (sub.isNotBlank()) {
                                    Text(sub, style = MaterialTheme.typography.bodySmall, color = pal.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            Spacer(Modifier.width(8.dp))
                            Icon(Icons.Rounded.Download, null, Modifier.size(20.dp), tint = Brand.Blue)
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SoftButton(text = strings.closePlaylist, onClick = onBackToPage, modifier = Modifier.weight(1f), contentPadding = PaddingValues(vertical = 11.dp))
                SoftButton(text = strings.close, onClick = onDismiss, modifier = Modifier.weight(1f), contentPadding = PaddingValues(vertical = 11.dp))
            }
        }
        return
    }

    val videoOptions = remember(result) { result.formats.filter { it.kind == FormatKind.VIDEO } }
    val audioOptions = remember(result) { result.formats.filter { it.kind == FormatKind.AUDIO } }
    val defaultOption = remember(result, settings.defaultQuality) {
        pickDefaultFormat(videoOptions, audioOptions, settings.defaultQuality)
    }
    var selectedId by remember(result) { mutableStateOf<String?>(null) }
    val selected = result.formats.firstOrNull { it.id == selectedId } ?: defaultOption
    val defaultName = remember(result) { fileNameFromTitle(result.title, result.webpageUrl) }
    var fileName by remember(result) { mutableStateOf(defaultName) }
    var toVault by remember(result) { mutableStateOf(settings.saveToVaultByDefault && vaultAvailable) }
    val title = result.title.ifBlank { strings.unknown }

    OfahBottomSheet(onDismiss = onDismiss) {
        SheetHeader(title = title, onDismiss = onDismiss)
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp),
        ) {
            // Summary chips
            FlowRow(
                modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                result.site?.takeIf { it.isNotBlank() }?.let { Pill(it, Brand.Blue) }
                result.uploader?.takeIf { it.isNotBlank() }?.let { Pill(it, pal.textSecondary) }
                result.durationSec.takeIf { it > 0 }?.let { Pill(ltrIsolate(Fmt.duration(it)), pal.textSecondary) }
                if (videoOptions.isNotEmpty()) Pill(strings.qualityOptionCount(videoOptions.size), Brand.Mint)
                if (audioOptions.isNotEmpty()) Pill(strings.audioOptionCount(audioOptions.size), Brand.Orange)
            }

            if (selected == null) {
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.ErrorOutline, null, tint = pal.danger)
                    Spacer(Modifier.width(8.dp))
                    Text(strings.extractFailed, color = pal.danger, style = MaterialTheme.typography.bodyMedium)
                }
            }

            if (videoOptions.isNotEmpty()) {
                SectionTitle(title = strings.videoSection, count = strings.qualityOptionCount(videoOptions.size))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    videoOptions.forEach { option ->
                        val isSelected = selected?.id == option.id
                        SelectRow(selected = isSelected, onClick = { selectedId = option.id }) {
                            RadioMark(selected = isSelected)
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        ltrIfForeign(strings.videoQualityTitle(option)),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontSize = 16.sp),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    option.fps?.takeIf { it > 30 }?.let {
                                        Spacer(Modifier.width(6.dp))
                                        Pill(ltrIsolate("${it}fps"), Brand.Blue)
                                    }
                                    if (option.isRecommended) {
                                        Spacer(Modifier.width(6.dp))
                                        Pill(strings.recommended, Brand.Mint)
                                    }
                                }
                                Spacer(Modifier.height(5.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Pill(option.ext.uppercase(), pal.textSecondary)
                                    codecLabel(option.vcodec)?.let { Pill(it, pal.textSecondary) }
                                    option.filesize?.let {
                                        Pill(ltrIsolate((if (option.filesizeApprox) "~" else "") + Fmt.bytes(it)), pal.textSecondary)
                                    }
                                    if (option.merged) {
                                        Pill(strings.mergedWithAudio, Brand.Blue)
                                    } else {
                                        Pill(strings.withAudio, Brand.Mint)
                                    }
                                    option.bitrateKbps?.takeIf { it > 0 }?.let { Pill(ltrIsolate("$it kbps"), pal.textSecondary) }
                                    option.note?.takeIf { it.isNotBlank() && option.height != null && it.length <= 28 }?.let {
                                        Pill(it, pal.textSecondary)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (audioOptions.isNotEmpty()) {
                SectionTitle(title = strings.audioSection, count = strings.audioOptionCount(audioOptions.size))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    audioOptions.forEach { option ->
                        val isSelected = selected?.id == option.id
                        SelectRow(selected = isSelected, onClick = { selectedId = option.id }) {
                            RadioMark(selected = isSelected)
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        ltrIfForeign(strings.audioQualityTitle(option)),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontSize = 15.sp),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Pill(strings.kindLabel(CandidateKind.AUDIO), Brand.Orange)
                                    if (option.isRecommended) {
                                        Spacer(Modifier.width(6.dp))
                                        Pill(strings.recommended, Brand.Mint)
                                    }
                                }
                                Spacer(Modifier.height(5.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    if (option.needsConversion) {
                                        Pill(option.ext.uppercase(), Brand.Blue)
                                        Pill(strings.convertedLabel, pal.textSecondary)
                                    } else {
                                        Pill(option.ext.uppercase(), pal.textSecondary)
                                        audioCodecLabel(option.acodec)?.let { Pill(it, pal.textSecondary) }
                                        option.bitrateKbps?.takeIf { it > 0 }?.let { Pill(ltrIsolate("$it kbps"), pal.textSecondary) }
                                    }
                                    option.filesize?.let {
                                        Pill(ltrIsolate((if (option.filesizeApprox) "~" else "") + Fmt.bytes(it)), pal.textSecondary)
                                    }
                                    option.note?.takeIf { it.isNotBlank() && it.length <= 28 }?.let {
                                        Pill(it, pal.textSecondary)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
        }

        // Pinned bottom controls
        Column(Modifier.padding(horizontal = 18.dp)) {
            EditableFileNameRow(
                strings = strings,
                fileName = fileName,
                defaultName = defaultName,
                ext = selected?.ext ?: result.ext.ifBlank { "mp4" },
                onFileNameChange = { fileName = it },
            )
            DestinationSelector(strings, toVault, vaultAvailable) { toVault = it }
            Spacer(Modifier.height(4.dp))
            SheetFooterActions(
                closeText = strings.close,
                confirmText = strings.download,
                confirmEnabled = selected != null,
                onClose = onDismiss,
                onConfirm = {
                    val option = selected ?: return@SheetFooterActions
                    val name = sanitizeFileName(fileName.ifBlank { defaultName })
                    val quality = if (option.kind == FormatKind.AUDIO) strings.audioQualityTitle(option) else strings.videoQualityTitle(option)
                    container.downloads.enqueue(
                        NewDownload(
                            url = result.url,
                            title = name,
                            engine = TaskEngine.YTDLP,
                            mediaType = if (option.kind == FormatKind.AUDIO) MediaType.AUDIO else MediaType.VIDEO,
                            qualityLabel = quality,
                            formatSelector = option.selector,
                            audioOnly = option.kind == FormatKind.AUDIO,
                            // Empty audioFormat = keep the original stream; only converted options
                            // (MP3 / M4A) ask yt-dlp to transcode with ffmpeg.
                            audioFormat = if (option.needsConversion) (option.audioFormat ?: settings.audioFormat) else "",
                            headers = container.browser.downloadHeadersFor(result.url),
                            ext = option.ext,
                            pageUrl = result.webpageUrl,
                            thumbnailUrl = result.thumbnail,
                            durationSec = result.durationSec,
                            site = result.site,
                            inVault = toVault,
                        ),
                    )
                    container.toast(strings.startedNamed(name))
                    onDismiss()
                },
            )
        }
        Spacer(Modifier.height(4.dp))
    }
}

private fun pickDefaultFormat(video: List<FormatOption>, audio: List<FormatOption>, preferred: String): FormatOption? {
    if (preferred == "audio") {
        audio.firstOrNull { it.needsConversion && it.audioFormat == "mp3" }?.let { return it }
        audio.firstOrNull()?.let { return it }
    }
    if (video.isNotEmpty()) {
        val target = preferred.toIntOrNull()
        if (target != null) {
            val exact = video.firstOrNull { it.height == target }
            if (exact != null) return exact
            val closest = video.filter { it.height != null }.minByOrNull { abs((it.height ?: 0) - target) }
            if (closest != null) return closest
        }
        return video.firstOrNull { it.isRecommended } ?: video.first()
    }
    return audio.firstOrNull()
}

private fun codecLabel(vcodec: String?): String? {
    val v = vcodec?.lowercase() ?: return null
    return when {
        v.startsWith("avc") || "h264" in v -> "H.264"
        v.startsWith("hev") || v.startsWith("hvc") || "h265" in v || "hevc" in v -> "H.265"
        v.startsWith("vp9") || v.startsWith("vp09") -> "VP9"
        v.startsWith("av01") || v.startsWith("av1") -> "AV1"
        v.startsWith("vp8") -> "VP8"
        else -> null
    }
}

private fun audioCodecLabel(acodec: String?): String? {
    val a = acodec?.lowercase() ?: return null
    return when {
        a.startsWith("opus") -> "OPUS"
        a.startsWith("mp4a") || "aac" in a -> "AAC"
        a.startsWith("mp3") -> "MP3"
        a.startsWith("vorbis") -> "Vorbis"
        a.startsWith("flac") -> "FLAC"
        else -> null
    }
}

private fun codecsLabel(codecs: String?): String? {
    val c = codecs?.lowercase() ?: return null
    val parts = ArrayList<String>()
    when {
        "avc" in c || "h264" in c -> parts += "H.264"
        "hev" in c || "hvc" in c || "h265" in c -> parts += "H.265"
        "vp09" in c || "vp9" in c -> parts += "VP9"
        "av01" in c -> parts += "AV1"
    }
    when {
        "opus" in c -> parts += "OPUS"
        "mp4a" in c -> parts += "AAC"
        "mp3" in c -> parts += "MP3"
    }
    return parts.takeIf { it.isNotEmpty() }?.joinToString(" + ")
}

// ---------------------------------------------------------------------------
// Kind visuals shared with the browser screens
// ---------------------------------------------------------------------------

fun iconForKind(kind: CandidateKind): ImageVector = when (kind) {
    CandidateKind.VIDEO -> Icons.Rounded.Movie
    CandidateKind.AUDIO -> Icons.Rounded.MusicNote
    CandidateKind.HLS -> Icons.Rounded.LiveTv
    CandidateKind.DASH -> Icons.Rounded.Hd
    CandidateKind.IMAGE -> Icons.Rounded.Image
    CandidateKind.DOCUMENT -> Icons.Rounded.Description
    CandidateKind.PAGE -> Icons.Rounded.Link
    CandidateKind.OTHER -> Icons.Rounded.InsertDriveFile
}

fun gradientForKind(kind: CandidateKind): List<Color> = when (kind) {
    CandidateKind.VIDEO -> listOf(Color(0xFF4A8DFF), Color(0xFF067EFF))
    CandidateKind.HLS -> listOf(Color(0xFF4DA3FF), Color(0xFF067EFF))
    CandidateKind.DASH -> listOf(Color(0xFF22C1A4), Color(0xFF067EFF))
    CandidateKind.AUDIO -> listOf(Color(0xFFFFB020), Color(0xFFFF8A00))
    CandidateKind.IMAGE -> listOf(Color(0xFF22C1A4), Color(0xFF4DA3FF))
    CandidateKind.DOCUMENT -> listOf(Color(0xFF64748B), Color(0xFF94A3B8))
    else -> listOf(Color(0xFF4A8DFF), Color(0xFF067EFF))
}

fun colorForKind(kind: CandidateKind): Color = when (kind) {
    CandidateKind.VIDEO -> Brand.Blue
    CandidateKind.HLS -> Brand.Blue
    CandidateKind.DASH -> Brand.Mint
    CandidateKind.AUDIO -> Brand.Orange
    CandidateKind.IMAGE -> Brand.Mint
    CandidateKind.DOCUMENT -> Color(0xFF7D8EAF)
    else -> Brand.Pink
}
