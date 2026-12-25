# Square for Windows

An unofficial Windows version of [**Square**](https://github.com/Lelonio/Square) by
[**Lelonio**](https://github.com/Lelonio), the Spotify and YouTube Music client for Android built in Liquid Glass.

**Almost all of what you see here is Lelonio's work and that of Square's contributors.** The interface, the
features and the Spotify engine are the Android app's own code. This project makes them run in a window on a PC: a
desktop layout, sound output, and stand-ins for the parts of Android the app relies on. It is not made, reviewed or
supported by Square's authors, so please report problems with the Windows version
[here](../../issues), not to them.

If you like Square, support its author on [Ko-fi](https://ko-fi.com/lelonio).

![An artist's page, with the player docked beside it](docs/screenshots/artist.jpg)

| Home, on YouTube Music | An album |
| --- | --- |
| ![The home page on YouTube Music](docs/screenshots/home.jpg) | ![An album](docs/screenshots/album.jpg) |
| **Lyrics, word by word** | **Effects** |
| ![Synced lyrics](docs/screenshots/lyrics.jpg) | ![The effects view](docs/screenshots/effects.jpg) |

Current version: **2.14.1.1**, from Square 2.14.1, [`d4a6243`](https://github.com/Lelonio/Square/commit/d4a6243).

## Install

1. Download `SquarePC-2.14.1.1-windows-x64.zip` from [Releases](../../releases/latest).
2. Unzip it anywhere, whole: `Square.exe` needs the folders beside it.
3. Run `Square.exe`. Nothing else has to be installed.

It needs 64-bit Windows 10 or 11. The app is not signed, so Windows SmartScreen may warn about an unknown publisher.
Spotify playback needs a Premium account; YouTube Music works without one. The first start is slower than the
next ones, while the glass effects are prepared for your graphics card.

## On the PC

- The app's pages beside a docked player and a floating glass sidebar, with the app's own title bar.
- Spotify, with Spotify Connect, and YouTube Music.
- Word-by-word lyrics, equalizer, 8D, speed and pitch, karaoke and a cappella. The voice models are downloaded the
  first time they are used (30 or 39 MB).
- Downloads, playlists, Blend invitations, lyric cards and song links copied to the clipboard.
- A start in about two seconds, with the last Home on screen while Spotify connects.

Not on Windows: Soloist and what needs it (starting a Jam), the Web Playback SDK, Android Auto, widgets and
notifications. Reverb does nothing yet. Importing your own files to Spotify is there, but Spotify refused it where it was tried, and it is
hidden when that happens.

## Build

Needs Windows, Android Studio (its Java runtime ships with the app), Python 3 and, for the native libraries, Rust
(`x86_64-pc-windows-msvc`), Visual Studio's C++ Build Tools and the Android NDK. The native libraries are also in
the repository, already built, so a change in Kotlin needs only the last block.

```bash
git clone https://github.com/Lelonio/Square.git
git -C Square checkout d4a6243
git clone https://github.com/plum-blossom-cat/SquarePC.git Square-Desktop
cd Square-Desktop

python tools/build_native.py        # squarecore.dll: the Spotify engine
python tools/build_stretch.py       # spotstretch.dll: speed and pitch
python tools/build_shadercache.py   # d3dcompiler_47.dll: remembers compiled effects

export JAVA_HOME="C:\\Program Files\\Android\\Android Studio\\jbr"
python tools/sync.py                # the Android app's code into desktop/src/synced
./gradlew :desktop:windowsApp       # dist/Square
python tools/build_launcher.py      # Square.exe
python tools/build_startcache.py    # square.aot, for the quick start
```

`desktop/src/synced` is written by `tools/sync.py` from the Android source: change the script, or the files in
`desktop/src/overrides`, not the result. [PORTING-NOTES.md](PORTING-NOTES.md) has the details.

## Credits

[Square](https://github.com/Lelonio/Square), © Lelonio and contributors, GPL-3.0-or-later. Everything here stands on it.

These are the projects Square itself is built on, as its README credits them:

| Project | Licence | How it is used |
| --- | --- | --- |
| [librespot](https://github.com/librespot-org/librespot) | MIT | The Spotify engine, vendored by Square with local patches. |
| [Metrolist](https://github.com/mostafaalagamy/Metrolist) | GPL-3.0 | Its InnerTube client, for the signed-in YouTube Music library. |
| [NewPipeExtractor](https://github.com/TeamNewPipe/NewPipeExtractor) | GPL-3.0 | YouTube Music search and stream addresses. |
| [lossless.wtf](https://lossless.wtf) | n/a | Lyrics timed to the word. |
| [LrcLib](https://lrclib.net) | n/a | Synced lyrics. |
| [Spicy Lyrics](https://github.com/Spikerko/spicy-lyrics) | AGPL-3.0 | The lyrics animation, ported to Compose by [donutnotnut](https://github.com/donutnotnut). |
| [Bungee](https://github.com/kupix/bungee) | MPL-2.0 | Time stretching. |
| [liquid_glass_widgets](https://github.com/sdegenaar/liquid_glass_widgets) | MIT | The iOS 27 glass material, built on [liquid_glass_renderer](https://github.com/whynotmake-it/flutter_liquid_glass) by Tim Lehmann. |
| [AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass) | Apache-2.0 | The glass material, by Kyant0. Its desktop source set is used here. |
| [Phosphor Icons](https://phosphoricons.com) | MIT | The icons. |
| [Roboto Flex](https://github.com/googlefonts/roboto-flex), [Inter](https://github.com/rsms/inter), Instrument Serif | OFL-1.1 | The type. |
| [ebur128](https://github.com/sdroege/ebur128) | MIT | Loudness of local files. |
| [librespot-java](https://github.com/librespot-org/librespot-java) | Apache-2.0 | The listening-event format, re-implemented by Square. |
| [go-librespot](https://github.com/devgianlu/go-librespot), [go-librespot-termux](https://github.com/SEKY443/go-librespot-termux) | GPL-3.0 | Findings on the sleep timer, audio keys and the DJ, re-implemented by Square. |

And what the Windows version adds:

| Project | Licence | How it is used |
| --- | --- | --- |
| [Compose Multiplatform](https://github.com/JetBrains/compose-multiplatform) and [Skiko](https://github.com/JetBrains/skiko) | Apache-2.0 | The interface on the desktop, by JetBrains. |
| [JetBrains Runtime](https://github.com/JetBrains/JetBrainsRuntime) | GPL-2.0 with Classpath Exception | The Java that ships with the app. |
| [FFmpeg](https://ffmpeg.org) through [JavaCV and JavaCPP](https://github.com/bytedeco) | LGPL-3.0, Apache-2.0 | Decoding YouTube's sound and local files. |
| [ONNX Runtime](https://github.com/microsoft/onnxruntime) | MIT | Runs the voice models. |
| [MDX-Net](https://github.com/kuielab/mdx-net) by KUIELab, from [TRvlvr's model repository](https://github.com/TRvlvr/model_repo) | MIT | The better voice separation. Downloaded, not included. |
| [Spleeter](https://github.com/deezer/spleeter) by Deezer, converted for [sherpa-onnx](https://github.com/k2-fsa/sherpa-onnx) | MIT | The lighter voice separation. Downloaded, not included. |
| [quickjs-kt](https://github.com/dokar3/quickjs-kt) | Apache-2.0 | YouTube's player scripts. |
| [Coil](https://github.com/coil-kt/coil), [Ktor](https://github.com/ktorio/ktor), [OkHttp and Retrofit](https://github.com/square), [Reorderable](https://github.com/Calvin-LL/Reorderable), [JNA](https://github.com/java-native-access/jna) and others | see list | See [THIRD-PARTY.md](THIRD-PARTY.md). |

Every bundled library is in [THIRD-PARTY.md](THIRD-PARTY.md), and the licence texts are in [licenses](licenses).
If something is missing or wrong, please open an issue.

The Windows port was written with the help of [Claude Code](https://claude.com/claude-code).

Artist pictures, album covers and lyrics in the screenshots belong to their owners.

## Disclaimer

Not affiliated with, endorsed by or connected to Spotify, Google or the authors of Square. As Square's own README
says, it re-implements Spotify's protocol, which Spotify's Terms of Service forbid, and reads YouTube Music through
the private endpoints its web client uses. You use it at your own risk, and there is no warranty of any kind.

## Licence

GPL-3.0-or-later, as Square: see [LICENSE](LICENSE). This is a modified version of Square, changed for Windows in
December 2026. The lyrics view (`LyricsView.kt`), ported from Spicy Lyrics, stays under
[AGPL-3.0](licenses/AGPL-3.0-only.txt), combined with the rest as section 13 of both licences allows.
