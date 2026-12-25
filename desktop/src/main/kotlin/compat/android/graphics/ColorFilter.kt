package android.graphics

open class ColorFilter {
    open fun skia(): org.jetbrains.skia.ColorFilter = org.jetbrains.skia.ColorFilter.makeMatrix(
        org.jetbrains.skia.ColorMatrix(1f, 0f, 0f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 0f, 0f, 1f, 0f),
    )
}

/** A 4x5 colour matrix; its last column is in 0..255, as Android's is. */
class ColorMatrix() {
    val array: FloatArray = floatArrayOf(1f, 0f, 0f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 0f, 0f, 1f, 0f)

    constructor(src: FloatArray) : this() { set(src) }
    constructor(src: ColorMatrix) : this() { set(src) }

    fun set(src: FloatArray) { src.copyInto(array, 0, 0, 20) }
    fun set(src: ColorMatrix) { src.array.copyInto(array) }
    fun reset() { set(floatArrayOf(1f, 0f, 0f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 0f, 0f, 1f, 0f)) }

    fun setSaturation(sat: Float) {
        reset()
        val inv = 1 - sat
        val r = 0.213f * inv
        val g = 0.715f * inv
        val b = 0.072f * inv
        array[0] = r + sat; array[1] = g; array[2] = b
        array[5] = r; array[6] = g + sat; array[7] = b
        array[10] = r; array[11] = g; array[12] = b + sat
    }

    fun setScale(r: Float, g: Float, b: Float, a: Float) {
        java.util.Arrays.fill(array, 0f)
        array[0] = r; array[6] = g; array[12] = b; array[18] = a
    }

    /** this = this x other, as Android's setConcat(this, other). */
    fun postConcat(post: ColorMatrix) = setConcat(post, this)
    fun preConcat(pre: ColorMatrix) = setConcat(this, pre)

    fun setConcat(a: ColorMatrix, b: ColorMatrix) {
        val out = FloatArray(20)
        var i = 0
        for (j in 0 until 20 step 5) {
            for (k in 0..3) {
                out[i++] = a.array[j] * b.array[k] + a.array[j + 1] * b.array[k + 5] +
                    a.array[j + 2] * b.array[k + 10] + a.array[j + 3] * b.array[k + 15]
            }
            out[i++] = a.array[j] * b.array[4] + a.array[j + 1] * b.array[9] +
                a.array[j + 2] * b.array[14] + a.array[j + 3] * b.array[19] + a.array[j + 4]
        }
        out.copyInto(array)
    }
}

class ColorMatrixColorFilter(matrix: FloatArray) : ColorFilter() {
    private val values = matrix.copyOf(20)

    constructor(matrix: ColorMatrix) : this(matrix.array)

    override fun skia(): org.jetbrains.skia.ColorFilter {
        val v = values.copyOf()
        // Skia takes the offsets in 0..1.
        for (i in intArrayOf(4, 9, 14, 19)) v[i] = v[i] / 255f
        return org.jetbrains.skia.ColorFilter.makeMatrix(org.jetbrains.skia.ColorMatrix(v))
    }
}

class PorterDuffColorFilter(private val color: Int, private val mode: PorterDuff.Mode) : ColorFilter() {
    override fun skia(): org.jetbrains.skia.ColorFilter =
        org.jetbrains.skia.ColorFilter.makeBlend(color, mode.blend().skia())!!
}

class BlendModeColorFilter(private val color: Int, private val mode: BlendMode) : ColorFilter() {
    override fun skia(): org.jetbrains.skia.ColorFilter =
        org.jetbrains.skia.ColorFilter.makeBlend(color, mode.skia())!!
}
