package android.graphics

/** Android's canvas over a bitmap: Skia's own. Its paints are drawn by compat/desktop's extensions. */
typealias Canvas = org.jetbrains.skia.Canvas

fun Canvas(bitmap: Bitmap): Canvas = org.jetbrains.skia.Canvas(bitmap.skia)
