# Square for Windows: porting notes

Compose for Desktop build of the Android app. The Android code in `../Square` is
reused unchanged wherever possible; Windows support lives in three places.

## How the build works
- `python3 tools/sync.py` copies the Android sources into `desktop/src/synced`
  and generates `R.kt`, `BuildConfig.kt` and the strings, fonts and drawables.
  - `EXCLUDE`: Android-only files left out.
  - `REWRITES`: mechanical renames, for example Coil 2 to Coil 3.
  - `PATCHES`: per-file edits.
  - `desktop/src/overrides`: desktop twins of whole files.
  - Stale synced files are renamed to `*.stale`, not deleted.
- `desktop/src/main/kotlin/compat`: the Android APIs on the JVM (`android.*`,
  `androidx.core`, `androidx.compose.ui.res`, `LocalContext`, Timber, and so on).
  - `AudioTrack` plays through Java Sound.
  - Preferences are JSON files in `%APPDATA%\Square\shared_prefs`.
  - Strings come from the app's own `strings.xml`.
- `desktop/src/vendor/media3`: media3-common 1.11.1 Java sources (Apache 2.0).
- `loop.cmd` (keep it open) builds whenever `request.txt` appears: `tools/build.sh [tasks]`
  syncs, asks for a build and waits; a request of `run` starts the app (log: `run.log`).
  `python3 tools/errors.py` summarises the errors. (`watch.cmd` is retired.)

## Progress
| Step | Compile errors |
|---|---|
| Full sync | 9173 |
| Compat for Context, Handler/Looper, Bundle, Uri, media3, strings and preferences | 3294 |
| Compat for AudioTrack, network, android.app; AndroidViewModel | 1423 |
| BuildConfig, MainActivity constants, widget stub | 1231 |
| androidx.core compat | 1212 |
| Video/WebView/Rive stand-ins, Windows file pickers, encrypted prefs (DPAPI), QuickJS, palette | 0 (Kotlin) |
| media3 Java side (Android constants, Binder/Parcel, SharedMemory...) | 0 (Java) |

**First run (10 Dec):** the app starts on Windows and draws the Android UI itself: onboarding,
YouTube Music home with live content, the glass tab bar with the mini player docked in it,
and the full player (landscape layout, lyrics, ambient backdrop). No sound yet.

## Sound (10 Dec)
- YouTube Music and files: `desktop/.../desktop/playback/DesktopPlayback.kt`. The stream is
  picked the Android way (Sources.kt), decoded by FFmpeg (JavaCV), and played through the
  AudioTrack stand-in (Java Sound).
- Spotify: the app's own Rust engine (`../Square/native`) built as
  `desktop/resources/windows/squarecore.dll`. It is cross-compiled from Linux with MinGW
  (`cargo build -Zbuild-std=std,panic_unwind --target x86_64-pc-windows-gnu --release`),
  with `native/desktop-logging.patch` applied so its log goes to stderr.
  `DesktopService.kt` is PlaybackService's player choice and connectEngine.

## Next
0. Sound: route the queue to engines behind `DesktopPlayers`. YouTube: stream URL from
   YouTubeStreams + AAC/Opus decode (FFmpeg via JavaCV is the candidate, also for local
   files and the Canvas/moving-cover video), out through the Java Sound AudioTrack.
   Spotify: native librespot core as a Windows DLL, LibrespotPlayer unchanged.
   Then port PlaybackService's hand-over logic (it is the real router on Android).
1. Biggest remaining causes:
   - ExoPlayer, used by the YouTube engine. Replace `YouTubePlayerFactory` with a
     desktop player built on media3 `SimpleBasePlayer`.
   - WebView, used by the YouTube login and the Spotify Web SDK. Use a browser
     sign-in on the desktop.
   - `MediaStore`, used by the local library. Scan the Music folder instead.
   - `XmlPullParser`, used for TTML lyrics. Map it onto StAX.
   - `androidx.activity`, which provides the result launchers.
   - Coil 2 to Coil 3 API differences (`allowHardware`, `SuccessResult.drawable`).
2. Write `Main.kt`. It creates `SquareApplication` and calls
   `DesktopContext.install`. It sets Coil's `SingletonImageLoader` to
   `app.newImageLoader()`. It builds `MainViewModel` and shows `SquareApp(player = …)`
   in a window with the Windows layout.
3. Spotify: the native librespot core (`../Square/native`) as a Windows DLL.
   `AudioOutput` already sits on the Java Sound `AudioTrack`.

## Desktop layout (Dec 10)
- `desktop/DesktopShell.kt`: sidebar (Home/New/Radio/Library/Search, playlists, Settings), search box above the search page, now-playing bar (transport, seek, volume, open player). SquareApp hands it its navigation and transport through `DesktopShell.attach(Hooks(...))`, patched in by sync.py after `val searching = route == Routes.SEARCH`; the phone's FloatingTabBar is not drawn.
- Main.kt gives the pages a Configuration with the real content size (BoxWithConstraints); window opens maximized.
- `desktop/DesktopHero.kt`: page headers draw the cover whole at the header's height, centred, sides faded column by column into the cover's blurred edges (saveLayer + DstIn did not mask here).
- PlayerScreen `desktopWide`: cover (sized Spotify print) + controls left, lyrics/queue right, the views row along the bottom.

## Layout v2 (Dec 10, later)
- Sidebar and bottom player bar retired (code left in DesktopShell.kt, unused). The phone's FloatingTabBar is back, centred, max 600dp, without its mini player; `landscape` in SquareApp is false on desktop so the bar does not stay folded.
- Player docked on the right at DesktopShell.PLAYER_WIDTH (420dp), laid out as a phone held upright. The desktop NowPlayingSheet override hands the player (with SquareApp's CompositionLocalContext, minus LocalConfiguration) to Main.kt through DesktopShell.playerSlot. Opening lyrics/queue/effects/info widens it over the pages: the view on the left, cover + controls on the right (PlayerScreen `desktopWide`). Esc closes the view.
- Playlist songs held to 860dp in the middle (padding, so the wheel scrolls from anywhere).
- Window sized to the screen's work area (maximised it ran under the taskbar).
- An invisible AWT Frame keeps the first event thread alive: AWT had been replacing it before the window opened, and the player then threw "accessed on the wrong thread".

## Title bar and tab bar (Dec 11)
- DesktopTitleBar.kt: JBR custom title bar by reflection (java.awt.Window$WindowDecorations / $CustomTitleBar; needs --add-opens java.desktop/java.awt in jvmArgs). Windows keeps its caption buttons, snap, drag, double-click. The app draws a 40dp glass strip (blur + vibrancy of the whole window, recorded with layerBackdrop, held still while scrolling) with the icon and "Square". Root pointer handler: forceHitTest(false) over the strip, true elsewhere. Falls back to Windows' bar on other runtimes.
- WindowInsets.statusBars / statusBarsPadding / systemBarsPadding are rewritten to DesktopInsets (the strip's height), so the pages treat the strip as a status bar.
- Tab bar slides away on scrolling down and back on scrolling up, at the top of a page, or with the pointer near the bottom (DesktopShell.scrollWatcher/barShift); it no longer folds on desktop.

## Now Playing column (Dec 11)
- Docked player (PlayerScreen desktopWide, panel or not): scrolling column of square cover (sized print), controlsBlock, then NowPlayingCards (desktop/src/main/kotlin/dev/lelonio/square/ui/player/NowPlayingCards.kt): Lyrics (current + next lines, synced), Up next (5 from the queue), About the artist(s), Credits (loaded with the song via onWantCredits). Each card opens its full view on the left; a card hides while its view is open. tabsBlock pinned at the foot. Phone's full-screen hero cover and the video button are off on desktop.
- DesktopService fills in another device's track (title, artist, cover, upcoming) from the catalogue, as PlaybackService.describeRemote does on Android.

## Dec 11, later
- Title strip: no hairline; the strip (blur + film) is masked by a vertical DstIn gradient in an offscreen layer, so it thins out to nothing at its foot.
- DesktopShell.UI_SCALE (1.12): the whole window content is drawn at density x 1.12; JBR title bar height scaled to match.
- Sidebar back (DesktopSidebar), beside the pages and the docked player: nav, playlists, Settings; a faint lighter panel fading at its right edge, top padded under the title strip. The floating tab bar stays.
- DesktopService: engineStarted reset on a backend change, so going back to Spotify starts the engine again.

## Dec 11, evening
- Upstream updated to v2.12.3 (64eab6f, see UPSTREAM-BASE.txt): 68 files written from raw.githubusercontent.com (git apply cannot run here, it unlinks files), all verified by blob hash. squarecore.dll rebuilt with the new native code. Compat: AudioManager MODE_* constants, ExoPlayer.videoChangeFrameRateStrategy.
- Bottom tab bar gone on desktop; FloatingSidebar (DesktopShell.kt) is the app's liquid glass (liquidGlass with ownBackdrop = the window layer), floating over the window. FloatingSearch: a glass search box over the search page; the pages keep SEARCH_HEIGHT more room at the top then (DesktopInsets.LocalExtraTop).
- WindowGround (Main.kt): the playing cover (AmbientArtworkBackground) under the whole window with a dark film; SquareApp's AppBackdrop stands aside on desktop; the docked player's own ground fades in over its left 120dp and takes the same film.
- Square.exe: dist/Square (Gradle task :desktop:windowsApp copies lib + app-resources) + tools/launcher (C, built with MinGW in the cloud) that starts javaw from SQUARE_JAVA, runtime\ beside it, or Android Studio's JBR. jpackage (createDistributable / MSI) needs a full JDK; Android Studio's has none and the JBR SDK host is not reachable from here.

## QA pass (Dec 11, night)
Fixed: search box dropped letters (own text state); Escape went back twice (Compose's navigation also reads Escape: both key halves consumed; the player's open view closes first via DesktopShell.closePlayerPanel); BackHandler "last enabled wins"; Handler compat compared posts with Pair equality, so a removed post's timer ran the new one (false "buffer ran dry" every second, Spotify quality stepped down to 96 kbps); selected chips (filter chips solid/inverted on desktop; preset and sleep chips use onPrimary); player edge fade only while docked; search box hidden while a player view is open; LocalExtraTop reset inside the player; album/record headers: no motion covers on desktop (they covered the still); New page cards capped at 520dp; image client 24 requests per host; sidebar glass follows the Glass settings (DesktopShell.glass, read in composition); Light/Dark theme works (isSystemInDarkTheme rewritten to read the configuration; Pages keyed on it; "Same as Windows" from the registry); "Windows language" restores Windows' language; Android-only settings hidden (keep playing on close, pause for other apps, bar folds, playing-bar glass, animated covers, Android system screens, links, permissions); English wording for Windows (STRING_OVERRIDES in sync.py); the PC shows as a Computer in Spotify Connect (native engine.rs DeviceType, cfg windows); SessionKeeper wired so an engine that starts offline reconnects.

## Standalone Windows build (Dec 12)
- `gradlew :desktop:windowsApp` makes `dist/Square`: `Square.exe`, `runtime/` (copy of the JBR that ran the build, no jmods/src), `lib/` (jars named `<group>--<file>.jar` so JetBrains' and Google's androidx jars with the same file name both survive), `square.args` (ordered `-cp`), `app-resources/` (squarecore.dll).
- Fixes "androidx/navigation/Navigator": the old Sync dropped one of two same-named navigation jars.
- `tools/launcher/launcher.c` looks for `runtime\` beside the exe first, then `SQUARE_JAVA`, then Android Studio's JBR; uses `@square.args`.
- `:desktop:stopSquare` kills only Square JVMs (by main class) so the DLL isn't locked during a rebuild.
- Copy the whole `dist/Square` folder to move it; Square.exe alone won't run.

## Bug pass (Dec 12)
- Sidebar lit the tab before last: Hooks were built inside SideEffect (reads not watched). Now built in composition; backend read with collectAsState.
- Sidebar lit Home as well as Settings on the Settings page: tabs unlit on Routes.SETTINGS.
- Glass tint: reaches the sidebar config (checked by log), but the iOS 27 dark film hides it, as on the phone. The sidebar's lit row now takes the tint, like the phone's active tab.
- Downloads never ran: DownloadService.start called startForegroundService (no-op). On Windows it wakes DownloadQueue directly; Main also wakes it at start so earlier queued songs carry on. Verified: two songs downloaded at OGG 320.
- Downloaded songs had no cover: Uri.fromFile gives "file:/C:/..." which Coil can't read. Added LocalFileMapper (String/Uri file: → File) to the image loader.
- Settings now keeps the docked player (chromeHidden off on desktop).
- Removed for PC: "Check for updates" row and the automatic update check (Android APKs); "Download over Wi-Fi only" switch.
- Strings: downloads/app/about/appearance summaries, "Drag the bands".
- Window opens maximised; Restore gives an 85% centred window (before, restore did nothing visible).

## Upstream 2.13.6 (Dec 22)
- Base moved from 64eab6f (2.12.3) to 3a759d3 (2.13.6). `../Square` is a plain checkout of master; its hand-written 2.12.3 tree is in `git stash`.
- Both native libraries are now built on this PC: `python tools/build_native.py` (squarecore.dll, the Rust engine, MSVC) and `python tools/build_stretch.py` (spotstretch.dll: the Android wrapper round Bungee; the NDK's Clang targeting Windows, MSVC's linker). Rebuild both after an upstream update that touches `native/` or `app/src/main/cpp`.
- Speed and pitch work: they had no library on Windows before, and DesktopService did not follow the sliders (followEffects).
- Voice separation (karaoke, a cappella): Android's LiteRT models have no Windows build, so overrides of Stems.kt/VocalNet.kt run the originals (KUIELab MDX-Net, Spleeter) in ONNX. Their time axis is fixed at 512 frames and is rewritten when loaded (OnnxShape). ONNX Runtime stays at 1.20.0: from 1.21 its DLL does not start with the msvcp140.dll the JetBrains runtime carries.
- YouTube and local files: EffectChain.kt (separation, 8D, stretcher, equaliser), used by DesktopPlayback; its position follows the speed.
- Shares go to the clipboard (DesktopShare); a lyric card as a picture. Spotify links pasted into the search box are opened (DesktopLinks): pages, Jam, Blend, contributor invites.
- Glass menus are placed in the page's measure, not the window's (DesktopMenus.kt). The arrow at the top of the player closes its open view.
- Not on Windows: Soloist, Android Auto covers, the sung line in the notification, the back gesture's preview.
- Menus use CompatibleGlassChoiceMenu (patch in sync.py): the melting one's shader held the window about 4 s at the first menu after every start, while Direct3D compiled it.
- Checks (sandboxed settings, silent): `gradlew :desktop:audioCheck --args="song.wav outFolder"`, `:desktop:playerCheck --args="song.wav"`, `:desktop:cardCheck --args="outFolder"`. The WAV: 16-bit stereo, 25 s or so.

## Upstream 2.14.1 (Dec 25)
- Base moved from 3a759d3 (2.13.6) to d4a6243 (2.14.1). The 2.13.6 app and sources are in `../backup-pc-2.13.6`. Both native libraries rebuilt; `build_stretch.py` now reads its exports from Stretcher.kt (`nativeLatency` was new and missing).
- New shims: MediaMetadataRetriever (FFmpeg), TrafficStats, android.graphics.Canvas, AssetFileDescriptor, BackEventCompat, PredictiveBackHandler, FileCursor for file: URIs, OpenMultipleDocuments.
- Importing files into the Spotify library is ported, but Spotify answered 403 on this PC to both the list of uploads and `/quota`, with the headers upstream sends. Cause not known (what the PC signs in as, or the account). `SpotifyUploads.refused` (patch in sync.py) hides Import after a 403 on the list and shows it again when the list is answered. A real import has never been tried.
- There is no index of the PC's music files (MediaStore shim is empty), so the Local files page shows imported files only.
- AudioOutput: the volume is not reset at `start()` after a held pause (patch), so no dip when going on.
- Tab changes leave Settings on PC; the bar's slide is gone from DesktopShell/Main, upstream moves the page's parts instead.
- Leaving Spotify clears the other device's playback (DesktopService). A playlist with local files plays its streamed songs on another device (MainActivity override).
- `playerCheck` takes a tagged audio file as optional second argument; it and `audioCheck` stop by themselves after 150 s.
- Jam is taken out of the Create menu: starting one needs Soloist (SoloistEngine.deviceId), which Windows does not have, so it could only show a message (true in the 2.13.6 build too).

## Faster start (Dec 25)
Measured on this PC. Empty profile: first frame 7.2 s before, 3.2 s with the first two items. Signed in, after everything: first frame 1.6-2.0 s, last Home 2.0-2.3 s, engine connected 2.1-3.6 s, fresh Home 3.1-4.9 s. The log has the line "first frame N ms after the start".
- **Building the app is now two steps**: `gradlew :desktop:windowsApp`, then `python tools/build_startcache.py` (about a minute, opens a window on an empty profile and closes it). It writes `dist/Square/square.aot`, Java 25's ahead-of-time cache, tied to the exact jars: skip it and the app still runs, but starts slowly. `tools/startup-classes.txt` lists the classes of a signed-in start.
- `d3dcompiler_47.dll` (tools/shadercache, `python tools/build_shadercache.py`): Skia had Direct3D compile the glass's shaders again at every start (2 s; also the old 4 s menu freeze). They are kept in `%LOCALAPPDATA%\Square\shaders`. Loaded in `Warm.start()` before Skia; it also makes the Direct3D device ahead. `SQUARE_SHADER_LOG=1` prints each one to stderr.
- `tools/engine_startup.py`, applied by build_native.py to its copy: client token and connection at once; Spotify's server list remembered for 3 days (`cache/access-points.json`), refreshed behind, asked again if those fail (tested with dead ones: connected after 6 s); the audio cache counted on a thread.
- `DesktopService.connectEngine` runs off the window's thread.
- sync.py, MainViewModel: Home saved (`files/home-snapshot.json`, 7 days, deleted on sign-out) and shown while connecting; shelves asked for with the library; playlist covers kept between starts and looked up four at a time.
- Report.kt: no `logcat` on Windows.

## Repository and releases (Dec 25)
- https://github.com/plum-blossom-cat/SquarePC. Credits: README.md; every bundled library: THIRD-PARTY.md; texts: licenses/. `windowsApp` copies the last two and LICENSE into dist/Square. Keep them current when a dependency changes.
- Order for a release: version in tools/launcher/res.rc and README, sync.py, `windowsApp`, build_launcher.py, build_startcache.py, zip dist/Square, then start an unzipped copy.
- square.aot is only accepted while the jars and `runtime/lib/modules` keep their dates. build_startcache.py gives them one date, and Square.exe puts it back after unzipping (launcher.c, FILES_DATE; change both together).
- desktop/local.gradle.kts (ignored by git) holds this PC's own Gradle tasks.

## The docked player stopped following the song (2.14.1, fixed in 2.14.1.1)
- After the first song, the docked player's title, length, queue and spinner stayed that song's. The window composes the player outside SquareApp, through a lambda that keeps its identity, and was only told of a new song because the song's colour, eased in, composed everything again; upstream's f6e3119 and 42956d8 stopped that. `NowPlayingSheet` now takes a `version`, a new object from SquareApp each time (tools/sync.py), and reads it where the player is drawn.
- After an upstream update, play one song, then another, press next and pause, and look at the docked player. `playerCheck` does not see this: it has no window.
- Screenshots (docs/screenshots) come from YouTube Music on an empty profile (APPDATA and LOCALAPPDATA pointed at a new folder), so nobody's library is in them. YouTube Music's home follows the connection's country, not the app's: the home shot was taken through a US VPN.
- Fourth number of a version: a fix of the Windows version alone.
