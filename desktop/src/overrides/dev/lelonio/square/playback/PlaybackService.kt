// Desktop twin of the Android PlaybackService. On Android it is the media-session
// service that owns the players; on Windows the app process owns them directly
// (see dev.lelonio.square.desktop.DesktopPlayback), so this keeps only the entry
// points the rest of the app calls.
package dev.lelonio.square.playback

import dev.lelonio.square.desktop.compat.*

class PlaybackService {
    companion object {
        const val ACTION_CONNECT = "dev.lelonio.square.action.CONNECT"

        /** Android starts the service so the Spotify session comes up; the desktop host is always up. */
        fun connect(context: android.content.Context) {}
    }
}
