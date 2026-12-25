// Desktop twin: Spotify always plays through librespot on the desktop; the Web
// Playback SDK fallback (Widevine in a WebView) is Android-only.
package dev.lelonio.square.backend.spotify

import android.content.Context
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

object SpotifyWebPlayback {
    private val _accountRefused = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val accountRefused: SharedFlow<Unit> = _accountRefused.asSharedFlow()
    fun reportAccountRefused() { _accountRefused.tryEmit(Unit) }
    fun needed(context: Context): Boolean = false
}
