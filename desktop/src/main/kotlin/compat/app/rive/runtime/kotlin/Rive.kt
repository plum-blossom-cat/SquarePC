// Rive has no desktop JVM runtime; loading a file fails, and the stories carry on without their backgrounds.
package app.rive.runtime.kotlin

import android.content.Context

open class RiveAnimationView(context: Context, attrs: Any?) : android.view.View(context) {
    fun setRiveFile(
        file: app.rive.runtime.kotlin.core.File,
        artboardName: String? = null,
        animationName: String? = null,
        stateMachineName: String? = null,
        autoplay: Boolean = true,
        autoBind: Boolean = false,
        fit: app.rive.runtime.kotlin.core.Fit = app.rive.runtime.kotlin.core.Fit.CONTAIN,
        alignment: app.rive.runtime.kotlin.core.Alignment = app.rive.runtime.kotlin.core.Alignment.CENTER,
        loop: app.rive.runtime.kotlin.core.Loop = app.rive.runtime.kotlin.core.Loop.AUTO,
    ) {}
    fun play() {}
    fun pause() {}
    fun stop() {}
}
