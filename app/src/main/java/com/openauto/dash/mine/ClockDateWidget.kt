package com.openauto.dash.mine

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.openauto.dash.DashColors
import com.openauto.dash.LocalUnits
import com.openauto.dash.openClockApp
import com.openauto.dash.rememberDateFormat
import com.openauto.dash.rememberNow
import java.util.Locale

@Composable
internal fun ClockDateWidget(modifier: Modifier = Modifier, backgroundOpacity: Float = 1f) {
    val context = LocalContext.current
    val now = rememberNow(60_000L)
    val units = LocalUnits.current
    val locale = Locale.getDefault()
    val timeFormat = rememberDateFormat(units.digitsPattern())
    val meridiemFormat = rememberDateFormat("a")
    val dateFormat = rememberDateFormat("EEEEdMMMM", best = true)
    val time = timeFormat.format(now)
    val meridiem = if (units.clock24) "" else meridiemFormat.format(now)
    val date = dateFormat.format(now).replaceFirstChar { it.titlecase(locale) }

    Card(
        modifier = modifier.clickable { openClockApp(context) },
        colors = CardDefaults.cardColors(
            containerColor = DashColors.Card.copy(alpha = DashColors.Card.alpha * backgroundOpacity)
        )
    ) {
        BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            val wide = maxWidth.value / maxHeight.value >= 1.4f
            val timeSize = (maxHeight.value * 0.55f).coerceIn(18f, 46f).sp
            val detailSize = (maxHeight.value * 0.25f).coerceIn(11f, 18f).sp

            if (wide) {
                Row(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Start
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = time,
                            color = DashColors.TextPrimary,
                            fontSize = timeSize,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (meridiem.isNotBlank()) {
                            Text(
                                text = meridiem,
                                modifier = Modifier.padding(start = 3.dp),
                                color = DashColors.TextSecondary,
                                fontSize = detailSize,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Text(
                        text = date,
                        modifier = Modifier.weight(1f).padding(start = 8.dp),
                        color = DashColors.TextSecondary,
                        fontSize = detailSize,
                        textAlign = TextAlign.Start,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else {
                val compactTimeSize = (maxHeight.value * 0.42f).coerceIn(18f, 46f).sp
                val compactDetailSize = (maxHeight.value * 0.22f).coerceIn(11f, 18f).sp
                Column(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalAlignment = Alignment.Start,
                    verticalArrangement = Arrangement.Center
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Start,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = time,
                            color = DashColors.TextPrimary,
                            fontSize = compactTimeSize,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (meridiem.isNotBlank()) {
                            Text(
                                text = meridiem,
                                modifier = Modifier.padding(start = 4.dp),
                                color = DashColors.TextSecondary,
                                fontSize = compactDetailSize,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Text(
                        text = date,
                        modifier = Modifier.fillMaxWidth(),
                        color = DashColors.TextSecondary,
                        fontSize = compactDetailSize,
                        textAlign = TextAlign.Start,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
