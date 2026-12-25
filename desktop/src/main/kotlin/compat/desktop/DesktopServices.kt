package dev.lelonio.square.desktop.compat

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.BroadcastReceiver
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList

/** getSystemService on the desktop: one stand-in instance per service class. */
object DesktopServices {
    private val names = mapOf(
        Context.AUDIO_SERVICE to "android.media.AudioManager",
        Context.POWER_SERVICE to "android.os.PowerManager",
        Context.CONNECTIVITY_SERVICE to "android.net.ConnectivityManager",
        Context.ACTIVITY_SERVICE to "android.app.ActivityManager",
        Context.NOTIFICATION_SERVICE to "android.app.NotificationManager",
        Context.UI_MODE_SERVICE to "android.app.UiModeManager",
        Context.CLIPBOARD_SERVICE to "android.content.ClipboardManager",
        Context.VIBRATOR_SERVICE to "android.os.Vibrator",
        Context.VIBRATOR_MANAGER_SERVICE to "android.os.VibratorManager",
        Context.DISPLAY_SERVICE to "android.hardware.display.DisplayManager",
        Context.WIFI_SERVICE to "android.net.wifi.WifiManager",
        Context.TELEPHONY_SERVICE to "android.telephony.TelephonyManager",
        Context.DOWNLOAD_SERVICE to "android.app.DownloadManager",
        Context.ALARM_SERVICE to "android.app.AlarmManager",
    )
    private val instances = ConcurrentHashMap<Class<*>, Any>()

    fun byName(name: String): Any? = names[name]?.let { cn -> runCatching { byClass(Class.forName(cn)) }.getOrNull() }

    @Suppress("UNCHECKED_CAST")
    fun <T> byClass(cls: Class<T>): T? = instances.getOrPut(cls) {
        runCatching { cls.getDeclaredConstructor().apply { isAccessible = true }.newInstance() as Any }.getOrNull() ?: return null
    } as T
}

/** Intents on the desktop: web links open in the browser, broadcasts reach registered receivers in-process. */
object DesktopIntents {
    private val receivers = CopyOnWriteArrayList<Pair<BroadcastReceiver, IntentFilter>>()

    fun register(r: BroadcastReceiver?, f: IntentFilter) { if (r != null) receivers.add(r to f) }
    fun unregister(r: BroadcastReceiver) { receivers.removeAll { it.first === r } }
    fun broadcast(context: Context, intent: Intent) {
        val action = intent.action ?: return
        for ((r, f) in receivers) if (f.hasAction(action)) javax.swing.SwingUtilities.invokeLater { r.onReceive(context, intent) }
    }

    fun start(intent: Intent) {
        // The share sheet: opened as an address, what was shared went to the browser.
        if (intent.action == Intent.ACTION_SEND) return DesktopShare.intent(DesktopContext.app, intent)
        val uri = intent.data?.toString() ?: intent.getStringExtra(Intent.EXTRA_TEXT) ?: return
        open(uri)
    }

    fun open(uri: String) {
        runCatching {
            val d = java.awt.Desktop.getDesktop()
            if (uri.startsWith("http", true) || uri.startsWith("mailto:", true)) d.browse(java.net.URI(uri))
            else DesktopFiles.fileOf(android.net.Uri.parse(uri))?.let { d.open(it) }
        }.onFailure {
            runCatching { Runtime.getRuntime().exec(arrayOf("rundll32", "url.dll,FileProtocolHandler", uri)) }
        }
    }
}
