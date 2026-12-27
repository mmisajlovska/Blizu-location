package com.example.mpip_locationteam.domain.geo

import com.example.mpip_locationteam.domain.model.SafeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LocationTrackingPolicyTest {

    private val home = LatLngPoint(41.9981, 21.4254)
    private val zone = SafeZone(
        elderlyUid = "elderly1",
        center = home,
        radiusMeters = 250.0,
    )

    @Test
    fun `returns ACTIVE_TRACKING when no location fix yet`() {
        val mode = LocationTrackingPolicy.resolveTrackingMode(
            currentLocation = null,
            safeZone = zone,
        )
        assertEquals(LocationTrackingMode.ACTIVE_TRACKING, mode)
    }

    @Test
    fun `returns ACTIVE_TRACKING when no safe zone configured`() {
        val mode = LocationTrackingPolicy.resolveTrackingMode(
            currentLocation = home,
            safeZone = null,
        )
        assertEquals(LocationTrackingMode.ACTIVE_TRACKING, mode)
    }

    @Test
    fun `returns SAFE_ZONE_IDLE when inside safe zone`() {
        val insidePoint = LatLngPoint(41.9985, 21.4258) // ~55m from home
        val mode = LocationTrackingPolicy.resolveTrackingMode(
            currentLocation = insidePoint,
            safeZone = zone,
        )
        assertEquals(LocationTrackingMode.SAFE_ZONE_IDLE, mode)
    }

    @Test
    fun `returns ACTIVE_TRACKING when outside safe zone`() {
        val outsidePoint = LatLngPoint(42.0050, 21.4254) // ~767m from home
        val mode = LocationTrackingPolicy.resolveTrackingMode(
            currentLocation = outsidePoint,
            safeZone = zone,
        )
        assertEquals(LocationTrackingMode.ACTIVE_TRACKING, mode)
    }

    @Test
    fun `safe zone idle config uses 20 minute interval and low power`() {
        val config = LocationTrackingPolicy.trackingConfigFor(LocationTrackingMode.SAFE_ZONE_IDLE)
        assertEquals(20L * 60L * 1_000L, config.intervalMillis)
        assertTrue(config.preferLowPower)
    }

    @Test
    fun `active tracking config uses 5 second interval and high accuracy`() {
        val config = LocationTrackingPolicy.trackingConfigFor(LocationTrackingMode.ACTIVE_TRACKING)
        assertEquals(5_000L, config.intervalMillis)
        assertFalse(config.preferLowPower)
    }

    @Test
    fun `shouldUploadLocationUpdate always uploads first fix, active mode, and transitions`() {
        assertTrue(
            LocationTrackingPolicy.shouldUploadLocationUpdate(
                mode = LocationTrackingMode.SAFE_ZONE_IDLE,
                isFirstFix = true,
                outsideChanged = false,
                elapsedSinceLastUploadMs = 0L,
            )
        )
        assertTrue(
            LocationTrackingPolicy.shouldUploadLocationUpdate(
                mode = LocationTrackingMode.ACTIVE_TRACKING,
                isFirstFix = false,
                outsideChanged = false,
                elapsedSinceLastUploadMs = 1_000L,
            )
        )
        assertTrue(
            LocationTrackingPolicy.shouldUploadLocationUpdate(
                mode = LocationTrackingMode.SAFE_ZONE_IDLE,
                isFirstFix = false,
                outsideChanged = true,
                elapsedSinceLastUploadMs = 2_000L,
            )
        )
    }

    @Test
    fun `shouldUploadLocationUpdate skips rapid cached fix while idle and uploads 20 min check-in`() {
        assertFalse(
            LocationTrackingPolicy.shouldUploadLocationUpdate(
                mode = LocationTrackingMode.SAFE_ZONE_IDLE,
                isFirstFix = false,
                outsideChanged = false,
                elapsedSinceLastUploadMs = 5_000L,
            )
        )
        assertTrue(
            LocationTrackingPolicy.shouldUploadLocationUpdate(
                mode = LocationTrackingMode.SAFE_ZONE_IDLE,
                isFirstFix = false,
                outsideChanged = false,
                elapsedSinceLastUploadMs = 20L * 60L * 1_000L,
            )
        )
    }
}
