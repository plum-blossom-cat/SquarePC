package android.util

import java.util.Base64 as JBase64

open class Pair<F, S>(@JvmField val first: F, @JvmField val second: S) {
    override fun equals(other: Any?): Boolean = other is Pair<*, *> && other.first == first && other.second == second
    override fun hashCode(): Int = (first?.hashCode() ?: 0) xor (second?.hashCode() ?: 0)
    override fun toString(): String = "Pair{$first $second}"
    companion object { @JvmStatic fun <A, B> create(a: A, b: B): Pair<A, B> = Pair(a, b) }
}

open class SparseArray<E>(capacity: Int = 10) : Cloneable {
    private val map = java.util.TreeMap<Int, E>()
    fun get(key: Int): E? = map[key]
    fun get(key: Int, def: E): E = map[key] ?: def
    fun put(key: Int, value: E) { map[key] = value }
    fun append(key: Int, value: E) { map[key] = value }
    fun remove(key: Int) { map.remove(key) }
    fun delete(key: Int) { map.remove(key) }
    fun removeAt(index: Int) { map.remove(keyAt(index)) }
    fun size(): Int = map.size
    fun keyAt(index: Int): Int = map.keys.elementAt(index)
    fun valueAt(index: Int): E = map.values.elementAt(index)
    fun indexOfKey(key: Int): Int = map.keys.indexOf(key)
    fun indexOfValue(value: E): Int = map.values.indexOf(value)
    fun contains(key: Int): Boolean = map.containsKey(key)
    fun clear() = map.clear()
    fun setValueAt(index: Int, value: E) { map[keyAt(index)] = value }
    public override fun clone(): SparseArray<E> = SparseArray<E>().also { it.map.putAll(map) }
    fun contentEquals(other: SparseArray<*>?): Boolean = other != null && other.map == map
    fun contentHashCode(): Int = map.hashCode()
}

class SparseIntArray {
    private val map = java.util.TreeMap<Int, Int>()
    fun get(key: Int): Int = map[key] ?: 0
    fun get(key: Int, def: Int): Int = map[key] ?: def
    fun put(key: Int, value: Int) { map[key] = value }
    fun append(key: Int, value: Int) { map[key] = value }
    fun delete(key: Int) { map.remove(key) }
    fun size(): Int = map.size
    fun keyAt(i: Int): Int = map.keys.elementAt(i)
    fun valueAt(i: Int): Int = map.values.elementAt(i)
    fun indexOfKey(key: Int): Int = map.keys.indexOf(key)
    fun clear() = map.clear()
}

class SparseLongArray {
    private val map = java.util.TreeMap<Int, Long>()
    fun get(key: Int): Long = map[key] ?: 0L
    fun get(key: Int, def: Long): Long = map[key] ?: def
    fun put(key: Int, value: Long) { map[key] = value }
    fun append(key: Int, value: Long) { map[key] = value }
    fun delete(key: Int) { map.remove(key) }
    fun size(): Int = map.size
    fun keyAt(i: Int): Int = map.keys.elementAt(i)
    fun valueAt(i: Int): Long = map.values.elementAt(i)
    fun indexOfKey(key: Int): Int = map.keys.indexOf(key)
    fun clear() = map.clear()
}

class SparseBooleanArray {
    private val map = java.util.TreeMap<Int, Boolean>()
    fun indexOfKey(key: Int): Int = map.keys.indexOf(key)
    fun get(key: Int): Boolean = map[key] ?: false
    fun get(key: Int, def: Boolean): Boolean = map[key] ?: def
    fun put(key: Int, value: Boolean) { map[key] = value }
    fun append(key: Int, value: Boolean) { map[key] = value }
    fun delete(key: Int) { map.remove(key) }
    fun size(): Int = map.size
    fun keyAt(i: Int): Int = map.keys.elementAt(i)
    fun valueAt(i: Int): Boolean = map.values.elementAt(i)
    fun clear() = map.clear()
}

class LongSparseArray<E> {
    private val map = java.util.TreeMap<Long, E>()
    fun get(key: Long): E? = map[key]
    fun put(key: Long, value: E) { map[key] = value }
    fun remove(key: Long) { map.remove(key) }
    fun size(): Int = map.size
    fun keyAt(i: Int): Long = map.keys.elementAt(i)
    fun valueAt(i: Int): E = map.values.elementAt(i)
    fun clear() = map.clear()
}

class ArrayMap<K, V> : java.util.LinkedHashMap<K, V>()
class ArraySet<E> : java.util.LinkedHashSet<E>()

class LruCache<K : Any, V : Any>(private var maxSize: Int) {
    private val map = LinkedHashMap<K, V>(16, 0.75f, true)
    private var size = 0
    protected open fun sizeOf(key: K, value: V): Int = 1
    @Synchronized operator fun get(key: K): V? = map[key]
    @Synchronized fun put(key: K, value: V): V? {
        val prev = map.put(key, value)
        size += sizeOf(key, value) - (prev?.let { sizeOf(key, it) } ?: 0)
        trimToSize(maxSize)
        return prev
    }
    @Synchronized fun remove(key: K): V? = map.remove(key)?.also { size -= sizeOf(key, it) }
    @Synchronized fun trimToSize(max: Int) {
        val it = map.entries.iterator()
        while (size > max && it.hasNext()) { val e = it.next(); size -= sizeOf(e.key, e.value); it.remove() }
    }
    @Synchronized fun evictAll() { map.clear(); size = 0 }
    @Synchronized fun size(): Int = size
    fun maxSize(): Int = maxSize
    @Synchronized fun snapshot(): Map<K, V> = LinkedHashMap(map)
}

object Base64 {
    const val DEFAULT = 0
    const val NO_PADDING = 1
    const val NO_WRAP = 2
    const val CRLF = 4
    const val URL_SAFE = 8
    const val NO_CLOSE = 16
    @JvmStatic fun encodeToString(input: ByteArray, flags: Int): String = String(encode(input, flags))
    @JvmStatic fun encodeToString(input: ByteArray, offset: Int, len: Int, flags: Int): String =
        encodeToString(input.copyOfRange(offset, offset + len), flags)
    @JvmStatic fun encode(input: ByteArray, flags: Int): ByteArray {
        var enc = if (flags and URL_SAFE != 0) JBase64.getUrlEncoder() else JBase64.getEncoder()
        if (flags and NO_PADDING != 0) enc = enc.withoutPadding()
        val out = enc.encode(input)
        if (flags and NO_WRAP != 0) return out
        // Android wraps at 76 characters and ends with a newline.
        val s = String(out).chunked(76).joinToString("\n") + "\n"
        return s.toByteArray()
    }
    @JvmStatic fun decode(str: String, flags: Int): ByteArray = decode(str.toByteArray(), flags)
    @JvmStatic fun decode(input: ByteArray, flags: Int): ByteArray {
        val s = String(input).filterNot { it.isWhitespace() }
        val dec = if (flags and URL_SAFE != 0 || s.contains('-') || s.contains('_')) JBase64.getUrlDecoder() else JBase64.getDecoder()
        return dec.decode(s.trimEnd('=').let { t -> t + "=".repeat((4 - t.length % 4) % 4) })
    }
}

class DisplayMetrics {
    @JvmField var density: Float = 1f
    @JvmField var densityDpi: Int = 160
    @JvmField var scaledDensity: Float = 1f
    @JvmField var widthPixels: Int = 1280
    @JvmField var heightPixels: Int = 840
    @JvmField var xdpi: Float = 160f
    @JvmField var ydpi: Float = 160f
    companion object { const val DENSITY_DEFAULT = 160 }
}

object TypedValue {
    const val COMPLEX_UNIT_DIP = 1
    const val COMPLEX_UNIT_SP = 2
    const val COMPLEX_UNIT_PX = 0
    @JvmStatic fun applyDimension(unit: Int, value: Float, metrics: DisplayMetrics): Float = when (unit) {
        COMPLEX_UNIT_DIP -> value * metrics.density
        COMPLEX_UNIT_SP -> value * metrics.scaledDensity
        else -> value
    }
}

class AtomicFile(private val base: java.io.File) {
    fun getBaseFile(): java.io.File = base
    fun readFully(): ByteArray = base.readBytes()
    fun openRead(): java.io.FileInputStream = java.io.FileInputStream(base)
    fun startWrite(): java.io.FileOutputStream { base.parentFile?.mkdirs(); return java.io.FileOutputStream(java.io.File(base.path + ".new")) }
    fun finishWrite(s: java.io.FileOutputStream?) { s?.close(); java.io.File(base.path + ".new").renameTo(base) || run { java.io.File(base.path + ".new").copyTo(base, true); true } }
    fun failWrite(s: java.io.FileOutputStream?) { s?.close() }
    fun delete() { base.delete() }
    fun exists(): Boolean = base.exists()
}

class Size(val width: Int, val height: Int)
class Rational(val numerator: Int, val denominator: Int) {
    fun toFloat(): Float = numerator.toFloat() / denominator
}
class Range<T : Comparable<T>>(val lower: T, val upper: T) {
    fun contains(v: T): Boolean = v >= lower && v <= upper
}
open class AndroidRuntimeException(msg: String?) : RuntimeException(msg)

object Xml {
    @JvmStatic fun newPullParser(): org.xmlpull.v1.XmlPullParser = org.kxml2.io.KXmlParser()
    @JvmStatic fun newSerializer(): org.xmlpull.v1.XmlSerializer = org.kxml2.io.KXmlSerializer()
}
