package com.openauto.dash.mine

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.openauto.dash.DashColors
import com.openauto.dash.R

internal val LocalOpenAppsDrawer = compositionLocalOf<() -> Unit> {
    error("App drawer action is not provided")
}

@Composable
internal fun AppsWidget(modifier: Modifier = Modifier, backgroundOpacity: Float = 1f) {
    val openAppsDrawer = LocalOpenAppsDrawer.current
    Card(
        modifier = modifier.clickable(role = Role.Button, onClick = openAppsDrawer),
        colors = CardDefaults.cardColors(
            containerColor = DashColors.Card.copy(alpha = DashColors.Card.alpha * backgroundOpacity)
        )
    ) {
        BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            val iconSize = minOf(maxWidth, maxHeight) * 0.8f
            Icon(
                imageVector = Icons.Filled.Apps,
                contentDescription = stringResource(R.string.apps_tab_apps),
                tint = DashColors.TextPrimary,
                modifier = Modifier.size(iconSize)
            )
        }
    }
}
