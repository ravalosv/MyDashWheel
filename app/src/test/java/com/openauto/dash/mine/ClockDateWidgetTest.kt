package com.openauto.dash.mine

import com.openauto.dash.BuiltinKind
import com.openauto.dash.ClusterLayouts
import com.openauto.dash.DashboardItem
import com.openauto.dash.DashboardStore
import com.openauto.dash.GRID_SCALE
import com.openauto.dash.TileFrame
import com.openauto.dash.WidgetCategory
import com.openauto.dash.minSize
import com.openauto.dash.offered
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ClockDateWidgetTest {
    @Test
    fun widgetIsOfferedInInfoWithWideDefaultAndReadableMinimum() {
        val kind = BuiltinKind.MINE_CLOCK_DATE
        assertTrue(kind.offered)
        assertEquals(WidgetCategory.INFO, kind.category)
        assertFalse(kind in ClusterLayouts.KINDS)
        assertEquals(5, kind.coarseW)
        assertEquals(1, kind.coarseH)
        assertEquals(3 * GRID_SCALE, kind.minSize().first)
        assertEquals(1 * GRID_SCALE, kind.minSize().second)
    }

    @Test
    fun independentWidgetCanCoexistWithClockAndSurvivesSaving() {
        val clock = DashboardItem.BuiltinWidget(BuiltinKind.CLOCK, 0, 0, 9, 6)
        val date = DashboardItem.BuiltinWidget(
            BuiltinKind.MINE_CLOCK_DATE,
            0,
            6,
            15,
            3,
            frame = TileFrame(opacity = 0.6f)
        )
        val pages = listOf(listOf(clock, date), emptyList(), emptyList())
        assertEquals(pages, DashboardStore.parsePages(DashboardStore.serializePages(pages)))
    }
}
