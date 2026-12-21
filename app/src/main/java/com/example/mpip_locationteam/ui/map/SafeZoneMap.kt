package com.example.mpip_locationteam.ui.map

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.mpip_locationteam.domain.geo.LatLngPoint
import com.example.mpip_locationteam.domain.geo.buildCirclePolygonGeoJson
import com.example.mpip_locationteam.domain.geo.buildPointGeoJson
import mk.ukim.finki.blizu.core.designsystem.FinkiTheme
import org.maplibre.compose.camera.CameraUpdate
import org.maplibre.compose.expressions.dsl.const
import org.maplibre.compose.interaction.ClickResult
import org.maplibre.compose.interaction.MapInteractions
import org.maplibre.compose.layers.CircleLayer
import org.maplibre.compose.layers.FillLayer
import org.maplibre.compose.layers.LineLayer
import org.maplibre.compose.layers.LocationIndicatorLayer
import org.maplibre.compose.location.LocationState
import org.maplibre.compose.map.LocalMapState
import org.maplibre.compose.map.MaplibreMap
import org.maplibre.compose.map.rememberMapState
import org.maplibre.compose.sources.GeoJsonData
import org.maplibre.compose.sources.rememberGeoJsonSource
import org.maplibre.compose.style.BaseStyle
import org.maplibre.spatialk.geojson.Position

@Composable
fun SafeZoneMap(
    homeLocation: LatLngPoint?,
    safeZoneRadiusMeters: Double,
    locationState: LocationState? = null,
    trackedLocation: LatLngPoint? = null,
    isTrackedLocationOld: Boolean = false,
    modifier: Modifier = Modifier,
    onMapClick: ((LatLngPoint) -> Unit)? = null,
) {
    val circleGeoJson = remember(homeLocation, safeZoneRadiusMeters) {
        homeLocation?.let {
            buildCirclePolygonGeoJson(center = it, radiusMeters = safeZoneRadiusMeters)
        }
    }
    val trackedGeoJson = remember(trackedLocation) {
        trackedLocation?.let { buildPointGeoJson(it) }
    }

    val mapState = rememberMapState(
        baseStyle = BaseStyle.Uri("https://tiles.openfreemap.org/styles/liberty"),
    ) {
        val currentMapState = checkNotNull(LocalMapState.current)

        if (circleGeoJson != null) {
            val safeZoneSource = rememberGeoJsonSource(
                data = GeoJsonData.JsonString(circleGeoJson),
            )
            FillLayer(
                id = "safe-zone-fill",
                source = safeZoneSource,
                color = const(FinkiTheme.extra.focus.copy(0.35f)),
            )
            LineLayer(
                id = "safe-zone-border",
                source = safeZoneSource,
                color = const(FinkiTheme.extra.statusOk.copy(0.8f)),
                width = const(4.dp),
            )
        }

        if (trackedGeoJson != null) {
            val trackedSource = rememberGeoJsonSource(
                data = GeoJsonData.JsonString(trackedGeoJson),
            )
            CircleLayer(
                id = "tracked-elderly-location",
                source = trackedSource,
                radius = const(9.dp),
                color = const(if (isTrackedLocationOld) Color.Gray else Color(0xFF1E88E5)),
                strokeWidth = const(3.dp),
                strokeColor = const(Color.White),
            )
        }

        if (locationState != null) {
            LocationIndicatorLayer(
                id = "user-location",
                locationState = locationState,
            )
        }

        currentMapState.hashCode()
    }

    var hasCenteredInitial by remember { mutableStateOf(false) }

    LaunchedEffect(homeLocation, trackedLocation, locationState?.lastLocation) {
        if (homeLocation != null) {
            hasCenteredInitial = true
            mapState.animateCamera(
                CameraUpdate(
                    center = Position(latitude = homeLocation.latitude, longitude = homeLocation.longitude),
                    zoom = 15.0,
                )
            )
        } else if (!hasCenteredInitial) {
            val target = trackedLocation?.let { Position(it.latitude, it.longitude) }
                ?: locationState?.lastLocation?.position
                ?: return@LaunchedEffect
            hasCenteredInitial = true
            mapState.animateCamera(
                CameraUpdate(
                    center = target,
                    zoom = 15.0,
                )
            )
        }
    }

    val interactions = remember(onMapClick) {
        if (onMapClick != null) {
            MapInteractions(MapInteractions.Standard) {
                callbacks {
                    click {
                        onEvent { event ->
                            val pos = event.position ?: return@onEvent ClickResult.Pass
                            onMapClick(
                                LatLngPoint(
                                    latitude = pos.latitude,
                                    longitude = pos.longitude,
                                )
                            )
                            ClickResult.Consume
                        }
                    }
                }
            }
        } else {
            MapInteractions.Standard
        }
    }

    MaplibreMap(
        state = mapState,
        modifier = modifier,
        interactions = interactions,
    )
}
