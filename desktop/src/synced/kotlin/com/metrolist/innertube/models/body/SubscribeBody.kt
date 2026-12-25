package com.metrolist.innertube.models.body

import dev.lelonio.square.desktop.compat.*
import com.metrolist.innertube.models.Context
import kotlinx.serialization.Serializable

@Serializable
data class SubscribeBody(
    val channelIds: List<String>,
    val context: Context,
    val params: String? = null,
)
