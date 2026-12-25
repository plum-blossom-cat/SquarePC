package android.graphics

import org.jetbrains.skia.ImageFilter

/** android.graphics.RenderEffect: a Skia image filter, as it is on the phone. */
class RenderEffect internal constructor(val filter: ImageFilter) {
    companion object {
        /** Android hands blur radii to Skia through this conversion. */
        internal fun sigma(radius: Float): Float = if (radius > 0f) 0.57735f * radius + 0.5f else 0f

        @JvmStatic
        fun createBlurEffect(radiusX: Float, radiusY: Float, edgeTreatment: Shader.TileMode): RenderEffect =
            RenderEffect(ImageFilter.makeBlur(sigma(radiusX), sigma(radiusY), edgeTreatment.skia(), null, null))

        @JvmStatic
        fun createBlurEffect(radiusX: Float, radiusY: Float, inputEffect: RenderEffect?, edgeTreatment: Shader.TileMode): RenderEffect =
            RenderEffect(ImageFilter.makeBlur(sigma(radiusX), sigma(radiusY), edgeTreatment.skia(), inputEffect?.filter, null))

        @JvmStatic
        fun createColorFilterEffect(colorFilter: ColorFilter): RenderEffect =
            RenderEffect(ImageFilter.makeColorFilter(colorFilter.skia(), null, null))

        @JvmStatic
        fun createColorFilterEffect(colorFilter: ColorFilter, renderEffect: RenderEffect?): RenderEffect =
            RenderEffect(ImageFilter.makeColorFilter(colorFilter.skia(), renderEffect?.filter, null))

        @JvmStatic
        fun createRuntimeShaderEffect(shader: RuntimeShader, uniformShaderName: String): RenderEffect =
            RenderEffect(ImageFilter.makeRuntimeShader(shader.builder, uniformShaderName, null))

        @JvmStatic
        fun createChainEffect(outer: RenderEffect, inner: RenderEffect): RenderEffect =
            RenderEffect(ImageFilter.makeCompose(outer.filter, inner.filter))

        @JvmStatic
        fun createBlendModeEffect(dst: RenderEffect, src: RenderEffect, blendMode: BlendMode): RenderEffect =
            RenderEffect(ImageFilter.makeBlend(blendMode.skia(), dst.filter, src.filter, null))

        @JvmStatic
        fun createOffsetEffect(offsetX: Float, offsetY: Float): RenderEffect =
            RenderEffect(ImageFilter.makeOffset(offsetX, offsetY, null, null))

        @JvmStatic
        fun createOffsetEffect(offsetX: Float, offsetY: Float, input: RenderEffect?): RenderEffect =
            RenderEffect(ImageFilter.makeOffset(offsetX, offsetY, input?.filter, null))

        @JvmStatic
        fun createShaderEffect(shader: Shader): RenderEffect =
            RenderEffect(ImageFilter.makeShader(shader.skia(), false, null))
    }
}
