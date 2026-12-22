package video.ofah.downloader.platform

import video.ofah.downloader.model.AppStorage
import video.ofah.downloader.model.FileInfo
import video.ofah.downloader.model.PinHasher
import java.io.File
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/** java.io based storage shared by Android and desktop. */
class JvmStorage : AppStorage {

    override fun readText(path: String): String? = try {
        val f = File(path)
        if (f.isFile) f.readText(Charsets.UTF_8) else null
    } catch (e: Exception) {
        null
    }

    override fun writeText(path: String, text: String) {
        val f = File(path)
        f.parentFile?.mkdirs()
        val tmp = File(f.parentFile, f.name + ".tmp")
        tmp.writeText(text, Charsets.UTF_8)
        if (f.exists()) f.delete()
        if (!tmp.renameTo(f)) {
            f.writeText(text, Charsets.UTF_8)
            tmp.delete()
        }
    }

    override fun exists(path: String): Boolean = File(path).exists()

    override fun isDirectory(path: String): Boolean = File(path).isDirectory

    override fun mkdirs(path: String) {
        File(path).mkdirs()
    }

    override fun delete(path: String): Boolean {
        val f = File(path)
        if (!f.exists()) return true
        return try {
            f.deleteRecursively()
        } catch (e: Exception) {
            false
        }
    }

    override fun move(src: String, dst: String): Boolean {
        val s = File(src)
        val d = File(dst)
        if (!s.exists()) return false
        d.parentFile?.mkdirs()
        if (d.exists()) d.deleteRecursively()
        if (s.renameTo(d)) return true
        return try {
            if (s.isDirectory) s.copyRecursively(d, overwrite = true) else {
                s.copyTo(d, overwrite = true)
            }
            s.deleteRecursively()
            true
        } catch (e: Exception) {
            false
        }
    }

    override fun copy(src: String, dst: String): Boolean = try {
        val s = File(src)
        val d = File(dst)
        if (!s.exists()) return false
        d.parentFile?.mkdirs()
        if (s.isDirectory) s.copyRecursively(d, overwrite = true) else s.copyTo(d, overwrite = true)
        true
    } catch (e: Exception) {
        false
    }

    override fun list(path: String): List<FileInfo> {
        val files = File(path).listFiles() ?: return emptyList()
        return files.map {
            FileInfo(
                path = it.absolutePath,
                name = it.name,
                isDirectory = it.isDirectory,
                size = if (it.isFile) it.length() else 0L,
                lastModified = it.lastModified(),
            )
        }
    }

    override fun size(path: String): Long = try {
        val f = File(path)
        if (f.isFile) f.length() else 0L
    } catch (e: Exception) {
        0L
    }
}

/** PBKDF2-HMAC-SHA256 PIN hashing (available on Android API 26+ and desktop JVM). */
class JvmPinHasher : PinHasher {
    private val random = SecureRandom()

    override fun randomSalt(): String {
        val bytes = ByteArray(16)
        random.nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    override fun hash(pin: String, salt: String): String {
        val spec = PBEKeySpec(pin.toCharArray(), salt.toByteArray(Charsets.UTF_8), 120_000, 256)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val key = factory.generateSecret(spec).encoded
        return key.joinToString("") { "%02x".format(it) }
    }
}
