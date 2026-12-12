package pw.shitcode.convmd

import io.github.vinceglb.filekit.PlatformFile

class NoFfmpeg : Exception()

expect suspend fun transcode(src: PlatformFile, target: String): Out.Tmp

expect suspend fun writeResults(dest: PlatformFile, results: List<Pair<String, Out>>)

expect fun discard(out: Out?)

fun ffmpegArgs(target: String, h264: List<String>): List<String> {
    val even = listOf("-vf", "scale=trunc(iw/2)*2:trunc(ih/2)*2", "-pix_fmt", "yuv420p")
    val aac = listOf("-c:a", "aac", "-b:a", "160k")
    return when (target) {
        "MP3" -> listOf("-vn", "-c:a", "libmp3lame", "-q:a", "2")
        "WAV" -> listOf("-vn", "-c:a", "pcm_s16le")
        "OGG" -> listOf("-vn", "-c:a", "libvorbis", "-q:a", "5")
        "FLAC" -> listOf("-vn", "-c:a", "flac")
        "M4A" -> listOf("-vn", "-c:a", "aac", "-b:a", "192k")
        "MP4" -> even + h264 + aac + listOf("-sn", "-movflags", "+faststart")
        "MKV" -> even + h264 + aac + "-sn"
        "WebM" -> listOf(
            "-c:v", "libvpx-vp9", "-b:v", "0", "-crf", "33", "-deadline", "good", "-cpu-used", "4", "-row-mt", "1",
            "-pix_fmt", "yuv420p", "-c:a", "libopus", "-b:a", "128k", "-sn",
        )
        "GIF" -> listOf(
            "-an", "-vf", "fps=12,scale='min(480,iw)':-1:flags=lanczos,split[a][b];[a]palettegen[p];[b][p]paletteuse",
            "-loop", "0",
        )
        else -> error("unknown format $target")
    }
}
