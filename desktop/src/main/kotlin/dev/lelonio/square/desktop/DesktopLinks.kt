// Spotify links on Windows: pasted into the search box, a link opens what it
// names, as a link tapped on the phone does (MainActivity.onNewIntent there).
package dev.lelonio.square.desktop

import android.net.Uri
import android.widget.Toast
import androidx.compose.runtime.mutableStateOf
import dev.lelonio.square.R
import dev.lelonio.square.data.Jam
import dev.lelonio.square.data.SpotifyCreate
import dev.lelonio.square.data.SpotifyLink
import dev.lelonio.square.desktop.compat.DesktopContext
import dev.lelonio.square.ui.LinkRequest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

object DesktopLinks {
    /** What SquareApp is to open; see its `link`. */
    val link = mutableStateOf<LinkRequest?>(null)

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    /** True when [text] was a link and is being opened, rather than something to search for. */
    fun open(text: String): Boolean {
        val given = text.trim()
        if (!given.startsWith("https://", true) && !given.startsWith("spotify:", true)) return false
        if (given.any(Char::isWhitespace)) return false
        SpotifyCreate.blendTokenIn(given)?.let { token ->
            saying(R.string.blend_joined, R.string.blend_join_failed) { SpotifyCreate.joinBlend(token) }
            return true
        }
        Jam.tokenIn(given)?.let { token ->
            saying(R.string.jam_joined, R.string.jam_join_failed) { Jam.join(token) }
            return true
        }
        val address = Uri.parse(given)
        SpotifyCreate.contributorInviteIn(address)?.let { (playlist, token) ->
            saying(R.string.contributor_joined, R.string.contributor_join_failed) {
                SpotifyCreate.claimContributor(playlist, token)
            }
        }
        val uri = SpotifyLink.parse(address) ?: return false
        link.value = LinkRequest(uri, (link.value?.n ?: 0) + 1)
        return true
    }

    private fun saying(done: Int, failed: Int, act: suspend () -> Boolean) {
        scope.launch {
            val ok = runCatching { act() }.getOrDefault(false)
            val app = DesktopContext.app
            Toast.makeText(app, app.getString(if (ok) done else failed), Toast.LENGTH_SHORT).show()
        }
    }
}
