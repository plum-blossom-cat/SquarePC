package com.metrolist.innertube.pages

import dev.lelonio.square.desktop.compat.*
import com.metrolist.innertube.models.SongItem

data class PlaylistContinuationPage(
    val songs: List<SongItem>,
    val continuation: String?,
)
