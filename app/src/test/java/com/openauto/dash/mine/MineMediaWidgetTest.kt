package com.openauto.dash.mine

import com.openauto.dash.BuiltinKind
import com.openauto.dash.ClusterLayouts
import com.openauto.dash.DashboardItem
import com.openauto.dash.DashboardStore
import com.openauto.dash.HeadUnitMedia
import com.openauto.dash.WidgetCategory
import com.openauto.dash.offered
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MineMediaWidgetTest {
    @Test
    fun progressAndSourceLabelsHandleMissingAndBluetoothMetadata() {
        assertEquals(0f, mineMediaProgressFraction(0L, 0L), 0f)
        assertEquals(0f, mineMediaProgressFraction(-1L, 100L), 0f)
        assertEquals(0.5f, mineMediaProgressFraction(50L, 100L), 0.001f)
        assertEquals(1f, mineMediaProgressFraction(150L, 100L), 0f)
        assertEquals("Bluetooth", mineMediaSourceLabel(HeadUnitMedia.PHONE, null))
        assertEquals("Spotify", mineMediaSourceLabel("com.spotify.music", "Spotify"))
    }

    @Test
    fun mediaCopyIsASeparateCatalogEntryWithMatchingSize() {
        assertTrue(BuiltinKind.MEDIA.offered)
        assertTrue(BuiltinKind.MINE_MEDIA.offered)
        assertEquals(WidgetCategory.APPS, BuiltinKind.MEDIA.category)
        assertEquals(WidgetCategory.MINE, BuiltinKind.MINE_MEDIA.category)
        assertEquals(WidgetCategory.APPS, previewCategory(BuiltinKind.MINE_MEDIA))
        assertEquals(BuiltinKind.MEDIA.defaultW, BuiltinKind.MINE_MEDIA.defaultW)
        assertEquals(BuiltinKind.MEDIA.defaultH, BuiltinKind.MINE_MEDIA.defaultH)
        assertFalse(BuiltinKind.MINE_MEDIA in ClusterLayouts.KINDS)
    }

    @Test
    fun savedOriginalAndCopiedMediaWidgetsStayDistinct() {
        val original = DashboardItem.BuiltinWidget(BuiltinKind.MEDIA, x = 1, y = 2)
        val copy = DashboardItem.BuiltinWidget(BuiltinKind.MINE_MEDIA, x = 13, y = 2)
        val pages = listOf(listOf(original, copy), emptyList(), emptyList())
        assertEquals(pages, DashboardStore.parsePages(DashboardStore.serializePages(pages)))

        val legacy = """{"schema":3,"pages":[[{"t":"builtin","k":"MEDIA","gx":1,"gy":2,"gw":10,"gh":6}],[],[]]}"""
        assertEquals(
            listOf(DashboardItem.BuiltinWidget(BuiltinKind.MEDIA, x = 1, y = 2, w = 10, h = 6)),
            DashboardStore.parsePages(legacy)!![0]
        )
    }
}
