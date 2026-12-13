package com.example.mpip_locationteam

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.mpip_locationteam.data.SafeZoneRepository
import com.example.mpip_locationteam.domain.geo.LatLngPoint
import com.example.mpip_locationteam.domain.geo.evaluateOutsideSafeZone
import com.example.mpip_locationteam.domain.geo.resolveObservationStatus
import com.example.mpip_locationteam.service.SafeZoneMonitorService
import com.example.mpip_locationteam.ui.map.SafeZoneMap
import com.example.mpip_locationteam.ui.permissions.rememberSafeZonePermissions
import mk.ukim.finki.blizu.core.designsystem.FinkiTheme
import mk.ukim.finki.blizu.core.designsystem.StatusBadge
import org.maplibre.compose.location.rememberDefaultHeadingProvider
import org.maplibre.compose.location.rememberDefaultLocationProvider
import org.maplibre.compose.location.rememberLocationState

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FinkiTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    SafeZoneScreen(modifier = Modifier.padding(innerPadding))
                }
            }
        }
    }
}

@Composable
private fun SafeZoneScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val homeLocation by SafeZoneRepository.homeLocation.collectAsState()
    val radiusMeters by SafeZoneRepository.radiusMeters.collectAsState()
    val isOutsideFromService by SafeZoneRepository.isOutsideSafeZone.collectAsState()

    val locationState = rememberLocationState(
        provider = rememberDefaultLocationProvider(),
        headingProvider = rememberDefaultHeadingProvider(),
    )
    val permissions = rememberSafeZonePermissions(locationState)

    LaunchedEffect(permissions.allRequiredGranted) {
        if (permissions.allRequiredGranted) {
            SafeZoneMonitorService.start(context)
        }
    }

    val currentPoint = locationState.lastLocation?.let { loc ->
        LatLngPoint(latitude = loc.position.latitude, longitude = loc.position.longitude)
    }
    val isOutsideNow = remember(currentPoint, homeLocation, radiusMeters, isOutsideFromService) {
        evaluateOutsideSafeZone(currentPoint, homeLocation, radiusMeters, isOutsideFromService)
    }
    val status = remember(locationState.permission, isOutsideNow) {
        resolveObservationStatus(locationState.permission, isOutsideNow)
    }

    Box(modifier = modifier.fillMaxSize()) {
        SafeZoneMap(
            homeLocation = homeLocation,
            safeZoneRadiusMeters = radiusMeters,
            locationState = locationState,
            modifier = Modifier.fillMaxSize(),
        )
        StatusBadge(
            status = status,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(16.dp),
        )
    }
}