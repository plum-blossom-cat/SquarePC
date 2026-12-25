// The player the window hands SquareApp: the queue, and the sound.
//
// On Android this is PlaybackService's player, which hands each item to ExoPlayer
// (YouTube, the phone's files) or to librespot (Spotify). Here YouTube songs and
// files on this computer are decoded by FFmpeg and played through Windows audio.
package dev.lelonio.square.desktop.playback

import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Handler
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.SimpleBasePlayer
import androidx.media3.common.util.UnstableApi
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import dev.lelonio.square.backend.PlaybackHost
import dev.lelonio.square.backend.youtube.YouTubeBackend
import org.bytedeco.ffmpeg.global.avutil
import org.bytedeco.javacv.FFmpegFrameGrabber
import org.bytedeco.javacv.FFmpegLogCallback
import java.nio.ShortBuffer
import kotlin.concurrent.thread

@UnstableApi
class DesktopPlayback(private val host: PlaybackHost) : SimpleBasePlayer(host.looper) {
    private val main = Handler(host.looper)
    private val tag = "SquareDesktopPlayer"

    private var items: List<MediaItem> = emptyList()
    private var index = 0
    private var playWhenReady = false
    private var playbackState = Player.STATE_IDLE
    private var repeat = Player.REPEAT_MODE_OFF
    private var shuffle = false
    private var volume = 1f
    @Volatile private var params = androidx.media3.common.PlaybackParameters.DEFAULT
    private var audioAttributes = androidx.media3.common.AudioAttributes.DEFAULT
    private var trackParams = androidx.media3.common.TrackSelectionParameters.DEFAULT
    private var playlistMetadata = androidx.media3.common.MediaMetadata.EMPTY
    private var error: PlaybackException? = null

    /** What plays now, on a thread of its own; replaced on every track change or seek. */
    @Volatile private var session: Session? = null
    /** Where the queue position stands when no session reports one. */
    private var parkedPositionMs = 0L

    init {
        runCatching { FFmpegLogCallback.setLevel(avutil.AV_LOG_ERROR) }
    }

    // ---- state ----

    override fun getState(): State {
        val playlist = items.mapIndexed { i, item ->
            val durationMs = if (i == index) session?.durationMs?.takeIf { it > 0 } else null
            MediaItemData.Builder("$i:${item.mediaId}")
                .setMediaItem(item)
                .setDurationUs(
                    (durationMs ?: item.mediaMetadata.durationMs)?.let { it * 1000 } ?: C.TIME_UNSET,
                )
                .build()
        }
        return State.Builder()
            .setAvailableCommands(Player.Commands.Builder().addAllCommands().build())
            .setPlaylist(playlist)
            .setCurrentMediaItemIndex(if (items.isEmpty()) 0 else index.coerceIn(0, items.lastIndex))
            .setContentPositionMs(PositionSupplier { session?.positionMs() ?: parkedPositionMs })
            .setContentBufferedPositionMs(PositionSupplier { session?.positionMs() ?: parkedPositionMs })
            .setPlayWhenReady(playWhenReady, Player.PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST)
            .setPlaybackState(if (items.isEmpty()) Player.STATE_IDLE else playbackState)
            .setIsLoading(playbackState == Player.STATE_BUFFERING)
            .setPlayerError(error)
            .setRepeatMode(repeat)
            .setShuffleModeEnabled(shuffle)
            .setVolume(volume)
            .setPlaybackParameters(params)
            .setAudioAttributes(audioAttributes)
            .setTrackSelectionParameters(trackParams)
            .setPlaylistMetadata(playlistMetadata)
            .build()
    }

    private fun changed() = main.post { invalidateState() }

    // ---- queue ----

    override fun handleSetMediaItems(mediaItems: MutableList<MediaItem>, startIndex: Int, startPositionMs: Long): ListenableFuture<*> {
        items = mediaItems.toList()
        index = if (startIndex == C.INDEX_UNSET) 0 else startIndex.coerceIn(0, (items.size - 1).coerceAtLeast(0))
        parkedPositionMs = if (startPositionMs == C.TIME_UNSET) 0 else startPositionMs
        restart()
        return done()
    }

    override fun handleAddMediaItems(index: Int, mediaItems: MutableList<MediaItem>): ListenableFuture<*> {
        val at = index.coerceIn(0, items.size)
        items = items.toMutableList().apply { addAll(at, mediaItems) }
        if (items.size == mediaItems.size) restart() else if (at <= this.index) this.index += mediaItems.size
        return done()
    }

    override fun handleRemoveMediaItems(fromIndex: Int, toIndex: Int): ListenableFuture<*> {
        val removingCurrent = index in fromIndex until toIndex
        items = items.toMutableList().apply { subList(fromIndex, toIndex).clear() }
        when {
            removingCurrent -> { index = fromIndex.coerceAtMost((items.size - 1).coerceAtLeast(0)); parkedPositionMs = 0; restart() }
            index >= toIndex -> index -= toIndex - fromIndex
        }
        return done()
    }

    override fun handleMoveMediaItems(fromIndex: Int, toIndex: Int, newIndex: Int): ListenableFuture<*> {
        val current = items.getOrNull(index)
        val list = items.toMutableList()
        val moved = list.subList(fromIndex, toIndex).toList()
        list.subList(fromIndex, toIndex).clear()
        list.addAll(newIndex.coerceIn(0, list.size), moved)
        items = list
        if (current != null) index = items.indexOfFirst { it === current }.coerceAtLeast(0)
        return done()
    }

    override fun handleReplaceMediaItems(fromIndex: Int, toIndex: Int, mediaItems: MutableList<MediaItem>): ListenableFuture<*> {
        val replacingCurrent = index in fromIndex until toIndex
        items = items.toMutableList().apply { subList(fromIndex, toIndex).clear(); addAll(fromIndex, mediaItems) }
        if (replacingCurrent) restart()
        return done()
    }

    // ---- transport ----

    override fun handlePrepare(): ListenableFuture<*> {
        error = null
        if (session == null && items.isNotEmpty()) restart()
        return done()
    }

    override fun handleSetPlayWhenReady(playWhenReady: Boolean): ListenableFuture<*> {
        this.playWhenReady = playWhenReady
        val s = session
        if (s == null && playWhenReady && items.isNotEmpty()) restart() else s?.setPlaying(playWhenReady)
        return done()
    }

    override fun handleStop(): ListenableFuture<*> {
        parkedPositionMs = session?.positionMs() ?: parkedPositionMs
        session?.close(); session = null
        playbackState = Player.STATE_IDLE
        return done()
    }

    override fun handleRelease(): ListenableFuture<*> {
        session?.close(); session = null
        return done()
    }

    override fun handleSeek(mediaItemIndex: Int, positionMs: Long, seekCommand: Int): ListenableFuture<*> {
        val target = if (positionMs == C.TIME_UNSET) 0 else positionMs
        if (mediaItemIndex != C.INDEX_UNSET && mediaItemIndex != index) {
            index = mediaItemIndex.coerceIn(0, (items.size - 1).coerceAtLeast(0))
            parkedPositionMs = target
            restart()
        } else {
            parkedPositionMs = target
            session?.seekTo(target) ?: restart()
        }
        return done()
    }

    override fun handleSetRepeatMode(repeatMode: Int): ListenableFuture<*> { repeat = repeatMode; return done() }
    override fun handleSetShuffleModeEnabled(shuffleModeEnabled: Boolean): ListenableFuture<*> { shuffle = shuffleModeEnabled; return done() }
    override fun handleSetVolume(volume: Float, volumeOperationType: Int): ListenableFuture<*> {
        this.volume = volume; session?.setVolume(volume); return done()
    }
    override fun handleSetPlaybackParameters(playbackParameters: androidx.media3.common.PlaybackParameters): ListenableFuture<*> {
        session?.beforeRateChange()
        params = playbackParameters
        return done()
    }
    override fun handleSetTrackSelectionParameters(trackSelectionParameters: androidx.media3.common.TrackSelectionParameters): ListenableFuture<*> { trackParams = trackSelectionParameters; return done() }
    override fun handleSetPlaylistMetadata(playlistMetadata: androidx.media3.common.MediaMetadata): ListenableFuture<*> { this.playlistMetadata = playlistMetadata; return done() }
    override fun handleSetAudioAttributes(audioAttributes: androidx.media3.common.AudioAttributes, handleAudioFocus: Boolean): ListenableFuture<*> { this.audioAttributes = audioAttributes; return done() }
    override fun handleSetDeviceVolume(deviceVolume: Int, flags: Int): ListenableFuture<*> = done()
    override fun handleIncreaseDeviceVolume(flags: Int): ListenableFuture<*> = done()
    override fun handleDecreaseDeviceVolume(flags: Int): ListenableFuture<*> = done()
    override fun handleSetDeviceMuted(muted: Boolean, flags: Int): ListenableFuture<*> = done()
    override fun handleSetVideoOutput(videoOutput: Any): ListenableFuture<*> = done()
    override fun handleClearVideoOutput(videoOutput: Any?): ListenableFuture<*> = done()

    private fun done(): ListenableFuture<*> = Futures.immediateVoidFuture()

    // ---- the engine ----

    /** Starts the current item from [parkedPositionMs]. */
    private fun restart() {
        session?.close()
        session = null
        error = null
        val item = items.getOrNull(index) ?: run { playbackState = Player.STATE_IDLE; return }
        playbackState = Player.STATE_BUFFERING
        session = Session(item, parkedPositionMs, playWhenReady)
    }

    /** At the end of a track: the next one, by repeat and shuffle, or the end. */
    private fun advance(from: Session) {
        if (session !== from) return
        val next = when {
            repeat == Player.REPEAT_MODE_ONE -> index
            shuffle && items.size > 1 -> (items.indices - index).random()
            index + 1 < items.size -> index + 1
            repeat == Player.REPEAT_MODE_ALL && items.isNotEmpty() -> 0
            else -> -1
        }
        session = null
        parkedPositionMs = 0
        if (next < 0) {
            playbackState = Player.STATE_ENDED
            playWhenReady = false
        } else {
            index = next
            restart()
        }
        invalidateState()
    }

    private fun failed(from: Session, cause: Throwable) {
        if (session !== from) return
        android.util.Log.w(tag, "cannot play ${from.item.mediaId}: $cause", cause)
        error = PlaybackException(cause.message ?: cause.toString(), cause, PlaybackException.ERROR_CODE_IO_UNSPECIFIED)
        session = null
        // As the Android player does: said, and passed over.
        if (index + 1 < items.size) { index++; parkedPositionMs = 0; restart() } else playbackState = Player.STATE_IDLE
        invalidateState()
    }

    private inner class Session(val item: MediaItem, startMs: Long, startPlaying: Boolean) {
        @Volatile var durationMs = item.mediaMetadata.durationMs ?: 0L
        @Volatile private var closed = false
        @Volatile private var seekTo = -1L
        @Volatile private var playing = startPlaying
        private val lock = Object()
        @Volatile private var track: AudioTrack? = null
        @Volatile private var sampleRate = 44100
        /** Position of the first sample since the last seek, and the track's frame count then. */
        @Volatile private var baseMs = startMs
        @Volatile private var baseFrames = 0L
        @Volatile private var framesAtLastWrite = 0L

        init {
            thread(name = "square-audio", isDaemon = true) { run(startMs) }
        }

        fun positionMs(): Long {
            val t = track ?: return baseMs
            val played = (t.playbackHeadPosition.toLong() and 0xffffffffL) - baseFrames
            // Sped up, a second out of the speaker is more than a second of the song.
            return baseMs + (played.coerceAtLeast(0) * 1000 / sampleRate * params.speed).toLong()
        }

        /** What has played so far counted at the old speed, before a new one is set. */
        fun beforeRateChange() {
            val t = track ?: return
            val at = positionMs()
            baseFrames = t.playbackHeadPosition.toLong() and 0xffffffffL
            baseMs = at
        }

        fun setPlaying(on: Boolean) {
            playing = on
            track?.let { if (on) it.play() else it.pause() }
            synchronized(lock) { lock.notifyAll() }
        }

        fun setVolume(v: Float) { track?.setVolume(v) }

        fun seekTo(ms: Long) {
            seekTo = ms
            baseMs = ms
            track?.let { baseFrames = it.playbackHeadPosition.toLong() and 0xffffffffL }
            synchronized(lock) { lock.notifyAll() }
        }

        fun close() {
            closed = true
            synchronized(lock) { lock.notifyAll() }
            track?.let { runCatching { it.pause(); it.flush() } }
        }

        private fun run(startMs: Long) {
            var grabber: FFmpegFrameGrabber? = null
            var effects: EffectChain? = null
            try {
                val source = Sources.open(host.context, item)
                if (closed) return
                grabber = source.grabber()
                grabber.sampleFormat = avutil.AV_SAMPLE_FMT_S16
                grabber.audioChannels = 2
                grabber.start()
                if (startMs > 0) grabber.setTimestamp(startMs * 1000, true)
                val length = grabber.lengthInTime / 1000
                if (length > 0) durationMs = length
                sampleRate = grabber.sampleRate.takeIf { it > 0 } ?: 44100

                val out = AudioTrack.Builder()
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                            .build(),
                    )
                    .setBufferSizeInBytes(sampleRate * 4 / 4) // a quarter of a second
                    .build()
                out.setVolume(volume)
                track = out
                baseFrames = 0
                if (playing) out.play()
                main.post { if (session === this) { playbackState = Player.STATE_READY; invalidateState() } }

                val chain = EffectChain(sampleRate).also { effects = it }
                val write = { pcm: ShortArray, frames: Int ->
                    var written = 0
                    while (written < frames * 2 && !closed && seekTo < 0) {
                        val w = out.write(pcm, written, frames * 2 - written)
                        if (w <= 0) break
                        written += w
                    }
                }
                var chunk = ShortArray(0)
                while (!closed) {
                    val seek = seekTo
                    if (seek >= 0) {
                        seekTo = -1
                        out.pause(); out.flush()
                        chain.reset()
                        grabber.setTimestamp(seek * 1000, true)
                        baseFrames = out.playbackHeadPosition.toLong() and 0xffffffffL
                        baseMs = seek
                        if (playing) out.play()
                        changed()
                    }
                    if (!playing) {
                        synchronized(lock) { if (!playing && !closed && seekTo < 0) lock.wait(200) }
                        continue
                    }
                    val frame = grabber.grabSamples() ?: break
                    val buf = frame.samples?.firstOrNull() as? ShortBuffer ?: continue
                    val n = buf.remaining()
                    if (chunk.size < n) chunk = ShortArray(n)
                    buf.get(chunk, 0, n)
                    chain.process(chunk, n / 2, params.speed, params.pitch, write)
                }
                if (closed) return
                chain.end(params.speed, params.pitch, write)
                // Let the last of it out of the speaker before moving on.
                // By the speaker as well as by the clock: after a change of speed the
                // clock can stop a moment short of the end, and was then waited for
                // for ever. Paused here, it waits.
                var head = -1
                var still = 0
                while (!closed && still < 8 && positionMs() < durationMs - 50) {
                    if (playing) {
                        val now = out.playbackHeadPosition
                        if (now == head) still++ else still = 0
                        head = now
                    }
                    Thread.sleep(50)
                }
                if (!closed) main.post { advance(this) }
            } catch (t: Throwable) {
                if (!closed) main.post { failed(this, t) }
            } finally {
                runCatching { grabber?.stop(); grabber?.release() }
                effects?.close()
                track?.let { runCatching { it.release() } }
            }
        }
    }
}
