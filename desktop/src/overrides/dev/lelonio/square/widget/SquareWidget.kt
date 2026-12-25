// Desktop twin: Windows has no home-screen widgets. The names the app uses stay.
package dev.lelonio.square.widget

import android.content.Context

open class SquareWidget {
    data class NowPlaying(
        val title: String,
        val artist: String,
        val artworkUri: String?,
        val playing: Boolean,
    )

    companion object {
        const val ACTION_OPEN_PLAYLIST = "dev.lelonio.square.widget.OPEN_PLAYLIST"
        const val EXTRA_URI = "dev.lelonio.square.widget.URI"
        const val EXTRA_NAME = "dev.lelonio.square.widget.NAME"
        const val EXTRA_ARTWORK = "dev.lelonio.square.widget.ARTWORK"
        fun publish(context: Context, now: NowPlaying) {}
        fun refresh(context: Context) {}
    }
}
