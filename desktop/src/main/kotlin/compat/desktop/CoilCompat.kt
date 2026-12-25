// Coil 2 calls the app makes, on Coil 3.
package dev.lelonio.square.desktop.compat

import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.toBitmap
import androidx.compose.ui.graphics.asAndroidRenderEffectInternal

/** Hardware bitmaps are an Android notion. */
fun ImageRequest.Builder.allowHardware(enable: Boolean): ImageRequest.Builder = this
fun ImageRequest.Builder.allowRgb565(enable: Boolean): ImageRequest.Builder = this
fun ImageRequest.Builder.bitmapConfig(config: android.graphics.Bitmap.Config): ImageRequest.Builder = this

/** Coil 2's result.drawable: the decoded image as an Android bitmap drawable. */
val SuccessResult.drawable: android.graphics.drawable.Drawable
    get() = android.graphics.drawable.BitmapDrawable(android.graphics.Bitmap(image.toBitmap()))

/** The same of an answer not yet known to be a success: null for an error, as Coil 2 has it. */
val coil3.request.ImageResult.drawable: android.graphics.drawable.Drawable?
    @JvmName("resultDrawable") get() = (this as? SuccessResult)?.let { android.graphics.drawable.BitmapDrawable(android.graphics.Bitmap(it.image.toBitmap())) }

/** Android's RenderEffect.asAndroidRenderEffect() member, for Compose's desktop RenderEffect. */
fun androidx.compose.ui.graphics.RenderEffect.asAndroidRenderEffect(): android.graphics.RenderEffect =
    asAndroidRenderEffectInternal()

/**
 * A picture on the disk, named as Android names one: "file:/C:/…", or the Uri
 * that string came from. Coil on Windows reads such a string as a path starting
 * "/C:", which is no file at all; handed over as a File it is found. This is how
 * a downloaded song's cover (kept on the disk) reaches the player.
 */
class LocalFileMapper : coil3.map.Mapper<Any, java.io.File> {
    override fun map(data: Any, options: coil3.request.Options): java.io.File? {
        val text = when (data) {
            is String -> data
            is android.net.Uri -> data.toString()
            else -> return null
        }
        if (!text.startsWith("file:")) return null
        return runCatching { java.io.File(java.net.URI(text)) }.getOrNull()
    }
}
