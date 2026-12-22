package video.ofah.downloader.tools

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import video.ofah.downloader.model.Muxer
import java.io.File

/** Remuxes HLS .ts output into .mp4 with FFmpeg when available. */
class DesktopMuxer(private val tools: DesktopToolsManager) : Muxer {
    override suspend fun remuxToMp4(input: String, output: String): Boolean = withContext(Dispatchers.IO) {
        val ff = tools.ffmpegBinary ?: return@withContext false
        if (ff != "ffmpeg" && !File(ff).exists()) return@withContext false
        try {
            val out = File(output)
            if (out.exists()) out.delete()
            val res = runProcessCapture(
                listOf(ff, "-y", "-hide_banner", "-loglevel", "error", "-i", input, "-c", "copy", "-movflags", "+faststart", output),
                timeoutMs = 15 * 60_000,
            )
            res.exitCode == 0 && out.exists() && out.length() > 0
        } catch (e: Exception) {
            false
        }
    }
}
