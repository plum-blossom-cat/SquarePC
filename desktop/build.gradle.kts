import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    kotlin("jvm")
    kotlin("plugin.compose")
    kotlin("plugin.serialization")
    id("org.jetbrains.compose")
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
        // The Android code opts into these throughout.
        optIn.addAll(
            "androidx.compose.ui.ExperimentalComposeUiApi",
            "androidx.compose.foundation.ExperimentalFoundationApi",
            "androidx.compose.animation.ExperimentalAnimationApi",
            "androidx.compose.material3.ExperimentalMaterial3Api",
        )
        freeCompilerArgs.add("-Xcontext-parameters")
    }
    // The Android app's own sources, brought in by tools/sync.py.
    sourceSets["main"].kotlin.srcDir("src/synced/kotlin")
}

sourceSets["main"].resources.srcDir("src/synced/resources")
// androidx.media3:media3-common's own Java source (Apache 2.0), for its Player model.
sourceSets["main"].java.srcDir("src/vendor/media3/java")
// Its MediaCodec/MediaFormat helpers are Android's codec plumbing; nothing here uses them.
sourceSets["main"].java.exclude("androidx/media3/common/util/MediaFormatUtil.java", "androidx/media3/common/util/CodecSpecificDataUtil.java")
// androidx palette and the bits of androidx core it uses (Apache 2.0).
sourceSets["main"].java.srcDir("src/vendor/palette/java")

tasks.withType<JavaCompile>().configureEach {
    options.compilerArgs.addAll(listOf("-Xmaxerrs", "5000", "-nowarn", "-proc:none"))
    options.encoding = "UTF-8"
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

// ONNX Runtime comes with its libraries for every system in one jar, most of a
// hundred megabytes; only Windows' are kept.
val onnxRuntimeAll: Configuration by configurations.creating { isTransitive = false }
val onnxRuntime by tasks.registering(Jar::class) {
    archiveFileName.set("onnxruntime-windows.jar")
    destinationDirectory.set(layout.buildDirectory.dir("onnxruntime"))
    from({ onnxRuntimeAll.map { zipTree(it) } }) {
        exclude("ai/onnxruntime/native/linux*/**", "ai/onnxruntime/native/osx*/**", "**/*.pdb", "META-INF/**")
    }
}

dependencies {
    // 1.21 and later do not start here: they need a newer msvcp140.dll than the one
    // the Java runtime carries and loads first ("initialization routine failed").
    onnxRuntimeAll("com.microsoft.onnxruntime:onnxruntime:1.20.0")

    // Compose for Desktop, the same UI toolkit the Android app is written in.
    implementation(compose.desktop.currentOs)
    implementation(compose.material3)
    implementation(compose.materialIconsExtended)
    implementation(compose.components.resources)
    implementation("org.jetbrains.androidx.lifecycle:lifecycle-viewmodel-compose:2.11.0")
    implementation("org.jetbrains.androidx.lifecycle:lifecycle-runtime-compose:2.11.0")
    implementation("org.jetbrains.androidx.navigation:navigation-compose:2.10.0")
    implementation("androidx.annotation:annotation:1.9.1")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-swing:1.10.2")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.9.0")

    // The same libraries the Android app uses, in their desktop builds.
    implementation("io.coil-kt.coil3:coil-compose:3.5.0")
    implementation("io.coil-kt.coil3:coil-network-okhttp:3.5.0")
    implementation("com.adamglin:phosphor-icon:1.0.0")
    implementation("io.github.kyant0:shapes:1.2.1")
    implementation("sh.calvin.reorderable:reorderable:3.1.0")

    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.retrofit2:converter-kotlinx-serialization:2.11.0")
    implementation("io.ktor:ktor-client-core:3.5.2")
    implementation("io.ktor:ktor-client-okhttp:3.5.2")
    implementation("io.ktor:ktor-client-content-negotiation:3.5.2")
    implementation("io.ktor:ktor-client-encoding:3.5.2")
    implementation("io.ktor:ktor-serialization-kotlinx-json:3.5.2")
    implementation("org.brotli:dec:0.1.2")
    implementation("com.github.TeamNewPipe:NewPipeExtractor:v0.26.4")

    // The voice separation models (karaoke, a cappella), which Android runs with LiteRT.
    implementation(files(onnxRuntime))

    // What Android provides and the desktop JVM does not.
    implementation("org.json:json:20250517")
    implementation("net.sf.kxml:kxml2:2.3.0")          // Android's own XmlPullParser
    implementation("com.google.zxing:core:3.5.3")       // QR codes
    implementation("io.github.dokar3:quickjs-kt:1.0.5")  // YouTube's player challenges
    implementation("com.ibm.icu:icu4j:77.1")             // android.icu (lyrics romanisation)
    implementation("com.squareup.okhttp3:logging-interceptor:4.12.0")
    implementation("org.jspecify:jspecify:1.0.0")
    // FFmpeg: the decoder for YouTube's AAC and Opus and for files on this computer.
    implementation("org.bytedeco:javacv:1.5.12") { isTransitive = false }
    implementation("org.bytedeco:javacpp:1.5.12")
    implementation("org.bytedeco:javacpp:1.5.12:windows-x86_64")
    implementation("org.bytedeco:ffmpeg:7.1.1-1.5.12")
    implementation("org.bytedeco:ffmpeg:7.1.1-1.5.12:windows-x86_64")
    implementation("com.google.code.findbugs:jsr305:3.0.2")
    implementation("androidx.collection:collection:1.5.0")
    implementation("com.google.guava:guava:33.4.8-jre")
    implementation("org.checkerframework:checker-qual:3.49.3")
    implementation("org.jetbrains.kotlin:kotlin-annotations-jvm:1.9.0")

    // Windows itself: media keys, the title bar.
    implementation("net.java.dev.jna:jna-platform:5.17.0")
}

// A folder that runs without Gradle: dist/Square, with the app's jars in lib,
// the Spotify engine in app-resources, and Square.exe (a small launcher, built
// separately from tools/launcher) beside them. Runs on the Java runtime that
// comes with Android Studio.
// Ends a running Square (only Square: a Java process whose command line names
// its main class), which otherwise holds the files a rebuild replaces.
val stopSquare by tasks.registering(Exec::class) {
    commandLine(
        "powershell", "-NoProfile", "-Command",
        "Get-CimInstance Win32_Process | Where-Object { \$_.CommandLine -like '*dev.lelonio.square.desktop.MainKt*' } | ForEach-Object { Stop-Process -Id \$_.ProcessId -Force }",
    )
    isIgnoreExitValue = true
}

/** A library's name in dist/Square/lib: its group first, where it came from the Gradle cache. */
fun libName(file: File): String {
    val parts = file.invariantSeparatorsPath.split("/")
    val at = parts.indexOf("files-2.1")
    return if (at >= 0 && at + 1 < parts.size) parts[at + 1] + "--" + file.name else file.name
}

val windowsApp by tasks.registering(Sync::class) {
    into(rootProject.layout.projectDirectory.dir("dist/Square"))
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    into("lib") {
        from(tasks.named("jar"))
        from(configurations.named("runtimeClasspath"))
        // Two libraries can share a file name (JetBrains' and Google's builds of
        // the same AndroidX module): named by their group, both are kept. With
        // one dropped, the app stopped at androidx/navigation/Navigator.
        eachFile { name = libName(file) }
    }
    into("app-resources") { from(project.layout.projectDirectory.dir("resources/windows")) }
    // Not square.aot: it belongs to the jars being replaced (tools/build_startcache.py).
    preserve { include("Square.exe", "square.args") }
    from(rootProject.files("LICENSE", "THIRD-PARTY.md"))
    into("licenses") { from(rootProject.file("licenses")) }
    // The class path in Gradle's own order, for Square.exe: some classes exist in
    // two libraries (JetBrains' and Google's AndroidX), and lib\* would pick
    // whichever the folder listed first.
    val jarFile = tasks.named<Jar>("jar").flatMap { it.archiveFile }
    val classpath = configurations.named("runtimeClasspath")
    val argsFile = rootProject.layout.projectDirectory.file("dist/Square/square.args").asFile
    doLast {
        val names = listOf(jarFile.get().asFile.name) + classpath.get().files.map { libName(it) }
        // square.aot: tools/build_startcache.py. Java leaves it aside when it is missing
        // or of another build, and starts as it would without; so does an older Java.
        argsFile.writeText("-XX:+IgnoreUnrecognizedVMOptions -XX:AOTCache=square.aot\n-cp " + names.joinToString(";") { "lib/$it" } + "\n")
    }
    // The Java runtime the build itself runs on (Android Studio's JetBrains
    // runtime), copied in whole: Square.exe starts runtime\bin\javaw.exe, so
    // the folder runs on a PC without Android Studio or any Java. JetBrains'
    // runtime is also what draws the window's own title bar.
    into("runtime") {
        from(File(System.getProperty("java.home"))) {
            exclude("jmods/**", "demo/**", "lib/src.zip", "**/*.pdb", "**/*.map")
        }
    }
}

compose.desktop {
    application {
        mainClass = "dev.lelonio.square.desktop.MainKt"
        jvmArgs += listOf("-Xss8m", "-XX:+UseSerialGC", "-Xmx512m", "--add-opens=java.desktop/java.awt=ALL-UNNAMED")
        nativeDistributions {
            // resources/windows: the Spotify engine (squarecore.dll); see NativeLibs.
            appResourcesRootDir.set(project.layout.projectDirectory.dir("resources"))
            targetFormats(TargetFormat.Msi, TargetFormat.Exe)
            packageName = "Square"
            // The whole runtime: the app reaches into java.desktop (the title bar)
            // and the JNI engines, and a trimmed one fails only on someone else's PC.
            includeAllModules = true
            packageVersion = "1.0.0"
            description = "Square for Windows"
            vendor = "Square"
            windows {
                menuGroup = "Square"
                upgradeUuid = "8d6f5a2e-2b1c-4b7e-9f0a-5e1d3c7a9b42"
            }
        }
    }
}

// Tasks of this PC's own, not in the repository.
file("local.gradle.kts").takeIf { it.exists() }?.let { apply(from = it) }

// Checks to run after a sync; see src/test/kotlin.
for ((task, main) in listOf(
    "audioCheck" to "dev.lelonio.square.desktop.playback.AudioCheckKt",
    "cardCheck" to "dev.lelonio.square.ui.player.CardCheckKt",
    "playerCheck" to "dev.lelonio.square.desktop.playback.PlayerCheckKt",
)) {
    tasks.register<JavaExec>(task) {
        mainClass.set(main)
        classpath = sourceSets["test"].runtimeClasspath
        systemProperty("compose.application.resources.dir", file("resources/windows").absolutePath)
        // Settings and downloads of its own, not the app's.
        environment("APPDATA", layout.buildDirectory.dir("check").get().asFile.absolutePath)
        environment("LOCALAPPDATA", layout.buildDirectory.dir("check").get().asFile.absolutePath)
        jvmArgs("-Xss8m", "-XX:+UseSerialGC", "-Xmx512m")
        workingDir = rootProject.projectDir
    }
}
