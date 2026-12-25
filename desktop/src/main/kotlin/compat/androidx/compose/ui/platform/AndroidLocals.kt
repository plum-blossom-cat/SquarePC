// The Android-only composition locals, provided by the desktop window (see Main.kt).
package androidx.compose.ui.platform

import android.content.Context
import android.content.res.Configuration
import android.view.View
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf

val LocalContext = staticCompositionLocalOf<Context> { dev.lelonio.square.desktop.compat.DesktopContext.activity }
val LocalConfiguration = compositionLocalOf { dev.lelonio.square.desktop.compat.DesktopStrings.configuration }
val LocalView = staticCompositionLocalOf<View> { View(dev.lelonio.square.desktop.compat.DesktopContext.activity) }

/** Moved to lifecycle-runtime-compose; Android's ui still re-exports it. */
val LocalLifecycleOwner get() = androidx.lifecycle.compose.LocalLifecycleOwner
