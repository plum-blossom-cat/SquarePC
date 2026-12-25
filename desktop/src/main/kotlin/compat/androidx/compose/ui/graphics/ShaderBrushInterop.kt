package androidx.compose.ui.graphics

/** On Android, android.graphics.Shader is Compose's Shader; here it converts. */
fun ShaderBrush(shader: android.graphics.Shader): ShaderBrush = object : ShaderBrush() {
    override fun createShader(size: androidx.compose.ui.geometry.Size): Shader = shader.skia().asComposeShader()
}
