// Placeholders for the video-output types the Player interface names. There is
// no video on the desktop yet; nothing here draws.
package android.view

import android.content.Context

open class Surface {
    constructor()
    constructor(texture: android.graphics.SurfaceTexture?)
    fun isValid(): Boolean = false
    companion object {
        const val CHANGE_FRAME_RATE_ONLY_IF_SEAMLESS = 0
        const val CHANGE_FRAME_RATE_ALWAYS = 1
        const val FRAME_RATE_COMPATIBILITY_DEFAULT = 0
    }
    fun release() {}
}
interface SurfaceHolder {
    fun getSurface(): Surface?
    fun getSurfaceFrame(): android.graphics.Rect = android.graphics.Rect()
    fun addCallback(cb: Callback)
    fun removeCallback(cb: Callback)
    interface Callback {
        fun surfaceCreated(holder: SurfaceHolder)
        fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int)
        fun surfaceDestroyed(holder: SurfaceHolder)
    }
}
open class View(context: Context? = null) {
    private val given = context
    val context: Context get() = given ?: dev.lelonio.square.desktop.compat.DesktopContext.activity
    open var isInEditMode: Boolean = false
    open var keepScreenOn: Boolean = false
    open fun post(r: Runnable): Boolean { javax.swing.SwingUtilities.invokeLater(r); return true }
    open fun postDelayed(r: Runnable, delay: Long): Boolean = android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(r, delay)
    open fun removeCallbacks(r: Runnable): Boolean = true
    open fun performHapticFeedback(type: Int): Boolean = false
    open fun performHapticFeedback(type: Int, flags: Int): Boolean = false
    open fun invalidate() {}
    open fun requestLayout() {}
    open val width: Int get() = 0
    open val height: Int get() = 0
    open val rootView: View get() = this
    open val display: Display? get() = Display()
    @JvmField var tag: Any? = null
    open val parent: Any? get() = null
    /** The window's corners are Windows' own, cut outside anything the app draws. */
    open val rootWindowInsets: WindowInsets? get() = null
    open fun clearFocus() {}
    open var isFocusable: Boolean = true
    open var isFocusableInTouchMode: Boolean = true
    open fun requestFocus(): Boolean = false
    open fun setBackgroundColor(color: Int) {}
    open var alpha: Float = 1f
    open var visibility: Int = VISIBLE
    companion object {
        const val VISIBLE = 0
        const val INVISIBLE = 4
        const val GONE = 8
    }
}
open class ViewGroup(context: Context? = null) : View(context) {
    open class LayoutParams(val width: Int, val height: Int) {
        companion object {
            const val MATCH_PARENT = -1
            const val WRAP_CONTENT = -2
        }
    }
    open fun addView(v: View?) {}
    open fun removeView(v: View?) {}
}
open class SurfaceView(context: Context? = null) : View(context) {
    fun getHolder(): SurfaceHolder = object : SurfaceHolder {
        override fun getSurface(): Surface? = null
        override fun addCallback(cb: SurfaceHolder.Callback) {}
        override fun removeCallback(cb: SurfaceHolder.Callback) {}
    }
}
open class TextureView(context: Context? = null) : View(context) {
    var surfaceTextureListener: SurfaceTextureListener? = null
    val surfaceTexture: android.graphics.SurfaceTexture? get() = null
    val isAvailable: Boolean get() = false
    interface SurfaceTextureListener {
        fun onSurfaceTextureAvailable(st: android.graphics.SurfaceTexture, w: Int, h: Int)
        fun onSurfaceTextureSizeChanged(st: android.graphics.SurfaceTexture, w: Int, h: Int)
        fun onSurfaceTextureDestroyed(st: android.graphics.SurfaceTexture): Boolean
        fun onSurfaceTextureUpdated(st: android.graphics.SurfaceTexture)
    }
}
class WindowInsets { fun getRoundedCorner(position: Int): RoundedCorner? = null }
class RoundedCorner private constructor(val radius: Int) {
    companion object { const val POSITION_TOP_LEFT = 0 }
}
class Display {
    val refreshRate: Float get() = 60f
    val displayId: Int get() = 0
    val mode: Mode get() = Mode()
    val supportedModes: Array<Mode> get() = arrayOf(Mode())
    class Mode {
        val refreshRate: Float get() = 60f
        val modeId: Int get() = 0
        val physicalWidth: Int get() = 1920
        val physicalHeight: Int get() = 1080
    }
    companion object { const val DEFAULT_DISPLAY = 0 }
}
interface WindowManager {
    val defaultDisplay: Display get() = Display()
    class LayoutParams {
        var preferredDisplayModeId: Int = 0
        companion object { const val FLAG_KEEP_SCREEN_ON = 128 }
    }
}
object HapticFeedbackConstants {
    const val CLOCK_TICK = 4
    const val CONFIRM = 16
    const val CONTEXT_CLICK = 6
    const val GESTURE_END = 13
    const val GESTURE_START = 12
    const val KEYBOARD_TAP = 3
    const val LONG_PRESS = 0
    const val REJECT = 17
    const val SEGMENT_FREQUENT_TICK = 27
    const val SEGMENT_TICK = 26
    const val TEXT_HANDLE_MOVE = 9
    const val TOGGLE_OFF = 22
    const val TOGGLE_ON = 21
    const val VIRTUAL_KEY = 1
    const val DRAG_START = 25
    const val GESTURE_THRESHOLD_ACTIVATE = 23
    const val GESTURE_THRESHOLD_DEACTIVATE = 24
    const val NO_HAPTICS = -1
}
open class KeyEvent(val action: Int, val keyCode: Int) {
    companion object {
        const val ACTION_DOWN = 0
        const val ACTION_UP = 1
        const val KEYCODE_MEDIA_PLAY = 126
        const val KEYCODE_MEDIA_PAUSE = 127
        const val KEYCODE_MEDIA_PLAY_PAUSE = 85
        const val KEYCODE_MEDIA_NEXT = 87
        const val KEYCODE_MEDIA_PREVIOUS = 88
        const val KEYCODE_HEADSETHOOK = 79
        const val KEYCODE_VOLUME_UP = 24
        const val KEYCODE_VOLUME_DOWN = 25
    }
}
