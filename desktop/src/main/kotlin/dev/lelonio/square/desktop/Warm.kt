// What the first frame waits for and nothing else depends on, begun on threads of
// its own as the app starts: the graphics card's driver, Skia, Windows' fonts.
// Each is made once per process; whoever asks while it is being made waits for it
// rather than making another, so the order they finish in does not matter.
package dev.lelonio.square.desktop

import dev.lelonio.square.desktop.compat.NativeLibs
import kotlin.concurrent.thread

object Warm {
    fun start() {
        // Before Skia, which then finds this one where it asks Windows for the
        // effect compiler; see tools/shadercache. Without it Skia uses Windows' own.
        runCatching { NativeLibs.load("d3dcompiler_47") }
        warm("skia") {
            org.jetbrains.skiko.Library.load()
            org.jetbrains.skia.FontMgr.default.familiesCount
        }
        warm("fonts") { java.awt.Font("Segoe UI", java.awt.Font.PLAIN, 12).family }
    }

    /**
     * tools/build_startcache.py's run: the first frame is drawn, so the classes of the
     * other pages are read too, and the app ends, which is when Java writes them down.
     */
    fun train() {
        val list = System.getProperty("square.train") ?: return
        thread(name = "train") {
            var read = 0
            java.io.File(list).forEachLine { name ->
                runCatching { Class.forName(name, false, Warm::class.java.classLoader) }.onSuccess { read++ }
            }
            android.util.Log.i("SquareWindow", "trained on $read classes")
            Thread.sleep(3_000)
            kotlin.system.exitProcess(0)
        }
    }

    private fun warm(name: String, what: () -> Unit) {
        thread(name = "warm $name", isDaemon = true) { runCatching(what) }
    }

    /** Keeps the compiled effects from piling up over the years: updates bring new ones. */
    fun sweepEffects() = warm("sweep") {
        val folder = java.io.File(System.getenv("LOCALAPPDATA") ?: return@warm, "Square/shaders")
        val kept = folder.listFiles().orEmpty()
        if (kept.size > 2_000) kept.forEach { it.delete() }
    }
}
