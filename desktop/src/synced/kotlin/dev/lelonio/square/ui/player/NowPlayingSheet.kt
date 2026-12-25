// Desktop twin of NowPlayingSheet.
//
// On a phone the player is a sheet that rises over the page. On Windows it is
// docked on the right of the window for as long as something is playing, and
// the window draws it there (see Main.kt): this hands the window the player,
// with everything SquareApp set up around it, instead of drawing it in place.
package dev.lelonio.square.ui.player

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.currentCompositionLocalContext
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.foundation.background
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import dev.lelonio.square.desktop.DesktopShell
import dev.lelonio.square.ui.glass.LocalGlassFrozen
import dev.lelonio.square.ui.glass.LocalGlassHeldWhileMoving

@Suppress("UNUSED_PARAMETER")
@Composable
fun NowPlayingSheet(
    progress: Animatable<Float, *>,
    background: @Composable () -> Unit,
    expandedContent: @Composable () -> Unit,
    /**
     * A new object each time SquareApp is composed (tools/sync.py passes it).
     *
     * The two lambdas above keep their identity when what they captured changes, so
     * nothing here ran again for a new song, and the window, which draws the player in
     * a composition of its own, was not told either: the title, the length and the
     * queue stayed the first song's. Until 2.13 the song's colour being eased in had
     * all of it composed again anyway, which hid this.
     */
    version: Any? = null,
) {
    // What is around this call — theme, ink, the player's glass — goes with
    // the player to where the window draws it.
    val locals by rememberUpdatedState(currentCompositionLocalContext)
    val backgroundNow by rememberUpdatedState(background)
    val contentNow by rememberUpdatedState(expandedContent)
    val versionNow = rememberUpdatedState(version)
    val player = remember {
        @Composable {
            // Except the configuration: the window gives the player its own,
            // a phone's width, upright (see Main.kt).
            val dock = androidx.compose.ui.platform.LocalConfiguration.current
            CompositionLocalProvider(locals) {
                CompositionLocalProvider(
                    androidx.compose.ui.platform.LocalConfiguration provides dock,
                    // The search box's room is the pages', not the player's.
                    dev.lelonio.square.desktop.DesktopInsets.LocalExtraTop provides 0.dp,
                ) {
                Box(Modifier.fillMaxSize()) {
                    // Its own ground comes in from nothing over its left edge,
                    // so it meets the window's (the same cover) without a seam.
                    Box(
                        Modifier
                            .fillMaxSize()
                            .graphicsLayer { compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen }
                            .drawWithContent {
                                drawContent()
                                // Docked only: open over the pages, a see-through edge
                                // showed the page under it.
                                if (DesktopShell.playerPanelOpen.value) return@drawWithContent
                                val fade = (120.dp.toPx() / size.width).coerceAtMost(0.5f)
                                drawRect(
                                    brush = androidx.compose.ui.graphics.Brush.horizontalGradient(
                                        0f to androidx.compose.ui.graphics.Color.Transparent,
                                        fade to androidx.compose.ui.graphics.Color.Black,
                                    ),
                                    blendMode = androidx.compose.ui.graphics.BlendMode.DstIn,
                                )
                            },
                    ) {
                        Fresh(versionNow) { backgroundNow() }
                        // The window's film (Main.kt WindowGround), so a light cover's
                        // player is no brighter than the window it is docked in.
                        Box(Modifier.fillMaxSize().background(dev.lelonio.square.desktop.windowFilm()))
                    }
                    CompositionLocalProvider(
                        LocalGlassEnabled provides true,
                        LocalPlayerSettled provides true,
                        LocalGlassFrozen provides { false },
                        LocalGlassHeldWhileMoving provides { false },
                    ) {
                        Fresh(versionNow) { contentNow() }
                    }
                }
                }
            }
        }
    }
    DisposableEffect(player) {
        DesktopShell.playerSlot.value = player
        onDispose {
            if (DesktopShell.playerSlot.value === player) {
                DesktopShell.playerSlot.value = null
                DesktopShell.playerPanelOpen.value = false
            }
        }
    }
}

/** Composes [content] again whenever [version] is another one. */
@Composable
private inline fun Fresh(version: androidx.compose.runtime.State<Any?>, content: @Composable () -> Unit) {
    version.value
    content()
}

/**
 * The phone's light mode while the voices are being separated, which there is
 * the graphics chip's work. Here it is the processor's: nothing is left out.
 */
@Composable
internal fun rememberLightPlayer(): Boolean = false
