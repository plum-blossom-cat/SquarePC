package android.content.res

import java.util.Locale

class Configuration() {
    constructor(other: Configuration) : this() {
        uiMode = other.uiMode
        densityDpi = other.densityDpi
        fontScale = other.fontScale
        orientation = other.orientation
        screenWidthDp = other.screenWidthDp
        screenHeightDp = other.screenHeightDp
        locale = other.locale
    }

    @JvmField var uiMode: Int = UI_MODE_NIGHT_YES or UI_MODE_TYPE_NORMAL
    @JvmField var densityDpi: Int = 160
    @JvmField var fontScale: Float = 1f
    @JvmField var orientation: Int = ORIENTATION_LANDSCAPE
    @JvmField var screenWidthDp: Int = 1280
    @JvmField var screenHeightDp: Int = 840
    @JvmField var smallestScreenWidthDp: Int = 840
    @Deprecated("") @JvmField var locale: Locale = Locale.getDefault()

    fun setLocale(l: Locale?) { if (l != null) locale = l }
    val locales: android.os.LocaleList get() = android.os.LocaleList(locale)
    fun setLocales(list: android.os.LocaleList?) { if (list != null && !list.isEmpty) locale = list.get(0) }
    val isNightModeActive: Boolean get() = (uiMode and UI_MODE_NIGHT_MASK) == UI_MODE_NIGHT_YES

    companion object {
        const val UI_MODE_NIGHT_MASK = 0x30
        const val UI_MODE_NIGHT_UNDEFINED = 0
        const val UI_MODE_NIGHT_NO = 0x10
        const val UI_MODE_NIGHT_YES = 0x20
        const val UI_MODE_TYPE_MASK = 0x0f
        const val UI_MODE_TYPE_NORMAL = 1
        const val UI_MODE_TYPE_DESK = 2
        const val UI_MODE_TYPE_CAR = 3
        const val UI_MODE_TYPE_TELEVISION = 4
        const val UI_MODE_TYPE_WATCH = 6
        const val ORIENTATION_PORTRAIT = 1
        const val ORIENTATION_LANDSCAPE = 2
    }
}
