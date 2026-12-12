package com.openauto.dash.mine

import com.openauto.dash.BuiltinKind
import com.openauto.dash.ClusterLayouts
import com.openauto.dash.DashboardItem
import com.openauto.dash.DashboardStore
import com.openauto.dash.WidgetCategory
import com.openauto.dash.minSize
import com.openauto.dash.offered
import com.openauto.dash.standsIn
import com.openauto.dash.valhallaRoute
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MineMapWidgetTest {
    @Test
    fun navigationUsesTheRouterOfTheWidgetThatStartedIt() {
        assertEquals(::valhallaRoute, mapRouter(false))
        assertEquals(::mineValhallaRoute, mapRouter(true))
    }

    @Test
    fun mapsAreSeparateCatalogEntriesWithTheSameSize() {
        assertTrue(BuiltinKind.NAVMAP.offered)
        assertTrue(BuiltinKind.MINE_MAP.offered)
        assertEquals(WidgetCategory.NAVIGATION, BuiltinKind.NAVMAP.category)
        assertEquals(WidgetCategory.MINE, BuiltinKind.MINE_MAP.category)
        assertEquals(BuiltinKind.NAVMAP.defaultW, BuiltinKind.MINE_MAP.defaultW)
        assertEquals(BuiltinKind.NAVMAP.defaultH, BuiltinKind.MINE_MAP.defaultH)
        assertEquals(BuiltinKind.NAVMAP.minSize(), BuiltinKind.MINE_MAP.minSize())
        assertTrue(DashboardItem.BuiltinWidget(BuiltinKind.MINE_MAP).standsIn())
        assertFalse(BuiltinKind.MINE_MAP in ClusterLayouts.KINDS)
    }

    @Test
    fun savedOriginalRemainsOriginalAndBothMapsSurviveSaving() {
        val original = DashboardItem.BuiltinWidget(BuiltinKind.NAVMAP, x = 1, y = 2, w = 12, h = 9)
        val custom = DashboardItem.BuiltinWidget(BuiltinKind.MINE_MAP, x = 13, y = 2, w = 12, h = 9)
        val pages = listOf(listOf(original, custom), emptyList(), emptyList())
        assertEquals(pages, DashboardStore.parsePages(DashboardStore.serializePages(pages)))
        val legacy = """{"schema":3,"pages":[[{"t":"builtin","k":"NAVMAP","gx":1,"gy":2,"gw":12,"gh":9}],[],[]]}"""
        assertEquals(listOf(original), DashboardStore.parsePages(legacy)!![0])
    }
}
