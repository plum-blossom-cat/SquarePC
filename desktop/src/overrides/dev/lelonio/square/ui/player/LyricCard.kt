// Desktop twin of LyricCard: the same picture of a held line (the words large
// over the cover blurred, the song's name above, the mark at the foot), drawn
// with Skia and put on the clipboard, ready to paste into a chat.
package dev.lelonio.square.ui.player

import android.content.Context
import android.graphics.Bitmap
import androidx.core.graphics.drawable.toBitmap
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import dev.lelonio.square.desktop.compat.DesktopShare
import dev.lelonio.square.desktop.compat.drawable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.skia.Canvas
import org.jetbrains.skia.Color
import org.jetbrains.skia.Data
import org.jetbrains.skia.FontMgr
import org.jetbrains.skia.FontVariation
import org.jetbrains.skia.Paint
import org.jetbrains.skia.PaintMode
import org.jetbrains.skia.PaintStrokeCap
import org.jetbrains.skia.PathBuilder
import org.jetbrains.skia.RRect
import org.jetbrains.skia.Rect
import org.jetbrains.skia.SamplingMode
import org.jetbrains.skia.Typeface
import org.jetbrains.skia.paragraph.FontCollection
import org.jetbrains.skia.paragraph.Paragraph
import org.jetbrains.skia.paragraph.ParagraphBuilder
import org.jetbrains.skia.paragraph.ParagraphStyle
import org.jetbrains.skia.paragraph.TextStyle
import org.jetbrains.skia.paragraph.TypefaceFontProvider

object LyricCard {
    private const val WIDTH = 1080
    private const val HEIGHT = 1350
    private const val MARGIN = 96f

    suspend fun share(
        context: Context,
        line: String,
        title: String,
        artist: String,
        artworkUrl: String?,
        accent: Int,
    ) {
        val cover = artworkUrl?.let { loadCover(it) }
        val card = withContext(Dispatchers.Default) { draw(line.trim(), title, artist, cover, accent) }
        DesktopShare.image(context, card)
    }

    private suspend fun loadCover(url: String): Bitmap? = runCatching {
        val request = ImageRequest.Builder(coil3.PlatformContext.INSTANCE).data(url).size(512).build()
        val result = SingletonImageLoader.get(coil3.PlatformContext.INSTANCE).execute(request) as? SuccessResult
        result?.drawable?.toBitmap()
    }.getOrNull()

    private val inter: Typeface? by lazy {
        runCatching {
            LyricCard::class.java.getResourceAsStream("/font/inter.ttf")!!.use {
                FontMgr.default.makeFromData(Data.makeFromBytes(it.readBytes()))
            }
        }.getOrNull()
    }

    /**
     * Inter in the three weights the card uses, each under a name of its own:
     * a paragraph finds its fonts by name. Other scripts come from Windows' own.
     */
    private val fonts by lazy {
        val own = TypefaceFontProvider()
        inter?.let { face -> WEIGHTS.forEach { own.registerTypeface(face.makeClone(FontVariation("wght", it)), family(it)) } }
        FontCollection().apply {
            setAssetFontManager(own)
            setDefaultFontManager(FontMgr.default)
        }
    }

    private val WEIGHTS = listOf(500f, 700f, 800f)
    private fun family(weight: Float) = "SquareInter${weight.toInt()}"

    private fun words(
        text: String,
        size: Float,
        weight: Float,
        color: Int,
        width: Float,
        lines: Int = 0,
        spacing: Float = 0f,
    ): Paragraph {
        val style = TextStyle().apply {
            this.color = color
            fontSize = size
            letterSpacing = spacing * size
            fontFamilies = arrayOf(family(weight))
        }
        val paragraph = ParagraphStyle().apply {
            textStyle = style
            if (lines > 0) {
                maxLinesCount = lines
                ellipsis = "…"
            }
        }
        return ParagraphBuilder(paragraph, fonts).pushStyle(style).addText(text).build().layout(width)
    }

    internal fun draw(line: String, title: String, artist: String, cover: Bitmap?, accent: Int): Bitmap {
        val card = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(card.skia)
        val all = Rect.makeWH(WIDTH.toFloat(), HEIGHT.toFloat())

        // The ground: the cover, so small it is only its colours, stretched
        // back over the card. Without one, the song's colour fading to black.
        val picture = cover?.image()
        if (picture != null) {
            val tiny = Bitmap.createScaledBitmap(cover, 12, 15, true).image()
            canvas.drawImageRect(tiny, Rect.makeWH(12f, 15f), all, SamplingMode.LINEAR, Paint(), true)
        } else {
            canvas.drawRect(all, Paint().apply {
                shader = android.graphics.LinearGradient(
                    0f, 0f, 0f, HEIGHT.toFloat(), accent, Color.BLACK, android.graphics.Shader.TileMode.CLAMP,
                ).skia()
            })
        }
        canvas.drawRect(all, Paint().apply { color = Color.makeARGB(110, 0, 0, 0) })

        // The song, at the top: its cover and its name.
        val thumb = 168f
        var textLeft = MARGIN
        if (picture != null) {
            val box = Rect.makeXYWH(MARGIN, MARGIN, thumb, thumb)
            canvas.save()
            canvas.clipRRect(RRect.makeLTRB(box.left, box.top, box.right, box.bottom, 20f), true)
            canvas.drawImageRect(
                picture, Rect.makeWH(picture.width.toFloat(), picture.height.toFloat()), box,
                SamplingMode.MITCHELL, Paint(), true,
            )
            canvas.restore()
            textLeft = MARGIN + thumb + 36f
        }
        val nameWidth = WIDTH - MARGIN - textLeft
        val name = words(title, 46f, 700f, Color.WHITE, nameWidth, lines = 1)
        val by = words(artist, 38f, 500f, Color.makeARGB(190, 255, 255, 255), nameWidth, lines = 1)
        val namesTop = MARGIN + (thumb - name.height - by.height - 6f) / 2f
        name.paint(canvas, textLeft, namesTop)
        by.paint(canvas, textLeft, namesTop + name.height + 6f)

        // The line, as large as fits between the song and the foot.
        val top = MARGIN + thumb + 80f
        val bottom = HEIGHT - MARGIN - 80f
        var size = 104f
        var shown = words(line, size, 800f, Color.WHITE, WIDTH - MARGIN * 2, spacing = -0.02f)
        while (shown.height > bottom - top && size > 40f) {
            size -= 6f
            shown = words(line, size, 800f, Color.WHITE, WIDTH - MARGIN * 2, spacing = -0.02f)
        }
        shown.paint(canvas, MARGIN, top + (bottom - top - shown.height) / 2f)

        drawWordmark(canvas, MARGIN, HEIGHT - MARGIN, brighten(accent))
        return card
    }

    /** The app's name in its own drawing: polylines on its grid, square caps. */
    private fun drawWordmark(canvas: Canvas, left: Float, baseline: Float, color: Int) {
        val unit = 36f / 12f
        val stroke = unit * 1.15f
        val top = baseline - 36f
        val path = PathBuilder()
        dev.lelonio.square.ui.components.GLYPHS.forEachIndexed { index, lines ->
            val originX = left + index * 9.5f * unit + stroke / 2f
            lines.forEach { points ->
                points.forEachIndexed { at, (gx, gy) ->
                    val x = originX + gx * unit
                    val y = top + gy * unit + stroke / 2f
                    if (at == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
            }
        }
        canvas.drawPath(path.detach(), Paint().apply {
            this.color = color
            mode = PaintMode.STROKE
            strokeWidth = stroke
            strokeCap = PaintStrokeCap.SQUARE
        })
    }

    /** The song's colour lifted until it reads over the darkened card. */
    private fun brighten(color: Int): Int {
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(color, hsv)
        hsv[1] = hsv[1].coerceAtMost(0.75f)
        hsv[2] = hsv[2].coerceAtLeast(0.92f)
        return android.graphics.Color.HSVToColor(hsv)
    }
}
