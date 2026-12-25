// Windows: what fills the docked player under the cover and the controls.
//
// On a phone the player is one screen and its views (lyrics, queue, credits)
// take turns in it. Docked beside the pages it is a tall column with room to
// spare, so a little of each is laid out in it at once, as cards: the line
// being sung, what plays next, who made it. Each card opens its full view,
// which the window shows to the left of the player.
package dev.lelonio.square.ui.player

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lelonio.square.backend.spotify.SpotifyCredits
import dev.lelonio.square.data.CatalogArtist
import dev.lelonio.square.data.Lyrics

private val CardInk = Color(0xFFF4F4F6)
private val CardInkDim = CardInk.copy(alpha = 0.58f)
private val CardFill = Color.White.copy(alpha = 0.07f)
private val CardEdge = Color.White.copy(alpha = 0.09f)

@Composable
internal fun NowPlayingCards(
    lyrics: Lyrics?,
    lyricsLoading: Boolean,
    positionMs: State<Long>,
    showLyrics: Boolean,
    onOpenLyrics: () -> Unit,
    queue: List<QueueEntry>,
    showQueue: Boolean,
    onPlayQueueItem: (Int) -> Unit,
    onOpenQueue: () -> Unit,
    artists: List<CatalogArtist>,
    artistFallback: String,
    onOpenArtist: (uri: String, name: String) -> Unit,
    credits: SpotifyCredits.Credits?,
    creditsLoading: Boolean,
    showCredits: Boolean,
    onOpenCredits: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (showLyrics && lyrics != null && lyrics.lines.isNotEmpty()) {
            LyricsCard(lyrics, positionMs, onOpenLyrics)
        } else if (showLyrics && lyricsLoading) {
            Card("Lyrics", null, null) { Text("Looking for the words…", color = CardInkDim, fontSize = 13.sp) }
        }

        val upNext = remember(queue) {
            val at = queue.indexOfFirst { it.isCurrent }
            (if (at >= 0) queue.drop(at + 1) else queue.filter { !it.played }).take(5)
        }
        if (showQueue && upNext.isNotEmpty()) {
            Card("Up next", "Queue", onOpenQueue) {
                upNext.forEach { entry ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .hoverTint()
                            .clickable { onPlayQueueItem(entry.index) }
                            .padding(horizontal = 6.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(entry.title, color = CardInk, fontSize = 13.sp, fontWeight = FontWeight.Medium,
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(entry.artist, color = CardInkDim, fontSize = 12.sp,
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        val people = artists.ifEmpty {
            artistFallback.takeIf { it.isNotBlank() }?.let { listOf(CatalogArtist(it)) }.orEmpty()
        }
        if (people.isNotEmpty()) {
            Card(if (people.size == 1) "About the artist" else "About the artists", null, null) {
                people.take(4).forEach { artist ->
                    val uri = artist.uri
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .then(if (uri != null) Modifier.hoverTint().clickable { onOpenArtist(uri, artist.name) } else Modifier)
                            .padding(horizontal = 6.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            Modifier.size(38.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(artist.name.take(1).uppercase(), color = CardInk, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(artist.name, color = CardInk, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (uri != null) Text("Artist · open page", color = CardInkDim, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        if (showCredits && (credits != null && !credits.isEmpty || creditsLoading)) {
            Card("Credits", "Show all", onOpenCredits) {
                if (credits == null) {
                    Text("Loading…", color = CardInkDim, fontSize = 13.sp)
                } else {
                    credits.roles.filter { it.people.isNotEmpty() }.take(3).forEach { role ->
                        Column(Modifier.padding(horizontal = 6.dp, vertical = 5.dp)) {
                            Text(role.title.replaceFirstChar { it.uppercase() }, color = CardInkDim, fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold, letterSpacing = 0.6.sp)
                            Text(role.people.joinToString(", ") { it.name }, color = CardInk, fontSize = 13.sp,
                                maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    credits.sources.firstOrNull()?.let { label ->
                        Text("Source: $label", color = CardInkDim, fontSize = 11.sp,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp))
                    }
                }
            }
        }
    }
}

/** Three lines of the words: the one being sung, lit, and the two after it. */
@Composable
private fun LyricsCard(lyrics: Lyrics, positionMs: State<Long>, onOpen: () -> Unit) {
    val current by remember(lyrics) {
        derivedStateOf {
            if (!lyrics.synced) 0
            else {
                val at = positionMs.value
                lyrics.lines.indexOfLast { (it.startTimeMs ?: Long.MAX_VALUE) <= at }.coerceAtLeast(0)
            }
        }
    }
    val started by remember(lyrics) {
        derivedStateOf { !lyrics.synced || (lyrics.lines.firstOrNull()?.startTimeMs ?: 0L) <= positionMs.value }
    }
    Card("Lyrics", "Open", onOpen, onClick = onOpen) {
        val shown = lyrics.lines.drop(current).filter { it.text.isNotBlank() }.take(3)
        shown.forEachIndexed { i, line ->
            val lit = lyrics.synced && i == 0 && started
            val colour by animateColorAsState(if (lit) CardInk else CardInkDim, label = "lyricInk")
            Text(
                line.text,
                color = colour,
                fontSize = if (i == 0) 19.sp else 17.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 24.sp,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
            )
        }
        if (!lyrics.synced) {
            Text("Not synced to the song", color = CardInkDim, fontSize = 11.sp,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp))
        }
    }
}

@Composable
private fun Card(
    title: String,
    action: String?,
    onAction: (() -> Unit)?,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(CardFill)
            .border(1.dp, CardEdge, RoundedCornerShape(18.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 10.dp, vertical = 12.dp),
    ) {
        Row(Modifier.fillMaxWidth().padding(start = 6.dp, end = 2.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(title, color = CardInk, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            if (action != null && onAction != null) {
                Text(
                    action,
                    color = CardInkDim,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .hoverTint()
                        .clickable(onClick = onAction)
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                )
            }
        }
        content()
    }
}

/** A faint light under the pointer, for rows that can be clicked. */
@Composable
private fun Modifier.hoverTint(): Modifier {
    val source = remember { MutableInteractionSource() }
    val hovered by source.collectIsHoveredAsState()
    return this
        .hoverable(source)
        .background(if (hovered) Color.White.copy(alpha = 0.07f) else Color.Transparent)
}

@Suppress("unused")
private val spacer = Modifier.height(0.dp)
