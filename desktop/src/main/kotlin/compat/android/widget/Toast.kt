// Toasts on the desktop: shown by the window as a short message at the bottom (see Main.kt).
package android.widget

import android.content.Context
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow

class Toast private constructor(private val text: CharSequence, private val duration: Int) {
    fun show() { messages.tryEmit(Shown(text.toString(), if (duration == LENGTH_LONG) 3500L else 2000L)) }
    fun cancel() {}
    data class Shown(val text: String, val millis: Long)
    companion object {
        const val LENGTH_SHORT = 0
        const val LENGTH_LONG = 1
        private val messages = MutableSharedFlow<Shown>(extraBufferCapacity = 8)
        val shown: SharedFlow<Shown> get() = messages
        @JvmStatic fun makeText(context: Context?, text: CharSequence, duration: Int): Toast = Toast(text, duration)
        @JvmStatic fun makeText(context: Context, resId: Int, duration: Int): Toast = Toast(context.getString(resId), duration)
    }
}
