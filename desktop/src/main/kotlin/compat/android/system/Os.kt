package android.system

object Os {
    @JvmStatic fun symlink(target: String, link: String) {
        java.nio.file.Files.createSymbolicLink(java.nio.file.Paths.get(link), java.nio.file.Paths.get(target))
    }
    @JvmStatic fun mkfifo(path: String, mode: Int) { throw ErrnoException("mkfifo", 38) }
    @JvmStatic fun getenv(name: String): String? = System.getenv(name)
    @JvmStatic fun chmod(path: String, mode: Int) {}
}
class ErrnoException(val functionName: String, val errno: Int) : Exception("$functionName failed: $errno")
object OsConstants { const val PROT_READ = 1; const val PROT_WRITE = 2; const val ENOENT = 2; const val EACCES = 13; const val ENOSYS = 38; const val S_IRUSR = 256; const val S_IWUSR = 128 }
