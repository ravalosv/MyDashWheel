// MINE: #60 independent copy of the dashboard media tile.
@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.openauto.dash.mine

import android.content.Context
import android.content.pm.PackageManager
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.openauto.dash.CarMediaController
import com.openauto.dash.Card
import com.openauto.dash.DashColors
import com.openauto.dash.HeadUnitMedia
import com.openauto.dash.LocalPageActive
import com.openauto.dash.MediaState
import com.openauto.dash.R
import com.openauto.dash.formatTrackTime
import kotlinx.coroutines.delay

private val MineMediaRed = Color(0xFFD52B1E)

@Composable
internal fun rememberMineMediaPosition(mediaState: MediaState, controller: CarMediaController): Long {
    var positionMs by remember { mutableLongStateOf(0L) }
    val active = LocalPageActive.current
    LaunchedEffect(mediaState.isPlaying, mediaState.title, mediaState.durationMs, active) {
        positionMs = controller.positionMs()
        if (!active || !mediaState.isPlaying || mediaState.durationMs <= 0L) return@LaunchedEffect
        while (true) {
            delay(500)
            positionMs = controller.positionMs()
        }
    }
    return positionMs
}

@Composable
internal fun MineMediaCard(
    mediaState: MediaState,
    controller: CarMediaController,
    hasAccess: Boolean,
    context: Context,
    modifier: Modifier = Modifier
) {
    val positionMs = rememberMineMediaPosition(mediaState, controller)
    val hasProgress = hasAccess && mediaState.hasMedia && mediaState.durationMs > 0L
    val progress = mineMediaProgressFraction(positionMs, mediaState.durationMs)
    val animatedProgress by animateFloatAsState(
        targetValue = if (hasProgress) progress else 0f,
        animationSpec = tween(durationMillis = 450, easing = LinearEasing),
        label = "mine-media-progress"
    )
    val artwork = remember(mediaState.artwork) { mediaState.artwork?.asImageBitmap() }
    val source = remember(context, mediaState.sourcePackage) {
        resolveMineMediaSource(context, mediaState.sourcePackage).uppercase()
    }
    val title = when {
        mediaState.title.isNotBlank() -> mediaState.title
        hasAccess -> stringResource(R.string.info_nothing_playing)
        else -> stringResource(R.string.info_media_access_needed)
    }
    val artist = when {
        mediaState.station.isNotBlank() -> com.openauto.dash.artistBesideStation(mediaState)
        mediaState.artist.isNotBlank() -> mediaState.artist
        hasAccess -> "\u2014"
        else -> stringResource(R.string.info_media_tap_to_enable)
    }
    val shownPosition = positionMs.coerceIn(0L, mediaState.durationMs.coerceAtLeast(0L))
    val openPlayer: () -> Unit = {
        if (hasAccess) controller.openPlayer()
        else CarMediaController.openNotificationAccessSettings(context)
    }

    Card(modifier = modifier) {
        BoxWithConstraints(Modifier.fillMaxSize().padding(12.dp)) {
            val wide = maxWidth > maxHeight * 1.2f
            val compact = if (wide) maxHeight < 210.dp else maxHeight < 250.dp
            val artSize = if (wide) {
                minOf(maxHeight * 0.66f, maxWidth * 0.30f, 160.dp)
            } else {
                minOf(maxWidth * 0.66f, maxHeight * 0.42f, 180.dp)
            }

            if (wide) {
                Column(Modifier.fillMaxSize()) {
                    MineMediaHeader(source)
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MineMediaArtwork(artwork, animatedProgress, hasProgress, artSize, openPlayer)
                        Spacer(Modifier.width(if (compact) 8.dp else 14.dp))
                        Column(
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            verticalArrangement = Arrangement.SpaceEvenly,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            MineMediaDetails(
                                title = title,
                                artist = artist,
                                positionMs = shownPosition,
                                durationMs = mediaState.durationMs,
                                onClick = openPlayer,
                                modifier = Modifier.fillMaxWidth()
                            )
                            MineMediaControls(
                                mediaState = mediaState,
                                controller = controller,
                                hasAccess = hasAccess,
                                context = context,
                                compact = compact
                            )
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    MineMediaHeader(source)
                    Spacer(Modifier.weight(1f))
                    MineMediaArtwork(artwork, animatedProgress, hasProgress, artSize, openPlayer)
                    Spacer(Modifier.weight(1f))
                    MineMediaDetails(
                        title = title,
                        artist = artist,
                        positionMs = shownPosition,
                        durationMs = mediaState.durationMs,
                        onClick = openPlayer,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(if (compact) 4.dp else 8.dp))
                    MineMediaControls(
                        mediaState = mediaState,
                        controller = controller,
                        hasAccess = hasAccess,
                        context = context,
                        compact = compact
                    )
                }
            }
        }
    }
}

internal fun mineMediaProgressFraction(positionMs: Long, durationMs: Long): Float =
    if (durationMs <= 0L) 0f else positionMs.coerceIn(0L, durationMs).toFloat() / durationMs.toFloat()

internal fun mineMediaSourceLabel(packageName: String, applicationLabel: String?): String =
    when {
        packageName == HeadUnitMedia.PHONE || packageName == HeadUnitMedia.BT_PACKAGE -> "Bluetooth"
        applicationLabel?.isNotBlank() == true -> applicationLabel
        else -> packageName.substringAfterLast('.')
    }

private fun resolveMineMediaSource(context: Context, packageName: String): String {
    if (packageName.isBlank()) return ""
    if (packageName == HeadUnitMedia.PHONE || packageName == HeadUnitMedia.BT_PACKAGE) {
        return mineMediaSourceLabel(packageName, null)
    }
    val label = try {
        val info = context.packageManager.getApplicationInfo(packageName, 0)
        context.packageManager.getApplicationLabel(info).toString()
    } catch (_: PackageManager.NameNotFoundException) {
        null
    }
    return mineMediaSourceLabel(packageName, label)
}

@Composable
private fun MineMediaHeader(source: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(R.string.apps_kind_audio).uppercase(),
            color = DashColors.Muted,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.5.sp,
            maxLines = 1
        )
        if (source.isNotBlank()) {
            Text(
                text = source,
                color = MineMediaRed,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.4.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MineMediaArtwork(
    artwork: androidx.compose.ui.graphics.ImageBitmap?,
    progress: Float,
    hasProgress: Boolean,
    diameter: Dp,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(diameter)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier.fillMaxSize().padding(diameter * 0.1f).clip(CircleShape)
                .background(if (artwork == null) MineMediaRed else DashColors.CardHi),
            contentAlignment = Alignment.Center
        ) {
            Crossfade(targetState = artwork, animationSpec = tween(180), label = "mine-media-artwork") { image ->
                if (image != null) {
                    Image(
                        bitmap = image,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().clip(CircleShape)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.MusicNote,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(diameter * 0.34f)
                    )
                }
            }
        }
        Canvas(
            Modifier.fillMaxSize().semantics {
                if (hasProgress) progressBarRangeInfo = ProgressBarRangeInfo(progress, 0f..1f)
            }
        ) {
            val stroke = 3.dp.toPx()
            val radius = size.minDimension / 2f - stroke / 2f
            val arcSize = androidx.compose.ui.geometry.Size(radius * 2f, radius * 2f)
            val arcTopLeft = androidx.compose.ui.geometry.Offset(size.width / 2f - radius, size.height / 2f - radius)
            drawArc(
                color = DashColors.CardHi,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = stroke)
            )
            if (hasProgress) {
                val sweep = progress.coerceIn(0f, 1f) * 360f
                drawArc(
                    color = MineMediaRed,
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
                val angle = Math.toRadians((-90f + sweep).toDouble())
                drawCircle(
                    color = MineMediaRed,
                    radius = stroke * 1.25f,
                    center = androidx.compose.ui.geometry.Offset(
                        x = size.width / 2f + radius * kotlin.math.cos(angle).toFloat(),
                        y = size.height / 2f + radius * kotlin.math.sin(angle).toFloat()
                    )
                )
            }
        }
    }
}

@Composable
private fun MineMediaDetails(
    title: String,
    artist: String,
    positionMs: Long,
    durationMs: Long,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(vertical = 2.dp).clip(MaterialTheme.shapes.small)
            .clickable(role = Role.Button, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = title,
            color = DashColors.TextPrimary,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = artist,
            color = DashColors.TextSecondary,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (durationMs > 0L) {
            Text(
                text = "${formatTrackTime(positionMs)}  /  ${formatTrackTime(durationMs)}",
                color = DashColors.Muted,
                style = MaterialTheme.typography.labelSmall
            )
        }
    }
}

@Composable
private fun MineMediaControls(
    mediaState: MediaState,
    controller: CarMediaController,
    hasAccess: Boolean,
    context: Context,
    compact: Boolean
) {
    if (!hasAccess) {
        Button(
            onClick = { CarMediaController.openNotificationAccessSettings(context) },
            colors = ButtonDefaults.buttonColors(
                containerColor = MineMediaRed,
                contentColor = Color.White
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(stringResource(R.string.info_media_grant_access))
        }
        return
    }

    val buttonSize = if (compact) 48.dp else 56.dp
    val playSize = if (compact) 56.dp else 64.dp
    val gap = if (compact) 4.dp else 12.dp
    Row(
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = controller::previous,
            modifier = Modifier.size(buttonSize),
            colors = IconButtonDefaults.iconButtonColors(
                containerColor = DashColors.CardHi,
                contentColor = DashColors.TextPrimary
            )
        ) {
            Icon(Icons.Filled.SkipPrevious, stringResource(R.string.info_media_previous))
        }
        Spacer(Modifier.width(gap))
        FilledIconButton(
            onClick = controller::playPause,
            modifier = Modifier.size(playSize),
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = MineMediaRed,
                contentColor = Color.White
            )
        ) {
            Crossfade(targetState = mediaState.isPlaying, animationSpec = tween(180), label = "mine-media-play-pause") { playing ->
                Icon(
                    imageVector = if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = stringResource(R.string.info_media_play_pause),
                    modifier = Modifier.size(32.dp)
                )
            }
        }
        Spacer(Modifier.width(gap))
        IconButton(
            onClick = controller::next,
            modifier = Modifier.size(buttonSize),
            colors = IconButtonDefaults.iconButtonColors(
                containerColor = DashColors.CardHi,
                contentColor = DashColors.TextPrimary
            )
        ) {
            Icon(Icons.Filled.SkipNext, stringResource(R.string.info_media_next))
        }
    }
}
