package video.ofah.downloader.core

import video.ofah.downloader.model.CandidateKind
import video.ofah.downloader.model.MediaType
import kotlin.math.roundToInt

/** Pure text / formatting helpers shared by every platform. */
object Fmt {
    fun bytes(bytes: Long): String {
        if (bytes < 0) return "—"
        if (bytes < 1024) return "$bytes B"
        val units = arrayOf("KB", "MB", "GB", "TB")
        var value = bytes.toDouble() / 1024.0
        var unit = 0
        while (value >= 1024.0 && unit < units.lastIndex) {
            value /= 1024.0
            unit++
        }
        return if (value >= 100.0) {
            "${value.roundToInt()} ${units[unit]}"
        } else {
            val rounded = (value * 10.0).roundToInt() / 10.0
            if (rounded == rounded.toLong().toDouble()) "${rounded.toLong()} ${units[unit]}"
            else "$rounded ${units[unit]}"
        }
    }

    fun speed(bps: Long): String = if (bps <= 0) "" else "${bytes(bps)}/s"

    fun duration(seconds: Int): String {
        if (seconds <= 0) return ""
        val s = seconds % 60
        val m = (seconds / 60) % 60
        val h = seconds / 3600
        return if (h > 0) "$h:${pad2(m)}:${pad2(s)}" else "$m:${pad2(s)}"
    }

    fun eta(seconds: Long): String {
        if (seconds < 0) return ""
        val s = (seconds % 60).toInt()
        val m = ((seconds / 60) % 60).toInt()
        val h = seconds / 3600
        return if (h > 0) "$h:${pad2(m)}:${pad2(s)}" else "${pad2(m)}:${pad2(s)}"
    }

    fun percent(progress: Float): String {
        if (progress < 0f) return "…"
        return "${(progress.coerceIn(0f, 1f) * 100f).roundToInt()}%"
    }

    fun bitrate(kbps: Int?): String = if (kbps == null || kbps <= 0) "" else "$kbps kbps"

    private fun pad2(v: Int) = if (v < 10) "0$v" else "$v"
}

fun htmlDecode(input: String): String {
    if ('&' !in input) return input
    val sb = StringBuilder(input.length)
    var i = 0
    while (i < input.length) {
        val c = input[i]
        if (c == '&') {
            val semi = input.indexOf(';', i + 1)
            if (semi in (i + 2)..(i + 10)) {
                val entity = input.substring(i + 1, semi)
                val decoded = when {
                    entity == "amp" -> "&"
                    entity == "quot" -> "\""
                    entity == "apos" || entity == "#39" || entity == "#x27" || entity == "#X27" -> "'"
                    entity == "lt" -> "<"
                    entity == "gt" -> ">"
                    entity == "nbsp" -> " "
                    entity.startsWith("#x") || entity.startsWith("#X") ->
                        entity.substring(2).toIntOrNull(16)?.let { codePointToString(it) }
                    entity.startsWith("#") ->
                        entity.substring(1).toIntOrNull()?.let { codePointToString(it) }
                    else -> null
                }
                if (decoded != null) {
                    sb.append(decoded)
                    i = semi + 1
                    continue
                }
            }
        }
        sb.append(c)
        i++
    }
    return sb.toString()
}

private fun codePointToString(cp: Int): String? {
    if (cp <= 0 || cp > 0x10FFFF) return null
    if (cp <= 0xFFFF) return cp.toChar().toString()
    val v = cp - 0x10000
    return charArrayOf((0xD800 + (v shr 10)).toChar(), (0xDC00 + (v and 0x3FF)).toChar()).concatToString()
}

fun stripHtmlTags(html: String): String = html.replace(Regex("<[^>]*>"), " ")

fun collapseWhitespace(text: String): String = text.replace(Regex("\\s+"), " ").trim()

// ---------------------------------------------------------------------------
// URL helpers (no java.net in commonMain)
// ---------------------------------------------------------------------------

object UrlUtils {
    fun scheme(url: String): String? = Regex("^([a-zA-Z][a-zA-Z0-9+.-]*)://").find(url)?.groupValues?.get(1)?.lowercase()

    fun host(url: String): String? {
        val m = Regex("^[a-zA-Z][a-zA-Z0-9+.-]*://([^/?#]+)").find(url.trim()) ?: return null
        return m.groupValues[1].substringAfterLast('@').substringBefore(':').lowercase().takeIf { it.isNotBlank() }
    }

    fun hostLabel(url: String): String {
        val h = host(url) ?: return ""
        return h.removePrefix("www.").removePrefix("m.").removePrefix("mobile.")
    }

    /** Path portion without query/fragment. */
    fun path(url: String): String {
        val noFrag = url.trim().substringBefore('#')
        val afterScheme = noFrag.indexOf("://").let { if (it >= 0) noFrag.substring(it + 3) else noFrag }
        val slash = afterScheme.indexOf('/')
        val withQuery = if (slash >= 0) afterScheme.substring(slash) else ""
        return withQuery.substringBefore('?')
    }

    /** Lowercase file extension without the dot, or null. */
    fun ext(url: String): String? {
        val path = path(url).trimEnd('/')
        val last = path.substringAfterLast('/', "")
        if (last.isEmpty() || '.' !in last) return null
        val ext = last.substringAfterLast('.').lowercase()
        return ext.takeIf { it.length in 1..5 && it.all { ch -> ch in 'a'..'z' || ch in '0'..'9' } }
    }

    fun guessExt(url: String): String? = ext(url)

    fun isHttp(url: String): Boolean = url.trim().let { it.startsWith("http://", true) || it.startsWith("https://", true) }

    /** Removes tracking hash and normalises obvious junk. */
    fun normalize(url: String): String = url.trim().substringBefore('#')

    fun fileNameFromUrl(url: String): String {
        val last = path(url).trimEnd('/').substringAfterLast('/', "")
        val decoded = htmlDecode(last)
        return decoded.ifBlank { "media" }
    }

    /** Resolves [ref] against [base]. Returns null for non-downloadable schemes (blob:, data:, javascript: …). */
    fun resolve(base: String, refRaw: String): String? {
        var ref = htmlDecode(refRaw.trim()).trim('"', '\'', ' ')
        if (ref.isEmpty()) return null
        val lower = ref.lowercase()
        if (lower.startsWith("blob:") || lower.startsWith("data:") || lower.startsWith("javascript:") ||
            lower.startsWith("about:") || lower.startsWith("mailto:") || lower.startsWith("tel:") ||
            lower.startsWith("#")
        ) return null
        if (ref.startsWith("//")) {
            val scheme = scheme(base) ?: "https"
            return "$scheme:$ref"
        }
        if (isHttp(ref)) return ref
        val scheme = scheme(base) ?: return null
        val hostPart = host(base) ?: return null
        val origin = "$scheme://${authority(base) ?: hostPart}"
        if (ref.startsWith("/")) return origin + normalizePath(ref)
        // relative to base directory
        val basePath = path(base).ifEmpty { "/" }
        val dir = basePath.substringBeforeLast('/', "")
        if (ref.startsWith("?")) return origin + basePath + ref
        val combined = "$dir/$ref"
        return origin + normalizePath(combined)
    }

    private fun authority(url: String): String? {
        val m = Regex("^[a-zA-Z][a-zA-Z0-9+.-]*://([^/?#]+)").find(url.trim()) ?: return null
        return m.groupValues[1]
    }

    /** Collapses "." / ".." segments and keeps query string intact. */
    private fun normalizePath(pathAndQuery: String): String {
        val qIdx = pathAndQuery.indexOf('?')
        val p = if (qIdx >= 0) pathAndQuery.substring(0, qIdx) else pathAndQuery
        val query = if (qIdx >= 0) pathAndQuery.substring(qIdx) else ""
        val out = ArrayList<String>()
        for (seg in p.split('/')) {
            when (seg) {
                "", "." -> {}
                ".." -> if (out.isNotEmpty()) out.removeAt(out.lastIndex)
                else -> out.add(seg)
            }
        }
        val trailingSlash = p.endsWith("/") && out.isNotEmpty()
        return "/" + out.joinToString("/") + (if (trailingSlash) "/" else "") + query
    }
}

// ---------------------------------------------------------------------------
// File naming
// ---------------------------------------------------------------------------

private val videoExts = setOf("mp4", "m4v", "webm", "mov", "mkv", "avi", "flv", "3gp", "ts", "wmv", "mpeg", "mpg", "ogv")
private val audioExts = setOf("mp3", "m4a", "aac", "ogg", "oga", "opus", "wav", "flac", "wma", "amr")
private val imageExts = setOf("jpg", "jpeg", "png", "gif", "webp", "bmp", "svg", "avif", "heic")
private val docExts = setOf("pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "rtf", "csv", "zip", "rar", "7z", "tar", "gz", "apk", "exe", "msi", "dmg", "iso", "epub")

fun extToKind(ext: String?): CandidateKind? = when (ext?.lowercase()) {
    "m3u8" -> CandidateKind.HLS
    "mpd" -> CandidateKind.DASH
    null -> null
    in videoExts -> CandidateKind.VIDEO
    in audioExts -> CandidateKind.AUDIO
    in imageExts -> CandidateKind.IMAGE
    in docExts -> CandidateKind.DOCUMENT
    else -> null
}

fun kindForUrl(url: String): CandidateKind? = extToKind(UrlUtils.ext(url))

fun mediaTypeFor(url: String, kind: CandidateKind? = null, mime: String? = null): MediaType {
    val k = kind ?: kindForUrl(url)
    return when (k) {
        CandidateKind.VIDEO, CandidateKind.HLS, CandidateKind.DASH -> MediaType.VIDEO
        CandidateKind.AUDIO -> MediaType.AUDIO
        CandidateKind.IMAGE -> MediaType.IMAGE
        CandidateKind.DOCUMENT -> MediaType.DOCUMENT
        else -> when {
            mime?.startsWith("video/") == true -> MediaType.VIDEO
            mime?.startsWith("audio/") == true -> MediaType.AUDIO
            mime?.startsWith("image/") == true -> MediaType.IMAGE
            else -> MediaType.OTHER
        }
    }
}

fun mimeForExtension(ext: String?): String? = when (ext?.lowercase()) {
    "mp4", "m4v" -> "video/mp4"
    "webm" -> "video/webm"
    "mkv" -> "video/x-matroska"
    "mov" -> "video/quicktime"
    "ts" -> "video/mp2t"
    "3gp" -> "video/3gpp"
    "avi" -> "video/x-msvideo"
    "mp3" -> "audio/mpeg"
    "m4a" -> "audio/mp4"
    "aac" -> "audio/aac"
    "ogg", "oga" -> "audio/ogg"
    "opus" -> "audio/opus"
    "wav" -> "audio/wav"
    "flac" -> "audio/flac"
    "jpg", "jpeg" -> "image/jpeg"
    "png" -> "image/png"
    "gif" -> "image/gif"
    "webp" -> "image/webp"
    "pdf" -> "application/pdf"
    else -> null
}

private val reservedNames = setOf("CON", "PRN", "AUX", "NUL", "COM1", "COM2", "COM3", "COM4", "COM5", "COM6", "COM7", "COM8", "COM9", "LPT1", "LPT2", "LPT3", "LPT4", "LPT5", "LPT6", "LPT7", "LPT8", "LPT9")

/** Makes [name] safe for Windows, Linux and Android file systems. */
fun sanitizeFileName(name: String, maxLen: Int = 110): String {
    var s = htmlDecode(name)
    s = s.replace(Regex("[\\u0000-\\u001F\\u007F]"), " ")
    s = s.replace(Regex("[<>:\"/\\\\|?*]"), " ")
    s = s.replace(Regex("\\s+"), " ").trim().trim('.', ' ')
    s = s.replace(Regex("[. ]+$"), "")
    if (s.isEmpty()) s = "media"
    if (s.uppercase() in reservedNames) s = "_$s"
    if (s.length > maxLen) {
        s = s.substring(0, maxLen).trim().trimEnd('.', ' ')
        if (s.isEmpty()) s = "media"
    }
    return s
}

fun fileNameFromTitle(title: String, fallbackUrl: String): String {
    var cleaned = sanitizeFileName(title)
    // Avoid double extensions such as "clip.mp4.mp4" when the page title ends with the media extension.
    val urlExt = UrlUtils.ext(fallbackUrl)
    if (urlExt != null && cleaned.endsWith(".$urlExt", ignoreCase = true) && cleaned.length > urlExt.length + 1) {
        cleaned = cleaned.dropLast(urlExt.length + 1).trim().trimEnd('.', ' ').ifBlank { "media" }
    }
    if (cleaned != "media" && cleaned.isNotBlank()) return cleaned
    val fromUrl = sanitizeFileName(UrlUtils.fileNameFromUrl(fallbackUrl).substringBeforeLast('.'))
    return fromUrl.ifBlank { "media" }
}

/** Picks "name", "name (1)", "name (2)" … not present in [existingNames] (case-insensitive, without extension). */
fun uniqueBaseName(existingNames: Set<String>, base: String): String {
    val lower = existingNames.map { it.lowercase() }.toSet()
    if (base.lowercase() !in lower) return base
    var i = 1
    while (true) {
        val candidate = "$base ($i)"
        if (candidate.lowercase() !in lower) return candidate
        i++
    }
}
