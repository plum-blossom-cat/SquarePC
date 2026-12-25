/*
 * Desktop twin of the Android file: from Kyant0/backdrop's skikoMain source set
 * (https://github.com/Kyant0/AndroidLiquidGlass, Apache License 2.0).
 * The same AGSL source runs as a Skia runtime effect (AGSL is Skia's SkSL).
 */
package dev.lelonio.square.ui.glass.backdrop

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shader
import androidx.compose.ui.graphics.asComposeShader
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import org.intellij.lang.annotations.Language
import org.jetbrains.skia.RuntimeEffect
import org.jetbrains.skia.RuntimeShaderBuilder

fun RuntimeShader(@Language("AGSL") shaderString: String): RuntimeShader {
    val shader = RuntimeShaderBuilder(RuntimeEffect.makeForShader(shaderString))
    return SkikoRuntimeShader(shader)
}

fun RuntimeShader.asComposeShader(): Shader {
    return this.asSkikoRuntimeShader().makeShader().asComposeShader()
}

fun RuntimeShader.asSkikoRuntimeShader(): RuntimeShaderBuilder {
    return (this as SkikoRuntimeShader).shader
}

internal class SkikoRuntimeShader(val shader: RuntimeShaderBuilder) : RuntimeShader {
    override fun setFloatUniform(name: String, value: Float) = shader.uniform(name, value)
    override fun setFloatUniform(name: String, value1: Float, value2: Float) = shader.uniform(name, value1, value2)
    override fun setFloatUniform(name: String, value1: Float, value2: Float, value3: Float) =
        shader.uniform(name, value1, value2, value3)
    override fun setFloatUniform(name: String, value1: Float, value2: Float, value3: Float, value4: Float) =
        shader.uniform(name, value1, value2, value3, value4)
    override fun setFloatUniform(name: String, values: FloatArray) = shader.uniform(name, values)
    override fun setIntUniform(name: String, value: Int) = shader.uniform(name, value)
    override fun setIntUniform(name: String, value1: Int, value2: Int) = shader.uniform(name, value1, value2)
    override fun setIntUniform(name: String, value1: Int, value2: Int, value3: Int) =
        shader.uniform(name, value1, value2, value3)
    override fun setIntUniform(name: String, value1: Int, value2: Int, value3: Int, value4: Int) =
        shader.uniform(name, value1, value2, value3, value4)
    override fun setIntUniform(name: String, values: IntArray) =
        throw UnsupportedOperationException("Int array uniforms are not supported by Skia runtime shaders.")
    override fun setColorUniform(name: String, color: Color) {
        val srgb = color.convert(ColorSpaces.ExtendedSrgb)
        val a = srgb.alpha
        shader.uniform(name, srgb.red * a, srgb.green * a, srgb.blue * a, a)
    }
}

interface RuntimeShader {
    fun setFloatUniform(name: String, value: Float)
    fun setFloatUniform(name: String, value1: Float, value2: Float)
    fun setFloatUniform(name: String, value1: Float, value2: Float, value3: Float)
    fun setFloatUniform(name: String, value1: Float, value2: Float, value3: Float, value4: Float)
    fun setFloatUniform(name: String, values: FloatArray)
    fun setIntUniform(name: String, value: Int)
    fun setIntUniform(name: String, value1: Int, value2: Int)
    fun setIntUniform(name: String, value1: Int, value2: Int, value3: Int)
    fun setIntUniform(name: String, value1: Int, value2: Int, value3: Int, value4: Int)
    fun setIntUniform(name: String, values: IntArray)
    fun setColorUniform(name: String, color: Color)
}

/** The same shader as android.graphics.RuntimeShader (the desktop compat class). */
fun RuntimeShader.asAndroidRuntimeShader(): android.graphics.RuntimeShader = android.graphics.RuntimeShader(asSkikoRuntimeShader())
