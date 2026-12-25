package android.os

import java.io.Serializable

object SystemClock {
    private val start = System.nanoTime()
    @JvmStatic fun elapsedRealtime(): Long = (System.nanoTime() - start) / 1_000_000 + 10_000
    @JvmStatic fun elapsedRealtimeNanos(): Long = System.nanoTime() - start + 10_000_000_000
    @JvmStatic fun uptimeMillis(): Long = elapsedRealtime()
    @JvmStatic fun uptimeNanos(): Long = elapsedRealtimeNanos()
    @JvmStatic fun currentThreadTimeMillis(): Long = elapsedRealtime()
    @JvmStatic fun sleep(ms: Long) { try { Thread.sleep(ms) } catch (_: InterruptedException) {} }
}

object Trace {
    @JvmStatic fun beginSection(name: String) {}
    @JvmStatic fun endSection() {}
    @JvmStatic fun isEnabled(): Boolean = false
    @JvmStatic fun beginAsyncSection(name: String, cookie: Int) {}
    @JvmStatic fun endAsyncSection(name: String, cookie: Int) {}
}

object Process {
    const val THREAD_PRIORITY_DEFAULT = 0
    const val THREAD_PRIORITY_BACKGROUND = 10
    const val THREAD_PRIORITY_AUDIO = -16
    const val THREAD_PRIORITY_URGENT_AUDIO = -19
    const val THREAD_PRIORITY_DISPLAY = -4
    const val THREAD_PRIORITY_MORE_FAVORABLE = -1
    @JvmStatic fun setThreadPriority(p: Int) {}
    @JvmStatic fun setThreadPriority(tid: Int, p: Int) {}
    @JvmStatic fun myPid(): Int = ProcessHandle.current().pid().toInt()
    @JvmStatic fun myTid(): Int = Thread.currentThread().id.toInt()
    @JvmStatic fun myUid(): Int = 10000
    @JvmStatic fun killProcess(pid: Int) { kotlin.system.exitProcess(0) }
    const val SIGNAL_KILL = 9
    const val SIGNAL_QUIT = 3
    @JvmStatic fun sendSignal(pid: Int, signal: Int) { ProcessHandle.of(pid.toLong()).ifPresent { it.destroyForcibly() } }
}

interface Parcelable {
    fun describeContents(): Int = 0
    fun writeToParcel(dest: Parcel, flags: Int) {}
    interface Creator<T> {
        fun createFromParcel(source: Parcel): T
        fun newArray(size: Int): Array<T?>
    }
    companion object { const val PARCELABLE_WRITE_RETURN_VALUE = 1 }
}

class Parcel private constructor() {
    private val values = ArrayList<Any?>()
    private var pos = 0
    fun writeInt(v: Int) { values.add(v) }
    fun writeLong(v: Long) { values.add(v) }
    fun writeFloat(v: Float) { values.add(v) }
    fun writeString(v: String?) { values.add(v) }
    fun writeBundle(v: Bundle?) { values.add(v) }
    fun writeByteArray(v: ByteArray?) { values.add(v) }
    fun readInt(): Int = values[pos++] as Int
    fun readLong(): Long = values[pos++] as Long
    fun readFloat(): Float = values[pos++] as Float
    fun readString(): String? = values[pos++] as String?
    fun readBundle(): Bundle? = values[pos++] as Bundle?
    fun createByteArray(): ByteArray? = values[pos++] as ByteArray?
    fun dataPosition(): Int = pos
    fun dataSize(): Int = values.size
    fun <T : Parcelable> writeTypedArray(arr: Array<T>?, flags: Int) { values.add(arr) }
    @Suppress("UNCHECKED_CAST") fun <T> createTypedArray(creator: Parcelable.Creator<T>): Array<T>? = values[pos++] as Array<T>?
    fun writeParcelable(p: Parcelable?, flags: Int) { values.add(p) }
    @Suppress("UNCHECKED_CAST") fun <T : Parcelable> readParcelable(loader: ClassLoader?): T? = values[pos++] as T?
    fun setDataPosition(p: Int) { pos = p }
    fun recycle() {}
    companion object { @JvmStatic fun obtain(): Parcel = Parcel() }
}

interface IBinder {
    @Throws(RemoteException::class)
    fun transact(code: Int, data: Parcel, reply: Parcel?, flags: Int): Boolean = false
    companion object {
        const val FIRST_CALL_TRANSACTION = 1
        const val LAST_CALL_TRANSACTION = 0x00ffffff
        @JvmStatic fun getSuggestedMaxIpcSizeBytes(): Int = 64 * 1024
    }
}
open class Binder : IBinder {
    @Throws(RemoteException::class)
    protected open fun onTransact(code: Int, data: Parcel, reply: Parcel?, flags: Int): Boolean = false
    @Throws(RemoteException::class)
    override fun transact(code: Int, data: Parcel, reply: Parcel?, flags: Int): Boolean = onTransact(code, data, reply, flags)
}
open class RemoteException(msg: String? = null) : Exception(msg)
open class BadParcelableException(msg: String?) : RuntimeException(msg)
class DeadObjectException : RemoteException()

open class PersistableBundle : BaseBundle()

class CancellationSignal {
    @Volatile var isCanceled = false
        private set
    private var listener: (() -> Unit)? = null
    fun cancel() { isCanceled = true; listener?.invoke() }
    fun setOnCancelListener(l: OnCancelListener?) { listener = l?.let { { it.onCancel() } } }
    fun interface OnCancelListener { fun onCancel() }
}

class PowerManager {
    val isPowerSaveMode: Boolean get() = false
    val isInteractive: Boolean get() = true
    fun isIgnoringBatteryOptimizations(pkg: String?): Boolean = true
    fun newWakeLock(flags: Int, tag: String?): WakeLock = WakeLock()
    class WakeLock {
        fun acquire() {}
        fun acquire(timeout: Long) {}
        fun release() {}
        val isHeld: Boolean get() = false
        fun setReferenceCounted(v: Boolean) {}
    }
    companion object {
        const val PARTIAL_WAKE_LOCK = 1
        const val ACTION_POWER_SAVE_MODE_CHANGED = "android.os.action.POWER_SAVE_MODE_CHANGED"
    }
}

class StrictMode {
    companion object {
        @JvmStatic fun allowThreadDiskReads(): Any? = null
        @JvmStatic fun allowThreadDiskWrites(): Any? = null
        @JvmStatic fun setThreadPolicy(p: Any?) {}
    }
}

object Environment {
    const val DIRECTORY_MUSIC = "Music"
    const val DIRECTORY_DOWNLOADS = "Downloads"
    const val MEDIA_MOUNTED = "mounted"
    @JvmStatic fun getExternalStorageDirectory(): java.io.File = java.io.File(System.getProperty("user.home"))
    @JvmStatic fun getExternalStoragePublicDirectory(type: String): java.io.File = java.io.File(System.getProperty("user.home"), type)
    @JvmStatic fun getExternalStorageState(): String = MEDIA_MOUNTED
}

class StatFs(path: String) {
    private val store = java.nio.file.Files.getFileStore(java.nio.file.Paths.get(path))
    val availableBytes: Long get() = store.usableSpace
    val totalBytes: Long get() = store.totalSpace
    val freeBytes: Long get() = store.unallocatedSpace
}
class ParcelFileDescriptor(val file: java.io.File) : java.io.Closeable {
    override fun close() {}
    val fileDescriptor: java.io.FileDescriptor get() = java.io.FileInputStream(file).fd
}
class OperationCanceledException : RuntimeException()
class ConditionVariable(state: Boolean = false) {
    private val lock = Object()
    @Volatile private var open = state
    fun open() { synchronized(lock) { open = true; lock.notifyAll() } }
    fun close() { synchronized(lock) { open = false } }
    fun block() { synchronized(lock) { while (!open) lock.wait() } }
    fun block(timeout: Long): Boolean { synchronized(lock) { if (!open) lock.wait(timeout); return open } }
}
private fun unused(): Serializable? = null
