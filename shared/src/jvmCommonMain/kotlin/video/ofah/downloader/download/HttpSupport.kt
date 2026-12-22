package video.ofah.downloader.download

import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.TimeUnit

const val DESKTOP_BROWSER_UA =
    "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

val ANDROID_BROWSER_UA =
    "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"

fun createHttpClient(): OkHttpClient = OkHttpClient.Builder()
    .connectTimeout(30, TimeUnit.SECONDS)
    .readTimeout(60, TimeUnit.SECONDS)
    .writeTimeout(30, TimeUnit.SECONDS)
    .callTimeout(0, TimeUnit.SECONDS)
    .retryOnConnectionFailure(true)
    .followRedirects(true)
    .followSslRedirects(true)
    .build()

/** Small blocking HTTP helpers (always call from an IO dispatcher). */
object Http {

    fun applyHeaders(builder: Request.Builder, headers: Map<String, String>, userAgent: String, skip: Set<String> = emptySet()) {
        val lowerSkip = skip.map { it.lowercase() }.toSet() + setOf("range", "accept-encoding")
        var hasUa = false
        headers.forEach { (k, v) ->
            if (k.isBlank() || v.isBlank()) return@forEach
            val lk = k.lowercase()
            if (lk in lowerSkip) return@forEach
            if (lk == "user-agent") hasUa = true
            builder.header(k, v)
        }
        if (!hasUa) builder.header("User-Agent", userAgent)
        builder.header("Accept-Encoding", "identity")
    }

    data class TextResponse(val body: String, val finalUrl: String, val contentType: String?)

    fun getText(
        client: OkHttpClient,
        url: String,
        headers: Map<String, String> = emptyMap(),
        userAgent: String = DESKTOP_BROWSER_UA,
        maxBytes: Int = 2_500_000,
        accept: String? = null,
    ): TextResponse {
        val builder = Request.Builder().url(url)
        applyHeaders(builder, headers, userAgent)
        if (accept != null) builder.header("Accept", accept)
        client.newCall(builder.build()).execute().use { resp ->
            if (!resp.isSuccessful) throw IOException("HTTP ${resp.code}")
            val body = resp.body
            val bytes = body.byteStream().use { input ->
                val out = java.io.ByteArrayOutputStream()
                val buf = ByteArray(32 * 1024)
                var total = 0
                while (true) {
                    val n = input.read(buf)
                    if (n < 0) break
                    val allow = minOf(n, maxBytes - total)
                    if (allow > 0) {
                        out.write(buf, 0, allow)
                        total += allow
                    }
                    if (total >= maxBytes) break
                }
                out.toByteArray()
            }
            val charset = body.contentType()?.charset() ?: Charsets.UTF_8
            return TextResponse(String(bytes, charset), resp.request.url.toString(), resp.header("Content-Type"))
        }
    }

    fun getBytes(
        client: OkHttpClient,
        url: String,
        headers: Map<String, String> = emptyMap(),
        userAgent: String = DESKTOP_BROWSER_UA,
        maxBytes: Int = 8_000_000,
        range: String? = null,
        skipHeaders: Set<String> = emptySet(),
    ): ByteArray {
        val builder = Request.Builder().url(url)
        applyHeaders(builder, headers, userAgent, skipHeaders)
        if (range != null) builder.header("Range", range)
        client.newCall(builder.build()).execute().use { resp ->
            if (!resp.isSuccessful) throw IOException("HTTP ${resp.code}")
            val body = resp.body
            val input = body.byteStream()
            val out = java.io.ByteArrayOutputStream()
            val buf = ByteArray(32 * 1024)
            var total = 0
            try {
                while (total < maxBytes) {
                    val n = input.read(buf)
                    if (n < 0) break
                    val allow = minOf(n, maxBytes - total)
                    out.write(buf, 0, allow)
                    total += allow
                }
            } finally {
                input.close()
            }
            return out.toByteArray()
        }
    }
}
