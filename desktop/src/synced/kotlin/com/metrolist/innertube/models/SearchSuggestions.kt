package com.metrolist.innertube.models

import dev.lelonio.square.desktop.compat.*
data class SearchSuggestions(
    val queries: List<String>,
    val recommendedItems: List<YTItem>,
)
