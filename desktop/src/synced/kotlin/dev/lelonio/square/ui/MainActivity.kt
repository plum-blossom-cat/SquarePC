// Desktop twin of MainActivity. The Android activity binds to the playback
// service and hands SquareApp its controller; on Windows the window (Main.kt)
// does that, and this keeps the activity's queue-building verbatim: play,
// enqueue and the media items it makes.
package dev.lelonio.square.ui

import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import dev.lelonio.square.data.CatalogTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import dev.lelonio.square.desktop.compat.*

class MainActivity(
    private val app: dev.lelonio.square.SquareApplication,
    private val player: () -> androidx.media3.common.Player?,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    fun play(
        tracks: List<CatalogTrack>,
        index: Int,
        contextUri: String? = null,
        asContext: Boolean = false,
        contextLabel: String = "",
        /**
         * Where in the track to start, for playback that is being picked up
         * rather than begun: bringing the music back from another device is the
         * one caller that has somewhere to resume from. Starting at zero and
         * seeking afterwards is not the same thing, and sounds like it: the
         * track begins, then jumps.
         */
        positionMs: Long = 0L,
    ) {
        val player = player() ?: return

        // An episode picks up where the listener left it, from whichever list
        // it was tapped in; see EpisodeProgress.
        val tapped = tracks.getOrNull(index)
        @Suppress("NAME_SHADOWING")
        val positionMs = if (positionMs == 0L && tapped?.isEpisode == true) {
            app.episodeProgress.resumeFor(tapped)
        } else {
            positionMs
        }

        // Offline, the queue is only what can actually be played.
        //
        // The rows for the rest are already inert, so nothing here is being
        // taken away that the listener could have chosen — but a queue is not
        // only what was tapped. Left whole it would advance into a track that
        // cannot be fetched, and the silence after a downloaded song would look
        // like the download had failed rather than like the song after it was
        // never here. Files on the phone play in every mode; they were never
        // coming over the network.
        val reachable = if (!dev.lelonio.square.playback.OfflineMode.active.value) {
            tracks
        } else {
            val here = app
                .downloads.files.value
            tracks.filter { it.uri.startsWith("local:") || it.localFile != null || it.uri in here }
        }

        // One player plays a queue: Spotify's engine or the phone's own files,
        // not both. A Spotify playlist's local entries are Spotify's to play —
        // the engine opens the matched file between the streamed tracks — and
        // an entry with no file on this phone is left out, as the engine could
        // only skip it. The phone's own shelf plays on the files' own player.
        val local = dev.lelonio.square.data.LocalLibrary
        val tappedLocal = tracks.getOrNull(index)?.uri?.let(local::isLocal) == true
        val playable = reachable.filter {
            local.isLocal(it.uri) == tappedLocal && (!local.isSpotifyLocal(it.uri) || it.localFile != null)
        }
        if (playable.isEmpty()) return

        // The song that was tapped keeps its place, wherever the filtering left
        // it; falling back to the top rather than to whatever now sits at the
        // old index, which would be a different song entirely.
        val wanted = tracks.getOrNull(index)?.uri
        val start = playable.indexOfFirst { it.uri == wanted }.coerceAtLeast(0)

        // Another device playing the account: the song goes there, as in
        // Spotify's own apps, rather than starting here and taking the music
        // away from it. Only when that device will not take it does it play here.
        val remote = dev.lelonio.square.data.RemoteConnect.devices.value
            .firstOrNull { it.active && !it.isThisPhone }
        // A playlist with this computer's files in it goes without them: only a
        // file tapped is a reason to play here.
        val streamed = playable.filter { it.uri.startsWith("spotify:track:") || it.uri.startsWith("spotify:episode:") }
        val streamable = streamed.any { it.uri == playable[start].uri }
        if (remote != null && dev.lelonio.square.data.RemoteConnect.elsewhereActive.value && streamable) {
            val at = streamed.indexOfFirst { it.uri == playable[start].uri }
            val from = (at - REMOTE_BEFORE).coerceAtLeast(0)
            val window = streamed.subList(from, minOf(streamed.size, at + REMOTE_AFTER)).map { it.uri }
            val source = contextUri?.takeIf { asContext && it.startsWith("spotify:") }
            scope.launch {
                val sent = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    runCatching {
                        dev.lelonio.square.playback.soloist.SoloistEngine.playListOn(remote.id, window, at - from, positionMs, source)
                    }.getOrDefault(false)
                }
                if (sent) {
                    android.util.Log.i("SquareUi", "played on ${remote.name}: ${window.size} songs at ${at - from}")
                } else {
                    android.util.Log.w("SquareUi", "${remote.name} would not play it; playing here")
                    playHere(player, playable, start, positionMs, contextUri, asContext, contextLabel, tappedLocal)
                }
            }
            return
        }
        playHere(player, playable, start, positionMs, contextUri, asContext, contextLabel, tappedLocal)
    }

    private fun playHere(
        player: androidx.media3.common.Player,
        playable: List<CatalogTrack>,
        start: Int,
        positionMs: Long,
        contextUri: String?,
        asContext: Boolean,
        contextLabel: String,
        tappedLocal: Boolean,
    ) {
        player.setMediaItems(
            // The phone's files out of a Spotify playlist are not that
            // playlist to the engine, which would load the context from
            // Spotify and play its tracks instead.
            playable.map {
                val spotifyContext = tappedLocal && contextUri?.startsWith("spotify:") == true
                toMediaItem(it, contextUri.takeUnless { spotifyContext }, asContext && !spotifyContext, contextLabel)
            },
            start,
            positionMs,
        )
        player.prepare()
        player.play()
    }

    /**
     * Appends one track to the end of the queue.
     *
     * Starts playback when nothing is loaded: queueing onto an idle player and
     * having nothing happen reads as the gesture having failed.
     */
    fun enqueue(track: CatalogTrack) {
        val player = player() ?: return
        val wasEmpty = player.mediaItemCount == 0
        // The index is a formality: the item asks to play next and the queue in
        // the service picks the place, because only it knows where the run of
        // already-queued tracks ends.
        player.addMediaItem(toMediaItem(track, playNext = true))
        if (wasEmpty) {
            player.prepare()
            player.play()
        } else {
            // Said, because nothing on screen changes: the song went somewhere
            // the listener cannot see from here.
            android.widget.Toast.makeText(
                app,
                app.getString(dev.lelonio.square.R.string.added_to_queue, track.name),
                android.widget.Toast.LENGTH_SHORT,
            ).show()
        }
    }

    /**
     * Appends multiple tracks to the end of the queue (used for continuous Autoplay).
     */
    fun enqueueAll(tracks: List<CatalogTrack>) {
        val player = player() ?: return
        if (tracks.isEmpty()) return
        val wasEmpty = player.mediaItemCount == 0
        val items = tracks.map { toMediaItem(it, playNext = false) }
        player.addMediaItems(items)
        if (wasEmpty) {
            player.prepare()
            player.play()
        }
    }

    private fun toMediaItem(
        track: CatalogTrack,
        contextUri: String? = null,
        asContext: Boolean = false,
        contextLabel: String = "",
        playNext: Boolean = false,
    ): MediaItem =
        MediaItem.Builder()
            // The media id carries the track's URI; PlayQueue refuses anything else.
            .setMediaId(track.uri)
            // The same URI again, as the thing to play. The librespot player
            // ignores it and works off the media id, but ExoPlayer — which is
            // what the YouTube backend uses — plays the URI and nothing else;
            // its resolver turns a `ytmusic:` one into a real stream at load.
            .setUri(track.uri)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(track.name)
                    .setArtist(track.artist)
                    .setAlbumTitle(track.album)
                    // Left unset when unknown rather than sent as zero: some of
                    // YouTube's shelves carry no length, and a zero here would
                    // win over the one the player works out from the stream.
                    .setDurationMs(track.durationMs.takeIf { it > 0 })
                    // The copy saved beside the download, when there is one.
                    //
                    // Not a fallback but a preference, the same way the app's
                    // own artwork reads it: the URL names the picture, so the
                    // bytes cannot have changed, and a file plays offline while
                    // a URL is a fetch that fails. The notification was the one
                    // place still handed the URL, so a downloaded song played
                    // with a blank tile on the lock screen.
                    .setArtworkUri(
                        track.artworkUrl?.let { url ->
                            dev.lelonio.square.download.DownloadExtras.fileOf(url, "art")
                                ?.let(android.net.Uri::fromFile)
                                ?: android.net.Uri.parse(url)
                        },
                    )
                    // Where the queue came from, carried with the item because
                    // the engine lives in the service and this is the only
                    // channel between them that survives the session boundary.
                    .setExtras(
                        android.os.Bundle().apply {
                            contextUri?.let { putString(EXTRA_CONTEXT_URI, it) }
                            putBoolean(EXTRA_CONTEXT_ORDERED, asContext)
                            if (contextLabel.isNotEmpty()) {
                                putString(EXTRA_CONTEXT_LABEL, contextLabel)
                            }
                            // So the artist's name in the player is a way to
                            // reach them, rather than a caption.
                            track.artistUri?.let { putString(EXTRA_ARTIST_URI, it) }
                            // And the record, so its name under the title is a
                            // way in as well.
                            track.albumUri?.let { putString(EXTRA_ALBUM_URI, it) }
                            // Marked in the player the way every other client
                            // marks it, and only when it is true.
                            if (track.explicit) putBoolean(EXTRA_EXPLICIT, true)
                            // And each credited artist separately, so a track
                            // by two people opens the one that was pressed.
                            val credited = track.artists.filter { it.uri != null }
                            if (credited.isNotEmpty()) {
                                putStringArrayList(
                                    EXTRA_ARTIST_NAMES,
                                    ArrayList(credited.map { it.name }),
                                )
                                putStringArrayList(
                                    EXTRA_ARTIST_URIS,
                                    ArrayList(credited.map { it.uri!! }),
                                )
                            }
                            if (playNext) putBoolean(EXTRA_PLAY_NEXT, true)
                        },
                    )
                    .build(),
            )
            .build()
}

/** A `spotify:` URI the app was opened with, and which opening it was. */
data class LinkRequest(
    val uri: String,
    val n: Int,
    val name: String = "",
    val artworkUrl: String? = null,
    /** A playlist of the current source, from the widget, rather than a Spotify link. */
    val fromWidget: Boolean = false,
)

/** Key for the context URI carried in a media item's metadata extras. */
const val EXTRA_CONTEXT_URI = "dev.lelonio.square.CONTEXT_URI"

/** Whether that queue is the context in its own order; see SquareApp's `onPlay`. */
const val EXTRA_CONTEXT_ORDERED = "dev.lelonio.square.CONTEXT_ORDERED"

/**
 * Set by "add to queue": play this right after the current track rather than at
 * the end of the queue.
 */
const val EXTRA_PLAY_NEXT = "dev.lelonio.square.PLAY_NEXT"

/** What to show the listener: "Playlist · Estate 2025", "Ricerca". */
const val EXTRA_CONTEXT_LABEL = "dev.lelonio.square.CONTEXT_LABEL"

/** The first artist's own uri, so the player's second line can be opened. */
const val EXTRA_ARTIST_URI = "dev.lelonio.square.ARTIST_URI"

/** The record the playing track is from; see [EXTRA_ARTIST_URI]. */
const val EXTRA_ALBUM_URI = "dev.lelonio.square.ALBUM_URI"

/** Whether the track carries Spotify's explicit-content rating. */
const val EXTRA_EXPLICIT = "dev.lelonio.square.EXPLICIT"

/** Every credited artist, in order, as two lists that line up. */
const val EXTRA_ARTIST_NAMES = "dev.lelonio.square.ARTIST_NAMES"
const val EXTRA_ARTIST_URIS = "dev.lelonio.square.ARTIST_URIS"

/** How much of the list goes to another device around the song tapped. */
private const val REMOTE_BEFORE = 50
private const val REMOTE_AFTER = 300
