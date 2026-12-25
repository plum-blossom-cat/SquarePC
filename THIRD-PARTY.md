# Third-party software in Square for Windows

What is inside the Windows build, and under which licence. The licence texts are in `licenses`; the Java runtime's
own are in `runtime/legal`. Square itself, and this port of it, are GPL-3.0-or-later (`LICENSE`).

## In the app's code

| What | Licence | Text |
| --- | --- | --- |
| Square, © Lelonio and contributors | GPL-3.0-or-later | `LICENSE` |
| InnerTube client from Metrolist | GPL-3.0 | `LICENSE` |
| Lyrics view ported from Spicy Lyrics | AGPL-3.0 | `AGPL-3.0-only.txt` |
| Glass material from AndroidLiquidGlass (backdrop), © Kyant0 | Apache-2.0 | `LICENSE-backdrop.txt`, `Apache-2.0.txt` |
| Glass shaders and morph from liquid_glass_widgets | MIT | `LICENSE-liquid-glass.txt`, `liquid_glass_widgets-MIT.txt` |
| liquid_glass_renderer, by Tim Lehmann | Apache-2.0 | `liquid_glass_renderer-Apache-2.0.txt` |
| Inter, Roboto Flex, Instrument Serif | OFL-1.1 | `Inter-OFL.txt`, `RobotoFlex-OFL.txt`, `InstrumentSerif-OFL.txt` |

## Native libraries

| What | Licence | Text |
| --- | --- | --- |
| `squarecore.dll`: Square's engine with librespot | GPL-3.0-or-later, MIT | `LICENSE`, `librespot-MIT.txt` |
| its Rust libraries, ebur128 and Symphonia (MPL-2.0) among them | see list | `rust-crates.txt`, `ebur128-MIT.txt`, `MPL-2.0.txt` |
| `spotstretch.dll`: Bungee, Eigen | MPL-2.0 | `MPL-2.0.txt` |
| and PFFFT | BSD-like | `pffft-BSD.txt` |
| `d3dcompiler_47.dll`: this project's, passes calls on to Windows' own | GPL-3.0-or-later | `LICENSE` |
| FFmpeg 7.1.1, as built by Bytedeco, unmodified, linked as separate DLLs | LGPL-3.0-or-later | `LGPL-3.0-only.txt` |
| ONNX Runtime 1.20.0 | MIT | `onnxruntime-MIT.txt`, `onnxruntime-ThirdPartyNotices.txt` |
| JetBrains Runtime 25 | GPL-2.0 with Classpath Exception | `runtime/legal` |

FFmpeg's source: <https://ffmpeg.org/releases/ffmpeg-7.1.1.tar.xz>; how it was built:
<https://github.com/bytedeco/javacpp-presets/tree/1.5.12/ffmpeg>. The Java runtime's: <https://github.com/JetBrains/JetBrainsRuntime>.
Bungee's: <https://github.com/kupix/bungee>. FFmpeg's DLLs are in a jar in `lib` and can be replaced with your own.

## Java and Kotlin libraries

| Libraries | Licence |
| --- | --- |
| AndroidX and Compose Multiplatform, JetBrains Runtime API, Skiko, Kotlin and kotlinx | Apache-2.0 |
| OkHttp, Okio, Retrofit, Ktor, Coil, Reorderable, Shapes (Kyant0), quickjs-kt, ZXing, Guava and its annotations, JSpecify, JetBrains annotations, JSR-305, nanojson | Apache-2.0 |
| JavaCV, JavaCPP and the FFmpeg bindings | Apache-2.0 (or GPL-2.0 with Classpath Exception) |
| JNA | Apache-2.0 or LGPL-2.1-or-later |
| NewPipeExtractor | GPL-3.0-or-later |
| Rhino | MPL-2.0 |
| Phosphor Icons and compose-phosphor-icon, jsoup, SLF4J, Checker Framework qualifiers, Brotli decoder | MIT |
| Protocol Buffers | BSD-3-Clause |
| ICU4J | Unicode-3.0 |
| kXML 2 | BSD-style, `kxml2-BSD.txt` |
| org.json | Public domain |

## Downloaded by the app when asked for, not included

| What | Licence |
| --- | --- |
| Voice model `kuielab_a_vocals` (MDX-Net, KUIELab) | MIT, `kuielab-mdx-net-MIT.txt` |
| Voice models of Spleeter (Deezer), converted for sherpa-onnx | MIT, `spleeter-MIT.txt` |
