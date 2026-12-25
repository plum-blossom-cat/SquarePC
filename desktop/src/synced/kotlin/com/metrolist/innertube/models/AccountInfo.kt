package com.metrolist.innertube.models

import dev.lelonio.square.desktop.compat.*
data class AccountInfo(
    val name: String,
    val email: String?,
    val channelHandle: String?,
    val thumbnailUrl: String?,
)
