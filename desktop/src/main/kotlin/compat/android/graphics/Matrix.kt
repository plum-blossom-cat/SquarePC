package android.graphics

import org.jetbrains.skia.Matrix33

/** A 3x3 matrix, row-major, as Android's. */
class Matrix() {
    val values: FloatArray = floatArrayOf(1f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 1f)

    constructor(src: Matrix) : this() { set(src) }

    fun set(src: Matrix) { src.values.copyInto(values) }
    fun reset() { floatArrayOf(1f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 1f).copyInto(values) }
    fun setValues(v: FloatArray) { v.copyInto(values, 0, 0, 9) }
    fun getValues(out: FloatArray) { values.copyInto(out) }
    fun isIdentity(): Boolean = values.contentEquals(floatArrayOf(1f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 1f))

    private fun concatPost(m: FloatArray) {
        val a = values.copyOf()
        for (r in 0..2) for (c in 0..2) {
            values[r * 3 + c] = m[r * 3] * a[c] + m[r * 3 + 1] * a[3 + c] + m[r * 3 + 2] * a[6 + c]
        }
    }
    private fun concatPre(m: FloatArray) {
        val a = values.copyOf()
        for (r in 0..2) for (c in 0..2) {
            values[r * 3 + c] = a[r * 3] * m[c] + a[r * 3 + 1] * m[3 + c] + a[r * 3 + 2] * m[6 + c]
        }
    }

    fun setTranslate(dx: Float, dy: Float) { reset(); values[2] = dx; values[5] = dy }
    fun setScale(sx: Float, sy: Float) { reset(); values[0] = sx; values[4] = sy }
    fun setScale(sx: Float, sy: Float, px: Float, py: Float) {
        reset(); values[0] = sx; values[4] = sy; values[2] = px - sx * px; values[5] = py - sy * py
    }
    fun postTranslate(dx: Float, dy: Float): Boolean { concatPost(floatArrayOf(1f, 0f, dx, 0f, 1f, dy, 0f, 0f, 1f)); return true }
    fun preTranslate(dx: Float, dy: Float): Boolean { concatPre(floatArrayOf(1f, 0f, dx, 0f, 1f, dy, 0f, 0f, 1f)); return true }
    fun postScale(sx: Float, sy: Float): Boolean { concatPost(floatArrayOf(sx, 0f, 0f, 0f, sy, 0f, 0f, 0f, 1f)); return true }
    fun preScale(sx: Float, sy: Float): Boolean { concatPre(floatArrayOf(sx, 0f, 0f, 0f, sy, 0f, 0f, 0f, 1f)); return true }
    fun postScale(sx: Float, sy: Float, px: Float, py: Float): Boolean {
        postTranslate(-px, -py); postScale(sx, sy); postTranslate(px, py); return true
    }
    fun postRotate(degrees: Float): Boolean {
        val r = Math.toRadians(degrees.toDouble())
        val c = kotlin.math.cos(r).toFloat()
        val s = kotlin.math.sin(r).toFloat()
        concatPost(floatArrayOf(c, -s, 0f, s, c, 0f, 0f, 0f, 1f)); return true
    }
    fun postRotate(degrees: Float, px: Float, py: Float): Boolean {
        postTranslate(-px, -py); postRotate(degrees); postTranslate(px, py); return true
    }
    fun postConcat(other: Matrix): Boolean { concatPost(other.values); return true }
    fun setConcat(a: Matrix, b: Matrix): Boolean { set(a); concatPost0(b.values); return true }
    private fun concatPost0(m: FloatArray) { val t = Matrix(); t.setValues(m); preConcat(t) }
    fun setRotate(degrees: Float) { reset(); postRotate(degrees) }
    fun setRotate(degrees: Float, px: Float, py: Float) { reset(); postRotate(degrees, px, py) }
    fun preRotate(degrees: Float): Boolean { val t = Matrix(); t.setRotate(degrees); return preConcat(t) }
    fun preRotate(degrees: Float, px: Float, py: Float): Boolean { val t = Matrix(); t.setRotate(degrees, px, py); return preConcat(t) }
    fun setSkew(kx: Float, ky: Float) { reset(); values[1] = kx; values[3] = ky }
    fun postSkew(kx: Float, ky: Float): Boolean { concatPost(floatArrayOf(1f, kx, 0f, ky, 1f, 0f, 0f, 0f, 1f)); return true }
    fun setRectToRect(src: RectF, dst: RectF, stf: ScaleToFit): Boolean {
        if (src.width() <= 0f || src.height() <= 0f) { reset(); return false }
        var sx = dst.width() / src.width(); var sy = dst.height() / src.height()
        var tx = dst.left - src.left * sx; var ty = dst.top - src.top * sy
        if (stf != ScaleToFit.FILL) {
            val s = minOf(sx, sy)
            val dx = dst.width() - src.width() * s; val dy = dst.height() - src.height() * s
            val f = when (stf) { ScaleToFit.START -> 0f; ScaleToFit.CENTER -> 0.5f; else -> 1f }
            sx = s; sy = s
            tx = dst.left - src.left * s + dx * f; ty = dst.top - src.top * s + dy * f
        }
        values[0] = sx; values[1] = 0f; values[2] = tx; values[3] = 0f; values[4] = sy; values[5] = ty
        values[6] = 0f; values[7] = 0f; values[8] = 1f
        return true
    }
    fun mapRect(r: RectF): Boolean {
        val xs = floatArrayOf(r.left, r.right, r.left, r.right); val ys = floatArrayOf(r.top, r.top, r.bottom, r.bottom)
        val px = FloatArray(4); val py = FloatArray(4)
        for (i in 0..3) { px[i] = values[0] * xs[i] + values[1] * ys[i] + values[2]; py[i] = values[3] * xs[i] + values[4] * ys[i] + values[5] }
        r.left = px.min(); r.right = px.max(); r.top = py.min(); r.bottom = py.max()
        return true
    }
    fun mapPoints(pts: FloatArray) {
        var i = 0
        while (i + 1 < pts.size) { val x = pts[i]; val y = pts[i + 1]; pts[i] = values[0] * x + values[1] * y + values[2]; pts[i + 1] = values[3] * x + values[4] * y + values[5]; i += 2 }
    }
    fun invert(out: Matrix): Boolean {
        val a = values[0]; val b = values[1]; val c = values[2]; val d = values[3]; val e = values[4]; val f = values[5]
        val det = a * e - b * d
        if (det == 0f) return false
        out.setValues(floatArrayOf(e / det, -b / det, (b * f - c * e) / det, -d / det, a / det, (c * d - a * f) / det, 0f, 0f, 1f))
        return true
    }
    enum class ScaleToFit { FILL, START, CENTER, END }
    fun preConcat(other: Matrix): Boolean { concatPre(other.values); return true }

    // Matrix33(FloatArray) is internal in Kotlin but public in the bytecode.
    fun skia(): Matrix33 = MATRIX33_CTOR.newInstance(values.copyOf())

    companion object {
        const val MSCALE_X = 0
        const val MSKEW_X = 1
        const val MTRANS_X = 2
        const val MSKEW_Y = 3
        const val MSCALE_Y = 4
        const val MTRANS_Y = 5
        const val MPERSP_0 = 6
        const val MPERSP_1 = 7
        const val MPERSP_2 = 8
    }
}

private val MATRIX33_CTOR = Matrix33::class.java.getDeclaredConstructor(FloatArray::class.java).apply { isAccessible = true }
