package android.database

interface Cursor : java.io.Closeable {
    val count: Int
    fun moveToFirst(): Boolean
    fun moveToNext(): Boolean
    fun getColumnIndex(name: String): Int
    fun getColumnIndexOrThrow(name: String): Int
    fun getString(i: Int): String?
    fun getLong(i: Int): Long
    fun getInt(i: Int): Int
    fun isNull(i: Int): Boolean
}

open class ContentObserver(handler: android.os.Handler?) {
    open fun onChange(selfChange: Boolean) {}
    open fun onChange(selfChange: Boolean, uri: android.net.Uri?) { onChange(selfChange) }
}

/** One row about one file: its name and its size. */
internal class FileCursor(private val file: java.io.File, projection: Array<String>?) : Cursor {
    private val columns = projection ?: arrayOf(android.provider.OpenableColumns.DISPLAY_NAME, android.provider.OpenableColumns.SIZE)
    private var at = -1
    override val count: Int get() = 1
    override fun moveToFirst(): Boolean { at = 0; return true }
    override fun moveToNext(): Boolean = ++at == 0
    override fun getColumnIndex(name: String): Int = columns.indexOf(name)
    override fun getColumnIndexOrThrow(name: String): Int =
        getColumnIndex(name).also { require(it >= 0) { "no column $name" } }
    override fun getString(i: Int): String? = when (columns.getOrNull(i)) {
        android.provider.OpenableColumns.DISPLAY_NAME -> file.name
        android.provider.OpenableColumns.SIZE -> file.length().toString()
        else -> null
    }
    override fun getLong(i: Int): Long = getString(i)?.toLongOrNull() ?: 0
    override fun getInt(i: Int): Int = getLong(i).toInt()
    override fun isNull(i: Int): Boolean = getString(i) == null
    override fun close() {}
}
