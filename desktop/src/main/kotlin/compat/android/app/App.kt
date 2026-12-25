package android.app

import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.os.Bundle

open class Application : ContextWrapper(null) {
    open fun onCreate() {}
    open fun onTerminate() {}
    open fun onTrimMemory(level: Int) {}
    open fun onLowMemory() {}
    fun registerActivityLifecycleCallbacks(cb: ActivityLifecycleCallbacks) {}
    interface ActivityLifecycleCallbacks
    companion object {
        @JvmStatic fun getProcessName(): String = "dev.lelonio.square"
    }
}

open class Activity : ContextWrapper(null) {
    open fun finish() {}
    open fun recreate() {}
    open val isFinishing: Boolean get() = false
    open val isChangingConfigurations: Boolean get() = false
    val application: Application? get() = dev.lelonio.square.desktop.compat.DesktopContext.app as? Application
    open val isInPictureInPictureMode: Boolean get() = false
    open fun enterPictureInPictureMode(params: PictureInPictureParams): Boolean = false
    open fun setPictureInPictureParams(params: PictureInPictureParams) {}
    open fun moveTaskToBack(nonRoot: Boolean): Boolean = false
    open fun requestPermissions(permissions: Array<String>, requestCode: Int) {}
    open val volumeControlStream: Int get() = android.media.AudioManager.STREAM_MUSIC
    open var intent: Intent = Intent()
    open fun setResult(code: Int) {}
    open fun setResult(code: Int, data: Intent?) {}
    open val window: android.view.Window = android.view.Window()
    open val display: android.view.Display? get() = android.view.Display()
    val windowManager: android.view.WindowManager by lazy { object : android.view.WindowManager {} }
    open var requestedOrientation: Int = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
    companion object {
        const val RESULT_OK = -1
        const val RESULT_CANCELED = 0
    }
}

open class Service : ContextWrapper(null) {
    open fun onCreate() {}
    open fun onDestroy() {}
    open fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_NOT_STICKY
    open fun onBind(intent: Intent?): android.os.IBinder? = null
    open fun onTimeout(startId: Int, fgsType: Int) {}
    open fun onTimeout(startId: Int) {}
    val application: Application? get() = dev.lelonio.square.desktop.compat.DesktopContext.app as? Application
    fun stopSelf() {}
    fun stopForeground(flags: Int) {}
    fun stopForeground(remove: Boolean) {}
    fun startForeground(id: Int, n: Notification) {}
    fun startForeground(id: Int, n: Notification, type: Int) {}
    companion object {
        const val START_NOT_STICKY = 2
        const val START_STICKY = 1
        const val STOP_FOREGROUND_REMOVE = 1
        const val STOP_FOREGROUND_DETACH = 2
    }
}

class PendingIntent private constructor(val intent: Intent) {
    val intentSender: android.content.IntentSender get() = android.content.IntentSender()
    fun send() {}
    fun cancel() {}
    class CanceledException : Exception()
    companion object {
        const val FLAG_IMMUTABLE = 0x04000000
        const val FLAG_MUTABLE = 0x02000000
        const val FLAG_UPDATE_CURRENT = 0x08000000
        const val FLAG_CANCEL_CURRENT = 0x10000000
        const val FLAG_ONE_SHOT = 0x40000000
        const val FLAG_NO_CREATE = 0x20000000
        @JvmStatic fun getActivity(c: Context, code: Int, intent: Intent, flags: Int): PendingIntent = PendingIntent(intent)
        @JvmStatic fun getActivity(c: Context, code: Int, intent: Intent, flags: Int, options: Bundle?): PendingIntent = PendingIntent(intent)
        @JvmStatic fun getBroadcast(c: Context, code: Int, intent: Intent, flags: Int): PendingIntent = PendingIntent(intent)
        @JvmStatic fun getService(c: Context, code: Int, intent: Intent, flags: Int): PendingIntent = PendingIntent(intent)
        @JvmStatic fun getForegroundService(c: Context, code: Int, intent: Intent, flags: Int): PendingIntent = PendingIntent(intent)
    }
}

open class Notification {
    @JvmField var flags: Int = 0
    class Builder(c: Context, channel: String) {
        fun setSmallIcon(id: Int) = this
        fun setContentTitle(t: CharSequence?) = this
        fun setContentText(t: CharSequence?) = this
        fun setSubText(t: CharSequence?) = this
        fun setProgress(max: Int, progress: Int, indeterminate: Boolean) = this
        fun setOngoing(v: Boolean) = this
        fun setOnlyAlertOnce(v: Boolean) = this
        fun setAutoCancel(v: Boolean) = this
        fun setCategory(c: String?) = this
        fun setVisibility(v: Int) = this
        fun setShowWhen(v: Boolean) = this
        fun setContentIntent(i: PendingIntent?) = this
        fun setForegroundServiceBehavior(b: Int) = this
        fun setColor(c: Int) = this
        fun setStyle(s: Any?) = this
        fun addAction(a: Any?) = this
        fun build(): Notification = Notification()
    }
    companion object {
        const val FLAG_ONGOING_EVENT = 2
        const val CATEGORY_TRANSPORT = "transport"
        const val VISIBILITY_PUBLIC = 1
    }
}

class NotificationChannel(val id: String, val name: CharSequence?, val importance: Int) {
    var description: String? = null
    fun setShowBadge(v: Boolean) {}
    fun setSound(uri: android.net.Uri?, attrs: Any?) {}
    fun enableVibration(v: Boolean) {}
    fun enableLights(v: Boolean) {}
    var lockscreenVisibility: Int = 0
}

class NotificationManager {
    fun createNotificationChannel(ch: NotificationChannel) {}
    fun deleteNotificationChannel(id: String) {}
    fun notify(id: Int, n: Notification) {}
    fun notify(tag: String?, id: Int, n: Notification) {}
    fun cancel(id: Int) {}
    fun cancelAll() {}
    fun areNotificationsEnabled(): Boolean = true
    fun getNotificationChannel(id: String): NotificationChannel? = null
    companion object {
        const val IMPORTANCE_LOW = 2
        const val IMPORTANCE_DEFAULT = 3
        const val IMPORTANCE_HIGH = 4
        const val IMPORTANCE_MIN = 1
    }
}

class ActivityManager {
    val isLowRamDevice: Boolean get() = false
    val memoryClass: Int get() = (Runtime.getRuntime().maxMemory() / (1024 * 1024)).toInt()
    val largeMemoryClass: Int get() = memoryClass
    fun getMemoryInfo(info: MemoryInfo) {
        val bean = java.lang.management.ManagementFactory.getOperatingSystemMXBean() as? com.sun.management.OperatingSystemMXBean
        info.totalMem = bean?.totalMemorySize ?: 8L shl 30
        info.availMem = bean?.freeMemorySize ?: 4L shl 30
    }
    fun getHistoricalProcessExitReasons(pkg: String?, pid: Int, max: Int): List<ApplicationExitInfo> = emptyList()
    val runningAppProcesses: List<RunningAppProcessInfo> get() = emptyList()
    class MemoryInfo {
        @JvmField var totalMem: Long = 0
        @JvmField var availMem: Long = 0
        @JvmField var lowMemory: Boolean = false
        @JvmField var threshold: Long = 0
    }
    class RunningAppProcessInfo {
        @JvmField var importance: Int = 100
        @JvmField var processName: String = ""
        companion object { const val IMPORTANCE_FOREGROUND = 100 }
    }
    companion object {
        @JvmStatic fun isUserAMonkey(): Boolean = false
        @JvmStatic fun isRunningInTestHarness(): Boolean = false
        @JvmStatic fun getMyMemoryState(info: RunningAppProcessInfo) {}
    }
}

class ApplicationExitInfo {
    val reason: Int get() = 0
    val description: String? get() = null
    val timestamp: Long get() = 0
    val importance: Int get() = 0
    val pss: Long get() = 0
    val rss: Long get() = 0
    val status: Int get() = 0
    val traceInputStream: java.io.InputStream? get() = null
    companion object {
        const val REASON_ANR = 6
        const val REASON_CRASH = 4
        const val REASON_CRASH_NATIVE = 5
        const val REASON_LOW_MEMORY = 3
        const val REASON_EXIT_SELF = 1
        const val REASON_SIGNALED = 2
        const val REASON_USER_REQUESTED = 10
        const val REASON_OTHER = 13
        const val REASON_USER_STOPPED = 11
        const val REASON_EXCESSIVE_RESOURCE_USAGE = 9
        const val REASON_DEPENDENCY_DIED = 12
        const val REASON_PERMISSION_CHANGE = 8
        const val REASON_INITIALIZATION_FAILURE = 7
        const val REASON_UNKNOWN = 0
        const val REASON_FREEZER = 14
        const val REASON_PACKAGE_STATE_CHANGE = 15
        const val REASON_PACKAGE_UPDATED = 16
    }
}

class RemoteAction(icon: Any?, title: CharSequence, desc: CharSequence, intent: PendingIntent)

class PictureInPictureParams private constructor() {
    class Builder {
        fun setAspectRatio(r: android.util.Rational?): Builder = this
        fun setActions(a: List<RemoteAction>): Builder = this
        fun setAutoEnterEnabled(v: Boolean): Builder = this
        fun setSeamlessResizeEnabled(v: Boolean): Builder = this
        fun setSourceRectHint(r: android.graphics.Rect?): Builder = this
        fun build(): PictureInPictureParams = PictureInPictureParams()
    }
}

class LocaleManager {
    var applicationLocales: android.os.LocaleList = android.os.LocaleList.getDefault()
        // An empty list is "the system's language": Windows' own, not the last one chosen.
        set(v) {
            field = v
            dev.lelonio.square.desktop.compat.DesktopStrings.setLocale(if (!v.isEmpty) v.get(0) else java.util.Locale.getDefault())
        }
}

class UiModeManager {
    val nightMode: Int get() = MODE_NIGHT_YES
    val currentModeType: Int get() = 1
    companion object {
        const val MODE_NIGHT_AUTO = 0
        const val MODE_NIGHT_NO = 1
        const val MODE_NIGHT_YES = 2
    }
}
