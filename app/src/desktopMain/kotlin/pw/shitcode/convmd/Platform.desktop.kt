package pw.shitcode.convmd

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.util.Locale

internal fun ffmpegBinary(): String? {
    val windows = System.getProperty("os.name").lowercase(Locale.ROOT).contains("win")
    val exe = if (windows) "ffmpeg.exe" else "ffmpeg"
    val dirs = buildList {
        System.getenv("PATH")?.split(File.pathSeparator)?.let { addAll(it) }
        if (!windows) {
            add("/opt/homebrew/bin")
            add("/usr/local/bin")
            add("/usr/bin")
            add("/bin")
        }
    }
    return dirs.asSequence()
        .map { File(it, exe) }
        .firstOrNull { it.isFile && it.canExecute() }
        ?.absolutePath
}

actual suspend fun ffmpegAvailable(): Boolean = withContext(Dispatchers.IO) {
    val exe = ffmpegBinary() ?: return@withContext false
    try {
        val process = ProcessBuilder(exe, "-version")
            .redirectErrorStream(true)
            .redirectOutput(ProcessBuilder.Redirect.DISCARD)
            .start()
        try {
            process.waitFor() == 0
        } finally {
            process.destroy()
        }
    } catch (e: IOException) {
        false
    }
}

actual fun ffmpegInstallHint(): String {
    val os = System.getProperty("os.name").lowercase(Locale.ROOT)
    return when {
        os.contains("win") -> "winget install --id Gyan.FFmpeg -e"
        os.contains("mac") -> "brew install ffmpeg"
        else -> "sudo pacman -S ffmpeg  or  sudo apt install ffmpeg"
    }
}

actual fun prefersRussian(): Boolean = Locale.getDefault().language == "ru"
