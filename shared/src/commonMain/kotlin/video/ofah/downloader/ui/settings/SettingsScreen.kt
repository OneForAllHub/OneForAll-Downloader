package video.ofah.downloader.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Feedback
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import video.ofah.downloader.data.AppContainer
import video.ofah.downloader.i18n.AppLinks
import video.ofah.downloader.i18n.Strings
import video.ofah.downloader.model.AppLanguage
import video.ofah.downloader.model.ThemeMode
import video.ofah.downloader.ui.components.GradientButton
import video.ofah.downloader.ui.components.Hairline
import video.ofah.downloader.ui.components.InfoDialog
import video.ofah.downloader.ui.components.OfahDialog
import video.ofah.downloader.ui.components.OfahProgressBar
import video.ofah.downloader.ui.components.OfahSwitch
import video.ofah.downloader.ui.components.OfahTextField
import video.ofah.downloader.ui.components.PinSetupDialog
import video.ofah.downloader.ui.components.PinVerifyDialog
import video.ofah.downloader.ui.components.Pill
import video.ofah.downloader.ui.components.RadioMark
import video.ofah.downloader.ui.components.SoftButton
import video.ofah.downloader.ui.theme.Brand
import video.ofah.downloader.ui.theme.OfahTheme
import video.ofah.downloader.ui.theme.OfahTheme.palette

@Composable
fun SettingsScreen(
    container: AppContainer,
    strings: Strings,
    onBack: () -> Unit,
    onShowTutorial: () -> Unit,
    onShowIntro: () -> Unit = {},
) {
    val pal = OfahTheme.palette
    val scope = rememberCoroutineScope()
    val settings by container.settings.collectAsState()
    val toolStatus by container.ytdlp.status.collectAsState()
    val isAndroid = container.actions.isAndroid

    var updating by remember { mutableStateOf(false) }
    var showPinSetup by remember { mutableStateOf(false) }
    var showPinVerify by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showThemeDialog by remember { mutableStateOf(false) }
    var showProxyDialog by remember { mutableStateOf(false) }
    var proxyDraft by remember { mutableStateOf("") }
    var showFeedback by remember { mutableStateOf(false) }
    var showPrivacy by remember { mutableStateOf(false) }
    var showAbout by remember { mutableStateOf(false) }

    val qualityOptions = listOf(
        "best" to strings.qualityBest,
        "1080" to strings.quality1080,
        "720" to strings.quality720,
        "480" to strings.quality480,
        "audio" to strings.qualityAudio,
    )
    val audioOptions = listOf("mp3" to "MP3", "m4a" to "M4A")
    val engineOptions = listOf(
        "google" to strings.searchEngineName("google"),
        "bing" to strings.searchEngineName("bing"),
        "duckduckgo" to strings.searchEngineName("duckduckgo"),
    )
    val languageOptions = listOf("fa" to strings.persianLabel, "en" to strings.englishLabel)
    val themeOptions = listOf("light" to strings.themeLight, "dark" to strings.themeDark, "system" to strings.themeSystem)
    val currentLanguageValue = if (settings.language == AppLanguage.FA) "fa" else "en"
    val currentThemeValue = when (settings.theme) {
        ThemeMode.LIGHT -> "light"
        ThemeMode.DARK -> "dark"
        ThemeMode.SYSTEM -> "system"
    }
    val folder = settings.downloadDir ?: container.paths.defaultDownloadDir

    Column(Modifier.fillMaxSize().background(pal.bg)) {
        // ---- Top bar with back arrow -------------------------------------
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 4.dp, end = 12.dp, top = 6.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back, tint = pal.text, modifier = Modifier.size(23.dp))
            }
            Spacer(Modifier.width(2.dp))
            Text(
                strings.settingsTitle,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold, fontSize = 19.sp),
                color = pal.text,
            )
        }
        Hairline()

        Column(
            modifier = Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()),
        ) {
            Column(
                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth().align(Alignment.CenterHorizontally).padding(bottom = 18.dp),
            ) {
                // ================= Download =================================
                SettingsSectionLabel(strings.settingsDownloadSection)
                SettingsRow(
                    title = strings.downloadLocationLabel,
                    subtitle = folder,
                    trailing = if (!isAndroid) {
                        {
                            SoftButton(
                                text = strings.change,
                                onClick = {
                                    container.actions.chooseDirectory(folder)?.let { picked ->
                                        if (picked.isNotBlank()) container.updateSettings { it.copy(downloadDir = picked) }
                                    }
                                },
                                contentPadding = PaddingValues(horizontal = 11.dp, vertical = 6.dp),
                                fontSize = 12.sp,
                            )
                        }
                    } else null,
                )
                if (!isAndroid && settings.downloadDir != null) {
                    Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 0.dp)) {
                        Text(
                            strings.defaultFolder,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, fontSize = 12.5.sp),
                            color = Brand.Blue,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { container.updateSettings { it.copy(downloadDir = null) } }
                                .padding(vertical = 4.dp),
                        )
                    }
                }
                Hairline()
                SettingsRow(
                    title = strings.wifiOnlyLabel,
                    trailing = {
                        OfahSwitch(checked = settings.wifiOnly, onCheckedChange = { v ->
                            container.updateSettings { it.copy(wifiOnly = v) }
                        })
                    },
                )
                if (isAndroid) {
                    Hairline()
                    SettingsRow(
                        title = strings.syncToGalleryLabel,
                        trailing = {
                            OfahSwitch(checked = settings.syncToGallery, onCheckedChange = { v ->
                                container.updateSettings { it.copy(syncToGallery = v) }
                            })
                        },
                    )
                }
                Hairline()
                SettingsRow(
                    title = strings.maxConcurrentLabel,
                    subtitle = strings.maxConcurrentHint,
                    trailing = {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StepButton(Icons.Rounded.Remove, enabled = settings.maxConcurrent > 1) {
                                container.updateSettings { it.copy(maxConcurrent = (it.maxConcurrent - 1).coerceIn(1, 6)) }
                            }
                            Text(
                                settings.maxConcurrent.toString(),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = pal.text,
                                modifier = Modifier.width(18.dp),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            )
                            StepButton(Icons.Rounded.Add, enabled = settings.maxConcurrent < 6) {
                                container.updateSettings { it.copy(maxConcurrent = (it.maxConcurrent + 1).coerceIn(1, 6)) }
                            }
                        }
                    },
                )
                Hairline()
                SettingsRow(
                    title = strings.defaultQualityLabel,
                    trailing = {
                        BlueDropdown(
                            value = settings.defaultQuality,
                            options = qualityOptions,
                            onSelect = { v -> container.updateSettings { it.copy(defaultQuality = v) } },
                        )
                    },
                )
                Hairline()
                SettingsRow(
                    title = strings.audioFormatLabel,
                    trailing = {
                        BlueDropdown(
                            value = settings.audioFormat.lowercase(),
                            options = audioOptions,
                            onSelect = { v -> container.updateSettings { it.copy(audioFormat = v) } },
                        )
                    },
                )
                if (isAndroid) {
                    Text(
                        strings.androidFolderNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = pal.textMuted,
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 4.dp),
                    )
                }

                // ================= Browser ==================================
                SettingsSectionLabel(strings.settingsBrowserSection)
                SettingsRow(
                    title = strings.blockAdsLabel,
                    trailing = {
                        OfahSwitch(checked = settings.blockAds, onCheckedChange = { v ->
                            container.updateSettings { it.copy(blockAds = v) }
                        })
                    },
                )
                Hairline()
                SettingsRow(
                    title = strings.recentSitesLabel,
                    trailing = {
                        OfahSwitch(checked = settings.recentSites, onCheckedChange = { v ->
                            container.updateSettings { it.copy(recentSites = v) }
                        })
                    },
                )
                Hairline()
                SettingsRow(
                    title = strings.searchEngineLabel,
                    trailing = {
                        BlueDropdown(
                            value = settings.searchEngine,
                            options = engineOptions,
                            onSelect = { v -> container.updateSettings { it.copy(searchEngine = v) } },
                        )
                    },
                )
                Hairline()
                SettingsRow(
                    title = strings.clearCacheLabel,
                    onClick = {
                        container.browser.clearCache()
                        container.toast(strings.cacheCleared)
                    },
                )
                Hairline()
                SettingsRow(
                    title = strings.clearBrowserHistoryLabel,
                    onClick = {
                        container.clearHistory()
                        container.toast(strings.historyCleared)
                    },
                )
                Hairline()
                SettingsRow(
                    title = strings.clearCookiesLabel,
                    onClick = {
                        container.browser.clearCookies()
                        container.toast(strings.cookiesCleared)
                    },
                )

                // ================= General Settings =========================
                SettingsSectionLabel(strings.settingsGeneralSection)
                SettingsRow(
                    title = strings.languageOptionsLabel,
                    trailing = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                if (settings.language == AppLanguage.FA) strings.persianLabel else strings.englishLabel,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold, fontSize = 13.5.sp),
                                color = Brand.Blue,
                            )
                            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = Brand.Blue, modifier = Modifier.size(17.dp))
                        }
                    },
                    onClick = { showLanguageDialog = true },
                )
                Hairline()
                SettingsRow(
                    title = strings.themeDialogTitle,
                    trailing = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                when (settings.theme) {
                                    ThemeMode.LIGHT -> strings.themeLight
                                    ThemeMode.DARK -> strings.themeDark
                                    ThemeMode.SYSTEM -> strings.themeSystem
                                },
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold, fontSize = 13.5.sp),
                                color = Brand.Blue,
                            )
                            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = Brand.Blue, modifier = Modifier.size(17.dp))
                        }
                    },
                    onClick = { showThemeDialog = true },
                )
                Hairline()
                SettingsRow(
                    title = strings.proxyLabel,
                    subtitle = settings.proxy.ifBlank { strings.proxyNone },
                    trailing = {
                        SoftButton(
                            text = strings.change,
                            onClick = {
                                proxyDraft = settings.proxy
                                showProxyDialog = true
                            },
                            contentPadding = PaddingValues(horizontal = 11.dp, vertical = 6.dp),
                            fontSize = 12.sp,
                        )
                    },
                )
                Hairline()
                SettingsRow(
                    title = strings.vaultPinLabel,
                    subtitle = if (container.isVaultConfigured()) strings.vaultPinSetLabel else strings.vaultPinNotSetLabel,
                    trailing = {
                        SoftButton(
                            text = if (container.isVaultConfigured()) strings.change else strings.setupVaultPin,
                            onClick = { if (container.isVaultConfigured()) showPinVerify = true else showPinSetup = true },
                            icon = Icons.Rounded.Lock,
                            contentPadding = PaddingValues(horizontal = 11.dp, vertical = 6.dp),
                            fontSize = 12.sp,
                        )
                    },
                )

                // ================= Engine & tools ===========================
                SettingsSectionLabel(strings.settingsEngineSection)
                SettingsRow(
                    title = strings.ytDlpLabel,
                    subtitle = when {
                        toolStatus.provisioning -> strings.statusProvisioning
                        toolStatus.ytDlpAvailable -> toolStatus.ytDlpVersion?.let { "v$it" } ?: strings.statusReady
                        else -> strings.statusMissing
                    },
                    trailing = {
                        if (toolStatus.provisioning) {
                            CircularProgressIndicator(Modifier.size(18.dp), color = Brand.Blue, strokeWidth = 2.dp)
                        } else {
                            Pill(
                                text = if (toolStatus.ytDlpAvailable) strings.statusReady else strings.statusMissing,
                                color = if (toolStatus.ytDlpAvailable) Brand.Mint else pal.danger,
                            )
                        }
                    },
                )
                Hairline()
                SettingsRow(
                    title = strings.ffmpegLabel,
                    subtitle = if (toolStatus.ffmpegAvailable) strings.statusReady else strings.statusMissing,
                    trailing = {
                        Pill(
                            text = if (toolStatus.ffmpegAvailable) strings.statusReady else strings.statusMissing,
                            color = if (toolStatus.ffmpegAvailable) Brand.Mint else pal.danger,
                        )
                    },
                )
                if (toolStatus.provisioning) {
                    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                        OfahProgressBar(progress = toolStatus.progress, modifier = Modifier.fillMaxWidth(), height = 5.dp, indeterminate = toolStatus.progress <= 0f)
                        Spacer(Modifier.height(6.dp))
                        Text(strings.statusProvisioning, style = MaterialTheme.typography.bodySmall, color = pal.textMuted)
                    }
                }
                toolStatus.error?.takeIf { !toolStatus.provisioning && it.isNotBlank() }?.let { err ->
                    Text(
                        err,
                        style = MaterialTheme.typography.bodySmall,
                        color = pal.danger,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                    )
                }
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
                    Text(
                        if (isAndroid) strings.ytDlpAndroidHint else strings.ytDlpDesktopHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = pal.textMuted,
                    )
                    if (!isAndroid) {
                        Spacer(Modifier.height(3.dp))
                        Text(container.paths.toolsDir, style = MaterialTheme.typography.bodySmall, color = pal.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        GradientButton(
                            text = if (updating || toolStatus.provisioning) strings.updatingYtDlp else strings.updateYtDlp,
                            onClick = {
                                if (updating || toolStatus.provisioning) return@GradientButton
                                updating = true
                                scope.launch {
                                    val res = container.ytdlp.update()
                                    updating = false
                                    container.toast(if (res.success) strings.msgUpdated(res.message) else strings.msgUpdateFailed(res.message))
                                }
                            },
                            icon = Icons.Rounded.Refresh,
                            loading = updating || toolStatus.provisioning,
                            enabled = !updating && !toolStatus.provisioning,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 9.dp),
                            fontSize = 13.sp,
                        )
                        SoftButton(
                            text = strings.recheckTools,
                            onClick = { scope.launch { container.ytdlp.refreshStatus() } },
                            enabled = !toolStatus.provisioning,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 9.dp),
                            fontSize = 13.sp,
                        )
                    }
                }

                // ================= Help =====================================
                SettingsSectionLabel(strings.settingsHelpSection)
                SettingsRow(
                    title = strings.howToDownload,
                    onClick = onShowTutorial,
                )
                Hairline()
                SettingsRow(
                    title = strings.introShowAgainLabel,
                    onClick = onShowIntro,
                )
                Hairline()
                SettingsRow(
                    title = strings.introStarLabel,
                    subtitle = AppLinks.GITHUB_REPO_DISPLAY,
                    trailing = {
                        SoftButton(
                            text = strings.openLinkLabel,
                            onClick = { container.actions.openUrl(AppLinks.GITHUB_REPO) },
                            icon = Icons.Rounded.Star,
                            contentPadding = PaddingValues(horizontal = 11.dp, vertical = 6.dp),
                            fontSize = 12.sp,
                        )
                    },
                    onClick = { container.actions.openUrl(AppLinks.GITHUB_REPO) },
                )
                Hairline()
                SettingsRow(
                    title = strings.aboutLabel,
                    onClick = { showAbout = true },
                )
                Hairline()
                SettingsRow(
                    title = strings.contactDeveloperLabel,
                    subtitle = AppLinks.TELEGRAM_BOT_DISPLAY,
                    trailing = {
                        SoftButton(
                            text = strings.openLinkLabel,
                            onClick = { container.actions.openUrl(AppLinks.TELEGRAM_BOT) },
                            icon = Icons.AutoMirrored.Rounded.Send,
                            contentPadding = PaddingValues(horizontal = 11.dp, vertical = 6.dp),
                            fontSize = 12.sp,
                        )
                    },
                    onClick = { container.actions.openUrl(AppLinks.TELEGRAM_BOT) },
                )
                Hairline()
                SettingsRow(
                    title = strings.telegramChannelLabel,
                    subtitle = AppLinks.TELEGRAM_CHANNEL_DISPLAY,
                    trailing = {
                        SoftButton(
                            text = strings.openLinkLabel,
                            onClick = { container.actions.openUrl(AppLinks.TELEGRAM_CHANNEL) },
                            icon = Icons.AutoMirrored.Rounded.Send,
                            contentPadding = PaddingValues(horizontal = 11.dp, vertical = 6.dp),
                            fontSize = 12.sp,
                        )
                    },
                    onClick = { container.actions.openUrl(AppLinks.TELEGRAM_CHANNEL) },
                )
                Hairline()
                SettingsRow(
                    title = strings.feedbackLabel,
                    onClick = { showFeedback = true },
                )
                Hairline()
                SettingsRow(
                    title = strings.privacyPolicyLabel,
                    onClick = { showPrivacy = true },
                )
                Hairline()
                SettingsRow(
                    title = strings.versionTitle,
                    trailing = {
                        Text(
                            strings.versionLabel,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold, fontSize = 13.5.sp),
                            color = Brand.Blue,
                        )
                    },
                )

                // Footer
                Column(
                    modifier = Modifier.fillMaxWidth().padding(top = 22.dp, bottom = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(strings.appName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontSize = 13.5.sp), color = pal.textSecondary)
                    Spacer(Modifier.height(3.dp))
                    Text(strings.openSourceNote, style = MaterialTheme.typography.labelSmall, color = pal.textMuted)
                }
            }
        }
    }

    // ---- Dialogs -------------------------------------------------------------
    if (showLanguageDialog) {
        ChoiceDialog(
            title = strings.languageDialogTitle,
            options = languageOptions,
            selected = currentLanguageValue,
            onSelect = { v ->
                val lang = if (v == "fa") AppLanguage.FA else AppLanguage.EN
                if (lang != settings.language) container.updateSettings { it.copy(language = lang) }
            },
            onDismiss = { showLanguageDialog = false },
        )
    }

    if (showThemeDialog) {
        ChoiceDialog(
            title = strings.themeDialogTitle,
            options = themeOptions,
            selected = currentThemeValue,
            onSelect = { v ->
                val mode = when (v) {
                    "dark" -> ThemeMode.DARK
                    "system" -> ThemeMode.SYSTEM
                    else -> ThemeMode.LIGHT
                }
                container.updateSettings { it.copy(theme = mode) }
            },
            onDismiss = { showThemeDialog = false },
        )
    }

    if (showProxyDialog) {
        ProxyDialog(
            strings = strings,
            initial = proxyDraft,
            onDismiss = { showProxyDialog = false },
            onSave = { value ->
                container.updateSettings { it.copy(proxy = value.trim()) }
                showProxyDialog = false
            },
        )
    }

    if (showPinSetup) {
        PinSetupDialog(
            strings = strings,
            onDismiss = { showPinSetup = false },
            onDone = { pin ->
                container.setVaultPin(pin)
                container.toast(strings.pinSetSuccess)
                showPinSetup = false
            },
        )
    }
    if (showPinVerify) {
        PinVerifyDialog(
            strings = strings,
            title = strings.pinTitleVerify,
            verify = { container.verifyVaultPin(it) },
            onSuccess = {
                showPinVerify = false
                showPinSetup = true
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
    if (showPrivacy) {
        InfoDialog(
            title = strings.privacyPolicyLabel,
            message = strings.privacyPolicyText,
            confirmText = strings.ok,
            onDismiss = { showPrivacy = false },
            icon = Icons.Rounded.Shield,
        )
    }
        if (showAbout) {
        AboutDialog(
            strings = strings,
            onDismiss = { showAbout = false },
            onOpenGitHub = {
                showAbout = false
                container.actions.openUrl(AppLinks.GITHUB_REPO)
            },
            onOpenChannel = {
                showAbout = false
                container.actions.openUrl(AppLinks.TELEGRAM_CHANNEL)
            },
            onOpenBot = {
                showAbout = false
                container.actions.openUrl(AppLinks.TELEGRAM_BOT)
            },
        )
    }
}

/** About us: app description, version and official Telegram links. */
@Composable
private fun AboutDialog(
    strings: Strings,
    onDismiss: () -> Unit,
    onOpenGitHub: () -> Unit,
    onOpenChannel: () -> Unit,
    onOpenBot: () -> Unit,
) {
    val pal = OfahTheme.palette
    OfahDialog(onDismiss = onDismiss, title = strings.aboutLabel, icon = Icons.Rounded.Info, maxWidth = 460.dp) {
        Text(strings.aboutText, style = MaterialTheme.typography.bodyMedium, color = pal.textSecondary)
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(strings.versionTitle, style = MaterialTheme.typography.bodyMedium, color = pal.textMuted, modifier = Modifier.weight(1f))
            Text(
                strings.versionLabel,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold, fontSize = 13.5.sp),
                color = Brand.Blue,
            )
        }
        Spacer(Modifier.height(14.dp))
        GradientButton(
            text = "${strings.introStarLabel}  •  ${AppLinks.GITHUB_REPO_DISPLAY}",
            onClick = onOpenGitHub,
            icon = Icons.Rounded.Star,
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(vertical = 10.dp),
            fontSize = 12.5.sp,
        )
        Spacer(Modifier.height(8.dp))
        SoftButton(
            text = "${strings.telegramChannelLabel}  •  ${AppLinks.TELEGRAM_CHANNEL_DISPLAY}",
            onClick = onOpenChannel,
            icon = Icons.AutoMirrored.Rounded.Send,
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(vertical = 10.dp),
            fontSize = 13.sp,
        )
        Spacer(Modifier.height(8.dp))
        SoftButton(
            text = "${strings.contactDeveloperLabel}  •  @OneForAllHubBot",
            onClick = onOpenBot,
            icon = Icons.AutoMirrored.Rounded.Send,
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(vertical = 10.dp),
            fontSize = 13.sp,
        )
    }
}

// ---------------------------------------------------------------------------
// Flat settings building blocks
// ---------------------------------------------------------------------------

@Composable
private fun SettingsSectionLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontSize = 14.sp),
        color = Brand.Blue,
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 6.dp),
    )
}

@Composable
private fun SettingsRow(
    title: String,
    subtitle: String? = null,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val pal = OfahTheme.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 10.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium, fontSize = 15.sp),
                color = pal.text,
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = pal.textMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (trailing != null) trailing()
    }
}

@Composable
private fun StepButton(icon: androidx.compose.ui.graphics.vector.ImageVector, enabled: Boolean, onClick: () -> Unit) {
    val pal = OfahTheme.palette
    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(CircleShape)
            .background(pal.surfaceHi)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = if (enabled) Brand.Blue else pal.textMuted.copy(alpha = 0.4f),
            modifier = Modifier.size(17.dp),
        )
    }
}

/** Blue value + "▾" dropdown, matching the reference settings screen. */
@Composable
private fun BlueDropdown(
    value: String,
    options: List<Pair<String, String>>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val pal = OfahTheme.palette
    var open by remember { mutableStateOf(false) }
    val label = options.firstOrNull { it.first == value }?.second ?: value
    Box(modifier) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable { open = true }
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                label,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold, fontSize = 13.5.sp),
                color = Brand.Blue,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Icon(Icons.Rounded.ExpandMore, contentDescription = null, tint = Brand.Blue, modifier = Modifier.size(18.dp))
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }, containerColor = pal.surface) {
            options.forEach { (v, l) ->
                DropdownMenuItem(
                    text = {
                        Text(
                            l,
                            color = if (v == value) Brand.Blue else pal.text,
                            fontWeight = if (v == value) FontWeight.Bold else FontWeight.Normal,
                        )
                    },
                    trailingIcon = if (v == value) {
                        { Icon(Icons.Rounded.Check, null, tint = Brand.Blue, modifier = Modifier.size(18.dp)) }
                    } else null,
                    onClick = {
                        open = false
                        onSelect(v)
                    },
                )
            }
        }
    }
}

/** Optional proxy editor (applied to yt-dlp on Android and desktop). */
@Composable
private fun ProxyDialog(
    strings: Strings,
    initial: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    val pal = OfahTheme.palette
    var value by remember { mutableStateOf(initial) }
    OfahDialog(onDismiss = onDismiss, title = strings.proxyLabel, maxWidth = 420.dp) {
        Text(strings.proxyHint, style = MaterialTheme.typography.bodySmall, color = pal.textMuted)
        Spacer(Modifier.height(10.dp))
        OfahTextField(
            value = value,
            onValueChange = { value = it.take(200) },
            placeholder = "http://127.0.0.1:8080",
            keyboardType = KeyboardType.Uri,
            imeAction = ImeAction.Done,
            onImeAction = { onSave(value) },
        )
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            SoftButton(
                text = strings.doneLabel,
                onClick = { onSave(value) },
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(vertical = 10.dp),
            )
            if (initial.isNotBlank()) {
                SoftButton(
                    text = strings.proxyNone,
                    onClick = { onSave("") },
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 10.dp),
                )
            }
        }
    }
}

/** White rounded list with radio circles (language / theme pickers). */
@Composable
private fun ChoiceDialog(
    title: String,
    options: List<Pair<String, String>>,
    selected: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val pal = OfahTheme.palette
    OfahDialog(
        onDismiss = onDismiss,
        title = title,
        maxWidth = 400.dp,
    ) {
        Column(Modifier.fillMaxWidth()) {
            options.forEach { (value, label) ->
                val isSelected = value == selected
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            onSelect(value)
                            onDismiss()
                        }
                        .padding(vertical = 12.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioMark(selected = isSelected)
                    Spacer(Modifier.width(12.dp))
                    Text(
                        label,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            fontSize = 15.sp,
                        ),
                        color = if (isSelected) pal.text else pal.textSecondary,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}
