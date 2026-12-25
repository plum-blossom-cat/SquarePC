package com.metrolist.innertube.models

import dev.lelonio.square.desktop.compat.*
data class TasteArtist(
    val name: String,
    val selectionValue: String,
    val impressionValue: String,
)

data class TasteProfile(
    val artists: Map<String, TasteArtist>,
)
