package com.openauto.dash.mine

import com.openauto.dash.drivingRoute
import org.maplibre.geojson.Point
import org.maplibre.navigation.core.models.DirectionsResponse

internal fun mapRouter(custom: Boolean): (Point, Point, String) -> DirectionsResponse =
    if (custom) ::mineValhallaRoute else ::drivingRoute

internal fun mapRoute(custom: Boolean, origin: Point, destination: Point, language: String): DirectionsResponse =
    mapRouter(custom)(origin, destination, language)
