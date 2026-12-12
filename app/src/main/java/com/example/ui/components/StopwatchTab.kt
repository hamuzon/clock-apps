package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.LapRecord
import com.example.ui.LocalAppStrings
import com.example.ui.StopwatchUiState
import com.example.ui.theme.ClockBlack
import com.example.ui.theme.ClockWhite
import com.example.ui.theme.FastestGreen
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.SlowestCoral
import com.example.ui.theme.SurfaceBlackVariant
import com.example.ui.theme.TextSecondary
import java.util.Locale

@Composable
fun StopwatchTab(
    state: StopwatchUiState,
    onToggleRun: () -> Unit,
    onLap: () -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val s = LocalAppStrings.current
    val hasLaps = state.laps.isNotEmpty()
    val minLapMs = if (state.laps.size >= 2) state.laps.minOf { it.lapDurationMs } else null
    val maxLapMs = if (state.laps.size >= 2) state.laps.maxOf { it.lapDurationMs } else null
    val lastLap = state.laps.firstOrNull()
    val currentLapMs = (state.elapsedMs - (lastLap?.totalElapsedMs ?: 0L)).coerceAtLeast(0L)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center,
    ) {
        val boxMaxWidth = maxWidth
        val boxMaxHeight = maxHeight
        val isWideLandscape = boxMaxWidth >= 560.dp && boxMaxWidth > boxMaxHeight

        if (isWideLandscape) {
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
                    Text(
                        text = s.stopwatchTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    GoogleClockDigitalReadout(
                        state = state,
                        currentLapMs = currentLapMs,
                        compact = hasLaps,
                        maxAvailableWidth = boxMaxWidth / 2f,
                        onTapReadout = onToggleRun,
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    GoogleClockStopwatchControls(
                        state = state,
                        onToggleRun = onToggleRun,
                        onLap = onLap,
                        onReset = onReset,
                    )
                }

                if (hasLaps) {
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
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 540.dp)
                    .padding(vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = s.stopwatchTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )

                if (!hasLaps) {
                    Spacer(modifier = Modifier.weight(1f))
                } else {
                    Spacer(modifier = Modifier.height(18.dp))
                }

                GoogleClockDigitalReadout(
                    state = state,
                    currentLapMs = currentLapMs,
                    compact = hasLaps,
                    maxAvailableWidth = boxMaxWidth,
                    onTapReadout = onToggleRun,
                )

                if (hasLaps) {
                    Spacer(modifier = Modifier.height(18.dp))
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
                    modifier = Modifier.padding(bottom = 10.dp),
                )
            }
        }
    }
}

@Composable
private fun GoogleClockDigitalReadout(
    state: StopwatchUiState,
    currentLapMs: Long,
    compact: Boolean,
    maxAvailableWidth: androidx.compose.ui.unit.Dp,
    onTapReadout: () -> Unit,
) {
    val s = LocalAppStrings.current
    val isPausedWithTime = !state.isRunning && state.elapsedMs > 0L
    val pulseAlpha = if (isPausedWithTime) {
        val transition = rememberInfiniteTransition(label = "pausedPulse")
        val alpha by transition.animateFloat(
            initialValue = 1f,
            targetValue = 0.28f,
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

    val mainTime = formatMainStopwatch(state.elapsedMs)
    val centis = formatCentisDigits(state.elapsedMs)
    val hasHours = mainTime.length > 5
    val mainFontSize = when {
        compact && hasHours -> 38.sp
        compact -> 54.sp
        maxAvailableWidth < 360.dp && hasHours -> 42.sp
        maxAvailableWidth < 360.dp -> 56.sp
        hasHours -> 52.sp
        else -> 72.sp
    }
    val centisFontSize = when {
        compact -> 28.sp
        maxAvailableWidth < 360.dp -> 28.sp
        else -> 36.sp
    }

    val interactionSource = remember { MutableInteractionSource() }
    val readoutAnnotated = remember(mainTime, centis, mainFontSize, centisFontSize) {
        buildAnnotatedString {
            withStyle(
                SpanStyle(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = mainFontSize,
                    color = ClockWhite,
                ),
            ) {
                append(mainTime)
            }
            withStyle(
                SpanStyle(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = centisFontSize,
                    color = ClockWhite.copy(alpha = 0.72f),
                ),
            ) {
                append(".$centis")
            }
        }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(24.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = ClockWhite),
                role = Role.Button,
                onClickLabel = if (state.isRunning) s.stopwatchPause else s.stopwatchStart,
                onClick = onTapReadout,
            )
            .padding(horizontal = 18.dp, vertical = 12.dp),
    ) {
        Text(
            text = readoutAnnotated,
            maxLines = 1,
            softWrap = false,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.displayLarge.copy(
                fontFeatureSettings = "tnum",
                platformStyle = PlatformTextStyle(includeFontPadding = false),
            ),
            modifier = Modifier
                .alpha(pulseAlpha)
                .testTag("stopwatch_readout"),
        )
        if (state.laps.isNotEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = formatStopwatchTime(currentLapMs),
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 16.sp,
                color = TextSecondary,
                maxLines = 1,
                softWrap = false,
                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
            )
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
    val s = LocalAppStrings.current
    val hasElapsed = state.elapsedMs > 0L
    val centerCorner by animateDpAsState(
        targetValue = if (state.isRunning) 24.dp else 48.dp,
        animationSpec = tween(durationMillis = 200),
        label = "playPauseCorner",
    )

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.width(62.dp),
            contentAlignment = Alignment.Center,
        ) {
            androidx.compose.animation.AnimatedVisibility(
                visible = hasElapsed,
                enter = fadeIn(tween(180)) + scaleIn(tween(180), initialScale = 0.8f),
                exit = fadeOut(tween(150)) + scaleOut(tween(150), targetScale = 0.8f),
            ) {
                Surface(
                    onClick = onReset,
                    shape = CircleShape,
                    color = SurfaceBlackVariant,
                    modifier = Modifier
                        .size(58.dp)
                        .testTag("stopwatch_reset_button"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        GoogleSymbolIcon(
                            symbol = GoogleSymbols.RestartAlt,
                            contentDescription = s.stopwatchReset,
                            tint = ClockWhite,
                            size = 24.dp,
                        )
                    }
                }
            }
        }

        Button(
            onClick = onToggleRun,
            shape = RoundedCornerShape(centerCorner),
            contentPadding = PaddingValues(0.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = ClockWhite,
                contentColor = ClockBlack,
            ),
            modifier = Modifier
                .size(width = 104.dp, height = 72.dp)
                .testTag("stopwatch_start_pause_button"),
        ) {
            GoogleSymbolIcon(
                symbol = if (state.isRunning) GoogleSymbols.Pause else GoogleSymbols.PlayArrow,
                contentDescription = if (state.isRunning) s.stopwatchPause else s.stopwatchStart,
                tint = ClockBlack,
                size = 34.dp,
            )
        }

        Box(
            modifier = Modifier.width(62.dp),
            contentAlignment = Alignment.Center,
        ) {
            androidx.compose.animation.AnimatedVisibility(
                visible = hasElapsed,
                enter = fadeIn(tween(180)) + scaleIn(tween(180), initialScale = 0.8f),
                exit = fadeOut(tween(150)) + scaleOut(tween(150), targetScale = 0.8f),
            ) {
                Surface(
                    onClick = onLap,
                    enabled = state.isRunning,
                    shape = CircleShape,
                    color = SurfaceBlackVariant,
                    modifier = Modifier
                        .size(58.dp)
                        .alpha(if (state.isRunning) 1f else 0.36f)
                        .testTag("stopwatch_lap_button"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        GoogleSymbolIcon(
                            symbol = GoogleSymbols.Flag,
                            contentDescription = s.stopwatchLap,
                            tint = ClockWhite,
                            size = 22.dp,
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
    val s = LocalAppStrings.current
    Column(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = s.stopwatchLapColNum,
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary,
                modifier = Modifier.weight(0.75f),
            )
            Text(
                text = s.stopwatchLapColSplit,
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1.125f),
            )
            Text(
                text = s.stopwatchLapColTotal,
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(1.125f),
            )
        }
        HorizontalDivider(color = OutlineSubtle.copy(alpha = 0.6f), thickness = 0.5.dp)

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(vertical = 2.dp),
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
                        text = String.format(Locale.US, "# %d", lap.lapNumber),
                        fontFamily = JetBrainsMonoFontFamily,
                        color = when {
                            isFastest -> FastestGreen
                            isSlowest -> SlowestCoral
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        style = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = "tnum"),
                        modifier = Modifier.weight(0.75f),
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
                        modifier = Modifier.weight(1.125f),
                    )

                    Text(
                        text = formatStopwatchTime(lap.totalElapsedMs),
                        fontFamily = JetBrainsMonoFontFamily,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = "tnum"),
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(1.125f),
                    )
                }
                HorizontalDivider(color = OutlineSubtle.copy(alpha = 0.35f), thickness = 0.5.dp)
            }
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
    return String.format(Locale.US, "%02d", centis)
}

private fun formatStopwatchTime(elapsedMs: Long): String {
    val centis = ((elapsedMs / 10L) % 100L).coerceAtLeast(0L).toInt()
    return "${formatMainStopwatch(elapsedMs)}.${String.format(Locale.US, "%02d", centis)}"
}
