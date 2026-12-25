// What PlaybackService does on Android, for the window: chooses the player for the
// source the listener picked (librespot for Spotify, the FFmpeg player for YouTube
// Music) and starts the Spotify engine once signed in. The engine start below is
// the Android service's connectEngine, kept as close to it as the desktop allows.
package dev.lelonio.square.desktop.playback

import androidx.media3.common.Player
import dev.lelonio.square.SquareApplication
import dev.lelonio.square.auth.SpotifyOAuth
import dev.lelonio.square.backend.BackendId
import dev.lelonio.square.nativecore.NativeBridge
import dev.lelonio.square.playback.LibrespotPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class DesktopService(private val app: SquareApplication) {
    private val tag = "SquareDesktopService"
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val _player = MutableStateFlow<Player?>(null)
    /** The player SquareApp drives; changes when the source does. */
    val player: StateFlow<Player?> = _player

    private var kind: BackendId? = null
    @Volatile private var librespot: LibrespotPlayer? = null
    @Volatile private var engineStarted = false

    fun start() {
        // Where the song is heard to be, for the time shown and the lyrics.
        dev.lelonio.square.playback.HeardPosition.player = { _player.value }
        // The keeper starts the engine again, or rebuilds its session, when it
        // came up without one (Spotify unreachable for a moment): as on Android.
        dev.lelonio.square.playback.SessionKeeper.engine = dev.lelonio.square.playback.SessionKeeper.Engine(
            running = { engineStarted },
            start = { connectEngine() },
        )
        scope.launch {
            app.preferences.backend.collect { backend -> use(backend) }
        }
        followEffects()
        // Why the downloads stopped, where Spotify refuses the account their keys:
        // Android leaves a notification (DownloadService.notifyRefused).
        scope.launch {
            var said = false
            app.downloadQueue.status.collect { status ->
                val refused = !status.running && app.downloadQueue.stoppedForAccount
                if (refused && !said) {
                    android.widget.Toast.makeText(app, app.getString(dev.lelonio.square.R.string.download_refused_account), android.widget.Toast.LENGTH_LONG).show()
                }
                said = refused
            }
        }
        // Another device's track, named where that device did not name it.
        scope.launch {
            dev.lelonio.square.data.RemoteConnect.playback.collect { remote ->
                if (remote != null) runCatching { describeRemote(remote) }
            }
        }
        // Signing in happens while the app runs: the engine comes up as soon as it can.
        scope.launch {
            while (true) {
                if (kind == BackendId.SPOTIFY && !engineStarted && app.spotifySignedIn) connectEngine()
                delay(2_000)
            }
        }
    }

    /** PlaybackService's: speed, pitch and which stretcher, on whichever player is in front. */
    private fun followEffects() {
        val output = app.spotifyBackend.audioOutput
        scope.launch {
            kotlinx.coroutines.flow.combine(
                dev.lelonio.square.playback.AudioEffects.speed,
                dev.lelonio.square.playback.AudioEffects.pitch,
                _player,
            ) { speed, pitch, player -> Triple(speed, pitch, player) }.collect { (speed, pitch, player) ->
                val wanted = androidx.media3.common.PlaybackParameters(speed, pitch)
                val spotify = librespot
                if (spotify != null) {
                    output.setSpeedAndPitch(speed, pitch)
                    if (spotify.playbackParameters != wanted) spotify.restorePlaybackParameters(speed, pitch)
                } else if (player != null && player.playbackParameters != wanted) {
                    player.playbackParameters = wanted
                }
            }
        }
    }

    private fun use(backend: BackendId) {
        if (backend == kind && _player.value != null) return
        _player.value?.let { runCatching { it.stop(); it.release() } }
        kind = backend
        // Another device's playback is Spotify's: left on, it stayed in YouTube's player.
        if (backend != BackendId.SPOTIFY) dev.lelonio.square.data.RemoteConnect.clear()
        // Leaving Spotify stops its engine; coming back has to start it again.
        engineStarted = false
        _player.value = when (backend) {
            BackendId.SPOTIFY -> spotifyPlayer()
            else -> { librespot = null; DesktopPlayback(MainHost) }
        }
        android.util.Log.i(tag, "player for $backend")
    }

    private fun spotifyPlayer(): Player {
        val built = app.spotifyBackend.createPlayer(MainHost) as LibrespotPlayer
        librespot = built
        val output = app.spotifyBackend.audioOutput
        runCatching {
            NativeBridge.initContext(app)
            NativeBridge.setAudioOutput(output)
        }.onFailure { android.util.Log.e(tag, "Spotify engine not loaded: $it", it) }
        return built
    }

    /** PlaybackService.connectEngine, on the desktop. */
    // Off the window's thread, which is drawing the first frame when this starts:
    // every step of the connection used to wait its turn behind that.
    private fun connectEngine() = scope.launch(Dispatchers.Default) {
        if (!app.spotifySignedIn) return@launch
        val engine = librespot ?: return@launch
        // One at a time: the loop above and the keeper may both ask.
        synchronized(this@DesktopService) {
            if (engineStarted) return@launch
            engineStarted = true
        }
        withContext(Dispatchers.IO) {
            app.downloads.load()
            runCatching { NativeBridge.setDownloadRoot(app.downloads.root.absolutePath) }
        }
        runCatching {
            val kept = dev.lelonio.square.auth.EngineCredentials.exist(app)
            val accessToken = runCatching { app.tokenStore.validAccessToken() }
                .getOrElse { error -> if (!kept) throw error; "" }
            withContext(Dispatchers.IO) {
                val begin = {
                    NativeBridge.start(
                        clientId = SpotifyOAuth.CLIENT_ID,
                        deviceName = dev.lelonio.square.playback.ConnectName.of(app),
                        deviceId = app.preferences.deviceId(),
                        accessToken = accessToken,
                        credentialsDir = app.filesDir.resolve("librespot").absolutePath,
                        cacheDir = app.cacheDir.absolutePath,
                        language = app.language.language(),
                        bitrateKbps = app.quality.bitrateKbps().also {
                            applyNormalisation(app.preferences.normalisationDb.value)
                        },
                        crossfadeMs = app.crossfade.durationMs(),
                        listener = engine,
                    )
                }
                try {
                    begin()
                } catch (already: IllegalStateException) {
                    if (already.message?.contains("already started") != true) throw already
                    runCatching { NativeBridge.shutdown() }
                    begin()
                }
                runCatching { NativeBridge.setSkipFade(app.preferences.skipFadeMs()) }
            }
        }.onFailure { error ->
            engineStarted = false
            android.util.Log.e(tag, "engine start failed: $error", error)
            dev.lelonio.square.playback.OfflineMode.setNoSession(true)
            dev.lelonio.square.playback.SessionKeeper.sessionMissing()
            if (error.message?.contains("premium account required") == true) {
                app.tokenStore.clear()
                dev.lelonio.square.auth.EngineCredentials.clear(app)
                withContext(Dispatchers.Main) {
                    android.widget.Toast.makeText(app, app.getString(dev.lelonio.square.R.string.premium_required), android.widget.Toast.LENGTH_LONG).show()
                }
            }
        }.onSuccess {
            val offline = runCatching { NativeBridge.isOffline }.getOrDefault(false)
            dev.lelonio.square.playback.OfflineMode.setNoSession(offline)
            android.util.Log.i(tag, if (offline) "engine started offline" else "engine connected")
            if (offline) dev.lelonio.square.playback.SessionKeeper.sessionMissing()
            dev.lelonio.square.data.LocalFileBindings.push()
        }
    }

    private fun applyNormalisation(db: Int) {
        val off = db == dev.lelonio.square.data.Normalisation.OFF
        runCatching { NativeBridge.setNormalisation(!off, if (off) 0f else db.toFloat()) }
    }

    /** Upcoming tracks already asked about, so a run of updates asks once. */
    private val askedNext = mutableSetOf<String>()

    /**
     * PlaybackService.describeRemote, on the desktop: whether a client publishes
     * a title, artist and cover beside the uri is up to that client (another
     * Square does not), so they are read from the catalogue by the uri.
     */
    private suspend fun describeRemote(playback: dev.lelonio.square.data.RemotePlayback) {
        val unnamed = playback.next.filter { it.title.isEmpty() && it.uri !in askedNext }
            .map { it.uri }.filter { it.startsWith("spotify:track:") }
        if (unnamed.isNotEmpty()) {
            if (askedNext.size > 500) askedNext.clear()
            val read = runCatching { withContext(Dispatchers.IO) { dev.lelonio.square.data.Catalog.tracks(unnamed) } }
                .getOrDefault(emptyList())
                .map { dev.lelonio.square.data.RemoteTrack(it.uri, it.name, it.artist, it.artworkUrl.orEmpty()) }
            askedNext += read.map { it.uri }
            if (read.isNotEmpty()) dev.lelonio.square.data.RemoteConnect.describeNext(read)
        }
        if (playback.title.isNotEmpty() && playback.artist.isNotEmpty() && playback.coverUri.isNotEmpty()) return
        val track = runCatching {
            withContext(Dispatchers.IO) { app.activeBackend.tracksOf(playback.uri).firstOrNull() }
        }.onFailure { android.util.Log.w(tag, "cannot read ${playback.uri}: $it") }.getOrNull() ?: return
        dev.lelonio.square.data.RemoteConnect.describe(
            playback.copy(
                title = playback.title.ifEmpty { track.name },
                artist = playback.artist.ifEmpty { track.artist },
                album = playback.album.ifEmpty { track.album },
                coverUri = playback.coverUri.ifEmpty { track.artworkUrl.orEmpty() },
            ),
        )
    }
}
