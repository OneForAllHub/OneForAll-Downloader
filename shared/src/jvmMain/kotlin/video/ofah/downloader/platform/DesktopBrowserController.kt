package video.ofah.downloader.platform

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import video.ofah.downloader.core.M3u8Parser
import video.ofah.downloader.core.PageSniffer
import video.ofah.downloader.core.UrlUtils
import video.ofah.downloader.core.kindForUrl
import video.ofah.downloader.download.DESKTOP_BROWSER_UA
import video.ofah.downloader.download.FormatSizeProbe
import video.ofah.downloader.download.Http
import video.ofah.downloader.download.createHttpClient
import video.ofah.downloader.model.CandidateKind
import video.ofah.downloader.model.CandidateSource
import video.ofah.downloader.model.ExtractionResult
import video.ofah.downloader.model.MediaCandidate
import video.ofah.downloader.model.StreamVariant
import video.ofah.downloader.model.YtDlpEngine
import video.ofah.downloader.ui.browser.BrowserController
import video.ofah.downloader.ui.browser.PageInfo
import video.ofah.downloader.ui.browser.normalizeInputUrl

/**
 * Desktop "browser": fetches the page like a browser, sniffs media URLs from the HTML and runs
 * yt-dlp extraction for full site support. (A full embedded Chromium would add ~150MB; the
 * scanner keeps the desktop apps light while covering page media + 1800 yt-dlp sites.)
 */
class DesktopBrowserController(
    private val ytdlp: YtDlpEngine,
    private val scope: CoroutineScope,
    private val autoExtractEnabled: () -> Boolean,
    private val client: OkHttpClient = createHttpClient(),
) : BrowserController {

    private val _url = MutableStateFlow("")
    override val url: StateFlow<String> = _url.asStateFlow()

    private val _pageTitle = MutableStateFlow("")
    override val pageTitle: StateFlow<String> = _pageTitle.asStateFlow()

    private val _loading = MutableStateFlow(false)
    override val loading: StateFlow<Boolean> = _loading.asStateFlow()

    private val _progress = MutableStateFlow(0f)
    override val progress: StateFlow<Float> = _progress.asStateFlow()

    private val _canGoBack = MutableStateFlow(false)
    override val canGoBack: StateFlow<Boolean> = _canGoBack.asStateFlow()

    private val _canGoForward = MutableStateFlow(false)
    override val canGoForward: StateFlow<Boolean> = _canGoForward.asStateFlow()

    private val _candidates = MutableStateFlow<List<MediaCandidate>>(emptyList())
    override val candidates: StateFlow<List<MediaCandidate>> = _candidates.asStateFlow()

    private val _extraction = MutableStateFlow<ExtractionResult?>(null)
    override val extraction: StateFlow<ExtractionResult?> = _extraction.asStateFlow()

    private val _extracting = MutableStateFlow(false)
    override val extracting: StateFlow<Boolean> = _extracting.asStateFlow()

    private val _extractError = MutableStateFlow<String?>(null)
    override val extractError: StateFlow<String?> = _extractError.asStateFlow()

    private val _scanning = MutableStateFlow(false)
    override val scanning: StateFlow<Boolean> = _scanning.asStateFlow()

    private val _pageInfo = MutableStateFlow(PageInfo())
    override val pageInfo: StateFlow<PageInfo> = _pageInfo.asStateFlow()

    private var scanJob: Job? = null
    private var extractJob: Job? = null
    private var desktopMode: Boolean = false
    private var blockAds: Boolean = false
    private val backStack = ArrayDeque<String>()
    private val forwardStack = ArrayDeque<String>()

    override fun load(url: String) {
        val clean = normalizeInputUrl(url)
        if (clean.isBlank()) return
        val current = _url.value
        if (current.isNotBlank() && current != clean) {
            backStack.addLast(current)
            forwardStack.clear()
        }
        updateHistoryFlags()
        startLoad(clean)
    }

    override fun goBack() {
        if (backStack.isEmpty()) return
        val current = _url.value
        val prev = backStack.removeLast()
        if (current.isNotBlank() && current != prev) forwardStack.addLast(current)
        updateHistoryFlags()
        startLoad(prev)
    }

    override fun goForward() {
        if (forwardStack.isEmpty()) return
        val current = _url.value
        val next = forwardStack.removeLast()
        if (current.isNotBlank() && current != next) backStack.addLast(current)
        updateHistoryFlags()
        startLoad(next)
    }

    override fun reload() {
        val current = _url.value
        if (current.isNotBlank()) startLoad(current)
    }

    override fun stop() {
        scanJob?.cancel()
        extractJob?.cancel()
        _loading.value = false
        _scanning.value = false
        _extracting.value = false
        _progress.value = 0f
    }

    override fun scanCurrent() = reload()

    override fun extractCurrent() {
        extractUrlInternal(_url.value)
    }

    override fun extractUrl(url: String) {
        extractUrlInternal(url)
    }

    override fun clearCandidates() {
        _candidates.value = emptyList()
    }

    override fun removeCandidate(id: String) {
        _candidates.value = _candidates.value.filterNot { it.id == id }
    }

    override fun clearExtraction() {
        extractJob?.cancel()
        _extracting.value = false
        _extraction.value = null
        _extractError.value = null
    }

    override fun shutdown() {
        scanJob?.cancel()
        extractJob?.cancel()
    }

    override fun goHome() {
        scanJob?.cancel()
        extractJob?.cancel()
        backStack.clear()
        forwardStack.clear()
        updateHistoryFlags()
        _url.value = ""
        _pageTitle.value = ""
        _loading.value = false
        _progress.value = 0f
        _scanning.value = false
        _extracting.value = false
        _candidates.value = emptyList()
        _extraction.value = null
        _extractError.value = null
        _pageInfo.value = PageInfo()
    }

    override fun setDesktopMode(enabled: Boolean) {
        if (desktopMode == enabled) return
        desktopMode = enabled
        if (_url.value.isNotBlank()) reload()
    }

    override fun setBlockAds(enabled: Boolean) {
        blockAds = enabled
    }

    override fun clearCache() {
        try {
            client.cache?.evictAll()
        } catch (_: Exception) {
        }
    }

    override fun clearCookies() {
        // The desktop scanner does not persist cookies.
    }

    override fun clearWebHistory() {
        backStack.clear()
        forwardStack.clear()
        updateHistoryFlags()
    }

    // ------------------------------------------------------------------ internals

    private fun updateHistoryFlags() {
        _canGoBack.value = backStack.isNotEmpty()
        _canGoForward.value = forwardStack.isNotEmpty()
    }

    private fun extractUrlInternal(target: String) {
        if (target.isBlank()) return
        extractJob?.cancel()
        _extracting.value = true
        _extractError.value = null
        extractJob = scope.launch {
            try {
                val res = ytdlp.extract(target)
                // Fill in sizes / duration that yt-dlp could not report (generic + HLS pages).
                _extraction.value = FormatSizeProbe.enrich(client, res)
                _extractError.value = null
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _extractError.value = e.message ?: e.javaClass.simpleName
            } finally {
                _extracting.value = false
            }
        }
    }

    private fun startLoad(clean: String) {
        scanJob?.cancel()
        extractJob?.cancel()
        _extracting.value = false
        _url.value = clean
        _pageTitle.value = ""
        _candidates.value = emptyList()
        _extraction.value = null
        _extractError.value = null
        _pageInfo.value = PageInfo(url = clean, site = UrlUtils.hostLabel(clean))
        _loading.value = true
        _scanning.value = true
        _progress.value = 0.05f

        scanJob = scope.launch {
            try {
                val directKind = kindForUrl(clean)
                if (directKind != null && directKind != CandidateKind.PAGE) {
                    val title = UrlUtils.fileNameFromUrl(clean).substringBeforeLast('.').ifBlank { UrlUtils.hostLabel(clean) }
                    var cand = MediaCandidate(
                        id = "direct-${nowMillis()}",
                        url = clean,
                        title = title,
                        kind = directKind,
                        pageTitle = title,
                        ext = UrlUtils.ext(clean),
                        source = CandidateSource.MANUAL,
                        site = UrlUtils.hostLabel(clean),
                        detectedAt = nowMillis(),
                    )
                    _progress.value = 0.5f
                    if (directKind == CandidateKind.HLS) {
                        cand = runCatching { resolveHlsVariants(cand) }.getOrDefault(cand)
                    }
                    _candidates.value = listOf(cand)
                    _pageTitle.value = title
                    _pageInfo.value = PageInfo(url = clean, title = title, site = UrlUtils.hostLabel(clean))
                    _loading.value = false
                    _scanning.value = false
                    _progress.value = 1f
                    return@launch
                }

                _progress.value = 0.15f
                var fetchError: String? = null
                val resp = try {
                    Http.getText(
                        client = client,
                        url = clean,
                        headers = mapOf("Accept-Language" to "en-US,en;q=0.9,fa;q=0.8"),
                        userAgent = DESKTOP_BROWSER_UA,
                        maxBytes = 3_000_000,
                        accept = "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8",
                    )
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    fetchError = e.message ?: "Network error"
                    null
                }
                _progress.value = 0.55f

                if (resp != null) {
                    val finalUrl = resp.finalUrl
                    val ct = resp.contentType?.lowercase().orEmpty()
                    val body = resp.body
                    if (body.trimStart().startsWith("#EXTM3U")) {
                        val title = UrlUtils.hostLabel(finalUrl)
                        var cand = MediaCandidate(
                            id = "hls-${nowMillis()}",
                            url = finalUrl,
                            title = title,
                            kind = CandidateKind.HLS,
                            pageTitle = title,
                            ext = "m3u8",
                            source = CandidateSource.MANUAL,
                            site = UrlUtils.hostLabel(finalUrl),
                            detectedAt = nowMillis(),
                        )
                        if (M3u8Parser.isMaster(body)) {
                            val variants = M3u8Parser.parseMaster(body, finalUrl).map { v ->
                                StreamVariant(url = v.url, bandwidth = v.bandwidth, width = v.width, height = v.height, resolution = v.resolution, codecs = v.codecs, name = v.name)
                            }
                            cand = cand.copy(variants = variants, height = variants.firstOrNull()?.height)
                        }
                        _candidates.value = listOf(cand)
                        _pageTitle.value = title
                        _pageInfo.value = PageInfo(url = finalUrl, title = title, site = UrlUtils.hostLabel(finalUrl))
                    } else if (ct.startsWith("video/") || ct.startsWith("audio/") || ct.startsWith("application/octet-stream")) {
                        val kind = if (ct.startsWith("audio/")) CandidateKind.AUDIO else CandidateKind.VIDEO
                        val ext = extFromContentType(ct) ?: UrlUtils.ext(finalUrl)
                        val title = UrlUtils.fileNameFromUrl(finalUrl).substringBeforeLast('.').ifBlank { UrlUtils.hostLabel(finalUrl) }
                        _candidates.value = listOf(
                            MediaCandidate(
                                id = "direct-${nowMillis()}",
                                url = finalUrl,
                                title = title,
                                kind = kind,
                                pageTitle = title,
                                ext = ext,
                                source = CandidateSource.PAGE_SCAN,
                                site = UrlUtils.hostLabel(finalUrl),
                                detectedAt = nowMillis(),
                            ),
                        )
                        _pageTitle.value = title
                        _pageInfo.value = PageInfo(url = finalUrl, title = title, site = UrlUtils.hostLabel(finalUrl))
                    } else {
                        val html = body
                        val title = PageSniffer.extractTitle(html).ifBlank { UrlUtils.hostLabel(finalUrl) }
                        val meta = extractMeta(html, finalUrl)
                        _pageTitle.value = title
                        _pageInfo.value = PageInfo(
                            url = finalUrl,
                            title = title,
                            site = UrlUtils.hostLabel(finalUrl),
                            thumbnailUrl = meta.image,
                            description = meta.description,
                        )
                        _progress.value = 0.75f
                        val sniffed = PageSniffer.sniff(html, finalUrl, nowMillis())
                            .map { c -> c.copy(headers = c.headers + mapOf("Referer" to finalUrl)) }
                        _candidates.value = sniffed
                        enrichHlsCandidates(sniffed)
                    }
                    _loading.value = false
                    _scanning.value = false
                    _progress.value = 1f
                } else {
                    _loading.value = false
                    _scanning.value = false
                    _progress.value = 0f
                }

                if (fetchError != null) _extractError.value = fetchError
                val shouldExtract = if (fetchError != null) ytdlp.status.value.ytDlpAvailable || true else autoExtractEnabled()
                if (shouldExtract) {
                    // For network errors we still want yt-dlp's more descriptive error / result.
                    extractUrlInternal(clean)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _loading.value = false
                _scanning.value = false
                _extractError.value = e.message ?: e.javaClass.simpleName
            }
        }
    }

    private suspend fun enrichHlsCandidates(list: List<MediaCandidate>) {
        val hls = list.filter { it.kind == CandidateKind.HLS && it.variants.isEmpty() }.take(6)
        if (hls.isEmpty()) return
        val updated = HashMap<String, MediaCandidate>()
        withContext(Dispatchers.IO) {
            coroutineScope {
                hls.map { c ->
                    async {
                        c.id to runCatching { resolveHlsVariants(c) }.getOrNull()
                    }
                }.awaitAll().forEach { (id, newC) -> if (newC != null) updated[id] = newC }
            }
        }
        if (updated.isNotEmpty()) {
            _candidates.value = _candidates.value.map { updated[it.id] ?: it }
        }
    }

    private fun resolveHlsVariants(c: MediaCandidate): MediaCandidate {
        val resp = Http.getText(client, c.url, c.headers, DESKTOP_BROWSER_UA, maxBytes = 1_200_000)
        val text = resp.body
        if (!M3u8Parser.isMaster(text)) return c
        val variants = M3u8Parser.parseMaster(text, resp.finalUrl).map { v ->
            StreamVariant(url = v.url, bandwidth = v.bandwidth, width = v.width, height = v.height, resolution = v.resolution, codecs = v.codecs, name = v.name)
        }
        if (variants.isEmpty()) return c
        return c.copy(variants = variants, height = variants.firstOrNull()?.height)
    }

    private data class MetaInfo(val image: String?, val description: String?)

    private fun extractMeta(html: String, pageUrl: String): MetaInfo {
        var image: String? = null
        var desc: String? = null
        for (m in Regex("""<meta\b[^>]*>""", RegexOption.IGNORE_CASE).findAll(html)) {
            val attrs = PageSniffer.parseAttrs(m.value)
            val key = (attrs["property"] ?: attrs["name"] ?: "").lowercase()
            if ((key == "og:image" || key == "twitter:image") && image == null) {
                image = attrs["content"]?.let { UrlUtils.resolve(pageUrl, it) }
            }
            if ((key == "og:description" || key == "description") && desc == null) {
                desc = attrs["content"]?.take(300)
            }
        }
        return MetaInfo(image, desc)
    }

    private fun extFromContentType(ct: String): String? = when {
        "mp4" in ct -> "mp4"
        "webm" in ct -> "webm"
        "quicktime" in ct -> "mov"
        "matroska" in ct -> "mkv"
        "mpeg" in ct && ct.startsWith("audio/") -> "mp3"
        "audio/mp4" in ct || "audio/x-m4a" in ct -> "m4a"
        "aac" in ct -> "aac"
        "ogg" in ct -> "ogg"
        "wav" in ct -> "wav"
        else -> null
    }
}
