package com.example.mpip_locationteam.domain.geo

import com.example.mpip_locationteam.domain.model.SafeZone

enum class LocationTrackingMode {
    /** Elderly person is confirmed inside the safe zone; poll infrequently to save battery. */
    SAFE_ZONE_IDLE,

    /** Outside safe zone, no safe zone configured, or waiting for first fix; track continuously. */
    ACTIVE_TRACKING,
}

data class TrackingConfig(
    val mode: LocationTrackingMode,
    val intervalMillis: Long,
    val minDistanceMeters: Float,
    val preferLowPower: Boolean,
)

object LocationTrackingPolicy {
    const val SAFE_ZONE_CHECK_INTERVAL_MS: Long = 20L * 60L * 1_000L
    const val SAFE_ZONE_MIN_DISTANCE_M: Float = 0f

    const val ACTIVE_TRACKING_INTERVAL_MS: Long = 5_000L
    const val ACTIVE_TRACKING_MIN_DISTANCE_M: Float = 5f

    /** Allow slight delivery jitter when checking if a scheduled 20-minute check-in should upload. */
    const val SAFE_ZONE_UPLOAD_WINDOW_TOLERANCE_MS: Long = 60_000L

    fun resolveTrackingMode(
        currentLocation: LatLngPoint?,
        safeZone: SafeZone?,
    ): LocationTrackingMode {
        if (safeZone == null || currentLocation == null) {
            return LocationTrackingMode.ACTIVE_TRACKING
        }
        return if (isOutsideSafeZone(currentLocation, safeZone.center, safeZone.radiusMeters)) {
            LocationTrackingMode.ACTIVE_TRACKING
        } else {
            LocationTrackingMode.SAFE_ZONE_IDLE
        }
    }

    fun trackingConfigFor(mode: LocationTrackingMode): TrackingConfig = when (mode) {
        LocationTrackingMode.SAFE_ZONE_IDLE -> TrackingConfig(
            mode = mode,
            intervalMillis = SAFE_ZONE_CHECK_INTERVAL_MS,
            minDistanceMeters = SAFE_ZONE_MIN_DISTANCE_M,
            preferLowPower = true,
        )
        LocationTrackingMode.ACTIVE_TRACKING -> TrackingConfig(
            mode = mode,
            intervalMillis = ACTIVE_TRACKING_INTERVAL_MS,
            minDistanceMeters = ACTIVE_TRACKING_MIN_DISTANCE_M,
            preferLowPower = false,
        )
    }

    fun shouldUploadLocationUpdate(
        mode: LocationTrackingMode,
        isFirstFix: Boolean,
        outsideChanged: Boolean,
        elapsedSinceLastUploadMs: Long,
    ): Boolean {
        if (isFirstFix || outsideChanged || mode == LocationTrackingMode.ACTIVE_TRACKING) {
            return true
        }
        val minIntervalMs = SAFE_ZONE_CHECK_INTERVAL_MS - SAFE_ZONE_UPLOAD_WINDOW_TOLERANCE_MS
        return elapsedSinceLastUploadMs >= minIntervalMs
    }
}
