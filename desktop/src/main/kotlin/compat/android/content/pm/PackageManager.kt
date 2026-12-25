package android.content.pm

open class PackageManager {
    @Throws(NameNotFoundException::class)
    fun getPackageInfo(name: String, flags: Int): PackageInfo = PackageInfo()
    @Throws(NameNotFoundException::class)
    fun getPackageInfo(name: String, flags: PackageInfoFlags): PackageInfo = PackageInfo()
    @Throws(NameNotFoundException::class)
    fun getApplicationInfo(name: String, flags: Int): ApplicationInfo = ApplicationInfo()
    fun hasSystemFeature(name: String): Boolean = false
    fun queryIntentActivities(intent: android.content.Intent, flags: Int): List<ResolveInfo> = emptyList()
    fun resolveActivity(intent: android.content.Intent, flags: Int): ResolveInfo? = ResolveInfo()
    fun getLaunchIntentForPackage(pkg: String): android.content.Intent? = null
    fun canRequestPackageInstalls(): Boolean = false
    val packageInstaller: PackageInstaller get() = PackageInstaller()
    class NameNotFoundException(msg: String? = null) : Exception(msg)
    class PackageInfoFlags private constructor(val value: Long) { companion object { @JvmStatic fun of(v: Long) = PackageInfoFlags(v) } }
    companion object {
        internal val instance = PackageManager()
        const val PERMISSION_GRANTED = 0
        const val PERMISSION_DENIED = -1
        const val GET_META_DATA = 128
        const val GET_ACTIVITIES = 1
        const val GET_SIGNATURES = 64
        const val GET_SIGNING_CERTIFICATES = 0x08000000
        const val MATCH_DEFAULT_ONLY = 0x10000
        const val FEATURE_LEANBACK = "android.software.leanback"
        const val FEATURE_AUTOMOTIVE = "android.hardware.type.automotive"
        const val FEATURE_WATCH = "android.hardware.type.watch"
    }
}

class PackageInfo {
    @JvmField var versionName: String? = System.getProperty("square.version") ?: "1.0.0"
    @JvmField var packageName: String = "dev.lelonio.square"
    @Suppress("DEPRECATION") @JvmField var versionCode: Int = 1
    val longVersionCode: Long get() = versionCode.toLong()
    @JvmField var firstInstallTime: Long = 0
    @JvmField var lastUpdateTime: Long = 0
}

class ApplicationInfo {
    @JvmField var flags: Int = 0
    @JvmField var targetSdkVersion: Int = 35
    @JvmField var dataDir: String = ""
    @JvmField var nativeLibraryDir: String = System.getProperty("compose.application.resources.dir") ?: "."
    @JvmField var sourceDir: String = ""
    companion object { const val FLAG_DEBUGGABLE = 2 }
}

class ResolveInfo {
    @JvmField var activityInfo: ActivityInfo? = ActivityInfo()
}

class ActivityInfo {
    @JvmField var packageName: String = "system"
    @JvmField var name: String = "browser"
    companion object {
        const val SCREEN_ORIENTATION_UNSPECIFIED = -1
        const val SCREEN_ORIENTATION_LANDSCAPE = 0
        const val SCREEN_ORIENTATION_PORTRAIT = 1
        const val SCREEN_ORIENTATION_SENSOR_LANDSCAPE = 6
        const val SCREEN_ORIENTATION_SENSOR_PORTRAIT = 7
        const val SCREEN_ORIENTATION_FULL_SENSOR = 10
    }
}

class ServiceInfo {
    companion object {
        const val FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK = 2
        const val FOREGROUND_SERVICE_TYPE_DATA_SYNC = 1
    }
}

/** Android's package installer: APKs do not install on Windows; a commit reports failure. */
class PackageInstaller {
    class SessionParams(val mode: Int) { companion object { const val MODE_FULL_INSTALL = 1 } }
    class Session : java.io.Closeable {
        fun openWrite(name: String, offset: Long, length: Long): java.io.OutputStream = java.io.OutputStream.nullOutputStream()
        fun fsync(out: java.io.OutputStream) {}
        fun commit(sender: android.content.IntentSender) {}
        fun abandon() {}
        override fun close() {}
    }
    fun createSession(params: SessionParams): Int = 0
    fun openSession(id: Int): Session = Session()
    companion object {
        const val EXTRA_STATUS = "android.content.pm.extra.STATUS"
        const val EXTRA_STATUS_MESSAGE = "android.content.pm.extra.STATUS_MESSAGE"
        const val STATUS_PENDING_USER_ACTION = -1
        const val STATUS_SUCCESS = 0
        const val STATUS_FAILURE = 1
        const val STATUS_FAILURE_BLOCKED = 2
        const val STATUS_FAILURE_ABORTED = 3
        const val STATUS_FAILURE_INVALID = 4
        const val STATUS_FAILURE_CONFLICT = 5
        const val STATUS_FAILURE_STORAGE = 6
        const val STATUS_FAILURE_INCOMPATIBLE = 7
    }
}
