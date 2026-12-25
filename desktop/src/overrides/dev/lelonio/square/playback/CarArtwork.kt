// Desktop twin of CarArtwork: on Android it serves covers to Android Auto under
// addresses of the app's own. No car here, so every cover keeps its address.
package dev.lelonio.square.playback

import android.net.Uri

object CarArtwork {
    fun toCar(uri: Uri?): Uri? = uri
    fun toWeb(uri: Uri?): Uri? = uri
    fun toWeb(text: String?): String? = text
}

/** From CarArtworkPlayer, which is not here: no sung line ever stands in the artist's place. */
fun artistOf(metadata: androidx.media3.common.MediaMetadata): String = metadata.artist?.toString().orEmpty()
