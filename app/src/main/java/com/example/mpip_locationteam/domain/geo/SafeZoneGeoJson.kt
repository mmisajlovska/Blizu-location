package com.example.mpip_locationteam.domain.geo

import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

data class LatLngPoint(
    val latitude: Double,
    val longitude: Double,
)

fun buildCirclePolygonGeoJson(
    center: LatLngPoint,
    radiusMeters: Double,
    points: Int = 72,
): String {
    val safeRadius = radiusMeters.coerceAtLeast(1.0)
    val earthRadiusMeters = 6_371_000.0
    val angularDistance = safeRadius / earthRadiusMeters

    val lat1 = Math.toRadians(center.latitude)
    val lon1 = Math.toRadians(center.longitude)

    val coords = buildList {
        for (i in 0..points) {
            val bearing = 2.0 * Math.PI * (i.toDouble() / points)
            val lat2 = asin(
                sin(lat1) * cos(angularDistance) +
                        cos(lat1) * sin(angularDistance) * cos(bearing)
            )
            val lon2 = lon1 + atan2(
                sin(bearing) * sin(angularDistance) * cos(lat1),
                cos(angularDistance) - sin(lat1) * sin(lat2)
            )
            add("[${Math.toDegrees(lon2)}, ${Math.toDegrees(lat2)}]")
        }
    }.joinToString(separator = ",")

    return """
        {
          "type": "FeatureCollection",
          "features": [
            {
              "type": "Feature",
              "properties": { "radiusMeters": $safeRadius },
              "geometry": {
                "type": "Polygon",
                "coordinates": [[$coords]]
              }
            }
          ]
        }
    """.trimIndent()
}

fun buildPointGeoJson(point: LatLngPoint): String = """
    {
      "type": "FeatureCollection",
      "features": [
        {
          "type": "Feature",
          "properties": {},
          "geometry": {
            "type": "Point",
            "coordinates": [${point.longitude}, ${point.latitude}]
          }
        }
      ]
    }
""".trimIndent()