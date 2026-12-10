package com.example.mpip_locationteam

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import mk.ukim.finki.blizu.core.designsystem.FinkiTheme
import org.maplibre.compose.camera.CameraUpdate
import org.maplibre.compose.layers.LocationIndicatorLayer
import org.maplibre.compose.location.LocationPermission
import org.maplibre.compose.location.LocationTrackingEffect
import org.maplibre.compose.location.rememberDefaultHeadingProvider
import org.maplibre.compose.location.rememberDefaultLocationProvider
import org.maplibre.compose.location.rememberLocationState
import org.maplibre.compose.location.rememberSystemSettingsLauncher
import org.maplibre.compose.map.LocalMapState
import org.maplibre.compose.map.MaplibreMap
import org.maplibre.compose.map.rememberMapState
import org.maplibre.compose.style.BaseStyle

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FinkiTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    CurrentLocationMapScreen(
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}

@Composable
fun CurrentLocationMapScreen(modifier: Modifier = Modifier) {
    val locationProvider = rememberDefaultLocationProvider()
    val headingProvider = rememberDefaultHeadingProvider()
    val locationState = rememberLocationState(
        provider = locationProvider,
        headingProvider = headingProvider,
    )
    val settingsLauncher = rememberSystemSettingsLauncher()

    val mapState = rememberMapState(
        baseStyle = BaseStyle.Uri("https://tiles.openfreemap.org/styles/liberty"),
    ) {
        val currentMapState = checkNotNull(LocalMapState.current)
        LocationIndicatorLayer(
            id = "user-location",
            locationState = locationState,
        )
        LocationTrackingEffect(locationState = locationState) {
            currentMapState.animateCamera(
                CameraUpdate(
                    center = currentLocation.position,
                    zoom = 15.0,
                )
            )
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        MaplibreMap(
            state = mapState,
            modifier = Modifier.fillMaxSize(),
        )

        val permission = locationState.permission
        if (permission is LocationPermission.NotGranted) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(24.dp)
            ) {
                when {
                    permission.canRequest != false -> {
                        Button(onClick = locationState::requestPermission) {
                            Text("Show my location")
                        }
                    }
                    settingsLauncher.canOpenApplicationSettings -> {
                        Button(onClick = { settingsLauncher.openApplicationSettings() }) {
                            Text("Open location settings")
                        }
                    }
                }
            }
        }
    }
}