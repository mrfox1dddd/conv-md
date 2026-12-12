package pw.shitcode.convmd

import androidx.compose.ui.graphics.ImageBitmap
import io.github.vinceglb.filekit.PlatformFile

enum class Cat { Image, Doc, Audio, Video, Other }
enum class St { Idle, Busy, Done, Fail }

val FMT = mapOf(
    Cat.Image to listOf("PNG", "JPG", "WebP"),
    Cat.Doc to listOf("MD", "HTML", "TXT"),
    Cat.Audio to listOf("MP3", "WAV", "OGG", "FLAC", "M4A"),
    Cat.Video to listOf("MP4", "WebM", "MKV", "GIF"),
)
private val EXT = mapOf(
    Cat.Image to "png jpg jpeg webp gif bmp svg",
    Cat.Doc to "md html htm txt",
    Cat.Audio to "mp3 wav ogg flac m4a aac",
    Cat.Video to "mp4 webm mkv mov avi gif",
)

fun catOf(name: String): Cat {
    val e = name.substringAfterLast('.', "").lowercase()
    return EXT.entries.firstOrNull { e in it.value.split(' ') }?.key ?: Cat.Other
}

sealed class Out {
    abstract val size: Long
    class Mem(val data: ByteArray) : Out() { override val size get() = data.size.toLong() }
    class Tmp(val path: String, override val size: Long) : Out()
}

data class Item(
    val id: Int, val name: String, val src: PlatformFile, val size: Long, val cat: Cat, val target: String,
    val state: St = St.Idle, val out: Out? = null, val outName: String = "",
    val err: String? = null,
    val thumb: ImageBitmap? = null,
) {
    val opts: List<String> get() = FMT[cat].orEmpty()
}

fun size(n: Long, u: List<String>): String {
    fun f(d: Double) = (kotlin.math.round(d * 10) / 10).toString()
    return when {
        n < 1024 -> "$n ${u[0]}"
        n < 1_048_576 -> "${f(n / 1024.0)} ${u[1]}"
        else -> "${f(n / 1_048_576.0)} ${u[2]}"
    }
}
