package com.openauto.dash.mine

import android.content.Context
import android.content.Intent
import android.net.wifi.SupplicantState
import android.net.wifi.WifiManager
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.SettingsEthernet
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import kotlinx.coroutines.flow.map
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import com.openauto.dash.DashColors
import com.openauto.dash.PhoneLink
import com.openauto.dash.PhoneLinkState
import com.openauto.dash.R

internal val LocalOpenAppsDrawer = compositionLocalOf<() -> Unit> {
    error("App drawer action is not provided")
}

@Composable
internal fun AppsWidget(modifier: Modifier = Modifier, backgroundOpacity: Float = 1f) {
    val context = LocalContext.current
    val openAppsDrawer = LocalOpenAppsDrawer.current

    val companionConnected = PhoneLink.state.map { it is PhoneLinkState.Connected }.collectAsState(initial = false).value

    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = DashColors.Card.copy(alpha = DashColors.Card.alpha * backgroundOpacity)
        )
    ) {
        BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            val iconSize = minOf(maxWidth / 3f, maxHeight) * 0.75f

            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 1) Apps: abre el cajón de aplicaciones del sistema
                IconButton(
                    onClick = openAppsDrawer
                ) {
                    Icon(
                        imageVector = Icons.Filled.Apps,
                        contentDescription = stringResource(R.string.mine_apps_widget_blurb),
                        tint = DashColors.TextPrimary,
                        modifier = Modifier.size(iconSize)
                    )
                }

                // 2) Wi-Fi: estado y acceso a configuración de red
                val wifiManager = context.getSystemService(Context.WIFI_SERVICE) as? WifiManager
                val wifiConnected = runCatching {
                    wifiManager?.isWifiEnabled == true &&
                            wifiManager?.connectionInfo?.supplicantState == SupplicantState.COMPLETED
                }.getOrDefault(false)

                IconButton(
                    onClick = {
                        val action = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            Settings.Panel.ACTION_WIFI
                        } else {
                            Settings.ACTION_WIFI_SETTINGS
                        }
                        runCatching {
                            context.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        }
                    }
                ) {
                    Icon(
                        imageVector = if (wifiConnected) Icons.Filled.Wifi else Icons.Filled.WifiOff,
                        contentDescription = stringResource(
                            if (wifiConnected) R.string.mine_wifi_connected else R.string.mine_wifi_disconnected
                        ),
                        tint = if (wifiConnected) DashColors.Accent else DashColors.TextPrimary,
                        modifier = Modifier.size(iconSize)
                    )
                }

                // 3) Companion: estado del enlace con el teléfono y forzar reconexión
                IconButton(
                    onClick = { PhoneLink.retryNow() }
                ) {
                    Icon(
                        imageVector = Icons.Filled.SettingsEthernet,
                        contentDescription = stringResource(
                            if (companionConnected) R.string.mine_companion_connected
                            else R.string.mine_companion_disconnected
                        ),
                        tint = if (companionConnected) DashColors.Accent else DashColors.TextPrimary,
                        modifier = Modifier.size(iconSize)
                    )
                }
            }
        }
    }
}
