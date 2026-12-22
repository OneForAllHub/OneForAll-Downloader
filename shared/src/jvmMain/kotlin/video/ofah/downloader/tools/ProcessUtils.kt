package video.ofah.downloader.tools

import java.io.File
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

data class ProcessResult(
    val exitCode: Int,
    val stdout: String,
    val stderr: String,
    val timedOut: Boolean = false,
)

/**
 * Destroys a process together with all of its descendants. On Windows, yt-dlp.exe is a
 * launcher that runs the real work in a child process, so killing only the parent would
 * leave an orphaned downloader running in the background.
 */
fun destroyProcessTree(process: Process, force: Boolean = false) {
    val descendants = try {
        process.descendants().toList()
    } catch (_: Exception) {
        emptyList()
    }
    for (child in descendants) {
        try {
            if (force) child.destroyForcibly() else child.destroy()
        } catch (_: Exception) {
        }
    }
    try {
        if (force) process.destroyForcibly() else process.destroy()
    } catch (_: Exception) {
    }
}

fun runProcessCapture(command: List<String>, timeoutMs: Long = 30_000, workDir: File? = null): ProcessResult {
    val pb = ProcessBuilder(command)
    if (workDir != null) pb.directory(workDir)
    val p = pb.start()
    try {
        p.outputStream.close()
    } catch (_: Exception) {
    }
    val out = StringBuilder()
    val err = StringBuilder()
    val t1 = thread(start = true, name = "ofah-proc-out") {
        try {
            p.inputStream.bufferedReader().use { r -> r.forEachLine { out.append(it).append('\n') } }
        } catch (_: Exception) {
        }
    }
    val t2 = thread(start = true, name = "ofah-proc-err") {
        try {
            p.errorStream.bufferedReader().use { r -> r.forEachLine { err.append(it).append('\n') } }
        } catch (_: Exception) {
        }
    }
    val finished = p.waitFor(timeoutMs, TimeUnit.MILLISECONDS)
    if (!finished) {
        destroyProcessTree(p, force = true)
        p.waitFor(2, TimeUnit.SECONDS)
    }
    t1.join(2000)
    t2.join(2000)
    return ProcessResult(
        exitCode = if (finished) p.exitValue() else -1,
        stdout = out.toString(),
        stderr = err.toString(),
        timedOut = !finished,
    )
}
