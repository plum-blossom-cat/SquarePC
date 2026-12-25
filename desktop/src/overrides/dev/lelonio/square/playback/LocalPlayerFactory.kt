// Desktop twin: the files on this computer play through the desktop player.
package dev.lelonio.square.playback

import androidx.media3.common.Player
import dev.lelonio.square.backend.PlaybackHost

object LocalPlayerFactory {
    fun create(host: PlaybackHost): Player = dev.lelonio.square.desktop.playback.DesktopPlayers.local(host)
}
