package android.view

import android.content.Context

/** Inflates the app's own layouts as far as the desktop needs: their root view's class. */
class LayoutInflater private constructor(private val context: Context) {
    fun inflate(resource: Int, root: ViewGroup?): View = inflate(resource, root, root != null)
    fun inflate(resource: Int, root: ViewGroup?, attach: Boolean): View {
        val name = runCatching {
            val cls = Class.forName("dev.lelonio.square.RTable")
            @Suppress("UNCHECKED_CAST")
            (cls.getMethod("getLayouts").invoke(cls.getField("INSTANCE").get(null)) as Array<String>)[resource and 0xffff]
        }.getOrNull()
        val xml = name?.let { LayoutInflater::class.java.getResourceAsStream("/layout/$it.xml")?.use { s -> s.readBytes().decodeToString() } } ?: ""
        val tag = Regex("<([A-Za-z][\\w.]*)").findAll(xml).map { it.groupValues[1] }.firstOrNull { it != "xml" } ?: ""
        return when {
            tag.endsWith("PlayerView") -> androidx.media3.ui.PlayerView(context)
            else -> View(context)
        }
    }
    companion object { @JvmStatic fun from(context: Context): LayoutInflater = LayoutInflater(context) }
}

/** An Android window: the desktop window keeps its own bars and flags. */
class Window {
    val decorView: View by lazy { View(null) }
    var attributes: WindowManager.LayoutParams = WindowManager.LayoutParams()
    var statusBarColor: Int = 0
    var navigationBarColor: Int = 0
    fun addFlags(flags: Int) {}
    fun clearFlags(flags: Int) {}
    fun setFlags(flags: Int, mask: Int) {}
    fun setSoftInputMode(mode: Int) {}
    fun setBackgroundDrawable(d: android.graphics.drawable.Drawable?) {}
}
