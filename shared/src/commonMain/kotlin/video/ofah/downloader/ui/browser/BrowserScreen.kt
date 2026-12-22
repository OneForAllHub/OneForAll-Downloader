package video.ofah.downloader.ui.browser

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Feedback
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import video.ofah.downloader.core.Fmt
import video.ofah.downloader.core.UrlUtils
import video.ofah.downloader.data.AppContainer
import video.ofah.downloader.i18n.Strings
import video.ofah.downloader.model.Bookmark
import video.ofah.downloader.model.ExtractionResult
import video.ofah.downloader.model.HistoryEntry
import video.ofah.downloader.model.MediaCandidate
import video.ofah.downloader.ui.components.DownloadCandidateDialog
import video.ofah.downloader.ui.components.FloatingPill
import video.ofah.downloader.ui.components.FormatPickerDialog
import video.ofah.downloader.ui.components.GlassCard
import video.ofah.downloader.ui.components.GradientButton
import video.ofah.downloader.ui.components.Hairline
import video.ofah.downloader.ui.components.HowToPill
import video.ofah.downloader.ui.components.IconDisc
import video.ofah.downloader.ui.components.InfoDialog
import video.ofah.downloader.ui.components.OfahBottomSheet
import video.ofah.downloader.ui.components.OfahProgressBar
import video.ofah.downloader.ui.components.Pill
import video.ofah.downloader.ui.components.SectionHeader
import video.ofah.downloader.ui.components.SoftButton
import video.ofah.downloader.ui.components.ltrIsolate
import video.ofah.downloader.ui.components.BlueCheckbox
import video.ofah.downloader.ui.components.colorForKind
import video.ofah.downloader.ui.components.gradientForKind
import video.ofah.downloader.ui.components.iconForKind
import video.ofah.downloader.ui.theme.Brand
import video.ofah.downloader.ui.theme.OfahTheme
import video.ofah.downloader.ui.theme.OfahTheme.palette

// ---------------------------------------------------------------------------
// Home shortcuts (4-column grid, like the reference app)
// ---------------------------------------------------------------------------

private data class Shortcut(
    val label: String,
    val url: String,
    val color: Color,
    val icon: ImageVector? = null,
    val letter: String? = null,
)

private val SHORTCUTS = listOf(
    Shortcut("YouTube", "https://www.youtube.com", Color(0xFFFF3B30), Icons.Rounded.PlayArrow),
    Shortcut("Instagram", "https://www.instagram.com", Color(0xFFE1306C), Icons.Rounded.PhotoCamera),
    Shortcut("TikTok", "https://www.tiktok.com", Color(0xFF141518), Icons.Rounded.MusicNote),
    Shortcut("Twitter/X", "https://x.com", Color(0xFF141518), letter = "X"),
    Shortcut("Facebook", "https://www.facebook.com", Color(0xFF1877F2), letter = "f"),
    Shortcut("Vimeo", "https://vimeo.com", Color(0xFF1AB7EA), letter = "v"),
    Shortcut("Dailymotion", "https://www.dailymotion.com", Color(0xFF0F6FFF), letter = "d"),
    Shortcut("Aparat", "https://www.aparat.com", Color(0xFFE64A19), Icons.Rounded.VideoLibrary),
    Shortcut("Telegram", "https://t.me", Color(0xFF29A9EB), Icons.Rounded.Send),
    Shortcut("SoundCloud", "https://soundcloud.com", Color(0xFFFF5500), Icons.Rounded.Cloud),
    Shortcut("Pinterest", "https://www.pinterest.com", Color(0xFFE60023), letter = "P"),
    Shortcut("Reddit", "https://www.reddit.com", Color(0xFFFF4500), Icons.Rounded.Forum),
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BrowserScreen(
    container: AppContainer,
    strings: Strings,
    onOpenSettings: () -> Unit,
    onShowTutorial: () -> Unit,
    presentedExtraction: ExtractionResult? = null,
    onExtractionPresented: (ExtractionResult?) -> Unit = {},
) {
    val pal = OfahTheme.palette
    val browser = container.browser
    val isAndroid = container.actions.isAndroid
    val settings by container.settings.collectAsState()

    val url by browser.url.collectAsState()
    val loading by browser.loading.collectAsState()
    val progress by browser.progress.collectAsState()
    val candidates by browser.candidates.collectAsState()
    val extraction by browser.extraction.collectAsState()
    val extracting by browser.extracting.collectAsState()
    val extractError by browser.extractError.collectAsState()
    val scanning by browser.scanning.collectAsState()
    val pageTitle by browser.pageTitle.collectAsState()
    val pageInfo by browser.pageInfo.collectAsState()
    val bookmarks by container.bookmarks.collectAsState()
    val history by container.history.collectAsState()

    var input by remember { mutableStateOf("") }
    var showDownloadSheet by remember { mutableStateOf(false) }
    var showFormats by remember { mutableStateOf(false) }
    var candidateToDownload by remember { mutableStateOf<MediaCandidate?>(null) }
    var menuOpen by remember { mutableStateOf(false) }
    var showHistory by remember { mutableStateOf(false) }
    var showBookmarks by remember { mutableStateOf(false) }
    var showFeedback by remember { mutableStateOf(false) }
    var desktopMode by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(url) {
        if (url.isNotBlank()) {
            input = url
        } else {
            input = ""
            menuOpen = false
            showDownloadSheet = false
            showFormats = false
        }
    }
    LaunchedEffect(extraction) {
        val ext = extraction
        if (ext != null) {
            if (ext === presentedExtraction) {
                // Already shown before (for example the user switched to Progress and came back).
                showFormats = false
            } else {
                onExtractionPresented(ext)
                // The generic extractor turns a page with several plain <video> files into a
                // "playlist" of those files. When the sniffer already found them, the detected-media
                // sheet (with direct download buttons) is the better UI, so keep it open.
                val genericWithCandidates = ext.isPlaylist && ext.site.equals("generic", ignoreCase = true) && candidates.isNotEmpty()
                if (genericWithCandidates) {
                    showFormats = false
                    showDownloadSheet = true
                } else {
                    showFormats = true
                    showDownloadSheet = false
                }
            }
        } else {
            showFormats = false
            if (presentedExtraction != null) onExtractionPresented(null)
        }
    }

    val submit = {
        val target = normalizeInputUrl(input, settings.searchEngine)
        if (target.isNotBlank()) {
            menuOpen = false
            browser.load(target)
        }
    }
    val submitEdited: (String) -> Unit = { text ->
        val target = normalizeInputUrl(text, settings.searchEngine)
        if (target.isNotBlank()) {
            menuOpen = false
            browser.load(target)
        }
    }
    val onFabClick: () -> Unit = {
        val genericWithCandidates = candidates.isNotEmpty() &&
            extraction?.let { it.isPlaylist && it.site.equals("generic", ignoreCase = true) } == true
        when {
            extraction != null && !genericWithCandidates -> showFormats = true
            else -> {
                showDownloadSheet = true
                if (!extracting && extractError == null && extraction == null && url.isNotBlank()) browser.extractCurrent()
            }
        }
    }

    Box(Modifier.fillMaxSize().background(pal.bg)) {
        Column(Modifier.fillMaxSize()) {
            if (url.isBlank()) {
                HomeTopBar(
                    strings = strings,
                    onSearchClick = { runCatching { focusRequester.requestFocus() } },
                    onShowTutorial = onShowTutorial,
                    onOpenSettings = onOpenSettings,
                )
                // ---- Home body ------------------------------------------------
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp),
                ) {
                    Spacer(Modifier.height(6.dp))
                    HomeSearchField(
                        value = input,
                        placeholder = strings.searchOrTypeUrl,
                        onValueChange = { input = it },
                        onSubmit = submit,
                        modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
                    )
                    Spacer(Modifier.height(18.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        SHORTCUTS.chunked(4).forEach { rowItems ->
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                                rowItems.forEach { shortcut ->
                                    ShortcutCell(
                                        shortcut = shortcut,
                                        modifier = Modifier.weight(1f),
                                        onClick = { browser.load(shortcut.url) },
                                    )
                                }
                                repeat(4 - rowItems.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                    HowToPill(text = strings.howToDownload, onClick = onShowTutorial)
                    Spacer(Modifier.height(14.dp))

                    if (settings.recentSites && history.isNotEmpty()) {
                        HomeSectionTitle(strings.recentlyUsed)
                        history.take(8).forEach { entry ->
                            HomeLinkRow(
                                icon = Icons.Rounded.History,
                                title = entry.title.ifBlank { UrlUtils.hostLabel(entry.url) },
                                subtitle = UrlUtils.hostLabel(entry.url),
                                onClick = { browser.load(entry.url) },
                            )
                            Hairline()
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                    if (bookmarks.isNotEmpty()) {
                        HomeSectionTitle(strings.bookmarks)
                        bookmarks.take(10).forEach { bm ->
                            HomeLinkRow(
                                icon = Icons.Rounded.Star,
                                title = bm.title.ifBlank { UrlUtils.hostLabel(bm.url) },
                                subtitle = UrlUtils.hostLabel(bm.url),
                                onClick = { browser.load(bm.url) },
                                trailing = {
                                    IconButton(onClick = { container.removeBookmark(bm.id) }, modifier = Modifier.size(32.dp)) {
                                        Icon(Icons.Rounded.Delete, contentDescription = strings.removeBookmark, tint = pal.textMuted, modifier = Modifier.size(17.dp))
                                    }
                                },
                            )
                            Hairline()
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                    Spacer(Modifier.height(18.dp))
                }
            } else {
                PageTopBar(
                    container = container,
                    strings = strings,
                    url = url,
                    pageTitle = pageTitle,
                    loading = loading,
                    canGoBack = browser.canGoBack.collectAsState().value,
                    canGoForward = browser.canGoForward.collectAsState().value,
                    extracting = extracting,
                    desktopMode = desktopMode,
                    onHome = { browser.goHome() },
                    onRefreshOrStop = { if (loading) browser.stop() else browser.reload() },
                    onFeedback = { showFeedback = true },
                    onBack = { browser.goBack() },
                    onForward = { browser.goForward() },
                    onMenu = { menuOpen = true },
                    onExtract = { browser.extractCurrent() },
                    onSubmitEdited = submitEdited,
                )
                if (loading) {
                    OfahProgressBar(
                        progress = progress.coerceIn(0f, 1f),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                        height = 3.dp,
                    )
                }
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    if (isAndroid) {
                        PlatformBrowserContent(
                            controller = browser,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        DesktopResultArea(
                            container = container,
                            strings = strings,
                            pageTitle = pageTitle,
                            pageInfo = pageInfo,
                            scanning = scanning,
                            progress = progress,
                            candidates = candidates,
                            extraction = extraction,
                            extracting = extracting,
                            extractError = extractError,
                            onOpenFormats = { showFormats = true },
                            onExtract = { browser.extractCurrent() },
                            onDownloadCandidate = { candidateToDownload = it },
                            onPreviewCandidate = { container.actions.openUrl(it.url) },
                        )
                    }

                    // Parsing pill (if the sheet was dismissed while yt-dlp is still working)
                    if (extracting && !showDownloadSheet && !showFormats) {
                        FloatingPill(
                            text = strings.parsingUrl,
                            loading = true,
                            onClick = { showDownloadSheet = true },
                            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp),
                        )
                    }

                    // Detected-media FAB: gray = nothing found yet, red = media detected
                    val mediaDetected = candidates.isNotEmpty() || extraction != null || extracting
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 16.dp, bottom = 18.dp)
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(if (mediaDetected) Brand.FabRed else Brand.FabGray)
                            .clickable(onClick = onFabClick),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (extracting && !showDownloadSheet) {
                            CircularProgressIndicator(Modifier.size(24.dp), color = Color.White, strokeWidth = 2.5.dp)
                        } else {
                            Icon(Icons.Rounded.Download, contentDescription = strings.download, tint = Color.White, modifier = Modifier.size(26.dp))
                        }
                    }
                }
            }
        }

        // ---- Overlays ------------------------------------------------------
        if (menuOpen) {
            val scrim = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.16f))
                    .clickable(interactionSource = scrim, indication = null, onClick = { menuOpen = false }),
            ) {
                BrowserMenuCard(
                    container = container,
                    strings = strings,
                    url = url,
                    pageTitle = pageTitle,
                    desktopMode = desktopMode,
                    onNewTab = {
                        menuOpen = false
                        browser.goHome()
                    },
                    onHistory = { menuOpen = false; showHistory = true },
                    onBookmarks = { menuOpen = false; showBookmarks = true },
                    onToggleDesktop = {
                        val next = !desktopMode
                        desktopMode = next
                        browser.setDesktopMode(next)
                    },
                    onSettings = { menuOpen = false; onOpenSettings() },
                    modifier = Modifier.align(Alignment.TopEnd).padding(top = 98.dp, end = 10.dp),
                )
            }
        }

        if (showDownloadSheet) {
            ParsingSheet(
                container = container,
                strings = strings,
                title = pageTitle.ifBlank { pageInfo.title.ifBlank { UrlUtils.hostLabel(url) } },
                extracting = extracting,
                extractError = extractError,
                candidates = candidates,
                onDismiss = { showDownloadSheet = false },
                onRetry = { browser.extractCurrent() },
                onDownloadCandidate = { c ->
                    showDownloadSheet = false
                    candidateToDownload = c
                },
                onPreviewCandidate = { c -> browser.load(c.url) },
                onRemoveCandidate = { c -> browser.removeCandidate(c.id) },
                onClearCandidates = { browser.clearCandidates() },
            )
        }

        extraction?.let { ext ->
            if (showFormats) {
                FormatPickerDialog(
                    container = container,
                    strings = strings,
                    result = ext,
                    onDismiss = { showFormats = false },
                    onSelectPlaylistEntry = { entryUrl -> browser.extractUrl(entryUrl) },
                    onBackToPage = {
                        browser.clearExtraction()
                        showFormats = false
                    },
                )
            }
        }

        candidateToDownload?.let { candidate ->
            DownloadCandidateDialog(
                container = container,
                strings = strings,
                candidate = candidate,
                onDismiss = { candidateToDownload = null },
            )
        }

        if (showHistory) {
            HistorySheet(
                container = container,
                strings = strings,
                entries = history,
                onOpen = { link ->
                    showHistory = false
                    browser.load(link)
                },
                onDismiss = { showHistory = false },
            )
        }

        if (showBookmarks) {
            BookmarksSheet(
                container = container,
                strings = strings,
                entries = bookmarks,
                onOpen = { link ->
                    showBookmarks = false
                    browser.load(link)
                },
                onDismiss = { showBookmarks = false },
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
}

// ---------------------------------------------------------------------------
// Home pieces
// ---------------------------------------------------------------------------

@Composable
private fun CircleIcon(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 34.dp,
    iconSize: Dp = 18.dp,
    enabled: Boolean = true,
) {
    val pal = OfahTheme.palette
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(pal.surfaceHi)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon,
            contentDescription = contentDescription,
            modifier = Modifier.size(iconSize),
            tint = if (enabled) pal.textSecondary else pal.textMuted.copy(alpha = 0.45f),
        )
    }
}

@Composable
private fun TabSquare(count: Int) {
    val pal = OfahTheme.palette
    val shape = RoundedCornerShape(6.dp)
    Box(
        modifier = Modifier.size(28.dp).clip(shape).border(1.5.dp, pal.textSecondary, shape),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            count.toString(),
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, fontSize = 13.sp),
            color = pal.text,
        )
    }
}

@Composable
private fun HomeTopBar(
    strings: Strings,
    onSearchClick: () -> Unit,
    onShowTutorial: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        TabSquare(0)
        Spacer(Modifier.weight(1f))
        CircleIcon(Icons.Rounded.Refresh, strings.searchShort, onClick = onSearchClick)
        CircleIcon(Icons.Rounded.HelpOutline, strings.howToDownload, onClick = onShowTutorial)
        CircleIcon(Icons.Rounded.Settings, strings.menuSettings, onClick = onOpenSettings)
    }
}

@Composable
private fun HomeSearchField(
    value: String,
    placeholder: String,
    onValueChange: (String) -> Unit,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pal = OfahTheme.palette
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = modifier
            .clip(shape)
            .background(pal.surfaceHi)
            .padding(start = 16.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.weight(1f).padding(vertical = 15.dp),
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = pal.text, fontSize = 15.sp),
            cursorBrush = SolidColor(Brand.Blue),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Go),
            keyboardActions = KeyboardActions(onGo = { onSubmit() }, onSearch = { onSubmit() }, onDone = { onSubmit() }),
            decorationBox = { inner ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty()) {
                        Text(
                            placeholder,
                            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp),
                            color = pal.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    inner()
                }
            },
        )
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .clickable(onClick = onSubmit),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = placeholder, tint = Brand.Blue, modifier = Modifier.size(21.dp))
        }
    }
}

@Composable
private fun ShortcutCell(shortcut: Shortcut, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val pal = OfahTheme.palette
    Column(
        modifier = modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick).padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier.size(50.dp).clip(CircleShape).background(shortcut.color),
            contentAlignment = Alignment.Center,
        ) {
            if (shortcut.icon != null) {
                Icon(shortcut.icon, contentDescription = shortcut.label, tint = Color.White, modifier = Modifier.size(24.dp))
            } else {
                Text(
                    shortcut.letter ?: "?",
                    color = Color.White,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold, fontSize = 20.sp),
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            shortcut.label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
            color = pal.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun HomeSectionTitle(title: String) {
    Text(
        title,
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontSize = 13.5.sp),
        color = OfahTheme.palette.textSecondary,
        modifier = Modifier.padding(top = 6.dp, bottom = 6.dp),
    )
}

@Composable
private fun HomeLinkRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    trailing: (@Composable () -> Unit)? = null,
) {
    val pal = OfahTheme.palette
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(32.dp).clip(CircleShape).background(pal.surfaceHi), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = Brand.MutedIcon, modifier = Modifier.size(17.dp))
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium, fontSize = 14.sp), color = pal.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = pal.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (trailing != null) trailing()
    }
}

// ---------------------------------------------------------------------------
// Page top bar (two compact rows: tab/home/url/feedback + back/forward/menu)
// ---------------------------------------------------------------------------

@Composable
private fun PageTopBar(
    container: AppContainer,
    strings: Strings,
    url: String,
    pageTitle: String,
    loading: Boolean,
    canGoBack: Boolean,
    canGoForward: Boolean,
    extracting: Boolean,
    desktopMode: Boolean,
    onHome: () -> Unit,
    onRefreshOrStop: () -> Unit,
    onFeedback: () -> Unit,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onMenu: () -> Unit,
    onExtract: () -> Unit,
    onSubmitEdited: (String) -> Unit,
) {
    val pal = OfahTheme.palette
    val browser = container.browser
    val isAndroid = container.actions.isAndroid
    var editing by remember { mutableStateOf(false) }
    var edited by remember { mutableStateOf(url) }
    LaunchedEffect(url) {
        edited = url
        editing = false
    }
    Column(Modifier.fillMaxWidth().padding(start = 12.dp, end = 8.dp, top = 8.dp, bottom = 6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            TabSquare(1)
            CircleIcon(Icons.Rounded.Home, strings.home, onClick = onHome, size = 32.dp, iconSize = 17.dp)
            if (editing) {
                val shape = RoundedCornerShape(50)
                Row(
                    modifier = Modifier.weight(1f).clip(shape).background(pal.surfaceHi).padding(start = 12.dp, end = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BasicTextField(
                        value = edited,
                        onValueChange = { edited = it },
                        modifier = Modifier.weight(1f).padding(vertical = 8.dp),
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodySmall.copy(color = pal.text, fontSize = 13.sp),
                        cursorBrush = SolidColor(Brand.Blue),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Go),
                        keyboardActions = KeyboardActions(onGo = { onSubmitEdited(edited) }, onDone = { onSubmitEdited(edited) }),
                    )
                    IconButton(onClick = { onSubmitEdited(edited) }, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = strings.go, tint = Brand.Blue, modifier = Modifier.size(17.dp))
                    }
                    IconButton(onClick = { editing = false; edited = url }, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = strings.cancel, tint = pal.textSecondary, modifier = Modifier.size(16.dp))
                    }
                }
            } else {
                val shape = RoundedCornerShape(50)
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(shape)
                        .background(pal.surfaceHi)
                        .clickable { edited = url; editing = true }
                        .padding(start = 13.dp, end = 3.dp, top = 2.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        UrlUtils.hostLabel(url),
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold, fontSize = 13.5.sp),
                        color = pal.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Box(
                        modifier = Modifier.size(28.dp).clip(CircleShape).clickable(onClick = onRefreshOrStop),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            if (loading) Icons.Rounded.Close else Icons.Rounded.Refresh,
                            contentDescription = if (loading) strings.stop else strings.refresh,
                            tint = pal.textSecondary,
                            modifier = Modifier.size(17.dp),
                        )
                    }
                }
            }
            CircleIcon(Icons.Rounded.Feedback, strings.feedbackLabel, onClick = onFeedback, size = 32.dp, iconSize = 17.dp)
        }
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            CircleIcon(Icons.AutoMirrored.Rounded.ArrowBack, strings.back, onClick = onBack, enabled = canGoBack, size = 32.dp, iconSize = 17.dp)
            CircleIcon(Icons.AutoMirrored.Rounded.ArrowForward, strings.forward, onClick = onForward, enabled = canGoForward, size = 32.dp, iconSize = 17.dp)
            Text(
                pageTitle.ifBlank { UrlUtils.hostLabel(url) },
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium, fontSize = 12.5.sp),
                color = pal.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(start = 4.dp, end = 4.dp),
            )
            if (!isAndroid) {
                GradientButton(
                    text = if (extracting) strings.parsingUrl else strings.extractWithYtDlp,
                    onClick = onExtract,
                    icon = Icons.Rounded.AutoAwesome,
                    loading = extracting,
                    enabled = !extracting && url.isNotBlank(),
                    contentPadding = PaddingValues(horizontal = 11.dp, vertical = 7.dp),
                    fontSize = 12.sp,
                )
            }
            CircleIcon(Icons.Rounded.MoreVert, strings.menuSettings, onClick = onMenu, size = 32.dp, iconSize = 18.dp)
        }
    }
}

// ---------------------------------------------------------------------------
// 3-dot menu
// ---------------------------------------------------------------------------

@Composable
private fun BrowserMenuCard(
    container: AppContainer,
    strings: Strings,
    url: String,
    pageTitle: String,
    desktopMode: Boolean,
    onNewTab: () -> Unit,
    onHistory: () -> Unit,
    onBookmarks: () -> Unit,
    onToggleDesktop: () -> Unit,
    onSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pal = OfahTheme.palette
    val bookmarks by container.bookmarks.collectAsState()
    val existingBookmark = bookmarks.firstOrNull { it.url == url }
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier = modifier
            .width(252.dp)
            .shadow(16.dp, shape)
            .clip(shape)
            .background(pal.surface)
            .border(1.dp, pal.border, shape)
            .padding(vertical = 6.dp),
    ) {
        MenuRow(Icons.Rounded.Add, strings.menuNewTab, onClick = onNewTab)
        MenuRow(Icons.Rounded.Share, strings.menuShare, onClick = {
            container.actions.shareText(url)
        })
        MenuRow(Icons.Rounded.History, strings.menuHistory, onClick = onHistory)
        MenuRow(Icons.Rounded.ContentCopy, strings.menuCopyLink, onClick = {
            container.actions.copyText(url)
            container.toast(strings.linkCopied)
        })
        MenuRow(Icons.Rounded.Bookmarks, strings.menuBookmarks, onClick = onBookmarks)
        MenuRow(
            icon = if (existingBookmark != null) Icons.Rounded.Star else Icons.Rounded.StarBorder,
            label = if (existingBookmark != null) strings.menuRemoveBookmark else strings.menuAddBookmark,
            onClick = {
                if (existingBookmark != null) {
                    container.removeBookmark(existingBookmark.id)
                    container.toast(strings.bookmarkRemoved)
                } else {
                    container.addBookmark(url, pageTitle.ifBlank { UrlUtils.hostLabel(url) })
                    container.toast(strings.bookmarkAdded)
                }
            },
        )
        MenuRow(
            icon = Icons.Rounded.Computer,
            label = strings.menuDesktopSite,
            onClick = onToggleDesktop,
            trailing = { BlueCheckbox(checked = desktopMode) },
        )
        MenuRow(Icons.Rounded.Group, strings.menuShareFriends, onClick = {
            container.actions.shareText(strings.shareFriendsMessage)
        })
        MenuRow(Icons.Rounded.Settings, strings.menuSettings, onClick = onSettings)
    }
}

@Composable
private fun MenuRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    trailing: (@Composable () -> Unit)? = null,
) {
    val pal = OfahTheme.palette
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 15.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = Brand.MutedIcon, modifier = Modifier.size(19.dp))
        Spacer(Modifier.width(12.dp))
        Text(
            label,
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium, fontSize = 14.sp),
            color = pal.text,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (trailing != null) trailing()
    }
}

// ---------------------------------------------------------------------------
// Sheets: history, bookmarks, parsing / detected candidates
// ---------------------------------------------------------------------------

@Composable
private fun SheetTitleRow(title: String, onDismiss: () -> Unit, trailing: (@Composable () -> Unit)? = null) {
    val pal = OfahTheme.palette
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 18.dp, end = 8.dp, top = 4.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            title,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold, fontSize = 18.sp),
            color = pal.text,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (trailing != null) trailing()
        IconButton(onClick = onDismiss) {
            Icon(Icons.Rounded.Close, contentDescription = null, tint = pal.textSecondary)
        }
    }
}

@Composable
private fun SheetLinkRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    trailing: (@Composable () -> Unit)? = null,
) {
    val pal = OfahTheme.palette
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick).padding(vertical = 8.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(34.dp).clip(CircleShape).background(pal.surfaceHi), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = Brand.MutedIcon, modifier = Modifier.size(17.dp))
        }
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium, fontSize = 14.sp), color = pal.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = pal.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (trailing != null) trailing()
    }
}

@Composable
private fun HistorySheet(
    container: AppContainer,
    strings: Strings,
    entries: List<HistoryEntry>,
    onOpen: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val pal = OfahTheme.palette
    OfahBottomSheet(onDismiss = onDismiss) {
        SheetTitleRow(
            title = strings.historyTitle,
            onDismiss = onDismiss,
            trailing = if (entries.isNotEmpty()) {
                {
                    SoftButton(
                        text = strings.clearAll,
                        onClick = {
                            container.clearHistory()
                            container.toast(strings.historyCleared)
                        },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        fontSize = 12.sp,
                    )
                }
            } else null,
        )
        if (entries.isEmpty()) {
            Column(Modifier.fillMaxWidth().padding(vertical = 34.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(38.dp), tint = Brand.MutedIcon)
                Spacer(Modifier.height(10.dp))
                Text(strings.noHistory, style = MaterialTheme.typography.titleMedium, color = pal.textSecondary)
                Spacer(Modifier.height(4.dp))
                Text(strings.noHistoryHint, style = MaterialTheme.typography.bodySmall, color = pal.textMuted)
            }
        } else {
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp)
                    .padding(bottom = 14.dp),
            ) {
                entries.forEach { entry ->
                    SheetLinkRow(
                        icon = Icons.Rounded.History,
                        title = entry.title.ifBlank { UrlUtils.hostLabel(entry.url) },
                        subtitle = entry.url,
                        onClick = { onOpen(entry.url) },
                    )
                    Hairline()
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun BookmarksSheet(
    container: AppContainer,
    strings: Strings,
    entries: List<Bookmark>,
    onOpen: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val pal = OfahTheme.palette
    OfahBottomSheet(onDismiss = onDismiss) {
        SheetTitleRow(title = strings.bookmarks, onDismiss = onDismiss)
        if (entries.isEmpty()) {
            Column(Modifier.fillMaxWidth().padding(vertical = 34.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Rounded.StarBorder, contentDescription = null, modifier = Modifier.size(38.dp), tint = Brand.MutedIcon)
                Spacer(Modifier.height(10.dp))
                Text(strings.noBookmarks, style = MaterialTheme.typography.titleMedium, color = pal.textSecondary)
            }
        } else {
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp)
                    .padding(bottom = 14.dp),
            ) {
                entries.forEach { bm ->
                    SheetLinkRow(
                        icon = Icons.Rounded.Star,
                        title = bm.title.ifBlank { UrlUtils.hostLabel(bm.url) },
                        subtitle = bm.url,
                        onClick = { onOpen(bm.url) },
                        trailing = {
                            IconButton(onClick = { container.removeBookmark(bm.id) }, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Rounded.Delete, contentDescription = strings.removeBookmark, tint = pal.textMuted, modifier = Modifier.size(17.dp))
                            }
                        },
                    )
                    Hairline()
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun ParsingSheet(
    container: AppContainer,
    strings: Strings,
    title: String,
    extracting: Boolean,
    extractError: String?,
    candidates: List<MediaCandidate>,
    onDismiss: () -> Unit,
    onRetry: () -> Unit,
    onDownloadCandidate: (MediaCandidate) -> Unit,
    onPreviewCandidate: (MediaCandidate) -> Unit,
    onRemoveCandidate: (MediaCandidate) -> Unit,
    onClearCandidates: () -> Unit,
) {
    val pal = OfahTheme.palette
    OfahBottomSheet(onDismiss = onDismiss) {
        SheetTitleRow(title = title, onDismiss = onDismiss)
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp),
        ) {
            // "Parsing URL" row with blue spinner, like the reference picker
            if (extracting || (extractError == null && candidates.isEmpty())) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircularProgressIndicator(Modifier.size(18.dp), color = Brand.Blue, strokeWidth = 2.2.dp)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        strings.parsingUrl,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontSize = 15.sp),
                        color = pal.text,
                    )
                }
            }
            extractError?.takeIf { !extracting }?.let { err ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = pal.danger, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text(strings.extractFailed, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontSize = 13.5.sp), color = pal.danger)
                        Text(err, style = MaterialTheme.typography.bodySmall, color = pal.textMuted, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                    Spacer(Modifier.width(8.dp))
                    SoftButton(text = strings.retry, onClick = onRetry, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp), fontSize = 12.sp)
                }
            }
            if (candidates.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        strings.detectedMedia,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontSize = 14.sp),
                        color = Brand.Blue,
                        modifier = Modifier.weight(1f),
                    )
                    Text(strings.filesCount(candidates.size), style = MaterialTheme.typography.labelSmall, color = pal.textMuted)
                    Spacer(Modifier.width(8.dp))
                    SoftButton(text = strings.clear, onClick = onClearCandidates, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp), fontSize = 11.sp)
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    candidates.forEach { candidate ->
                        CandidateCard(
                            container = container,
                            strings = strings,
                            candidate = candidate,
                            onDownload = { onDownloadCandidate(candidate) },
                            onPreview = { onPreviewCandidate(candidate) },
                            onRemove = { onRemoveCandidate(candidate) },
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 8.dp)) {
            SoftButton(
                text = strings.close,
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(vertical = 11.dp),
            )
        }
        Spacer(Modifier.height(4.dp))
    }
}

// ---------------------------------------------------------------------------
// Desktop results area (HTTP scanner + yt-dlp extraction results)
// ---------------------------------------------------------------------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DesktopResultArea(
    container: AppContainer,
    strings: Strings,
    pageTitle: String,
    pageInfo: PageInfo,
    scanning: Boolean,
    progress: Float,
    candidates: List<MediaCandidate>,
    extraction: ExtractionResult?,
    extracting: Boolean,
    extractError: String?,
    onOpenFormats: () -> Unit,
    onExtract: () -> Unit,
    onDownloadCandidate: (MediaCandidate) -> Unit,
    onPreviewCandidate: (MediaCandidate) -> Unit,
) {
    val pal = OfahTheme.palette
    val browser = container.browser
    val scroll = rememberScrollState()
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(scroll).padding(horizontal = 14.dp).padding(top = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Page info card
        GlassCard(contentPadding = PaddingValues(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconDisc(Icons.Rounded.Public, size = 44.dp, iconSize = 22.dp, brush = Brush.linearGradient(Brand.GradientPrimary))
                Spacer(Modifier.width(11.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        pageInfo.title.ifBlank { pageTitle.ifBlank { strings.loading } },
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        pageInfo.url.ifBlank { browser.url.value },
                        style = MaterialTheme.typography.bodySmall,
                        color = pal.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(8.dp))
                if (scanning) {
                    CircularProgressIndicator(Modifier.size(20.dp), color = Brand.Blue, strokeWidth = 2.5.dp)
                }
            }
            pageInfo.description?.takeIf { it.isNotBlank() }?.let { desc ->
                Spacer(Modifier.height(8.dp))
                Text(desc, style = MaterialTheme.typography.bodyMedium, color = pal.textSecondary, maxLines = 3, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.height(10.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SoftButton(
                    text = strings.openInSystemBrowser,
                    onClick = { container.actions.openUrl(browser.url.value) },
                    icon = Icons.Rounded.OpenInBrowser,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    fontSize = 12.5.sp,
                )
                SoftButton(
                    text = if (scanning) strings.scanningPage else strings.scanPage,
                    onClick = { browser.scanCurrent() },
                    icon = Icons.Rounded.Search,
                    enabled = !scanning,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    fontSize = 12.5.sp,
                )
                GradientButton(
                    text = if (extracting) strings.parsingUrl else strings.extractWithYtDlp,
                    onClick = onExtract,
                    icon = Icons.Rounded.AutoAwesome,
                    loading = extracting,
                    enabled = !extracting,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    fontSize = 12.5.sp,
                )
            }
        }

        if (scanning) {
            Column {
                OfahProgressBar(progress = progress, modifier = Modifier.fillMaxWidth(), height = 4.dp, indeterminate = progress <= 0f)
                Spacer(Modifier.height(6.dp))
                Text(strings.scanningPage, style = MaterialTheme.typography.bodySmall, color = pal.textMuted)
            }
        }

        // Extraction result
        when {
            extracting -> {
                GlassCard(borderColor = Brand.Blue.copy(alpha = 0.45f), color = Brand.Blue.copy(alpha = 0.06f), contentPadding = PaddingValues(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(Modifier.size(20.dp), color = Brand.Blue, strokeWidth = 2.5.dp)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(strings.parsingUrl, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            Text(strings.ytDlpReadyHint, style = MaterialTheme.typography.bodySmall, color = pal.textMuted)
                        }
                    }
                }
            }
            extraction != null -> {
                val count = if (extraction.isPlaylist) extraction.entries.size else extraction.formats.size
                val label = if (extraction.isPlaylist) strings.playlistCount(count) else strings.formatsFound(count)
                GlassCard(
                    onClick = onOpenFormats,
                    borderColor = Brand.Blue.copy(alpha = 0.5f),
                    color = Brand.Blue.copy(alpha = 0.06f),
                    contentPadding = PaddingValues(14.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconDisc(Icons.Rounded.AutoAwesome, size = 42.dp, iconSize = 21.dp, brush = Brush.linearGradient(Brand.GradientPrimary))
                        Spacer(Modifier.width(11.dp))
                        Column(Modifier.weight(1f)) {
                            Text(extraction.title.ifBlank { strings.unknown }, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.height(2.dp))
                            Text(label, style = MaterialTheme.typography.bodySmall, color = pal.textSecondary)
                        }
                        Spacer(Modifier.width(8.dp))
                        GradientButton(text = strings.showResults, onClick = onOpenFormats, icon = Icons.Rounded.Download, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 9.dp), fontSize = 12.5.sp)
                    }
                }
            }
            extractError != null -> {
                GlassCard(borderColor = pal.danger.copy(alpha = 0.45f), color = pal.danger.copy(alpha = 0.06f), contentPadding = PaddingValues(14.dp)) {
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(Icons.Rounded.ErrorOutline, null, Modifier.size(20.dp), tint = pal.danger)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(strings.extractFailed, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = pal.danger)
                            Spacer(Modifier.height(2.dp))
                            Text(extractError, style = MaterialTheme.typography.bodySmall, color = pal.textSecondary, maxLines = 3, overflow = TextOverflow.Ellipsis)
                        }
                        Spacer(Modifier.width(8.dp))
                        SoftButton(text = strings.retry, onClick = onExtract, icon = Icons.Rounded.Refresh, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp), fontSize = 12.5.sp)
                    }
                }
            }
        }

        // Detected media list
        Column {
            SectionHeader(strings.detectedMedia, trailing = {
                if (candidates.isNotEmpty()) {
                    Text(strings.filesCount(candidates.size), style = MaterialTheme.typography.labelMedium, color = pal.textMuted)
                }
            })
            Spacer(Modifier.height(8.dp))
            if (candidates.isEmpty()) {
                if (!scanning) {
                    GlassCard(color = pal.surfaceSunken, borderColor = Color.Transparent, contentPadding = PaddingValues(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Search, null, Modifier.size(20.dp), tint = pal.textMuted)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(strings.noMediaFound, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                Text(strings.noMediaHint, style = MaterialTheme.typography.bodySmall, color = pal.textMuted)
                            }
                        }
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    candidates.forEach { candidate ->
                        CandidateCard(
                            container = container,
                            strings = strings,
                            candidate = candidate,
                            onDownload = { onDownloadCandidate(candidate) },
                            onPreview = { onPreviewCandidate(candidate) },
                            onRemove = { browser.removeCandidate(candidate.id) },
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(74.dp))
    }
}

// ---------------------------------------------------------------------------
// Candidate card (direct files / HLS / DASH)
// ---------------------------------------------------------------------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CandidateCard(
    container: AppContainer,
    strings: Strings,
    candidate: MediaCandidate,
    onDownload: () -> Unit,
    onPreview: () -> Unit,
    onRemove: (() -> Unit)? = null,
) {
    val pal = OfahTheme.palette
    GlassCard(contentPadding = PaddingValues(12.dp), shape = RoundedCornerShape(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconDisc(
                icon = iconForKind(candidate.kind),
                size = 42.dp,
                iconSize = 21.dp,
                brush = Brush.linearGradient(gradientForKind(candidate.kind)),
            )
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    candidate.pageTitle ?: candidate.title.ifBlank { strings.unknown },
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Pill(strings.kindLabel(candidate.kind), colorForKind(candidate.kind))
                    if (candidate.variants.isNotEmpty()) {
                        Pill(strings.variantsCount(candidate.variants.size), Brand.Blue)
                    }
                    candidate.height?.let { Pill(ltrIsolate("${it}p"), pal.textSecondary) }
                    candidate.ext?.takeIf { it.isNotBlank() }?.let { Pill(it.uppercase(), pal.textSecondary) }
                    candidate.sizeBytes?.let { Pill(ltrIsolate(Fmt.bytes(it)), pal.textSecondary) }
                    candidate.durationSec.takeIf { it > 0 }?.let { Pill(ltrIsolate(Fmt.duration(it)), pal.textSecondary) }
                    candidate.site?.takeIf { it.isNotBlank() }?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = pal.textMuted, maxLines = 1) }
                }
            }
            if (onRemove != null) {
                IconButton(onClick = onRemove, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = strings.remove, tint = pal.textMuted, modifier = Modifier.size(17.dp))
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(candidate.url, style = MaterialTheme.typography.bodySmall, color = pal.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            GradientButton(
                text = strings.download,
                onClick = onDownload,
                icon = Icons.Rounded.Download,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(vertical = 9.dp),
                fontSize = 13.sp,
            )
            SoftButton(
                text = strings.preview,
                onClick = onPreview,
                icon = Icons.Rounded.PlayArrow,
                modifier = Modifier.weight(0.9f),
                contentPadding = PaddingValues(vertical = 9.dp),
                fontSize = 13.sp,
            )
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(pal.surfaceHi)
                    .clickable {
                        container.actions.copyText(candidate.url)
                        container.toast(strings.linkCopied)
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = strings.copyLink, tint = pal.textSecondary, modifier = Modifier.size(17.dp))
            }
        }
    }
}
