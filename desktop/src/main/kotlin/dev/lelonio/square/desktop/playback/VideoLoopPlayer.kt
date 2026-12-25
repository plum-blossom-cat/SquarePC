package dev.lelonio.square.desktop.playback

import androidx.media3.common.AudioAttributes
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer

/** The player behind the short video loops; frames are drawn by the desktop video engine once attached. */
@UnstableApi
class VideoLoopPlayer : QueuePlayer(MainHost), ExoPlayer

/** A PlaybackHost on the UI thread, for players the UI makes itself. */
object MainHost : dev.lelonio.square.backend.PlaybackHost {
    override val context: android.content.Context get() = dev.lelonio.square.desktop.compat.DesktopContext.app
    override val looper: android.os.Looper get() = android.os.Looper.getMainLooper()
}
