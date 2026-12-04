package com.openauto.dash.mine

internal class PlaceRefresh {
    private var lastPlaces: List<Triple<String, Double, Double>>? = null
    private var lastAt = 0L

    fun waitMillis(places: List<Triple<String, Double, Double>>, now: Long, interval: Long): Long =
        if (places == lastPlaces) (interval - (now - lastAt)).coerceAtLeast(0L) else 0L

    fun record(places: List<Triple<String, Double, Double>>, now: Long) {
        lastPlaces = places.toList()
        lastAt = now
    }
}
