package androidx.core.app

import android.app.Notification
import android.content.Context

class NotificationCompat {
    class Builder(context: Context, channelId: String) {
        fun setSmallIcon(id: Int) = this
        fun setContentTitle(t: CharSequence?) = this
        fun setContentText(t: CharSequence?) = this
        fun setSubText(t: CharSequence?) = this
        fun setProgress(max: Int, progress: Int, indeterminate: Boolean) = this
        fun setOngoing(v: Boolean) = this
        fun setOnlyAlertOnce(v: Boolean) = this
        fun setSilent(v: Boolean) = this
        fun setAutoCancel(v: Boolean) = this
        fun setPriority(p: Int) = this
        fun setCategory(c: String?) = this
        fun setVisibility(v: Int) = this
        fun setShowWhen(v: Boolean) = this
        fun setContentIntent(i: android.app.PendingIntent?) = this
        fun setDeleteIntent(i: android.app.PendingIntent?) = this
        fun setForegroundServiceBehavior(b: Int) = this
        fun setLargeIcon(b: android.graphics.Bitmap?) = this
        fun setColor(c: Int) = this
        fun setStyle(s: Any?) = this
        fun addAction(icon: Int, title: CharSequence?, intent: android.app.PendingIntent?) = this
        fun build(): Notification = Notification()
    }
    class BigTextStyle { fun bigText(t: CharSequence?) = this }
    companion object {
        const val CATEGORY_ERROR = "err"
        const val PRIORITY_LOW = -1
        const val PRIORITY_DEFAULT = 0
        const val PRIORITY_HIGH = 1
        const val CATEGORY_PROGRESS = "progress"
        const val CATEGORY_SERVICE = "service"
        const val CATEGORY_TRANSPORT = "transport"
        const val VISIBILITY_PUBLIC = 1
        const val FOREGROUND_SERVICE_IMMEDIATE = 1
        const val FOREGROUND_SERVICE_DEFAULT = 0
    }
}

object NotificationManagerCompat {
    @JvmStatic fun from(c: Context): Manager = Manager()
    class Manager {
        fun notify(id: Int, n: Notification) {}
        fun cancel(id: Int) {}
        fun areNotificationsEnabled(): Boolean = true
    }
}

object ServiceCompat {
    const val STOP_FOREGROUND_REMOVE = 1
    const val STOP_FOREGROUND_DETACH = 2
    @JvmStatic fun startForeground(service: android.app.Service, id: Int, n: Notification, type: Int) {}
    @JvmStatic fun stopForeground(service: android.app.Service, flags: Int) {}
}

object ActivityCompat {
    @JvmStatic fun shouldShowRequestPermissionRationale(a: android.app.Activity, p: String): Boolean = false
    @JvmStatic fun requestPermissions(a: android.app.Activity, p: Array<String>, code: Int) {}
}
