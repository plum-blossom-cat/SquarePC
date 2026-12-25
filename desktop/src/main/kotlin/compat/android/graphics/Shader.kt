// android.graphics shaders on Skia. Android draws with Skia too, so each of
// these is the same Skia object the phone would make.
package android.graphics

import org.jetbrains.skia.FilterMipmap
import org.jetbrains.skia.FilterMode
import org.jetbrains.skia.FilterTileMode
import org.jetbrains.skia.Matrix33
import org.jetbrains.skia.MipmapMode
import org.jetbrains.skia.RuntimeEffect
import org.jetbrains.skia.RuntimeShaderBuilder
import org.jetbrains.skia.SamplingMode

open class Shader {
    enum class TileMode {
        CLAMP, REPEAT, MIRROR, DECAL;

        fun skia(): FilterTileMode = when (this) {
            CLAMP -> FilterTileMode.CLAMP
            REPEAT -> FilterTileMode.REPEAT
            MIRROR -> FilterTileMode.MIRROR
            DECAL -> FilterTileMode.DECAL
        }

        fun compose(): androidx.compose.ui.graphics.TileMode = when (this) {
            CLAMP -> androidx.compose.ui.graphics.TileMode.Clamp
            REPEAT -> androidx.compose.ui.graphics.TileMode.Repeated
            MIRROR -> androidx.compose.ui.graphics.TileMode.Mirror
            DECAL -> androidx.compose.ui.graphics.TileMode.Decal
        }
    }

    internal var local: Matrix? = null

    fun setLocalMatrix(matrix: Matrix?) { local = matrix }
    fun getLocalMatrix(out: Matrix): Boolean { local?.let { out.set(it) }; return local != null }

    /** The Skia shader this stands for, made now (uniforms set since are in it). */
    open fun skia(): org.jetbrains.skia.Shader = org.jetbrains.skia.Shader.makeEmpty()
}

class RuntimeShader(val builder: RuntimeShaderBuilder) : Shader() {
    constructor(shader: String) : this(RuntimeShaderBuilder(RuntimeEffect.makeForShader(shader)))

    fun setFloatUniform(name: String, value: Float) = builder.uniform(name, value)
    fun setFloatUniform(name: String, value1: Float, value2: Float) = builder.uniform(name, value1, value2)
    fun setFloatUniform(name: String, value1: Float, value2: Float, value3: Float) = builder.uniform(name, value1, value2, value3)
    fun setFloatUniform(name: String, value1: Float, value2: Float, value3: Float, value4: Float) =
        builder.uniform(name, value1, value2, value3, value4)
    fun setFloatUniform(name: String, values: FloatArray) = builder.uniform(name, values)
    fun setIntUniform(name: String, value: Int) = builder.uniform(name, value)
    fun setIntUniform(name: String, value1: Int, value2: Int) = builder.uniform(name, value1, value2)
    fun setIntUniform(name: String, value1: Int, value2: Int, value3: Int) = builder.uniform(name, value1, value2, value3)
    fun setIntUniform(name: String, value1: Int, value2: Int, value3: Int, value4: Int) =
        builder.uniform(name, value1, value2, value3, value4)
    fun setIntUniform(name: String, values: IntArray) {
        when (values.size) {
            1 -> builder.uniform(name, values[0])
            2 -> builder.uniform(name, values[0], values[1])
            3 -> builder.uniform(name, values[0], values[1], values[2])
            4 -> builder.uniform(name, values[0], values[1], values[2], values[3])
            else -> builder.uniform(name, FloatArray(values.size) { values[it].toFloat() })
        }
    }
    fun setColorUniform(name: String, color: Int) {
        val a = ((color ushr 24) and 0xff) / 255f
        val r = ((color ushr 16) and 0xff) / 255f
        val g = ((color ushr 8) and 0xff) / 255f
        val b = (color and 0xff) / 255f
        builder.uniform(name, r * a, g * a, b * a, a)
    }
    fun setColorUniform(name: String, color: Long) = setColorUniform(name, Color.toArgb(color))
    fun setInputShader(name: String, shader: Shader) = builder.child(name, shader.skia())
    fun setInputBuffer(name: String, shader: BitmapShader) = builder.child(name, shader.skia())

    override fun skia(): org.jetbrains.skia.Shader = builder.makeShader(local?.skia())
}

class BitmapShader(val bitmap: Bitmap, private val tileX: TileMode, private val tileY: TileMode) : Shader() {
    var filterMode: Int = FILTER_MODE_DEFAULT

    override fun skia(): org.jetbrains.skia.Shader {
        val sampling = if (filterMode == FILTER_MODE_NEAREST) SamplingMode.DEFAULT
        else FilterMipmap(FilterMode.LINEAR, MipmapMode.NONE)
        return bitmap.image().makeShader(tileX.skia(), tileY.skia(), sampling, local?.skia())
    }

    companion object {
        const val FILTER_MODE_DEFAULT = 0
        const val FILTER_MODE_NEAREST = 1
        const val FILTER_MODE_LINEAR = 2
    }
}

class RadialGradient(
    private val centerX: Float,
    private val centerY: Float,
    private val radius: Float,
    private val colors: IntArray,
    private val stops: FloatArray?,
    private val tile: TileMode,
) : Shader() {
    constructor(centerX: Float, centerY: Float, radius: Float, centerColor: Int, edgeColor: Int, tile: TileMode) :
        this(centerX, centerY, radius, intArrayOf(centerColor, edgeColor), null, tile)

    override fun skia(): org.jetbrains.skia.Shader = org.jetbrains.skia.Shader.makeRadialGradient(centerX, centerY, radius, gradientOf(colors, stops, tile), local?.skia())
}

class LinearGradient(
    private val x0: Float,
    private val y0: Float,
    private val x1: Float,
    private val y1: Float,
    private val colors: IntArray,
    private val stops: FloatArray?,
    private val tile: TileMode,
) : Shader() {
    constructor(x0: Float, y0: Float, x1: Float, y1: Float, color0: Int, color1: Int, tile: TileMode) :
        this(x0, y0, x1, y1, intArrayOf(color0, color1), null, tile)

    override fun skia(): org.jetbrains.skia.Shader = org.jetbrains.skia.Shader.makeLinearGradient(x0, y0, x1, y1, gradientOf(colors, stops, tile), local?.skia())
}


class SweepGradient : Shader {
    private val cx: Float; private val cy: Float; private val colors: IntArray; private val positions: FloatArray?
    constructor(cx: Float, cy: Float, colors: IntArray, positions: FloatArray?) : super() { this.cx = cx; this.cy = cy; this.colors = colors; this.positions = positions }
    constructor(cx: Float, cy: Float, color0: Int, color1: Int) : this(cx, cy, intArrayOf(color0, color1), null)
    override fun skia(): org.jetbrains.skia.Shader = org.jetbrains.skia.Shader.makeSweepGradient(cx, cy, gradientOf(colors, positions, TileMode.CLAMP), local?.skia())
}

class ComposeShader(private val a: Shader, private val b: Shader, private val mode: PorterDuff.Mode) : Shader() {
    override fun skia(): org.jetbrains.skia.Shader = org.jetbrains.skia.Shader.makeBlend(mode.blend().skia(), b.skia(), a.skia())
        .let { s -> local?.let { s.makeWithLocalMatrix(it.skia()) } ?: s }
}

internal fun gradientOf(colors: IntArray, stops: FloatArray?, tile: Shader.TileMode): org.jetbrains.skia.Gradient =
    org.jetbrains.skia.Gradient(org.jetbrains.skia.Gradient.Colors(Array(colors.size) { org.jetbrains.skia.Color4f(colors[it]) }, stops, tile.skia()))
