package android.graphics

class RectF(@JvmField var left: Float = 0f, @JvmField var top: Float = 0f, @JvmField var right: Float = 0f, @JvmField var bottom: Float = 0f) {
    constructor(r: RectF) : this(r.left, r.top, r.right, r.bottom)
    fun width(): Float = right - left
    fun height(): Float = bottom - top
    fun centerX(): Float = (left + right) / 2f
    fun centerY(): Float = (top + bottom) / 2f
    fun set(l: Float, t: Float, r: Float, b: Float) { left = l; top = t; right = r; bottom = b }
    fun inset(dx: Float, dy: Float) { left += dx; top += dy; right -= dx; bottom -= dy }
    fun offset(dx: Float, dy: Float) { left += dx; right += dx; top += dy; bottom += dy }
    fun contains(x: Float, y: Float): Boolean = x >= left && x < right && y >= top && y < bottom
    fun skia(): org.jetbrains.skia.Rect = org.jetbrains.skia.Rect.makeLTRB(left, top, right, bottom)
}

class Rect(@JvmField var left: Int = 0, @JvmField var top: Int = 0, @JvmField var right: Int = 0, @JvmField var bottom: Int = 0) {
    fun intersect(l: Int, t: Int, r: Int, b: Int): Boolean {
        if (left < r && l < right && top < b && t < bottom) {
            if (left < l) left = l; if (top < t) top = t; if (right > r) right = r; if (bottom > b) bottom = b
            return true
        }
        return false
    }
    fun intersect(o: Rect): Boolean = intersect(o.left, o.top, o.right, o.bottom)
    fun width(): Int = right - left
    fun height(): Int = bottom - top
    fun set(l: Int, t: Int, r: Int, b: Int) { left = l; top = t; right = r; bottom = b }
}
