package pw.shitcode.convmd

import com.arthenica.ffmpegkit.FFmpegKit
import com.arthenica.ffmpegkit.FFmpegKitConfig
import com.arthenica.ffmpegkit.FFmpegSession
import com.arthenica.ffmpegkit.ReturnCode
import io.github.vinceglb.filekit.AndroidFile
import io.github.vinceglb.filekit.FileKit
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.io.OutputStream
import java.util.UUID
import java.util.zip.Deflater
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.coroutines.resume

private val H264 = listOf("-c:v", "h264_mediacodec", "-b:v", "4M")
private val MPEG4 = listOf("-c:v", "mpeg4", "-q:v", "4")

private val outDir by lazy {
    File(FileKit.context.cacheDir, "convmd").apply { deleteRecursively(); mkdirs() }
}

actual suspend fun transcode(src: PlatformFile, target: String): Out.Tmp = withContext(Dispatchers.IO) {
    val out = File(outDir, "${UUID.randomUUID()}.${target.lowercase()}")
    var session = execute(src, target, H264, out)
    if (!ReturnCode.isSuccess(session.returnCode) && (target == "MP4" || target == "MKV")) {
        session = execute(src, target, MPEG4, out)
    }
    if (!ReturnCode.isSuccess(session.returnCode)) {
        out.delete()
        error(session.allLogsAsString.lines().lastOrNull { it.isNotBlank() } ?: "ffmpeg: ${session.returnCode}")
    }
    Out.Tmp(out.absolutePath, out.length())
}

private suspend fun execute(src: PlatformFile, target: String, h264: List<String>, out: File): FFmpegSession {
    val input = when (val file = src.androidFile) {
        is AndroidFile.FileWrapper -> file.file.absolutePath
        is AndroidFile.UriWrapper -> FFmpegKitConfig.getSafParameterForRead(FileKit.context, file.uri)
    }
    val args = listOf("-hide_banner", "-y", "-i", input) + ffmpegArgs(target, h264) + out.absolutePath
    return suspendCancellableCoroutine { cont ->
        val session = FFmpegKit.executeWithArgumentsAsync(args.toTypedArray()) { cont.resume(it) }
        cont.invokeOnCancellation { FFmpegKit.cancel(session.sessionId) }
    }
}

actual suspend fun writeResults(dest: PlatformFile, results: List<Pair<String, Out>>) = withContext(Dispatchers.IO) {
    val stream = when (val file = dest.androidFile) {
        is AndroidFile.FileWrapper -> file.file.outputStream()
        is AndroidFile.UriWrapper -> FileKit.context.contentResolver.openOutputStream(file.uri, "wt") ?: error("cannot write")
    }
    stream.use {
        if (results.size == 1) results[0].second.copyInto(it)
        else ZipOutputStream(it.buffered()).use { zip ->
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
