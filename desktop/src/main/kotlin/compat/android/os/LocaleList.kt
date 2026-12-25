package android.os

import java.util.Locale

class LocaleList(vararg val locales: Locale) {
    operator fun get(index: Int): Locale = locales[index]
    operator fun component1(): Locale = locales[0]
    fun size(): Int = locales.size
    val isEmpty: Boolean get() = locales.isEmpty()
    fun toLanguageTags(): String = locales.joinToString(",") { it.toLanguageTag() }

    companion object {
        @JvmStatic fun getDefault(): LocaleList = LocaleList(Locale.getDefault())
        @JvmStatic fun getAdjustedDefault(): LocaleList = getDefault()
        @JvmStatic fun forLanguageTags(tags: String?): LocaleList =
            LocaleList(*(tags ?: "").split(',').filter { it.isNotBlank() }.map { Locale.forLanguageTag(it) }.toTypedArray())
        @JvmStatic fun getEmptyLocaleList(): LocaleList = LocaleList()
    }
}
