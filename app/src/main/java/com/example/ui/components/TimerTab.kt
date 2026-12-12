package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.WorldCityCatalog
import com.example.ui.TimerPhase
import com.example.ui.TimerUiState
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SlowestCoral
import java.util.Locale
import java.util.TimeZone

@Composable
fun TimerTab(
    state: TimerUiState,
    onSelectPreset: (Long) -> Unit,
    onAppendDigits: (String) -> Unit,
    onBackspace: () -> Unit,
    onClearInput: () -> Unit,
    onStartOrResume: () -> Unit,
    onPause: () -> Unit,
    onReset: () -> Unit,
    onAddOneMinute: () -> Unit,
    onStopAlert: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        val isWideLandscape = maxWidth >= 560.dp && maxWidth > maxHeight
        val minContentHeight = maxHeight

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .heightIn(min = minContentHeight)
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            if (state.phase == TimerPhase.IDLE) {
                if (isWideLandscape) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 860.dp),
                        horizontalArrangement = Arrangement.spacedBy(28.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            TimerReadout(state = state)
                            Spacer(modifier = Modifier.height(10.dp))
                            TimerPresetRow(state = state, onSelectPreset = onSelectPreset)
                            Spacer(modifier = Modifier.height(16.dp))
                            TimerIdleActionRow(
                                hasDigits = state.rawDigits.isNotEmpty(),
                                canStart = state.totalDurationMs > 0L,
                                onClearInput = onClearInput,
                                onStart = onStartOrResume,
                            )
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            TimerNumpadGrid(
                                keySize = 62.dp,
                                onAppendDigits = onAppendDigits,
                                onBackspace = onBackspace,
                            )
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 460.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = "タイマー",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        TimerReadout(state = state)
                        TimerPresetRow(state = state, onSelectPreset = onSelectPreset)
                        Spacer(modifier = Modifier.height(12.dp))
                        TimerNumpadGrid(
                            keySize = 72.dp,
                            onAppendDigits = onAppendDigits,
                            onBackspace = onBackspace,
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        TimerIdleActionRow(
                            hasDigits = state.rawDigits.isNotEmpty(),
                            canStart = state.totalDurationMs > 0L,
                            onClearInput = onClearInput,
                            onStart = onStartOrResume,
                        )
                    }
                }
            } else {
                TimerActiveRingView(
                    state = state,
                    isWideLandscape = isWideLandscape,
                    onStartOrResume = onStartOrResume,
                    onPause = onPause,
                    onReset = onReset,
                    onAddOneMinute = onAddOneMinute,
                    onStopAlert = onStopAlert,
                )
            }
        }
    }
}

@Composable
private fun TimerReadout(state: TimerUiState) {
    val six = state.paddedSixDigits
    val hh = six.substring(0, 2)
    val mm = six.substring(2, 4)
    val ss = six.substring(4, 6)
    val activeCount = state.rawDigits.length

    val primaryColor = MaterialTheme.colorScheme.primary
    val mutedColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)

    val readout = buildAnnotatedString {
        withStyle(SpanStyle(color = if (activeCount >= 5) primaryColor else mutedColor)) {
            append(hh)
        }
        withStyle(SpanStyle(color = if (activeCount >= 5) primaryColor else mutedColor, fontSize = 22.sp)) {
            append("h ")
        }
        withStyle(SpanStyle(color = if (activeCount >= 3) primaryColor else mutedColor)) {
            append(mm)
        }
        withStyle(SpanStyle(color = if (activeCount >= 3) primaryColor else mutedColor, fontSize = 22.sp)) {
            append("m ")
        }
        withStyle(SpanStyle(color = if (activeCount >= 1) primaryColor else mutedColor)) {
            append(ss)
        }
        withStyle(SpanStyle(color = if (activeCount >= 1) primaryColor else mutedColor, fontSize = 22.sp)) {
            append("s")
        }
    }

    Text(
        text = readout,
        fontFamily = JetBrainsMonoFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 44.sp,
        textAlign = TextAlign.Center,
        style = MaterialTheme.typography.displayMedium.copy(fontFeatureSettings = "tnum"),
        modifier = Modifier
            .padding(vertical = 8.dp)
            .testTag("timer_numpad_readout"),
    )
}

@Composable
private fun TimerPresetRow(
    state: TimerUiState,
    onSelectPreset: (Long) -> Unit,
) {
    val presets = listOf(
        60_000L to "1分",
        3 * 60_000L to "3分",
        5 * 60_000L to "5分",
        10 * 60_000L to "10分",
        15 * 60_000L to "15分",
        25 * 60_000L to "25分",
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 460.dp)
            .horizontalScroll(rememberScrollState())
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
    ) {
        presets.forEach { (ms, label) ->
            FilterChip(
                selected = state.totalDurationMs == ms,
                onClick = { onSelectPreset(ms) },
                label = { Text(label) },
                modifier = Modifier.testTag("timer_preset_$ms"),
            )
        }
    }
}

@Composable
private fun TimerNumpadGrid(
    keySize: Dp,
    onAppendDigits: (String) -> Unit,
    onBackspace: () -> Unit,
) {
    Column(
        modifier = Modifier.widthIn(max = 310.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val rows = listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9"),
        )
        rows.forEach { rowDigits ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                rowDigits.forEach { digit ->
                    NumpadKeyButton(
                        label = digit,
                        keySize = keySize,
                        onClick = { onAppendDigits(digit) },
                        testTag = "timer_key_$digit",
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            NumpadKeyButton(
                label = "00",
                keySize = keySize,
                onClick = { onAppendDigits("00") },
                testTag = "timer_key_00",
            )
            NumpadKeyButton(
                label = "0",
                keySize = keySize,
                onClick = { onAppendDigits("0") },
                testTag = "timer_key_0",
            )
            Surface(
                onClick = onBackspace,
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .size(keySize)
                    .testTag("timer_key_backspace"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Backspace,
                        contentDescription = "1文字削除",
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

@Composable
private fun TimerIdleActionRow(
    hasDigits: Boolean,
    canStart: Boolean,
    onClearInput: () -> Unit,
    onStart: () -> Unit,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (hasDigits) {
            FilledTonalButton(
                onClick = onClearInput,
                shape = CircleShape,
                modifier = Modifier
                    .height(56.dp)
                    .testTag("timer_clear_button"),
            ) {
                Text("クリア")
            }
        }

        Button(
            onClick = onStart,
            enabled = canStart,
            shape = CircleShape,
            modifier = Modifier
                .height(60.dp)
                .widthIn(min = 128.dp)
                .testTag("timer_primary_button"),
        ) {
            Icon(Icons.Default.PlayArrow, contentDescription = "スタート", modifier = Modifier.size(26.dp))
            Text("スタート", modifier = Modifier.padding(start = 6.dp))
        }
    }
}

@Composable
private fun NumpadKeyButton(
    label: String,
    keySize: Dp,
    onClick: () -> Unit,
    testTag: String,
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .size(keySize)
            .testTag(testTag),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 24.sp,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun TimerActiveRingView(
    state: TimerUiState,
    isWideLandscape: Boolean,
    onStartOrResume: () -> Unit,
    onPause: () -> Unit,
    onReset: () -> Unit,
    onAddOneMinute: () -> Unit,
    onStopAlert: () -> Unit,
) {
    val animatedProgress by animateFloatAsState(
        targetValue = state.progress,
        animationSpec = tween(durationMillis = 120),
        label = "timerProgress",
    )
    val ringColor by animateColorAsState(
        targetValue = when (state.phase) {
            TimerPhase.FINISHED -> SlowestCoral
            TimerPhase.PAUSED -> MaterialTheme.colorScheme.onSurfaceVariant
            else -> MaterialTheme.colorScheme.primary
        },
        label = "timerRingColor",
    )

    val totalSeconds = ((state.remainingMs + 999L) / 1000L).coerceAtLeast(0L)
    val hrs = (totalSeconds / 3600L).toInt()
    val mins = ((totalSeconds % 3600L) / 60L).toInt()
    val secs = (totalSeconds % 60L).toInt()
    val timeString = if (hrs > 0) {
        String.format(Locale.US, "%02d:%02d:%02d", hrs, mins, secs)
    } else {
        String.format(Locale.US, "%02d:%02d", mins, secs)
    }
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    val ringBlock: @Composable (Dp) -> Unit = { ringSize ->
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(ringSize)
                .padding(8.dp),
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeWidth = 10.dp.toPx()
                val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)

                drawArc(
                    color = trackColor,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                )

                drawArc(
                    color = ringColor,
                    startAngle = -90f,
                    sweepAngle = 360f * animatedProgress,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = timeString,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (hrs > 0) 36.sp else 46.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.displayMedium.copy(fontFeatureSettings = "tnum"),
                    modifier = Modifier.testTag("timer_readout"),
                )
                state.expectedEndEpochMs?.let { endEpoch ->
                    val endFormatted = WorldCityCatalog.formatTime(
                        epochMillis = endEpoch,
                        tz = TimeZone.getDefault(),
                        showSeconds = false,
                    )
                    Text(
                        text = "終了予定 $endFormatted",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
            }
        }
    }

    val controlsBlock: @Composable () -> Unit = {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (state.phase == TimerPhase.FINISHED) {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = SlowestCoral.copy(alpha = 0.18f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 420.dp)
                        .padding(bottom = 16.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.NotificationsActive,
                                contentDescription = null,
                                tint = SlowestCoral,
                            )
                            Text(
                                text = "タイマー終了！",
                                style = MaterialTheme.typography.titleMedium,
                                color = SlowestCoral,
                            )
                        }
                        Button(
                            onClick = onStopAlert,
                            colors = ButtonDefaults.buttonColors(containerColor = SlowestCoral),
                            modifier = Modifier.testTag("timer_stop_alert_button"),
                        ) {
                            Icon(Icons.Default.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text("停止", modifier = Modifier.padding(start = 4.dp))
                        }
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    onClick = onReset,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .size(58.dp)
                        .testTag("timer_reset_button"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "リセット",
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }

                Button(
                    onClick = {
                        when (state.phase) {
                            TimerPhase.RUNNING -> onPause()
                            TimerPhase.FINISHED -> onStopAlert()
                            else -> onStartOrResume()
                        }
                    },
                    shape = RoundedCornerShape(32.dp),
                    modifier = Modifier
                        .height(64.dp)
                        .widthIn(min = 128.dp)
                        .testTag("timer_primary_button"),
                ) {
                    Icon(
                        imageVector = when (state.phase) {
                            TimerPhase.RUNNING -> Icons.Default.Pause
                            TimerPhase.FINISHED -> Icons.Default.Stop
                            else -> Icons.Default.PlayArrow
                        },
                        contentDescription = null,
                        modifier = Modifier.size(28.dp),
                    )
                    Text(
                        text = when (state.phase) {
                            TimerPhase.RUNNING -> "一時停止"
                            TimerPhase.PAUSED -> "再開"
                            TimerPhase.FINISHED -> "停止"
                            TimerPhase.IDLE -> "スタート"
                        },
                        modifier = Modifier.padding(start = 6.dp),
                    )
                }

                Surface(
                    onClick = onAddOneMinute,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .size(58.dp)
                        .testTag("timer_add_min_button"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "+1分",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }
    }

    if (isWideLandscape) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 780.dp),
            horizontalArrangement = Arrangement.spacedBy(28.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                ringBlock(228.dp)
            }
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                controlsBlock()
            }
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 480.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = "タイマー",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(16.dp))
            ringBlock(270.dp)
            Spacer(modifier = Modifier.height(24.dp))
            controlsBlock()
        }
    }
}
