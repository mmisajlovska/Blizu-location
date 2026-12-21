package com.example.mpip_locationteam.data.safezone

import android.content.Context
import android.content.SharedPreferences
import com.example.mpip_locationteam.domain.geo.LatLngPoint
import com.example.mpip_locationteam.domain.model.SafeZone

class SafeZoneLocalCache(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun get(elderlyUid: String): SafeZone? {
        if (!prefs.getBoolean(keyExists(elderlyUid), false)) return null
        val lat = java.lang.Double.longBitsToDouble(
            prefs.getLong(keyLat(elderlyUid), java.lang.Double.doubleToRawLongBits(0.0))
        )
        val lng = java.lang.Double.longBitsToDouble(
            prefs.getLong(keyLng(elderlyUid), java.lang.Double.doubleToRawLongBits(0.0))
        )
        val radius = java.lang.Double.longBitsToDouble(
            prefs.getLong(keyRadius(elderlyUid), java.lang.Double.doubleToRawLongBits(0.0))
        )
        if (radius <= 0.0) return null
        val updatedAt = prefs.getLong(keyUpdatedAt(elderlyUid), 0L)
        val updatedBy = prefs.getString(keyUpdatedBy(elderlyUid), "").orEmpty()
        return SafeZone(
            elderlyUid = elderlyUid,
            center = LatLngPoint(latitude = lat, longitude = lng),
            radiusMeters = radius,
            updatedAtMillis = updatedAt,
            updatedByUid = updatedBy,
        )
    }

    fun save(zone: SafeZone) {
        val uid = zone.elderlyUid
        prefs.edit()
            .putBoolean(keyExists(uid), true)
            .putLong(keyLat(uid), java.lang.Double.doubleToRawLongBits(zone.center.latitude))
            .putLong(keyLng(uid), java.lang.Double.doubleToRawLongBits(zone.center.longitude))
            .putLong(keyRadius(uid), java.lang.Double.doubleToRawLongBits(zone.radiusMeters))
            .putLong(keyUpdatedAt(uid), zone.updatedAtMillis)
            .putString(keyUpdatedBy(uid), zone.updatedByUid)
            .apply()
    }

    fun clear(elderlyUid: String) {
        prefs.edit()
            .remove(keyExists(elderlyUid))
            .remove(keyLat(elderlyUid))
            .remove(keyLng(elderlyUid))
            .remove(keyRadius(elderlyUid))
            .remove(keyUpdatedAt(elderlyUid))
            .remove(keyUpdatedBy(elderlyUid))
            .apply()
    }

    private fun keyExists(uid: String) = "${uid}_exists"
    private fun keyLat(uid: String) = "${uid}_lat"
    private fun keyLng(uid: String) = "${uid}_lng"
    private fun keyRadius(uid: String) = "${uid}_radius"
    private fun keyUpdatedAt(uid: String) = "${uid}_updated_at"
    private fun keyUpdatedBy(uid: String) = "${uid}_updated_by"

    private companion object {
        const val PREFS_NAME = "safe_zone_cache"
    }
}
