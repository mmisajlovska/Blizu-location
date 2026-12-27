package com.example.mpip_locationteam.ui.screens

import android.text.format.DateUtils
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.mpip_locationteam.data.SafeZoneRepository
import com.example.mpip_locationteam.domain.geo.LatLngPoint
import com.example.mpip_locationteam.domain.geo.LocationTrackingMode
import com.example.mpip_locationteam.domain.model.UserRole
import com.example.mpip_locationteam.ui.location.LocationUiState
import com.example.mpip_locationteam.ui.location.LocationViewModel
import com.example.mpip_locationteam.ui.map.SafeZoneMap
import com.example.mpip_locationteam.ui.permissions.rememberSafeZonePermissions
import org.maplibre.compose.location.rememberDefaultHeadingProvider
import org.maplibre.compose.location.rememberDefaultLocationProvider
import org.maplibre.compose.location.rememberLocationState
import kotlin.math.roundToInt

@Composable
fun LocationScreen(
    modifier: Modifier = Modifier,
    viewModel: LocationViewModel = viewModel(),
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.initialize(context)
    }

    if (uiState.isLoading) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    if (uiState.role == UserRole.CARETAKER) {
        CaretakerLocationContent(
            uiState = uiState,
            onSelectElderly = viewModel::selectElderly,
            onMapTapped = viewModel::onMapTapped,
            onRadiusChanged = viewModel::onRadiusChanged,
            onSave = viewModel::saveSafeZone,
            onDelete = viewModel::deleteSafeZone,
            modifier = modifier,
        )
    } else {
        ElderlyLocationContent(
            caretakerNames = uiState.caretakerNames,
            onToggleSharing = { enabled -> viewModel.toggleLocationSharing(context, enabled) },
            modifier = modifier,
        )
    }
}

@Composable
private fun ElderlyLocationContent(
    caretakerNames: List<String>,
    onToggleSharing: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val safeZone by SafeZoneRepository.safeZone.collectAsState()
    val isSharing by SafeZoneRepository.isSharingLocation.collectAsState()
    val isOutsideSafeZone by SafeZoneRepository.isOutsideSafeZone.collectAsState()
    val trackingMode by SafeZoneRepository.trackingMode.collectAsState()

    val locationState = rememberLocationState(
        provider = rememberDefaultLocationProvider(),
        headingProvider = rememberDefaultHeadingProvider(),
    )
    val permissions = rememberSafeZonePermissions(locationState)

    val sharingStatusText = when {
        !isSharing -> "Sharing off"
        caretakerNames.isEmpty() -> "Sharing on (no caretaker linked)"
        else -> "Sharing with ${caretakerNames.joinToString(", ")}"
    }
    val trackingModeText = if (isSharing) {
        when {
            trackingMode == LocationTrackingMode.SAFE_ZONE_IDLE ->
                "Battery saver • checks every 20 min"
            safeZone == null -> "Live tracking active (no safe zone set)"
            isOutsideSafeZone -> "Live tracking active (outside safe zone)"
            else -> "Getting initial location..."
        }
    } else {
        null
    }

    Box(modifier = modifier.fillMaxSize()) {
        SafeZoneMap(
            homeLocation = safeZone?.center,
            safeZoneRadiusMeters = safeZone?.radiusMeters ?: 0.0,
            locationState = locationState,
            modifier = Modifier.fillMaxSize(),
        )

        if (safeZone == null) {
            Surface(
                shape = MaterialTheme.shapes.medium,
                tonalElevation = 4.dp,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(16.dp),
            ) {
                Text(
                    text = "No safe zone set",
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }
        }

        Card(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(16.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Location Sharing",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = sharingStatusText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isSharing) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                    trackingModeText?.let { modeText ->
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = modeText,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isOutsideSafeZone) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Switch(
                    checked = isSharing,
                    onCheckedChange = { enabled ->
                        if (!enabled || permissions.allRequiredGranted) {
                            onToggleSharing(enabled)
                        }
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CaretakerLocationContent(
    uiState: LocationUiState,
    onSelectElderly: (String) -> Unit,
    onMapTapped: (LatLngPoint) -> Unit,
    onRadiusChanged: (Double) -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (uiState.linkedElderly.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "No elderly accounts linked yet. Link an account in Profile to view location and set a safe zone.",
                style = MaterialTheme.typography.bodyLarge,
            )
        }
        return
    }

    val selectedSummary = uiState.selectedElderlyUid?.let { uiState.elderlySummaries[it] }
    val selectedLocation = selectedSummary?.location
    val isSharing = selectedLocation?.isSharing == true
    val trackedPoint = selectedLocation?.location
    val lastUpdatedText = remember(selectedLocation?.updatedAtMillis, isSharing) {
        val ts = selectedLocation?.updatedAtMillis ?: 0L
        if (ts <= 0L) {
            "No location received yet"
        } else {
            val rel = DateUtils.getRelativeTimeSpanString(
                ts,
                System.currentTimeMillis(),
                DateUtils.MINUTE_IN_MILLIS,
            )
            if (isSharing) "Updated $rel" else "Old location • $rel"
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        if (uiState.linkedElderly.size > 1) {
            var expanded by remember { mutableStateOf(false) }
            val selectedName = selectedSummary?.elderlyName
                ?: uiState.linkedElderly.firstOrNull { it.elderlyUid == uiState.selectedElderlyUid }?.elderlyName
                ?: "Select elderly"

            ExposedDropdownMenuBox(
                expanded = expanded,
                onExpandedChange = { expanded = !expanded },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                OutlinedTextField(
                    value = selectedName,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Monitoring") },
                    leadingIcon = if (selectedSummary?.needsAttention == true) {
                        {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.error),
                            )
                        }
                    } else null,
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                    modifier = Modifier
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        .fillMaxWidth(),
                )
                ExposedDropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false },
                ) {
                    uiState.linkedElderly.forEach { link ->
                        val summary = uiState.elderlySummaries[link.elderlyUid]
                        DropdownMenuItem(
                            text = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    if (summary?.needsAttention == true) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.error),
                                        )
                                    }
                                    Text(link.elderlyName.ifBlank { "Elderly" })
                                    summary?.attentionReason?.let { reason ->
                                        Text(
                                            text = "($reason)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.error,
                                        )
                                    }
                                }
                            },
                            onClick = {
                                expanded = false
                                onSelectElderly(link.elderlyUid)
                            },
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            SafeZoneMap(
                homeLocation = uiState.draftCenter,
                safeZoneRadiusMeters = uiState.draftRadiusMeters,
                locationState = null,
                trackedLocation = trackedPoint,
                isTrackedLocationOld = !isSharing,
                onMapClick = onMapTapped,
                modifier = Modifier.fillMaxSize(),
            )
        }

        Surface(
            tonalElevation = 3.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val (zoneLabel, zoneColor) = when {
                        uiState.savedZone == null -> "No safe zone set" to MaterialTheme.colorScheme.onSurfaceVariant
                        !isSharing -> "Sharing off" to MaterialTheme.colorScheme.error
                        selectedSummary?.isOutsideZone == true -> "Outside safe zone" to MaterialTheme.colorScheme.error
                        else -> "Inside safe zone" to MaterialTheme.colorScheme.primary
                    }
                    Text(
                        text = zoneLabel,
                        style = MaterialTheme.typography.titleSmall,
                        color = zoneColor,
                    )
                    Text(
                        text = lastUpdatedText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                if (!isSharing) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Location sharing is off. Any marker shown on the map is an old location.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                uiState.savedZone?.updatedByName?.takeIf { it.isNotBlank() }?.let { editor ->
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Last edited by $editor",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = if (uiState.draftCenter == null) {
                        "Tap on the map to set safe zone center"
                    } else {
                        "Safe zone radius: ${uiState.draftRadiusMeters.roundToInt()} m"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                )

                Slider(
                    value = uiState.draftRadiusMeters.toFloat(),
                    onValueChange = { onRadiusChanged(it.toDouble()) },
                    valueRange = 50f..2000f,
                    enabled = !uiState.isSaving && uiState.draftCenter != null,
                )

                uiState.statusMessage?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = onSave,
                        enabled = !uiState.isSaving && uiState.draftCenter != null,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(if (uiState.isSaving) "Saving..." else "Save Safe Zone")
                    }

                    if (uiState.savedZone != null) {
                        OutlinedButton(
                            onClick = onDelete,
                            enabled = !uiState.isSaving,
                        ) {
                            Text("Delete")
                        }
                    }
                }
            }
        }
    }
}
