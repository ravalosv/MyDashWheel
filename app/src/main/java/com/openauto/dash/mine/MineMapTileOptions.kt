package com.openauto.dash.mine

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.openauto.dash.FrameSwitch
import com.openauto.dash.R

@Composable
internal fun MineMapHideSearchPlacesSwitch(
    hideSearchAndPlaces: Boolean,
    onChange: (Boolean) -> Unit
) {
    FrameSwitch(
        icon = Icons.Filled.Search,
        title = stringResource(R.string.mine_map_hide_search_places),
        detail = stringResource(
            if (hideSearchAndPlaces) R.string.mine_map_hide_search_places_on else R.string.mine_map_hide_search_places_off
        ),
        on = hideSearchAndPlaces,
        onChange = onChange,
        titleMaxLines = 2
    )
}
