package pw.shitcode.convmd

import androidx.compose.ui.graphics.ImageBitmap
import io.github.vinceglb.filekit.FileKit
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.dialogs.FileKitMode
import io.github.vinceglb.filekit.dialogs.openFilePicker
import io.github.vinceglb.filekit.dialogs.openFileSaver
import io.github.vinceglb.filekit.name
import io.github.vinceglb.filekit.size

interface ImageCodec {
    fun thumb(bytes: ByteArray, maxSize: Int = 512): ImageBitmap?

    fun convert(bytes: ByteArray, target: String, quality: Int): ByteArray
}
expect fun imageCodec(): ImageCodec

expect suspend fun ffmpegAvailable(): Boolean
expect fun ffmpegInstallHint(): String
expect fun prefersRussian(): Boolean

internal fun isSvg(bytes: ByteArray): Boolean =
    bytes.decodeToString(0, minOf(bytes.size, 4096), throwOnInvalidSequence = false)
        .contains("<svg", ignoreCase = true)

internal fun fitSvg(width: Float, height: Float, maxSide: Int): Pair<Int, Int> {
    if (!width.isFinite() || !height.isFinite() || width <= 0f || height <= 0f) return maxSide to maxSide
    val scale = maxSide / maxOf(width, height)
    return maxOf(1, (width * scale + 0.5f).toInt()) to maxOf(1, (height * scale + 0.5f).toInt())
}

class Picked(val name: String, val size: Long, val file: PlatformFile)

suspend fun pickFiles(): List<Picked> =
    FileKit.openFilePicker(mode = FileKitMode.Multiple())?.map { Picked(it.name, it.size(), it) }.orEmpty()

suspend fun saveFile(name: String, results: List<Pair<String, Out>>) {
    val dest = FileKit.openFileSaver(suggestedName = name.substringBeforeLast('.'), extension = name.substringAfterLast('.', ""))
    if (dest != null) writeResults(dest, results)
}
