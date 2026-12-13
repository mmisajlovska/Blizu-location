package com.example.mpip_locationteam.ui.map

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.mpip_locationteam.domain.geo.LatLngPoint
import com.example.mpip_locationteam.domain.geo.buildCirclePolygonGeoJson
import mk.ukim.finki.blizu.core.designsystem.FinkiTheme
import org.maplibre.compose.camera.CameraUpdate
import org.maplibre.compose.expressions.dsl.const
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
    locationState: LocationState,
    modifier: Modifier = Modifier,
) {
    val circleGeoJson = remember(homeLocation, safeZoneRadiusMeters) {
        homeLocation?.let {
            buildCirclePolygonGeoJson(center = it, radiusMeters = safeZoneRadiusMeters)
        }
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
                color = const(FinkiTheme.extra.focus.copy(0.5f)),
            )
            LineLayer(
                id = "safe-zone-border",
                source = safeZoneSource,
                color = const(FinkiTheme.extra.statusOk.copy(0.7f)),
                width = const(5.dp),
            )
        }

        LocationIndicatorLayer(
            id = "user-location",
            locationState = locationState,
        )

        currentMapState.hashCode()
    }

    LaunchedEffect(homeLocation) {
        val target = homeLocation ?: return@LaunchedEffect
        mapState.animateCamera(
            CameraUpdate(
                center = Position(latitude = target.latitude, longitude = target.longitude),
                zoom = 15.0,
            )
        )
    }

    MaplibreMap(
        state = mapState,
        modifier = modifier,
    )
}