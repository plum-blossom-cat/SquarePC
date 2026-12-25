/*
 * Desktop twin of the Android file: from Kyant0/backdrop's skikoMain source set
 * (https://github.com/Kyant0/AndroidLiquidGlass, Apache License 2.0).
 * Skia on the desktop has both render effects and runtime shaders, always.
 */
package dev.lelonio.square.ui.glass.backdrop

fun isRenderEffectSupported(): Boolean = true

fun isRuntimeShaderSupported(): Boolean = true
