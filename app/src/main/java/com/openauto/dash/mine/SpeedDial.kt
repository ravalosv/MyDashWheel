package com.openauto.dash.mine

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.openauto.dash.DashColors
import com.openauto.dash.DashEffects
import com.openauto.dash.LocalPageActive
import com.openauto.dash.LocalUnits
import com.openauto.dash.WidgetFace
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

internal fun speedDialMaximum(imperial: Boolean): Int = if (imperial) 120 else 200

internal fun speedDialProgress(speed: Float?, imperial: Boolean): Float? {
    if (speed == null || !speed.isFinite()) return null
    return (speed / speedDialMaximum(imperial)).coerceIn(0f, 1f)
}

internal fun speedDialReading(speed: Float?, animatedSpeed: Float, missing: String): String =
    if (speed == null || !speed.isFinite()) missing else animatedSpeed.coerceAtLeast(0f).roundToInt().toString()

@Composable
internal fun SpeedDial(face: WidgetFace, modifier: Modifier = Modifier) {
    val imperial = LocalUnits.current.imperial
    val speed = face.number?.takeIf { it.isFinite() }?.coerceAtLeast(0f)
    val animate = DashColors.Effects != DashEffects.NONE && LocalPageActive.current
    val animatedSpeed by animateFloatAsState(
        targetValue = speed ?: 0f,
        animationSpec = if (animate) tween(450) else snap(),
        label = "speed dial"
    )
    val animatedProgress = speedDialProgress(animatedSpeed, imperial) ?: 0f
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val accent = DashColors.Accent
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val side = minOf(maxWidth, maxHeight)
        val small = side.value < 100f
        val labelSize = with(density) { (side * 0.065f).toSp() }
        val unitSize = with(density) { (side * 0.075f).toSp() }
        val valueSize = with(density) { (side * 0.22f).toSp() }
        val captionSize = with(density) { (side * 0.06f).toSp() }
        Box(Modifier.size(side), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val d = size.minDimension
                val c = center
                val r = d * 0.48f
                drawCircle(color = Color(0xE0181A23), radius = r)
                val rimSize = Size(r * 2f, r * 2f)
                val rimTop = Offset(c.x - r, c.y - r)
                drawArc(Color(0xFFE9EDF2), 128f, 284f, false, rimTop, rimSize, style = Stroke(d * 0.012f, cap = StrokeCap.Round))
                val arcSize = Size(r * 1.54f, r * 1.54f)
                val arcTop = Offset(c.x - arcSize.width / 2f, c.y - arcSize.height / 2f)
                drawArc(Color.White.copy(alpha = 0.06f), 150f, 240f, false, arcTop, arcSize, style = Stroke(r * 0.3f))
                if (speed != null && animatedProgress > 0f) {
                    val sweep = 240f * animatedProgress
                    val end = sweep / 360f
                    val gradient = Brush.sweepGradient(
                        0f to accent.copy(alpha = 0.08f),
                        end * 0.5f to accent.copy(alpha = 0.5f),
                        end to accent.copy(alpha = 0.95f),
                        1f to accent.copy(alpha = 0.95f),
                        center = c
                    )
                    rotate(150f, c) {
                        drawArc(gradient, 0f, sweep, false, arcTop, arcSize, style = Stroke(r * 0.3f))
                    }
                    val edgeRadius = r * 0.925f
                    drawArc(
                        accent, 150f, sweep, false,
                        Offset(c.x - edgeRadius, c.y - edgeRadius),
                        Size(edgeRadius * 2f, edgeRadius * 2f),
                        style = Stroke(d * 0.01f)
                    )
                }
                val max = speedDialMaximum(imperial)
                val ticks = max / 10
                for (i in 0..ticks) {
                    val angle = (150.0 + 240.0 * i / ticks) * PI / 180.0
                    val major = i % 2 == 0
                    val inner = r * if (major) 0.80f else 0.86f
                    val outer = r * 0.91f
                    val direction = Offset(cos(angle).toFloat(), sin(angle).toFloat())
                    drawLine(Color.White.copy(alpha = if (major) 0.7f else 0.33f), c + direction * inner, c + direction * outer, strokeWidth = d * if (major) 0.009f else 0.005f)
                    if (major && (i % 4 == 0 || i == ticks)) {
                        val text = (i * 10).toString()
                        val layout = measurer.measure(text, style = TextStyle(color = Color(0xFFE0E4EB), fontSize = labelSize))
                        val p = c + direction * (r * 0.64f)
                        drawText(layout, topLeft = Offset(p.x - layout.size.width / 2f, p.y - layout.size.height / 2f))
                    }
                }
                if (speed != null) {
                    val angle = (150.0 + 240.0 * animatedProgress) * PI / 180.0
                    val direction = Offset(cos(angle).toFloat(), sin(angle).toFloat())
                    val start = c + direction * (r * 0.5f)
                    val end = c + direction * (r * 0.97f)
                    if (animate) drawLine(accent.copy(alpha = 0.4f), start, end, strokeWidth = r * 0.08f, cap = StrokeCap.Round)
                    drawLine(Color.White, start, end, strokeWidth = r * 0.03f, cap = StrokeCap.Round)
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(face.unit, color = accent, fontSize = unitSize, maxLines = 1)
                Text(speedDialReading(face.number, animatedSpeed, face.value), color = Color.White, fontSize = valueSize, fontWeight = FontWeight.Bold, maxLines = 1)
                if (speed == null && !small) {
                    Text(face.caption, color = Color(0xFFE0E4EB), fontSize = captionSize, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                }
            }
        }
    }
}
