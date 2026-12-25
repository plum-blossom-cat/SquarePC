package dev.lelonio.square.desktop.compat

import java.io.File
import java.time.LocalTime

/** Where the app's log lines go on Windows. */
object DesktopLog {
    private val file: File? by lazy {
        runCatching {
            val dir = File(System.getenv("APPDATA") ?: System.getProperty("user.home"), "Square")
            dir.mkdirs()
            File(dir, "Square.log").also { if (it.length() > 4_000_000) it.writeText("") }
        }.getOrNull()
    }

    @Synchronized
    fun write(level: String, tag: String?, msg: String?, tr: Throwable?): Int {
        val line = buildString {
            append(LocalTime.now().toString().take(12)).append(' ').append(level).append('/')
            append(tag ?: "?").append(": ").append(msg ?: "")
            if (tr != null) append('\n').append(tr.stackTraceToString())
        }
        System.err.println(line)
        runCatching { file?.appendText(line + "\n") }
        return line.length
    }
}
