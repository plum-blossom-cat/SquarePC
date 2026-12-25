package com.metrolist.innertube.pages

import dev.lelonio.square.desktop.compat.*
import com.metrolist.innertube.models.AlbumItem

data class ExplorePage(
    val newReleaseAlbums: List<AlbumItem>,
    val moodAndGenres: List<MoodAndGenres.Item>,
)
