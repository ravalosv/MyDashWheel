package com.openauto.dash.mine

import com.openauto.dash.BuiltinKind
import com.openauto.dash.WidgetCategory
import com.openauto.dash.offered
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MineWidgetCatalogTest {
    @Test
    fun ownBuiltinsAreOfferedOnlyInTheNewCategory() {
        assertEquals(
            setOf(BuiltinKind.MINE_CLOCK_DATE, BuiltinKind.MINE_APPS, BuiltinKind.MINE_MAP, BuiltinKind.MINE_MEDIA),
            BuiltinKind.entries.filter { it.offered && it.category == WidgetCategory.MINE }.toSet()
        )
        assertEquals(WidgetCategory.INFO, BuiltinKind.CLOCK.category)
        assertEquals(WidgetCategory.APPS, BuiltinKind.DASH_BAR.category)
    }

    @Test
    fun verticalBarAppearsOnlyInAllAndMineWithoutSearch() {
        assertTrue(showVerticalBar(null, ""))
        assertTrue(showVerticalBar(WidgetCategory.MINE, ""))
        assertFalse(showVerticalBar(WidgetCategory.APPS, ""))
        assertFalse(showVerticalBar(WidgetCategory.MINE, "apps"))
        assertFalse(showVerticalBar(null, "apps"))
    }

    @Test
    fun existingWidgetPreviewColorsRemainInTheirOriginalCategories() {
        assertEquals(WidgetCategory.INFO, previewCategory(BuiltinKind.MINE_CLOCK_DATE))
        assertEquals(WidgetCategory.APPS, previewCategory(BuiltinKind.MINE_APPS))
        assertEquals(WidgetCategory.NAVIGATION, previewCategory(BuiltinKind.NAVMAP))
        assertEquals(WidgetCategory.DRIVING, previewCategory(BuiltinKind.SPEED_HUD))
    }
}
