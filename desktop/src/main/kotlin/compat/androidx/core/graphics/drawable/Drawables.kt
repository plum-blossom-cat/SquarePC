package androidx.core.graphics.drawable

import android.graphics.Bitmap

fun android.graphics.drawable.Drawable.toBitmap(width: Int = intrinsicWidth, height: Int = intrinsicHeight, config: Bitmap.Config? = null): Bitmap =
    (this as? android.graphics.drawable.BitmapDrawable)?.bitmap
        ?: Bitmap.createBitmap(width.coerceAtLeast(1), height.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
fun Bitmap.toDrawable(resources: android.content.res.Resources?): android.graphics.drawable.BitmapDrawable = android.graphics.drawable.BitmapDrawable(this)
