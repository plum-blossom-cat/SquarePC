// Draws the lyric cards to PNG files, to look at: gradlew :desktop:cardCheck --args="outFolder"
package dev.lelonio.square.ui.player

import java.io.File

fun main(args: Array<String>) {
    val out = File(args[0]).apply { mkdirs() }
    val cover = android.graphics.Bitmap.createBitmap(300, 300, android.graphics.Bitmap.Config.ARGB_8888)
    for (y in 0 until 300) for (x in 0 until 300) {
        cover.setPixel(x, y, android.graphics.Color.rgb(200 - y / 2, 60 + x / 3, 90 + (x + y) / 4))
    }
    fun save(name: String, card: android.graphics.Bitmap) {
        val image = java.awt.image.BufferedImage(card.width, card.height, java.awt.image.BufferedImage.TYPE_INT_RGB)
        val pixels = IntArray(card.width * card.height)
        card.getPixels(pixels, 0, card.width, 0, 0, card.width, card.height)
        image.setRGB(0, 0, card.width, card.height, pixels, 0, card.width)
        javax.imageio.ImageIO.write(image, "png", File(out, name))
    }
    val accent = android.graphics.Color.rgb(200, 70, 60)
    save("short.png", LyricCard.draw("A line somebody sings", "The Song", "The Artist", cover, accent))
    save("long.png", LyricCard.draw("Una riga molto più lunga, che va a capo parecchie volte, 君の名前を呼ぶ, और फिर से गाता हूँ", "A title far too long to fit beside the cover of the song", "Someone, Someone Else, Another", null, accent))
    println("cards in $out")
    kotlin.system.exitProcess(0)
}
