package com.example.mpip_locationteam

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.example.mpip_locationteam.data.SafeZoneRepository
import com.example.mpip_locationteam.domain.geo.LatLngPoint
import com.example.mpip_locationteam.domain.geo.distanceMetersBetween
import com.example.mpip_locationteam.service.SafeZoneMonitorService
import com.example.mpip_locationteam.ui.map.SafeZoneMap
import mk.ukim.finki.blizu.core.designsystem.FinkiTheme
import mk.ukim.finki.blizu.core.designsystem.ObservationStatus
import mk.ukim.finki.blizu.core.designsystem.StatusBadge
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
    val context = LocalContext.current
    val homeLocation by SafeZoneRepository.homeLocation.collectAsState()
    val safeZoneRadiusMeters by SafeZoneRepository.radiusMeters.collectAsState()

    val locationProvider = rememberDefaultLocationProvider()
    val headingProvider = rememberDefaultHeadingProvider()
    val locationState = rememberLocationState(
        provider = locationProvider,
        headingProvider = headingProvider,
    )

    var notificationPermissionGranted by remember {
        mutableStateOf(hasNotificationPermission(context))
    }
    var notificationPermissionRequested by remember { mutableStateOf(false) }
    var backgroundLocationGranted by remember {
        mutableStateOf(hasBackgroundLocationPermission(context))
    }
    var showBackgroundLocationDialog by remember { mutableStateOf(false) }
    var showNotificationSettingsDialog by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        notificationPermissionGranted = granted
        showNotificationSettingsDialog = !granted
    }

    val backgroundLocationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        backgroundLocationGranted = granted
        showBackgroundLocationDialog = !granted
    }

    val permission = locationState.permission
    LaunchedEffect(permission) {
        if (permission is LocationPermission.NotGranted && permission.canRequest != false) {
            locationState.requestPermission()
        }
    }

    LaunchedEffect(permission, notificationPermissionGranted, notificationPermissionRequested) {
        if (
            permission is LocationPermission.Granted &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !notificationPermissionGranted &&
            !notificationPermissionRequested
        ) {
            notificationPermissionRequested = true
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LaunchedEffect(permission, notificationPermissionGranted, backgroundLocationGranted) {
        if (
            permission is LocationPermission.Granted &&
            notificationPermissionGranted &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
            !backgroundLocationGranted
        ) {
            showBackgroundLocationDialog = true
        }
    }

    LaunchedEffect(permission, notificationPermissionGranted, backgroundLocationGranted) {
        if (
            permission is LocationPermission.Granted &&
            notificationPermissionGranted &&
            backgroundLocationGranted
        ) {
            SafeZoneMonitorService.start(context)
        }
    }

    val activity = context as? ComponentActivity
    DisposableEffect(activity) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                backgroundLocationGranted = hasBackgroundLocationPermission(context)
                notificationPermissionGranted = hasNotificationPermission(context)
            }
        }
        activity?.lifecycle?.addObserver(observer)
        onDispose {
            activity?.lifecycle?.removeObserver(observer)
        }
    }

    val isOutsideFromService by SafeZoneRepository.isOutsideSafeZone.collectAsState()

    val lastLocation = locationState.lastLocation

    val currentPoint: LatLngPoint? = lastLocation?.let { loc ->
        val pos = loc.position
        LatLngPoint(
            latitude = pos.latitude,
            longitude = pos.longitude,
        )
    }

    val isOutsideNow = remember(currentPoint, homeLocation, safeZoneRadiusMeters, isOutsideFromService) {
        val current = currentPoint
        val home = homeLocation
        if (current != null && home != null) {
            distanceMetersBetween(current, home) > safeZoneRadiusMeters
        } else {
            isOutsideFromService
        }
    }

    val status = remember(permission, isOutsideNow) {
        when {
            permission !is LocationPermission.Granted -> ObservationStatus.UnableToAssess
            isOutsideNow -> ObservationStatus.Incident
            else -> ObservationStatus.NoConcern
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        SafeZoneMap(
            homeLocation = homeLocation,
            safeZoneRadiusMeters = safeZoneRadiusMeters,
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

    if (showBackgroundLocationDialog) {
        val needsSettings = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R
        AlertDialog(
            onDismissRequest = { showBackgroundLocationDialog = false },
            title = { Text("Allow location all the time") },
            text = {
                Text(
                    if (needsSettings) {
                        "Safe-zone monitoring needs background location to keep working after you close the app. In app settings, open Permissions > Location and choose Allow all the time."
                    } else {
                        "Safe-zone monitoring needs background location to keep working after you close the app."
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showBackgroundLocationDialog = false
                        if (needsSettings) {
                            openAppSettings(context)
                        } else {
                            backgroundLocationPermissionLauncher.launch(
                                Manifest.permission.ACCESS_BACKGROUND_LOCATION
                            )
                        }
                    }
                ) {
                    Text(if (needsSettings) "Open app settings" else "Continue")
                }
            },
            dismissButton = {
                TextButton(onClick = { showBackgroundLocationDialog = false }) {
                    Text("Not now")
                }
            },
        )
    }

    if (showNotificationSettingsDialog) {
        AlertDialog(
            onDismissRequest = { showNotificationSettingsDialog = false },
            title = { Text("Notifications are required") },
            text = {
                Text("Allow notifications so the app can alert you when you leave the safe zone.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showNotificationSettingsDialog = false
                        openNotificationSettings(context)
                    }
                ) {
                    Text("Open settings")
                }
            },
            dismissButton = {
                TextButton(onClick = { showNotificationSettingsDialog = false }) {
                    Text("Not now")
                }
            },
        )
    }
}

private fun hasNotificationPermission(context: android.content.Context): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED

private fun hasBackgroundLocationPermission(context: android.content.Context): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.Q ||
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_BACKGROUND_LOCATION,
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED

private fun openAppSettings(context: android.content.Context) {
    val intent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.parse("package:${context.packageName}"),
    )
    context.startActivity(intent)
}

private fun openNotificationSettings(context: android.content.Context) {
    val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(
            Settings.EXTRA_APP_PACKAGE,
            context.packageName,
        )
    } else {
        Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.parse("package:${context.packageName}"),
        )
    }
    context.startActivity(intent)
}