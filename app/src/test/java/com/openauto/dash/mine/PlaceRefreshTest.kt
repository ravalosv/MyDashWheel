package com.openauto.dash.mine

import org.junit.Assert.assertEquals
import org.junit.Test

class PlaceRefreshTest {
    @Test
    fun waitsForSamePlacesButNotChangedPlaces() {
        val refresh = PlaceRefresh()
        val places = listOf(Triple("home", 1.0, 2.0), Triple("other", 3.0, 4.0))
        assertEquals(0L, refresh.waitMillis(places, 100, 300))
        refresh.record(places, 100)
        assertEquals(200L, refresh.waitMillis(places, 200, 300))
        assertEquals(0L, refresh.waitMillis(places, 400, 300))
        assertEquals(0L, refresh.waitMillis(listOf(Triple("home", 1.0, 5.0)), 200, 300))
        assertEquals(0L, refresh.waitMillis(places.reversed(), 200, 300))
    }
}
