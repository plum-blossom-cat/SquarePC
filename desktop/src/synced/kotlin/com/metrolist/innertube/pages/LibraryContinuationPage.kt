package com.metrolist.innertube.pages

import dev.lelonio.square.desktop.compat.*
import com.metrolist.innertube.models.YTItem

data class LibraryContinuationPage(
    val items: List<YTItem>,
    val continuation: String?,
)
