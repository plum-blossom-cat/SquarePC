package dev.lelonio.square.desktop.compat

import java.io.File

/**
 * System.loadLibrary for the app's own native code: the DLLs ship in the app's
 * resources folder (compose.application.resources.dir), which is not on
 * java.library.path.
 */
object NativeLibs {
    @JvmStatic fun load(name: String) {
        val dirs = listOfNotNull(
            System.getProperty("compose.application.resources.dir"),
            System.getProperty("square.native.dir"),
        )
        for (dir in dirs) {
            val f = File(dir, System.mapLibraryName(name))
            if (f.isFile) { System.load(f.absolutePath); return }
        }
        System.loadLibrary(name)
    }
}
