// Android's share sheet, on Windows: what is shared goes on the clipboard, and
// the window says so. A file is shown in its folder.
package dev.lelonio.square.desktop.compat

import android.content.Context
import android.content.Intent
import java.awt.Toolkit
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.StringSelection
import java.awt.datatransfer.Transferable
import java.awt.datatransfer.UnsupportedFlavorException
import java.awt.image.BufferedImage

object DesktopShare {
    fun intent(context: Context, intent: Intent) {
        val text = intent.getStringExtra(Intent.EXTRA_TEXT)
        if (text != null) return text(context, text)
        @Suppress("DEPRECATION")
        val file = (intent.getParcelableExtra(Intent.EXTRA_STREAM) as? android.net.Uri)?.let(DesktopFiles::fileOf) ?: return
        runCatching { ProcessBuilder("explorer.exe", "/select,", file.absolutePath).start() }
    }

    fun text(context: Context, text: String) = copy(context, StringSelection(text), if (text.contains("://")) "Link copied" else "Copied")

    fun image(context: Context, bitmap: android.graphics.Bitmap) {
        val w = bitmap.width
        val h = bitmap.height
        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
        // Opaque: Windows' clipboard has no picture with see-through parts.
        val image = BufferedImage(w, h, BufferedImage.TYPE_INT_RGB).apply { setRGB(0, 0, w, h, pixels, 0, w) }
        copy(context, Picture(image), "Lyric picture copied: paste it anywhere")
    }

    private fun copy(context: Context, what: Transferable, said: String) {
        val done = runCatching { Toolkit.getDefaultToolkit().systemClipboard.setContents(what, null) }
            .onFailure { android.util.Log.w("SquareShare", "clipboard refused: $it") }.isSuccess
        if (done) android.widget.Toast.makeText(context, said, android.widget.Toast.LENGTH_SHORT).show()
    }

    private class Picture(private val image: BufferedImage) : Transferable {
        override fun getTransferDataFlavors() = arrayOf(DataFlavor.imageFlavor)
        override fun isDataFlavorSupported(flavor: DataFlavor) = flavor == DataFlavor.imageFlavor
        override fun getTransferData(flavor: DataFlavor): Any =
            if (isDataFlavorSupported(flavor)) image else throw UnsupportedFlavorException(flavor)
    }
}
