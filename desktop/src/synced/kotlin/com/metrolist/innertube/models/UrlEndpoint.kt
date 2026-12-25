package com.metrolist.innertube.models

import dev.lelonio.square.desktop.compat.*
import kotlinx.serialization.Serializable

@Serializable
data class UrlEndpoint(
    val url: String? = null,
    val target: String? = null,
)
