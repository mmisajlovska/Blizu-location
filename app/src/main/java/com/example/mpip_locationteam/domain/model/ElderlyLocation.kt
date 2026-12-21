package com.example.mpip_locationteam.domain.model

import com.example.mpip_locationteam.domain.geo.LatLngPoint

data class ElderlyLocation(
    val elderlyUid: String,
    val location: LatLngPoint? = null,
    val isSharing: Boolean = false,
    val updatedAtMillis: Long = 0L,
)
