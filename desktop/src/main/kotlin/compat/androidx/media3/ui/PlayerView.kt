package androidx.media3.ui

import android.content.Context
import androidx.media3.common.Player

open class PlayerView(context: Context?) : android.view.View(context) {
    var player: Player? = null
    var useController: Boolean = false
    var resizeMode: Int = AspectRatioFrameLayout.RESIZE_MODE_FIT
    var keepContentOnPlayerReset: Boolean = false
    val videoSurfaceView: android.view.View? get() = null
    fun setShutterBackgroundColor(color: Int) {}
    fun hideController() {}
    fun showController() {}
}

object AspectRatioFrameLayout {
    const val RESIZE_MODE_FIT = 0
    const val RESIZE_MODE_FIXED_WIDTH = 1
    const val RESIZE_MODE_FIXED_HEIGHT = 2
    const val RESIZE_MODE_FILL = 3
    const val RESIZE_MODE_ZOOM = 4
}
