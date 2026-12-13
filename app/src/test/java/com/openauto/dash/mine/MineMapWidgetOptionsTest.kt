package com.openauto.dash.mine

import com.openauto.dash.BuiltinKind
import com.openauto.dash.DashboardItem
import com.openauto.dash.DashboardStore
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MineMapWidgetOptionsTest {
    @Test
    fun hiddenSearchAndPlacesRoundTripWithTheMineMapTile() {
        val hidden = DashboardItem.BuiltinWidget(
            kind = BuiltinKind.MINE_MAP,
            hideSearchAndPlaces = true
        )
        val pages = listOf(listOf(hidden), emptyList(), emptyList())
        val json = DashboardStore.serializePages(pages)

        assertTrue(json.contains("\"hsp\":true"))
        assertTrue((DashboardStore.parsePages(json)!!.first().first() as DashboardItem.BuiltinWidget).hideSearchAndPlaces)
    }

    @Test
    fun existingLayoutsKeepSearchAndPlacesVisibleByDefault() {
        val oldLayout = """[[{"t":"builtin","k":"MINE_MAP","gx":0,"gy":0,"gw":5,"gh":3}],[],[]]"""

        assertFalse((DashboardStore.parsePages(oldLayout)!!.first().first() as DashboardItem.BuiltinWidget).hideSearchAndPlaces)
    }
}
