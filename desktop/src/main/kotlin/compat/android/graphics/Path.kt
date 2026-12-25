package android.graphics

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect as CRect

/** android.graphics.Path as a view of a Compose path (asAndroidPath() on the desktop). */
class Path(val compose: androidx.compose.ui.graphics.Path = androidx.compose.ui.graphics.Path()) {
    enum class Direction { CW, CCW }
    enum class FillType { WINDING, EVEN_ODD, INVERSE_WINDING, INVERSE_EVEN_ODD }

    fun reset() = compose.reset()
    fun rewind() = compose.rewind()
    fun close() = compose.close()
    fun moveTo(x: Float, y: Float) = compose.moveTo(x, y)
    fun lineTo(x: Float, y: Float) = compose.lineTo(x, y)
    fun rMoveTo(dx: Float, dy: Float) = compose.relativeMoveTo(dx, dy)
    fun rLineTo(dx: Float, dy: Float) = compose.relativeLineTo(dx, dy)
    fun quadTo(x1: Float, y1: Float, x2: Float, y2: Float) = compose.quadraticTo(x1, y1, x2, y2)
    fun cubicTo(x1: Float, y1: Float, x2: Float, y2: Float, x3: Float, y3: Float) = compose.cubicTo(x1, y1, x2, y2, x3, y3)
    fun arcTo(oval: RectF, startAngle: Float, sweepAngle: Float, forceMoveTo: Boolean) =
        compose.arcTo(CRect(oval.left, oval.top, oval.right, oval.bottom), startAngle, sweepAngle, forceMoveTo)
    fun arcTo(oval: RectF, startAngle: Float, sweepAngle: Float) = arcTo(oval, startAngle, sweepAngle, false)
    fun arcTo(l: Float, t: Float, r: Float, b: Float, startAngle: Float, sweepAngle: Float, forceMoveTo: Boolean) =
        compose.arcTo(CRect(l, t, r, b), startAngle, sweepAngle, forceMoveTo)
    fun addCircle(x: Float, y: Float, radius: Float, dir: Direction) =
        compose.addOval(CRect(center = Offset(x, y), radius = radius))
    fun addOval(oval: RectF, dir: Direction) = compose.addOval(CRect(oval.left, oval.top, oval.right, oval.bottom))
    fun addRect(l: Float, t: Float, r: Float, b: Float, dir: Direction) = compose.addRect(CRect(l, t, r, b))
    fun addRect(rect: RectF, dir: Direction) = compose.addRect(CRect(rect.left, rect.top, rect.right, rect.bottom))
    var fillType: FillType
        get() = if (compose.fillType == androidx.compose.ui.graphics.PathFillType.EvenOdd) FillType.EVEN_ODD else FillType.WINDING
        set(v) {
            compose.fillType = if (v == FillType.EVEN_ODD || v == FillType.INVERSE_EVEN_ODD)
                androidx.compose.ui.graphics.PathFillType.EvenOdd else androidx.compose.ui.graphics.PathFillType.NonZero
        }
}
