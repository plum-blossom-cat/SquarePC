// Checks the effects on this PC: the real models (downloaded as the app does),
// the real DLLs, a real song. Run after a sync, with a 16-bit stereo WAV:
//   gradlew :desktop:audioCheck --args="song.wav outFolder"
// Keeps its own settings folder: the app's is not touched.
package dev.lelonio.square.desktop.playback

import dev.lelonio.square.desktop.compat.DesktopContext
import dev.lelonio.square.playback.AudioEffects
import dev.lelonio.square.playback.stems.Stems
import java.io.ByteArrayInputStream
import java.io.File
import javax.sound.sampled.AudioFileFormat
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioInputStream
import javax.sound.sampled.AudioSystem
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.system.exitProcess

private var failures = 0
private fun check(what: String, ok: Boolean, detail: String) {
    if (!ok) failures++
    println("${if (ok) "ok  " else "FAIL"} $what: $detail")
}

private fun run(pcm: ShortArray, rate: Int, speed: Float = 1f, pitch: Float = 1f, during: (Int) -> Unit = {}): ShortArray {
    val chain = EffectChain(rate)
    val out = java.io.ByteArrayOutputStream()
    val write = { p: ShortArray, n: Int ->
        for (i in 0 until n * 2) { out.write(p[i].toInt() and 255); out.write(p[i].toInt() shr 8) }
    }
    val block = ShortArray(1024 * 2)
    var at = 0
    while (at < pcm.size / 2) {
        during(at)
        val n = minOf(1024, pcm.size / 2 - at)
        System.arraycopy(pcm, at * 2, block, 0, n * 2)
        chain.process(block, n, speed, pitch, write)
        at += n
    }
    chain.end(speed, pitch, write)
    chain.close()
    val b = out.toByteArray()
    return ShortArray(b.size / 2) { ((b[it * 2].toInt() and 255) or (b[it * 2 + 1].toInt() shl 8)).toShort() }
}

private fun save(file: File, pcm: ShortArray, rate: Int) {
    val b = ByteArray(pcm.size * 2) { (pcm[it / 2].toInt() shr (8 * (it % 2))).toByte() }
    AudioSystem.write(
        AudioInputStream(ByteArrayInputStream(b), AudioFormat(rate.toFloat(), 16, 2, true, false), (pcm.size / 2).toLong()),
        AudioFileFormat.Type.WAVE, file,
    )
}

/** Frequency from the left channel's upward zero crossings, over its middle half. */
private fun hertz(pcm: ShortArray, rate: Int): Double {
    val n = pcm.size / 2
    var crossings = 0
    for (i in n / 4 until n * 3 / 4) if (pcm[i * 2] < 0 && pcm[i * 2 + 2] >= 0) crossings++
    return crossings.toDouble() * rate / (n / 2)
}

private fun level(pcm: ShortArray) = sqrt(pcm.sumOf { it.toDouble() * it } / pcm.size)

fun main(args: Array<String>) {
    // Never left hanging: an error ends it, and so does taking too long.
    Thread.setDefaultUncaughtExceptionHandler { _, e -> e.printStackTrace(); Runtime.getRuntime().halt(2) }
    Thread { Thread.sleep(150_000); println("FAIL took too long"); Runtime.getRuntime().halt(3) }.apply { isDaemon = true }.start()
    val outDir = File(args[1]).apply { mkdirs() }
    val stream = AudioSystem.getAudioInputStream(File(args[0]))
    val rate = stream.format.sampleRate.toInt()
    val raw = stream.readAllBytes()
    val song = ShortArray(raw.size / 2) { ((raw[it * 2].toInt() and 255) or (raw[it * 2 + 1].toInt() shl 8)).toShort() }
    val app = DesktopContext.app
    AudioEffects.load(app)
    AudioEffects.setKaraoke(0f); AudioEffects.setAcapella(0f); AudioEffects.setEightD(0f)

    check("no effects", run(song, rate).contentEquals(song), "song comes out untouched")

    val tone = ShortArray(rate * 4 * 2) { (8000 * sin(2 * PI * 440 * (it / 2) / rate)).toInt().toShort() }
    for ((speed, pitch) in listOf(1.5f to 1f, 1f to 1.25f, 0.75f to 1f)) {
        val out = run(tone, rate, speed, pitch)
        val ratio = out.size.toDouble() / tone.size
        val hz = hertz(out, rate)
        check(
            "speed $speed, pitch $pitch", abs(ratio - 1 / speed) < 0.06 && abs(hz - 440 * pitch) < 440 * 0.03,
            "length x%.3f (want %.3f), %.0f Hz (want %.0f)".format(ratio, 1 / speed, hz, 440 * pitch),
        )
    }

    AudioEffects.setEightD(1f)
    val turned = run(song, rate)
    AudioEffects.setEightD(0f)
    check("8D", turned.size == song.size && !turned.contentEquals(song), "same length, moved around")

    Stems.init(app)
    for (choice in Stems.Choice.entries) {
        Stems.choose(choice)
        val asked = System.currentTimeMillis()
        Stems.want()
        while (Stems.state.value != Stems.State.READY && Stems.state.value != Stems.State.FAILED) Thread.sleep(20)
        check("$choice model", Stems.state.value == Stems.State.READY, "${Stems.state.value} after ${System.currentTimeMillis() - asked} ms")
        if (Stems.state.value != Stems.State.READY) continue
        AudioEffects.setAcapella(1f)
        val began = System.nanoTime()
        val voice = run(song, rate)
        val took = (System.nanoTime() - began) / 1e9
        AudioEffects.setAcapella(0f); AudioEffects.setKaraoke(1f)
        val band = run(song, rate)
        save(File(outDir, "$choice-voice.wav"), voice, rate)
        save(File(outDir, "$choice-band.wav"), band, rate)
        check("$choice length", voice.size == song.size && band.size == song.size, "${voice.size / 2} and ${band.size / 2} of ${song.size / 2} frames")
        check(
            "$choice speed", took < song.size / 2.0 / rate / 1.5,
            "%.1f s of music in %.1f s; level of song %.0f, voice %.0f, band %.0f".format(song.size / 2.0 / rate, took, level(song), level(voice), level(band)),
        )
        // Turned off halfway: what is held comes out, and nothing is lost or repeated.
        val off = run(song, rate) { at -> if (at >= rate * 12) AudioEffects.setKaraoke(0f) }
        val tail = rate * 4 * 2
        check(
            "$choice turned off midway",
            off.size == song.size && off.copyOfRange(off.size - tail, off.size).contentEquals(song.copyOfRange(song.size - tail, song.size)),
            "${off.size / 2} of ${song.size / 2} frames, the end as recorded",
        )
        AudioEffects.setKaraoke(0f)
    }

    println(if (failures == 0) "ALL OK" else "$failures FAILED")
    exitProcess(if (failures == 0) 0 else 1)
}
