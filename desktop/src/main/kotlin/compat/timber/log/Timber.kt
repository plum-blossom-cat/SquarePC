// Timber's API, writing to the desktop log.
package timber.log

import dev.lelonio.square.desktop.compat.DesktopLog

object Timber {
    open class Tree {
        open fun log(priority: Int, tag: String?, message: String, t: Throwable?) {}
    }
    class DebugTree : Tree()

    private val explicitTag = ThreadLocal<String?>()
    private fun tag(): String = explicitTag.get()?.also { explicitTag.remove() }
        ?: Throwable().stackTrace.firstOrNull { !it.className.startsWith("timber.") }?.className?.substringAfterLast('.')?.substringBefore('$') ?: "Square"

    private fun fmt(message: String?, args: Array<out Any?>): String =
        if (message == null) "" else if (args.isEmpty()) message else runCatching { message.format(*args) }.getOrDefault(message)

    @JvmStatic fun tag(tag: String): Timber { explicitTag.set(tag); return this }
    @JvmStatic fun plant(tree: Tree) {}
    @JvmStatic fun uprootAll() {}
    @JvmStatic val treeCount: Int get() = 0

    @JvmStatic fun v(message: String?, vararg args: Any?) { DesktopLog.write("V", tag(), fmt(message, args), null) }
    @JvmStatic fun v(t: Throwable?, message: String?, vararg args: Any?) { DesktopLog.write("V", tag(), fmt(message, args), t) }
    @JvmStatic fun v(t: Throwable?) { DesktopLog.write("V", tag(), "", t) }
    @JvmStatic fun d(message: String?, vararg args: Any?) { DesktopLog.write("D", tag(), fmt(message, args), null) }
    @JvmStatic fun d(t: Throwable?, message: String?, vararg args: Any?) { DesktopLog.write("D", tag(), fmt(message, args), t) }
    @JvmStatic fun d(t: Throwable?) { DesktopLog.write("D", tag(), "", t) }
    @JvmStatic fun i(message: String?, vararg args: Any?) { DesktopLog.write("I", tag(), fmt(message, args), null) }
    @JvmStatic fun i(t: Throwable?, message: String?, vararg args: Any?) { DesktopLog.write("I", tag(), fmt(message, args), t) }
    @JvmStatic fun i(t: Throwable?) { DesktopLog.write("I", tag(), "", t) }
    @JvmStatic fun w(message: String?, vararg args: Any?) { DesktopLog.write("W", tag(), fmt(message, args), null) }
    @JvmStatic fun w(t: Throwable?, message: String?, vararg args: Any?) { DesktopLog.write("W", tag(), fmt(message, args), t) }
    @JvmStatic fun w(t: Throwable?) { DesktopLog.write("W", tag(), "", t) }
    @JvmStatic fun e(message: String?, vararg args: Any?) { DesktopLog.write("E", tag(), fmt(message, args), null) }
    @JvmStatic fun e(t: Throwable?, message: String?, vararg args: Any?) { DesktopLog.write("E", tag(), fmt(message, args), t) }
    @JvmStatic fun e(t: Throwable?) { DesktopLog.write("E", tag(), "", t) }
    @JvmStatic fun wtf(message: String?, vararg args: Any?) { DesktopLog.write("A", tag(), fmt(message, args), null) }
    @JvmStatic fun wtf(t: Throwable?, message: String?, vararg args: Any?) { DesktopLog.write("A", tag(), fmt(message, args), t) }
}
