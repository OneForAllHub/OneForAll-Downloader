package video.ofah.downloader

import video.ofah.downloader.core.Fmt
import video.ofah.downloader.core.M3u8Parser
import video.ofah.downloader.core.PageSniffer
import video.ofah.downloader.core.UrlUtils
import video.ofah.downloader.core.YtDlpParser
import video.ofah.downloader.core.fileNameFromTitle
import video.ofah.downloader.core.kindForUrl
import video.ofah.downloader.core.sanitizeFileName
import video.ofah.downloader.core.uniqueBaseName
import video.ofah.downloader.model.CandidateKind
import video.ofah.downloader.model.DownloadTask
import video.ofah.downloader.model.FormatKind
import video.ofah.downloader.model.TaskEngine
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CoreTest {

    // ------------------------------------------------------------------ Fmt

    @Test
    fun formatsBytes() {
        assertEquals("0 B", Fmt.bytes(0))
        assertEquals("512 B", Fmt.bytes(512))
        assertEquals("1 KB", Fmt.bytes(1024))
        assertEquals("1.5 KB", Fmt.bytes(1536))
        assertEquals("1 MB", Fmt.bytes(1024L * 1024))
        assertEquals("2.5 GB", Fmt.bytes((2.5 * 1024 * 1024 * 1024).toLong()))
        assertEquals("—", Fmt.bytes(-1))
    }

    @Test
    fun formatsDurations() {
        assertEquals("0:05", Fmt.duration(5))
        assertEquals("3:45", Fmt.duration(225))
        assertEquals("1:02:03", Fmt.duration(3723))
        assertEquals("00:34", Fmt.eta(34))
        assertEquals("1:01:01", Fmt.eta(3661))
        assertEquals("", Fmt.eta(-1))
        assertEquals("42%", Fmt.percent(0.424f))
    }

    // ------------------------------------------------------------------ URLs

    @Test
    fun resolvesRelativeUrls() {
        assertEquals("https://cdn.example.com/a/b.mp4", UrlUtils.resolve("https://example.com/page/index.html", "https://cdn.example.com/a/b.mp4"))
        assertEquals("https://cdn.example.com/a/b.mp4", UrlUtils.resolve("https://example.com/page/index.html", "//cdn.example.com/a/b.mp4"))
        assertEquals("https://example.com/videos/b.mp4", UrlUtils.resolve("https://example.com/page/index.html", "/videos/b.mp4"))
        assertEquals("https://example.com/page/clip.mp4", UrlUtils.resolve("https://example.com/page/index.html", "clip.mp4"))
        assertEquals("https://example.com/v/clip.mp4", UrlUtils.resolve("https://example.com/page/index.html", "../v/clip.mp4"))
        assertEquals("https://example.com/page/index.html?file=1.mp4", UrlUtils.resolve("https://example.com/page/index.html?x=1", "?file=1.mp4"))
        assertNull(UrlUtils.resolve("https://example.com/", "blob:https://example.com/abc"))
        assertNull(UrlUtils.resolve("https://example.com/", "data:video/mp4;base64,AAAA"))
    }

    @Test
    fun classifiesExtensions() {
        assertEquals(CandidateKind.HLS, kindForUrl("https://x.com/master.m3u8?token=1"))
        assertEquals(CandidateKind.DASH, kindForUrl("https://x.com/manifest.mpd"))
        assertEquals(CandidateKind.VIDEO, kindForUrl("https://x.com/v/clip.MP4?x=1#t=3"))
        assertEquals(CandidateKind.AUDIO, kindForUrl("https://x.com/song.m4a"))
        assertEquals(CandidateKind.IMAGE, kindForUrl("https://x.com/pic.webp"))
        assertNull(kindForUrl("https://x.com/page"))
        assertEquals("m3u8", UrlUtils.ext("https://x.com/a/b/master.m3u8?x=1"))
        assertEquals("www.example.com", UrlUtils.host("https://www.example.com:8080/a"))
        assertEquals("example.com", UrlUtils.hostLabel("https://www.example.com:8080/a"))
    }

    // ------------------------------------------------------------------ File names

    @Test
    fun sanitizesFileNames() {
        assertEquals("a b c", sanitizeFileName("a:b?c"))
        assertEquals("a b c d", sanitizeFileName("a:b/c\\d?"))
        assertEquals("video title", sanitizeFileName("  video: \"title\"  "))
        assertEquals("_CON", sanitizeFileName("CON"))
        assertEquals("dotdot", sanitizeFileName("dotdot..."))
        assertEquals("media", sanitizeFileName("   "))
        assertTrue(sanitizeFileName("x".repeat(300)).length <= 110)
        assertEquals("my clip", fileNameFromTitle("", "https://cdn.example.com/my%20clip.mp4".replace("%20", " ")))
    }

    @Test
    fun makesUniqueNames() {
        assertEquals("clip", uniqueBaseName(setOf("other"), "clip"))
        assertEquals("clip (2)", uniqueBaseName(setOf("Clip", "clip (1)"), "clip"))
        assertEquals("clip (3)", uniqueBaseName(setOf("clip", "clip (1)", "clip (2)"), "clip"))
    }

    // ------------------------------------------------------------------ PageSniffer

    @Test
    fun sniffsHtmlPage() {
        val html = """
            <html><head>
              <title>My Video &amp; More</title>
              <meta property="og:video" content="https://cdn.example.com/og/clip.mp4">
              <script type="application/ld+json">{"@type":"VideoObject","contentUrl":"https:\/\/cdn.example.com\/ld\/movie.m3u8"}</script>
            </head><body>
              <video controls src="media/intro.mp4" poster="p.jpg"><source src="https://cdn.example.com/stream/master.m3u8" type="application/x-mpegURL"></video>
              <a href="/files/report.pdf">report</a>
              <a href="/about">about</a>
              <script>
                var cfg = { hls: "https:\/\/cdn.example.com\/live\/index.m3u8?token=abc\u0026exp=5", img: "https://cdn.example.com/x.jpg" };
              </script>
              <video src="blob:https://example.com/1234"></video>
            </body></html>
        """.trimIndent()
        val found = PageSniffer.sniff(html, "https://example.com/watch/page.html", 123L)
        val urls = found.map { it.url }
        assertTrue("https://example.com/watch/media/intro.mp4" in urls, "relative video src resolved: $urls")
        assertTrue("https://cdn.example.com/stream/master.m3u8" in urls)
        assertTrue("https://cdn.example.com/og/clip.mp4" in urls)
        assertTrue("https://cdn.example.com/ld/movie.m3u8" in urls)
        assertTrue("https://cdn.example.com/live/index.m3u8?token=abc&exp=5" in urls, "escaped script URL decoded: $urls")
        assertTrue("https://example.com/files/report.pdf" in urls)
        assertFalse("https://example.com/about" in urls)
        assertFalse(urls.any { it.startsWith("blob:") })
        // HLS streams should be prioritised before direct mp4s
        assertEquals(CandidateKind.HLS, found.first().kind)
        // Titles extracted and decoded
        assertEquals("My Video & More", found.first().pageTitle)
        assertEquals("example.com", found.first().site)
        // No duplicates
        assertEquals(urls.size, urls.toSet().size)
        assertTrue(found.all { it.detectedAt == 123L && it.source == video.ofah.downloader.model.CandidateSource.PAGE_SCAN })
    }

    @Test
    fun extractsPageTitle() {
        assertEquals("Hello World", PageSniffer.extractTitle("<html><head><title> Hello   World </title></head></html>"))
        assertEquals("OG Title", PageSniffer.extractTitle("""<meta property="og:title" content="OG Title">"""))
        assertEquals("", PageSniffer.extractTitle("<html></html>"))
    }

    // ------------------------------------------------------------------ M3U8

    @Test
    fun parsesMasterPlaylist() {
        val text = """
            #EXTM3U
            #EXT-X-STREAM-INF:BANDWIDTH=800000,RESOLUTION=640x360,CODECS="avc1.4d401e,mp4a.40.2"
            low/index.m3u8
            #EXT-X-STREAM-INF:BANDWIDTH=5000000,RESOLUTION=1920x1080,CODECS="avc1.640028,mp4a.40.2"
            https://cdn.example.com/high/index.m3u8?x=1
            #EXT-X-STREAM-INF:BANDWIDTH=2500000,RESOLUTION=1280x720
            # comment
            mid/index.m3u8
        """.trimIndent()
        assertTrue(M3u8Parser.isMaster(text))
        val variants = M3u8Parser.parseMaster(text, "https://cdn.example.com/v/master.m3u8")
        assertEquals(3, variants.size)
        assertEquals("https://cdn.example.com/high/index.m3u8?x=1", variants[0].url)
        assertEquals(1080, variants[0].height)
        assertEquals(1920, variants[0].width)
        assertEquals(5000000, variants[0].bandwidth)
        assertEquals("https://cdn.example.com/v/mid/index.m3u8", variants[1].url) // 720 > 360
        assertEquals(720, variants[1].height)
        assertEquals("https://cdn.example.com/v/low/index.m3u8", variants[2].url)
        assertEquals(360, variants[2].height)
    }

    @Test
    fun parsesMediaPlaylist() {
        val text = """
            #EXTM3U
            #EXT-X-VERSION:7
            #EXT-X-TARGETDURATION:6
            #EXT-X-MEDIA-SEQUENCE:42
            #EXT-X-MAP:URI="init.mp4"
            #EXT-X-KEY:METHOD=AES-128,URI="keys/k1.key",IV=0x00000000000000000000000000000001
            #EXTINF:6.0,
            seg1.m4s
            #EXTINF:5.5,
            seg2.m4s
            #EXT-X-KEY:METHOD=NONE
            #EXTINF:4.0,
            seg3.m4s
            #EXT-X-ENDLIST
        """.trimIndent()
        assertFalse(M3u8Parser.isMaster(text))
        val p = M3u8Parser.parseMedia(text, "https://cdn.example.com/video/720p/index.m3u8")
        assertEquals(3, p.segments.size)
        assertEquals(42, p.mediaSequence)
        assertEquals("https://cdn.example.com/video/720p/seg1.m4s", p.segments[0].uri)
        assertEquals(42, p.segments[0].sequence)
        assertEquals(6f, p.segments[0].duration)
        assertNotNull(p.segments[0].key)
        assertEquals("AES-128", p.segments[0].key!!.method)
        assertEquals("https://cdn.example.com/video/720p/keys/k1.key", p.segments[0].key!!.uri)
        assertEquals("0x00000000000000000000000000000001", p.segments[0].key!!.iv)
        assertNull(p.segments[2].key)
        assertTrue(p.isFmp4)
        assertEquals("mp4", p.outputExtension)
        assertTrue(p.isEncrypted)
        assertTrue(p.endList)
        assertEquals("https://cdn.example.com/video/720p/init.mp4", p.mapUri)
    }

    @Test
    fun parsesByteRangePlaylist() {
        val text = """
            #EXTM3U
            #EXT-X-TARGETDURATION:4
            #EXTINF:4.0,
            #EXT-X-BYTERANGE:1000@0
            all.ts
            #EXTINF:4.0,
            #EXT-X-BYTERANGE:500
            all.ts
            #EXT-X-ENDLIST
        """.trimIndent()
        val p = M3u8Parser.parseMedia(text, "https://cdn.example.com/a/index.m3u8")
        assertEquals(2, p.segments.size)
        assertEquals(1000L, p.segments[0].byteRangeLength)
        assertEquals(0L, p.segments[0].byteRangeOffset)
        assertEquals(500L, p.segments[1].byteRangeLength)
        assertEquals(1000L, p.segments[1].byteRangeOffset)
        assertFalse(p.isFmp4)
        assertEquals("ts", p.outputExtension)
        assertFalse(p.isEncrypted)
    }

    // ------------------------------------------------------------------ YtDlpParser

    private val sampleVideoJson = """
    {
      "_type": "video",
      "id": "abc123",
      "title": "Sample Video",
      "fulltitle": "Sample Video Full",
      "uploader": "Test Channel",
      "duration": 212,
      "thumbnail": "https://i.ytimg.com/vi/abc123/hq.jpg",
      "webpage_url": "https://www.youtube.com/watch?v=abc123",
      "extractor_key": "Youtube",
      "ext": "mp4",
      "formats": [
        {"format_id": "139", "ext": "m4a", "acodec": "mp4a.40.5", "vcodec": "none", "abr": 48.0, "filesize": 1000000, "height": null},
        {"format_id": "251", "ext": "webm", "acodec": "opus", "vcodec": "none", "abr": 160.0, "filesize": 4000000},
        {"format_id": "140", "ext": "m4a", "acodec": "mp4a.40.2", "vcodec": "none", "abr": 129.0, "filesize": 3500000},
        {"format_id": "18", "ext": "mp4", "acodec": "mp4a.40.2", "vcodec": "avc1.42001E", "height": 360, "width": 640, "fps": 30, "filesize": 9000000, "tbr": 500},
        {"format_id": "137", "ext": "mp4", "acodec": "none", "vcodec": "avc1.640028", "height": 1080, "width": 1920, "fps": 30, "filesize_approx": 45000000, "tbr": 4000},
        {"format_id": "248", "ext": "webm", "acodec": "none", "vcodec": "vp9", "height": 1080, "width": 1920, "fps": 30, "filesize": 40000000, "tbr": 3900},
        {"format_id": "136", "ext": "mp4", "acodec": "none", "vcodec": "avc1.4d401f", "height": 720, "width": 1280, "fps": 30, "filesize": 25000000, "tbr": 2000},
        {"format_id": "sb0", "ext": "mhtml", "acodec": "none", "vcodec": "none", "format_note": "storyboard", "height": 90}
      ]
    }
    """.trimIndent()

    @Test
    fun parsesYtDlpVideoInfo() {
        val info = YtDlpParser.parseJson(sampleVideoJson, "https://www.youtube.com/watch?v=abc123")
        assertEquals("Sample Video Full", info.title)
        assertEquals("Test Channel", info.uploader)
        assertEquals(212, info.durationSec)
        assertEquals("Youtube", info.site)
        assertFalse(info.isPlaylist)

        val videos = info.formats.filter { it.kind == FormatKind.VIDEO }
        // Every available quality is listed: both 1080p codecs, 720p and the progressive 360p.
        assertEquals(listOf(1080, 1080, 720, 360), videos.map { it.height })
        assertFalse(videos.any { it.height == 90 }, "storyboards must be filtered")

        val v1080 = videos[0]
        assertEquals("137+140/137", v1080.selector) // H.264 video-only + m4a audio
        assertEquals("mp4", v1080.ext)
        assertTrue(v1080.isRecommended)
        assertTrue(v1080.merged)
        assertEquals(45000000L + 3500000L, v1080.filesize)
        assertTrue(v1080.filesizeApprox)

        val v1080vp9 = videos[1]
        assertEquals("248+140/248", v1080vp9.selector) // VP9 variant is selectable too
        assertEquals("webm", v1080vp9.ext)
        assertFalse(v1080vp9.isRecommended)

        val v720 = videos[2]
        assertEquals("136+140/136", v720.selector)
        assertEquals(720, v720.height)

        val v360 = videos[3]
        assertEquals("18", v360.selector) // progressive format
        assertTrue(v360.hasAudio)
        assertFalse(v360.merged)

        val audio = info.formats.filter { it.kind == FormatKind.AUDIO }
        val original = audio.first { it.id == "audio-original" }
        assertEquals("140/bestaudio/best", original.selector)
        assertEquals("m4a", original.ext)
        assertTrue(original.isRecommended)
        // All raw audio streams are listed as well.
        assertEquals("251", audio.first { it.id == "audio-251" }.selector)
        assertEquals("139", audio.first { it.id == "audio-139" }.selector)
        val mp3 = audio.first { it.id == "audio-mp3" }
        assertEquals("mp3", mp3.ext)
        assertTrue(mp3.audioOnly && mp3.needsConversion)
        assertEquals(5088000L, mp3.filesize) // ≈ 192 kbps × 212 s
        assertTrue(mp3.filesizeApprox)
        assertFalse(audio.any { it.id == "audio-m4a" }, "m4a is already the original audio")
    }

    @Test
    fun estimatesMissingGenericFormatSizes() {
        // The generic extractor on HLS pages reports no filesize — the size is approximated
        // from the bitrate and duration so every quality still shows its size in the picker.
        val json = """
        {
          "title": "Generic HLS clip",
          "duration": 60,
          "extractor_key": "Generic",
          "webpage_url": "https://example.com/video",
          "formats": [
            {"format_id": "hls-720", "ext": "mp4", "height": 720, "vcodec": "avc1", "acodec": "mp4a", "tbr": 1500, "protocol": "m3u8", "url": "https://cdn.example.com/720.m3u8"},
            {"format_id": "hls-sd", "ext": "mp4", "vcodec": "avc1", "acodec": "mp4a", "tbr": 600, "protocol": "m3u8", "url": "https://cdn.example.com/sd.m3u8"},
            {"format_id": "hls-a", "ext": "m4a", "vcodec": "none", "acodec": "mp4a", "abr": 128, "protocol": "m3u8", "url": "https://cdn.example.com/a.m3u8"}
          ]
        }
        """.trimIndent()
        val info = YtDlpParser.parseJson(json, "https://example.com/video")
        val videos = info.formats.filter { it.kind == FormatKind.VIDEO }
        assertEquals(2, videos.size)
        assertEquals(11250000L, videos.first { it.height == 720 }.filesize) // 1500 kbps × 60 s
        assertTrue(videos.first { it.height == 720 }.filesizeApprox)
        assertEquals("https://cdn.example.com/720.m3u8", videos.first { it.height == 720 }.probeUrl)
        assertEquals(4500000L, videos.first { it.height == null }.filesize) // 600 kbps × 60 s
        val audio = info.formats.filter { it.kind == FormatKind.AUDIO }
        assertEquals(960000L, audio.first { it.id == "audio-original" }.filesize) // 128 kbps × 60 s
        assertEquals(1440000L, audio.first { it.id == "audio-mp3" }.filesize) // ≈ 192 kbps × 60 s
    }

    @Test
    fun parsesYtDlpPlaylist() {
        val json = """
        {"_type":"playlist","title":"My List","uploader":"Someone",
         "entries":[
           {"id":"dQw4w9WgXcQ","ie_key":"Youtube","title":"First","duration":213,"url":"dQw4w9WgXcQ"},
           {"webpage_url":"https://vimeo.com/123","title":"Second","duration":10}
         ]}
        """.trimIndent()
        val info = YtDlpParser.parseJson(json, "https://www.youtube.com/playlist?list=PL1")
        assertTrue(info.isPlaylist)
        assertEquals(2, info.entries.size)
        assertEquals("https://www.youtube.com/watch?v=dQw4w9WgXcQ", info.entries[0].url)
        assertEquals("First", info.entries[0].title)
        assertEquals("https://vimeo.com/123", info.entries[1].url)
    }

    @Test
    fun parsesProgressLines() {
        val p = YtDlpParser.parseProgressLine("[download]  42.5% of ~ 100.00MiB at    2.50MiB/s ETA 00:23")!!
        assertEquals(0.425f, p.percent!!, 0.0001f)
        assertEquals(104857600L, p.total)
        assertEquals(2621440L, p.speedBps)
        assertEquals(23L, p.etaSec)
        assertEquals("download", p.stage)

        val p2 = YtDlpParser.parseProgressLine("[download]  10.0% of 1.00GiB at 500.00KiB/s ETA 01:02:03 (frag 1/10)")!!
        assertEquals(1073741824L, p2.total)
        assertEquals(512000L, p2.speedBps)
        assertEquals(3723L, p2.etaSec)

        assertEquals("destination", YtDlpParser.parseProgressLine("[download] Destination: /tmp/video.mp4")!!.stage)
        assertEquals("merge", YtDlpParser.parseProgressLine("[Merger] Merging formats into \"/tmp/video.mp4\"")!!.stage)
        assertEquals("extract", YtDlpParser.parseProgressLine("[ExtractAudio] Destination: /tmp/song.mp3")!!.stage)
        val done = YtDlpParser.parseProgressLine("[download] 100% of 10.00MiB in 00:03")!!
        assertEquals(1f, done.percent)
        assertNull(YtDlpParser.parseProgressLine("some random warning line"))
    }

    @Test
    fun buildsYtDlpArguments() {
        val extract = YtDlpParser.extractArgs(
            "https://www.youtube.com/watch?v=abc&list=PL1",
            mapOf(
                "Cookie" to "a=b",
                "User-Agent" to "Mobile",
                "Referer" to "https://example.com/page",
                "X-Ignored" to "1",
            ),
        )
        assertTrue("--dump-single-json" in extract)
        assertTrue("--no-playlist" in extract)
        assertEquals("https://example.com/page", extract[extract.indexOf("--referer") + 1])
        assertTrue("--add-header" !in extract)
        assertFalse(extract.any { it.contains("a=b") })
        assertFalse(extract.any { it.contains("Mobile") })
        assertEquals("https://www.youtube.com/watch?v=abc&list=PL1", extract.last())

        val task = DownloadTask(
            id = "t1", url = "https://x.com/v", title = "Clip", engine = TaskEngine.YTDLP,
            fileName = "Clip", outputDir = "/out", tempPath = "/work/t1",
            formatSelector = "137+140/137", audioOnly = false,
            headers = mapOf("Cookie" to "s=1", "User-Agent" to "Mobile", "Referer" to "https://x.com/page"),
        )
        val args = YtDlpParser.downloadArgs(task, "/out/Clip.%(ext)s")
        assertEquals("137+140/137", args[args.indexOf("-f") + 1])
        assertEquals("/out/Clip.%(ext)s", args[args.indexOf("-o") + 1])
        assertEquals("https://x.com/page", args[args.indexOf("--referer") + 1])
        assertTrue("--add-header" !in args)
        assertTrue("-x" !in args)
        assertEquals("https://x.com/v", args.last())

        val mp3Task = task.copy(audioOnly = true, audioFormat = "mp3", formatSelector = "140/bestaudio/best")
        val mp3Args = YtDlpParser.downloadArgs(mp3Task, "/out/Clip.%(ext)s")
        assertTrue("-x" in mp3Args)
        assertEquals("mp3", mp3Args[mp3Args.indexOf("--audio-format") + 1])

        // Original audio streams (no conversion) must be downloaded untouched, without -x.
        val originalAudio = task.copy(audioOnly = true, audioFormat = "", formatSelector = "140/bestaudio/best")
        val originalArgs = YtDlpParser.downloadArgs(originalAudio, "/out/Clip.%(ext)s")
        assertTrue("-x" !in originalArgs)
        assertTrue("--audio-format" !in originalArgs)
        assertEquals("140/bestaudio/best", originalArgs[originalArgs.indexOf("-f") + 1])

        // Optional proxy is forwarded to yt-dlp for both extraction and download.
        val proxied = YtDlpParser.extractArgs("https://vimeo.com/1", emptyMap(), " http://127.0.0.1:8080 ")
        assertEquals("http://127.0.0.1:8080", proxied[proxied.indexOf("--proxy") + 1])
        val proxiedDl = YtDlpParser.downloadArgs(task, "/out/Clip.%(ext)s", "socks5://127.0.0.1:1080")
        assertEquals("socks5://127.0.0.1:1080", proxiedDl[proxiedDl.indexOf("--proxy") + 1])
        assertTrue("--proxy" !in args)
    }
}
