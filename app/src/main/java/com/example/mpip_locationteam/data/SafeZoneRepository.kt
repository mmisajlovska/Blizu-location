package com.example.mpip_locationteam.data

import com.example.mpip_locationteam.domain.geo.LatLngPoint
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object SafeZoneRepository {
    private val _homeLocation = MutableStateFlow<LatLngPoint?>(
        LatLngPoint(latitude =   41.98955307556519, longitude = 21.464703547283428)
    )
    val homeLocation: StateFlow<LatLngPoint?> = _homeLocation.asStateFlow()

    private val _radiusMeters = MutableStateFlow(250.0)
    val radiusMeters: StateFlow<Double> = _radiusMeters.asStateFlow()

    private val _isOutsideSafeZone = MutableStateFlow(false)
    val isOutsideSafeZone: StateFlow<Boolean> = _isOutsideSafeZone.asStateFlow()

    fun setHomeLocation(point: LatLngPoint?) {
        _homeLocation.value = point
    }

    fun setRadiusMeters(meters: Double) {
        _radiusMeters.value = meters.coerceAtLeast(1.0)
    }

    fun setOutsideSafeZone(outside: Boolean) {
        _isOutsideSafeZone.value = outside
    }
}