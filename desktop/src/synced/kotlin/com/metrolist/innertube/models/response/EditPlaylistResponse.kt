package com.metrolist.innertube.models.response

import dev.lelonio.square.desktop.compat.*
import kotlinx.serialization.Serializable

@Serializable
data class EditPlaylistResponse(
    val newHeader: BrowseResponse.Header?,
)
