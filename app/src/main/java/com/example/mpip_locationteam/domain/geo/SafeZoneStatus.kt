package com.example.mpip_locationteam.domain.geo

import mk.ukim.finki.blizu.core.designsystem.ObservationStatus
import org.maplibre.compose.location.LocationPermission

fun evaluateOutsideSafeZone(
    currentLocation: LatLngPoint?,
    homeLocation: LatLngPoint?,
    radiusMeters: Double,
    fallbackOutside: Boolean,
): Boolean {
    if (homeLocation == null) return false
    return if (currentLocation != null) {
        distanceMetersBetween(currentLocation, homeLocation) > radiusMeters
    } else {
        fallbackOutside
    }
}

fun resolveObservationStatus(
    permission: LocationPermission,
    isOutsideSafeZone: Boolean,
): ObservationStatus = when {
    permission !is LocationPermission.Granted -> ObservationStatus.UnableToAssess
    isOutsideSafeZone -> ObservationStatus.Incident
    else -> ObservationStatus.NoConcern
}