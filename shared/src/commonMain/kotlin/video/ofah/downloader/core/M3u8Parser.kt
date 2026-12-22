package video.ofah.downloader.core

import video.ofah.downloader.model.StreamVariant

data class HlsKey(
    val method: String,
    val uri: String?,
    val iv: String?,
)

data class HlsSegment(
    val uri: String,
    val sequence: Int,
    val duration: Float,
    val byteRangeLength: Long? = null,
    val byteRangeOffset: Long? = null,
    val key: HlsKey? = null,
    val discontinuity: Boolean = false,
)

data class HlsMediaPlaylist(
    val segments: List<HlsSegment>,
    val endList: Boolean,
    val targetDuration: Float,
    val mediaSequence: Int,
    val mapUri: String?,
    val isFmp4: Boolean,
    val isEncrypted: Boolean,
) {
    /** File extension suitable for the concatenated/merged output. */
    val outputExtension: String
        get() {
            if (isFmp4) return "mp4"
            val sample = segments.lastOrNull()?.let { UrlUtils.ext(it.uri) }
            return when (sample) {
                "aac" -> "aac"
                "mp3" -> "mp3"
                else -> "ts"
            }
        }
}

object M3u8Parser {

    private val ATTR_RE = Regex("""([A-Z0-9-]+)=("[^"]*"|[^,]*)""")

    fun isPlaylist(text: String): Boolean = text.trimStart().startsWith("#EXTM3U") || "#EXTINF" in text || "#EXT-X-STREAM-INF" in text

    fun isMaster(text: String): Boolean = text.contains("#EXT-X-STREAM-INF")

    fun parseAttributes(input: String): Map<String, String> {
        val result = LinkedHashMap<String, String>()
        for (m in ATTR_RE.findAll(input)) {
            val key = m.groupValues[1]
            var value = m.groupValues[2].trim()
            if (value.length >= 2 && value.startsWith("\"") && value.endsWith("\"")) {
                value = value.substring(1, value.length - 1)
            }
            result[key] = value
        }
        return result
    }

    fun parseMaster(text: String, playlistUrl: String): List<StreamVariant> {
        val lines = text.lines().map { it.trim() }
        val variants = ArrayList<StreamVariant>()
        var i = 0
        while (i < lines.size) {
            val line = lines[i]
            if (line.startsWith("#EXT-X-STREAM-INF:")) {
                val attrs = parseAttributes(line.substringAfter(":"))
                var j = i + 1
                while (j < lines.size && (lines[j].isEmpty() || lines[j].startsWith("#"))) j++
                if (j < lines.size) {
                    val resolved = UrlUtils.resolve(playlistUrl, lines[j])
                    if (resolved != null) {
                        val resolution = attrs["RESOLUTION"]
                        val (w, h) = parseResolution(resolution)
                        variants += StreamVariant(
                            url = resolved,
                            bandwidth = attrs["BANDWIDTH"]?.toIntOrNull() ?: attrs["AVERAGE-BANDWIDTH"]?.toIntOrNull() ?: 0,
                            width = w,
                            height = h,
                            resolution = resolution,
                            codecs = attrs["CODECS"],
                            name = attrs["NAME"] ?: attrs["VIDEO"] ?: attrs["AUDIO"],
                        )
                    }
                    i = j
                }
            }
            i++
        }
        return variants.sortedWith(compareByDescending<StreamVariant> { it.height ?: 0 }.thenByDescending { it.bandwidth })
    }

    fun parseMedia(text: String, playlistUrl: String): HlsMediaPlaylist {
        val lines = text.lines().map { it.trim() }
        var mediaSequence = 0
        var targetDuration = 0f
        var endList = false
        var currentKey: HlsKey? = null
        var mapUri: String? = null
        var pendingDuration = 0f
        var pendingRange: Pair<Long, Long?>? = null
        var pendingDiscontinuity = false
        val lastEnd = HashMap<String, Long>()
        val segments = ArrayList<HlsSegment>()

        for (line in lines) {
            when {
                line.isEmpty() -> {}
                line.startsWith("#EXT-X-MEDIA-SEQUENCE:") ->
                    mediaSequence = line.substringAfter(":").trim().toIntOrNull() ?: 0
                line.startsWith("#EXT-X-TARGETDURATION:") ->
                    targetDuration = line.substringAfter(":").trim().toFloatOrNull() ?: 0f
                line.startsWith("#EXT-X-ENDLIST") -> endList = true
                line.startsWith("#EXT-X-DISCONTINUITY") && !line.startsWith("#EXT-X-DISCONTINUITY-SEQUENCE") ->
                    pendingDiscontinuity = true
                line.startsWith("#EXT-X-KEY:") -> {
                    val attrs = parseAttributes(line.substringAfter(":"))
                    val method = attrs["METHOD"] ?: "NONE"
                    currentKey = if (method.equals("NONE", ignoreCase = true)) {
                        null
                    } else {
                        HlsKey(
                            method = method.uppercase(),
                            uri = attrs["URI"]?.let { UrlUtils.resolve(playlistUrl, it) },
                            iv = attrs["IV"],
                        )
                    }
                }
                line.startsWith("#EXT-X-MAP:") -> {
                    val attrs = parseAttributes(line.substringAfter(":"))
                    mapUri = attrs["URI"]?.let { UrlUtils.resolve(playlistUrl, it) }
                }
                line.startsWith("#EXT-X-BYTERANGE:") -> {
                    val raw = line.substringAfter(":").trim().trim('"')
                    val parts = raw.split("@")
                    val len = parts.getOrNull(0)?.toLongOrNull()
                    val off = parts.getOrNull(1)?.toLongOrNull()
                    if (len != null) pendingRange = len to off
                }
                line.startsWith("#EXTINF:") -> {
                    pendingDuration = line.substringAfter(":").substringBefore(",").trim().toFloatOrNull() ?: 0f
                }
                line.startsWith("#") -> {}
                else -> {
                    val resolved = UrlUtils.resolve(playlistUrl, line)
                    if (resolved != null) {
                        val range = pendingRange
                        var rangeOffset: Long? = null
                        if (range != null) {
                            rangeOffset = range.second ?: (lastEnd[resolved] ?: 0L)
                            lastEnd[resolved] = rangeOffset + range.first
                        }
                        segments += HlsSegment(
                            uri = resolved,
                            sequence = mediaSequence + segments.size,
                            duration = pendingDuration,
                            byteRangeLength = range?.first,
                            byteRangeOffset = rangeOffset,
                            key = currentKey,
                            discontinuity = pendingDiscontinuity,
                        )
                    }
                    pendingDuration = 0f
                    pendingRange = null
                    pendingDiscontinuity = false
                }
            }
        }

        val isFmp4 = mapUri != null || segments.any {
            UrlUtils.ext(it.uri) in setOf("m4s", "mp4", "m4a", "m4v", "cmfv", "cmfa")
        }
        val encrypted = segments.any { it.key != null && it.key.method != "NONE" }
        return HlsMediaPlaylist(
            segments = segments,
            endList = endList,
            targetDuration = targetDuration,
            mediaSequence = mediaSequence,
            mapUri = mapUri,
            isFmp4 = isFmp4,
            isEncrypted = encrypted,
        )
    }

    private fun parseResolution(resolution: String?): Pair<Int?, Int?> {
        if (resolution.isNullOrBlank()) return null to null
        val parts = resolution.lowercase().split('x')
        if (parts.size != 2) return null to null
        return parts[0].trim().toIntOrNull() to parts[1].trim().toIntOrNull()
    }
}
