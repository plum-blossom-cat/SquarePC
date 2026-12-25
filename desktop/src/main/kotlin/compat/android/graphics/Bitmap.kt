package android.graphics

import org.jetbrains.skia.ColorAlphaType
import org.jetbrains.skia.Image
import org.jetbrains.skia.ImageInfo

/** android.graphics.Bitmap over a Skia bitmap. */
class Bitmap(val skia: org.jetbrains.skia.Bitmap) : android.os.Parcelable {
    enum class Config { ALPHA_8, RGB_565, ARGB_4444, ARGB_8888, RGBA_F16, HARDWARE, RGBA_1010102 }
    enum class CompressFormat { JPEG, PNG, WEBP, WEBP_LOSSY, WEBP_LOSSLESS }

    val width: Int get() = skia.width
    val height: Int get() = skia.height
    val config: Config get() = Config.ARGB_8888
    val isRecycled: Boolean get() = skia.isClosed
    val byteCount: Int get() = width * height * 4
    val allocationByteCount: Int get() = byteCount

    fun getPixel(x: Int, y: Int): Int = skia.getColor(x, y)
    fun setPixel(x: Int, y: Int, color: Int) {
        val canvas = org.jetbrains.skia.Canvas(skia)
        canvas.drawRect(org.jetbrains.skia.Rect.makeXYWH(x.toFloat(), y.toFloat(), 1f, 1f), org.jetbrains.skia.Paint().also { it.color = color; it.blendMode = org.jetbrains.skia.BlendMode.SRC })
    }
    // Android colour ints are unpremultiplied ARGB; little-endian BGRA bytes are the same int.
    fun getPixels(out: IntArray, offset: Int, stride: Int, x: Int, y: Int, w: Int, h: Int) {
        val info = org.jetbrains.skia.ImageInfo(w, h, org.jetbrains.skia.ColorType.BGRA_8888, org.jetbrains.skia.ColorAlphaType.UNPREMUL)
        val bytes = skia.readPixels(info, w * 4, x, y) ?: return
        val ints = java.nio.ByteBuffer.wrap(bytes).order(java.nio.ByteOrder.LITTLE_ENDIAN).asIntBuffer()
        for (row in 0 until h) { ints.position(row * w); ints.get(out, offset + row * stride, w) }
    }
    fun setPixels(colors: IntArray, offset: Int, stride: Int, x: Int, y: Int, w: Int, h: Int) {
        if (x == 0 && y == 0 && w == width && h == height && stride == w) { installArgb(skia, colors, offset, w, h); return }
        for (row in 0 until h) for (col in 0 until w) setPixel(x + col, y + row, colors[offset + row * stride + col])
    }
    fun copy(config: Config, isMutable: Boolean): Bitmap = Bitmap(skia.makeClone())
    fun recycle() {}
    fun sameAs(other: Bitmap?): Boolean = other != null && other.width == width && other.height == height && run {
        val a = IntArray(width * height); val b = IntArray(width * height)
        getPixels(a, 0, width, 0, 0, width, height); other.getPixels(b, 0, width, 0, 0, width, height); a.contentEquals(b) }
    fun image(): Image = Image.makeFromBitmap(skia)
    fun compress(format: CompressFormat, quality: Int, stream: java.io.OutputStream): Boolean {
        val f = when (format) {
            CompressFormat.PNG -> org.jetbrains.skia.EncodedImageFormat.PNG
            CompressFormat.JPEG -> org.jetbrains.skia.EncodedImageFormat.JPEG
            else -> org.jetbrains.skia.EncodedImageFormat.WEBP
        }
        val data = image().encodeToData(f, quality) ?: return false
        stream.write(data.bytes)
        return true
    }

    companion object {
        @JvmStatic
        fun createBitmap(source: Bitmap, x: Int, y: Int, width: Int, height: Int): Bitmap {
            val b = org.jetbrains.skia.Bitmap()
            if (!source.skia.extractSubset(b, org.jetbrains.skia.IRect.makeXYWH(x, y, width, height))) return source
            return Bitmap(b.makeClone())
        }
        fun createBitmap(source: Bitmap, x: Int, y: Int, width: Int, height: Int, m: Matrix?, filter: Boolean): Bitmap {
            val cut = createBitmap(source, x, y, width, height)
            if (m == null || m.isIdentity()) return cut
            val r = RectF(0f, 0f, width.toFloat(), height.toFloat()); m.mapRect(r)
            val out = createBitmap(maxOf(1, r.width().toInt()), maxOf(1, r.height().toInt()), Config.ARGB_8888)
            val canvas = org.jetbrains.skia.Canvas(out.skia)
            canvas.translate(-r.left, -r.top)
            canvas.concat(m.skia())
            canvas.drawImage(cut.image(), 0f, 0f)
            return out
        }
        fun createBitmap(colors: IntArray, width: Int, height: Int, config: Config): Bitmap {
            val b = org.jetbrains.skia.Bitmap()
            installArgb(b, colors, 0, width, height)
            return Bitmap(b)
        }
        fun createBitmap(width: Int, height: Int, config: Config): Bitmap {
            val b = org.jetbrains.skia.Bitmap()
            b.allocPixels(ImageInfo.makeN32(width, height, ColorAlphaType.PREMUL))
            return Bitmap(b)
        }

        @JvmStatic
        fun createScaledBitmap(src: Bitmap, dstWidth: Int, dstHeight: Int, filter: Boolean): Bitmap {
            val out = createBitmap(dstWidth, dstHeight, Config.ARGB_8888)
            val canvas = org.jetbrains.skia.Canvas(out.skia)
            canvas.drawImageRect(
                src.image(),
                org.jetbrains.skia.Rect.makeWH(dstWidth.toFloat(), dstHeight.toFloat()),
            )
            return out
        }
    }
}

class SurfaceTexture(texName: Int = 0) {
    fun release() {}
    fun setDefaultBufferSize(w: Int, h: Int) {}
}

class Point(@JvmField var x: Int = 0, @JvmField var y: Int = 0)
class PointF(@JvmField var x: Float = 0f, @JvmField var y: Float = 0f)

object BitmapFactory {
    class Options {
        @JvmField var inJustDecodeBounds: Boolean = false
        @JvmField var inSampleSize: Int = 1
        @JvmField var outWidth: Int = 0
        @JvmField var outHeight: Int = 0
        @JvmField var inPreferredConfig: Bitmap.Config? = null
        @JvmField var outMimeType: String? = null
    }
    @JvmStatic fun decodeByteArray(data: ByteArray, offset: Int, length: Int): Bitmap? = decodeByteArray(data, offset, length, null)
    @JvmStatic fun decodeByteArray(data: ByteArray, offset: Int, length: Int, opts: Options?): Bitmap? = runCatching {
        val image = org.jetbrains.skia.Image.makeFromEncoded(data.copyOfRange(offset, offset + length))
        if (opts?.inJustDecodeBounds == true) { opts.outWidth = image.width; opts.outHeight = image.height; return null }
        val bmp = org.jetbrains.skia.Bitmap()
        bmp.allocN32Pixels(image.width, image.height)
        image.readPixels(bmp)
        Bitmap(bmp)
    }.getOrNull()
    @JvmStatic fun decodeFile(path: String): Bitmap? = runCatching { java.io.File(path).readBytes() }.getOrNull()?.let { decodeByteArray(it, 0, it.size) }
    @JvmStatic fun decodeFile(path: String, opts: Options?): Bitmap? = runCatching { java.io.File(path).readBytes() }.getOrNull()?.let { decodeByteArray(it, 0, it.size, opts) }
    @JvmStatic fun decodeStream(s: java.io.InputStream?): Bitmap? = s?.readBytes()?.let { decodeByteArray(it, 0, it.size) }
}

internal fun installArgb(b: org.jetbrains.skia.Bitmap, colors: IntArray, offset: Int, w: Int, h: Int) {
    val info = org.jetbrains.skia.ImageInfo(w, h, org.jetbrains.skia.ColorType.BGRA_8888, org.jetbrains.skia.ColorAlphaType.UNPREMUL)
    val bytes = java.nio.ByteBuffer.allocate(w * h * 4).order(java.nio.ByteOrder.LITTLE_ENDIAN)
    bytes.asIntBuffer().put(colors, offset, w * h)
    if (b.width != w || b.height != h) b.allocPixels(info)
    b.installPixels(info, bytes.array(), w * 4)
}
