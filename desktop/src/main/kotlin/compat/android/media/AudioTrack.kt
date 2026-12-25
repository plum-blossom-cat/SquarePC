// android.media.AudioTrack on Windows: a Java Sound line (WASAPI/DirectSound underneath),
// fed 16-bit PCM. Float and 16-bit input are both accepted, as on Android.
package android.media

import java.nio.ByteBuffer
import java.nio.ByteOrder
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.FloatControl
import javax.sound.sampled.SourceDataLine
import javax.sound.sampled.AudioFormat as JFormat

class AudioTimestamp {
    @JvmField var framePosition: Long = 0
    @JvmField var nanoTime: Long = 0
}

class PlaybackParams {
    var speed: Float = 1f
        private set
    var pitch: Float = 1f
        private set
    fun setSpeed(v: Float): PlaybackParams = apply { speed = v }
    fun setPitch(v: Float): PlaybackParams = apply { pitch = v }
    fun allowDefaults(): PlaybackParams = this
    fun setAudioFallbackMode(m: Int): PlaybackParams = this
}

open class AudioTrack private constructor(
    private val sampleRateHz: Int,
    private val channels: Int,
    private val encoding: Int,
    bufferBytes: Int,
) {
    private val line: SourceDataLine?
    private val bytesPerFrame = channels * 2
    @Volatile private var volume = 1f
    @Volatile private var playing = PLAYSTATE_STOPPED
    @Volatile private var released = false
    private var framesFlushedOffset = 0L
    private var scratch = ByteArray(0)
    var playbackParams: PlaybackParams = PlaybackParams()

    init {
        line = runCatching {
            val fmt = JFormat(sampleRateHz.toFloat(), 16, channels, true, false)
            val l = AudioSystem.getSourceDataLine(fmt)
            // Android sizes in source bytes; the line holds 16-bit frames.
            val frames = (bufferBytes / AudioFormat.bytesPerSample(encoding).coerceAtLeast(1) / channels).coerceAtLeast(sampleRateHz / 5)
            l.open(fmt, frames * bytesPerFrame)
            l
        }.onFailure { android.util.Log.e("AudioTrack", "no output line: $it") }.getOrNull()
    }

    val state: Int get() = if (line != null && !released) STATE_INITIALIZED else STATE_UNINITIALIZED
    val playState: Int get() = playing
    val sampleRate: Int get() = sampleRateHz
    val channelCount: Int get() = channels
    val audioFormat: Int get() = encoding
    val audioSessionId: Int get() = 1
    val bufferSizeInFrames: Int get() = (line?.bufferSize ?: 0) / bytesPerFrame
    val underrunCount: Int get() = 0
    val playbackHeadPosition: Int get() = ((line?.longFramePosition ?: 0L) - framesFlushedOffset).toInt()
    val routedDevice: AudioDeviceInfo? get() = AudioDeviceInfo.speakers

    fun play() {
        val l = line ?: throw IllegalStateException("not initialised")
        l.start(); playing = PLAYSTATE_PLAYING
    }
    fun pause() { line?.stop(); playing = PLAYSTATE_PAUSED }
    fun stop() { line?.let { it.stop(); it.flush() }; playing = PLAYSTATE_STOPPED }
    fun flush() { line?.let { it.flush(); framesFlushedOffset = it.longFramePosition } }
    fun release() {
        if (released) return
        released = true
        line?.let { runCatching { it.stop(); it.flush(); it.close() } }
        playing = PLAYSTATE_STOPPED
    }

    fun setVolume(gain: Float): Int { volume = gain.coerceIn(0f, 1f); return SUCCESS }
    @Suppress("DEPRECATION") fun setStereoVolume(l: Float, r: Float): Int = setVolume(maxOf(l, r))
    fun setPlaybackRate(rate: Int): Int = SUCCESS
    fun attachAuxEffect(effectId: Int): Int = ERROR
    fun setAuxEffectSendLevel(level: Float): Int = SUCCESS
    fun setBufferSizeInFrames(frames: Int): Int = bufferSizeInFrames
    fun setPreferredDevice(d: AudioDeviceInfo?): Boolean = false
    fun getTimestamp(ts: AudioTimestamp): Boolean {
        val l = line ?: return false
        ts.framePosition = l.longFramePosition - framesFlushedOffset
        ts.nanoTime = System.nanoTime()
        return true
    }
    fun setPlaybackPositionUpdateListener(l: OnPlaybackPositionUpdateListener?) {}
    interface OnPlaybackPositionUpdateListener {
        fun onMarkerReached(track: AudioTrack) {}
        fun onPeriodicNotification(track: AudioTrack) {}
    }
    fun addOnRoutingChangedListener(l: Any?, h: android.os.Handler?) {}

    private fun ensure(n: Int): ByteArray { if (scratch.size < n) scratch = ByteArray(n); return scratch }

    private fun push(bytes: ByteArray, n: Int, blocking: Boolean): Int {
        val l = line ?: return ERROR_INVALID_OPERATION
        if (released) return ERROR_DEAD_OBJECT
        if (!blocking) {
            val room = l.available() - l.available() % bytesPerFrame
            if (room <= 0) return 0
            return l.write(bytes, 0, minOf(n, room))
        }
        return l.write(bytes, 0, n)
    }

    private fun clip(v: Float): Short {
        val s = (v * volume * 32767f)
        return (if (s > 32767f) 32767f else if (s < -32768f) -32768f else s).toInt().toShort()
    }

    fun write(data: FloatArray, offset: Int, size: Int, mode: Int): Int {
        val buf = ensure(size * 2)
        var j = 0
        for (i in offset until offset + size) { val s = clip(data[i]).toInt(); buf[j++] = s.toByte(); buf[j++] = (s shr 8).toByte() }
        val w = push(buf, j, mode == WRITE_BLOCKING)
        return if (w < 0) w else w / 2
    }

    fun write(data: ShortArray, offset: Int, size: Int): Int = write(data, offset, size, WRITE_BLOCKING)
    fun write(data: ShortArray, offset: Int, size: Int, mode: Int): Int {
        val buf = ensure(size * 2)
        var j = 0
        for (i in offset until offset + size) {
            val s = if (volume >= 0.999f) data[i].toInt() else (data[i] * volume).toInt()
            buf[j++] = s.toByte(); buf[j++] = (s shr 8).toByte()
        }
        val w = push(buf, j, mode == WRITE_BLOCKING)
        return if (w < 0) w else w / 2
    }

    fun write(data: ByteArray, offset: Int, size: Int): Int = write(data, offset, size, WRITE_BLOCKING)
    fun write(data: ByteArray, offset: Int, size: Int, mode: Int): Int {
        val bb = ByteBuffer.wrap(data, offset, size).order(ByteOrder.LITTLE_ENDIAN)
        return write(bb, size, mode)
    }

    fun write(data: ByteBuffer, size: Int, mode: Int): Int {
        val src = data.duplicate().order(ByteOrder.LITTLE_ENDIAN)
        val n = minOf(size, src.remaining())
        val consumed: Int
        if (encoding == AudioFormat.ENCODING_PCM_FLOAT) {
            val samples = n / 4
            val buf = ensure(samples * 2)
            var j = 0
            for (i in 0 until samples) { val s = clip(src.getFloat()).toInt(); buf[j++] = s.toByte(); buf[j++] = (s shr 8).toByte() }
            val w = push(buf, j, mode == WRITE_BLOCKING)
            consumed = if (w < 0) return w else w * 2
        } else {
            val samples = n / 2
            val buf = ensure(samples * 2)
            var j = 0
            for (i in 0 until samples) {
                val raw = src.getShort().toInt()
                val s = if (volume >= 0.999f) raw else (raw * volume).toInt()
                buf[j++] = s.toByte(); buf[j++] = (s shr 8).toByte()
            }
            val w = push(buf, j, mode == WRITE_BLOCKING)
            consumed = if (w < 0) return w else w
        }
        data.position(data.position() + consumed)
        return consumed
    }

    class Builder {
        private var format: AudioFormat = AudioFormat.Builder().build()
        private var bufferBytes = 0
        fun setAudioAttributes(a: AudioAttributes): Builder = this
        fun setAudioFormat(f: AudioFormat): Builder = apply { format = f }
        fun setBufferSizeInBytes(n: Int): Builder = apply { bufferBytes = n }
        fun setTransferMode(m: Int): Builder = this
        fun setPerformanceMode(m: Int): Builder = this
        fun setSessionId(id: Int): Builder = this
        fun setOffloadedPlayback(v: Boolean): Builder = this
        fun build(): AudioTrack {
            val rate = if (format.sampleRate > 0) format.sampleRate else 44100
            val bytes = if (bufferBytes > 0) bufferBytes else getMinBufferSize(rate, format.channelMask, format.encoding)
            return AudioTrack(rate, format.channelCount, format.encoding, bytes)
        }
    }

    companion object {
        const val STATE_UNINITIALIZED = 0
        const val STATE_INITIALIZED = 1
        const val PLAYSTATE_STOPPED = 1
        const val PLAYSTATE_PAUSED = 2
        const val PLAYSTATE_PLAYING = 3
        const val MODE_STATIC = 0
        const val MODE_STREAM = 1
        const val WRITE_BLOCKING = 0
        const val WRITE_NON_BLOCKING = 1
        const val SUCCESS = 0
        const val ERROR = -1
        const val ERROR_BAD_VALUE = -2
        const val ERROR_INVALID_OPERATION = -3
        const val ERROR_DEAD_OBJECT = -6
        const val PERFORMANCE_MODE_NONE = 0
        const val PERFORMANCE_MODE_LOW_LATENCY = 1
        const val PERFORMANCE_MODE_POWER_SAVING = 2
        @JvmStatic fun getMinBufferSize(sampleRate: Int, channelConfig: Int, encoding: Int): Int =
            (sampleRate / 20) * AudioFormat.channelCountOf(channelConfig) * AudioFormat.bytesPerSample(encoding)
        @JvmStatic fun getNativeOutputSampleRate(streamType: Int): Int = 48000
        @JvmStatic fun isDirectPlaybackSupported(f: AudioFormat, a: AudioAttributes): Boolean = false
    }
}
