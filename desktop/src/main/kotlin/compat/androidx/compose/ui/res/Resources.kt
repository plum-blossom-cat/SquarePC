// Android's resource functions, backed by the app's own res/ files shipped with the desktop build.
package androidx.compose.ui.res

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import dev.lelonio.square.desktop.compat.DesktopStrings
import org.xml.sax.InputSource
import androidx.compose.ui.graphics.toComposeImageBitmap

@Composable @ReadOnlyComposable
fun stringResource(id: Int): String { LocalConfiguration.current; return DesktopStrings.get(id) }

@Composable @ReadOnlyComposable
fun stringResource(id: Int, vararg formatArgs: Any): String { LocalConfiguration.current; return DesktopStrings.get(id, *formatArgs) }

@Composable @ReadOnlyComposable
fun pluralStringResource(id: Int, count: Int): String { LocalConfiguration.current; return DesktopStrings.plural(id, count) }

@Composable @ReadOnlyComposable
fun pluralStringResource(id: Int, count: Int, vararg formatArgs: Any): String { LocalConfiguration.current; return DesktopStrings.plural(id, count, *formatArgs) }

@Composable @ReadOnlyComposable
fun stringArrayResource(id: Int): Array<String> = DesktopStrings.array(id)

private fun rTable(getter: String): Array<String> = runCatching {
    val cls = Class.forName("dev.lelonio.square.RTable")
    @Suppress("UNCHECKED_CAST")
    cls.getMethod(getter).invoke(cls.getField("INSTANCE").get(null)) as Array<String>
}.getOrElse { emptyArray() }

private fun drawableName(id: Int): String? = rTable("getDrawables").getOrNull(id and 0xffff)

/** Resource type 6 in the generated R: launcher artwork (PNG). */
private fun rasterPath(id: Int): String? = when ((id ushr 16) and 0xff) {
    6 -> rTable("getMipmaps").getOrNull(id and 0xffff)?.let { "/mipmap/$it.png" }
    4 -> drawableName(id)?.let { n -> listOf("png", "webp", "jpg").map { "/drawable/$n.$it" }.firstOrNull { DesktopStrings::class.java.getResource(it) != null } }
    else -> null
}

@Composable
fun vectorResource(id: Int): ImageVector? {
    val density = LocalDensity.current
    return remember(id, density) {
        val name = drawableName(id) ?: return@remember null
        val stream = DesktopStrings::class.java.getResourceAsStream("/drawable/$name.xml") ?: return@remember null
        runCatching { stream.use { loadXmlImageVector(InputSource(it), density) } }.getOrNull()
    }
}

@Composable
fun painterResource(id: Int): Painter {
    val raster = remember(id) {
        rasterPath(id)?.let { path ->
            DesktopStrings::class.java.getResourceAsStream(path)?.use { s ->
                runCatching { androidx.compose.ui.graphics.painter.BitmapPainter(org.jetbrains.skia.Image.makeFromEncoded(s.readBytes()).toComposeImageBitmap()) }.getOrNull()
            }
        }
    }
    if (raster != null) return raster
    val v = vectorResource(id)
    return if (v != null) rememberVectorPainter(v) else remember { ColorPainter(androidx.compose.ui.graphics.Color.Transparent) }
}

@Composable @ReadOnlyComposable
fun colorResource(id: Int): androidx.compose.ui.graphics.Color = androidx.compose.ui.graphics.Color.Black

@Composable @ReadOnlyComposable
fun dimensionResource(id: Int): androidx.compose.ui.unit.Dp = androidx.compose.ui.unit.Dp(0f)
