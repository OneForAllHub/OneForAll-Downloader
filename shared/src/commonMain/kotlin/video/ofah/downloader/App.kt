package video.ofah.downloader

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import video.ofah.downloader.data.AppContainer
import video.ofah.downloader.download.DownloadEventType
import video.ofah.downloader.i18n.AppLinks
import video.ofah.downloader.i18n.Strings
import video.ofah.downloader.model.AppLanguage
import video.ofah.downloader.model.DownloadTask
import video.ofah.downloader.model.ExtractionResult
import video.ofah.downloader.model.TaskStatus
import video.ofah.downloader.model.ThemeMode
import video.ofah.downloader.ui.browser.BrowserScreen
import video.ofah.downloader.ui.components.HowToDownloadOverlay
import video.ofah.downloader.ui.components.IntroOverlay
import video.ofah.downloader.ui.downloads.DownloadsScreen
import video.ofah.downloader.ui.library.LibraryScreen
import video.ofah.downloader.ui.settings.SettingsScreen
import video.ofah.downloader.ui.theme.Brand
import video.ofah.downloader.ui.theme.OfahTheme

private enum class AppTab { TAB, PROGRESS, FINISHED }

private fun tabLabel(tab: AppTab, strings: Strings): String = when (tab) {
    AppTab.TAB -> strings.navTab
    AppTab.PROGRESS -> strings.navProgress
    AppTab.FINISHED -> strings.navFinished
}

private fun tabIcon(tab: AppTab): ImageVector = when (tab) {
    AppTab.TAB -> Icons.Rounded.Explore
    AppTab.PROGRESS -> Icons.Rounded.Download
    AppTab.FINISHED -> Icons.Rounded.CheckCircle
}

@Composable
fun App(container: AppContainer) {
    val settings by container.settings.collectAsState()
    val strings = remember(settings.language) { Strings(settings.language) }
    val dark = when (settings.theme) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val direction = if (settings.language == AppLanguage.FA) LayoutDirection.Rtl else LayoutDirection.Ltr
    LaunchedEffect(dark) { container.actions.setSystemBarsDark(dark) }
    CompositionLocalProvider(LocalLayoutDirection provides direction) {
        OfahTheme(dark) {
            OfahRoot(container, strings)
        }
    }
}

@Composable
private fun OfahRoot(container: AppContainer, strings: Strings) {
    val pal = OfahTheme.palette
    var tab by remember { mutableStateOf(AppTab.TAB) }
    var showSettings by remember { mutableStateOf(false) }
    var showTutorial by remember { mutableStateOf(false) }
    var showIntro by remember { mutableStateOf(false) }
    var vaultUnlocked by remember { mutableStateOf(false) }
    // Kept at root so returning to the Tab does not re-open a format picker the user already saw.
    var presentedExtraction by remember { mutableStateOf<ExtractionResult?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }
    val settings by container.settings.collectAsState()
    val tasks by container.tasks.collectAsState()
    val browser = container.browser
    val latestStrings by rememberUpdatedState(strings)

    LaunchedEffect(Unit) {
        launch {
            container.messages.collect { msg ->
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
            }
        }
        launch {
            container.downloads.events.collect { event ->
                val s = latestStrings
                val text = if (event.type == DownloadEventType.COMPLETED) {
                    "${s.downloadCompletedToast}: ${event.title}"
                } else {
                    "${s.downloadFailedToast}: ${event.error ?: event.title}"
                }
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(text, duration = SnackbarDuration.Short)
            }
        }
        launch {
            fun handleIncoming(link: String) {
                showSettings = false
                showTutorial = false
                tab = AppTab.TAB
                browser.load(link)
                browser.extractCurrent()
            }
            container.actions.takePendingIncomingUrl()?.let { handleIncoming(it) }
            container.actions.incomingUrls.collect { link ->
                // Clear the pending copy so a future recomposition does not handle it twice.
                container.actions.takePendingIncomingUrl()
                handleIncoming(link)
            }
        }
    }

    val currentTab by rememberUpdatedState(tab)
    val currentShowSettings by rememberUpdatedState(showSettings)
    val currentShowTutorial by rememberUpdatedState(showTutorial)
    val currentLanguageChosen by rememberUpdatedState(settings.languageChosen)
    val currentIntroVisible by rememberUpdatedState(settings.languageChosen && (showIntro || !settings.introSeen))
    DisposableEffect(browser) {
        container.actions.setBackHandler {
            when {
                !currentLanguageChosen -> true
                currentIntroVisible -> {
                    showIntro = false
                    container.updateSettings { it.copy(introSeen = true) }
                    true
                }
                currentShowTutorial -> {
                    showTutorial = false
                    true
                }
                currentShowSettings -> {
                    showSettings = false
                    true
                }
                currentTab != AppTab.TAB -> {
                    tab = AppTab.TAB
                    true
                }
                browser.canGoBack.value -> {
                    browser.goBack()
                    true
                }
                else -> false
            }
        }
        onDispose { container.actions.setBackHandler(null) }
    }

    Box(Modifier.fillMaxSize().background(pal.bg)) {
        Box(Modifier.fillMaxSize().safeDrawingPadding()) {
            Column(Modifier.fillMaxSize()) {
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    if (showSettings) {
                        SettingsScreen(
                            container = container,
                            strings = strings,
                            onBack = { showSettings = false },
                            onShowTutorial = { showTutorial = true },
                            onShowIntro = { showIntro = true },
                        )
                    } else {
                        when (tab) {
                            AppTab.TAB -> BrowserScreen(
                                container = container,
                                strings = strings,
                                onOpenSettings = { showSettings = true },
                                onShowTutorial = { showTutorial = true },
                                presentedExtraction = presentedExtraction,
                                onExtractionPresented = { presentedExtraction = it },
                            )
                            AppTab.PROGRESS -> DownloadsScreen(
                                container = container,
                                strings = strings,
                                onGoBrowser = { tab = AppTab.TAB },
                                onOpenLibrary = { tab = AppTab.FINISHED },
                                onOpenSettings = { showSettings = true },
                                onShowTutorial = { showTutorial = true },
                            )
                            AppTab.FINISHED -> LibraryScreen(
                                container = container,
                                strings = strings,
                                vaultUnlocked = vaultUnlocked,
                                onVaultUnlockedChange = { vaultUnlocked = it },
                                onGoBrowser = { tab = AppTab.TAB },
                                onShowTutorial = { showTutorial = true },
                            )
                        }
                    }
                }
                if (!showSettings) {
                    BottomNavigation(strings = strings, tab = tab, tasks = tasks, onSelect = { tab = it })
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .safeDrawingPadding()
                .padding(start = 16.dp, end = 16.dp, bottom = 78.dp),
        ) { data ->
            Snackbar(
                snackbarData = data,
                containerColor = if (pal.dark) pal.surfaceHi else Color(0xFF2B2C30),
                contentColor = Color.White,
                shape = RoundedCornerShape(14.dp),
            )
        }

        if (showTutorial) {
            HowToDownloadOverlay(strings = strings, onDismiss = { showTutorial = false })
        }

        // First run: welcome / introduction with project support links (shown once, on every platform).
        if (settings.languageChosen && (showIntro || !settings.introSeen)) {
            IntroOverlay(
                strings = strings,
                onStart = {
                    showIntro = false
                    container.updateSettings { it.copy(introSeen = true) }
                },
                onStar = { container.actions.openUrl(AppLinks.GITHUB_REPO) },
                onChannel = { container.actions.openUrl(AppLinks.TELEGRAM_CHANNEL) },
                onSupport = { container.actions.openUrl(AppLinks.TELEGRAM_BOT) },
            )
        }

        // First run: let the user pick فارسی or English; the choice is saved in settings.
        if (!settings.languageChosen) {
            LanguageChooserDialog(
                strings = strings,
                current = settings.language,
                onPick = { lang ->
                    container.updateSettings { it.copy(language = lang, languageChosen = true) }
                },
            )
        }
    }
}

@Composable
private fun LanguageChooserDialog(
    strings: Strings,
    current: AppLanguage,
    onPick: (AppLanguage) -> Unit,
) {
    val pal = OfahTheme.palette
    val source = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.62f))
            .clickable(interactionSource = source, indication = null) {},
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .padding(22.dp)
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(pal.surface)
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                Modifier.size(58.dp).clip(CircleShape).background(Brand.Lavender),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Language, contentDescription = null, tint = Brand.Blue, modifier = Modifier.size(30.dp))
            }
            Spacer(Modifier.height(14.dp))
            Text(
                strings.languageChooseTitle,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = pal.text,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                strings.languageChooseHint,
                style = MaterialTheme.typography.bodySmall,
                color = pal.textSecondary,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(18.dp))
            LanguageOptionCard(
                letter = "ف",
                title = "فارسی",
                subtitle = "Persian",
                selected = current == AppLanguage.FA,
                onClick = { onPick(AppLanguage.FA) },
            )
            Spacer(Modifier.height(10.dp))
            LanguageOptionCard(
                letter = "En",
                title = "English",
                subtitle = "انگلیسی",
                selected = current == AppLanguage.EN,
                onClick = { onPick(AppLanguage.EN) },
            )
        }
    }
}

@Composable
private fun LanguageOptionCard(
    letter: String,
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val pal = OfahTheme.palette
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (selected) Brand.Lavender else pal.surfaceSunken)
            .border(if (selected) 1.5.dp else 1.dp, if (selected) Brand.Blue else pal.border, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(42.dp).clip(CircleShape).background(if (selected) Brand.Blue else pal.surface),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                letter,
                color = if (selected) Color.White else Brand.Blue,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = pal.text)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = pal.textMuted)
        }
        if (selected) {
            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Brand.Blue, modifier = Modifier.size(22.dp))
        }
    }
}

@Composable
private fun BottomNavigation(
    strings: Strings,
    tab: AppTab,
    tasks: List<DownloadTask>,
    onSelect: (AppTab) -> Unit,
) {
    val pal = OfahTheme.palette
    val activeCount = tasks.count { it.status == TaskStatus.RUNNING || it.status == TaskStatus.QUEUED }
    Column(Modifier.fillMaxWidth().background(if (pal.dark) pal.surface else Color(0xFFF8F8F8))) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(if (pal.dark) pal.border else Color(0xFFECEEF3)))
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppTab.entries.forEach { item ->
                val selected = tab == item
                val tint = if (selected) Brand.Blue else Brand.FabGray
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelect(item) }
                        .padding(vertical = 7.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box {
                        Icon(
                            tabIcon(item),
                            contentDescription = tabLabel(item, strings),
                            modifier = Modifier.size(24.dp),
                            tint = tint,
                        )
                        if (item == AppTab.PROGRESS && activeCount > 0) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(Brand.Blue),
                            )
                        }
                    }
                    Spacer(Modifier.height(3.dp))
                    Text(
                        tabLabel(item, strings),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 11.5.sp,
                        ),
                        color = tint,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
