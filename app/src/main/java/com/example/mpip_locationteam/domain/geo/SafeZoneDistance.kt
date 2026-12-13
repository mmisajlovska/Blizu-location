package com.example.mpip_locationteam.domain.geo

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

fun distanceMetersBetween(
    start: LatLngPoint,
    end: LatLngPoint,
): Double {
    val earthRadiusMeters = 6_371_000.0
    val dLat = Math.toRadians(end.latitude - start.latitude)
    val dLon = Math.toRadians(end.longitude - start.longitude)

    val lat1 = Math.toRadians(start.latitude)
    val lat2 = Math.toRadians(end.latitude)

    val a = sin(dLat / 2.0) * sin(dLat / 2.0) +
            cos(lat1) * cos(lat2) * sin(dLon / 2.0) * sin(dLon / 2.0)
    val c = 2.0 * atan2(sqrt(a), sqrt(1.0 - a))

    return earthRadiusMeters * c
}

fun isOutsideSafeZone(
    currentLocation: LatLngPoint,
    homeLocation: LatLngPoint,
    radiusMeters: Double,
): Boolean {
    return distanceMetersBetween(currentLocation, homeLocation) > radiusMeters
}