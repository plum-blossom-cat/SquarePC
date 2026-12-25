// Picture quality on the desktop.
//
// Android decodes a picture straight to the size it is shown at; Skia decodes it
// whole, and a large picture drawn small with plain bilinear filtering comes out
// grainy. So pictures are scaled here the way a mipmap would: halved with linear
// filtering until close, then drawn to the exact size. And a desktop window is far
// wider than a phone, so YouTube is asked for its largest pictures.
package dev.lelonio.square.desktop.compat

import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.layout.ContentScale
import coil3.asImage
import coil3.decode.DecodeResult
import coil3.decode.Decoder
import coil3.fetch.SourceFetchResult
import coil3.request.Options
import coil3.size.Dimension
import coil3.size.Scale
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.Canvas
import org.jetbrains.skia.FilterMipmap
import org.jetbrains.skia.FilterMode
import org.jetbrains.skia.Image
import org.jetbrains.skia.MipmapMode
import org.jetbrains.skia.Paint
import org.jetbrains.skia.Rect

class SmoothDecoder(private val result: SourceFetchResult, private val options: Options) : Decoder {
    override suspend fun decode(): DecodeResult {
        val bytes = result.source.source().use { it.readByteArray() }
        val image = Image.makeFromEncoded(bytes)
        val (w, h) = targetSize(image.width, image.height)
        return DecodeResult(image = downscale(image, w, h).asImage(), isSampled = w < image.width)
    }

    private fun targetSize(srcW: Int, srcH: Int): Pair<Int, Int> {
        val dw = (options.size.width as? Dimension.Pixels)?.px
        val dh = (options.size.height as? Dimension.Pixels)?.px
        if (dw == null && dh == null) return srcW to srcH
        val sx = dw?.let { it.toDouble() / srcW }
        val sy = dh?.let { it.toDouble() / srcH }
        val s = when {
            sx == null -> sy!!
            sy == null -> sx
            options.scale == Scale.FILL -> maxOf(sx, sy)
            else -> minOf(sx, sy)
        }.coerceAtMost(1.0)
        return maxOf(1, (srcW * s).toInt()) to maxOf(1, (srcH * s).toInt())
    }

    class Factory : Decoder.Factory {
        override fun create(result: SourceFetchResult, options: Options, imageLoader: coil3.ImageLoader): Decoder =
            SmoothDecoder(result, options)
    }

    companion object {
        private val LINEAR = FilterMipmap(FilterMode.LINEAR, MipmapMode.NONE)

        /** Halve with linear filtering while more than twice too big, then draw to size. */
        fun downscale(source: Image, w: Int, h: Int): Bitmap {
            var current = source
            while (current.width >= w * 2 && current.height >= h * 2) {
                current = draw(current, current.width / 2, current.height / 2).let { Image.makeFromBitmap(it) }
            }
            return draw(current, w, h)
        }

        private fun draw(image: Image, w: Int, h: Int): Bitmap {
            val out = Bitmap()
            out.allocN32Pixels(w, h)
            Canvas(out).use { c ->
                c.drawImageRect(
                    image,
                    Rect.makeWH(image.width.toFloat(), image.height.toFloat()),
                    Rect.makeWH(w.toFloat(), h.toFloat()),
                    LINEAR, Paint(), true,
                )
            }
            out.setImmutable()
            return out
        }
    }
}

/**
 * Coil's AsyncImage, drawing with mipmapped filtering: a picture cached at one size
 * and shown at a smaller one stays smooth instead of shimmering.
 */
@Composable
fun AsyncImage(
    model: Any?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    onState: ((coil3.compose.AsyncImagePainter.State) -> Unit)? = null,
    alignment: Alignment = Alignment.Center,
    contentScale: ContentScale = ContentScale.Fit,
    alpha: Float = 1f,
    colorFilter: ColorFilter? = null,
    filterQuality: FilterQuality = FilterQuality.Medium,
) = coil3.compose.AsyncImage(
    model = model,
    contentDescription = contentDescription,
    modifier = modifier,
    onState = onState,
    alignment = alignment,
    contentScale = contentScale,
    alpha = alpha,
    colorFilter = colorFilter,
    filterQuality = filterQuality,
)

/**
 * YouTube video stills: the app asks for `sddefault` (640x480, the largest every video
 * has). On a desktop screen the 1280x720 `maxresdefault` is tried first, and the
 * smaller one is fetched only when a video has none.
 */
class LargestYouTubeStills : okhttp3.Interceptor {
    override fun intercept(chain: okhttp3.Interceptor.Chain): okhttp3.Response {
        val request = chain.request()
        val url = request.url.toString()
        if (request.url.host == "i.ytimg.com" && url.endsWith("/sddefault.jpg")) {
            val bigger = request.newBuilder().url(url.removeSuffix("sddefault.jpg") + "maxresdefault.jpg").build()
            val response = runCatching { chain.proceed(bigger) }.getOrNull()
            if (response != null && response.isSuccessful) return response
            response?.close()
        }
        return chain.proceed(request)
    }
}
