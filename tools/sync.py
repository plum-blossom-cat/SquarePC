#!/usr/bin/env python3
"""Brings the Android app's own Kotlin into the desktop build.

Run from Square-Desktop:  python3 tools/sync.py

* Copies the Android sources listed in INCLUDE into desktop/src/synced/kotlin
  (generated: never edit there).
* A file at the same relative path under desktop/src/overrides replaces the
  Android one: the few files that talk to Android itself get a desktop twin.
* REWRITES are mechanical renames applied to every copied file (Coil 2 to
  Coil 3, and the like), so the UI code itself stays the Android app's own.
* Generates R.kt (strings, plurals, arrays, drawables, fonts) from the Android
  res/ folder and copies those resources into the desktop resources.
"""
import fnmatch
import pathlib
import re
import shutil
import xml.etree.ElementTree as ET

ROOT = pathlib.Path(__file__).resolve().parent.parent
ANDROID = ROOT.parent / "Square"
SRC = ANDROID / "app/src/main/java"
SRCS = [SRC, ANDROID / "innertube/src/main/java", ANDROID / "innertube/src/main/kotlin"]
RES = ANDROID / "app/src/main/res"
OUT = ROOT / "desktop/src/synced/kotlin"
OVR = ROOT / "desktop/src/overrides"
RES_OUT = ROOT / "desktop/src/synced/resources"

INCLUDE = [
    "dev/lelonio/square/*",
    "com/metrolist/innertube/*",
]
# Android-only, with nothing to port: the home-screen widget, the activity
# itself (Main.kt stands in for it) and phone-only display plumbing.
EXCLUDE = [
    "dev/lelonio/square/widget/SquareWidget.kt",
    "dev/lelonio/square/widget/WidgetGlass.kt",
    "dev/lelonio/square/ui/MainActivity.kt",
    "dev/lelonio/square/ui/TouchRefreshRate.kt",
    # The Android media-session service and the browse tree it serves to cars and
    # watches; the desktop host stands in (desktop/src/overrides/.../PlaybackService.kt).
    "dev/lelonio/square/playback/MediaBrowseTree.kt",
    # ExoPlayer's engines and their audio plumbing. The desktop players are in
    # desktop/src/main/kotlin/dev/lelonio/square/desktop/playback.
    "dev/lelonio/square/backend/youtube/YouTubeFadeController.kt",
    "dev/lelonio/square/backend/youtube/ChunkedDataSource.kt",
    "dev/lelonio/square/backend/youtube/PcmMixer.kt",
    "dev/lelonio/square/backend/youtube/MixerRateProcessor.kt",
    "dev/lelonio/square/backend/youtube/SkipFadePlayer.kt",
    "dev/lelonio/square/playback/PlayerReverb.kt",
    # Spotify through the official Web Playback SDK in a WebView (Widevine).
    "dev/lelonio/square/playback/websdk/WebSdkEngine.kt",
    "dev/lelonio/square/playback/websdk/WebSdkService.kt",
    "dev/lelonio/square/playback/websdk/WebSdkPlayer.kt",
    "dev/lelonio/square/playback/PlayNextPlayer.kt",
    "dev/lelonio/square/playback/BungeeAudioProcessor.kt",
    # Android Auto's covers and the sung line in the notification.
    "dev/lelonio/square/playback/CarArtworkPlayer.kt",
    "dev/lelonio/square/playback/LyricLineTicker.kt",
    # The voice separation on LiteRT; on ONNX Runtime in the override of VocalNet.kt.
    "dev/lelonio/square/playback/stems/VocalModel.kt",
]

REWRITES = [
    # Light or dark as the configuration says (the theme setting writes it), not
    # as the desktop's own isSystemInDarkTheme reads Windows directly.
    (r"(?<![\w.])isSystemInDarkTheme\(\)", "dev.lelonio.square.desktop.compat.isSystemInDarkTheme()"),
    # The window's own title bar is drawn inside it (desktop/DesktopTitleBar.kt),
    # and is to the pages what a phone's status bar is: room at the top they
    # draw under and keep their controls out of.
    (r"WindowInsets\.statusBars\b", "dev.lelonio.square.desktop.DesktopInsets.statusBars"),
    (r"\.(statusBarsPadding|systemBarsPadding)\(\)", ".then(dev.lelonio.square.desktop.DesktopInsets.padding())"),
    # Coil 2 (Android) to Coil 3 (multiplatform). The two Coil 2 names that have
    # no Coil 3 twin taking an android Context live in the compat package.
    (r"(?m)^import coil\.(imageLoader|ImageLoaderFactory)\s*$", ""),
    (r"(?m)^import coil\.request\.ImageRequest\s*$",
     "import coil3.request.ImageRequest\nimport coil3.request.crossfade\nimport coil3.request.transformations"),
    # AsyncImage draws through the desktop's smoother version (compat/desktop/ImageQuality.kt).
    (r"(?m)^import coil\.compose\.AsyncImage\s*$", ""),
    (r"\bimport coil\.", "import coil3."),
    (r"(?<![\w.])coil\.(request|size|decode|transform|memory|disk|compose)\.", r"coil3.\1."),
    # Android-only text style switch; the desktop has no font padding to turn off.
    (r"(?:[\w.]*\.)?PlatformTextStyle\(\s*includeFontPadding\s*=\s*(?:true|false)\s*,?\s*\)", "null"),
    # DialogProperties' Android-only window switch.
    (r",?\s*decorFitsSystemWindows\s*=\s*(?:true|false)", ""),
    # Android ships ICU under android.icu; the desktop uses ICU4J.
    (r"\bandroid\.icu\.", "com.ibm.icu."),
    # Font(R.font.x): Compose's own resource-id Font is Android-only; ResFont reads the file.
    (r"\b(?:androidx\.compose\.ui\.text\.font\.)?Font\((\s*)(?=(?:dev\.lelonio\.square\.)?R\.font\.)", r"ResFont(\1"),
    (r"ImageRequest\.Builder\([^()]*(?:\([^()]*\))?[^()]*\)", "ImageRequest.Builder(coil3.PlatformContext.INSTANCE)"),
    # Every file can draw android.graphics paints on the desktop canvas.
    (r"(?m)^(package [\w.]+)\s*$", r"\1\n\nimport dev.lelonio.square.desktop.compat.*"),
]


# Per-file edits, for the few places where the desktop must differ inside an
# otherwise shared file. Each pattern must match; a miss is reported.
PATCHES = {
    # No logcat on Windows, and looking for it held the start for a quarter of a
    # second; the app's log is Square.log.
    "dev/lelonio/square/diagnostics/Report.kt": [(r"(?m)^        record\(context\)\n", "")],
    # Settings that are the phone's and do nothing on Windows: keeping on after
    # the app is swiped away, Android's audio focus, the bottom bar's folding,
    # animated covers (no video engine yet), Android's own settings screens,
    # link handling and the permission list.
    "dev/lelonio/square/ui/settings/SettingsScreen.kt": [
        (r'if \(shown == SettingsPage\.Playback && "listening" in openGroups\) groupItem\("keep-playing"',
         r'if (shown == SettingsPage.Playback && "listening" in openGroups && !(dev.lelonio.square.desktop.DesktopShell.active && showSpotify)) groupItem("keep-playing"'),
        (r"(?s)(DownloadSwitch\(\n\s*label = stringResource\(R\.string\.keep_playing_on_close\),.*?stringResource\(R\.string\.keep_playing_on_close_note\),.*?\n\s*\)\n)",
         r"if (!dev.lelonio.square.desktop.DesktopShell.active) {\n\1}\n"),
        (r"(// player is ExoPlayer's, which handles focus as one whole\.\n\s*)if \(showSpotify\) \{",
         r"\1if (showSpotify && !dev.lelonio.square.desktop.DesktopShell.active) {"),
        (r'if \(shown == SettingsPage\.App && "appearance" in openGroups\) groupItem\("bar", Group\.APPEARANCE\)',
         r'if (shown == SettingsPage.App && "appearance" in openGroups && !dev.lelonio.square.desktop.DesktopShell.active) groupItem("bar", Group.APPEARANCE)'),
        (r'if \(shown == SettingsPage\.Playback\) groupHeading\(Group\.COVERS', r'if (shown == SettingsPage.Playback && !dev.lelonio.square.desktop.DesktopShell.active) groupHeading(Group.COVERS'),
        (r'"covers" in openGroups', r'"covers" in openGroups && !dev.lelonio.square.desktop.DesktopShell.active'),
        (r'if \(shown == SettingsPage\.App\) groupHeading\(Group\.SYSTEM', r'if (shown == SettingsPage.App && !dev.lelonio.square.desktop.DesktopShell.active) groupHeading(Group.SYSTEM'),
        (r'"system" in openGroups', r'"system" in openGroups && !dev.lelonio.square.desktop.DesktopShell.active'),
        (r'if \(shown == SettingsPage\.About\) groupHeading\(Group\.PERMISSIONS', r'if (shown == SettingsPage.About && !dev.lelonio.square.desktop.DesktopShell.active) groupHeading(Group.PERMISSIONS'),
        (r'"permissions" in openGroups', r'"permissions" in openGroups && !dev.lelonio.square.desktop.DesktopShell.active'),
        # Updates are Android packages: nothing a PC can install.
        (r'if \(shown == SettingsPage\.About\) item\("update"\)', r'if (shown == SettingsPage.About && !dev.lelonio.square.desktop.DesktopShell.active) item("update")'),
        # A PC on a cable has no Wi-Fi to wait for.
        (r"(?s)(\n(\s*)RowDivider\(\)\n\s*DownloadSwitch\(\n\s*label = stringResource\(R\.string\.download_wifi_only\),.*?\n\s*\)\n)",
         r"\n\2if (!dev.lelonio.square.desktop.DesktopShell.active) {\1\2}\n"),
    ],
    # No Android services on Windows: the queue runs in the app itself.
    "dev/lelonio/square/download/DownloadService.kt": [
        (r"(fun start\(context: Context\) \{\n)", r"\1            if (dev.lelonio.square.desktop.DesktopShell.active) {\n                (context.applicationContext as SquareApplication).downloadQueue.wake()\n                return\n            }\n"),
    ],
    "dev/lelonio/square/ui/settings/GlassSettings.kt": [
        # No playing bar on Windows: the player is docked.
        (r"(?s)(\n(\s*)SettingsDivider\(\)\n\s*GlassSwitch\(\n\s*label = stringResource\(R\.string\.glass_where_mini_player\),.*?\n\s*\)\n)",
         r"\n\2if (!dev.lelonio.square.desktop.DesktopShell.active) {\1\2}\n"),
    ],
    # The selected preset and sleep-timer chips: the label in the colour made
    # for the fill under it (white on a white fill was unreadable).
    "dev/lelonio/square/ui/player/PlayerPanel.kt": [
        (r"color = if \(selected\) GlassInk else GlassInkDim,", r"color = if (selected) MaterialTheme.colorScheme.onPrimary else GlassInkDim,"),
    ],
    # A selected filter chip as Windows apps draw one: filled, its label inverted.
    "dev/lelonio/square/ui/components/FilterChip.kt": [
        (r"val contentColor = if \(ink != Color\.Unspecified\) ink else base\.copy\(alpha = 0\.9f\)",
         r"val contentColor = if (dev.lelonio.square.desktop.DesktopShell.active && selected) (if (light) Color.White else Color.Black) else if (ink != Color.Unspecified) ink else base.copy(alpha = 0.9f)"),
        (r"val selectedColor = base\.copy\(alpha = if \(light\) 0\.1f else 0\.3f\)",
         r"val selectedColor = if (dev.lelonio.square.desktop.DesktopShell.active) base.copy(alpha = 0.9f) else base.copy(alpha = if (light) 0.1f else 0.3f)"),
    ],
    # The home header seated on the page's ground: on Windows the ground is
    # the window's (the cover's colours), so a fade from black was a band.
    "dev/lelonio/square/ui/home/HomeScreen.kt": [
        (r"0f to dev\.lelonio\.square\.ui\.theme\.pageGround\(\),\n(\s*)1f to Color\.Transparent,",
         r"0f to (if (dev.lelonio.square.desktop.DesktopShell.active) Color.Transparent else dev.lelonio.square.ui.theme.pageGround()),\n\g<1>1f to Color.Transparent,"),
    ],
    # The New page's cards at the size of a card, not of the window.
    "dev/lelonio/square/ui/browse/NewScreen.kt": [
        (r"val cardWidth = maxWidth - 68\.dp", r"val cardWidth = (maxWidth - 68.dp).let { if (dev.lelonio.square.desktop.DesktopShell.active) minOf(it, 520.dp) else it }"),
    ],
    # Desktop: the songs in a column of a readable width in the middle of the
    # page, rather than a title at one edge of the window and its menu at the
    # other. Padding rather than a narrower list, so the wheel scrolls it from
    # anywhere on the page.
    "dev/lelonio/square/ui/library/PlaylistScreen.kt": [
        # No video engine on Windows yet: a record's moving cover is left to the
        # phone, and its still is the header. (Asked for, it covered the still.)
        (r"motionUrl = state\.motionUrl\.takeIf \{ !offline \},", r"motionUrl = state.motionUrl.takeIf { !offline && !dev.lelonio.square.desktop.DesktopShell.active },"),
        (r"contentPadding = PaddingValues\(\n(\s*)top = collapsedHeight,\n",
         r"contentPadding = PaddingValues(\n\1start = dev.lelonio.square.desktop.DesktopShell.sideGutter(),\n\1end = dev.lelonio.square.desktop.DesktopShell.sideGutter(),\n\1top = collapsedHeight,\n"),
    ],
    # Desktop: the player as a window lays it out: the cover large and sharp on
    # the left with the song's controls under it, lyrics or the queue on the
    # right, and the row of views along the bottom.
    "dev/lelonio/square/ui/player/PlayerScreen.kt": [
        # The arrow at the top closes the open view: the docked player has no way down.
        (r"(?m)^( +)onCollapse = onCollapse,$",
         r"\1onCollapse = { if (panel != PlayerPanel.NONE) panel = PlayerPanel.NONE else onCollapse() },"),
        # The window docks the player on the right at a phone's width. Under the
        # cover and the controls it lays out a little of each view as cards
        # (desktop NowPlayingCards); a view opened from the row of buttons
        # (lyrics, queue, effects...) goes to the left of the player. See Main.kt
        # and the desktop NowPlayingSheet.
        (r"(?m)^(    val sideways = androidx\.compose\.ui\.platform\.LocalConfiguration\.current\.orientation ==\n        android\.content\.res\.Configuration\.ORIENTATION_LANDSCAPE\n)",
         r"\1    val desktopWide = dev.lelonio.square.desktop.DesktopShell.active\n"),
        # The cover laid across the top of the screen behind the controls is the
        # phone's; docked, the cover is a square in the column.
        (r"targetValue = if \(!sideways && !videoOn && \(canvas == null \|\| !canvasReady\)\) 1f else 0f,",
         r"targetValue = if (!desktopWide && !sideways && !videoOn && (canvas == null || !canvasReady)) 1f else 0f,"),
        # No video engine on the desktop yet: no button offering one.
        (r"visible = videoFileId != null && !panelOpen && !sideways,", r"visible = videoFileId != null && !panelOpen && !sideways && !desktopWide,"),
        # The row of buttons is pinned to the foot of the column, out of the scroll.
        (r"if \(!sideways\) \{\n(\s*)Spacer\(Modifier\.height\(14\.dp\)\)\n(\s*)tabsBlock\(\)",
         r"if (!sideways && !desktopWide) {\n\1Spacer(Modifier.height(14.dp))\n\2tabsBlock()"),
        (r"(?m)^(\s*)if \(sideways\) \{\n(\s*)Row\(Modifier\.fillMaxSize\(\)\) \{\n(\s*)Column\(\n(\s*)Modifier\n(\s*)\.weight\(0\.85f\)",
         r"""\1if (desktopWide) {
\1    val deskPanel = panel != PlayerPanel.NONE
\1    androidx.compose.runtime.SideEffect { dev.lelonio.square.desktop.DesktopShell.playerPanelOpen.value = deskPanel }
\1    androidx.compose.runtime.SideEffect { dev.lelonio.square.desktop.DesktopShell.closePlayerPanel = { panel = PlayerPanel.NONE } }
\1    // The cards' credits come with the song, not with opening the view.
\1    LaunchedEffect(state.mediaId) { onWantCredits(state.mediaId) }
\1    Row(Modifier.fillMaxSize()) {
\1        if (deskPanel) {
\1            Column(
\1                Modifier.weight(1f).fillMaxHeight().padding(start = 24.dp, bottom = 20.dp),
\1                horizontalAlignment = Alignment.CenterHorizontally,
\1            ) {
\1                Column(Modifier.widthIn(max = 860.dp).fillMaxWidth().weight(1f)) { stageBlock() }
\1            }
\1            Spacer(Modifier.width(24.dp))
\1        }
\1        Column(
\1            Modifier.width(dev.lelonio.square.desktop.DesktopShell.PLAYER_WIDTH).fillMaxHeight(),
\1            horizontalAlignment = Alignment.CenterHorizontally,
\1        ) {
\1            Column(
\1                Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
\1                horizontalAlignment = Alignment.CenterHorizontally,
\1            ) {
\1                dev.lelonio.square.ui.components.Artwork(
\1                    url = state.artworkUrl?.let { dev.lelonio.square.ui.components.spotifyLargeUrl(it) },
\1                    title = state.title,
\1                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp).fillMaxWidth().aspectRatio(1f),
\1                    corner = 16.dp,
\1                    decodeSize = dev.lelonio.square.desktop.DesktopShell.PLAYER_WIDTH,
\1                )
\1                controlsBlock()
\1                NowPlayingCards(
\1                    lyrics = lyrics,
\1                    lyricsLoading = lyricsLoading,
\1                    positionMs = positionMs,
\1                    showLyrics = panel != PlayerPanel.LYRICS,
\1                    onOpenLyrics = { panel = PlayerPanel.LYRICS },
\1                    queue = queue,
\1                    showQueue = panel != PlayerPanel.QUEUE,
\1                    onPlayQueueItem = onPlayQueueItem,
\1                    onOpenQueue = { panel = PlayerPanel.QUEUE },
\1                    artists = state.artists,
\1                    artistFallback = state.artist,
\1                    onOpenArtist = { uri, name -> onOpenUri(uri, name) },
\1                    credits = credits,
\1                    creditsLoading = creditsLoading,
\1                    showCredits = panel != PlayerPanel.INFO,
\1                    onOpenCredits = { panel = PlayerPanel.INFO },
\1                    modifier = Modifier.padding(horizontal = 16.dp).padding(top = 18.dp, bottom = 24.dp),
\1                )
\1            }
\1            Box(Modifier.padding(top = 8.dp, bottom = 12.dp)) { tabsBlock() }
\1        }
\1    }
\1} else if (sideways) {
\2Row(Modifier.fillMaxSize()) {
\3Column(
\4Modifier
\5.weight(0.85f)"""),
    ],
    # Desktop: a window is far wider than the cover is sharp. The cover is drawn
    # whole at the header's height, centred, over its own blurred copy, instead
    # of a strip of it enlarged across the whole width.
    "dev/lelonio/square/ui/components/HeroBackdrop.kt": [
        (r"Box\(Modifier\.fillMaxSize\(\)\.drawBehind \{ drawCropped\(shown\.cover, shown\.zoom\) \}\)",
         r"Box(Modifier.fillMaxSize().drawBehind { dev.lelonio.square.desktop.DesktopHero.draw(this, shown.cover, shown.blur, shown.zoom) { drawCropped(shown.cover, shown.zoom) } })"),
        (r"filterQuality = FilterQuality\.Low,", r"filterQuality = FilterQuality.Medium,"),
    ],
    # The Windows layout: the phone's tab bar (and the mini player docked in it)
    # gives way to the sidebar and the player bar, which are handed the app's own
    # navigation and transport here.
    "dev/lelonio/square/ui/SquareApp.kt": [
        # Nothing folds on a window: the phone's bar is not drawn there.
        (r"onFold = \{ tabBarScroll\.inline\(\) \},", r"onFold = { if (!dev.lelonio.square.desktop.DesktopShell.active) tabBarScroll.inline() },"),
        # A little higher off the window's foot than off a phone's.
        (r"\.padding\(bottom = navBar \+ 8\.dp\),",
         r".padding(bottom = navBar + if (dev.lelonio.square.desktop.DesktopShell.active) 18.dp else 8.dp),"),
        # The window lays the playing cover's colours under everything
        # (Main.kt WindowGround): the pages' own ground stands aside for it.
        (r"(?m)^    Box\(Modifier\.fillMaxSize\(\)\.background\(pageGround\(\)\)\)$",
         r"    if (!dev.lelonio.square.desktop.DesktopShell.active) Box(Modifier.fillMaxSize().background(pageGround()))"),
        # A window is not a phone turned on its side (which folds the bar for
        # good and hands the screen to video).
        (r"(    val landscape = androidx\.compose\.ui\.platform\.LocalConfiguration\.current\.orientation ==\n        android\.content\.res\.Configuration\.ORIENTATION_LANDSCAPE)\n",
         r"\1 &&\n        !dev.lelonio.square.desktop.DesktopShell.active\n"),
        (r"(?m)^(import androidx\.compose\.foundation\.layout\.widthIn)$", r"\1\nimport androidx.compose.foundation.layout.wrapContentWidth"),
        # Windows: the places live in the floating glass sidebar (desktop/DesktopShell.kt),
        # so the phone's floating tab bar is not drawn, nor the room kept for it.
        # The docked player is composed by the window: told of every new song. See the
        # desktop NowPlayingSheet.
        (r"(?m)^( +)NowPlayingSheet\(\n( +)progress = expand,", r"\1NowPlayingSheet(\n\2version = Any(),\n\2progress = expand,"),
        (r"(?m)^(\s*)FloatingTabBar\(", r"\1if (!dev.lelonio.square.desktop.DesktopShell.active) FloatingTabBar("),
        (r"bottom = barHeight \+ if \(playback\.hasItem\) MiniPlayerHeight else 0\.dp,",
         r"bottom = if (dev.lelonio.square.desktop.DesktopShell.active) 24.dp else barHeight + if (playback.hasItem) MiniPlayerHeight else 0.dp,"),
        # The phone's glass tab bar stays, narrower and centred over the pages;
        # its mini player does not, since the player is docked beside them.
        (r"\) -> Unit\)\? = if \(playback\.hasItem\) \{", r") -> Unit)? = if (playback.hasItem && !dev.lelonio.square.desktop.DesktopShell.active) {"),
        (r"(scrollConnection = tabBarScroll,\n(\s*)modifier = Modifier\n\s*)\.fillMaxWidth\(\)",
         r"\1.fillMaxWidth()\n\2    .wrapContentWidth(Alignment.CenterHorizontally)\n\2    .widthIn(max = if (dev.lelonio.square.desktop.DesktopShell.active) 600.dp else androidx.compose.ui.unit.Dp.Infinity)\n\2    .fillMaxWidth()"),
        (r"(?m)^(\s*val searching = route == Routes\.SEARCH)$(?=\n\n\s*// A link from outside)", r'''\1
                // Windows: the sidebar and the player bar drive the app through these
                // (see desktop/DesktopShell.kt); the phone's tab bar is not drawn.
                val desktopPlayerOpen by androidx.compose.runtime.remember {
                    androidx.compose.runtime.derivedStateOf { expand.value > 0.5f }
                }
                // Read here, so a change in the glass settings recomposes this
                // and reaches the window's own glass.
                val desktopGlass = glassConfig
                // Built here, in composition, not inside the SideEffect: what is
                // read in an effect is not watched, and the sidebar showed the
                // tab before last (the tab is set a beat after the route).
                val desktopBackend = (context.applicationContext as dev.lelonio.square.SquareApplication)
                    .preferences.backend.collectAsStateWithLifecycle().value
                val desktopHooks =
                        dev.lelonio.square.desktop.DesktopShell.Hooks(
                            activeTab = activeTab,
                            route = route,
                            go = { r ->
                                viewModel.clearPageHistory()
                                if (r == Routes.SEARCH) searchOpen = true
                                if (expand.value > 0f) scope.launch { expand.snapTo(0f) }
                                navController.switchTab(r)
                            },
                            openList = { list ->
                                if (expand.value > 0f) scope.launch { expand.snapTo(0f) }
                                openList(list)
                            },
                            openSettings = {
                                if (expand.value > 0f) scope.launch { expand.snapTo(0f) }
                                navController.openSettings()
                            },
                            back = {
                                if (expand.value > 0.5f) {
                                    scope.launch { expand.animateTo(0f, expandSpec) }
                                    true
                                } else if (navController.currentDestination?.route == Routes.SETTINGS) {
                                    navController.closeSettings()
                                    true
                                } else navController.popBackStack()
                            },
                            query = search.query,
                            onQuery = viewModel::onSearchQuery,
                            playback = playback,
                            positionMs = positionMs,
                            openPlayer = { scope.launch { expand.animateTo(1f, expandSpec) } },
                            playerOpen = desktopPlayerOpen,
                            togglePlay = {
                                if (remote != null) {
                                    val playing = remote?.playing == true
                                    onRemote { id -> if (playing) RemoteConnect.pause(id) else RemoteConnect.play(id) }
                                } else player?.togglePlay()
                            },
                            next = { if (remote != null) onRemote(RemoteConnect::next) else player?.seekToNextMediaItem() },
                            previous = { if (remote != null) onRemote(RemoteConnect::previous) else player?.seekToPrevious() },
                            seek = { ms -> player?.seekTo(ms) },
                            playlists = (state as? MainViewModel.UiState.Ready)?.playlists.orEmpty(),
                            spotify = desktopBackend == dev.lelonio.square.backend.BackendId.SPOTIFY,
                            accent = if (desktopBackend == dev.lelonio.square.backend.BackendId.SPOTIFY)
                                androidx.compose.ui.graphics.Color(0xFF1ED760) else androidx.compose.ui.graphics.Color(0xFFFF4E45),
                        )
                androidx.compose.runtime.SideEffect {
                    dev.lelonio.square.desktop.DesktopShell.glass.value = desktopGlass
                    dev.lelonio.square.desktop.DesktopShell.attach(desktopHooks)
                }'''),
        # The sidebar stays beside the settings, so a place in it is a way out of
        # them; and a click on Settings is never swallowed.
        (r"(// lets go now and would change the tab beneath them, closing them half way\.\n\s*)if \(currentDestination",
         r"\1if (!dev.lelonio.square.desktop.DesktopShell.active && currentDestination"),
        (r"if \(TabMotion\.moving && currentDestination\?\.route == Routes\.LIBRARY\) return",
         r"if (!dev.lelonio.square.desktop.DesktopShell.active && TabMotion.moving && currentDestination?.route == Routes.LIBRARY) return"),
        # The import's bubble: over the foot of the pages, no wider than it reads well.
        (r"(ImportBubble\((?:\n[^\n]*){3}\n\s*)modifier = Modifier\.padding\(horizontal = barMargin\),",
         r"\1modifier = if (dev.lelonio.square.desktop.DesktopShell.active) Modifier.fillMaxWidth().wrapContentWidth(Alignment.CenterHorizontally).widthIn(max = 420.dp).padding(bottom = 10.dp) else Modifier.padding(horizontal = barMargin),"),
        # No Android update to offer on a PC.
        (r"runCatching \{ updater\.check\(\) \}", r"if (!dev.lelonio.square.desktop.DesktopShell.active) runCatching { updater.check() }"),
        # Settings keeps the docked player on Windows: it is beside the page, not over it.
        (r"val chromeHidden = route == Routes\.SETTINGS\n", r"val chromeHidden = route == Routes.SETTINGS && !dev.lelonio.square.desktop.DesktopShell.active\n"),
    ],
    # A pause keeps the sound the speaker's buffer holds, at the level it was
    # written: here a level reaches only what is written after it (Android's
    # reaches what is waiting too). Raised from nothing at the play, the music
    # went on at full level and sank half a second later.
    "dev/lelonio/square/playback/AudioOutput.kt": [
        (r"(runCatching \{\n)(\s*)output\.setVolume\(0f\)\n\s*currentGain = 0f\n(\s*output\.play\(\)\n)",
         r"\1\2if (!stoppedHeld) {\n\2    output.setVolume(0f)\n\2    currentGain = 0f\n\2}\n\3"),
    ],
    # Importing into the Spotify library: Spotify may refuse it (403) to what the PC
    # signs in as. Offered only where it does not, rather than failing on every file.
    "dev/lelonio/square/data/SpotifyUploads.kt": [
        (r"(?m)^(    /\*\* How many files are on their way, or waiting to be\. \*/)$",
         r"    /** Whether Spotify last answered that this may not be done; asked again whenever the files are read. */\n"
         r"    var refused by androidx.compose.runtime.mutableStateOf(false)\n        private set\n\n\1"),
        (r"\}\.onFailure \{ (android\.util\.Log\.w\(TAG, \"uploaded files not read: \$\{it\.message\}\"\)) \}\.isSuccess",
         r'}.onSuccess { refused = false }.onFailure {\n            if (it.message.orEmpty().contains("403")) refused = true\n            \1\n        }.isSuccess'),
        (r"(getLong\(\"remaining_duration_ms\"\) \}\n\s*\})\.getOrNull\(\)",
         r'\1.onFailure { android.util.Log.w(TAG, "room for uploads not read: ${it.message}") }.getOrNull()'),
        (r"(?m)^(import android\.content\.Context)$", r"\1\nimport androidx.compose.runtime.getValue\nimport androidx.compose.runtime.setValue"),
    ],
    "dev/lelonio/square/ui/library/LibraryScreen.kt": [
        (r"CreateKind\.entries\.forEach \{ kind ->",
         "CreateKind.entries.filter { it != CreateKind.JAM && (it != CreateKind.IMPORT || !dev.lelonio.square.data.SpotifyUploads.refused) }.forEach { kind ->"),
    ],
    "dev/lelonio/square/ui/MainViewModel.kt": [
        (r"val canImport: Boolean get\(\) = (container\.activeBackend\.id == BackendId\.SPOTIFY && container\.spotifySignedIn)",
         r"val canImport: Boolean get() = importable && !SpotifyUploads.refused\n    private val importable: Boolean get() = \1"),
        (r"if \(canImport && awaitEngine\(\)\) readUploads\(\)", "if (importable && awaitEngine()) readUploads()"),
        (r"val online = canImport &&", "val online = importable &&"),
        # The covers found last time stay on screen, and saved, while they are looked
        # up again; and four are looked up at once, not one.
        (r"                _state\.value = it\n                keepLibrarySnapshot\(it\)\n",
         r"                val known = withKnownCovers(it)\n                _state.value = known\n                keepLibrarySnapshot(known)\n"),
        (r"(?m)^    private fun loadMissingCovers\(\) = viewModelScope\.launch \{$",
         r"""    /** The playlists Spotify's list gave no picture for, whatever is shown for them. */
    private var coverless = emptySet<String>()

    private fun withKnownCovers(ready: UiState.Ready): UiState.Ready {
        coverless = ready.playlists.filter { it.artworkUrl == null }.mapTo(HashSet()) { it.uri }
        val shown = (_state.value as? UiState.Ready)?.playlists.orEmpty().associate { it.uri to it.artworkUrl }
        return ready.copy(
            playlists = ready.playlists.map { if (it.artworkUrl == null) it.copy(artworkUrl = shown[it.uri]) else it },
        )
    }

    private fun loadMissingCovers() = viewModelScope.launch {"""),
        (r"it\.artworkUrl == null \|\| it\.artworkUrl\.startsWith\(\"content://\"\) \}\n        if \(missing",
         r"""it.artworkUrl == null || it.uri in coverless || it.artworkUrl.startsWith("content://") }\n        if (missing"""),
        (r"(?s)(\.sortedBy \{ order\[it\.uri\] \?: Int\.MAX_VALUE \}\n)            \.forEach \{ playlist ->\n(.*?)\?: return@forEach\n(.*?)(shownAt >= COVERS_SHOWN_EVERY_MS\) flush\(\)\n)            \}\n",
         r"""\1            .let { wanted ->
                val turns = kotlinx.coroutines.sync.Semaphore(4)
                coroutineScope {
                    wanted.forEach { playlist ->
                        launch {
                            turns.acquire()
                            try {
\2?: return@launch
\3\4                            } finally {
                                turns.release()
                            }
                        }
                    }
                }
            }
"""),
        # Spotify's shelves asked for with the library, not after it.
        (r"(        if \(snapshot == null\) _state\.value = UiState\.Loading\n)", r"\1        loadHomeShelves()\n"),
        (r"                // Spotify's own shelves, once there is a session to ask with\.\n                loadHomeShelves\(\)\n", ""),
        # Home as it was last read, shown while Spotify connects, as the library is
        # (LibrarySnapshot). Replaced by the answer; taken away if there is no session.
        (r"(?m)^(    private fun librarySnapshotFile\(\) = .*)$",
         r'''\1

    private fun homeSnapshotFile() = java.io.File(getApplication<SquareApplication>().filesDir, "home-snapshot.json")

    /** The saved shelves are on screen, and Spotify has not answered yet. */
    private var homeFromSnapshot = false

    private suspend fun showHomeSnapshot() {
        if (_homeShelves.value.isNotEmpty()) return
        val kept = withContext(Dispatchers.IO) {
            val file = homeSnapshotFile()
            if (System.currentTimeMillis() - file.lastModified() > HOME_SNAPSHOT_MS) return@withContext null
            runCatching {
                kotlinx.serialization.json.Json { ignoreUnknownKeys = true }
                    .decodeFromString<List<HomeShelf>>(file.readText())
            }.getOrNull()
        }
        if (!kept.isNullOrEmpty() && _homeShelves.value.isEmpty()) {
            homeFromSnapshot = true
            _homeShelves.value = kept
            android.util.Log.i(TAG, "home: ${kept.size} shelves from last time")
        }
    }

    private suspend fun keepHomeSnapshot(shelves: List<HomeShelf>) = withContext(Dispatchers.IO) {
        runCatching { homeSnapshotFile().writeText(kotlinx.serialization.json.Json.encodeToString(shelves)) }
    }'''),
        (r"(        val snapshot = readLibrarySnapshot\(\)\n        _state\.value = snapshot \?: UiState\.Connecting\n)",
         r"\1        if (snapshot != null) showHomeSnapshot()\n"),
        (r"(            // No session, so Spotify's shelves are not coming from this load\.\n)",
         r"\1            if (homeFromSnapshot) {\n                homeFromSnapshot = false\n                _homeShelves.value = emptyList()\n            }\n"),
        (r"(gateway\"\)\n            )(_homeShelves\.value = shelves\n)",
         r"\1homeFromSnapshot = false\n            \2            viewModelScope.launch { keepHomeSnapshot(shelves) }\n"),
        (r"(?m)^(        librarySnapshotFile\(\)\.delete\(\))$",
         r"\1\n        homeShelvesJob?.cancel()\n        homeSnapshotFile().delete()\n        homeFromSnapshot = false\n        _homeShelves.value = emptyList()"),
        (r"(?m)^(        const val ENGINE_TIMEOUT_MS = 30_000L)$",
         r"\1\n\n        /** Older than this, a saved Home is not worth showing. */\n        const val HOME_SNAPSHOT_MS = 7 * 24 * 3_600_000L"),
    ],
    "dev/lelonio/square/data/SpotifyHome.kt": [
        (r"(?m)^data class HomeShelf\(", "@kotlinx.serialization.Serializable\ndata class HomeShelf("),
    ],
    # A Coil 2 fetcher of Android bitmaps, on Coil 3's.
    "dev/lelonio/square/ui/components/DrawnCover.kt": [
        (r"(?m)^import android\.net\.Uri$", "import coil3.Uri\nimport coil3.asImage"),
        (r"(?m)^import android\.graphics\.drawable\.BitmapDrawable\n", ""),
        (r"import coil3\.fetch\.DrawableResult", "import coil3.fetch.ImageFetchResult"),
        (r"DrawableResult\(BitmapDrawable\(options\.context\.resources, bitmap\), isSampled = false, DataSource\.MEMORY\)",
         "ImageFetchResult(bitmap.skia.asImage(), isSampled = false, dataSource = DataSource.MEMORY)"),
    ],
    # Signing in on a computer means switching to the browser and often typing a
    # password: two minutes was too short. Ten.
    "dev/lelonio/square/auth/SpotifyOAuth.kt": [
        (r"const val REDIRECT_TIMEOUT_MS = 2 \* 60 \* 1000", "const val REDIRECT_TIMEOUT_MS = 10 * 60 * 1000"),
    ],
    # The engine's DLL ships in the app's resources folder.
    "dev/lelonio/square/nativecore/NativeBridge.kt": [
        (r'System\.loadLibrary\("squarecore"\)', 'dev.lelonio.square.desktop.compat.NativeLibs.load("squarecore")'),
    ],
    # A desktop window is several phone-widths wide: YouTube's pictures at their largest.
    "dev/lelonio/square/backend/youtube/Thumbnails.kt": [
        (r"const val COVER_SIZE = 720", "const val COVER_SIZE = 1200"),
    ],
    "dev/lelonio/square/backend/youtube/YouTubeBackend.kt": [
        (r"private const val HERO_SIZE = 1200", "private const val HERO_SIZE = 2560"),
    ],
    # The Android app's releases are APKs; Windows builds come from elsewhere.
    "dev/lelonio/square/update/Updater.kt": [
        (r"(private (?:suspend )?fun latestRelease\(\)[^{]*\{)", r'\1\n        if (System.getProperty("square.updates") == null) return null'),
    ],
    "dev/lelonio/square/playback/Stretcher.kt": [
        (r'System\.loadLibrary\("spotstretch"\)', 'dev.lelonio.square.desktop.compat.NativeLibs.load("spotstretch")'),
    ],
    # The menus' place: from the window's measure to the page's (DesktopMenus.kt),
    # and as wide as asked (the library's Create menu is wider than the rest).
    "dev/lelonio/square/ui/components/GlassMenu.kt": [
        (r"(?m)^(package [^\n]+)$", r"\1\n\nimport dev.lelonio.square.desktop.menuAt"),
        # The melting menu's shader took Direct3D about four seconds to compile, the
        # window held meanwhile, at the first menu after every start.
        (r"if \(!LiquidGlassRenderer\.enabled\) \{(\n\s*CompatibleGlassChoiceMenu)",
         r"if (dev.lelonio.square.desktop.DesktopShell.active || !LiquidGlassRenderer.enabled) {\1"),
        (r"CompatibleGlassChoiceMenu\(visible, anchor, backdrop, onDismiss, upward, content\)",
         "CompatibleGlassChoiceMenu(visible, anchor, backdrop, onDismiss, upward, width, content)"),
        (r"(private fun BoxScope\.CompatibleGlassChoiceMenu\((?:\n[^\n]*?){4}\n    upward: Boolean,)",
         r"\1\n    width: androidx.compose.ui.unit.Dp,"),
        (r"modifier = Modifier\.align\(Alignment\.TopStart\)\.offset \{\n\s*val gap = with\(density\) \{ 8\.dp\.roundToPx\(\) \}\n\s*IntOffset\(\n[^\n]*CHOICE_MENU_WIDTH[^\n]*\n[^\n]*\n\s*\)\n\s*\},",
         "modifier = Modifier.align(Alignment.TopStart).menuAt(anchor, upward),"),
        (r"\.width\(CHOICE_MENU_WIDTH\)(\n\s*\.onSizeChanged \{ menuHeight = it\.height \})", r".width(width)\1"),
    ],
    # The paint's shader is a nullable property here.
    "dev/lelonio/square/ui/player/PlayerMorph.kt": [
        (r"paint\.shader\.setLocalMatrix\(", "paint.shader?.setLocalMatrix("),
    ],
    # No media notification on Windows for the sung line to stand in.
    "dev/lelonio/square/ui/player/LyricsOptions.kt": [
        (r"(?m)^(\s*)SwitchRow\(\n(\s*title = stringResource\(R\.string\.lyrics_in_notification\),)",
         r"\1if (!dev.lelonio.square.desktop.DesktopShell.active) SwitchRow(\n\2"),
    ],
    "dev/lelonio/square/ui/player/LyricsView.kt": [
        (r"Paint\(\)\.asFrameworkPaint\(\)", "android.graphics.Paint()"),
    ],
    "dev/lelonio/square/backend/youtube/SponsorBlock.kt": [
        (r"(?m)^import androidx\.media3\.exoplayer\.ExoPlayer\s*$", ""),
        (r"private val player: ExoPlayer", "private val player: Player"),
    ],
    # A Coil 2 transformation of Android bitmaps, on Coil 3's (Skia) bitmaps.
    "dev/lelonio/square/ui/components/BlurTransformation.kt": [
        (r"(?m)^(\s*)Transformation \{", r"\1Transformation() {"),
        (r"override suspend fun transform\(input: Bitmap, size: Size\): Bitmap \{",
         "override suspend fun transform(input: coil3.Bitmap, size: Size): coil3.Bitmap =\n"
         "        transformAndroid(Bitmap(input), size).skia\n\n"
         "    private fun transformAndroid(input: Bitmap, size: Size): Bitmap {"),
    ],
    "dev/lelonio/square/backend/youtube/YouTubePlayerFactory.kt": [
        # Keep YouTubeStreams (NewPipe lookups); the ExoPlayer factory gives way to the desktop player.
        (r"(?s)\nobject YouTubePlayerFactory \{.*?\n(?=object YouTubeStreams \{)",
         "\nobject YouTubePlayerFactory {\n    fun create(host: PlaybackHost): Player = dev.lelonio.square.desktop.playback.DesktopPlayers.youtube(host)\n}\n\n"),
        (r"(?m)^import (androidx\.media3\.(datasource|exoplayer)|kotlinx\.coroutines\.android)\..*$", ""),
    ],
    "dev/lelonio/square/SquareApplication.kt": [
        (r"(?s)    override fun newImageLoader\(\): ImageLoader \{.*?\n    \}\n",
         """    override fun newImageLoader(): ImageLoader =
        ImageLoader.Builder(coil3.PlatformContext.INSTANCE)
            .components {
                add(coil3.network.okhttp.OkHttpNetworkFetcherFactory(callFactory = {
                    sharedHttpClient.newBuilder().addInterceptor(dev.lelonio.square.desktop.compat.LargestYouTubeStills()).dispatcher(okhttp3.Dispatcher().apply { maxRequests = 64; maxRequestsPerHost = 24 }).build()
                }))
                add(dev.lelonio.square.ui.components.DrawnCover.Factory())
                add(dev.lelonio.square.desktop.compat.LocalFileMapper())
                add(dev.lelonio.square.desktop.compat.SmoothDecoder.Factory())
            }
            .memoryCache {
                MemoryCache.Builder().maxSizePercent(coil3.PlatformContext.INSTANCE, 0.20).build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(okio.Path.Companion.run { cacheDir.resolve("images").toOkioPath() })
                    .maxSizeBytes(512L * 1024 * 1024)
                    .build()
            }
            .build()
"""),
    ],
}


def wanted(rel: str) -> bool:
    return any(fnmatch.fnmatch(rel, p) for p in INCLUDE) and not any(fnmatch.fnmatch(rel, p) for p in EXCLUDE)


def retire(written: set, base: pathlib.Path, pattern: str):
    """Files a previous sync wrote and this one did not: renamed, not deleted
    (the folder may not allow deleting), so the build stops seeing them."""
    for f in base.rglob(pattern):
        if f.as_posix() in written:
            continue
        k = 0
        while True:
            stale = f.with_name(f"{f.name}.stale{k or ''}")
            if not stale.exists():
                break
            k += 1
        f.rename(stale)


def sync_sources():
    written = set()
    n = 0
    files = [(base, f) for base in SRCS if base.exists() for f in base.rglob("*.kt")]
    for base, f in files:
        rel = f.relative_to(base).as_posix()
        if not wanted(rel):
            continue
        ov = OVR / rel
        text = (ov if ov.exists() else f).read_text(encoding="utf-8")
        if not ov.exists():
            for a, b in REWRITES:
                text = re.sub(a, b, text)
            for a, b in PATCHES.get(rel, []):
                text, k = re.subn(a, lambda m: m.expand(b), text)
                if k == 0:
                    print(f"PATCH MISSED: {rel}: {a[:60]}")
        dst = OUT / rel
        dst.parent.mkdir(parents=True, exist_ok=True)
        if not dst.exists() or dst.read_text(encoding="utf-8") != text:
            dst.write_text(text, encoding="utf-8")
        written.add(dst.as_posix())
        n += 1
    # Overrides with no Android counterpart (desktop-only files).
    for f in OVR.rglob("*.kt"):
        rel = f.relative_to(OVR).as_posix()
        dst = OUT / rel
        if dst.as_posix() not in written:
            dst.parent.mkdir(parents=True, exist_ok=True)
            text = f.read_text(encoding="utf-8")
            if not dst.exists() or dst.read_text(encoding="utf-8") != text:
                dst.write_text(text, encoding="utf-8")
            written.add(dst.as_posix())
            n += 1
    # Public top-level constants of excluded files are still used elsewhere
    # (MainActivity's intent extras): they are kept, in a file of their own.
    for base, f in files:
        rel = f.relative_to(base).as_posix()
        if wanted(rel) or not any(fnmatch.fnmatch(rel, p) for p in INCLUDE) or (OVR / rel).exists():
            continue
        src = f.read_text(encoding="utf-8")
        consts = re.findall(r"(?m)^(?:internal )?const val .*$", src)
        consts += re.findall(r"(?ms)^data class \w+\(.*?^\)$", src)
        if not consts:
            continue
        pkg = re.search(r"(?m)^package ([\w.]+)", src).group(1)
        dst = OUT / (rel[:-3] + "Constants.kt")
        dst.parent.mkdir(parents=True, exist_ok=True)
        text = f"// Constants of {rel}, which the desktop build leaves out.\npackage {pkg}\n\n" + "\n".join(consts) + "\n"
        if not dst.exists() or dst.read_text(encoding="utf-8") != text:
            dst.write_text(text, encoding="utf-8")
        written.add(dst.as_posix())
    # BuildConfig, as the Android build generates it (values from app/build.gradle.kts).
    gradle = (ROOT.parent / "Square/app/build.gradle.kts").read_text(encoding="utf-8")
    vname = re.search(r'versionName = "([^"]+)"', gradle).group(1)
    vcode = re.search(r"versionCode = (\d+)", gradle).group(1)
    bc = OUT / "dev/lelonio/square/BuildConfig.kt"
    text = ("// Generated by tools/sync.py: the Android BuildConfig, release values.\npackage dev.lelonio.square\n\n"
            "object BuildConfig {\n    const val DEBUG = false\n    const val APPLICATION_ID = \"dev.lelonio.square\"\n"
            "    const val BUILD_TYPE = \"release\"\n"
            f"    const val VERSION_CODE = {vcode}\n    const val VERSION_NAME = \"{vname}\"\n"
            "    const val VERBOSE_LOG = false\n    const val GLASS_FLAGS = false\n}\n")
    if not bc.exists() or bc.read_text(encoding="utf-8") != text:
        bc.write_text(text, encoding="utf-8")
    written.add(bc.as_posix())
    written.add((OUT / "dev/lelonio/square/R.kt").as_posix())
    retire(written, OUT, "*.kt")
    print(f"sources: {n} files")


def ident(name: str) -> str:
    return name.replace(".", "_")


# English strings reworded for Windows (the phone's wording is kept in every other language).
STRING_OVERRIDES = {
    "eq_speaker": "Speakers",
    "theme_system": "Same as Windows",
    "system_language": "Windows language",
    "font_system": "Use the Windows font",
    "glass_where_bar": "Glass on the sidebar and search box",
    "page_downloads_summary": "What is on this PC, and what is fetched",
    "page_app_summary": "Language, theme and font",
    "page_about_summary": "Version, licences and the developer",
    "settings_group_appearance_summary": "Theme and font",
    "eq_hint": "Drag the bands",
    "separation_quality": "Quality (MDX-Net)",
    "separation_light": "Light (Spleeter)",
    "separation_note": "For the karaoke and the a cappella. The model is downloaded the first time either is turned on (30 MB for Quality, 39 MB for Light). Light leaves some of the band in the voice, but asks far less of the processor.",
    "pages_from_cover_note": "Off, a page slides in as before: less to draw on an older PC.",
    "import_info_how_text": "Click Import and choose one or more files, or open the menu of a song on this PC.",
    "import_info_play_text": "Imported songs are streamed, and use data. Those under “This device only” play from the PC, without a connection too.",
    "import_info_remove_text": "Remove an imported file in the Spotify app. The file on your PC is not touched.",
    "playback_refused_account_soloist": "Spotify doesn\\'t let this account play songs through librespot. Another Premium account may work.",
}


def copy_if_changed(src: pathlib.Path, dst: pathlib.Path):
    dst.parent.mkdir(parents=True, exist_ok=True)
    data = src.read_bytes()
    if not dst.exists() or dst.read_bytes() != data:
        dst.write_bytes(data)


def sync_resources():
    RES_OUT.mkdir(parents=True, exist_ok=True)
    strings, plurals, arrays = [], [], []
    for d in sorted(RES.glob("values*")):
        sf = d / "strings.xml"
        if not sf.exists():
            continue
        if d.name == "values":
            # A few English lines that speak of the phone, said of Windows.
            text = sf.read_text(encoding="utf-8")
            for name, said in STRING_OVERRIDES.items():
                text, n = re.subn(r'(<string name="%s">)[^<]*(</string>)' % re.escape(name), lambda m: m.group(1) + said + m.group(2), text)
                if n == 0:
                    print("STRING MISSED", name)
            dst = RES_OUT / "values" / d.name / "strings.xml"
            dst.parent.mkdir(parents=True, exist_ok=True)
            if not dst.exists() or dst.read_text(encoding="utf-8") != text:
                dst.write_text(text, encoding="utf-8")
        else:
            copy_if_changed(sf, RES_OUT / "values" / d.name / "strings.xml")
        if d.name == "values":
            root = ET.parse(sf).getroot()
            for e in root:
                n = e.get("name")
                if not n:
                    continue
                if e.tag == "string":
                    strings.append(n)
                elif e.tag == "plurals":
                    plurals.append(n)
                elif e.tag == "string-array":
                    arrays.append(n)
    drawables = []
    for f in sorted((RES / "drawable").glob("*")):
        copy_if_changed(f, RES_OUT / "drawable" / f.name)
        drawables.append(f.stem)
    # The app's assets (the YouTube challenge solver, and so on), read through AssetManager.
    assets = RES.parent / "assets"
    for f in sorted(assets.rglob("*")):
        if f.is_file():
            copy_if_changed(f, RES_OUT / "assets" / f.relative_to(assets))
    # Launcher artwork, at the largest density the app ships.
    mipmaps = []
    for f in sorted((RES / "mipmap-xxxhdpi").glob("*")):
        copy_if_changed(f, RES_OUT / "mipmap" / f.name)
        mipmaps.append(f.stem)
    layouts = []
    for f in sorted((RES / "layout").glob("*.xml")):
        copy_if_changed(f, RES_OUT / "layout" / f.name)
        layouts.append(f.stem)
    fonts = []
    for f in sorted((RES / "font").glob("*")):
        copy_if_changed(f, RES_OUT / "font" / f.name)
        fonts.append((f.stem, f.name))
    lines = [
        "// Generated by tools/sync.py from the Android app's res/: do not edit.",
        "package dev.lelonio.square",
        "",
        "@Suppress(\"ClassName\", \"unused\")",
        "object R {",
    ]
    def block(kind, names, base):
        lines.append(f"    object {kind} {{")
        for i, n in enumerate(names):
            lines.append(f"        const val {ident(n)}: Int = {base + i}")
        lines.append("    }")
    block("string", strings, 0x7f010000)
    block("plurals", plurals, 0x7f020000)
    block("array", arrays, 0x7f030000)
    block("drawable", drawables, 0x7f040000)
    block("font", [f[0] for f in fonts], 0x7f050000)
    block("mipmap", mipmaps, 0x7f060000)
    block("layout", layouts, 0x7f070000)
    lines.append("}")
    lines.append("")
    lines.append("/** Resource ids back to names and files, for the desktop resource loader. */")
    lines.append("internal object RTable {")
    def table(name, names):
        body = ", ".join(f'"{n}"' for n in names)
        lines.append(f"    val {name}: Array<String> = arrayOf({body})")
    table("strings", strings)
    table("plurals", plurals)
    table("arrays", arrays)
    table("drawables", drawables)
    table("fonts", [f[1] for f in fonts])
    table("mipmaps", mipmaps)
    table("layouts", layouts)
    lines.append("}")
    (OUT / "dev/lelonio/square").mkdir(parents=True, exist_ok=True)
    rk = OUT / "dev/lelonio/square/R.kt"
    text = "\n".join(lines) + "\n"
    if not rk.exists() or rk.read_text(encoding="utf-8") != text:
        rk.write_text(text, encoding="utf-8")
    print(f"resources: {len(strings)} strings, {len(plurals)} plurals, {len(arrays)} arrays, {len(drawables)} drawables, {len(fonts)} fonts")


if __name__ == "__main__":
    OUT.mkdir(parents=True, exist_ok=True)
    sync_resources()
    sync_sources()
