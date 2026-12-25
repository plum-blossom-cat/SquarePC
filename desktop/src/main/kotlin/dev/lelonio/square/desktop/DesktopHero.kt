// The big cover at the top of a page, for a window rather than a phone.
//
// On a phone the header is about as wide as the cover is sharp, and the app
// crops the cover to fill it. A window is three or four times wider: the same
// crop is a thin strip of a 640-pixel picture stretched over 2000 pixels. Here
// the cover keeps its shape at the header's height, in the middle, with its
// sides dissolving into a blurred copy of itself that fills the rest.
package dev.lelonio.square.desktop

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt

object DesktopHero {
    /** Below this share of the width, the cover is shown whole rather than cropped across. */
    private const val WHOLE_BELOW = 0.85f

    /** How much of each side of the cover fades into the blur. */
    private const val SIDE_FADE = 0.26f

    /** The share of the blurred cover, from each side, stretched out to fill the header. */
    private const val EDGE_SHARE = 0.12f

    /** Columns each fading side is drawn in. */
    private const val FADE_STEPS = 40

    fun draw(scope: DrawScope, cover: ImageBitmap, blur: ImageBitmap?, zoom: Float, cropped: DrawScope.() -> Unit) = with(scope) {
        val aspect = cover.width.toFloat() / cover.height
        val wholeWidth = size.height * aspect
        if (!DesktopShell.active || wholeWidth >= size.width * WHOLE_BELOW || size.height <= 0f) {
            cropped()
            return@with
        }
        // The rest of the header: the cover's own edges, blurred, carried out
        // to the sides, so the colour either side of the sharp copy is the
        // colour it ends on.
        val left = (size.width - wholeWidth) / 2f
        val soft = blur ?: cover
        val edge = (soft.width * EDGE_SHARE).roundToInt().coerceAtLeast(1)
        val seam = wholeWidth * SIDE_FADE
        drawImage(
            image = soft,
            srcOffset = IntOffset(0, 0),
            srcSize = IntSize(edge, soft.height),
            dstOffset = IntOffset(0, 0),
            dstSize = IntSize((left + seam).roundToInt(), size.height.roundToInt()),
            filterQuality = FilterQuality.Medium,
        )
        drawImage(
            image = soft,
            srcOffset = IntOffset(soft.width - edge, 0),
            srcSize = IntSize(edge, soft.height),
            dstOffset = IntOffset((left + wholeWidth - seam).roundToInt(), 0),
            dstSize = IntSize((size.width - (left + wholeWidth - seam)).roundToInt(), size.height.roundToInt()),
            filterQuality = FilterQuality.Medium,
        )
        drawRect(Color.Black.copy(alpha = 0.18f))

        // The sharp copy in columns, its sides fading out column by column:
        // drawn straight onto the page, with no layer to mask.
        val h = size.height.roundToInt()
        val fadePx = wholeWidth * SIDE_FADE
        val scale = cover.width / wholeWidth
        fun column(x0: Float, x1: Float, alpha: Float) {
            val sx0 = (x0 * scale).roundToInt().coerceIn(0, cover.width - 1)
            val sx1 = (x1 * scale).roundToInt().coerceIn(sx0 + 1, cover.width)
            drawImage(
                image = cover,
                srcOffset = IntOffset(sx0, 0),
                srcSize = IntSize(sx1 - sx0, cover.height),
                dstOffset = IntOffset((left + x0).roundToInt(), 0),
                dstSize = IntSize(((left + x1).roundToInt() - (left + x0).roundToInt()).coerceAtLeast(1), h),
                alpha = alpha,
                filterQuality = FilterQuality.High,
            )
        }
        val steps = FADE_STEPS
        for (i in 0 until steps) {
            val t0 = fadePx * i / steps
            val t1 = fadePx * (i + 1) / steps
            val mid = (i + 0.5f) / steps
            val alpha = mid * mid * (3f - 2f * mid)
            column(t0, t1, alpha)
            column(wholeWidth - t1, wholeWidth - t0, alpha)
        }
        column(fadePx, wholeWidth - fadePx, 1f)
    }

    /** [image] filling [area], cropped to its shape and centred. */
    @Suppress("unused")
    private fun DrawScope.drawFill(image: ImageBitmap, area: Size) {
        val ratio = area.width / area.height
        val w = image.width
        val h = image.height
        val (offset, shown) = if (w.toFloat() / h > ratio) {
            val visible = (h * ratio).roundToInt().coerceIn(1, w)
            IntOffset((w - visible) / 2, 0) to IntSize(visible, h)
        } else {
            val visible = (w / ratio).roundToInt().coerceIn(1, h)
            IntOffset(0, (h - visible) / 2) to IntSize(w, visible)
        }
        drawImage(
            image = image,
            srcOffset = offset,
            srcSize = shown,
            dstSize = IntSize(area.width.roundToInt(), area.height.roundToInt()),
            filterQuality = FilterQuality.Medium,
        )
    }
}
