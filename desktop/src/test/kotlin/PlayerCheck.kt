// Plays a WAV through the app's two players, with no sound: the one for YouTube
// and files (DesktopPlayback) and Spotify's (AudioOutput). About 25 seconds.
//   gradlew :desktop:playerCheck --args="song.wav"
package dev.lelonio.square.desktop.playback

import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import dev.lelonio.square.backend.PlaybackHost
import dev.lelonio.square.desktop.DesktopLinks
import dev.lelonio.square.desktop.compat.DesktopContext
import dev.lelonio.square.playback.AudioEffects
import dev.lelonio.square.playback.AudioOutput
import dev.lelonio.square.playback.stems.Stems
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import javax.sound.sampled.AudioSystem
import kotlin.math.abs
import kotlin.system.exitProcess

private var failures = 0
private fun check(what: String, ok: Boolean, detail: String) {
    if (!ok) failures++
    println("${if (ok) "ok  " else "FAIL"} $what: $detail")
}

private fun <T> ui(act: () -> T): T {
    var out: Result<T>? = null
    javax.swing.SwingUtilities.invokeAndWait { out = runCatching(act) }
    return out!!.getOrThrow()
}

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
fun main(args: Array<String>) {
    // Never left hanging: an error ends it, and so does taking too long.
    Thread.setDefaultUncaughtExceptionHandler { _, e -> e.printStackTrace(); Runtime.getRuntime().halt(2) }
    Thread { Thread.sleep(150_000); println("FAIL took too long"); Runtime.getRuntime().halt(3) }.apply { isDaemon = true }.start()
    java.awt.Frame().addNotify()
    val app = DesktopContext.app
    ui { AudioEffects.load(app) }
    AudioEffects.setKaraoke(0f); AudioEffects.setAcapella(0f); AudioEffects.setEightD(0f)

    for ((text, wanted) in listOf(
        "https://open.spotify.com/intl-it/track/5tF7Jukew6VEW3A0Hp1Pix?si=abc" to "spotify:track:5tF7Jukew6VEW3A0Hp1Pix",
        "spotify:album:4fpfoturiKPbzXKU7z9hED" to "spotify:album:4fpfoturiKPbzXKU7z9hED",
        "https://example.com/track/1" to null,
        "a song about https links" to null,
    )) {
        DesktopLinks.link.value = null
        val taken = DesktopLinks.open(text)
        check("link", taken == (wanted != null) && DesktopLinks.link.value?.uri == wanted, "$text -> ${DesktopLinks.link.value?.uri}")
    }

    val file = File(args[0])
    val player = ui {
        DesktopPlayback(object : PlaybackHost {
            override val context = app
            override val looper = android.os.Looper.getMainLooper()
        }).apply {
            volume = 0f
            setMediaItems(listOf(MediaItem.fromUri(file.toURI().toString()), MediaItem.fromUri(file.toURI().toString())))
            playbackParameters = PlaybackParameters(1.5f, 1f)
            prepare(); play()
        }
    }
    fun at() = ui { player.currentPosition }
    fun moved(ms: Long): Double { val a = at(); val t = System.nanoTime(); Thread.sleep(ms); return (at() - a) / ((System.nanoTime() - t) / 1e6) }
    // FFmpeg's libraries take a second or two to load the first time.
    val asked = System.currentTimeMillis()
    while (at() < 300 && System.currentTimeMillis() - asked < 15_000) Thread.sleep(20)
    val fast = moved(2000)
    check("sped up", abs(fast - 1.5) < 0.15, "song moves %.2f times as fast (want 1.5)".format(fast))
    val before = at(); ui { player.playbackParameters = PlaybackParameters(1f, 1f) }; val after = at()
    check("speed set back", abs(after - before) < 150, "position $before then $after ms")
    val plain = moved(1500)
    check("normal speed", abs(plain - 1) < 0.1, "%.2f".format(plain))
    ui { Stems.init(app); Stems.choose(Stems.Choice.LIGHT) }
    AudioEffects.setAcapella(1f)
    Thread.sleep(2500)
    val voice = moved(1500)
    check("a cappella while playing", Stems.state.value == Stems.State.READY && abs(voice - 1) < 0.25, "${Stems.state.value}, song moves %.2f".format(voice))
    ui { player.playbackParameters = PlaybackParameters(1.5f, 1f); player.seekTo(21_000) }
    Thread.sleep(1200)
    ui { player.playbackParameters = PlaybackParameters(1f, 1f) }
    val began = System.currentTimeMillis()
    while (ui { player.currentMediaItemIndex } == 0 && System.currentTimeMillis() - began < 9000) Thread.sleep(50)
    check("on to the next song", ui { player.currentMediaItemIndex } == 1, "after ${System.currentTimeMillis() - began} ms, error ${ui { player.playerError }}")
    ui { player.stop(); player.release() }

    // Spotify's output, fed as the engine feeds it: it holds back what comes too soon.
    val stream = AudioSystem.getAudioInputStream(file)
    val rate = stream.format.sampleRate.toInt()
    val pcm = stream.readAllBytes()
    val output = AudioOutput()
    // Silent: its own ducking, all the way down.
    AudioOutput::class.java.getDeclaredField("duckFactor").apply { isAccessible = true }.setFloat(output, 0f)
    output.setSpeedAndPitch(1.5f, 1f)
    AudioEffects.setAcapella(0f); AudioEffects.setKaraoke(1f)
    output.start(); output.setPlaybackActive(true)
    val packet = ByteBuffer.allocateDirect(1024 * 4).order(ByteOrder.LITTLE_ENDIAN)
    val t = System.nanoTime()
    val seconds = 9
    for (from in 0 until rate * 4 * seconds - 4096 step 4096) {
        packet.clear(); packet.put(pcm, from, 4096); packet.flip()
        output.write(packet, 4096, rate, 2)
    }
    val took = (System.nanoTime() - t) / 1e9
    // Some of it is still held by the separator and the speaker's buffer when the last packet is taken.
    check("Spotify output, karaoke at 1.5x", took > 0.8 && took < seconds / 1.5 + 0.5, "$seconds s of music taken in %.1f s, %d ms still held".format(took, output.bufferedMediaLatencyMs()))
    output.stop(); output.release()

    // Paused and played again as the engine does it: nothing lost, and no dip after.
    AudioEffects.setKaraoke(0f)
    val kept = AudioOutput()
    AudioOutput::class.java.getDeclaredField("duckFactor").apply { isAccessible = true }.setFloat(kept, 0f)
    val gain = AudioOutput::class.java.getDeclaredField("currentGain").apply { isAccessible = true }
    val song = "spotify:track:check"
    var sent = 0
    fun send(ms: Int) {
        val until = minOf(pcm.size - 4096, sent + rate / 1000 * ms * 4)
        while (sent < until) {
            packet.clear(); packet.put(pcm, sent, 4096); packet.flip()
            kept.write(packet, 4096, rate, 2); sent += 4096
        }
    }
    kept.start(); kept.setPlaybackActive(true); kept.place(song, 0.0, false)
    send(3000)
    kept.setPlaybackActive(false); kept.hold()
    Thread.sleep(150)
    val stopped = kept.placeIn(song) ?: -1
    Thread.sleep(800)
    val still = kept.placeIn(song) ?: -1
    check("paused", stopped > 2000 && abs(still - stopped) < 30, "at $stopped ms, and $still ms later on")
    kept.setPlaybackActive(true); kept.start()
    val level = gain.getFloat(kept)
    val resumed = System.nanoTime()
    send(1500)
    val on = kept.placeIn(song) ?: -1
    val clock = (System.nanoTime() - resumed) / 1_000_000
    check("played again", kept.whole || abs(on - still - clock) < 150, "$on ms after $clock ms, from $still")
    check("no dip after a pause", level > 0.99f, "level %.2f as it goes on".format(level))
    kept.setPlaybackActive(false); kept.stop(); kept.release()

    // A file's tags, as an import reads them; the file is given with a second argument.
    args.getOrNull(1)?.let { path ->
        val uri = android.net.Uri.fromFile(File(path))
        val song = kotlinx.coroutines.runBlocking { dev.lelonio.square.data.LocalLibrary.tagged(app, uri) }
        val picture = android.media.MediaMetadataRetriever().apply { setDataSource(app, uri) }.embeddedPicture
        check("tags", song.name == "Prova è" && song.artist == "Artist" && song.album == "Album" && song.durationMs > 1000, "$song")
        check("picture", picture != null && android.graphics.BitmapFactory.decodeByteArray(picture, 0, picture.size) != null, "${picture?.size} bytes")
        check("type and size", app.contentResolver.getType(uri)?.startsWith("audio/") == true &&
            app.contentResolver.openAssetFileDescriptor(uri, "r")!!.use { it.length } == File(path).length(), "${app.contentResolver.getType(uri)}")
    }

    println(if (failures == 0) "ALL OK" else "$failures FAILED")
    exitProcess(if (failures == 0) 0 else 1)
}
