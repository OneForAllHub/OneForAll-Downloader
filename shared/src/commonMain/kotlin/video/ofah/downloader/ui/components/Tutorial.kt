package video.ofah.downloader.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import video.ofah.downloader.i18n.Strings
import video.ofah.downloader.ui.theme.Brand

private data class TutorialStep(val title: String, val highlight: String)

/** Dark "How to Download" tutorial overlay with 4 illustrated steps (mirrors the reference app). */
@Composable
fun HowToDownloadOverlay(strings: Strings, onDismiss: () -> Unit) {
    val steps = listOf(
        TutorialStep(strings.tutorialGoToTitle, strings.tutorialGoToHighlight),
        TutorialStep(strings.tutorialPlayTitle, strings.tutorialPlayHighlight),
        TutorialStep(strings.tutorialTapTitle, strings.tutorialTapHighlight),
        TutorialStep(strings.tutorialPickTitle, strings.tutorialPickHighlight),
    )
    var step by remember { mutableStateOf(0) }
    val background = Color(0xFF2B2C30)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(background)
            .padding(horizontal = 22.dp, vertical = 12.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onDismiss),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Close, contentDescription = strings.tutorialClose, tint = Color.White, modifier = Modifier.size(26.dp))
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(30.dp).clip(CircleShape).background(Brand.Blue), contentAlignment = Alignment.Center) {
                Text("${step + 1}", color = Color.White, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontSize = 15.sp))
            }
            Spacer(Modifier.width(12.dp))
            Text(
                text = highlightTitle(steps[step].title, steps[step].highlight),
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold, fontSize = 22.sp),
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.height(18.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(4.dp))
                .background(Color.White),
        ) {
            when (step) {
                0 -> StepIllustrationGoToWebsite(strings)
                1 -> StepIllustrationPlay()
                2 -> StepIllustrationTapButton()
                else -> StepIllustrationPickQuality(strings)
            }
        }
        Spacer(Modifier.height(20.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            steps.indices.forEach { i ->
                val active = i == step
                Box(
                    Modifier
                        .padding(horizontal = 5.dp)
                        .size(if (active) 8.dp else 6.dp)
                        .clip(CircleShape)
                        .background(if (active) Color.White else Color.White.copy(alpha = 0.35f)),
                )
            }
        }
        Spacer(Modifier.height(20.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .clip(RoundedCornerShape(50))
                .background(Brush.horizontalGradient(listOf(Color(0xFF1E6BFF), Color(0xFF0A8BFF))))
                .clickable {
                    if (step < steps.lastIndex) step++ else onDismiss()
                },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = if (step == steps.lastIndex) strings.tutorialDone else strings.tutorialNext,
                color = Color.White,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontSize = 16.sp),
            )
        }
        Spacer(Modifier.height(6.dp))
    }
}

private fun highlightTitle(full: String, highlight: String): AnnotatedString = buildAnnotatedString {
    val idx = if (highlight.isBlank()) -1 else full.indexOf(highlight)
    if (idx < 0) {
        append(full)
    } else {
        append(full.substring(0, idx))
        withStyle(SpanStyle(color = Brand.Gold)) { append(highlight) }
        append(full.substring(idx + highlight.length))
    }
}

@Composable
private fun TapIndicator(modifier: Modifier = Modifier) {
    Box(modifier.size(58.dp), contentAlignment = Alignment.Center) {
        Box(Modifier.size(58.dp).clip(CircleShape).background(Brand.Gold.copy(alpha = 0.30f)))
        Box(Modifier.size(34.dp).clip(CircleShape).background(Brand.Gold.copy(alpha = 0.45f)))
        Box(Modifier.size(16.dp).clip(CircleShape).background(Color(0xFFFFC107)))
    }
}

@Composable
private fun StepIllustrationGoToWebsite(strings: Strings) {
    Column(Modifier.fillMaxSize()) {
        // Mock top bar
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                Modifier.size(24.dp).border(1.5.dp, Color(0xFF222222), RoundedCornerShape(3.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Text("1", color = Color(0xFF222222), style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
            }
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(36.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color.White)
                    .border(1.dp, Color(0xFFD5D8E0), RoundedCornerShape(4.dp))
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    strings.tutorialMockUrl,
                    color = Color(0xFF6B7280),
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Icon(Icons.Rounded.Refresh, null, Modifier.size(19.dp), tint = Color(0xFF4B5563))
            }
            Icon(Icons.Rounded.MoreVert, null, Modifier.size(20.dp), tint = Color(0xFF4B5563))
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFFE5E7EB)))
        Box(Modifier.fillMaxWidth().weight(1f)) {
            Row(
                modifier = Modifier.align(Alignment.Center).padding(horizontal = 20.dp).fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.weight(1f).height(36.dp).border(1.dp, Color(0xFF9CA3AF)),
                )
                Box(
                    Modifier.size(38.dp).background(Color(0xFF4A90E2)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Search, null, Modifier.size(20.dp), tint = Color.White)
                }
            }
            TapIndicator(Modifier.align(Alignment.TopEnd).padding(top = 38.dp, end = 96.dp))
        }
    }
}

@Composable
private fun StepIllustrationPlay() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 10f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF17181C)),
                contentAlignment = Alignment.Center,
            ) {
                Box(Modifier.size(56.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.92f)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.PlayArrow, null, Modifier.size(34.dp), tint = Color(0xFF17181C))
                }
                Box(
                    Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp).height(4.dp)
                        .clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.25f)),
                ) {
                    Box(Modifier.fillMaxWidth(0.35f).height(4.dp).clip(RoundedCornerShape(50)).background(Brand.Blue))
                }
            }
            Spacer(Modifier.height(22.dp))
            Box(Modifier.fillMaxWidth(0.7f).height(12.dp).clip(RoundedCornerShape(50)).background(Color(0xFFE5E7EB)))
            Spacer(Modifier.height(10.dp))
            Box(Modifier.fillMaxWidth(0.45f).height(10.dp).clip(RoundedCornerShape(50)).background(Color(0xFFEEF0F4)))
        }
        TapIndicator(Modifier.align(Alignment.Center).padding(top = 0.dp))
    }
}

@Composable
private fun StepIllustrationTapButton() {
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxWidth().padding(20.dp)) {
            Box(Modifier.fillMaxWidth(0.85f).height(12.dp).clip(RoundedCornerShape(50)).background(Color(0xFFE5E7EB)))
            Spacer(Modifier.height(10.dp))
            Box(Modifier.fillMaxWidth(0.6f).height(10.dp).clip(RoundedCornerShape(50)).background(Color(0xFFEEF0F4)))
            Spacer(Modifier.height(22.dp))
            Box(
                Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(10.dp)).background(Color(0xFFF3F4F6)),
                contentAlignment = Alignment.Center,
            ) {
                Box(Modifier.size(44.dp).clip(CircleShape).background(Color.White), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.PlayArrow, null, Modifier.size(26.dp), tint = Color(0xFF4B5563))
                }
            }
            Spacer(Modifier.height(18.dp))
            Box(Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(50)).background(Color(0xFFEEF0F4)))
            Spacer(Modifier.height(9.dp))
            Box(Modifier.fillMaxWidth(0.75f).height(10.dp).clip(RoundedCornerShape(50)).background(Color(0xFFEEF0F4)))
        }
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(22.dp)
                .size(54.dp)
                .clip(CircleShape)
                .background(Brand.FabRed),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.Download, null, Modifier.size(26.dp), tint = Color.White)
        }
        TapIndicator(Modifier.align(Alignment.BottomEnd).padding(end = 12.dp, bottom = 12.dp))
    }
}

@Composable
private fun StepIllustrationPickQuality(strings: Strings) {
    Box(Modifier.fillMaxSize().background(Color(0xFFF7F8FA))) {
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(top = 40.dp)
                .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                .background(Color.White)
                .border(1.dp, Color(0xFFE5E7EB), RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                .padding(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(44.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFFBBD4FF)))
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Box(Modifier.fillMaxWidth(0.7f).height(11.dp).clip(RoundedCornerShape(50)).background(Color(0xFFD1D5DB)))
                    Spacer(Modifier.height(7.dp))
                    Box(Modifier.fillMaxWidth(0.45f).height(9.dp).clip(RoundedCornerShape(50)).background(Color(0xFFE5E7EB)))
                }
            }
            Spacer(Modifier.height(14.dp))
            val rows = listOf(
                Triple("1080p", strings.qualityBest, true),
                Triple("720p", "", false),
                Triple("480p", "", false),
                Triple(strings.tutorialMockAudio, "", false),
            )
            rows.forEach { (title, badge, selected) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (selected) Brand.Lavender else Color.Transparent)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier.size(18.dp).clip(CircleShape).background(if (selected) Brand.Blue else Color.Transparent)
                            .border(1.5.dp, if (selected) Brand.Blue else Color(0xFFB6C0D4), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (selected) Icon(Icons.Rounded.Check, null, Modifier.size(13.dp), tint = Color.White)
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(title, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = Color(0xFF141518), modifier = Modifier.weight(1f))
                    if (badge.isNotBlank()) {
                        Text(badge, style = MaterialTheme.typography.labelSmall, color = Brand.Blue)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Box(
                modifier = Modifier.fillMaxWidth().height(38.dp).clip(RoundedCornerShape(50)).background(Brand.Blue),
                contentAlignment = Alignment.Center,
            ) {
                Text(strings.download, color = Color.White, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
            }
        }
    }
}
