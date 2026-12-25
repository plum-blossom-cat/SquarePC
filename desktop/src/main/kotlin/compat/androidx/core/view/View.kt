// System bars belong to the phone; the desktop window has none to hide or colour.
package androidx.core.view

class WindowInsetsControllerCompat {
    var isAppearanceLightStatusBars: Boolean = false
    var isAppearanceLightNavigationBars: Boolean = false
    var systemBarsBehavior: Int = 0
    fun show(types: Int) {}
    fun hide(types: Int) {}
    companion object {
        const val BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE = 2
        const val BEHAVIOR_DEFAULT = 1
    }
}

class WindowInsetsCompat {
    object Type {
        @JvmStatic fun systemBars(): Int = 7
        @JvmStatic fun statusBars(): Int = 1
        @JvmStatic fun navigationBars(): Int = 2
        @JvmStatic fun ime(): Int = 8
    }
}

object WindowCompat {
    @JvmStatic fun getInsetsController(window: Any?, view: android.view.View?): WindowInsetsControllerCompat = WindowInsetsControllerCompat()
    @JvmStatic fun setDecorFitsSystemWindows(window: Any?, fits: Boolean) {}
    @JvmStatic fun enableEdgeToEdge(window: Any?) {}
}
