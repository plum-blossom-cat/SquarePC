package android.content.res

import dev.lelonio.square.desktop.compat.DesktopStrings

open class Resources {
    val configuration: Configuration get() = DesktopStrings.configuration
    /** The screen the window is on, in pixels, with Windows' display scale as the density. */
    val displayMetrics: android.util.DisplayMetrics get() = android.util.DisplayMetrics().also { m ->
        runCatching {
            val conf = java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment().defaultScreenDevice.defaultConfiguration
            val scale = conf.defaultTransform.scaleX.toFloat()
            val mode = conf.device.displayMode
            m.density = scale; m.scaledDensity = scale; m.densityDpi = (160 * scale).toInt()
            m.widthPixels = mode.width; m.heightPixels = mode.height
            m.xdpi = 160 * scale; m.ydpi = 160 * scale
        }
    }
    fun getString(id: Int): String = DesktopStrings.get(id)
    fun getString(id: Int, vararg args: Any?): String = DesktopStrings.get(id, *args)
    fun getText(id: Int): CharSequence = getString(id)
    fun getQuantityString(id: Int, quantity: Int): String = DesktopStrings.plural(id, quantity)
    fun getQuantityString(id: Int, quantity: Int, vararg args: Any?): String = DesktopStrings.plural(id, quantity, *args)
    fun getStringArray(id: Int): Array<String> = DesktopStrings.array(id)
    fun getColor(id: Int, theme: Theme?): Int = 0
    fun getDimension(id: Int): Float = 0f
    fun getDrawable(id: Int, theme: Theme?): android.graphics.drawable.Drawable? = null
    fun getBoolean(id: Int): Boolean = false
    fun getInteger(id: Int): Int = 0
    fun getIdentifier(name: String, defType: String, defPackage: String): Int = 0
    fun openRawResource(id: Int): java.io.InputStream = java.io.ByteArrayInputStream(ByteArray(0))
    class Theme
    class NotFoundException(msg: String? = null) : RuntimeException(msg)
    companion object {
        @JvmStatic fun getSystem(): Resources = system
        internal val system = Resources()
    }
}

class AssetManager {
    fun open(name: String): java.io.InputStream =
        AssetManager::class.java.getResourceAsStream("/assets/$name") ?: throw java.io.FileNotFoundException(name)
    fun list(path: String): Array<String> = emptyArray()
}

class TypedArray {
    fun getColor(index: Int, def: Int): Int = def
    fun recycle() {}
}
