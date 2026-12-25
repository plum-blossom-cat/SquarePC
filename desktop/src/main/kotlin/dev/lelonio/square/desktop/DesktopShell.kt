// The Windows layout around the app's own pages: a sidebar for the places the
// phone's tab bar holds, and a now-playing bar along the bottom where the phone
// docks its mini player. Both drive the app through the same calls its own bar
// makes (see the hooks SquareApp hands over, patched in by tools/sync.py).
package dev.lelonio.square.desktop

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import dev.lelonio.square.ui.glass.liquidGlass
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Bold
import com.adamglin.phosphoricons.Fill
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.bold.MagnifyingGlass
import com.adamglin.phosphoricons.fill.Broadcast
import com.adamglin.phosphoricons.fill.House
import com.adamglin.phosphoricons.fill.MusicNotes
import com.adamglin.phosphoricons.fill.Pause
import com.adamglin.phosphoricons.fill.Play
import com.adamglin.phosphoricons.fill.SkipBack
import com.adamglin.phosphoricons.fill.SkipForward
import com.adamglin.phosphoricons.fill.SquaresFour
import com.adamglin.phosphoricons.regular.ArrowsOutSimple
import com.adamglin.phosphoricons.regular.CaretLeft
import com.adamglin.phosphoricons.regular.GearSix
import com.adamglin.phosphoricons.regular.Repeat
import com.adamglin.phosphoricons.regular.RepeatOnce
import com.adamglin.phosphoricons.regular.Shuffle
import com.adamglin.phosphoricons.regular.SpeakerHigh
import com.adamglin.phosphoricons.regular.SpeakerSlash
import dev.lelonio.square.R
import dev.lelonio.square.data.CatalogPlaylist
import dev.lelonio.square.ui.Routes
import dev.lelonio.square.ui.player.PlaybackState

object DesktopShell {
    /** The Windows build always lays the app out for a desktop. */
    const val active = true

    /** What SquareApp hands the shell on every composition: where it is, and how to move it. */
    class Hooks(
        val activeTab: String,
        val route: String?,
        val go: (String) -> Unit,
        val openList: (CatalogPlaylist) -> Unit,
        val openSettings: () -> Unit,
        val back: () -> Boolean,
        val query: String,
        val onQuery: (String) -> Unit,
        val playback: PlaybackState,
        val positionMs: State<Long>,
        val openPlayer: () -> Unit,
        val playerOpen: Boolean,
        val togglePlay: () -> Unit,
        val next: () -> Unit,
        val previous: () -> Unit,
        val seek: (Long) -> Unit,
        val playlists: List<CatalogPlaylist>,
        val spotify: Boolean,
        val accent: Color,
    )

    val hooks = mutableStateOf<Hooks?>(null)

    /** The glass as the listener set it (Settings, Glass), handed over by SquareApp. */
    val glass = mutableStateOf<dev.lelonio.square.ui.glass.GlassEffectConfig?>(null)

    /** How much larger than a phone's the whole interface is drawn. */
    const val UI_SCALE = 1.12f

    /** How wide the player docked on the right is: a phone's width, so it is laid out as one. */
    val PLAYER_WIDTH = 420.dp

    /**
     * The player, handed over by the desktop NowPlayingSheet while something is
     * playing, for the window to draw on the right.
     */
    val playerSlot = mutableStateOf<(@Composable () -> Unit)?>(null)

    /** How wide a page's list of songs reads best; the rest of the width is margin. */
    val LIST_WIDTH = 860.dp

    /** The margin either side of a list held to [LIST_WIDTH] on a page as wide as the window gives. */
    @Composable
    fun sideGutter(): androidx.compose.ui.unit.Dp {
        val width = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp.dp
        return ((width - LIST_WIDTH) / 2).coerceAtLeast(0.dp)
    }

    /** Whether the tab bar has slid away, because a page is being scrolled down. */
    val barHidden = mutableStateOf(false)

    /** When a page last scrolled, for the glass over the title bar to hold still meanwhile. */
    @Volatile var lastScrollAt = 0L

    /** The pages' scrolling, watched: down hides the tab bar, up brings it back. */
    val scrollWatcher = object : androidx.compose.ui.input.nestedscroll.NestedScrollConnection {
        override fun onPostScroll(
            consumed: androidx.compose.ui.geometry.Offset,
            available: androidx.compose.ui.geometry.Offset,
            source: androidx.compose.ui.input.nestedscroll.NestedScrollSource,
        ): androidx.compose.ui.geometry.Offset {
            // Up and down only: a shelf scrolled sideways says nothing.
            if (kotlin.math.abs(consumed.y) > kotlin.math.abs(consumed.x)) {
                lastScrollAt = System.currentTimeMillis()
                if (consumed.y < -1f) barHidden.value = true
                else if (consumed.y > 1f) barHidden.value = false
            }
            // Pulled past the top: the bar is back.
            if (available.y > 1f) barHidden.value = false
            return androidx.compose.ui.geometry.Offset.Zero
        }
    }

    private var lastBackAt = 0L

    /** Closes the view the player has open (set by the player). Escape's first job. */
    var closePlayerPanel: () -> Unit = {}

    /** Escape and the mouse's back button: the player's open view first, then the page. */
    fun backPressed(): Boolean {
        // One press, one step back, should a press ever arrive twice.
        val now = System.currentTimeMillis()
        if (now - lastBackAt < 300) return true
        lastBackAt = now
        if (playerPanelOpen.value) { closePlayerPanel(); return true }
        return androidx.activity.compose.DesktopBack.dispatch() || back()
    }

    /** Whether the player has a view open (lyrics, queue...), which it shows to its left. */
    val playerPanelOpen = mutableStateOf(false)

    fun attach(h: Hooks) { hooks.value = h }

    /** Escape and the mouse's back button, when no screen of the app took them. */
    fun back(): Boolean = hooks.value?.back?.invoke() ?: false
}

/**
 * Whether the window is in the light theme. Read from the configuration the
 * theme setting writes (ChosenTheme), which is what reaches the window's own
 * parts: the app's colour scheme is only set inside SquareApp.
 */
@Composable
fun deskLight(): Boolean =
    (androidx.compose.ui.platform.LocalConfiguration.current.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
        android.content.res.Configuration.UI_MODE_NIGHT_NO

// The window's ink, so the sidebar reads in the light theme as in the dark.
private val Ink: Color @Composable get() = if (deskLight()) Color(0xFF141417) else Color(0xFFF2F2F7)
private val InkDim: Color @Composable get() = Ink.copy(alpha = 0.62f)
private val Panel: Color @Composable get() = if (deskLight()) Color(0xFFF2F2F5) else Color(0xFF0E0E10)
private val Hover: Color @Composable get() = Ink.copy(alpha = 0.07f)

/**
 * The lit place in the sidebar: the glass tint's colour when one is chosen, as
 * the phone's tab bar lights its current tab, otherwise a white film.
 */
@Composable
private fun selectedPill(): Color {
    val g = chromeGlass()
    if (g.tintHue < 0f || g.tintStrength <= 0f) return Color.White.copy(alpha = 0.14f)
    return Color.hsv(g.tintHue % 360f, (0.85f * g.tintStrength).coerceIn(0f, 1f), 1f).copy(alpha = 0.16f + 0.14f * g.tintStrength)
}

/** How much of the window's width the floating sidebar takes, margins included. */
val SIDEBAR_SPACE = 260.dp

/** The phone's tab bar glass: the same material, tuned as SquareApp tunes it for its bar. */
@Composable
internal fun chromeGlass(): dev.lelonio.square.ui.glass.GlassEffectConfig {
    val set = DesktopShell.glass.value ?: dev.lelonio.square.ui.glass.LocalGlassEffectConfig.current
    // "Glass on the sidebar" off: the flat film, as the phone's bar goes flat.
    val base = if (set.navBarEnabled) set else set.copy(style = dev.lelonio.square.ui.glass.GlassStyle.TRANSPARENT)
    val defaults = dev.lelonio.square.ui.glass.GlassEffectConfig()
    fun scaled(tuned: Float, set: Float, default: Float) = (tuned * set / default).coerceIn(0f, 1f)
    return base.copy(
        lensHeight = scaled(0.60f, base.lensHeight, defaults.lensHeight),
        lensAmount = scaled(0.69f, base.lensAmount, defaults.lensAmount),
        surfaceTintColor = if (base.surfaceTintColor.isSpecified) base.surfaceTintColor
            else if (deskLight()) Color(0xFFF5F5F7) else Color.White,
        surfaceOpacity = scaled(if (deskLight()) 0.40f else 0.15f, base.surfaceOpacity, defaults.surfaceOpacity),
    )
}

/**
 * The places, as the phone's floating glass tab bar stood on its end: a pane of
 * the same glass floating at the left of the window, over the colours of what
 * is playing, with the page's place lit and the playlists under it.
 *
 * Drawn outside the layer it refracts ([backdrop], the window's), as the
 * title bar is: a pane inside the layer it samples would sample itself.
 */
@Composable
fun FloatingSidebar(backdrop: dev.lelonio.square.ui.glass.backdrop.Backdrop, modifier: Modifier = Modifier) {
    val h = DesktopShell.hooks.value ?: return
    val shape = RoundedCornerShape(30.dp)
    Column(
        modifier
            .liquidGlassPane(backdrop, shape)
            .padding(horizontal = 10.dp, vertical = 12.dp),
    ) {
        NavRow(PhosphorIcons.Fill.House, androidx.compose.ui.res.stringResource(R.string.home), h.activeTab == Routes.HOME && h.route != Routes.SEARCH && h.route != Routes.SETTINGS, h.accent) { h.go(Routes.HOME) }
        if (h.spotify) {
            NavRow(PhosphorIcons.Fill.SquaresFour, androidx.compose.ui.res.stringResource(R.string.tab_new), h.activeTab == Routes.NEW && h.route != Routes.SEARCH && h.route != Routes.SETTINGS, h.accent) { h.go(Routes.NEW) }
            NavRow(PhosphorIcons.Fill.Broadcast, androidx.compose.ui.res.stringResource(R.string.tab_radio), h.activeTab == Routes.RADIO && h.route != Routes.SEARCH && h.route != Routes.SETTINGS, h.accent) { h.go(Routes.RADIO) }
        }
        NavRow(PhosphorIcons.Fill.MusicNotes, androidx.compose.ui.res.stringResource(R.string.library), h.activeTab == Routes.LIBRARY && h.route != Routes.SEARCH && h.route != Routes.SETTINGS, h.accent) { h.go(Routes.LIBRARY) }
        NavRow(PhosphorIcons.Bold.MagnifyingGlass, androidx.compose.ui.res.stringResource(R.string.search), h.route == Routes.SEARCH, h.accent) { h.go(Routes.SEARCH) }

        if (h.playlists.isNotEmpty()) {
            Box(Modifier.padding(start = 12.dp, top = 18.dp, bottom = 6.dp)) {
                Text("PLAYLISTS", color = InkDim, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.2.sp)
            }
            LazyColumn(Modifier.weight(1f).clip(RoundedCornerShape(16.dp))) {
                items(h.playlists, key = { it.uri }) { list ->
                    PlaylistRow(list) { h.openList(list) }
                }
            }
        } else {
            Spacer(Modifier.weight(1f))
        }
        Spacer(Modifier.height(4.dp))
        NavRow(PhosphorIcons.Regular.GearSix, androidx.compose.ui.res.stringResource(R.string.settings), h.route == Routes.SETTINGS, h.accent) { h.openSettings() }
    }
}

/** A pane of the app's liquid glass over [backdrop]. */
@Composable
internal fun Modifier.liquidGlassPane(
    backdrop: dev.lelonio.square.ui.glass.backdrop.Backdrop,
    shape: androidx.compose.foundation.shape.CornerBasedShape,
): Modifier = this.liquidGlass(
    config = chromeGlass(),
    shape = shape,
    highlightAlpha = 0.3f,
    ownBackdrop = backdrop,
)

/** The search box, floating over the top of the search page as the sidebar floats beside it. */
@Composable
fun FloatingSearch(backdrop: dev.lelonio.square.ui.glass.backdrop.Backdrop, modifier: Modifier = Modifier) {
    val h = DesktopShell.hooks.value ?: return
    // Not over a view the player has opened across the pages.
    if (h.route != Routes.SEARCH || DesktopShell.playerPanelOpen.value) return
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    // The box's own text, handed on as it is typed: read back from the app, a
    // letter typed before the last one had come back was lost.
    var text by remember { mutableStateOf(h.query) }
    Row(
        modifier
            .widthIn(max = 560.dp)
            .fillMaxWidth()
            .height(SEARCH_HEIGHT)
            .liquidGlassPane(backdrop, RoundedCornerShape(percent = 50))
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(PhosphorIcons.Bold.MagnifyingGlass, null, tint = InkDim, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(12.dp))
        Box(Modifier.weight(1f)) {
            if (text.isEmpty()) Text(androidx.compose.ui.res.stringResource(R.string.search), color = InkDim, fontSize = 15.sp)
            BasicTextField(
                value = text,
                onValueChange = {
                    // A link pasted is opened, not searched for.
                    if (it.length > text.length + 1 && DesktopLinks.open(it)) {
                        text = ""
                        h.onQuery("")
                    } else {
                        text = it
                        h.onQuery(it)
                    }
                },
                singleLine = true,
                textStyle = TextStyle(color = Ink, fontSize = 15.sp),
                cursorBrush = SolidColor(Ink),
                modifier = Modifier.fillMaxWidth().focusRequester(focus),
            )
        }
    }
}

/** How tall the floating search box is; the search page keeps this much more room at its top. */
val SEARCH_HEIGHT = 48.dp

@Composable
private fun NavRow(icon: ImageVector, label: String, selected: Boolean, accent: Color, onClick: () -> Unit) {
    val hover = remember { MutableInteractionSource() }
    val hovered by hover.collectIsHoveredAsState()
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
            .clip(RoundedCornerShape(percent = 50))
            .background(if (selected) selectedPill() else if (hovered) Hover else Color.Transparent)
            .hoverable(hover)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = if (selected) accent else InkDim, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(14.dp))
        Text(label, color = if (selected) Ink else InkDim, fontSize = 14.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium)
    }
}

@Composable
private fun PlaylistRow(list: CatalogPlaylist, onClick: () -> Unit) {
    val hover = remember { MutableInteractionSource() }
    val hovered by hover.collectIsHoveredAsState()
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(if (hovered) Hover else Color.Transparent)
            .hoverable(hover)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        dev.lelonio.square.ui.components.Artwork(
            url = list.artworkUrl,
            title = list.name,
            modifier = Modifier.size(40.dp),
            corner = 6.dp,
            decodeSize = 40.dp,
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(list.name, color = Ink, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            list.subtitle?.takeIf { it.isNotBlank() }?.let {
                Text(it, color = InkDim, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/** Above the page while it is the search page: the phone types into its tab bar, here it is a box. */
@Composable
fun DesktopTopBar(modifier: Modifier = Modifier) {
    val h = DesktopShell.hooks.value ?: return
    val searching = h.route == Routes.SEARCH
    if (!searching) return
    Row(
        modifier.fillMaxWidth().background(Panel).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        run {
            val focus = remember { FocusRequester() }
            LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
            Row(
                Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.White.copy(alpha = 0.09f))
                    .padding(horizontal = 14.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(PhosphorIcons.Bold.MagnifyingGlass, null, tint = InkDim, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(10.dp))
                Box(Modifier.weight(1f)) {
                    if (h.query.isEmpty()) Text(androidx.compose.ui.res.stringResource(R.string.search), color = InkDim, fontSize = 14.sp)
                    BasicTextField(
                        value = h.query,
                        onValueChange = h.onQuery,
                        singleLine = true,
                        textStyle = TextStyle(color = Ink, fontSize = 14.sp),
                        cursorBrush = SolidColor(Ink),
                        modifier = Modifier.fillMaxWidth().focusRequester(focus),
                    )
                }
            }
        }
    }
}

@Composable
fun DesktopPlayerBar(player: Player?, modifier: Modifier = Modifier) {
    val h = DesktopShell.hooks.value ?: return
    val p = h.playback
    if (!p.hasItem || h.playerOpen) return
    Row(
        modifier
            .fillMaxWidth()
            .height(84.dp)
            .background(Panel)
            .border(width = 0.5.dp, color = Color.White.copy(alpha = 0.08f))
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // The song: opens the player, as the mini player does on the phone.
        Row(
            Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).clickable { h.openPlayer() }.padding(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            dev.lelonio.square.ui.components.Artwork(
                url = p.artworkUrl, title = p.title, modifier = Modifier.size(56.dp), corner = 8.dp, decodeSize = 56.dp,
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(p.title, color = Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(p.artist, color = InkDim, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        // The transport and the seek bar.
        Column(Modifier.weight(1.4f), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                SmallToggle(PhosphorIcons.Regular.Shuffle, p.shuffleEnabled, h.accent) {
                    player?.let { it.shuffleModeEnabled = !it.shuffleModeEnabled }
                }
                RoundButton(PhosphorIcons.Fill.SkipBack, 32.dp, enabled = p.hasPrevious || p.hasItem) { h.previous() }
                Box(
                    Modifier.size(40.dp).clip(CircleShape).background(Ink).clickable { h.togglePlay() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(if (p.wantsPlay) PhosphorIcons.Fill.Pause else PhosphorIcons.Fill.Play, null, tint = Color.Black, modifier = Modifier.size(18.dp))
                }
                RoundButton(PhosphorIcons.Fill.SkipForward, 32.dp, enabled = p.hasNext) { h.next() }
                SmallToggle(
                    if (p.repeatMode == Player.REPEAT_MODE_ONE) PhosphorIcons.Regular.RepeatOnce else PhosphorIcons.Regular.Repeat,
                    p.repeatMode != Player.REPEAT_MODE_OFF, h.accent,
                ) {
                    player?.let {
                        it.repeatMode = when (it.repeatMode) {
                            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                            else -> Player.REPEAT_MODE_OFF
                        }
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.widthIn(max = 640.dp)) {
                Text(clock(h.positionMs.value), color = InkDim, fontSize = 11.sp, modifier = Modifier.width(44.dp))
                dev.lelonio.square.ui.player.GlassProgressBar(
                    positionMs = h.positionMs,
                    durationMs = p.durationMs,
                    onSeek = h.seek,
                    accentColor = Ink,
                    trackColor = Ink.copy(alpha = 0.25f),
                    modifier = Modifier.weight(1f),
                )
                Text(clock(p.durationMs), color = InkDim, fontSize = 11.sp, modifier = Modifier.width(44.dp).padding(start = 8.dp))
            }
        }

        // Volume, and the player full size.
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
            var volume by remember(player) { mutableFloatStateOf(player?.volume ?: 1f) }
            var before by remember { mutableFloatStateOf(1f) }
            RoundButton(if (volume <= 0.001f) PhosphorIcons.Regular.SpeakerSlash else PhosphorIcons.Regular.SpeakerHigh, 30.dp) {
                if (volume > 0.001f) { before = volume; volume = 0f } else volume = before
                player?.volume = volume
            }
            SlimSlider(
                value = volume,
                onValueChange = { volume = it; player?.volume = it },
                modifier = Modifier.width(120.dp),
            )
            Spacer(Modifier.width(10.dp))
            RoundButton(PhosphorIcons.Regular.ArrowsOutSimple, 30.dp) { h.openPlayer() }
        }
    }
}

@Composable
private fun RoundButton(icon: ImageVector, size: androidx.compose.ui.unit.Dp, enabled: Boolean = true, onClick: () -> Unit) {
    val hover = remember { MutableInteractionSource() }
    val hovered by hover.collectIsHoveredAsState()
    Box(
        Modifier.size(size).clip(CircleShape)
            .background(if (hovered && enabled) Hover else Color.Transparent)
            .hoverable(hover)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, null, tint = if (enabled) Ink else Ink.copy(alpha = 0.35f), modifier = Modifier.size(size * 0.55f))
    }
}

@Composable
private fun SmallToggle(icon: ImageVector, on: Boolean, accent: Color, onClick: () -> Unit) {
    Box(Modifier.size(30.dp).clip(CircleShape).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = if (on) accent else InkDim, modifier = Modifier.size(17.dp))
    }
}

private fun clock(ms: Long): String {
    if (ms <= 0) return "0:00"
    val s = ms / 1000
    return if (s >= 3600) "%d:%02d:%02d".format(s / 3600, s / 60 % 60, s % 60) else "%d:%02d".format(s / 60, s % 60)
}

/** A thin bar that thickens under the pointer, like the seek bar beside it. */
@Composable
private fun SlimSlider(value: Float, onValueChange: (Float) -> Unit, modifier: Modifier = Modifier) {
    val hover = remember { MutableInteractionSource() }
    val hovered by hover.collectIsHoveredAsState()
    val change by rememberUpdatedState(onValueChange)
    val ink = Ink
    Box(
        modifier
            .height(24.dp)
            .hoverable(hover)
            .pointerInput(Unit) {
                detectTapGestures { change((it.x / size.width).coerceIn(0f, 1f)) }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures { c, _ -> change((c.position.x / size.width).coerceIn(0f, 1f)) }
            }
            .drawBehind {
                val Ink = ink
                val thick = (if (hovered) 6.dp else 4.dp).toPx()
                val y = size.height / 2f
                val r = androidx.compose.ui.geometry.CornerRadius(thick / 2f)
                drawRoundRect(Ink.copy(alpha = 0.25f), androidx.compose.ui.geometry.Offset(0f, y - thick / 2f),
                    androidx.compose.ui.geometry.Size(size.width, thick), r)
                drawRoundRect(Ink, androidx.compose.ui.geometry.Offset(0f, y - thick / 2f),
                    androidx.compose.ui.geometry.Size(size.width * value.coerceIn(0f, 1f), thick), r)
                if (hovered) drawCircle(Ink, radius = 6.dp.toPx(), center = androidx.compose.ui.geometry.Offset(size.width * value.coerceIn(0f, 1f), y))
            },
    )
}
