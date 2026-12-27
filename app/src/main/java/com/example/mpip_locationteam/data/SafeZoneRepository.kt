package com.example.mpip_locationteam.data

import android.content.Context
import com.example.mpip_locationteam.data.safezone.SafeZoneLocalCache
import com.example.mpip_locationteam.domain.geo.LocationTrackingMode
import com.example.mpip_locationteam.domain.model.SafeZone
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object SafeZoneRepository {
    private var cache: SafeZoneLocalCache? = null

    private val _safeZone = MutableStateFlow<SafeZone?>(null)
    val safeZone: StateFlow<SafeZone?> = _safeZone.asStateFlow()

    private val _isOutsideSafeZone = MutableStateFlow(false)
    val isOutsideSafeZone: StateFlow<Boolean> = _isOutsideSafeZone.asStateFlow()

    private val _isSharingLocation = MutableStateFlow(false)
    val isSharingLocation: StateFlow<Boolean> = _isSharingLocation.asStateFlow()

    private val _trackingMode = MutableStateFlow<LocationTrackingMode?>(null)
    val trackingMode: StateFlow<LocationTrackingMode?> = _trackingMode.asStateFlow()

    fun initCache(context: Context) {
        if (cache == null) {
            cache = SafeZoneLocalCache(context.applicationContext)
        }
    }

    fun loadFromCache(elderlyUid: String) {
        val cached = cache?.get(elderlyUid)
        _safeZone.value = cached
        if (cached == null) {
            _isOutsideSafeZone.value = false
        }
    }

    fun updateSafeZone(zone: SafeZone?, elderlyUid: String? = zone?.elderlyUid) {
        _safeZone.value = zone
        if (zone != null) {
            cache?.save(zone)
        } else {
            if (elderlyUid != null) {
                cache?.clear(elderlyUid)
            }
            _isOutsideSafeZone.value = false
        }
    }

    fun setOutsideSafeZone(outside: Boolean) {
        _isOutsideSafeZone.value = if (_safeZone.value == null) false else outside
    }

    fun setSharingLocation(sharing: Boolean) {
        _isSharingLocation.value = sharing
        if (!sharing) {
            _trackingMode.value = null
        }
    }

    fun setTrackingMode(mode: LocationTrackingMode?) {
        _trackingMode.value = mode
    }
}
