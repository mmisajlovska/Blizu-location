package com.example.mpip_locationteam.ui.permissions

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import org.maplibre.compose.location.LocationPermission
import org.maplibre.compose.location.LocationState

data class SafeZonePermissionState(
    val allRequiredGranted: Boolean,
)

@Composable
fun rememberSafeZonePermissions(
    locationState: LocationState,
): SafeZonePermissionState {
    val context = LocalContext.current
    val locationPermission = locationState.permission

    var notificationGranted by remember {
        mutableStateOf(hasNotificationPermission(context))
    }
    var notificationRequested by remember { mutableStateOf(false) }
    var backgroundLocationGranted by remember {
        mutableStateOf(hasBackgroundLocationPermission(context))
    }
    var showBackgroundDialog by remember { mutableStateOf(false) }
    var showNotificationDialog by remember { mutableStateOf(false) }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        notificationGranted = granted
        showNotificationDialog = !granted
    }

    val backgroundLocationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        backgroundLocationGranted = granted
        showBackgroundDialog = !granted
    }

    LaunchedEffect(locationPermission) {
        if (
            locationPermission is LocationPermission.NotGranted &&
            locationPermission.canRequest != false
        ) {
            locationState.requestPermission()
        }
    }

    LaunchedEffect(locationPermission, notificationGranted, notificationRequested) {
        if (
            locationPermission is LocationPermission.Granted &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !notificationGranted &&
            !notificationRequested
        ) {
            notificationRequested = true
            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LaunchedEffect(locationPermission, notificationGranted, backgroundLocationGranted) {
        if (
            locationPermission is LocationPermission.Granted &&
            notificationGranted &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
            !backgroundLocationGranted
        ) {
            showBackgroundDialog = true
        }
    }

    val activity = context as? ComponentActivity
    DisposableEffect(activity) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                backgroundLocationGranted = hasBackgroundLocationPermission(context)
                notificationGranted = hasNotificationPermission(context)
            }
        }
        activity?.lifecycle?.addObserver(observer)
        onDispose { activity?.lifecycle?.removeObserver(observer) }
    }

    if (showBackgroundDialog) {
        val needsSettings = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R
        AlertDialog(
            onDismissRequest = { showBackgroundDialog = false },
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
                        showBackgroundDialog = false
                        if (needsSettings) {
                            openAppSettings(context)
                        } else {
                            backgroundLocationLauncher.launch(
                                Manifest.permission.ACCESS_BACKGROUND_LOCATION
                            )
                        }
                    }
                ) {
                    Text(if (needsSettings) "Open app settings" else "Continue")
                }
            },
            dismissButton = {
                TextButton(onClick = { showBackgroundDialog = false }) {
                    Text("Not now")
                }
            },
        )
    }

    if (showNotificationDialog) {
        AlertDialog(
            onDismissRequest = { showNotificationDialog = false },
            title = { Text("Notifications are required") },
            text = {
                Text("Allow notifications so the app can alert you when you leave the safe zone.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showNotificationDialog = false
                        openNotificationSettings(context)
                    }
                ) {
                    Text("Open settings")
                }
            },
            dismissButton = {
                TextButton(onClick = { showNotificationDialog = false }) {
                    Text("Not now")
                }
            },
        )
    }

    return SafeZonePermissionState(
        allRequiredGranted = locationPermission is LocationPermission.Granted &&
                notificationGranted &&
                backgroundLocationGranted,
    )
}

private fun hasNotificationPermission(context: Context): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED

private fun hasBackgroundLocationPermission(context: Context): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.Q ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_BACKGROUND_LOCATION,
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED

private fun openAppSettings(context: Context) {
    context.startActivity(
        Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.parse("package:${context.packageName}"),
        )
    )
}

private fun openNotificationSettings(context: Context) {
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