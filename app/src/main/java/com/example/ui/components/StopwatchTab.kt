package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.unit.Dp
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
    val orderedLaps = remember(state.laps) { state.laps.asReversed() }
    val minLapMs = if (state.laps.size >= 2) state.laps.minOf { it.lapDurationMs } else null
    val maxLapMs = if (state.laps.size >= 2) state.laps.maxOf { it.lapDurationMs } else null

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
                    .widthIn(max = 900.dp)
                    .padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = s.stopwatchTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    GoogleClockFixedReadout(
                        state = state,
                        maxAvailableWidth = boxMaxWidth / 2f,
                        onTapReadout = onToggleRun,
                    )
                    Box(
                        modifier = Modifier
                            .height(104.dp)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        androidx.compose.animation.AnimatedVisibility(
                            visible = hasLaps,
                            enter = fadeIn(tween(180)),
                            exit = fadeOut(tween(150)),
                        ) {
                            GoogleClockHorizontalLapCards(
                                laps = orderedLaps,
                                minLapMs = minLapMs,
                                maxLapMs = maxLapMs,
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(0.95f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.Center,
                ) {
                    GoogleClockStackedControls(
                        state = state,
                        onToggleRun = onToggleRun,
                        onLap = onLap,
                        onReset = onReset,
                        compact = true,
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 460.dp)
                    .padding(vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = s.stopwatchTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                )

                Spacer(modifier = Modifier.weight(0.45f))

                // Stationary time readout — position never shifts when laps are added or cleared
                GoogleClockFixedReadout(
                    state = state,
                    maxAvailableWidth = boxMaxWidth,
                    onTapReadout = onToggleRun,
                )

                Spacer(modifier = Modifier.height(18.dp))

                // Fixed middle slot between readout and stacked controls for horizontal lap cards
                Box(
                    modifier = Modifier
                        .height(108.dp)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    androidx.compose.animation.AnimatedVisibility(
                        visible = hasLaps,
                        enter = fadeIn(tween(180)),
                        exit = fadeOut(tween(150)),
                    ) {
                        GoogleClockHorizontalLapCards(
                            laps = orderedLaps,
                            minLapMs = minLapMs,
                            maxLapMs = maxLapMs,
                        )
                    }
                }

                Spacer(modifier = Modifier.weight(0.55f))

                GoogleClockStackedControls(
                    state = state,
                    onToggleRun = onToggleRun,
                    onLap = onLap,
                    onReset = onReset,
                    compact = boxMaxHeight < 660.dp,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun GoogleClockFixedReadout(
    state: StopwatchUiState,
    maxAvailableWidth: Dp,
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
        maxAvailableWidth < 360.dp && hasHours -> 40.sp
        maxAvailableWidth < 360.dp -> 54.sp
        hasHours -> 50.sp
        else -> 68.sp
    }
    val centisFontSize = when {
        maxAvailableWidth < 360.dp -> 30.sp
        hasHours -> 30.sp
        else -> 40.sp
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
                    fontWeight = FontWeight.SemiBold,
                    fontSize = centisFontSize,
                    color = ClockWhite.copy(alpha = 0.75f),
                ),
            ) {
                append(".$centis")
            }
        }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .clip(RoundedCornerShape(24.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = ClockWhite),
                role = Role.Button,
                onClickLabel = if (state.isRunning) s.stopwatchPause else s.stopwatchStart,
                onClick = onTapReadout,
            )
            .padding(horizontal = 16.dp, vertical = 10.dp),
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
    }
}

@Composable
private fun GoogleClockHorizontalLapCards(
    laps: List<LapRecord>,
    minLapMs: Long?,
    maxLapMs: Long?,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()

    LaunchedEffect(laps.size) {
        if (laps.isNotEmpty()) {
            listState.animateScrollToItem(laps.lastIndex)
        }
    }

    LazyRow(
        state = listState,
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items(laps, key = { it.lapNumber }) { lap ->
            val isFastest = minLapMs != null && lap.lapDurationMs == minLapMs
            val isSlowest = maxLapMs != null && lap.lapDurationMs == maxLapMs && minLapMs != maxLapMs

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    width = if (isFastest || isSlowest) 1.dp else 0.8.dp,
                    color = when {
                        isFastest -> FastestGreen.copy(alpha = 0.65f)
                        isSlowest -> SlowestCoral.copy(alpha = 0.65f)
                        else -> OutlineSubtle.copy(alpha = 0.7f)
                    },
                ),
                modifier = Modifier
                    .width(106.dp)
                    .height(98.dp)
                    .testTag("stopwatch_lap_card_${lap.lapNumber}"),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = String.format(Locale.US, "%02d", lap.lapNumber),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Medium,
                        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                        color = when {
                            isFastest -> FastestGreen
                            isSlowest -> SlowestCoral
                            else -> TextSecondary
                        },
                    )
                    Text(
                        text = formatStopwatchTime(lap.lapDurationMs),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontSize = 15.sp,
                            fontFeatureSettings = "tnum",
                        ),
                        maxLines = 1,
                        softWrap = false,
                        color = when {
                            isFastest -> FastestGreen
                            isSlowest -> SlowestCoral
                            else -> ClockWhite
                        },
                    )
                    Text(
                        text = formatStopwatchTime(lap.totalElapsedMs),
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 12.sp,
                            fontFeatureSettings = "tnum",
                        ),
                        maxLines = 1,
                        softWrap = false,
                        color = TextSecondary,
                    )
                }
            }
        }
    }
}

@Composable
private fun GoogleClockStackedControls(
    state: StopwatchUiState,
    onToggleRun: () -> Unit,
    onLap: () -> Unit,
    onReset: () -> Unit,
    compact: Boolean,
    modifier: Modifier = Modifier,
) {
    val s = LocalAppStrings.current
    val hasElapsed = state.elapsedMs > 0L

    val primaryBg by animateColorAsState(
        targetValue = if (state.isRunning) SlowestCoral else ClockWhite,
        animationSpec = tween(200),
        label = "primaryBg",
    )
    val primaryFg by animateColorAsState(
        targetValue = if (state.isRunning) ClockWhite else ClockBlack,
        animationSpec = tween(200),
        label = "primaryFg",
    )
    val primaryCorner by animateDpAsState(
        targetValue = if (state.isRunning) 26.dp else 44.dp,
        animationSpec = tween(200),
        label = "primaryCorner",
    )

    val primaryHeight = if (compact) 68.dp else 78.dp
    val secondaryHeight = if (compact) 54.dp else 60.dp

    Column(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 360.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Button(
            onClick = onToggleRun,
            shape = RoundedCornerShape(primaryCorner),
            colors = ButtonDefaults.buttonColors(
                containerColor = primaryBg,
                contentColor = primaryFg,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(primaryHeight)
                .testTag("stopwatch_start_pause_button"),
        ) {
            Text(
                text = if (state.isRunning) s.stopwatchPause else s.stopwatchStart,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                fontSize = 18.sp,
            )
        }

        // Reserve fixed space for Reset & Lap pills so the readout never shifts on Start
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(secondaryHeight * 2 + 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            AnimatedVisibility(
                visible = hasElapsed,
                enter = fadeIn(tween(180)),
                exit = fadeOut(tween(150)),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        onClick = onReset,
                        shape = CircleShape,
                        color = SurfaceBlackVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(secondaryHeight)
                            .testTag("stopwatch_reset_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = s.stopwatchReset,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Medium,
                                color = ClockWhite,
                            )
                        }
                    }

                    Surface(
                        onClick = onLap,
                        enabled = state.isRunning,
                        shape = CircleShape,
                        color = SurfaceBlackVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(secondaryHeight)
                            .alpha(if (state.isRunning) 1f else 0.42f)
                            .testTag("stopwatch_lap_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = s.stopwatchLap,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Medium,
                                color = ClockWhite,
                            )
                        }
                    }
                }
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
