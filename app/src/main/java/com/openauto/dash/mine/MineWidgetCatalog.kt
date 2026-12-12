package com.openauto.dash.mine

import com.openauto.dash.BuiltinKind
import com.openauto.dash.WidgetCategory

internal fun showVerticalBar(category: WidgetCategory?, query: String): Boolean =
    (category == null || category == WidgetCategory.MINE) && query.isEmpty()

internal fun previewCategory(kind: BuiltinKind): WidgetCategory = when (kind) {
    BuiltinKind.MINE_CLOCK_DATE -> WidgetCategory.INFO
    BuiltinKind.MINE_APPS -> WidgetCategory.APPS
    BuiltinKind.MINE_MAP -> WidgetCategory.NAVIGATION
    else -> kind.category
}
