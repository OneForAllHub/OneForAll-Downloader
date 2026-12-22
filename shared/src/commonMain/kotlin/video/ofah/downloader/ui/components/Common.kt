package video.ofah.downloader.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import video.ofah.downloader.ui.theme.Brand
import video.ofah.downloader.ui.theme.OfahTheme

/**
 * Wraps a value in a Unicode Left-to-Right isolate (LRI…PDI). Mixed numeric/unit labels such as
 * "22.3 MB" or "1205 kbps" keep their order inside Persian (RTL) paragraphs instead of being
 * rearranged by the bidi algorithm ("MB 22.3", "kbps 1205").
 */
fun ltrIsolate(text: String): String = "\u2066$text\u2069"

/**
 * Applies [ltrIsolate] only when [text] has no Persian/Arabic letters, so Latin-only labels
 * ("low, original", "640x360 • 500 kbps") keep their punctuation order in RTL layouts while
 * Persian text stays untouched.
 */
fun ltrIfForeign(text: String): String {
    val hasRtl = text.any {
        val c = it.code
        c in 0x0600..0x06FF || c in 0xFB50..0xFDFF || c in 0xFE70..0xFEFF
    }
    return if (hasRtl) text else ltrIsolate(text)
}

@Composable
fun GradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    loading: Boolean = false,
    colors: List<Color> = Brand.GradientPrimary,
    contentPadding: PaddingValues = PaddingValues(horizontal = 18.dp, vertical = 11.dp),
    fontSize: TextUnit = 14.sp,
) {
    val pal = OfahTheme.palette
    val shape = RoundedCornerShape(50)
    val active = enabled && !loading
    Box(
        modifier = modifier
            .clip(shape)
            .background(
                if (enabled) Brush.horizontalGradient(colors)
                else Brush.horizontalGradient(listOf(pal.surfaceHi, pal.surfaceHi)),
            )
            .clickable(enabled = active, role = Role.Button, onClick = onClick)
            .padding(contentPadding),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            if (loading) {
                CircularProgressIndicator(Modifier.size(15.dp), color = Color.White, strokeWidth = 2.dp)
                Spacer(Modifier.width(8.dp))
            } else if (icon != null) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(17.dp), tint = if (enabled) Color.White else pal.textMuted)
                Spacer(Modifier.width(7.dp))
            }
            Text(
                text = text,
                color = if (enabled) Color.White else pal.textMuted,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold, fontSize = fontSize),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun SoftButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    tint: Color? = null,
    background: Color? = null,
    borderColor: Color? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 9.dp),
    fontSize: TextUnit = 13.sp,
) {
    val pal = OfahTheme.palette
    val shape = RoundedCornerShape(50)
    val fg = tint ?: if (enabled) pal.primary else pal.textMuted
    val base = modifier
        .clip(shape)
        .background(background ?: pal.surfaceHi)
    val bordered = if (borderColor != null) base.border(1.dp, borderColor, shape) else base
    Box(
        modifier = bordered
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(contentPadding),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            if (icon != null) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp), tint = fg)
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = text,
                color = fg,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold, fontSize = fontSize),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    shape: RoundedCornerShape = RoundedCornerShape(16.dp),
    color: Color? = null,
    borderColor: Color? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val pal = OfahTheme.palette
    val base = modifier
        .clip(shape)
        .background(color ?: pal.surface)
        .border(1.dp, borderColor ?: pal.border, shape)
    val clickableModifier = if (onClick != null) base.clickable(onClick = onClick) else base
    Column(modifier = clickableModifier.padding(contentPadding), content = content)
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable RowScope.() -> Unit)? = null,
) {
    val pal = OfahTheme.palette
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = pal.text,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (trailing != null) trailing()
    }
}

@Composable
fun Pill(
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    filled: Boolean = false,
) {
    val shape = RoundedCornerShape(50)
    Row(
        modifier = modifier
            .clip(shape)
            .background(if (filled) color else color.copy(alpha = 0.12f))
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, null, Modifier.size(12.dp), tint = if (filled) Color.White else color)
            Spacer(Modifier.width(4.dp))
        }
        Text(
            text = text,
            color = if (filled) Color.White else color,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            maxLines = 1,
        )
    }
}

@Composable
fun IconDisc(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    size: Dp = 42.dp,
    iconSize: Dp = 21.dp,
    tint: Color = Color.White,
    brush: Brush = Brush.linearGradient(Brand.GradientPrimary),
    shape: RoundedCornerShape = RoundedCornerShape(13.dp),
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(brush),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(iconSize), tint = tint)
    }
}

@Composable
fun Dot(color: Color, size: Dp = 8.dp, modifier: Modifier = Modifier) {
    Box(modifier.size(size).clip(CircleShape).background(color))
}

@Composable
fun SegmentedControl(
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    // English labels should stay LTR even in a Persian (RTL) layout.
    forceLtr: Boolean = false,
) {
    val pal = OfahTheme.palette
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(pal.surfaceHi)
            .padding(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        options.forEachIndexed { index, label ->
            val isSelected = index == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(50))
                    .background(if (isSelected) Brand.Blue else Color.Transparent)
                    .clickable(role = Role.Tab) { onSelect(index) }
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    color = if (isSelected) Color.White else pal.textSecondary,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun OfahProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = 6.dp,
    indeterminate: Boolean = false,
    colors: List<Color> = Brand.GradientPrimary,
) {
    val pal = OfahTheme.palette
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(50))
            .background(pal.surfaceSunken),
    ) {
        if (indeterminate || progress < 0f) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxSize(),
                color = Brand.Blue,
                trackColor = Color.Transparent,
            )
        } else {
            Box(
                Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(progress.coerceIn(0.02f, 1f))
                    .clip(RoundedCornerShape(50))
                    .background(Brush.horizontalGradient(colors)),
            )
        }
    }
}

/** The orange open-box illustration shown on empty Progress / Finished screens. */
@Composable
fun EmptyBox(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(width = 124.dp, height = 112.dp)) {
        val w = size.width
        val h = size.height
        fun poly(vararg pts: Pair<Float, Float>): Path = Path().apply {
            moveTo(w * pts[0].first, h * pts[0].second)
            for (i in 1 until pts.size) lineTo(w * pts[i].first, h * pts[i].second)
            close()
        }
        // soft ground shadow
        drawOval(
            color = Color(0xFFE9DAC5),
            topLeft = Offset(w * 0.30f, h * 0.88f),
            size = Size(w * 0.40f, h * 0.085f),
        )
        // open back flaps
        drawPath(poly(0.28f to 0.50f, 0.44f to 0.36f, 0.30f to 0.24f, 0.12f to 0.38f), Color(0xFFF7D7A3))
        drawPath(poly(0.72f to 0.50f, 0.56f to 0.36f, 0.70f to 0.24f, 0.88f to 0.38f), Color(0xFFFBE3BC))
        // inside of the box
        drawPath(poly(0.28f to 0.50f, 0.44f to 0.37f, 0.56f to 0.37f, 0.72f to 0.50f, 0.50f to 0.61f), Color(0xFFF0C377))
        // front faces
        drawPath(poly(0.28f to 0.50f, 0.50f to 0.61f, 0.50f to 0.94f, 0.28f to 0.82f), Color(0xFFFF9F0A))
        drawPath(poly(0.50f to 0.61f, 0.72f to 0.50f, 0.72f to 0.82f, 0.50f to 0.94f), Color(0xFFFFB52E))
        // front edge highlight
        drawLine(
            color = Color.White.copy(alpha = 0.55f),
            start = Offset(w * 0.50f, h * 0.61f),
            end = Offset(w * 0.50f, h * 0.94f),
            strokeWidth = 2.5f,
        )
    }
}

@Composable
fun EmptyState(
    icon: ImageVector? = null,
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    actionText: String? = null,
    onAction: (() -> Unit)? = null,
    actionIcon: ImageVector? = null,
) {
    val pal = OfahTheme.palette
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (icon == null) {
            EmptyBox()
        } else {
            Box(
                modifier = Modifier.size(84.dp).clip(CircleShape).background(pal.surfaceHi),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, null, Modifier.size(36.dp), tint = Brand.Blue)
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, color = pal.textSecondary, textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Text(
            message,
            style = MaterialTheme.typography.bodyMedium,
            color = pal.textMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 420.dp),
        )
        if (actionText != null && onAction != null) {
            Spacer(Modifier.height(18.dp))
            GradientButton(text = actionText, onClick = onAction, icon = actionIcon)
        }
    }
}

/** Rounded floating pill used for status chips overlaid on the Android WebView. */
@Composable
fun FloatingPill(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    loading: Boolean = false,
    gradient: Boolean = false,
    trailingIcon: ImageVector? = null,
    onClick: (() -> Unit)? = null,
) {
    val pal = OfahTheme.palette
    val shape = RoundedCornerShape(50)
    val source = remember { MutableInteractionSource() }
    val base = modifier
        .clip(shape)
        .background(pal.surface)
    val bordered = if (gradient) {
        base.border(1.5.dp, Brush.horizontalGradient(Brand.GradientPrimary), shape)
    } else {
        base.border(1.dp, pal.borderStrong, shape)
    }
    val clickableModifier = if (onClick != null) bordered.clickable(interactionSource = source, indication = null, onClick = onClick) else bordered
    Row(
        modifier = clickableModifier.padding(start = 6.dp, end = if (trailingIcon != null) 12.dp else 16.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (loading) {
            Box(
                Modifier.size(30.dp).clip(CircleShape).background(Brand.Blue),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(Modifier.size(15.dp), color = Color.White, strokeWidth = 2.dp)
            }
        } else if (icon != null) {
            IconDisc(icon, size = 30.dp, iconSize = 16.dp, shape = RoundedCornerShape(50), brush = Brush.linearGradient(Brand.GradientPrimary))
        }
        Spacer(Modifier.width(9.dp))
        Text(text, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = pal.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (trailingIcon != null) {
            Spacer(Modifier.width(4.dp))
            Icon(trailingIcon, null, Modifier.size(18.dp), tint = pal.textSecondary)
        }
    }
}

/** Small circular radio indicator used in option lists. */
@Composable
fun RadioMark(selected: Boolean, modifier: Modifier = Modifier, color: Color = Brand.Blue) {
    val pal = OfahTheme.palette
    Box(
        modifier = modifier
            .size(20.dp)
            .clip(CircleShape)
            .border(2.dp, if (selected) color else pal.borderStrong, CircleShape)
            .padding(4.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) {
            Box(Modifier.fillMaxSize().clip(CircleShape).background(color))
        }
    }
}

/** Selectable row used for formats, HLS variants and radio-like choices. */
@Composable
fun SelectRow(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    val pal = OfahTheme.palette
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (selected) pal.primary.copy(alpha = 0.08f) else Color.Transparent)
            .border(1.dp, if (selected) pal.primary.copy(alpha = 0.65f) else pal.border, shape)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

@Composable
fun LabeledValue(label: String, value: String, modifier: Modifier = Modifier) {
    val pal = OfahTheme.palette
    Column(modifier) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = pal.textMuted)
        Spacer(Modifier.height(2.dp))
        Text(value, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), color = pal.text)
    }
}

@Composable
fun NoRippleClickable(onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, content: @Composable BoxScope.() -> Unit) {
    val source = remember { MutableInteractionSource() }
    Box(
        modifier = modifier.clickable(interactionSource = source, indication = null, enabled = enabled, onClick = onClick),
        content = content,
    )
}

// ---------------------------------------------------------------------------
// Reference-style controls
// ---------------------------------------------------------------------------

/** iOS-style blue toggle used on the Settings screen. */
@Composable
fun OfahSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val pal = OfahTheme.palette
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            modifier = modifier
                .size(width = 44.dp, height = 24.dp)
                .clip(RoundedCornerShape(50))
                .background(
                    when {
                        checked -> Brand.Blue
                        pal.dark -> pal.borderStrong
                        else -> Color(0xFFDCE3F0)
                    },
                )
                .clickable(enabled = enabled, role = Role.Switch) { onCheckedChange(!checked) }
                .padding(2.dp),
            contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart,
        ) {
            Box(Modifier.size(20.dp).clip(CircleShape).background(Color.White))
        }
    }
}

/** Blue square checkbox used in the download picker sheet. */
@Composable
fun BlueCheckbox(checked: Boolean, modifier: Modifier = Modifier, color: Color = Brand.Blue) {
    val shape = RoundedCornerShape(4.dp)
    Box(
        modifier = modifier
            .size(20.dp)
            .clip(shape)
            .background(if (checked) color else Color.Transparent)
            .border(1.5.dp, if (checked) color else Color(0xFFB6C0D4), shape),
        contentAlignment = Alignment.Center,
    ) {
        if (checked) Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(15.dp), tint = Color.White)
    }
}

/** White bottom sheet with rounded top corners and a drag handle (in-window overlay for Android + desktop). */
@Composable
fun OfahBottomSheet(
    onDismiss: () -> Unit,
    maxWidth: Dp = 640.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val pal = OfahTheme.palette
    val scrim = remember { MutableInteractionSource() }
    val sheet = remember { MutableInteractionSource() }
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.45f))
            .clickable(interactionSource = scrim, indication = null, onClick = onDismiss)
            .imePadding(),
        contentAlignment = Alignment.BottomCenter,
    ) {
        val maxSheetHeight = maxHeight * 0.92f
        Column(
            modifier = Modifier
                .widthIn(max = maxWidth)
                .fillMaxWidth()
                .heightIn(max = maxSheetHeight)
                .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
                .background(pal.surface)
                .clickable(interactionSource = sheet, indication = null) {},
        ) {
            Box(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 2.dp), contentAlignment = Alignment.Center) {
                Box(Modifier.width(38.dp).height(4.dp).clip(RoundedCornerShape(50)).background(if (pal.dark) pal.borderStrong else Color(0xFFD8DDE8)))
            }
            content()
        }
    }
}

/** Reference-style sheet footer: Close (gray X) and Download (blue) icon-over-label actions. */
@Composable
fun SheetFooterActions(
    closeText: String,
    confirmText: String,
    confirmEnabled: Boolean = true,
    onClose: () -> Unit,
    onConfirm: () -> Unit,
    confirmIcon: ImageVector = Icons.Rounded.Download,
) {
    val pal = OfahTheme.palette
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(14.dp))
                .clickable(role = Role.Button, onClick = onClose)
                .padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                Modifier.size(34.dp).clip(CircleShape).border(1.5.dp, if (pal.dark) pal.borderStrong else Color(0xFF9AA3B2), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(19.dp), tint = pal.textSecondary)
            }
            Spacer(Modifier.height(5.dp))
            Text(closeText, style = MaterialTheme.typography.labelMedium, color = pal.textSecondary)
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(14.dp))
                .clickable(enabled = confirmEnabled, role = Role.Button, onClick = onConfirm)
                .padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(if (confirmEnabled) Brand.Blue else pal.borderStrong),
                contentAlignment = Alignment.Center,
            ) {
                Icon(confirmIcon, contentDescription = null, modifier = Modifier.size(19.dp), tint = Color.White)
            }
            Spacer(Modifier.height(5.dp))
            Text(
                confirmText,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = if (confirmEnabled) Brand.Blue else pal.textMuted,
            )
        }
    }
}

/** Full-width lavender "How to Download" pill with a blue question mark. */
@Composable
fun HowToPill(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val pal = OfahTheme.palette
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(50))
            .background(if (pal.dark) pal.surfaceHi else Brand.Lavender)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(20.dp).clip(CircleShape).background(Brand.Blue), contentAlignment = Alignment.Center) {
            Text("?", color = Color.White, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 12.sp))
        }
        Spacer(Modifier.width(9.dp))
        Text(
            text,
            color = Brand.Blue,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontSize = 15.sp),
        )
    }
}

/** Thin divider matching the reference settings list (#f4f5fa). */
@Composable
fun Hairline(modifier: Modifier = Modifier) {
    val pal = OfahTheme.palette
    Box(modifier.fillMaxWidth().height(1.dp).background(if (pal.dark) pal.border else Color(0xFFF1F2F6)))
}
