package android.net

import java.net.URI
import java.net.URLDecoder
import java.net.URLEncoder

/** android.net.Uri over java.net.URI, forgiving as Android's parse() is. */
abstract class Uri : Comparable<Uri>, android.os.Parcelable {
    abstract override fun toString(): String
    abstract val scheme: String?
    abstract val schemeSpecificPart: String?
    abstract val authority: String?
    abstract val host: String?
    abstract val port: Int
    abstract val path: String?
    abstract val query: String?
    abstract val fragment: String?
    abstract val encodedPath: String?
    abstract val encodedQuery: String?

    val isHierarchical: Boolean get() = toString().let { s -> val i = s.indexOf(':'); i < 0 || s.startsWith("/", i + 1) }
    val isOpaque: Boolean get() = !isHierarchical
    val isRelative: Boolean get() = scheme == null
    val isAbsolute: Boolean get() = !isRelative
    val pathSegments: List<String> get() = (path ?: "").split('/').filter { it.isNotEmpty() }
    val lastPathSegment: String? get() = pathSegments.lastOrNull()
    val queryParameterNames: Set<String> get() = queryPairs().map { it.first }.toCollection(LinkedHashSet())
    val encodedAuthority: String? get() = authority
    val userInfo: String? get() = null
    val encodedFragment: String? get() = fragment
    val encodedSchemeSpecificPart: String? get() = schemeSpecificPart

    // The Java-style getters some callers use.
    fun getLastPathSegmentCompat(): String? = lastPathSegment

    internal fun queryPairs(): List<Pair<String, String>> = (encodedQuery ?: "").split('&').filter { it.isNotEmpty() }.map {
        val i = it.indexOf('=')
        if (i < 0) decode(it) to "" else decode(it.substring(0, i)) to decode(it.substring(i + 1))
    }

    fun getQueryParameter(key: String): String? = queryPairs().firstOrNull { it.first == key }?.second
    fun getQueryParameters(key: String): List<String> = queryPairs().filter { it.first == key }.map { it.second }
    fun getBooleanQueryParameter(key: String, def: Boolean): Boolean =
        getQueryParameter(key)?.let { it != "false" && it != "0" } ?: def
    fun buildUpon(): Builder = Builder().also { b ->
        b.scheme(scheme); b.encodedAuthority(authority); b.encodedPath(encodedPath); b.encodedQuery(encodedQuery); b.fragment(fragment)
    }
    fun normalizeScheme(): Uri = this
    override fun compareTo(other: Uri): Int = toString().compareTo(other.toString())
    override fun equals(other: Any?): Boolean = other is Uri && other.toString() == toString()
    override fun hashCode(): Int = toString().hashCode()

    private class Parsed(private val s: String) : Uri() {
        private val u: URI? = runCatching { URI(s) }.getOrNull()
            ?: runCatching { URI(s.replace(" ", "%20").replace("|", "%7C")) }.getOrNull()
        override fun toString(): String = s
        override val scheme: String? get() = u?.scheme ?: s.substringBefore(':', "").ifEmpty { null }?.takeIf { !it.contains('/') }
        override val schemeSpecificPart: String? get() = u?.schemeSpecificPart ?: s.substringAfter(':')
        override val authority: String? get() = u?.authority
        override val host: String? get() = u?.host
        override val port: Int get() = u?.port ?: -1
        override val path: String? get() = u?.path ?: s
        override val query: String? get() = u?.query
        override val fragment: String? get() = u?.fragment
        override val encodedPath: String? get() = u?.rawPath ?: s
        override val encodedQuery: String? get() = u?.rawQuery
    }

    class Builder {
        private var scheme: String? = null
        private var authority: String? = null
        private var path: String? = null
        private val query = StringBuilder()
        private var fragment: String? = null
        fun scheme(v: String?) = apply { scheme = v }
        fun authority(v: String?) = apply { authority = v }
        fun encodedAuthority(v: String?) = apply { authority = v }
        fun path(v: String?) = apply { path = v?.split('/')?.joinToString("/") { encode(it) } }
        fun encodedPath(v: String?) = apply { path = v }
        fun appendPath(v: String) = apply { path = (path ?: "").trimEnd('/') + "/" + encode(v) }
        fun appendEncodedPath(v: String) = apply { path = (path ?: "").trimEnd('/') + "/" + v.trimStart('/') }
        fun query(v: String?) = apply { query.setLength(0); if (v != null) query.append(encode(v)) }
        fun encodedQuery(v: String?) = apply { query.setLength(0); if (v != null) query.append(v) }
        fun appendQueryParameter(k: String, v: String?) = apply {
            if (query.isNotEmpty()) query.append('&')
            query.append(encode(k)).append('=').append(encode(v ?: ""))
        }
        fun clearQuery() = apply { query.setLength(0) }
        fun fragment(v: String?) = apply { fragment = v }
        fun build(): Uri {
            val sb = StringBuilder()
            if (scheme != null) sb.append(scheme).append(':')
            if (authority != null) sb.append("//").append(authority)
            if (path != null) { if (authority != null && !path!!.startsWith("/")) sb.append('/'); sb.append(path) }
            if (query.isNotEmpty()) sb.append('?').append(query)
            if (fragment != null) sb.append('#').append(fragment)
            return parse(sb.toString())
        }
    }

    companion object {
        @JvmField val EMPTY: Uri = Parsed("")
        @JvmStatic fun parse(uriString: String): Uri = Parsed(uriString)
        @JvmStatic fun fromFile(file: java.io.File): Uri = Parsed(file.toURI().toString())
        @JvmStatic fun fromParts(scheme: String, ssp: String, fragment: String?): Uri =
            Parsed("$scheme:${encode(ssp)}" + (fragment?.let { "#${encode(it)}" } ?: ""))
        @JvmStatic fun encode(s: String?): String = if (s == null) "" else URLEncoder.encode(s, "UTF-8").replace("+", "%20")
        @JvmStatic fun encode(s: String?, allow: String?): String {
            if (s == null) return ""
            val sb = StringBuilder()
            for (ch in s) sb.append(if (allow != null && allow.indexOf(ch) >= 0) ch.toString() else encode(ch.toString()))
            return sb.toString()
        }
        @JvmStatic fun decode(s: String?): String = if (s == null) "" else runCatching { URLDecoder.decode(s.replace("+", "%2B"), "UTF-8") }.getOrDefault(s)
        @JvmStatic fun withAppendedPath(base: Uri, segment: String): Uri = base.buildUpon().appendEncodedPath(segment).build()
    }
}

fun String.toUri(): Uri = Uri.parse(this)
