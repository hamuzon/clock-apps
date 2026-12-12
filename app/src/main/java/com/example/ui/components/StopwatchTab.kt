package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.LapRecord
import com.example.ui.StopwatchUiState
import com.example.ui.theme.ClockBlack
import com.example.ui.theme.ClockWhite
import com.example.ui.theme.FastestGreen
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.SlowestCoral
import com.example.ui.theme.SurfaceBlackVariant
import java.util.Locale

@Composable
fun StopwatchTab(
    state: StopwatchUiState,
    onToggleRun: () -> Unit,
    onLap: () -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hasLaps = state.laps.isNotEmpty()
    val minLapMs = if (state.laps.size >= 2) state.laps.minOf { it.lapDurationMs } else null
    val maxLapMs = if (state.laps.size >= 2) state.laps.maxOf { it.lapDurationMs } else null
    val lastLap = state.laps.firstOrNull()
    val currentLapMs = (state.elapsedMs - (lastLap?.totalElapsedMs ?: 0L)).coerceAtLeast(0L)
    val lapTargetMs = lastLap?.lapDurationMs?.takeIf { it > 0L } ?: 60_000L

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center,
    ) {
        val isWideLandscape = maxWidth >= 560.dp && maxWidth > maxHeight

        if (isWideLandscape && hasLaps) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 880.dp)
                    .padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(28.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    GoogleClockStopwatchDial(
                        state = state,
                        currentLapMs = currentLapMs,
                        lapTargetMs = lapTargetMs,
                        dialSize = 210.dp,
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    GoogleClockStopwatchControls(
                        state = state,
                        onToggleRun = onToggleRun,
                        onLap = onLap,
                        onReset = onReset,
                    )
                }

                GoogleClockLapList(
                    laps = state.laps,
                    minLapMs = minLapMs,
                    maxLapMs = maxLapMs,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .widthIn(max = 420.dp),
                )
            }
        } else {
            val dialSize by animateDpAsState(
                targetValue = when {
                    isWideLandscape -> 220.dp
                    hasLaps -> 212.dp
                    else -> 268.dp
                },
                animationSpec = tween(durationMillis = 240),
                label = "googleClockDialSize",
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 520.dp)
                    .padding(vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = if (hasLaps) Arrangement.Top else Arrangement.Center,
            ) {
                if (!hasLaps) {
                    Spacer(modifier = Modifier.weight(1f))
                } else {
                    Spacer(modifier = Modifier.height(8.dp))
                }

                GoogleClockStopwatchDial(
                    state = state,
                    currentLapMs = currentLapMs,
                    lapTargetMs = lapTargetMs,
                    dialSize = dialSize,
                )

                if (hasLaps) {
                    Spacer(modifier = Modifier.height(16.dp))
                    GoogleClockLapList(
                        laps = state.laps,
                        minLapMs = minLapMs,
                        maxLapMs = maxLapMs,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }

                GoogleClockStopwatchControls(
                    state = state,
                    onToggleRun = onToggleRun,
                    onLap = onLap,
                    onReset = onReset,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun GoogleClockStopwatchDial(
    state: StopwatchUiState,
    currentLapMs: Long,
    lapTargetMs: Long,
    dialSize: Dp,
) {
    val isPausedWithTime = !state.isRunning && state.elapsedMs > 0L
    val pulseAlpha = if (isPausedWithTime) {
        val transition = rememberInfiniteTransition(label = "pausedPulse")
        val alpha by transition.animateFloat(
            initialValue = 1f,
            targetValue = 0.35f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 650),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "pausedTextAlpha",
        )
        alpha
    } else {
        1f
    }

    val ringProgress = when {
        state.elapsedMs <= 0L -> 0f
        state.laps.isNotEmpty() -> (currentLapMs.toFloat() / lapTargetMs.toFloat()).coerceIn(0f, 1f)
        else -> (state.elapsedMs % 60_000L) / 60_000f
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(dialSize),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 5.dp.toPx()
            val ringRadius = (size.minDimension - strokePx) / 2f
            val arcSize = Size(ringRadius * 2f, ringRadius * 2f)
            val topLeft = Offset(
                x = (size.width - arcSize.width) / 2f,
                y = (size.height - arcSize.height) / 2f,
            )

            // Clean continuous Google Clock track
            drawArc(
                color = OutlineSubtle,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )

            // Active progress sweep
            if (state.elapsedMs > 0L) {
                drawArc(
                    color = ClockWhite,
                    startAngle = -90f,
                    sweepAngle = ringProgress * 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round),
                )
            }
        }

        // Google Clock signature stacked readout: main MM:SS + centiseconds underneath
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .alpha(pulseAlpha)
                .testTag("stopwatch_readout"),
        ) {
            Text(
                text = formatMainStopwatch(state.elapsedMs),
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = if (dialSize < 230.dp) 40.sp else 50.sp,
                color = ClockWhite,
                style = MaterialTheme.typography.displayMedium.copy(
                    fontFeatureSettings = "tnum",
                ),
            )
            Text(
                text = formatCentisDigits(state.elapsedMs),
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = if (dialSize < 230.dp) 22.sp else 26.sp,
                color = ClockWhite.copy(alpha = 0.72f),
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFeatureSettings = "tnum",
                ),
            )
            if (state.laps.isNotEmpty()) {
                Text(
                    text = formatStopwatchTime(currentLapMs),
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun GoogleClockStopwatchControls(
    state: StopwatchUiState,
    onToggleRun: () -> Unit,
    onLap: () -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hasElapsed = state.elapsedMs > 0L
    val centerCorner by animateDpAsState(
        targetValue = if (state.isRunning) 24.dp else 44.dp,
        animationSpec = tween(durationMillis = 200),
        label = "playPauseCorner",
    )

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Left circular Reset button (matches Google Clock)
        Box(
            modifier = Modifier.size(60.dp),
            contentAlignment = Alignment.Center,
        ) {
            androidx.compose.animation.AnimatedVisibility(
                visible = hasElapsed,
                enter = fadeIn(tween(150)),
                exit = fadeOut(tween(150)),
            ) {
                Surface(
                    onClick = onReset,
                    shape = CircleShape,
                    color = SurfaceBlackVariant,
                    modifier = Modifier
                        .size(56.dp)
                        .testTag("stopwatch_reset_button"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "リセット",
                            tint = ClockWhite,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.width(20.dp))

        // Center morphing Play/Pause pill (matches Google Clock M3 morph)
        Button(
            onClick = onToggleRun,
            shape = RoundedCornerShape(centerCorner),
            colors = ButtonDefaults.buttonColors(
                containerColor = ClockWhite,
                contentColor = ClockBlack,
            ),
            modifier = Modifier
                .size(width = 96.dp, height = 72.dp)
                .testTag("stopwatch_start_pause_button"),
        ) {
            Icon(
                imageVector = if (state.isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                contentDescription = if (state.isRunning) "一時停止" else "スタート",
                modifier = Modifier.size(32.dp),
            )
        }

        Spacer(modifier = Modifier.width(20.dp))

        // Right circular Lap button (matches Google Clock)
        Box(
            modifier = Modifier.size(60.dp),
            contentAlignment = Alignment.Center,
        ) {
            androidx.compose.animation.AnimatedVisibility(
                visible = hasElapsed,
                enter = fadeIn(tween(150)),
                exit = fadeOut(tween(150)),
            ) {
                Surface(
                    onClick = onLap,
                    shape = CircleShape,
                    color = SurfaceBlackVariant,
                    modifier = Modifier
                        .size(56.dp)
                        .testTag("stopwatch_lap_button"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Flag,
                            contentDescription = "ラップ",
                            tint = ClockWhite,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GoogleClockLapList(
    laps: List<LapRecord>,
    minLapMs: Long?,
    maxLapMs: Long?,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(vertical = 4.dp),
    ) {
        items(laps, key = { it.lapNumber }) { lap ->
            val isFastest = minLapMs != null && lap.lapDurationMs == minLapMs
            val isSlowest = maxLapMs != null && lap.lapDurationMs == maxLapMs && minLapMs != maxLapMs

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = String.format(Locale.US, "#%02d", lap.lapNumber),
                    fontFamily = JetBrainsMonoFontFamily,
                    color = when {
                        isFastest -> FastestGreen
                        isSlowest -> SlowestCoral
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    style = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = "tnum"),
                    modifier = Modifier.weight(0.9f),
                )

                Text(
                    text = formatStopwatchTime(lap.lapDurationMs),
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = if (isFastest || isSlowest) FontWeight.SemiBold else FontWeight.Normal,
                    color = when {
                        isFastest -> FastestGreen
                        isSlowest -> SlowestCoral
                        else -> ClockWhite
                    },
                    style = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = "tnum"),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1.1f),
                )

                Text(
                    text = formatStopwatchTime(lap.totalElapsedMs),
                    fontFamily = JetBrainsMonoFontFamily,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = "tnum"),
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(1f),
                )
            }
            HorizontalDivider(color = OutlineSubtle.copy(alpha = 0.45f), thickness = 0.5.dp)
        }
    }
}

private fun formatMainStopwatch(elapsedMs: Long): String {
    val totalSec = (elapsedMs / 1000L).coerceAtLeast(0L)
    val secs = (totalSec % 60L).toInt()
    val mins = ((totalSec / 60L) % 60L).toInt()
    val hours = (totalSec / 3600L).toInt()
    return if (hours > 0) {
        String.format(Locale.US, "%d:%02d:%02d", hours, mins, secs)
    } else {
        String.format(Locale.US, "%02d:%02d", mins, secs)
    }
}

private fun formatCentisDigits(elapsedMs: Long): String {
    val centis = ((elapsedMs / 10L) % 100L).coerceAtLeast(0L).toInt()
    return String.format(Locale.US, ".%02d", centis)
}

private fun formatStopwatchTime(elapsedMs: Long): String {
    return formatMainStopwatch(elapsedMs) + formatCentisDigits(elapsedMs)
}
