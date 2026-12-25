// Font(R.font.x) on the desktop: the app's own font files, read from the build's resources.
package dev.lelonio.square.desktop.compat

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight

private val fontFiles: Array<String> by lazy {
    runCatching {
        val cls = Class.forName("dev.lelonio.square.RTable")
        @Suppress("UNCHECKED_CAST")
        cls.getMethod("getFonts").invoke(cls.getField("INSTANCE").get(null)) as Array<String>
    }.getOrElse { emptyArray() }
}

private val fontBytes = HashMap<String, ByteArray>()

fun ResFont(
    resId: Int,
    weight: FontWeight = FontWeight.Normal,
    style: FontStyle = FontStyle.Normal,
    variationSettings: FontVariation.Settings = FontVariation.Settings(weight, style),
): Font {
    val file = fontFiles.getOrNull(resId and 0xffff) ?: "inter.ttf"
    val bytes = synchronized(fontBytes) {
        fontBytes.getOrPut(file) {
            Font::class.java.getResourceAsStream("/font/$file")?.use { it.readBytes() } ?: ByteArray(0)
        }
    }
    return androidx.compose.ui.text.platform.Font(
        identity = "$file#${weight.weight}#${style.value}",
        data = bytes,
        weight = weight,
        style = style,
        variationSettings = variationSettings,
    )
}
