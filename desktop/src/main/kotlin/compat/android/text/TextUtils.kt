package android.text

object TextUtils {
    @JvmStatic fun isEmpty(s: CharSequence?): Boolean = s == null || s.isEmpty()
    @JvmStatic fun equals(a: CharSequence?, b: CharSequence?): Boolean = a?.toString() == b?.toString()
    @JvmStatic fun join(delimiter: CharSequence, tokens: Iterable<*>): String = tokens.joinToString(delimiter)
    @JvmStatic fun join(delimiter: CharSequence, tokens: Array<*>): String = tokens.joinToString(delimiter)
    @JvmStatic fun split(text: String, expression: String): Array<String> = if (text.isEmpty()) emptyArray() else text.split(Regex(expression)).toTypedArray()
    @JvmStatic fun htmlEncode(s: String): String = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&#39;")
    @JvmStatic fun isDigitsOnly(s: CharSequence): Boolean = s.all { it.isDigit() }
    @JvmStatic fun getTrimmedLength(s: CharSequence): Int = s.trim().length
    @JvmStatic fun concat(vararg parts: CharSequence?): CharSequence = parts.joinToString("") { it ?: "" }
    @JvmStatic fun ellipsize(text: CharSequence?, p: Any?, avail: Float, where: Any?): CharSequence = text ?: ""
}

interface Spanned : CharSequence {
    fun <T> getSpans(start: Int, end: Int, type: Class<T>): Array<T>
    fun getSpanStart(tag: Any): Int
    fun getSpanEnd(tag: Any): Int
    fun getSpanFlags(tag: Any): Int
    fun nextSpanTransition(start: Int, limit: Int, type: Class<*>?): Int

    companion object {
        const val SPAN_EXCLUSIVE_EXCLUSIVE = 33
        const val SPAN_INCLUSIVE_EXCLUSIVE = 17
        const val SPAN_EXCLUSIVE_INCLUSIVE = 34
        const val SPAN_INCLUSIVE_INCLUSIVE = 18
        const val SPAN_POINT_MARK_MASK = 51
    }
}

interface Spannable : Spanned {
    fun setSpan(what: Any, start: Int, end: Int, flags: Int)
    fun removeSpan(what: Any)
}

open class SpannedString(private val text: CharSequence) : Spanned, CharSequence by text {
    @Suppress("UNCHECKED_CAST")
    override fun <T> getSpans(start: Int, end: Int, type: Class<T>): Array<T> = java.lang.reflect.Array.newInstance(type, 0) as Array<T>
    override fun getSpanStart(tag: Any): Int = -1
    override fun getSpanEnd(tag: Any): Int = -1
    override fun getSpanFlags(tag: Any): Int = 0
    override fun nextSpanTransition(start: Int, limit: Int, type: Class<*>?): Int = limit
    override fun toString(): String = text.toString()
    companion object { @JvmStatic fun valueOf(source: CharSequence): SpannedString = SpannedString(source) }
}

open class SpannableString(private val text: CharSequence) : Spannable, CharSequence by text {
    private val spans = mutableListOf<Array<Any>>()
    override fun setSpan(what: Any, start: Int, end: Int, flags: Int) { spans.add(arrayOf(what, start, end, flags)) }
    override fun removeSpan(what: Any) { spans.removeAll { it[0] === what } }
    @Suppress("UNCHECKED_CAST")
    override fun <T> getSpans(start: Int, end: Int, type: Class<T>): Array<T> {
        val found = spans.filter { type.isInstance(it[0]) && (it[1] as Int) < end && (it[2] as Int) > start }.map { it[0] }
        val arr = java.lang.reflect.Array.newInstance(type, found.size) as Array<T>
        found.forEachIndexed { i, v -> arr[i] = v as T }
        return arr
    }
    override fun getSpanStart(tag: Any): Int = spans.firstOrNull { it[0] === tag }?.get(1) as? Int ?: -1
    override fun getSpanEnd(tag: Any): Int = spans.firstOrNull { it[0] === tag }?.get(2) as? Int ?: -1
    override fun getSpanFlags(tag: Any): Int = spans.firstOrNull { it[0] === tag }?.get(3) as? Int ?: 0
    override fun nextSpanTransition(start: Int, limit: Int, type: Class<*>?): Int = limit
    override fun toString(): String = text.toString()
    companion object { @JvmStatic fun valueOf(source: CharSequence): SpannableString = SpannableString(source) }
}

class Layout {
    enum class Alignment { ALIGN_NORMAL, ALIGN_OPPOSITE, ALIGN_CENTER }
}

object Html {
    const val FROM_HTML_MODE_LEGACY = 0
    const val FROM_HTML_MODE_COMPACT = 63
    @JvmStatic fun fromHtml(source: String?, flags: Int = 0): Spanned = SpannedString(
        (source ?: "").replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), "\n").replace(Regex("<[^>]+>"), "")
            .replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"").replace("&#39;", "'").replace("&nbsp;", " "),
    )
}

