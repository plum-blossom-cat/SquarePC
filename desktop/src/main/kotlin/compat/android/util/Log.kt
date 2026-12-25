// Android's Log on Windows: to the console and to Square.log in the app's folder.
package android.util

import dev.lelonio.square.desktop.compat.DesktopLog

object Log {
    const val VERBOSE = 2
    const val DEBUG = 3
    const val INFO = 4
    const val WARN = 5
    const val ERROR = 6
    const val ASSERT = 7

    @JvmStatic @JvmOverloads fun v(tag: String?, msg: String?, tr: Throwable? = null): Int = DesktopLog.write("V", tag, msg, tr)
    @JvmStatic @JvmOverloads fun d(tag: String?, msg: String?, tr: Throwable? = null): Int = DesktopLog.write("D", tag, msg, tr)
    @JvmStatic @JvmOverloads fun i(tag: String?, msg: String?, tr: Throwable? = null): Int = DesktopLog.write("I", tag, msg, tr)
    @JvmStatic @JvmOverloads fun w(tag: String?, msg: String?, tr: Throwable? = null): Int = DesktopLog.write("W", tag, msg, tr)
    @JvmStatic fun w(tag: String?, tr: Throwable?): Int = DesktopLog.write("W", tag, null, tr)
    @JvmStatic @JvmOverloads fun e(tag: String?, msg: String?, tr: Throwable? = null): Int = DesktopLog.write("E", tag, msg, tr)
    @JvmStatic @JvmOverloads fun wtf(tag: String?, msg: String?, tr: Throwable? = null): Int = DesktopLog.write("A", tag, msg, tr)
    @JvmStatic fun isLoggable(tag: String?, level: Int): Boolean = level >= INFO
    @JvmStatic fun getStackTraceString(tr: Throwable?): String = tr?.stackTraceToString() ?: ""
}
