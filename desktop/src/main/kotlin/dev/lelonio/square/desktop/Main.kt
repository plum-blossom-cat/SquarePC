// Square for Windows: the window. This is what MainActivity is on Android: it
// makes the Application, hands SquareApp its player, and shows it. Everything
// inside the window is the Android app's own Compose UI.
package dev.lelonio.square.desktop

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.height
import dev.lelonio.square.ui.glass.backdrop.backdrops.layerBackdrop
import dev.lelonio.square.ui.glass.backdrop.drawBackdrop
import dev.lelonio.square.ui.glass.backdrop.effects.blur
import dev.lelonio.square.ui.glass.backdrop.effects.vibrancy
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isBackPressed
import androidx.compose.ui.input.pointer.onPointerEvent
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import androidx.lifecycle.HasDefaultViewModelProviderFactory
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import dev.lelonio.square.SquareApplication
import dev.lelonio.square.desktop.compat.DesktopContext
import dev.lelonio.square.desktop.compat.DesktopLog
import dev.lelonio.square.desktop.playback.MainHost
import dev.lelonio.square.desktop.playback.QueuePlayer
import dev.lelonio.square.ui.MainActivity
import dev.lelonio.square.ui.SquareApp
import kotlin.reflect.KClass

fun main() {
    Thread.setDefaultUncaughtExceptionHandler { t, e -> DesktopLog.write("E", "Square", "uncaught on ${t.name}", e) }
    Warm.start()

    // One UI thread for the life of the app. AWT ends its event thread when no
    // window exists and starts a new one later; the player and every Handler
    // made before the window opened belong to the first, and were then used
    // from the second ("Player is accessed on the wrong thread"). A frame that
    // is never shown keeps the first one alive.
    val keeper = java.awt.Frame().apply { addNotify() }

    // "Same as Windows": the apps' light or dark setting, read once at start.
    runCatching {
        val light = com.sun.jna.platform.win32.Advapi32Util.registryGetIntValue(
            com.sun.jna.platform.win32.WinReg.HKEY_CURRENT_USER,
            "Software\\Microsoft\\Windows\\CurrentVersion\\Themes\\Personalize",
            "AppsUseLightTheme",
        ) == 1
        dev.lelonio.square.desktop.compat.DesktopStrings.setNight(!light)
    }

    val app = SquareApplication()
    DesktopContext.install(app)
    // The Application starts where Android would start it: before any UI, on the UI thread.
    javax.swing.SwingUtilities.invokeAndWait { app.onCreate() }
    coil3.SingletonImageLoader.setSafe { app.newImageLoader() }

    // The player SquareApp drives. The engines that make sound come behind it.
    // The player follows the source the listener chose (see DesktopService).
    val service = dev.lelonio.square.desktop.playback.DesktopService(app)
    javax.swing.SwingUtilities.invokeAndWait { service.start() }
    // Songs left queued last time carry on, as the phone's sticky download
    // service would; with nothing owed the queue looks once and stops.
    javax.swing.SwingUtilities.invokeLater { dev.lelonio.square.download.DownloadService.start(app) }
    val activity = MainActivity(app) { service.player.value }
    val owner = DesktopViewModels(app)

    application {
        // The whole of the screen above the taskbar. Maximised, the window
        // reached a little under the taskbar here, which hid the tab bar.
        val work = remember { java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment().maximumWindowBounds }
        // Opens maximised; restoring it gives a window of its own size in the
        // middle of the screen, rather than one as large as the screen again.
        val state = rememberWindowState(
            placement = androidx.compose.ui.window.WindowPlacement.Maximized,
            position = androidx.compose.ui.window.WindowPosition(
                (work.x + work.width * 0.075f).dp,
                (work.y + work.height * 0.075f).dp,
            ),
            size = DpSize((work.width * 0.85f).dp, (work.height * 0.85f).dp),
        )
        Window(
            onCloseRequest = ::exitApplication,
            title = "Square",
            state = state,
            icon = remember { windowIcon() },
            onPreviewKeyEvent = { event ->
                // Escape is the back button, and only ours: both halves of the
                // press are taken here, since Compose's own navigation also
                // reads Escape and stepped the page back a second time.
                if (event.key == Key.Escape) {
                    if (event.type == KeyEventType.KeyUp) DesktopShell.backPressed()
                    true
                } else {
                    false
                }
            },
        ) {
            // Everything a size up from a phone's: read from a desk, not a hand.
            val screen = androidx.compose.ui.platform.LocalDensity.current
            CompositionLocalProvider(
                androidx.compose.ui.platform.LocalDensity provides
                    androidx.compose.ui.unit.Density(screen.density * DesktopShell.UI_SCALE, screen.fontScale),
            ) {
            // The title bar is the app's own (see DesktopTitleBar): set before
            // the first frame is shown, where the runtime allows it.
            LaunchedEffect(Unit) { DesktopTitleBar.install(window) }
            // How long the start took, in the log: from Windows starting the process.
            LaunchedEffect(Unit) {
                androidx.compose.runtime.withFrameNanos { }
                androidx.compose.runtime.withFrameNanos { }
                val from = ProcessHandle.current().info().startInstant().orElse(null)
                if (from != null) {
                    val ms = java.time.Duration.between(from, java.time.Instant.now()).toMillis()
                    android.util.Log.i("SquareWindow", "first frame $ms ms after the start")
                }
                Warm.sweepEffects()
                Warm.train()
            }
            val titleBar = DesktopTitleBar.height.value
            val chromeBackdrop = dev.lelonio.square.ui.glass.backdrop.backdrops.rememberLayerBackdrop()
            Box(
                Modifier.fillMaxSize().background(Color(0xFF0E0E12))
                    // The mouse's back button, too.
                    .onPointerEvent(PointerEventType.Press) { e ->
                        if (e.buttons.isBackPressed) DesktopShell.backPressed()
                    }
                    // Over the title bar's strip the pointer belongs to the window
                    // (drag, double-click), everywhere else to the app.
                    .pointerInput(titleBar) {
                        val strip = titleBar.toPx()
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                                // Pressed or scrolled, not merely moved over: what waits
                                // for the app to be left alone waits for this.
                                if (event.type == PointerEventType.Scroll || event.changes.any { it.pressed }) {
                                    dev.lelonio.square.ui.perf.LastTouch.at = android.os.SystemClock.uptimeMillis()
                                }
                                val at = event.changes.firstOrNull()?.position ?: continue
                                DesktopTitleBar.pointerOverApp(at.y >= strip)
                            }
                        }
                    },
            ) {
              Box(
                  Modifier.fillMaxSize().then(
                      if (titleBar > 0.dp) {
                          Modifier.layerBackdrop(chromeBackdrop) {
                              System.currentTimeMillis() - DesktopShell.lastScrollAt < 160
                          }
                      } else Modifier,
                  ),
              ) {
                val player by service.player.collectAsState()
                // The playing cover's colours, under the whole window.
                dev.lelonio.square.ui.theme.ChosenTheme { WindowGround(Modifier.fillMaxSize()) }
                CompositionLocalProvider(LocalViewModelStoreOwner provides owner) {
                    dev.lelonio.square.ui.theme.ChosenTheme {
                        // The desktop layout: the app's pages, with its own glass tab bar
                        // floating over them, and the player docked on the right. A view
                        // the player opens (lyrics, queue...) slides over the pages.
                        Row(Modifier.fillMaxSize()) {
                        // What the floating sidebar floats over: the colours of what is
                        // playing, darkening into the pages beside it.
                        Spacer(Modifier.width(SIDEBAR_SPACE).fillMaxHeight())
                        BoxWithConstraints(Modifier.weight(1f).fillMaxHeight()) {
                            val slot = DesktopShell.playerSlot.value
                            val dock = if (slot != null) DesktopShell.PLAYER_WIDTH else 0.dp
                            val full = maxWidth
                            val tall = maxHeight
                            val panelOpen = slot != null && DesktopShell.playerPanelOpen.value
                            Row(Modifier.fillMaxSize()) {
                                BoxWithConstraints(
                                    Modifier.weight(1f).fillMaxHeight()
                                        .nestedScroll(DesktopShell.scrollWatcher)
                                        // The pointer near the foot of the pages brings the bar back.
                                        .onPointerEvent(PointerEventType.Move) { e ->
                                            val y = e.changes.firstOrNull()?.position?.y ?: return@onPointerEvent
                                            if (y > size.height - 96.dp.toPx()) DesktopShell.barHidden.value = false
                                        },
                                ) {
                                    val searching = DesktopShell.hooks.value?.route == dev.lelonio.square.ui.Routes.SEARCH
                                    CompositionLocalProvider(
                                        DesktopInsets.LocalExtraTop provides if (searching) SEARCH_HEIGHT + 12.dp else 0.dp,
                                    ) {
                                    Pages(maxWidth.value.toInt(), maxHeight.value.toInt()) {
                                        SquareApp(
                                            player = player,
                                            onPlay = { tracks, index, context, asContext, label, position ->
                                                activity.play(tracks, index, context, asContext, label, position)
                                            },
                                            onEnqueue = activity::enqueue,
                                            onEnqueueAll = activity::enqueueAll,
                                            link = DesktopLinks.link.value,
                                        )
                                    }
                                    }
                                }
                                if (dock > 0.dp) Spacer(Modifier.width(dock).fillMaxHeight())
                            }
                            if (slot != null) {
                                val width by androidx.compose.animation.core.animateDpAsState(
                                    if (panelOpen) full else DesktopShell.PLAYER_WIDTH,
                                    androidx.compose.animation.core.tween(260),
                                    label = "playerWidth",
                                )
                                Box(
                                    Modifier.align(Alignment.CenterEnd).width(width).fillMaxHeight()
                                        .clipToBounds(),
                                ) {
                                    Pages(DesktopShell.PLAYER_WIDTH.value.toInt(), tall.value.toInt(), portrait = true) { slot() }
                                }
                            }
                        }
                        }
                    }
                }
                Toasts(Modifier.align(Alignment.BottomCenter))
              }
              if (titleBar > 0.dp) TitleStrip(chromeBackdrop, titleBar)
              // The floating glass: the places on the left, and the search box over the
              // search page. Outside the window's layer, which is what they refract.
              dev.lelonio.square.ui.theme.ChosenTheme {
                  FloatingSidebar(
                      chromeBackdrop,
                      Modifier
                          .padding(start = 12.dp, end = 12.dp, top = titleBar + 6.dp, bottom = 14.dp)
                          .width(SIDEBAR_SPACE - 24.dp)
                          .fillMaxHeight(),
                  )
                  Row(Modifier.fillMaxWidth().padding(top = titleBar + 6.dp)) {
                      Spacer(Modifier.width(SIDEBAR_SPACE))
                      Box(Modifier.weight(1f).padding(horizontal = 24.dp), contentAlignment = Alignment.TopCenter) {
                          FloatingSearch(chromeBackdrop)
                      }
                      if (DesktopShell.playerSlot.value != null) Spacer(Modifier.width(DesktopShell.PLAYER_WIDTH))
                  }
              }
            }
            }
        }
    }
    keeper.dispose()
    kotlin.system.exitProcess(0)
}

/** The film over the window's colours, in the theme's direction. Shared with the docked player. */
@androidx.compose.runtime.Composable
internal fun windowFilm(): androidx.compose.ui.graphics.Brush =
    if (deskLight()) {
        androidx.compose.ui.graphics.Brush.verticalGradient(
            0f to Color.White.copy(alpha = 0.55f),
            0.5f to Color.White.copy(alpha = 0.62f),
            1f to Color.White.copy(alpha = 0.70f),
        )
    } else {
        androidx.compose.ui.graphics.Brush.verticalGradient(
            0f to Color.Black.copy(alpha = 0.38f),
            0.5f to Color.Black.copy(alpha = 0.48f),
            1f to Color.Black.copy(alpha = 0.62f),
        )
    }

/**
 * Under the whole window: the cover of what is playing, enlarged and blurred
 * the way the player's own background is, and darkened enough for the pages'
 * light ink to read on it. The pages, the sidebar's glass and the player all
 * sit on this one field, so the window is one colour, the record's.
 */
@androidx.compose.runtime.Composable
private fun WindowGround(modifier: Modifier) {
    val art = DesktopShell.hooks.value?.playback?.artworkUrl
    Box(modifier.background(if (deskLight()) Color(0xFFEDEDF0) else Color(0xFF0E0E12))) {
        androidx.compose.animation.Crossfade(art, animationSpec = androidx.compose.animation.core.tween<Float>(700), label = "windowGround") { shown ->
            if (shown != null) {
                dev.lelonio.square.ui.components.AmbientArtworkBackground(
                    artworkModel = shown,
                    tone = Color(0xFF15151A),
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        // A film over it, like the glass the phone's sheets are made of: enough
        // for the page's ink to read on (dark film for the dark theme, light for
        // the light), little enough for the colour to stay the window's.
        Box(Modifier.fillMaxSize().background(windowFilm()))
    }
}

/**
 * The window's title bar: a strip of the app's glass over the top of the pages,
 * with Windows' own buttons on it (drawn by Windows, at the right).
 */
@androidx.compose.runtime.Composable
private fun TitleStrip(backdrop: dev.lelonio.square.ui.glass.backdrop.backdrops.LayerBackdrop, height: androidx.compose.ui.unit.Dp) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(height)
            // The glass thins out towards its foot instead of stopping: a strip
            // that ended in an edge read as a bar laid over the page.
            .graphicsLayer { compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                drawRect(
                    brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                        0f to Color.Black,
                        0.35f to Color.Black,
                        0.55f to Color.Black.copy(alpha = 0.78f),
                        0.75f to Color.Black.copy(alpha = 0.38f),
                        0.9f to Color.Black.copy(alpha = 0.12f),
                        1f to Color.Transparent,
                    ),
                    blendMode = androidx.compose.ui.graphics.BlendMode.DstIn,
                )
            }
            .drawBackdrop(
                backdrop = backdrop,
                shape = { androidx.compose.ui.graphics.RectangleShape },
                effects = {
                    vibrancy()
                    blur(22.dp.toPx())
                },
                highlight = null,
                shadow = null,
                onDrawSurface = {
                    // A dark film, so the buttons read over a bright cover.
                    drawRect(Color(0xFF0B0B0D).copy(alpha = 0.38f))
                },
            ),
        contentAlignment = Alignment.CenterStart,
    ) {
        androidx.compose.foundation.layout.Row(
            Modifier.padding(start = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val icon = remember { windowIcon() }
            if (icon != null) {
                androidx.compose.foundation.Image(icon, null, Modifier.height(16.dp).width(16.dp))
                Spacer(Modifier.width(8.dp))
            }
            Text("Square", color = Color.White.copy(alpha = 0.72f), fontSize = 12.sp)
        }
    }
}

/**
 * What a phone's configuration would say for an area [w] by [h] dp: the pages
 * size themselves from it, so they are given the room they actually have.
 */
@androidx.compose.runtime.Composable
private fun Pages(w: Int, h: Int, portrait: Boolean = false, content: @androidx.compose.runtime.Composable () -> Unit) {
    val base = androidx.compose.ui.platform.LocalConfiguration.current
    val config = remember(base, w, h, portrait) {
        android.content.res.Configuration(base).apply {
            screenWidthDp = w
            screenHeightDp = h
            smallestScreenWidthDp = minOf(w, h)
            orientation = if (!portrait && w > h) android.content.res.Configuration.ORIENTATION_LANDSCAPE
            else android.content.res.Configuration.ORIENTATION_PORTRAIT
        }
    }
    CompositionLocalProvider(androidx.compose.ui.platform.LocalConfiguration provides config, content = content)
}

/** Android's toasts: a short line above the bottom of the window. */
@androidx.compose.runtime.Composable
private fun Toasts(modifier: Modifier) {
    var shown by remember { mutableStateOf<android.widget.Toast.Shown?>(null) }
    LaunchedEffect(Unit) {
        android.widget.Toast.shown.collect { t ->
            shown = t
            kotlinx.coroutines.delay(t.millis)
            if (shown === t) shown = null
        }
    }
    AnimatedVisibility(shown != null, modifier.padding(bottom = 96.dp), enter = fadeIn(), exit = fadeOut()) {
        Text(
            shown?.text.orEmpty(),
            color = Color.White,
            fontSize = 14.sp,
            modifier = Modifier
                .background(Color(0xE6303030), RoundedCornerShape(20.dp))
                .padding(horizontal = 18.dp, vertical = 10.dp),
        )
    }
}

private fun windowIcon(): androidx.compose.ui.graphics.painter.Painter? = runCatching {
    val bytes = SquareApplication::class.java.getResourceAsStream("/mipmap/ic_launcher.png")!!.use { it.readBytes() }
    androidx.compose.ui.graphics.painter.BitmapPainter(
        org.jetbrains.skia.Image.makeFromEncoded(bytes).toComposeImageBitmap(),
    )
}.getOrNull()


/**
 * ViewModels as Android makes them: a class taking the Application gets it
 * (AndroidViewModel), any other is made with no arguments.
 */
private class DesktopViewModels(private val app: android.app.Application) : ViewModelStoreOwner, HasDefaultViewModelProviderFactory {
    override val viewModelStore = ViewModelStore()
    override val defaultViewModelProviderFactory: ViewModelProvider.Factory = object : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: KClass<T>, extras: CreationExtras): T {
            val cls = modelClass.java
            val withApp = cls.constructors.firstOrNull { c ->
                c.parameterTypes.size == 1 && c.parameterTypes[0].isAssignableFrom(app.javaClass)
            }
            @Suppress("UNCHECKED_CAST")
            return (withApp?.newInstance(app) ?: cls.getDeclaredConstructor().newInstance()) as T
        }
    }
}
