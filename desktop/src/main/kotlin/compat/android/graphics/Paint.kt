package android.graphics

import org.jetbrains.skia.FilterBlurMode
import org.jetbrains.skia.PaintMode
import org.jetbrains.skia.PaintStrokeCap
import org.jetbrains.skia.PaintStrokeJoin

/** android.graphics.Paint, turned into a Skia paint at the moment it draws. */
open class Paint(flags: Int = 0) {
    constructor(other: Paint) : this(0) { set(other) }

    enum class Style { FILL, STROKE, FILL_AND_STROKE }
    enum class Cap { BUTT, ROUND, SQUARE }
    enum class Join { MITER, ROUND, BEVEL }

    var isAntiAlias: Boolean = (flags and ANTI_ALIAS_FLAG) != 0
    var isDither: Boolean = (flags and DITHER_FLAG) != 0
    var isFilterBitmap: Boolean = (flags and FILTER_BITMAP_FLAG) != 0
    var color: Int = 0xFF000000.toInt()
    var alpha: Int
        get() = (color ushr 24) and 0xff
        @JvmName("setAlphaProperty") set(v) { color = (color and 0x00ffffff) or ((v and 0xff) shl 24) }
    /** Android code calls this as a method as well as through the property. */
    fun setAlpha(a: Int) { alpha = a }

    var style: Style = Style.FILL
    var strokeWidth: Float = 0f
    var strokeCap: Cap = Cap.BUTT
    var strokeJoin: Join = Join.MITER
    var shader: Shader? = null
    var xfermode: Xfermode? = null
    var blendMode: BlendMode? = null
    var maskFilter: MaskFilter? = null
    var colorFilter: ColorFilter? = null

    fun set(o: Paint) {
        isAntiAlias = o.isAntiAlias; isDither = o.isDither; isFilterBitmap = o.isFilterBitmap
        color = o.color; style = o.style; strokeWidth = o.strokeWidth; strokeCap = o.strokeCap
        strokeJoin = o.strokeJoin; shader = o.shader; xfermode = o.xfermode; blendMode = o.blendMode
        maskFilter = o.maskFilter; colorFilter = o.colorFilter
    }

    fun setARGB(a: Int, r: Int, g: Int, b: Int) { color = Color.argb(a, r, g, b) }
    fun reset() { set(Paint()) }

    fun skia(): org.jetbrains.skia.Paint = org.jetbrains.skia.Paint().also { p ->
        p.isAntiAlias = isAntiAlias
        p.isDither = isDither
        p.color = color
        p.mode = when (style) {
            Style.FILL -> PaintMode.FILL
            Style.STROKE -> PaintMode.STROKE
            Style.FILL_AND_STROKE -> PaintMode.STROKE_AND_FILL
        }
        p.strokeWidth = strokeWidth
        p.strokeCap = when (strokeCap) { Cap.BUTT -> PaintStrokeCap.BUTT; Cap.ROUND -> PaintStrokeCap.ROUND; Cap.SQUARE -> PaintStrokeCap.SQUARE }
        p.strokeJoin = when (strokeJoin) { Join.MITER -> PaintStrokeJoin.MITER; Join.ROUND -> PaintStrokeJoin.ROUND; Join.BEVEL -> PaintStrokeJoin.BEVEL }
        shader?.let { p.shader = it.skia() }
        (blendMode ?: (xfermode as? PorterDuffXfermode)?.blend)?.let { p.blendMode = it.skia() }
        maskFilter?.let { p.maskFilter = it.skia() }
        colorFilter?.let { p.colorFilter = it.skia() }
    }

    companion object {
        const val ANTI_ALIAS_FLAG = 1
        const val FILTER_BITMAP_FLAG = 2
        const val DITHER_FLAG = 4
    }
}

open class Xfermode

class PorterDuffXfermode(val mode: PorterDuff.Mode) : Xfermode() {
    internal val blend: BlendMode get() = mode.blend()
}

class PorterDuff {
    enum class Mode {
        CLEAR, SRC, DST, SRC_OVER, DST_OVER, SRC_IN, DST_IN, SRC_OUT, DST_OUT, SRC_ATOP, DST_ATOP, XOR,
        DARKEN, LIGHTEN, MULTIPLY, SCREEN, ADD, OVERLAY;

        fun blend(): BlendMode = when (this) {
            ADD -> BlendMode.PLUS
            MULTIPLY -> BlendMode.MODULATE
            else -> BlendMode.valueOf(name)
        }
    }
}

enum class BlendMode {
    CLEAR, SRC, DST, SRC_OVER, DST_OVER, SRC_IN, DST_IN, SRC_OUT, DST_OUT, SRC_ATOP, DST_ATOP, XOR, PLUS, MODULATE,
    SCREEN, OVERLAY, DARKEN, LIGHTEN, COLOR_DODGE, COLOR_BURN, HARD_LIGHT, SOFT_LIGHT, DIFFERENCE, EXCLUSION, MULTIPLY,
    HUE, SATURATION, COLOR, LUMINOSITY;

    fun skia(): org.jetbrains.skia.BlendMode = org.jetbrains.skia.BlendMode.valueOf(name)
}

open class MaskFilter {
    open fun skia(): org.jetbrains.skia.MaskFilter? = null
}

class BlurMaskFilter(private val radius: Float, private val blur: Blur) : MaskFilter() {
    enum class Blur { NORMAL, SOLID, OUTER, INNER }

    override fun skia(): org.jetbrains.skia.MaskFilter = org.jetbrains.skia.MaskFilter.makeBlur(
        when (blur) {
            Blur.NORMAL -> FilterBlurMode.NORMAL
            Blur.SOLID -> FilterBlurMode.SOLID
            Blur.OUTER -> FilterBlurMode.OUTER
            Blur.INNER -> FilterBlurMode.INNER
        },
        RenderEffect.sigma(radius),
    )
}
