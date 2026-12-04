package com.openauto.dash.mine

import com.openauto.dash.BuiltinKind
import com.openauto.dash.DashboardItem
import com.openauto.dash.DashboardStore
import com.openauto.dash.WidgetDesign
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SpeedDialTest {
    @Test
    fun progressMatchesDisplayedScaleAndHandlesMissingSpeed() {
        assertEquals(0.25f, speedDialProgress(50f, false)!!, 0.0001f)
        assertEquals(0.5f, speedDialProgress(60f, true)!!, 0.0001f)
        assertEquals(0f, speedDialProgress(-1f, false)!!, 0f)
        assertEquals(1f, speedDialProgress(250f, false)!!, 0f)
        assertNull(speedDialProgress(null, false))
        assertNull(speedDialProgress(Float.NaN, false))
        assertNull(speedDialProgress(Float.POSITIVE_INFINITY, true))
        assertEquals(1f, speedDialProgress(120f, true)!!, 0f)
    }

    @Test
    fun readingTracksAnimatedSpeedWithoutHidingMissingOrOverscaleValues() {
        assertEquals("48", speedDialReading(80f, 47.6f, "80"))
        assertEquals("225", speedDialReading(225f, 225f, "225"))
        assertEquals("--", speedDialReading(null, 48f, "--"))
        assertEquals("--", speedDialReading(Float.NaN, 48f, "--"))
    }

    @Test
    fun designIsOfferedForSpeedAndSurvivesSaving() {
        val design = WidgetDesign.MINE_SPEED_DIAL
        assertTrue(design in WidgetDesign.offeredFor(BuiltinKind.SPEED_HUD, framed = false))
        assertFalse(design in WidgetDesign.offeredFor(BuiltinKind.CLOCK, framed = false))
        val tile = DashboardItem.BuiltinWidget(BuiltinKind.SPEED_HUD, 0, 0, 6, 6, design = design)
        val pages = listOf(listOf(tile), emptyList(), emptyList())
        assertEquals(pages, DashboardStore.parsePages(DashboardStore.serializePages(pages)))
    }
}
