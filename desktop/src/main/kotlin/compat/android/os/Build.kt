// Android's Build, as seen from Windows: a recent Android, so the app takes its
// modern paths (runtime shaders, render effects), which Skia provides here.
package android.os

object Build {
    object VERSION {
        const val SDK_INT: Int = 35
        const val RELEASE: String = "15"
        const val CODENAME: String = "REL"
    }

    object VERSION_CODES {
        const val BASE = 1
        const val LOLLIPOP = 21
        const val LOLLIPOP_MR1 = 22
        const val M = 23
        const val N = 24
        const val N_MR1 = 25
        const val O = 26
        const val O_MR1 = 27
        const val P = 28
        const val Q = 29
        const val R = 30
        const val S = 31
        const val S_V2 = 32
        const val TIRAMISU = 33
        const val UPSIDE_DOWN_CAKE = 34
        const val VANILLA_ICE_CREAM = 35
        const val BAKLAVA = 36
        const val CUR_DEVELOPMENT = 10000
    }

    @JvmField val MANUFACTURER: String = "Microsoft"
    @JvmField val BRAND: String = "Windows"
    @JvmField val MODEL: String = System.getProperty("os.name") ?: "Windows"
    @JvmField val DEVICE: String = "pc"
    @JvmField val PRODUCT: String = "windows"
    @JvmField val HARDWARE: String = System.getProperty("os.arch") ?: "x86_64"
    // No Android release asset is for Windows, so the in-app updater finds none.
    @JvmField val SUPPORTED_ABIS: Array<String> = arrayOf("windows-x64")
    @JvmField val SUPPORTED_64_BIT_ABIS: Array<String> = arrayOf("x86_64")
    @JvmField val FINGERPRINT: String = "windows/desktop"
}
