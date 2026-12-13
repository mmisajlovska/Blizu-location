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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.example.mpip_locationteam.domain.geo.LatLngPoint
import com.example.mpip_locationteam.ui.map.SafeZoneMap
import mk.ukim.finki.blizu.core.designsystem.FinkiTheme
import org.maplibre.compose.location.LocationPermission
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
                    SafeZoneTestScreen(
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}

@Composable
private fun SafeZoneTestScreen(modifier: Modifier = Modifier) {
    val locationProvider = rememberDefaultLocationProvider()
    val headingProvider = rememberDefaultHeadingProvider()
    val locationState = rememberLocationState(
        provider = locationProvider,
        headingProvider = headingProvider,
    )

    val permission = locationState.permission
    LaunchedEffect(permission) {
        if (permission is LocationPermission.NotGranted && permission.canRequest != false) {
            locationState.requestPermission()
        }
    }

    val homeLocation by remember {
        mutableStateOf<LatLngPoint?>(
            LatLngPoint(latitude = 41.98760993927532, longitude = 21.451111366203637)
        )
    }
    val safeZoneRadiusMeters by remember {
        mutableDoubleStateOf(250.0)
    }

    Box(modifier = modifier.fillMaxSize()) {
        SafeZoneMap(
            homeLocation = homeLocation,
            safeZoneRadiusMeters = safeZoneRadiusMeters,
            locationState = locationState,
            modifier = Modifier.fillMaxSize(),
        )
    }
}