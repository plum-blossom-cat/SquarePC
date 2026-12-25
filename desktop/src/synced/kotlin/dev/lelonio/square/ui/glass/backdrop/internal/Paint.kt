/*
 * Desktop twin of the Android file: from Kyant0/backdrop's skikoMain source set
 * (https://github.com/Kyant0/AndroidLiquidGlass, Apache License 2.0).
 */
package dev.lelonio.square.ui.glass.backdrop.internal

import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.skiaPaint
import dev.lelonio.square.ui.glass.backdrop.RuntimeShader
import dev.lelonio.square.ui.glass.backdrop.asSkikoRuntimeShader
import org.jetbrains.skia.FilterBlurMode
import org.jetbrains.skia.MaskFilter

internal fun Paint.blur(radius: Float) {
    this.skiaPaint.maskFilter = if (radius > 0f) MaskFilter.makeBlur(FilterBlurMode.NORMAL, radius) else null
}

internal fun Paint.setRuntimeShader(runtimeShader: RuntimeShader?) {
    this.skiaPaint.shader = runtimeShader?.asSkikoRuntimeShader()?.makeShader()
}
