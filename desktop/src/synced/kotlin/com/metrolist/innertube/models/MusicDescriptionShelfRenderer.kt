package com.metrolist.innertube.models

import dev.lelonio.square.desktop.compat.*
import kotlinx.serialization.Serializable

@Serializable
data class MusicDescriptionShelfRenderer(
    val header: Runs?,
    val subheader: Runs?,
    val description: Runs?,
    val footer: Runs?,
)
