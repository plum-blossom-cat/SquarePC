package androidx.core.content

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter

object ContextCompat {
    const val RECEIVER_VISIBLE_TO_INSTANT_APPS = 1
    const val RECEIVER_EXPORTED = 2
    const val RECEIVER_NOT_EXPORTED = 4
    @JvmStatic fun registerReceiver(c: Context, r: BroadcastReceiver?, f: IntentFilter, flags: Int): Intent? = c.registerReceiver(r, f)
    @JvmStatic fun registerReceiver(c: Context, r: BroadcastReceiver?, f: IntentFilter, permission: String?, h: android.os.Handler?, flags: Int): Intent? = c.registerReceiver(r, f)
    @JvmStatic fun getColor(c: Context, id: Int): Int = c.getColor(id)
    @JvmStatic fun checkSelfPermission(c: Context, p: String): Int = android.content.pm.PackageManager.PERMISSION_GRANTED
    @JvmStatic fun startForegroundService(c: Context, i: Intent) { c.startForegroundService(i) }
    @JvmStatic fun getMainExecutor(c: Context): java.util.concurrent.Executor = c.mainExecutor
    @JvmStatic fun <T> getSystemService(c: Context, cls: Class<T>): T? = c.getSystemService(cls)
    @JvmStatic fun getDrawable(c: Context, id: Int): android.graphics.drawable.Drawable? = null
}

object FileProvider {
    @JvmStatic fun getUriForFile(c: Context, authority: String, file: java.io.File): android.net.Uri = android.net.Uri.fromFile(file)
}
