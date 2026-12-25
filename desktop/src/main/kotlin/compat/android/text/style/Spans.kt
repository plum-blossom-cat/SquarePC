package android.text.style

open class CharacterStyle
class ForegroundColorSpan(val foregroundColor: Int) : CharacterStyle()
class BackgroundColorSpan(val backgroundColor: Int) : CharacterStyle()
class RelativeSizeSpan(val sizeChange: Float) : CharacterStyle()
class AbsoluteSizeSpan(val size: Int, val dip: Boolean = false) : CharacterStyle()
class StyleSpan(val style: Int) : CharacterStyle()
class UnderlineSpan : CharacterStyle()
class StrikethroughSpan : CharacterStyle()
class TypefaceSpan(val family: String?) : CharacterStyle()
