// android.content.Context on Windows. The app keeps its state where a Windows
// app would (%APPDATA%\Square), its preferences as JSON files there, and reads
// its strings from the Android res/values*/strings.xml it ships with.
package android.content

import android.content.pm.PackageManager
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Bundle
import android.os.Looper
import dev.lelonio.square.desktop.compat.DesktopFiles
import dev.lelonio.square.desktop.compat.DesktopIntents
import dev.lelonio.square.desktop.compat.DesktopServices
import dev.lelonio.square.desktop.compat.DesktopPreferences
import dev.lelonio.square.desktop.compat.DesktopStrings
import java.io.File

abstract class Context {
    open val applicationContext: Context get() = this
    open val packageName: String get() = "dev.lelonio.square"
    open val filesDir: File get() = DesktopFiles.dir("files")
    open val cacheDir: File get() = DesktopFiles.cache("cache")
    open val codeCacheDir: File get() = DesktopFiles.cache("code_cache")
    open val noBackupFilesDir: File get() = DesktopFiles.dir("no_backup")
    open val dataDir: File get() = DesktopFiles.root
    open val externalCacheDir: File? get() = cacheDir
    open fun getExternalFilesDir(type: String?): File? = DesktopFiles.dir("external" + (type?.let { "/$it" } ?: ""))
    open fun getDir(name: String, mode: Int): File = DesktopFiles.dir("app_$name")
    open fun getDatabasePath(name: String): File = File(DesktopFiles.dir("databases"), name)
    open fun deleteFile(name: String): Boolean = File(filesDir, name).delete()
    open fun fileList(): Array<String> = filesDir.list() ?: emptyArray()
    open fun openFileInput(name: String): java.io.FileInputStream = java.io.FileInputStream(File(filesDir, name))
    open fun openFileOutput(name: String, mode: Int): java.io.FileOutputStream = java.io.FileOutputStream(File(filesDir, name), mode == MODE_APPEND)

    open fun getSharedPreferences(name: String, mode: Int): SharedPreferences = DesktopPreferences.get(name)
    open fun deleteSharedPreferences(name: String): Boolean = DesktopPreferences.delete(name)

    open val resources: Resources get() = Resources.system
    open fun getString(resId: Int): String = DesktopStrings.get(resId)
    open fun getString(resId: Int, vararg formatArgs: Any?): String = DesktopStrings.get(resId, *formatArgs)
    open fun getText(resId: Int): CharSequence = getString(resId)
    open fun getColor(resId: Int): Int = 0xFF000000.toInt()
    open val mainLooper: Looper get() = Looper.getMainLooper()
    open val mainExecutor: java.util.concurrent.Executor get() = java.util.concurrent.Executor { javax.swing.SwingUtilities.invokeLater(it) }
    open val classLoader: ClassLoader get() = Context::class.java.classLoader
    open val contentResolver: ContentResolver get() = ContentResolver.instance
    open val packageManager: PackageManager get() = PackageManager.instance
    open val assets: android.content.res.AssetManager get() = android.content.res.AssetManager()
    open val theme: Resources.Theme get() = Resources.Theme()
    open val applicationInfo: android.content.pm.ApplicationInfo get() = android.content.pm.ApplicationInfo()

    open fun getSystemService(name: String): Any? = DesktopServices.byName(name)
    @Suppress("UNCHECKED_CAST")
    open fun <T> getSystemService(serviceClass: Class<T>): T = DesktopServices.byClass(serviceClass) as T
    open fun checkSelfPermission(permission: String): Int = PackageManager.PERMISSION_GRANTED
    open fun checkCallingOrSelfPermission(permission: String): Int = PackageManager.PERMISSION_GRANTED

    open fun startActivity(intent: Intent) { DesktopIntents.start(intent) }
    open fun startActivity(intent: Intent, options: Bundle?) { DesktopIntents.start(intent) }
    open fun startService(intent: Intent): ComponentName? = null
    open fun startForegroundService(intent: Intent): ComponentName? = null
    open fun stopService(intent: Intent): Boolean = true
    open fun sendBroadcast(intent: Intent) { DesktopIntents.broadcast(this, intent) }
    open fun sendBroadcast(intent: Intent, permission: String?) = sendBroadcast(intent)
    open fun registerReceiver(receiver: BroadcastReceiver?, filter: IntentFilter): Intent? { DesktopIntents.register(receiver, filter); return null }
    open fun registerReceiver(receiver: BroadcastReceiver?, filter: IntentFilter, flags: Int): Intent? = registerReceiver(receiver, filter)
    open fun registerReceiver(receiver: BroadcastReceiver?, filter: IntentFilter, permission: String?, handler: android.os.Handler?): Intent? = registerReceiver(receiver, filter)
    open fun registerReceiver(receiver: BroadcastReceiver?, filter: IntentFilter, permission: String?, handler: android.os.Handler?, flags: Int): Intent? = registerReceiver(receiver, filter)
    open fun unregisterReceiver(receiver: BroadcastReceiver) { DesktopIntents.unregister(receiver) }
    open fun bindService(intent: Intent, conn: ServiceConnection, flags: Int): Boolean = false
    open fun unbindService(conn: ServiceConnection) {}
    open fun createConfigurationContext(config: Configuration): Context = this
    open fun obtainStyledAttributes(attrs: IntArray): android.content.res.TypedArray = android.content.res.TypedArray()

    companion object {
        const val MODE_PRIVATE = 0
        const val MODE_APPEND = 0x8000
        const val RECEIVER_EXPORTED = 2
        const val RECEIVER_NOT_EXPORTED = 4
        const val BIND_AUTO_CREATE = 1
        const val AUDIO_SERVICE = "audio"
        const val POWER_SERVICE = "power"
        const val CONNECTIVITY_SERVICE = "connectivity"
        const val ACTIVITY_SERVICE = "activity"
        const val NOTIFICATION_SERVICE = "notification"
        const val UI_MODE_SERVICE = "uimode"
        const val WINDOW_SERVICE = "window"
        const val DISPLAY_SERVICE = "display"
        const val CLIPBOARD_SERVICE = "clipboard"
        const val DOWNLOAD_SERVICE = "download"
        const val VIBRATOR_SERVICE = "vibrator"
        const val VIBRATOR_MANAGER_SERVICE = "vibrator_manager"
        const val WIFI_SERVICE = "wifi"
        const val TELEPHONY_SERVICE = "phone"
        const val INPUT_METHOD_SERVICE = "input_method"
        const val ALARM_SERVICE = "alarm"
        const val STORAGE_SERVICE = "storage"
        const val LOCALE_SERVICE = "locale"
        const val MEDIA_SESSION_SERVICE = "media_session"
        const val SENSOR_SERVICE = "sensor"
        const val KEYGUARD_SERVICE = "keyguard"
    }
}

open class ContextWrapper(base: Context?) : Context() {
    private var mBase: Context? = base
    /** Never null, as on Android; an unattached wrapper sits on a bare context. */
    val baseContext: Context get() = mBase ?: BareContext
    protected open fun attachBaseContext(base: Context) { mBase = base }
}

private object BareContext : Context()

fun interface ServiceConnection {
    fun onServiceConnected(name: ComponentName?, service: android.os.IBinder?)
    fun onServiceDisconnected(name: ComponentName?) {}
}

interface SharedPreferences {
    val all: Map<String, *>
    fun getString(key: String, defValue: String?): String?
    fun getStringSet(key: String, defValues: Set<String>?): Set<String>?
    fun getInt(key: String, defValue: Int): Int
    fun getLong(key: String, defValue: Long): Long
    fun getFloat(key: String, defValue: Float): Float
    fun getBoolean(key: String, defValue: Boolean): Boolean
    fun contains(key: String): Boolean
    fun edit(): Editor
    fun registerOnSharedPreferenceChangeListener(listener: OnSharedPreferenceChangeListener)
    fun unregisterOnSharedPreferenceChangeListener(listener: OnSharedPreferenceChangeListener)

    interface Editor {
        fun putString(key: String, value: String?): Editor
        fun putStringSet(key: String, values: Set<String>?): Editor
        fun putInt(key: String, value: Int): Editor
        fun putLong(key: String, value: Long): Editor
        fun putFloat(key: String, value: Float): Editor
        fun putBoolean(key: String, value: Boolean): Editor
        fun remove(key: String): Editor
        fun clear(): Editor
        fun commit(): Boolean
        fun apply()
    }

    fun interface OnSharedPreferenceChangeListener {
        fun onSharedPreferenceChanged(prefs: SharedPreferences, key: String?)
    }
}

/** androidx.core.content's edit { } for these preferences. */
inline fun SharedPreferences.edit(commit: Boolean = false, action: SharedPreferences.Editor.() -> Unit) {
    val e = edit()
    action(e)
    if (commit) e.commit() else e.apply()
}

class ComponentName(val packageName: String, val className: String) {
    constructor(context: Context, cls: Class<*>) : this(context.packageName, cls.name)
    constructor(context: Context, cls: String) : this(context.packageName, cls)
    fun flattenToString(): String = "$packageName/$className"
    val shortClassName: String get() = className.substringAfterLast('.')
}


class IntentFilter() {
    val actions = mutableListOf<String>()
    constructor(action: String) : this() { actions.add(action) }
    fun addAction(action: String) { actions.add(action) }
    fun addCategory(c: String) {}
    fun addDataScheme(s: String) {}
    fun hasAction(a: String): Boolean = a in actions
    fun countActions(): Int = actions.size
    fun getAction(i: Int): String = actions[i]
}

open class ContentResolver {
    open fun openInputStream(uri: android.net.Uri): java.io.InputStream? = DesktopFiles.fileOf(uri)?.inputStream()
    open fun openOutputStream(uri: android.net.Uri): java.io.OutputStream? = DesktopFiles.fileOf(uri)?.outputStream()
    open fun openOutputStream(uri: android.net.Uri, mode: String): java.io.OutputStream? = openOutputStream(uri)
    open fun openFileDescriptor(uri: android.net.Uri, mode: String): android.os.ParcelFileDescriptor? = DesktopFiles.fileOf(uri)?.let { android.os.ParcelFileDescriptor(it) }
    open fun openAssetFileDescriptor(uri: android.net.Uri, mode: String): android.content.res.AssetFileDescriptor? =
        DesktopFiles.fileOf(uri)?.takeIf { it.isFile }?.let { android.content.res.AssetFileDescriptor(it) }
    // Audio by its ending first: what Windows says of it depends on the apps installed.
    open fun getType(uri: android.net.Uri): String? = DesktopFiles.fileOf(uri)?.let {
        AUDIO_TYPES[it.extension.lowercase()] ?: java.nio.file.Files.probeContentType(it.toPath())
    }
    /** A file's name and size; nothing else here is asked by query. */
    open fun query(uri: android.net.Uri, projection: Array<String>?, selection: String?, args: Array<String>?, sort: String?): android.database.Cursor? =
        if (uri.scheme != "file") null else DesktopFiles.fileOf(uri)?.takeIf { it.isFile }?.let { android.database.FileCursor(it, projection) }
    open fun query(uri: android.net.Uri, projection: Array<String>?, queryArgs: Bundle?, signal: android.os.CancellationSignal?): android.database.Cursor? = null
    open fun takePersistableUriPermission(uri: android.net.Uri, flags: Int) {}
    open fun releasePersistableUriPermission(uri: android.net.Uri, flags: Int) {}
    open fun registerContentObserver(uri: android.net.Uri, notifyForDescendants: Boolean, observer: android.database.ContentObserver) {}
    open fun unregisterContentObserver(observer: android.database.ContentObserver) {}
    open fun delete(uri: android.net.Uri, where: String?, args: Array<String>?): Int = 0
    open val persistedUriPermissions: List<Any> get() = emptyList()
    companion object {
        internal val instance = ContentResolver()
        private val AUDIO_TYPES = mapOf(
            "mp3" to "audio/mpeg", "m4a" to "audio/mp4", "m4b" to "audio/mp4", "aac" to "audio/aac", "flac" to "audio/flac",
            "wav" to "audio/x-wav", "ogg" to "audio/ogg", "oga" to "audio/ogg", "opus" to "audio/opus",
        )
        const val SCHEME_CONTENT = "content"
        const val SCHEME_FILE = "file"
        const val SCHEME_ANDROID_RESOURCE = "android.resource"
    }
}

class ContentValues {
    private val map = LinkedHashMap<String, Any?>()
    fun put(key: String, value: String?) { map[key] = value }
    fun put(key: String, value: Int?) { map[key] = value }
    fun put(key: String, value: Long?) { map[key] = value }
    fun put(key: String, value: Boolean?) { map[key] = value }
}

class ClipData private constructor(val label: CharSequence?, val text: CharSequence?, val uri: android.net.Uri? = null) {
    companion object {
        @JvmStatic fun newPlainText(label: CharSequence?, text: CharSequence?): ClipData = ClipData(label, text)
        @JvmStatic fun newUri(resolver: ContentResolver?, label: CharSequence?, uri: android.net.Uri): ClipData = ClipData(label, null, uri)
    }
}

class ClipboardManager {
    fun setPrimaryClip(clip: ClipData) {
        val sel = java.awt.datatransfer.StringSelection(clip.text?.toString() ?: "")
        runCatching { java.awt.Toolkit.getDefaultToolkit().systemClipboard.setContents(sel, sel) }
    }
}

open class ActivityNotFoundException(msg: String? = null) : RuntimeException(msg)

object ContentUris {
    @JvmStatic fun withAppendedId(base: android.net.Uri, id: Long): android.net.Uri = android.net.Uri.parse("$base/$id")
    @JvmStatic fun parseId(uri: android.net.Uri): Long = uri.lastPathSegment?.toLongOrNull() ?: -1
}

class IntentSender
