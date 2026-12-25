// What Compose on Android offers to cross between its types and android.graphics,
// for the desktop stand-ins of android.graphics.
package androidx.compose.ui.graphics

fun android.graphics.RenderEffect.asComposeRenderEffect(): RenderEffect = this.filter.asComposeRenderEffect()

internal fun RenderEffect.asAndroidRenderEffectInternal(): android.graphics.RenderEffect =
    android.graphics.RenderEffect(this.skiaImageFilter!!)

fun ImageBitmap.asAndroidBitmap(): android.graphics.Bitmap = android.graphics.Bitmap(this.asSkiaBitmap())

fun android.graphics.Bitmap.asImageBitmap(): ImageBitmap = this.skia.asComposeImageBitmap()

fun Path.asAndroidPath(): android.graphics.Path = android.graphics.Path(this)

fun ColorFilter.asAndroidColorFilter(): android.graphics.ColorFilter {
    val skia = this.asSkiaColorFilter()
    return object : android.graphics.ColorFilter() {
        override fun skia(): org.jetbrains.skia.ColorFilter = skia
    }
}

fun android.graphics.ColorFilter.asComposeColorFilter(): ColorFilter = this.skia().asComposeColorFilter()

/** An android.graphics shader where Compose wants its own. */
fun android.graphics.Shader.asComposeShader(): Shader = this.skia().asComposeShader()
