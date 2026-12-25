// Custom Tabs open the page in the default browser on Windows.
package androidx.browser.customtabs

import android.content.Context
import android.net.Uri

class CustomTabsIntent private constructor() {
    val intent: android.content.Intent = android.content.Intent()
    fun launchUrl(context: Context, url: Uri) { dev.lelonio.square.desktop.compat.DesktopIntents.open(url.toString()) }
    class Builder {
        fun setShowTitle(v: Boolean) = this
        fun setShareState(s: Int) = this
        fun setUrlBarHidingEnabled(v: Boolean) = this
        fun setColorScheme(s: Int) = this
        fun setDefaultColorSchemeParams(p: Any?) = this
        fun setStartAnimations(c: Context, a: Int, b: Int) = this
        fun setExitAnimations(c: Context, a: Int, b: Int) = this
        fun setEphemeralBrowsingEnabled(v: Boolean) = this
        fun build(): CustomTabsIntent = CustomTabsIntent()
    }
    companion object {
        const val SHARE_STATE_OFF = 2
        const val COLOR_SCHEME_DARK = 2
        const val COLOR_SCHEME_SYSTEM = 0
    }
}

class CustomTabColorSchemeParams private constructor() {
    class Builder {
        fun setToolbarColor(c: Int) = this
        fun setNavigationBarColor(c: Int) = this
        fun build(): CustomTabColorSchemeParams = CustomTabColorSchemeParams()
    }
}
