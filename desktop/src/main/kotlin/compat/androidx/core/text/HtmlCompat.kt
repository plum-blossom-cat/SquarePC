package androidx.core.text

object HtmlCompat {
    const val FROM_HTML_MODE_LEGACY = 0
    const val FROM_HTML_MODE_COMPACT = 63
    @JvmStatic fun fromHtml(source: String, flags: Int): android.text.Spanned = android.text.Html.fromHtml(source, flags)
}

fun String.parseAsHtml(flags: Int = HtmlCompat.FROM_HTML_MODE_LEGACY): android.text.Spanned = HtmlCompat.fromHtml(this, flags)
fun CharSequence.isDigitsOnly(): Boolean = all { it.isDigit() }
