// Drawing android.graphics paints on Compose's native canvas, which is Skia's on
// the desktop. Imported by every synced file (see tools/sync.py).
package dev.lelonio.square.desktop.compat

import android.graphics.Paint
import android.graphics.RectF
import org.jetbrains.skia.Canvas
import org.jetbrains.skia.RRect
import org.jetbrains.skia.Rect
import androidx.compose.ui.graphics.asSkiaPath

fun Canvas.drawCircle(cx: Float, cy: Float, radius: Float, paint: Paint): Canvas = drawCircle(cx, cy, radius, paint.skia())
fun Canvas.drawRect(left: Float, top: Float, right: Float, bottom: Float, paint: Paint): Canvas =
    drawRect(Rect.makeLTRB(left, top, right, bottom), paint.skia())
fun Canvas.drawRect(rect: RectF, paint: Paint): Canvas = drawRect(rect.skia(), paint.skia())
fun Canvas.drawRoundRect(left: Float, top: Float, right: Float, bottom: Float, rx: Float, ry: Float, paint: Paint): Canvas =
    drawRRect(RRect.makeLTRB(left, top, right, bottom, rx, ry), paint.skia())
fun Canvas.drawOval(left: Float, top: Float, right: Float, bottom: Float, paint: Paint): Canvas =
    drawOval(Rect.makeLTRB(left, top, right, bottom), paint.skia())
fun Canvas.drawArc(left: Float, top: Float, right: Float, bottom: Float, start: Float, sweep: Float, useCenter: Boolean, paint: Paint): Canvas =
    drawArc(left, top, right, bottom, start, sweep, useCenter, paint.skia())
fun Canvas.drawPaint(paint: Paint): Canvas = drawPaint(paint.skia())
fun Canvas.drawPath(path: android.graphics.Path, paint: Paint): Canvas =
    drawPath(path.compose.asSkiaPath(), paint.skia())
fun Canvas.drawBitmap(bitmap: android.graphics.Bitmap, left: Float, top: Float, paint: Paint?): Canvas =
    drawImage(bitmap.image(), left, top, paint?.skia())
