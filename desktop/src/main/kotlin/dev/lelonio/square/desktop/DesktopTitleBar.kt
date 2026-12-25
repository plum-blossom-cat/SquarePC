// The window's title bar, drawn by the app instead of by Windows.
//
// The JetBrains runtime the app runs on can hand the top of the window to the
// app while keeping everything Windows does there: the minimise, maximise and
// close buttons (and the snap layouts on maximise), dragging, double-click to
// maximise, the frame and its rounded corners. The pages then draw up to the
// top of the window, as they draw under a phone's status bar, and the strip is
// a pane of glass over them (see Main.kt).
//
// Reached by reflection: the API is the runtime's own, not a library's. On any
// other runtime this does nothing and Windows draws its usual bar.
package dev.lelonio.square.desktop

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.lelonio.square.desktop.compat.DesktopLog
import java.lang.reflect.Method

object DesktopTitleBar {
    /** How tall the strip is: Windows' own caption buttons fit in it. */
    val HEIGHT = 40.dp

    /** The height the pages leave free at the top: [HEIGHT] once the strip is the app's, else nothing. */
    val height = mutableStateOf(0.dp)

    private var bar: Any? = null
    private var forceHitTest: Method? = null

    fun install(window: java.awt.Frame): Boolean {
        val done = runCatching {
            val decorations = Class.forName("java.awt.Window\$WindowDecorations")
            val titleBar = Class.forName("java.awt.Window\$CustomTitleBar")
            val instance = decorations.declaredConstructors.first().apply { isAccessible = true }.newInstance()
            val created = decorations.getDeclaredMethod("createCustomTitleBar").apply { isAccessible = true }
                .invoke(instance)
            titleBar.getDeclaredMethod("setHeight", Float::class.javaPrimitiveType).apply { isAccessible = true }
                // In the screen's pixels, not the window's: at 175% scaling the
                // bar came out at a little over half its height.
                .invoke(created, HEIGHT.value * DesktopShell.UI_SCALE * (window.graphicsConfiguration?.defaultTransform?.scaleY ?: 1.0).toFloat())
            val put = titleBar.getDeclaredMethod("putProperty", String::class.java, Any::class.java)
                .apply { isAccessible = true }
            // Light buttons, for the dark glass they sit on.
            put.invoke(created, "controls.dark", true)
            decorations.getDeclaredMethod("setCustomTitleBar", java.awt.Frame::class.java, titleBar)
                .apply { isAccessible = true }
                .invoke(instance, window, created)
            forceHitTest = titleBar.getDeclaredMethod("forceHitTest", Boolean::class.javaPrimitiveType)
                .apply { isAccessible = true }
            bar = created
            true
        }.getOrElse { e ->
            DesktopLog.write("W", "SquareWindow", "custom title bar unavailable, keeping Windows' own", e)
            false
        }
        if (done) {
            height.value = HEIGHT
            DesktopLog.write("I", "SquareWindow", "title bar is the app's", null)
        }
        return done
    }

    /**
     * Tells the runtime whether the pointer, now, is over the app (true) or over
     * the bar, for dragging and the rest (false). Only meaningful while a mouse
     * event is being handled.
     */
    fun pointerOverApp(app: Boolean) {
        val b = bar ?: return
        runCatching { forceHitTest?.invoke(b, app) }
    }
}

/** What a phone's status bar inset is, for the pages: the title bar's strip. */
object DesktopInsets {
    /** More room kept at the top of a subtree: the pages, while the search box floats there. */
    val LocalExtraTop = androidx.compose.runtime.compositionLocalOf { 0.dp }

    val top: Dp
        @androidx.compose.runtime.Composable get() = DesktopTitleBar.height.value + LocalExtraTop.current
    val statusBars: WindowInsets
        @androidx.compose.runtime.Composable get() = WindowInsets(top = top)
    @androidx.compose.runtime.Composable
    fun padding(): Modifier = Modifier.padding(top = top)
}
