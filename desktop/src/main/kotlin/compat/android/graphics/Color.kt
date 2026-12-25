package android.graphics

/** android.graphics.Color's static helpers. */
class Color {
    companion object {
        const val BLACK: Int = 0xFF000000.toInt()
        const val WHITE: Int = 0xFFFFFFFF.toInt()
        const val TRANSPARENT: Int = 0
        const val RED: Int = 0xFFFF0000.toInt()
        const val GREEN: Int = 0xFF00FF00.toInt()
        const val BLUE: Int = 0xFF0000FF.toInt()
        const val GRAY: Int = 0xFF888888.toInt()
        const val DKGRAY: Int = 0xFF444444.toInt()
        const val LTGRAY: Int = 0xFFCCCCCC.toInt()
        const val YELLOW: Int = 0xFFFFFF00.toInt()
        const val CYAN: Int = 0xFF00FFFF.toInt()
        const val MAGENTA: Int = 0xFFFF00FF.toInt()

        @JvmStatic fun alpha(c: Int): Int = (c ushr 24) and 0xff
        @JvmStatic fun red(c: Int): Int = (c shr 16) and 0xff
        @JvmStatic fun green(c: Int): Int = (c shr 8) and 0xff
        @JvmStatic fun blue(c: Int): Int = c and 0xff
        @JvmStatic fun rgb(r: Int, g: Int, b: Int): Int = argb(255, r, g, b)
        @JvmStatic fun argb(a: Int, r: Int, g: Int, b: Int): Int =
            ((a and 0xff) shl 24) or ((r and 0xff) shl 16) or ((g and 0xff) shl 8) or (b and 0xff)
        @JvmStatic fun rgb(r: Float, g: Float, b: Float): Int = argb(1f, r, g, b)
        @JvmStatic fun argb(a: Float, r: Float, g: Float, b: Float): Int =
            argb((a * 255f + 0.5f).toInt(), (r * 255f + 0.5f).toInt(), (g * 255f + 0.5f).toInt(), (b * 255f + 0.5f).toInt())
        @JvmStatic fun luminance(c: Int): Float {
            fun lin(v: Int): Double { val x = v / 255.0; return if (x <= 0.04045) x / 12.92 else Math.pow((x + 0.055) / 1.055, 2.4) }
            return (0.2126 * lin(red(c)) + 0.7152 * lin(green(c)) + 0.0722 * lin(blue(c))).toFloat()
        }
        @JvmStatic fun toArgb(color: Long): Int = (color ushr 32).toInt().takeIf { (color and 0x3f) != 0L }
            ?: (color ushr 32).toInt()

        @JvmStatic fun parseColor(colorString: String): Int {
            val s = colorString.trim()
            require(s.startsWith("#")) { "Unknown color" }
            val hex = s.substring(1)
            val v = hex.toLong(16)
            return when (hex.length) {
                6 -> (v or 0xFF000000L).toInt()
                8 -> v.toInt()
                else -> throw IllegalArgumentException("Unknown color")
            }
        }

        @JvmStatic fun colorToHSV(color: Int, hsv: FloatArray) = RGBToHSV(red(color), green(color), blue(color), hsv)

        @JvmStatic fun RGBToHSV(r: Int, g: Int, b: Int, hsv: FloatArray) {
            val rf = r / 255f
            val gf = g / 255f
            val bf = b / 255f
            val max = maxOf(rf, gf, bf)
            val min = minOf(rf, gf, bf)
            val d = max - min
            var h = when {
                d == 0f -> 0f
                max == rf -> 60f * (((gf - bf) / d) % 6f)
                max == gf -> 60f * (((bf - rf) / d) + 2f)
                else -> 60f * (((rf - gf) / d) + 4f)
            }
            if (h < 0f) h += 360f
            hsv[0] = h
            hsv[1] = if (max == 0f) 0f else d / max
            hsv[2] = max
        }

        @JvmStatic fun HSVToColor(hsv: FloatArray): Int = HSVToColor(255, hsv)

        @JvmStatic fun HSVToColor(alpha: Int, hsv: FloatArray): Int {
            val h = ((hsv[0] % 360f) + 360f) % 360f
            val s = hsv[1].coerceIn(0f, 1f)
            val v = hsv[2].coerceIn(0f, 1f)
            val c = v * s
            val x = c * (1 - kotlin.math.abs((h / 60f) % 2f - 1))
            val m = v - c
            val (r, g, b) = when {
                h < 60 -> Triple(c, x, 0f)
                h < 120 -> Triple(x, c, 0f)
                h < 180 -> Triple(0f, c, x)
                h < 240 -> Triple(0f, x, c)
                h < 300 -> Triple(x, 0f, c)
                else -> Triple(c, 0f, x)
            }
            return argb(alpha, ((r + m) * 255f + 0.5f).toInt(), ((g + m) * 255f + 0.5f).toInt(), ((b + m) * 255f + 0.5f).toInt())
        }
    }
}
