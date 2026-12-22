package video.ofah.downloader.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import video.ofah.downloader.i18n.Strings
import video.ofah.downloader.ui.theme.Brand
import video.ofah.downloader.ui.theme.OfahTheme

/**
 * First-run welcome / introduction shown once on every platform (language chooser comes first).
 * Explains what OneForAll Downloader does and links to the project page (star on GitHub),
 * the Telegram channel and the support bot.
 */
@Composable
fun IntroOverlay(
    strings: Strings,
    onStart: () -> Unit,
    onStar: () -> Unit,
    onChannel: () -> Unit,
    onSupport: () -> Unit,
) {
    val pal = OfahTheme.palette
    val blocker = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(pal.bg)
            .clickable(interactionSource = blocker, indication = null) {},
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier.widthIn(max = 540.dp).fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    Modifier.size(70.dp).clip(CircleShape).background(Brush.linearGradient(Brand.GradientPrimary)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, tint = Color.White, modifier = Modifier.size(34.dp))
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    strings.introTitle,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold, fontSize = 22.sp),
                    color = pal.text,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    strings.introSubtitle,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium, fontSize = 13.5.sp),
                    color = Brand.Blue,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    strings.introDescription,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 21.sp),
                    color = pal.textSecondary,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(14.dp))

                // Feature list
                val features = listOf(
                    strings.introFeature1,
                    strings.introFeature2,
                    strings.introFeature3,
                    strings.introFeature4,
                    strings.introFeature5,
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(pal.surfaceSunken)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp),
                ) {
                    features.forEach { line ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = Brand.Blue,
                                modifier = Modifier.size(17.dp),
                            )
                            Spacer(Modifier.width(9.dp))
                            Text(
                                line,
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp, fontWeight = FontWeight.Medium),
                                color = pal.text,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))

                // Support the project
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Brand.Lavender)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Star, contentDescription = null, tint = Brand.Gold, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            strings.introSupportTitle,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontSize = 14.sp),
                            color = pal.text,
                        )
                    }
                    Spacer(Modifier.height(5.dp))
                    Text(
                        strings.introSupportText,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 19.sp),
                        color = pal.textSecondary,
                    )
                    Spacer(Modifier.height(10.dp))
                    GradientButton(
                        text = strings.introStarLabel,
                        onClick = onStar,
                        icon = Icons.Rounded.Star,
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(vertical = 10.dp),
                        fontSize = 13.sp,
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        SoftButton(
                            text = strings.introChannelLabel,
                            onClick = onChannel,
                            icon = Icons.AutoMirrored.Rounded.Send,
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 9.dp, horizontal = 8.dp),
                            fontSize = 12.sp,
                            background = pal.surface,
                        )
                        SoftButton(
                            text = strings.introSupportLabel,
                            onClick = onSupport,
                            icon = Icons.Rounded.Chat,
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 9.dp, horizontal = 8.dp),
                            fontSize = 12.sp,
                            background = pal.surface,
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                GradientButton(
                    text = strings.introStartLabel,
                    onClick = onStart,
                    icon = Icons.AutoMirrored.Rounded.ArrowForward,
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(vertical = 13.dp),
                    fontSize = 15.sp,
                )
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}
