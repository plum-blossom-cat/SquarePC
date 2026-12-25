package android.text.format

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object DateUtils {
    const val SECOND_IN_MILLIS = 1000L
    const val MINUTE_IN_MILLIS = 60_000L
    const val HOUR_IN_MILLIS = 3_600_000L
    const val DAY_IN_MILLIS = 86_400_000L
    const val WEEK_IN_MILLIS = 7 * DAY_IN_MILLIS
    const val YEAR_IN_MILLIS = 52 * WEEK_IN_MILLIS
    const val FORMAT_SHOW_TIME = 0x00001
    const val FORMAT_SHOW_WEEKDAY = 0x00002
    const val FORMAT_SHOW_YEAR = 0x00004
    const val FORMAT_NO_YEAR = 0x00008
    const val FORMAT_SHOW_DATE = 0x00010
    const val FORMAT_NO_MONTH_DAY = 0x00020
    const val FORMAT_ABBREV_MONTH = 0x10000
    const val FORMAT_ABBREV_ALL = 0x80000
    const val FORMAT_NUMERIC_DATE = 0x20000

    @JvmStatic fun formatDateTime(context: android.content.Context?, millis: Long, flags: Int): String {
        val locale = Locale.getDefault()
        val parts = mutableListOf<String>()
        if (flags and FORMAT_SHOW_WEEKDAY != 0) parts += "EEE,"
        if (flags and FORMAT_NUMERIC_DATE != 0) parts += "d/M" else {
            if (flags and FORMAT_NO_MONTH_DAY == 0) parts += "d"
            parts += if (flags and (FORMAT_ABBREV_MONTH or FORMAT_ABBREV_ALL) != 0) "MMM" else "MMMM"
        }
        if (flags and FORMAT_SHOW_YEAR != 0 && flags and FORMAT_NO_YEAR == 0) parts += "yyyy"
        if (flags and FORMAT_SHOW_TIME != 0) parts += "HH:mm"
        return DateTimeFormatter.ofPattern(parts.joinToString(" "), locale).format(Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()))
    }

    @JvmStatic fun getRelativeTimeSpanString(time: Long): CharSequence = getRelativeTimeSpanString(time, System.currentTimeMillis(), MINUTE_IN_MILLIS)
    @JvmStatic fun getRelativeTimeSpanString(time: Long, now: Long, minResolution: Long): CharSequence {
        val d = now - time
        return when {
            d < MINUTE_IN_MILLIS -> "just now"
            d < HOUR_IN_MILLIS -> "${d / MINUTE_IN_MILLIS} min ago"
            d < DAY_IN_MILLIS -> "${d / HOUR_IN_MILLIS} h ago"
            d < WEEK_IN_MILLIS -> "${d / DAY_IN_MILLIS} d ago"
            else -> formatDateTime(null, time, FORMAT_SHOW_DATE or FORMAT_ABBREV_MONTH)
        }
    }
    @JvmStatic fun isToday(millis: Long): Boolean =
        Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate() == java.time.LocalDate.now()
    @JvmStatic fun formatElapsedTime(seconds: Long): String =
        if (seconds >= 3600) "%d:%02d:%02d".format(seconds / 3600, seconds / 60 % 60, seconds % 60) else "%02d:%02d".format(seconds / 60, seconds % 60)
}

object Formatter {
    @JvmStatic fun formatShortFileSize(context: android.content.Context?, bytes: Long): String = format(bytes, 0)
    @JvmStatic fun formatFileSize(context: android.content.Context?, bytes: Long): String = format(bytes, 2)
    private fun format(bytes: Long, digits: Int): String {
        val units = arrayOf("B", "kB", "MB", "GB", "TB")
        var v = bytes.toDouble(); var i = 0
        while (v >= 1000 && i < units.lastIndex) { v /= 1000; i++ }
        val d = if (i == 0) 0 else if (v < 10) maxOf(digits, 1) else digits
        return "%.${d}f %s".format(Locale.getDefault(), v, units[i])
    }
}
