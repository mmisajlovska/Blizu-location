package com.example.mpip_locationteam.domain.model

import com.example.mpip_locationteam.domain.geo.LatLngPoint

data class SafeZone(
    val elderlyUid: String,
    val center: LatLngPoint,
    val radiusMeters: Double,
    val updatedAtMillis: Long = 0L,
    val updatedByUid: String = "",
    val updatedByName: String = "",
)
