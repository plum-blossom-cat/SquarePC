package dev.lelonio.square.desktop.compat

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration

/**
 * Android's isSystemInDarkTheme: what the configuration says. The app's theme
 * setting (ChosenTheme) writes light or dark there, and "Same as Windows" is
 * Windows' own setting, read at start (Main.kt).
 */
@Composable
fun isSystemInDarkTheme(): Boolean =
    (LocalConfiguration.current.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
        android.content.res.Configuration.UI_MODE_NIGHT_YES
