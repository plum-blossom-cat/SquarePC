package dev.lelonio.square.desktop.playback

import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.SimpleBasePlayer
import androidx.media3.common.util.UnstableApi
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import dev.lelonio.square.backend.PlaybackHost

/** The players behind each backend on the desktop. */
object DesktopPlayers {
    fun youtube(host: PlaybackHost): Player = QueuePlayer(host)
    fun local(host: PlaybackHost): Player = QueuePlayer(host)
}

/**
 * Holds the queue and the transport state the UI shows, without sound yet.
 * The engines that decode (YouTube's AAC, local files) slot in behind it.
 */
@UnstableApi
open class QueuePlayer(host: PlaybackHost) : SimpleBasePlayer(host.looper) {
    private var items: List<MediaItem> = emptyList()
    private var index = 0
    private var positionMs = 0L
    private var playWhenReady = false
    private var playbackState = Player.STATE_IDLE
    private var repeat = Player.REPEAT_MODE_OFF
    private var shuffle = false
    private var volume = 1f
    private var params = androidx.media3.common.PlaybackParameters.DEFAULT
    private var audioAttributes = androidx.media3.common.AudioAttributes.DEFAULT
    private var trackParams = androidx.media3.common.TrackSelectionParameters.DEFAULT
    private var playlistMetadata = androidx.media3.common.MediaMetadata.EMPTY
    private var deviceVolume = 15
    private var deviceMuted = false

    override fun getState(): State {
        val playlist = items.mapIndexed { i, item ->
            MediaItemData.Builder("$i:${item.mediaId}").setMediaItem(item).build()
        }
        return State.Builder()
            .setAvailableCommands(
                Player.Commands.Builder().addAllCommands().build(),
            )
            .setPlaylist(playlist)
            .setCurrentMediaItemIndex(if (items.isEmpty()) 0 else index.coerceIn(0, items.lastIndex))
            .setContentPositionMs(positionMs)
            .setPlayWhenReady(playWhenReady, Player.PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST)
            .setPlaybackState(if (items.isEmpty()) Player.STATE_IDLE else playbackState)
            .setRepeatMode(repeat)
            .setShuffleModeEnabled(shuffle)
            .setVolume(volume)
            .setPlaybackParameters(params)
            .setAudioAttributes(audioAttributes)
            .setTrackSelectionParameters(trackParams)
            .setPlaylistMetadata(playlistMetadata)
            .setDeviceVolume(deviceVolume)
            .setIsDeviceMuted(deviceMuted)
            .setDeviceInfo(DEVICE)
            .build()
    }

    override fun handleSetMediaItems(mediaItems: MutableList<MediaItem>, startIndex: Int, startPositionMs: Long): ListenableFuture<*> {
        items = mediaItems.toList()
        index = if (startIndex == androidx.media3.common.C.INDEX_UNSET) 0 else startIndex
        positionMs = if (startPositionMs == androidx.media3.common.C.TIME_UNSET) 0 else startPositionMs
        return done()
    }

    override fun handleAddMediaItems(index: Int, mediaItems: MutableList<MediaItem>): ListenableFuture<*> {
        items = items.toMutableList().apply { addAll(index.coerceIn(0, size), mediaItems) }
        return done()
    }

    override fun handleRemoveMediaItems(fromIndex: Int, toIndex: Int): ListenableFuture<*> {
        items = items.toMutableList().apply { subList(fromIndex, toIndex).clear() }
        if (index >= toIndex) index -= toIndex - fromIndex else if (index >= fromIndex) index = fromIndex
        return done()
    }

    override fun handleMoveMediaItems(fromIndex: Int, toIndex: Int, newIndex: Int): ListenableFuture<*> {
        val list = items.toMutableList()
        val moved = list.subList(fromIndex, toIndex).toList()
        list.subList(fromIndex, toIndex).clear()
        list.addAll(newIndex.coerceIn(0, list.size), moved)
        items = list
        return done()
    }

    override fun handleReplaceMediaItems(fromIndex: Int, toIndex: Int, mediaItems: MutableList<MediaItem>): ListenableFuture<*> {
        items = items.toMutableList().apply { subList(fromIndex, toIndex).clear(); addAll(fromIndex, mediaItems) }
        return done()
    }

    override fun handlePrepare(): ListenableFuture<*> { playbackState = Player.STATE_READY; return done() }
    override fun handleSetPlayWhenReady(playWhenReady: Boolean): ListenableFuture<*> { this.playWhenReady = playWhenReady; return done() }
    override fun handleStop(): ListenableFuture<*> { playbackState = Player.STATE_IDLE; playWhenReady = false; return done() }
    override fun handleRelease(): ListenableFuture<*> = done()
    override fun handleSetRepeatMode(repeatMode: Int): ListenableFuture<*> { repeat = repeatMode; return done() }
    override fun handleSetShuffleModeEnabled(shuffleModeEnabled: Boolean): ListenableFuture<*> { shuffle = shuffleModeEnabled; return done() }
    override fun handleSetVolume(volume: Float, volumeOperationType: Int): ListenableFuture<*> { this.volume = volume; return done() }

    override fun handleSeek(mediaItemIndex: Int, positionMs: Long, seekCommand: Int): ListenableFuture<*> {
        if (mediaItemIndex != androidx.media3.common.C.INDEX_UNSET) index = mediaItemIndex
        this.positionMs = if (positionMs == androidx.media3.common.C.TIME_UNSET) 0 else positionMs
        return done()
    }

    // Every command the state advertises has to be handled, or media3 throws.
    override fun handleSetPlaybackParameters(playbackParameters: androidx.media3.common.PlaybackParameters): ListenableFuture<*> { params = playbackParameters; return done() }
    override fun handleSetTrackSelectionParameters(trackSelectionParameters: androidx.media3.common.TrackSelectionParameters): ListenableFuture<*> { trackParams = trackSelectionParameters; return done() }
    override fun handleSetPlaylistMetadata(playlistMetadata: androidx.media3.common.MediaMetadata): ListenableFuture<*> { this.playlistMetadata = playlistMetadata; return done() }
    override fun handleSetAudioAttributes(audioAttributes: androidx.media3.common.AudioAttributes, handleAudioFocus: Boolean): ListenableFuture<*> { this.audioAttributes = audioAttributes; return done() }
    override fun handleSetDeviceVolume(deviceVolume: Int, flags: Int): ListenableFuture<*> { this.deviceVolume = deviceVolume.coerceIn(0, 15); return done() }
    override fun handleIncreaseDeviceVolume(flags: Int): ListenableFuture<*> { deviceVolume = (deviceVolume + 1).coerceAtMost(15); return done() }
    override fun handleDecreaseDeviceVolume(flags: Int): ListenableFuture<*> { deviceVolume = (deviceVolume - 1).coerceAtLeast(0); return done() }
    override fun handleSetDeviceMuted(muted: Boolean, flags: Int): ListenableFuture<*> { deviceMuted = muted; return done() }
    /** Video surfaces: accepted, so a video can be asked for; frames come with the video engine. */
    override fun handleSetVideoOutput(videoOutput: Any): ListenableFuture<*> = done()
    override fun handleClearVideoOutput(videoOutput: Any?): ListenableFuture<*> = done()

    private fun done(): ListenableFuture<*> = Futures.immediateVoidFuture()

    private companion object {
        val DEVICE: androidx.media3.common.DeviceInfo =
            androidx.media3.common.DeviceInfo.Builder(androidx.media3.common.DeviceInfo.PLAYBACK_TYPE_LOCAL).setMaxVolume(15).build()
    }
}
