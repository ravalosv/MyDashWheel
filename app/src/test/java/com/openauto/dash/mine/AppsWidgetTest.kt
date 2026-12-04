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

class AppsWidgetTest {
    @Test
    fun widgetIsOfferedWithAnIconSizedDefaultAndTwoCellMinimum() {
        val kind = BuiltinKind.MINE_APPS
        assertTrue(kind.offered)
        assertEquals(WidgetCategory.APPS, kind.category)
        assertFalse(kind in ClusterLayouts.KINDS)
        assertEquals(2, kind.coarseW)
        assertEquals(2, kind.coarseH)
        assertEquals(2 * GRID_SCALE, kind.defaultW)
        assertEquals(2 * GRID_SCALE, kind.defaultH)
        assertEquals(2 to 2, kind.minSize())
    }

    @Test
    fun widgetCanBeSavedWithItsBackgroundOpacity() {
        val widget = DashboardItem.BuiltinWidget(
            BuiltinKind.MINE_APPS,
            w = 2 * GRID_SCALE,
            h = 2 * GRID_SCALE,
            frame = TileFrame(opacity = 0.6f)
        )
        val pages = listOf(listOf(widget), emptyList(), emptyList())
        assertEquals(pages, DashboardStore.parsePages(DashboardStore.serializePages(pages)))
    }
}
