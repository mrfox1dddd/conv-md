package pw.shitcode.convmd

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.RectF
import android.os.Build
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.exifinterface.media.ExifInterface
import com.caverock.androidsvg.SVG
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream

private const val SVG_MAX = 2048

actual fun imageCodec(): ImageCodec = object : ImageCodec {
    override fun thumb(bytes: ByteArray, maxSize: Int): ImageBitmap? {
        if (isSvg(bytes)) return runCatching { renderSvg(bytes, maxSize, false).asImageBitmap() }.getOrNull()
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (bounds.outWidth / sample > maxSize || bounds.outHeight / sample > maxSize) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts) ?: return null
        return oriented(decoded, orientation(bytes)).asImageBitmap()
    }

    override fun convert(bytes: ByteArray, target: String, quality: Int): ByteArray {
        if (isSvg(bytes)) return encode(renderSvg(bytes, SVG_MAX, target == "JPG"), target, quality)
        val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: error("decode failed")
        val src = oriented(decoded, orientation(bytes))
        val bmp = if (target == "JPG")
            Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888).also {
                Canvas(it).apply { drawColor(Color.WHITE); drawBitmap(src, 0f, 0f, null) }
            } else src
        return encode(bmp, target, quality)
    }
}

private fun encode(bmp: Bitmap, target: String, quality: Int): ByteArray {
    @Suppress("DEPRECATION")
    val fmt = when (target) {
        "PNG" -> Bitmap.CompressFormat.PNG
        "JPG" -> Bitmap.CompressFormat.JPEG
        else -> if (Build.VERSION.SDK_INT >= 30) Bitmap.CompressFormat.WEBP_LOSSY else Bitmap.CompressFormat.WEBP
    }
    return ByteArrayOutputStream().also { bmp.compress(fmt, quality, it) }.toByteArray()
}

private fun renderSvg(bytes: ByteArray, maxSide: Int, white: Boolean): Bitmap {
    val svg = SVG.getFromInputStream(ByteArrayInputStream(bytes))
    val (w, h) = svgSize(svg, maxSide)
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    if (white) canvas.drawColor(Color.WHITE)
    svg.renderToCanvas(canvas, RectF(0f, 0f, w.toFloat(), h.toFloat()))
    return bmp
}

private fun svgSize(svg: SVG, maxSide: Int): Pair<Int, Int> {
    val w = svg.documentWidth
    val h = svg.documentHeight
    if (w > 0f && h > 0f) return fitSvg(w, h, maxSide)
    val vb = svg.documentViewBox
    if (vb != null && vb.width() > 0f && vb.height() > 0f) return fitSvg(vb.width(), vb.height(), maxSide)
    val ar = svg.documentAspectRatio
    if (ar.isFinite() && ar > 0f) {
        return if (ar >= 1f) maxSide to maxOf(1, (maxSide / ar + 0.5f).toInt())
        else maxOf(1, (maxSide * ar + 0.5f).toInt()) to maxSide
    }
    return maxSide to maxSide
}

private fun orientation(bytes: ByteArray): Int = runCatching {
    ExifInterface(ByteArrayInputStream(bytes))
        .getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
}.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

private fun oriented(bmp: Bitmap, orientation: Int): Bitmap {
    val m = Matrix()
    when (orientation) {
        ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> m.setScale(-1f, 1f)
        ExifInterface.ORIENTATION_ROTATE_180 -> m.setRotate(180f)
        ExifInterface.ORIENTATION_FLIP_VERTICAL -> m.setScale(1f, -1f)
        ExifInterface.ORIENTATION_TRANSPOSE -> { m.setRotate(90f); m.postScale(-1f, 1f) }
        ExifInterface.ORIENTATION_ROTATE_90 -> m.setRotate(90f)
        ExifInterface.ORIENTATION_TRANSVERSE -> { m.setRotate(-90f); m.postScale(-1f, 1f) }
        ExifInterface.ORIENTATION_ROTATE_270 -> m.setRotate(-90f)
        else -> return bmp
    }
    val out = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true)
    if (out !== bmp) bmp.recycle()
    return out
}
