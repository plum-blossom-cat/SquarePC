// The effects on YouTube Music and files on this computer: what the Android app
// has in ExoPlayer's chain (VocalAudioProcessor, the stretcher, the equaliser),
// in the same order. Spotify's sound has them in the app's own AudioOutput.
package dev.lelonio.square.desktop.playback

import dev.lelonio.square.playback.AudioEffects
import dev.lelonio.square.playback.EightD
import dev.lelonio.square.playback.EqualizerFilter
import dev.lelonio.square.playback.Stretcher
import dev.lelonio.square.playback.stems.StemSeparator
import dev.lelonio.square.playback.stems.Stems
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** For one song, on its audio thread. Interleaved 16-bit stereo in and out. */
internal class EffectChain(private val sampleRate: Int) {
    private val eightD = EightD()
    private val equalizer = EqualizerFilter()
    private var separator: StemSeparator? = null
    private var stretcher: Stretcher? = null
    private var stretcherMissing = false

    private var taken = ShortArray(CHUNK * 2)
    private var bytes = buffer(CHUNK)
    private var out = ShortArray(CHUNK * 2)

    /** [frames] of [pcm] in; [write] is given what comes out, less or more than went in. */
    fun process(pcm: ShortArray, frames: Int, speed: Float, pitch: Float, write: (ShortArray, Int) -> Unit) {
        val amount = AudioEffects.vocalAmount()
        val vocals = separatorFor(amount)
        if (vocals == null) {
            var at = 0
            while (at < frames) {
                val n = minOf(CHUNK, frames - at)
                System.arraycopy(pcm, at * 2, taken, 0, n * 2)
                finish(taken, n, speed, pitch, write)
                at += n
            }
            return
        }
        vocals.push(pcm, frames)
        // Held at its latency: a little more out than in while it is over it,
        // and the music left played out as it came once the effect is off.
        val over = vocals.latencyFrames() - vocals.targetLatencyFrames
        var left = if (amount == 0f) frames * 2 else frames + over.coerceIn(0L, frames.toLong()).toInt()
        while (left > 0) {
            val n = minOf(CHUNK, left)
            val got = if (amount == 0f) vocals.drainDry(taken, n) else vocals.pull(taken, n, amount)
            if (got <= 0) return
            left -= got
            finish(taken, got, speed, pitch, write)
        }
    }

    /** The song is over: what the separator still holds, as it came in. */
    fun end(speed: Float, pitch: Float, write: (ShortArray, Int) -> Unit) {
        val vocals = separator ?: return
        while (true) {
            val got = vocals.drainDry(taken, CHUNK)
            if (got <= 0) return
            finish(taken, got, speed, pitch, write)
        }
    }

    /** A seek: nothing held belongs to what comes next. */
    fun reset() {
        separator?.reset()
        stretcher?.release()
        stretcher = null
    }

    fun close() {
        separator?.close()
        separator = null
        stretcher?.release()
        stretcher = null
    }

    private fun separatorFor(amount: Float): StemSeparator? {
        val held = separator
        if (amount == 0f) {
            if (held != null && held.latencyFrames() > 0) return held
            held?.close()
            separator = null
            return null
        }
        if (held != null && held.model === Stems.current()) return held
        held?.close()
        separator = null
        Stems.want()
        return Stems.separator()?.also { separator = it }
    }

    private fun finish(pcm: ShortArray, frames: Int, speed: Float, pitch: Float, write: (ShortArray, Int) -> Unit) {
        val turning = AudioEffects.eightD.value
        val stretching = (speed != 1f || pitch != 1f) && !stretcherMissing
        if (!stretching && stretcher != null) {
            stretcher?.release()
            stretcher = null
        }
        if (turning <= 0f && !stretching && !equalizer.isActive) {
            write(pcm, frames)
            return
        }
        bytes.clear()
        bytes.asShortBuffer().put(pcm, 0, frames * 2)
        bytes.limit(frames * 4)
        eightD.apply(bytes, frames * 4, 2, sampleRate, turning)
        bytes.position(0)
        var result = bytes
        if (stretching) stretch(frames, speed, pitch)?.let { result = it }
        val size = result.remaining()
        equalizer.apply(result.duplicate(), size, 2, sampleRate)
        if (out.size < size / 2) out = ShortArray(size / 2)
        result.duplicate().order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(out, 0, size / 2)
        write(out, size / 4)
    }

    private fun stretch(frames: Int, speed: Float, pitch: Float): ByteBuffer? = try {
        val with = stretcher ?: Stretcher.create(sampleRate, 2, CHUNK)?.also { stretcher = it }
        with?.process(bytes.duplicate(), frames * 4, speed, pitch)
    } catch (e: LinkageError) {
        android.util.Log.w("SquareDesktopPlayer", "stretcher unavailable; playing at normal speed: $e")
        stretcherMissing = true
        null
    }

    private fun buffer(frames: Int) = ByteBuffer.allocateDirect(frames * 4).order(ByteOrder.LITTLE_ENDIAN)

    private companion object {
        const val CHUNK = 4096
    }
}
