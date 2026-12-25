package dev.lelonio.square.desktop.compat

import android.content.Context

/** The one Context of the desktop app: the Application, set up by Main before any UI. */
object DesktopContext {
    @Volatile private var application: Context? = null
    val app: Context get() = application ?: object : Context() {}.also { application = it }
    fun install(app: Context) { application = app }

    /** The window, as the app's code sees it: the Activity that LocalContext and LocalView hold on Android. */
    val activity: android.app.Activity by lazy { WindowActivity() }
}

private class WindowActivity : android.app.Activity() {
    init { attachBaseContext(DesktopContext.app) }
    override val applicationContext: Context get() = DesktopContext.app
}

/** coil 2's ImageLoaderFactory, for the Application to provide its loader. */
interface ImageLoaderFactory {
    fun newImageLoader(): coil3.ImageLoader
}

/** coil 2's context.imageLoader. */
val Context.imageLoader: coil3.ImageLoader
    get() = coil3.SingletonImageLoader.get(coil3.PlatformContext.INSTANCE)
