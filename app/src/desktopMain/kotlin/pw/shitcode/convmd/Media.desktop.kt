package pw.shitcode.convmd

import io.github.vinceglb.filekit.PlatformFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.io.OutputStream
import java.util.zip.Deflater
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

private val H264 = listOf("-c:v", "libx264", "-preset", "medium", "-crf", "23")

actual suspend fun transcode(src: PlatformFile, target: String): Out.Tmp = withContext(Dispatchers.IO) {
    val out = File.createTempFile("convmd-", "." + target.lowercase()).apply { deleteOnExit() }
    val log = File.createTempFile("convmd-", ".log")
    var ok = false
    try {
        val cmd = listOf(ffmpegBinary() ?: throw NoFfmpeg(), "-hide_banner", "-loglevel", "error", "-nostdin", "-y", "-i", src.file.absolutePath) +
            ffmpegArgs(target, H264) + out.absolutePath
        val process = try {
            ProcessBuilder(cmd).redirectErrorStream(true).redirectOutput(log).start()
        } catch (e: IOException) {
            throw NoFfmpeg()
        }
        val code = try {
            runInterruptible { process.waitFor() }
        } finally {
            process.destroy()
        }
        if (code != 0) error(log.readLines().lastOrNull { it.isNotBlank() } ?: "ffmpeg: $code")
        ok = true
        Out.Tmp(out.absolutePath, out.length())
    } finally {
        log.delete()
        if (!ok) out.delete()
    }
}

actual suspend fun writeResults(dest: PlatformFile, results: List<Pair<String, Out>>) = withContext(Dispatchers.IO) {
    dest.file.outputStream().use { stream ->
        if (results.size == 1) results[0].second.copyInto(stream)
        else ZipOutputStream(stream.buffered()).use { zip ->
            zip.setLevel(Deflater.NO_COMPRESSION)
            for ((name, out) in results) {
                zip.putNextEntry(ZipEntry(name))
                out.copyInto(zip)
                zip.closeEntry()
            }
        }
    }
}

private fun Out.copyInto(stream: OutputStream) {
    when (this) {
        is Out.Mem -> stream.write(data)
        is Out.Tmp -> File(path).inputStream().use { it.copyTo(stream) }
    }
}

actual fun discard(out: Out?) {
    if (out is Out.Tmp) File(out.path).delete()
}
