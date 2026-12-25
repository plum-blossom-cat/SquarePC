package android.os

import java.io.Serializable

/** A typed key-value map, as Android's (without the parcel). */
open class BaseBundle {
    internal val map = LinkedHashMap<String, Any?>()

    fun size(): Int = map.size
    fun isEmpty(): Boolean = map.isEmpty()
    fun clear() = map.clear()
    fun containsKey(key: String?): Boolean = map.containsKey(key)
    fun get(key: String?): Any? = map[key]
    fun remove(key: String?) { map.remove(key) }
    fun keySet(): MutableSet<String> = map.keys
    fun putAll(other: PersistableBundle) { map.putAll(other.map) }

    fun putBoolean(key: String?, value: Boolean) { map[key!!] = value }
    fun putInt(key: String?, value: Int) { map[key!!] = value }
    fun putLong(key: String?, value: Long) { map[key!!] = value }
    fun putDouble(key: String?, value: Double) { map[key!!] = value }
    fun putString(key: String?, value: String?) { map[key!!] = value }
    fun putStringArray(key: String?, value: Array<String>?) { map[key!!] = value }
    fun putIntArray(key: String?, value: IntArray?) { map[key!!] = value }
    fun putLongArray(key: String?, value: LongArray?) { map[key!!] = value }
    fun putBooleanArray(key: String?, value: BooleanArray?) { map[key!!] = value }
    fun putDoubleArray(key: String?, value: DoubleArray?) { map[key!!] = value }

    fun getBoolean(key: String?): Boolean = map[key] as? Boolean ?: false
    fun getBoolean(key: String?, def: Boolean): Boolean = map[key] as? Boolean ?: def
    fun getInt(key: String?): Int = (map[key] as? Number)?.toInt() ?: 0
    fun getInt(key: String?, def: Int): Int = (map[key] as? Number)?.toInt() ?: def
    fun getLong(key: String?): Long = (map[key] as? Number)?.toLong() ?: 0L
    fun getLong(key: String?, def: Long): Long = (map[key] as? Number)?.toLong() ?: def
    fun getDouble(key: String?): Double = (map[key] as? Number)?.toDouble() ?: 0.0
    fun getDouble(key: String?, def: Double): Double = (map[key] as? Number)?.toDouble() ?: def
    fun getString(key: String?): String? = map[key] as? String
    fun getString(key: String?, def: String?): String? = map[key] as? String ?: def
    fun getStringArray(key: String?): Array<String>? = @Suppress("UNCHECKED_CAST") (map[key] as? Array<String>)
    fun getIntArray(key: String?): IntArray? = map[key] as? IntArray
    fun getLongArray(key: String?): LongArray? = map[key] as? LongArray
    fun getBooleanArray(key: String?): BooleanArray? = map[key] as? BooleanArray
    fun getDoubleArray(key: String?): DoubleArray? = map[key] as? DoubleArray
}

class Bundle() : BaseBundle(), Parcelable, Cloneable {
    constructor(capacity: Int) : this()
    constructor(other: Bundle?) : this() { if (other != null) map.putAll(other.map) }
    constructor(loader: ClassLoader?) : this()

    fun putAll(other: Bundle?) { if (other != null) map.putAll(other.map) }
    fun putFloat(key: String?, value: Float) { map[key!!] = value }
    fun putByte(key: String?, value: Byte) { map[key!!] = value }
    fun putChar(key: String?, value: Char) { map[key!!] = value }
    fun putShort(key: String?, value: Short) { map[key!!] = value }
    fun putCharSequence(key: String?, value: CharSequence?) { map[key!!] = value }
    fun putBundle(key: String?, value: Bundle?) { map[key!!] = value }
    fun putParcelable(key: String?, value: Parcelable?) { map[key!!] = value }
    fun putSerializable(key: String?, value: Serializable?) { map[key!!] = value }
    fun putByteArray(key: String?, value: ByteArray?) { map[key!!] = value }
    fun putFloatArray(key: String?, value: FloatArray?) { map[key!!] = value }
    fun putCharArray(key: String?, value: CharArray?) { map[key!!] = value }
    fun putParcelableArray(key: String?, value: Array<out Parcelable>?) { map[key!!] = value }
    fun putIntegerArrayList(key: String?, value: java.util.ArrayList<Int>?) { map[key!!] = value }
    fun putStringArrayList(key: String?, value: java.util.ArrayList<String>?) { map[key!!] = value }
    fun putCharSequenceArrayList(key: String?, value: java.util.ArrayList<CharSequence>?) { map[key!!] = value }
    fun putParcelableArrayList(key: String?, value: java.util.ArrayList<out Parcelable>?) { map[key!!] = value }
    fun putSparseParcelableArray(key: String?, value: android.util.SparseArray<out Parcelable>?) { map[key!!] = value }
    fun putBinder(key: String?, value: IBinder?) { map[key!!] = value }

    fun getFloat(key: String?): Float = (map[key] as? Number)?.toFloat() ?: 0f
    fun getFloat(key: String?, def: Float): Float = (map[key] as? Number)?.toFloat() ?: def
    fun getByte(key: String?): Byte = map[key] as? Byte ?: 0
    fun getChar(key: String?): Char = map[key] as? Char ?: 0.toChar()
    fun getShort(key: String?): Short = map[key] as? Short ?: 0
    fun getCharSequence(key: String?): CharSequence? = map[key] as? CharSequence
    fun getCharSequence(key: String?, def: CharSequence?): CharSequence? = map[key] as? CharSequence ?: def
    fun getBundle(key: String?): Bundle? = map[key] as? Bundle
    @Suppress("UNCHECKED_CAST") fun <T : Parcelable> getParcelable(key: String?): T? = map[key] as? T
    @Suppress("UNCHECKED_CAST") fun <T> getParcelable(key: String?, clazz: Class<T>): T? = map[key] as? T
    fun getSerializable(key: String?): Serializable? = map[key] as? Serializable
    @Suppress("UNCHECKED_CAST") fun <T : Serializable> getSerializable(key: String?, clazz: Class<T>): T? = map[key] as? T
    fun getByteArray(key: String?): ByteArray? = map[key] as? ByteArray
    fun getFloatArray(key: String?): FloatArray? = map[key] as? FloatArray
    fun getCharArray(key: String?): CharArray? = map[key] as? CharArray
    @Suppress("UNCHECKED_CAST") fun getParcelableArray(key: String?): Array<Parcelable>? = map[key] as? Array<Parcelable>
    @Suppress("UNCHECKED_CAST") fun getIntegerArrayList(key: String?): java.util.ArrayList<Int>? = map[key] as? java.util.ArrayList<Int>
    @Suppress("UNCHECKED_CAST") fun getStringArrayList(key: String?): java.util.ArrayList<String>? = map[key] as? java.util.ArrayList<String>
    @Suppress("UNCHECKED_CAST") fun getCharSequenceArrayList(key: String?): java.util.ArrayList<CharSequence>? = map[key] as? java.util.ArrayList<CharSequence>
    @Suppress("UNCHECKED_CAST") fun <T : Parcelable> getParcelableArrayList(key: String?): java.util.ArrayList<T>? = map[key] as? java.util.ArrayList<T>
    @Suppress("UNCHECKED_CAST") fun <T> getParcelableArrayList(key: String?, clazz: Class<T>): java.util.ArrayList<T>? = map[key] as? java.util.ArrayList<T>
    @Suppress("UNCHECKED_CAST") fun <T : Parcelable> getSparseParcelableArray(key: String?): android.util.SparseArray<T>? = map[key] as? android.util.SparseArray<T>
    fun getBinder(key: String?): IBinder? = map[key] as? IBinder
    fun setClassLoader(loader: ClassLoader?) {}
    fun deepCopy(): Bundle = Bundle(this)
    public override fun clone(): Any = Bundle(this)
    override fun toString(): String = "Bundle$map"
    override fun equals(other: Any?): Boolean = other is Bundle && other.map == map
    override fun hashCode(): Int = map.hashCode()

    companion object {
        @JvmField val EMPTY: Bundle = Bundle()
    }
}
