package android.graphics.drawable

abstract class Drawable {
    open val intrinsicWidth: Int get() = -1
    open val intrinsicHeight: Int get() = -1
}
class BitmapDrawable(val bitmap: android.graphics.Bitmap) : Drawable() {
    override val intrinsicWidth: Int get() = bitmap.width
    override val intrinsicHeight: Int get() = bitmap.height
}
class ColorDrawable(val color: Int) : Drawable()
