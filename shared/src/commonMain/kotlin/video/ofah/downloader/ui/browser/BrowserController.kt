package video.ofah.downloader.ui.browser

import kotlinx.coroutines.flow.StateFlow
import video.ofah.downloader.model.ExtractionResult
import video.ofah.downloader.model.MediaCandidate

data class PageInfo(
    val url: String = "",
    val title: String = "",
    val site: String = "",
    val thumbnailUrl: String? = null,
    val description: String? = null,
)

/**
 * Abstraction over the built-in browser:
 *  - Android: a real WebView with request + JavaScript sniffing.
 *  - Desktop: an HTTP page scanner (plus yt-dlp extraction) because no embedded browser is bundled.
 */
interface BrowserController {
    val url: StateFlow<String>
    val pageTitle: StateFlow<String>
    val loading: StateFlow<Boolean>
    val progress: StateFlow<Float>
    val canGoBack: StateFlow<Boolean>
    val canGoForward: StateFlow<Boolean>
    val candidates: StateFlow<List<MediaCandidate>>
    val extraction: StateFlow<ExtractionResult?>
    val extracting: StateFlow<Boolean>
    val extractError: StateFlow<String?>
    val scanning: StateFlow<Boolean>
    val pageInfo: StateFlow<PageInfo>

    fun load(url: String)
    fun goBack()
    fun goForward()
    fun reload()
    fun stop()
    fun scanCurrent()
    fun extractCurrent()
    /** Runs yt-dlp extraction for an arbitrary URL (e.g. a playlist entry). */
    fun extractUrl(url: String)
    /** Extra request headers (cookies / user-agent) the downloader should send for [url]. */
    fun downloadHeadersFor(url: String): Map<String, String> = emptyMap()
    fun clearCandidates()
    fun removeCandidate(id: String)
    fun clearExtraction()
    fun shutdown() {}
    /** Unloads the current page and returns to the empty start page. */
    fun goHome() {}
    /** Requests desktop versions of websites (Android WebView user-agent + overview mode). */
    fun setDesktopMode(enabled: Boolean) {}
    /** Enables/disables blocking of known ad networks in the in-app browser. */
    fun setBlockAds(enabled: Boolean) {}
    fun clearCache() {}
    fun clearCookies() {}
    fun clearWebHistory() {}
    /** Called whenever the browser finishes loading a page (for the in-app history list). */
    fun setVisitListener(listener: (url: String, title: String) -> Unit) {}
}

/** Normalises user input like "example.com/video" into a URL, or turns plain words into a web search. */
fun normalizeInputUrl(input: String, searchEngine: String = "google"): String {
    val trimmed = input.trim()
    if (trimmed.isEmpty()) return ""
    if (trimmed.startsWith("http://", ignoreCase = true) || trimmed.startsWith("https://", ignoreCase = true)) return trimmed
    if (trimmed.startsWith("//")) return "https:$trimmed"
    if (Regex("^[a-zA-Z][a-zA-Z0-9+.-]*://").containsMatchIn(trimmed)) return trimmed
    val looksLikeHost = ' ' !in trimmed && ('.' in trimmed || trimmed.startsWith("localhost", ignoreCase = true) || ':' in trimmed)
    if (!looksLikeHost) {
        val q = trimmed.replace(" ", "+")
        return when (searchEngine.lowercase()) {
            "bing" -> "https://www.bing.com/search?q=$q"
            "duckduckgo" -> "https://duckduckgo.com/?q=$q"
            else -> "https://www.google.com/search?q=$q"
        }
    }
    return "https://$trimmed"
}
