package video.ofah.downloader.ui.browser

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import org.json.JSONArray
import org.json.JSONTokener
import video.ofah.downloader.core.M3u8Parser
import video.ofah.downloader.core.UrlUtils
import video.ofah.downloader.core.kindForUrl
import video.ofah.downloader.download.ANDROID_BROWSER_UA
import video.ofah.downloader.download.FormatSizeProbe
import video.ofah.downloader.download.Http
import video.ofah.downloader.model.CandidateKind
import video.ofah.downloader.model.CandidateSource
import video.ofah.downloader.model.ExtractionResult
import video.ofah.downloader.model.MediaCandidate
import video.ofah.downloader.model.StreamVariant
import video.ofah.downloader.model.YtDlpEngine
import video.ofah.downloader.platform.nowMillis
import java.io.ByteArrayInputStream
import java.util.Collections

/**
 * Real in-app browser for Android: a WebView that watches network requests + DOM resources to
 * auto-detect videos (mp4/webm/m3u8/mpd/mp3/...), plus yt-dlp extraction with the page cookies.
 */
@SuppressLint("SetJavaScriptEnabled")
class AndroidBrowserController(
    private val context: Context,
    private val ytdlp: YtDlpEngine,
    private val client: OkHttpClient,
    private val scope: CoroutineScope,
) : BrowserController {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var webView: WebView? = null

    @Volatile
    private var userAgent: String = ANDROID_BROWSER_UA

    @Volatile
    private var defaultUserAgent: String = ANDROID_BROWSER_UA

    @Volatile
    private var desktopMode: Boolean = false

    @Volatile
    private var blockAds: Boolean = true

    private var visitListener: ((String, String) -> Unit)? = null

    @Volatile
    private var lastTitle: String = ""

    private val seen = Collections.synchronizedSet(HashSet<String>())
    private var extractJob: Job? = null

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

    // ------------------------------------------------------------------ WebView plumbing

    /** Called from AndroidView's factory (main thread). Reuses the same WebView across tab switches. */
    fun obtainWebView(activityContext: Context): WebView {
        webView?.let { existing ->
            (existing.parent as? ViewGroup)?.removeView(existing)
            return existing
        }
        val wv = WebView(activityContext)
        configure(wv)
        webView = wv
        val current = _url.value
        if (current.isNotBlank()) {
            _loading.value = true
            _progress.value = 0.05f
            wv.loadUrl(current)
        }
        return wv
    }

    private fun runOnMain(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) block() else mainHandler.post(block)
    }

    private fun configure(wv: WebView) {
        wv.layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        wv.setBackgroundColor(0xFFFFFFFF.toInt())
        wv.isVerticalScrollBarEnabled = true
        val s = wv.settings
        s.javaScriptEnabled = true
        s.domStorageEnabled = true
        s.databaseEnabled = true
        s.mediaPlaybackRequiresUserGesture = false
        s.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
        s.javaScriptCanOpenWindowsAutomatically = true
        s.setSupportMultipleWindows(false)
        s.loadWithOverviewMode = true
        s.useWideViewPort = true
        s.builtInZoomControls = false
        s.displayZoomControls = false
        s.setSupportZoom(false)
        s.allowFileAccess = true
        s.allowContentAccess = true
        s.cacheMode = WebSettings.LOAD_DEFAULT
        s.userAgentString?.takeIf { it.isNotBlank() }?.let {
            defaultUserAgent = it
            userAgent = it
        }
        applyUserAgent(s)
        try {
            CookieManager.getInstance().setAcceptCookie(true)
            CookieManager.getInstance().setAcceptThirdPartyCookies(wv, true)
        } catch (_: Exception) {
        }

        wv.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                _progress.value = (newProgress.coerceIn(0, 100)) / 100f
            }

            override fun onReceivedTitle(view: WebView?, title: String?) {
                if (!title.isNullOrBlank()) {
                    lastTitle = title.trim()
                    _pageTitle.value = lastTitle
                    _pageInfo.update { it.copy(title = lastTitle) }
                }
            }
        }

        wv.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(view: WebView?, request: WebResourceRequest?): WebResourceResponse? {
                try {
                    val req = request ?: return null
                    val u = req.url?.toString() ?: return null
                    if (blockAds && isAdHost(req.url?.host)) {
                        return WebResourceResponse("text/plain", "utf-8", ByteArrayInputStream(ByteArray(0)))
                    }
                    handleSniff(u, req.requestHeaders)
                } catch (_: Exception) {
                }
                return null
            }

            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                val u = request?.url?.toString() ?: return false
                return !u.startsWith("http://", true) && !u.startsWith("https://", true)
            }

            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                super.onPageStarted(view, url, favicon)
                if (url.isNullOrBlank() || url == "about:blank") return
                syncUrl(url, resetOnChange = true)
                _loading.value = true
                _progress.value = _progress.value.coerceAtLeast(0.05f)
                updateHistory(view)
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                if (url.isNullOrBlank() || url == "about:blank") {
                    _loading.value = false
                    return
                }
                syncUrl(url, resetOnChange = false)
                _loading.value = false
                _progress.value = 1f
                updateHistory(view)
                view?.let { runJsScan(it) }
                try {
                    visitListener?.invoke(url, lastTitle)
                } catch (_: Exception) {
                }
            }

            override fun doUpdateVisitedHistory(view: WebView?, url: String?, isReload: Boolean) {
                super.doUpdateVisitedHistory(view, url, isReload)
                if (!url.isNullOrBlank() && url != "about:blank") {
                    syncUrl(url, resetOnChange = true)
                    updateHistory(view)
                }
            }

            override fun onReceivedError(view: WebView?, request: WebResourceRequest?, error: WebResourceError?) {
                super.onReceivedError(view, request, error)
                if (request?.isForMainFrame == true) {
                    _loading.value = false
                    _progress.value = 0f
                }
            }
        }
    }

    private fun syncUrl(newUrl: String, resetOnChange: Boolean) {
        val prev = _url.value
        val changed = UrlUtils.normalize(newUrl).substringBefore('#') != UrlUtils.normalize(prev).substringBefore('#')
        if (changed && resetOnChange) {
            _candidates.value = emptyList()
            seen.clear()
            extractJob?.cancel()
            _extracting.value = false
            _extraction.value = null
            _extractError.value = null
            _pageTitle.value = ""
            lastTitle = ""
        }
        _url.value = newUrl
        _pageInfo.update { it.copy(url = newUrl, site = UrlUtils.hostLabel(newUrl)) }
    }

    private fun updateHistory(view: WebView?) {
        _canGoBack.value = view?.canGoBack() == true
        _canGoForward.value = view?.canGoForward() == true
    }

    // ------------------------------------------------------------------ sniffing

    private fun safeHeaders(raw: Map<String, String>?): Map<String, String> {
        val result = LinkedHashMap<String, String>()
        val allowed = setOf("referer", "user-agent", "cookie", "origin", "authorization")
        raw?.forEach { (k, v) ->
            if (k.lowercase() in allowed && v.isNotBlank()) result[k] = v
        }
        if (result.keys.none { it.equals("Referer", true) }) {
            _url.value.takeIf { UrlUtils.isHttp(it) }?.let { result["Referer"] = it }
        }
        if (result.keys.none { it.equals("User-Agent", true) } && userAgent.isNotBlank()) {
            result["User-Agent"] = userAgent
        }
        return result
    }

    private fun handleSniff(rawUrl: String, requestHeaders: Map<String, String>?) {
        if (!UrlUtils.isHttp(rawUrl)) return
        val ext = UrlUtils.ext(rawUrl) ?: return
        val kind = kindForUrl(rawUrl) ?: return
        if (kind != CandidateKind.VIDEO && kind != CandidateKind.AUDIO && kind != CandidateKind.HLS && kind != CandidateKind.DASH) return
        if (ext == "ts" || ext == "m4s") return
        addCandidate(rawUrl, kind, safeHeaders(requestHeaders))
    }

    private fun addCandidate(rawUrl: String, kind: CandidateKind, headers: Map<String, String>) {
        if (!UrlUtils.isHttp(rawUrl)) return
        val norm = UrlUtils.normalize(rawUrl)
        if (!seen.add(norm)) return
        val pageUrl = _url.value.takeIf { UrlUtils.isHttp(it) }
        val title = lastTitle.ifBlank { UrlUtils.hostLabel(pageUrl ?: rawUrl) }
        val existing = _candidates.value
        if (existing.size >= 60 || existing.any { UrlUtils.normalize(it.url) == norm }) return
        val candidate = MediaCandidate(
            id = "web-${norm.hashCode().toUInt().toString(16)}-${nowMillis()}",
            url = rawUrl,
            title = title,
            kind = kind,
            pageUrl = pageUrl,
            pageTitle = lastTitle.ifBlank { null },
            ext = UrlUtils.ext(rawUrl),
            source = CandidateSource.BROWSER,
            site = UrlUtils.hostLabel(pageUrl ?: rawUrl),
            headers = headers,
            detectedAt = nowMillis(),
        )
        _candidates.update { list -> if (list.any { it.id == candidate.id }) list else list + candidate }
        if (kind == CandidateKind.HLS) enrichHls(candidate)
    }

    private fun enrichHls(candidate: MediaCandidate) {
        scope.launch {
            try {
                val resp = Http.getText(client, candidate.url, candidate.headers, userAgent, maxBytes = 1_200_000)
                val text = resp.body
                if (!M3u8Parser.isMaster(text)) return@launch
                val variants = M3u8Parser.parseMaster(text, resp.finalUrl).map { v ->
                    StreamVariant(
                        url = v.url,
                        bandwidth = v.bandwidth,
                        width = v.width,
                        height = v.height,
                        resolution = v.resolution,
                        codecs = v.codecs,
                        name = v.name,
                    )
                }
                if (variants.isEmpty()) return@launch
                _candidates.update { list ->
                    list.map { c ->
                        if (c.id == candidate.id) c.copy(variants = variants, height = variants.firstOrNull()?.height) else c
                    }
                }
            } catch (_: Exception) {
            }
        }
    }

    private fun runJsScan(view: WebView) {
        val js = """
            (function(){
              try {
                var out = []; var seen = {};
                function add(u) {
                  if (!u || typeof u !== 'string') return;
                  if (u.indexOf('blob:') === 0 || u.indexOf('data:') === 0) return;
                  if (seen[u]) return; seen[u] = 1; out.push(u);
                }
                var nodes = document.querySelectorAll('video, audio, source');
                for (var i = 0; i < nodes.length; i++) {
                  var n = nodes[i];
                  add(n.currentSrc || n.src || '');
                  if (n.querySelectorAll) {
                    var ss = n.querySelectorAll('source');
                    for (var j = 0; j < ss.length; j++) add(ss[j].src || '');
                  }
                }
                try {
                  var entries = performance.getEntriesByType('resource');
                  for (var k = 0; k < entries.length; k++) add(entries[k].name);
                } catch (e) {}
                return JSON.stringify(out);
              } catch (e) { return '[]'; }
            })()
        """.trimIndent()
        view.evaluateJavascript(js) { raw ->
            if (raw.isNullOrBlank() || raw == "null") return@evaluateJavascript
            try {
                val decoded = JSONTokener(raw).nextValue()
                val jsonText = if (decoded is String) decoded else raw
                val arr = JSONArray(jsonText)
                val headers = safeHeaders(null)
                for (i in 0 until arr.length()) {
                    val u = arr.optString(i)
                    if (u.isBlank()) continue
                    val kind = kindForUrl(u) ?: continue
                    if (kind == CandidateKind.VIDEO || kind == CandidateKind.AUDIO || kind == CandidateKind.HLS || kind == CandidateKind.DASH) {
                        addCandidate(u, kind, headers)
                    }
                }
            } catch (_: Exception) {
            }
        }
    }

    // ------------------------------------------------------------------ BrowserController

    override fun load(url: String) {
        val clean = normalizeInputUrl(url)
        if (clean.isBlank()) return
        val same = clean == _url.value
        _url.value = clean
        if (!same) {
            _candidates.value = emptyList()
            seen.clear()
            extractJob?.cancel()
            _extracting.value = false
            _extraction.value = null
            _extractError.value = null
            _pageTitle.value = ""
            lastTitle = ""
            _pageInfo.value = PageInfo(url = clean, site = UrlUtils.hostLabel(clean))
        }
        _loading.value = true
        _progress.value = 0.05f
        val wv = webView
        if (wv != null) {
            runOnMain { if (webView === wv) wv.loadUrl(clean) }
        }
    }

    override fun goBack() {
        runOnMain {
            val wv = webView
            if (wv != null && wv.canGoBack()) wv.goBack()
        }
    }

    override fun goForward() {
        runOnMain {
            val wv = webView
            if (wv != null && wv.canGoForward()) wv.goForward()
        }
    }

    override fun reload() {
        val wv = webView ?: return
        _loading.value = true
        _progress.value = 0.05f
        runOnMain { if (webView === wv) wv.reload() }
    }

    override fun stop() {
        _loading.value = false
        runOnMain { webView?.stopLoading() }
    }

    override fun scanCurrent() {
        _scanning.value = true
        runOnMain {
            val wv = webView
            if (wv != null) {
                updateHistory(wv)
                runJsScan(wv)
            }
        }
        mainHandler.postDelayed({ _scanning.value = false }, 900)
    }

    override fun extractCurrent() {
        runExtract(_url.value)
    }

    override fun extractUrl(url: String) {
        runExtract(url)
    }

    private fun runExtract(target: String) {
        if (target.isBlank() || !UrlUtils.isHttp(target)) return
        extractJob?.cancel()
        _extracting.value = true
        _extractError.value = null
        val headers = downloadHeadersFor(target)
        extractJob = scope.launch {
            val startedAt = System.currentTimeMillis()
            try {
                val result = ytdlp.extract(target, headers)
                val extractedAt = System.currentTimeMillis()
                // Fill in sizes / duration that yt-dlp could not report (generic + HLS pages).
                val enriched = FormatSizeProbe.enrich(client, result, headers, userAgent)
                Log.d(TAG, "extract=${extractedAt - startedAt}ms enrich=${System.currentTimeMillis() - extractedAt}ms formats=${result.formats.size} url=$target")
                _extraction.value = enriched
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

    override fun downloadHeadersFor(url: String): Map<String, String> {
        val headers = LinkedHashMap<String, String>()
        try {
            if (UrlUtils.isHttp(url)) {
                CookieManager.getInstance().getCookie(url)?.takeIf { it.isNotBlank() }?.let { headers["Cookie"] = it }
            }
        } catch (_: Exception) {
        }
        if (userAgent.isNotBlank()) headers["User-Agent"] = userAgent
        _url.value.takeIf { UrlUtils.isHttp(it) }?.let { headers["Referer"] = it }
        return headers
    }

    override fun clearCandidates() {
        seen.clear()
        _candidates.value = emptyList()
    }

    override fun removeCandidate(id: String) {
        _candidates.update { list -> list.filterNot { it.id == id } }
    }

    override fun clearExtraction() {
        extractJob?.cancel()
        _extracting.value = false
        _extraction.value = null
        _extractError.value = null
    }

    override fun shutdown() {
        extractJob?.cancel()
        resetWebView()
    }

    override fun setVisitListener(listener: (String, String) -> Unit) {
        visitListener = listener
    }

    override fun goHome() {
        extractJob?.cancel()
        _extracting.value = false
        _extraction.value = null
        _extractError.value = null
        _candidates.value = emptyList()
        seen.clear()
        _pageTitle.value = ""
        lastTitle = ""
        _pageInfo.value = PageInfo()
        _url.value = ""
        _loading.value = false
        _progress.value = 0f
        _canGoBack.value = false
        _canGoForward.value = false
        runOnMain {
            webView?.let { wv ->
                try {
                    wv.stopLoading()
                    wv.loadUrl("about:blank")
                    wv.clearHistory()
                } catch (_: Exception) {
                }
            }
        }
    }

    private fun applyUserAgent(s: WebSettings) {
        s.userAgentString = if (desktopMode) DESKTOP_UA else defaultUserAgent
        userAgent = s.userAgentString ?: if (desktopMode) DESKTOP_UA else ANDROID_BROWSER_UA
        s.useWideViewPort = true
        s.loadWithOverviewMode = true
    }

    override fun setDesktopMode(enabled: Boolean) {
        if (desktopMode == enabled) return
        desktopMode = enabled
        val current = _url.value
        runOnMain {
            webView?.let { wv ->
                applyUserAgent(wv.settings)
                if (current.isNotBlank()) wv.reload()
            }
        }
    }

    override fun setBlockAds(enabled: Boolean) {
        blockAds = enabled
    }

    override fun clearCache() {
        runOnMain {
            try {
                webView?.clearCache(true)
            } catch (_: Exception) {
            }
        }
    }

    override fun clearCookies() {
        runOnMain {
            try {
                CookieManager.getInstance().removeAllCookies(null)
                CookieManager.getInstance().flush()
            } catch (_: Exception) {
            }
        }
    }

    override fun clearWebHistory() {
        runOnMain {
            try {
                webView?.clearHistory()
                webView?.clearFormData()
                _canGoBack.value = false
                _canGoForward.value = false
            } catch (_: Exception) {
            }
        }
    }

    private fun isAdHost(host: String?): Boolean {
        val h = host?.lowercase() ?: return false
        for (ad in AD_HOSTS) {
            if (h == ad || h.endsWith(".$ad")) return true
        }
        return false
    }

    companion object {
        private const val TAG = "OfahExtract"
        private const val DESKTOP_UA =
            "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36"

        private val AD_HOSTS = listOf(
            "doubleclick.net",
            "googlesyndication.com",
            "googleadservices.com",
            "adservice.google.com",
            "pagead2.googlesyndication.com",
            "applovin.com",
            "unityads.unity3d.com",
            "adcolony.com",
            "vungle.com",
            "inmobi.com",
            "startappservice.com",
            "chartboost.com",
            "tapjoy.com",
            "mopub.com",
            "ironsrc.com",
            "fyber.com",
            "supersonicads.com",
            "adnxs.com",
            "popads.net",
            "propellerads.com",
            "onclickads.net",
            "mgid.com",
            "taboola.com",
            "outbrain.com",
            "adsterra.com",
            "clickadu.com",
            "hilltopads.net",
            "juicyads.com",
            "exoclick.com",
            "trafficjunky.net",
            "adcash.com",
            "revcontent.com",
            "zergnet.com",
            "criteo.com",
            "pubmatic.com",
            "rubiconproject.com",
            "openx.net",
            "smartadserver.com",
            "yandex.ru/ads",
            "an.yandex.ru",
        )
    }

    /** Destroys the WebView (when the activity is finishing). The URL is restored on next attach. */
    fun resetWebView() {
        runOnMain {
            webView?.let { wv ->
                try {
                    (wv.parent as? ViewGroup)?.removeView(wv)
                    wv.stopLoading()
                    wv.loadUrl("about:blank")
                    wv.removeAllViews()
                    wv.destroy()
                } catch (_: Exception) {
                }
            }
            webView = null
            _loading.value = false
            _canGoBack.value = false
            _canGoForward.value = false
        }
    }
}
