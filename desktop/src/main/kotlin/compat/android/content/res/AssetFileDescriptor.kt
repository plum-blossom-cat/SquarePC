package android.content.res

/** A file opened for its length. */
class AssetFileDescriptor(val file: java.io.File) : java.io.Closeable {
    val length: Long get() = file.length()
    override fun close() {}
}
