package video.ofah.downloader.core

import video.ofah.downloader.model.CandidateKind
import video.ofah.downloader.model.CandidateSource
import video.ofah.downloader.model.MediaCandidate

/**
 * Finds downloadable media URLs inside an HTML document.
 * Used by the desktop page scanner and by unit tests; the Android WebView sniffer uses the
 * same classification helpers.
 */
object PageSniffer {

    private val TITLE_RE = Regex("""<title[^>]*>([\s\S]*?)</title>""", RegexOption.IGNORE_CASE)
    private val META_RE = Regex("""<meta\b[^>]*>""", RegexOption.IGNORE_CASE)
    private val MEDIA_TAG_RE = Regex("""<(video|audio|source|embed)\b[^>]*>""", RegexOption.IGNORE_CASE)
    private val SCRIPT_RE = Regex("""<script\b([^>]*)>([\s\S]*?)</script>""", RegexOption.IGNORE_CASE)
    private val A_TAG_RE = Regex("""<a\b[^>]*>""", RegexOption.IGNORE_CASE)
    private val ATTR_RE = Regex("""([a-zA-Z_:][-a-zA-Z0-9_:.]*)\s*=\s*(?:"([^"]*)"|'([^']*)'|([^\s"'=<>`]+))""")
    private val MEDIA_URL_RE = Regex(
        """https?://[^\s"'<>()\\]+?\.(?:m3u8|mpd|mp4|m4v|webm|mov|mkv|mp3|m4a|aac|ogg|opus|flac|wav)(?:\?[^\s"'<>()\\]*)?""",
        RegexOption.IGNORE_CASE,
    )
    private val CONTENT_URL_RE = Regex(""""contentUrl"\s*:\s*"([^"]+)"""", RegexOption.IGNORE_CASE)
    private val SRC_ATTRS = listOf("src", "data-src", "data-url", "data-video-src", "data-video", "data-mp4", "data-hls", "data-file", "data-stream")
    private val META_MEDIA_KEYS = setOf(
        "og:video", "og:video:url", "og:video:secure_url",
        "og:audio", "og:audio:url", "og:audio:secure_url",
        "twitter:player:stream",
    )

    fun extractTitle(html: String): String {
        TITLE_RE.find(html)?.let { m ->
            val t = collapseWhitespace(htmlDecode(stripHtmlTags(m.groupValues[1])))
            if (t.isNotEmpty()) return t.take(200)
        }
        for (tag in META_RE.findAll(html).map { it.value }) {
            val attrs = parseAttrs(tag)
            val key = (attrs["property"] ?: attrs["name"] ?: "").lowercase()
            if (key == "og:title" || key == "twitter:title") {
                val t = collapseWhitespace(htmlDecode(attrs["content"] ?: ""))
                if (t.isNotEmpty()) return t.take(200)
            }
        }
        return ""
    }

    fun sniff(html: String, baseUrl: String, timestamp: Long = 0): List<MediaCandidate> {
        if (html.isBlank()) return emptyList()
        val pageTitle = extractTitle(html)
        val site = UrlUtils.hostLabel(baseUrl).ifBlank { UrlUtils.host(baseUrl) }
        val found = LinkedHashMap<String, MediaCandidate>()

        fun add(rawUrl: String?, defaultKind: CandidateKind? = null, titleOverride: String? = null, onlyIfMediaExt: Boolean = true) {
            if (rawUrl.isNullOrBlank()) return
            val resolved = UrlUtils.resolve(baseUrl, rawUrl) ?: return
            if (!UrlUtils.isHttp(resolved) || resolved.length > 2500) return
            val ext = UrlUtils.ext(resolved)
            val detected = kindForUrl(resolved)
            if (onlyIfMediaExt && detected == null) return
            val kind = detected ?: defaultKind ?: return
            if (ext == "ts" || ext == "m4s") return // HLS/DASH fragments are not standalone media
            val norm = UrlUtils.normalize(resolved)
            if (norm in found) return
            found[norm] = MediaCandidate(
                id = "scan-${found.size}-${norm.hashCode().toString(16)}",
                url = resolved,
                title = titleOverride?.takeIf { it.isNotBlank() } ?: pageTitle.ifBlank { site ?: "media" },
                kind = kind,
                pageUrl = baseUrl,
                pageTitle = pageTitle.ifBlank { null },
                ext = ext,
                source = CandidateSource.PAGE_SCAN,
                site = site,
                detectedAt = timestamp,
            )
        }

        // 1. <video>, <audio>, <source>, <embed>
        for (m in MEDIA_TAG_RE.findAll(html)) {
            val tagName = m.groupValues[1].lowercase()
            val attrs = parseAttrs(m.value)
            val hint = if (tagName == "audio") CandidateKind.AUDIO else CandidateKind.VIDEO
            for (key in SRC_ATTRS) {
                attrs[key]?.let { add(it, hint, onlyIfMediaExt = false) }
            }
        }

        // 2. OpenGraph / Twitter meta tags
        for (tag in META_RE.findAll(html).map { it.value }) {
            val attrs = parseAttrs(tag)
            val key = (attrs["property"] ?: attrs["name"] ?: attrs["itemprop"] ?: "").lowercase()
            if (key in META_MEDIA_KEYS) {
                val hint = if (key.startsWith("og:audio")) CandidateKind.AUDIO else null
                add(attrs["content"], hint, onlyIfMediaExt = hint == null)
            }
        }

        // 3. JSON-LD + inline scripts
        val scriptScanText = html.replace("\\/", "/").replace("\\u0026", "&").replace("\\u003d", "=").replace("\\u003D", "=")
        for (m in SCRIPT_RE.findAll(scriptScanText)) {
            val attrText = m.groupValues[1]
            val body = m.groupValues[2]
            if ("ld+json" in attrText.lowercase()) {
                for (cm in CONTENT_URL_RE.findAll(body)) {
                    add(cm.groupValues[1], null, onlyIfMediaExt = false)
                }
            }
            for (um in MEDIA_URL_RE.findAll(body)) {
                add(cleanScriptUrl(um.value))
            }
        }

        // 4. Direct links (<a href="...mp4">)
        for (m in A_TAG_RE.findAll(html)) {
            val attrs = parseAttrs(m.value)
            val href = attrs["href"] ?: continue
            if (kindForUrl(href) != null) add(href)
        }

        // 5. Any media URL appearing in plain HTML attributes we did not special-case
        for (um in MEDIA_URL_RE.findAll(html)) {
            add(cleanScriptUrl(um.value))
        }

        return found.values.sortedBy { kindPriority(it.kind) }.take(60)
    }

    private fun cleanScriptUrl(raw: String): String =
        htmlDecode(raw).trimEnd('\\', '.', ',', ';', ':', '"', '\'').replace("\\/", "/")

    private fun kindPriority(kind: CandidateKind): Int = when (kind) {
        CandidateKind.HLS -> 0
        CandidateKind.DASH -> 1
        CandidateKind.VIDEO -> 2
        CandidateKind.AUDIO -> 3
        CandidateKind.IMAGE -> 5
        CandidateKind.DOCUMENT -> 6
        else -> 4
    }

    fun parseAttrs(tag: String): Map<String, String> {
        val map = HashMap<String, String>()
        for (m in ATTR_RE.findAll(tag)) {
            val name = m.groupValues[1].lowercase()
            val value = m.groups[2]?.value ?: m.groups[3]?.value ?: m.groups[4]?.value ?: ""
            if (name !in map) map[name] = htmlDecode(value)
        }
        return map
    }
}
