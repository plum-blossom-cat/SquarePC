package androidx.core.graphics

import android.graphics.Bitmap

fun createBitmap(width: Int, height: Int, config: Bitmap.Config = Bitmap.Config.ARGB_8888): Bitmap = Bitmap.createBitmap(width, height, config)
fun Bitmap.scale(width: Int, height: Int, filter: Boolean = true): Bitmap = Bitmap.createScaledBitmap(this, width, height, filter)
fun Int.toColorInt(): Int = this
fun String.toColorInt(): Int = android.graphics.Color.parseColor(this)
