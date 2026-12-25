package dev.lelonio.square.desktop.compat

import java.io.File

/** Where the app keeps its things on Windows: %APPDATA%\Square (settings, library) and %LOCALAPPDATA%\Square (caches). */
object DesktopFiles {
    private val windows = System.getProperty("os.name").startsWith("Windows", true)

    val root: File by lazy {
        val base = System.getenv("APPDATA")?.takeIf { windows } ?: (System.getProperty("user.home") + "/.config")
        File(base, "Square").apply { mkdirs() }
    }
    val cacheRoot: File by lazy {
        val base = System.getenv("LOCALAPPDATA")?.takeIf { windows } ?: (System.getProperty("user.home") + "/.cache")
        File(base, "Square").apply { mkdirs() }
    }

    fun dir(name: String): File = File(root, name).apply { mkdirs() }
    fun cache(name: String): File = File(cacheRoot, name).apply { mkdirs() }

    fun fileOf(uri: android.net.Uri): File? = when (uri.scheme?.lowercase()) {
        "file" -> runCatching { File(java.net.URI(uri.toString())) }.getOrElse { File(uri.path ?: return null) }
        null -> File(uri.toString())
        else -> if (uri.toString().matches(Regex("^[A-Za-z]:[\\\\/].*"))) File(uri.toString()) else null
    }
}
