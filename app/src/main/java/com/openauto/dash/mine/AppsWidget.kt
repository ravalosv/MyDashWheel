package com.openauto.dash.mine

import android.content.Context
import android.content.Intent
import android.net.wifi.SupplicantState
import android.net.wifi.WifiManager
import android.os.Build
import android.provider.Settings as AndroidSettings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.openauto.dash.DashColors
import com.openauto.dash.DashShape
import com.openauto.dash.DashSize
import com.openauto.dash.PhoneLink
import com.openauto.dash.PhoneLinkState
import com.openauto.dash.QUICK_PANEL_WIDTH
import com.openauto.dash.QuickSliders
import com.openauto.dash.QuickSwitches
import com.openauto.dash.R
import com.openauto.dash.WindowMenu
import com.openauto.dash.keepClearOfWindows

internal val LocalOpenAppsDrawer = compositionLocalOf<() -> Unit> {
    error("App drawer action is not provided")
}

internal val LocalOpenSettings = compositionLocalOf<() -> Unit> {
    error("Settings action is not provided")
}
internal val LocalToggleEdit = compositionLocalOf<() -> Unit> {
    error("Toggle edit action is not provided")
}
internal val LocalOpenTemplates = compositionLocalOf<() -> Unit> {
    error("Templates action is not provided")
}

@Composable
internal fun AppsWidget(modifier: Modifier = Modifier, backgroundOpacity: Float = 1f) {
    val context = LocalContext.current
    val openAppsDrawer = LocalOpenAppsDrawer.current
    val openSettings = LocalOpenSettings.current
    val toggleEdit = LocalToggleEdit.current
    val openTemplates = LocalOpenTemplates.current

    val phoneState = PhoneLink.state.collectAsState().value
    val companionConnected = phoneState is PhoneLinkState.Connected

    var menuOpen by remember { mutableStateOf(false) }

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
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 1) Wi-Fi: estado y acceso a configuración de red
                val wifiManager = context.getSystemService(Context.WIFI_SERVICE) as? WifiManager
                val wifiConnected = runCatching {
                    wifiManager?.isWifiEnabled == true &&
                            wifiManager?.connectionInfo?.supplicantState == SupplicantState.COMPLETED
                }.getOrDefault(false)

                IconButton(
                    onClick = {
                        val action = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            AndroidSettings.Panel.ACTION_WIFI
                        } else {
                            AndroidSettings.ACTION_WIFI_SETTINGS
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

                // 2) Companion: estado del enlace con el teléfono y forzar reconexión
                IconButton(
                    onClick = { PhoneLink.retryNow() }
                ) {
                    Icon(
                        imageVector = Icons.Filled.PhoneAndroid,
                        contentDescription = stringResource(
                            if (companionConnected) R.string.mine_companion_connected
                            else R.string.mine_companion_disconnected
                        ),
                        tint = if (companionConnected) DashColors.Accent else DashColors.TextPrimary,
                        modifier = Modifier.size(iconSize)
                    )
                }

                // 3) Apps: abre el cajón de aplicaciones del sistema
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

                // 4) Menú de tres puntos verticales: mismo menú que la ⋮ de la toolbar del Dash
                IconButton(
                    onClick = { menuOpen = true }
                ) {
                    Icon(
                        imageVector = Icons.Filled.MoreVert,
                        contentDescription = stringResource(R.string.dash_more),
                        tint = DashColors.TextPrimary,
                        modifier = Modifier.size(iconSize)
                    )
                }
            }

            // Menú desplegable: mismo contenido que la ⋮ de la toolbar del Dash.
            // WindowMenu lo mantiene dentro de la ventana del dashboard.
            WindowMenu(
                expanded = menuOpen,
                onDismissRequest = { menuOpen = false },
                modifier = Modifier.keepClearOfWindows(),
                shape = DashShape.Large,
                containerColor = lerp(
                    DashColors.Card.copy(alpha = 1f),
                    DashColors.CardHi.copy(alpha = 1f),
                    0.5f
                ),
                border = BorderStroke(1.5.dp, DashColors.Accent.copy(alpha = 0.55f)),
                shadow = 16.dp
            ) {
                Column(
                    modifier = Modifier.width(QUICK_PANEL_WIDTH).padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickSliders(Modifier.fillMaxWidth())
                    QuickSwitches(columns = 3)
                    DropdownMenuItem(
                        modifier = Modifier.heightIn(min = DashSize.MenuRow),
                        text = {
                            Text(
                                stringResource(R.string.dash_menu_edit_dashboards),
                                color = DashColors.TextPrimary,
                                style = MaterialTheme.typography.bodyLarge,
                                maxLines = 1
                            )
                        },
                        leadingIcon = {
                            Icon(
                                Icons.Filled.Edit,
                                contentDescription = null,
                                tint = DashColors.TextSecondary
                            )
                        },
                        onClick = toggleEdit
                    )
                    DropdownMenuItem(
                        modifier = Modifier.heightIn(min = DashSize.MenuRow),
                        text = {
                            Text(
                                stringResource(R.string.templates_button),
                                color = DashColors.TextPrimary,
                                style = MaterialTheme.typography.bodyLarge,
                                maxLines = 1
                            )
                        },
                        leadingIcon = {
                            Icon(
                                Icons.Filled.Apps,
                                contentDescription = null,
                                tint = DashColors.TextSecondary
                            )
                        },
                        onClick = openTemplates
                    )
                    DropdownMenuItem(
                        modifier = Modifier.heightIn(min = DashSize.MenuRow),
                        text = {
                            Text(
                                stringResource(R.string.settings_menu),
                                color = DashColors.Accent,
                                fontWeight = FontWeight.SemiBold,
                                style = MaterialTheme.typography.bodyLarge,
                                maxLines = 1
                            )
                        },
                        onClick = openSettings
                    )
                }
            }
        }
    }
}
