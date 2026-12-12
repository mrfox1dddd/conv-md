package pw.shitcode.convmd

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import org.apache.batik.transcoder.SVGAbstractTranscoder
import org.apache.batik.transcoder.TranscoderInput
import org.apache.batik.transcoder.TranscoderOutput
import org.apache.batik.transcoder.image.PNGTranscoder
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import org.jetbrains.skia.Surface
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private const val SVG_MAX = 2048

actual fun imageCodec(): ImageCodec = object : ImageCodec {
    override fun thumb(bytes: ByteArray, maxSize: Int): ImageBitmap? = runCatching {
        if (isSvg(bytes)) return@runCatching Image.makeFromEncoded(renderSvg(bytes, maxSize)).toComposeImageBitmap()
        val img = Image.makeFromEncoded(bytes)
        val scale = min(1f, maxSize.toFloat() / max(img.width, img.height))
        val w = max(1, (img.width * scale).roundToInt())
        val h = max(1, (img.height * scale).roundToInt())
        val surf = Surface.makeRasterN32Premul(w, h)
        surf.canvas.scale(scale, scale)
        surf.canvas.drawImage(img, 0f, 0f)
        surf.makeImageSnapshot().toComposeImageBitmap()
    }.getOrNull()

    override fun convert(bytes: ByteArray, target: String, quality: Int): ByteArray {
        val img = if (isSvg(bytes)) Image.makeFromEncoded(renderSvg(bytes, SVG_MAX)) else Image.makeFromEncoded(bytes)
        val surf = Surface.makeRasterN32Premul(img.width, img.height)
        if (target == "JPG") surf.canvas.clear(0xFFFFFFFF.toInt())
        surf.canvas.drawImage(img, 0f, 0f)
        val fmt = when (target) { "PNG" -> EncodedImageFormat.PNG; "JPG" -> EncodedImageFormat.JPEG; else -> EncodedImageFormat.WEBP }
        return surf.makeImageSnapshot().encodeToData(fmt, quality)?.bytes ?: error("encode failed")
    }
}

private fun renderSvg(bytes: ByteArray, maxSide: Int): ByteArray {
    val (w, h) = svgSize(bytes, maxSide)
    val out = ByteArrayOutputStream()
    PNGTranscoder().apply {
        addTranscodingHint(SVGAbstractTranscoder.KEY_WIDTH, w.toFloat())
        addTranscodingHint(SVGAbstractTranscoder.KEY_HEIGHT, h.toFloat())
        transcode(TranscoderInput(ByteArrayInputStream(bytes)), TranscoderOutput(out))
    }
    return out.toByteArray()
}

private fun svgSize(bytes: ByteArray, maxSide: Int): Pair<Int, Int> {
    val text = bytes.decodeToString(0, minOf(bytes.size, 8192), throwOnInvalidSequence = false)
    val tag = Regex("<svg\\b[^>]*>", RegexOption.IGNORE_CASE).find(text)?.value
    if (tag != null) {
        val w = length(tag, "width")
        val h = length(tag, "height")
        if (w != null && h != null) return fitSvg(w, h, maxSide)
        val vb = Regex("\\bviewBox\\s*=\\s*[\"']([^\"']+)[\"']", RegexOption.IGNORE_CASE)
            .find(tag)?.groupValues?.get(1)?.split(Regex("[\\s,]+"))
        if (vb != null && vb.size == 4) {
            val vw = vb[2].toFloatOrNull()
            val vh = vb[3].toFloatOrNull()
            if (vw != null && vh != null && vw > 0f && vh > 0f) return fitSvg(vw, vh, maxSide)
        }
    }
    return maxSide to maxSide
}

private fun length(tag: String, name: String): Float? {
    val value = Regex("\\b$name\\s*=\\s*[\"']([^\"']+)[\"']", RegexOption.IGNORE_CASE)
        .find(tag)?.groupValues?.get(1) ?: return null
    val m = Regex("^\\s*([0-9]*\\.?[0-9]+)\\s*(px|pt|pc|mm|cm|in)?\\s*$", RegexOption.IGNORE_CASE).find(value) ?: return null
    val n = m.groupValues[1].toFloatOrNull() ?: return null
    return n * when (m.groupValues[2].lowercase()) {
        "pt" -> 96f / 72f
        "pc" -> 16f
        "mm" -> 96f / 25.4f
        "cm" -> 96f / 2.54f
        "in" -> 96f
        else -> 1f
    }
}
