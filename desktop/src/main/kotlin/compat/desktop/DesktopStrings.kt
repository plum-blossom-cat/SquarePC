package dev.lelonio.square.desktop.compat

import android.content.res.Configuration
import org.w3c.dom.Element
import org.w3c.dom.Node
import java.util.Locale
import javax.xml.parsers.DocumentBuilderFactory

/**
 * The Android app's own strings.xml files (shipped as resources), looked up by the
 * ids in the generated R, in the current language with English as the fallback.
 */
object DesktopStrings {
    private const val STRING = 1
    private const val PLURAL = 2
    private const val ARRAY = 3

    @Volatile var configuration: Configuration = Configuration()
        private set
    @Volatile private var tables: List<Table> = load(Locale.getDefault())

    private class Table(
        val strings: Map<String, String>,
        val plurals: Map<String, Map<String, String>>,
        val arrays: Map<String, List<String>>,
    )

    /** Windows' light or dark, for the theme that follows the system. */
    fun setNight(night: Boolean) {
        configuration = Configuration(configuration).also {
            it.uiMode = (it.uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or
                if (night) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO
        }
    }

    fun setLocale(locale: Locale) {
        configuration = Configuration(configuration).also { it.setLocale(locale) }
        tables = load(locale)
    }

    private fun names(kind: Int): Array<String> = when (kind) {
        STRING -> rTable("getStrings")
        PLURAL -> rTable("getPlurals")
        else -> rTable("getArrays")
    }

    // RTable is generated next to R; it is read reflectively so this file compiles before the first sync.
    private val rTableCache = HashMap<String, Array<String>>()
    @Suppress("UNCHECKED_CAST")
    private fun rTable(getter: String): Array<String> = synchronized(rTableCache) {
        rTableCache.getOrPut(getter) {
            runCatching {
                val cls = Class.forName("dev.lelonio.square.RTable")
                val inst = cls.getField("INSTANCE").get(null)
                cls.getMethod(getter).invoke(inst) as Array<String>
            }.getOrElse { emptyArray() }
        }
    }

    fun nameOf(id: Int): String? {
        val kind = (id ushr 16) and 0xff
        val idx = id and 0xffff
        return names(kind).getOrNull(idx)
    }

    fun get(id: Int): String {
        val name = nameOf(id) ?: return "#$id"
        for (t in tables) t.strings[name]?.let { return it }
        return name
    }

    fun get(id: Int, vararg args: Any?): String = format(get(id), args)

    fun plural(id: Int, quantity: Int, vararg args: Any?): String {
        val name = nameOf(id) ?: return "#$id"
        val loc = configuration.locale
        val category = pluralCategory(loc, quantity)
        for (t in tables) {
            val forms = t.plurals[name] ?: continue
            val s = forms[category] ?: forms["other"] ?: forms.values.firstOrNull() ?: continue
            return if (args.isEmpty()) s else format(s, args)
        }
        return name
    }

    fun array(id: Int): Array<String> {
        val name = nameOf(id) ?: return emptyArray()
        for (t in tables) t.arrays[name]?.let { return it.toTypedArray() }
        return emptyArray()
    }

    private fun format(s: String, args: Array<out Any?>): String =
        runCatching { String.format(configuration.locale, s, *args) }.getOrDefault(s)

    private fun pluralCategory(locale: Locale, n: Int): String = when (locale.language) {
        "ja", "ko", "zh", "vi", "tr" -> "other"
        "ru" -> when {
            n % 10 == 1 && n % 100 != 11 -> "one"
            n % 10 in 2..4 && n % 100 !in 12..14 -> "few"
            else -> "many"
        }
        "fr", "pt" -> if (n == 0 || n == 1) "one" else "other"
        else -> if (n == 1) "one" else "other"
    }

    private fun dirsFor(locale: Locale): List<String> {
        val lang = locale.language
        val country = locale.country
        val out = mutableListOf<String>()
        if (country.isNotEmpty()) { out.add("values-b+$lang+$country"); out.add("values-$lang-r$country") }
        out.add("values-$lang")
        if (lang == "zh") out.add("values-b+zh+CN")
        out.add("values")
        return out.distinct()
    }

    private fun load(locale: Locale): List<Table> = dirsFor(locale).mapNotNull { dir ->
        val stream = DesktopStrings::class.java.getResourceAsStream("/values/$dir/strings.xml") ?: return@mapNotNull null
        runCatching { stream.use { parse(it) } }.getOrNull()
    }

    private fun parse(input: java.io.InputStream): Table {
        val doc = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = false }.newDocumentBuilder().parse(input)
        val strings = HashMap<String, String>()
        val plurals = HashMap<String, Map<String, String>>()
        val arrays = HashMap<String, List<String>>()
        val kids = doc.documentElement.childNodes
        for (i in 0 until kids.length) {
            val e = kids.item(i) as? Element ?: continue
            val name = e.getAttribute("name")
            when (e.tagName) {
                "string" -> strings[name] = unescape(text(e))
                "plurals" -> plurals[name] = items(e).associate { it.getAttribute("quantity") to unescape(text(it)) }
                "string-array", "array" -> arrays[name] = items(e).map { unescape(text(it)) }
            }
        }
        // @string/x references
        for ((k, v) in strings.entries.toList()) if (v.startsWith("@string/")) strings[k] = strings[v.removePrefix("@string/")] ?: v
        return Table(strings, plurals, arrays)
    }

    private fun items(e: Element): List<Element> {
        val out = mutableListOf<Element>()
        val n = e.childNodes
        for (i in 0 until n.length) (n.item(i) as? Element)?.takeIf { it.tagName == "item" }?.let { out.add(it) }
        return out
    }

    // Inner markup such as <xliff:g> or <b> keeps only its text.
    private fun text(n: Node): String = buildString {
        val c = n.childNodes
        for (i in 0 until c.length) {
            val k = c.item(i)
            when (k.nodeType) {
                Node.TEXT_NODE, Node.CDATA_SECTION_NODE -> append(k.nodeValue)
                Node.ELEMENT_NODE -> append(text(k))
            }
        }
    }

    private fun unescape(raw: String): String {
        var s = raw
        val quoted = s.length >= 2 && s.startsWith("\"") && s.endsWith("\"")
        if (quoted) s = s.substring(1, s.length - 1) else s = s.trim().replace(Regex("\\s+"), " ")
        val sb = StringBuilder()
        var i = 0
        while (i < s.length) {
            val ch = s[i]
            if (ch == '\\' && i + 1 < s.length) {
                when (val nx = s[i + 1]) {
                    'n' -> sb.append('\n')
                    't' -> sb.append('\t')
                    'u' -> if (i + 5 < s.length) { sb.append(s.substring(i + 2, i + 6).toInt(16).toChar()); i += 4 } else sb.append(nx)
                    else -> sb.append(nx)
                }
                i += 2
            } else if (ch == '"' && !quoted) { i++ } else { sb.append(ch); i++ }
        }
        return sb.toString()
    }
}
