package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.WorldCityCatalog
import com.example.ui.LocalAppStrings
import com.example.ui.MultiTimerUiState
import com.example.ui.TimerItemState
import com.example.ui.TimerPhase
import com.example.ui.theme.ClockBlack
import com.example.ui.theme.ClockWhite
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.SlowestCoral
import com.example.ui.theme.SurfaceBlackVariant
import com.example.ui.theme.TextSecondary
import java.util.Locale
import java.util.TimeZone

@Composable
fun TimerTab(
    state: MultiTimerUiState,
    onSelectPreset: (Long) -> Unit,
    onAppendDigits: (String) -> Unit,
    onBackspace: () -> Unit,
    onClearInput: () -> Unit,
    onCreateAndStartTimer: () -> Unit,
    onOpenAddPad: () -> Unit,
    onCloseAddPad: () -> Unit,
    onPauseTimer: (Int) -> Unit,
    onResumeTimer: (Int) -> Unit,
    onResetTimer: (Int) -> Unit,
    onAddOneMinute: (Int) -> Unit,
    onDeleteTimer: (Int) -> Unit,
    onUpdateTimerLabel: (Int, String) -> Unit,
    onStopAlert: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val s = LocalAppStrings.current
    var editingLabelTarget by remember { mutableStateOf<TimerItemState?>(null) }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        val isWideLandscape = maxWidth >= 560.dp && maxWidth > maxHeight
        val minContentHeight = maxHeight

        if (state.timers.isEmpty() || state.showAddPad) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = minContentHeight)
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                if (state.timers.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 680.dp)
                            .padding(bottom = 8.dp),
                    ) {
                        TextButton(
                            onClick = onCloseAddPad,
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .testTag("timer_cancel_add_button"),
                        ) {
                            GoogleSymbolIcon(
                                symbol = GoogleSymbols.ArrowBack,
                                contentDescription = null,
                                size = 18.dp,
                            )
                            Text(
                                text = s.timerCancelAdd,
                                modifier = Modifier.padding(start = 6.dp),
                            )
                        }
                    }
                }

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
                                canStart = state.pendingDurationMs > 0L,
                                onClearInput = onClearInput,
                                onStart = onCreateAndStartTimer,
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
                            text = s.timerTitle,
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
                            keySize = 70.dp,
                            onAppendDigits = onAppendDigits,
                            onBackspace = onBackspace,
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        TimerIdleActionRow(
                            hasDigits = state.rawDigits.isNotEmpty(),
                            canStart = state.pendingDurationMs > 0L,
                            onClearInput = onClearInput,
                            onStart = onCreateAndStartTimer,
                        )
                    }
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 18.dp),
                contentAlignment = Alignment.TopCenter,
            ) {
                Box(
                    modifier = Modifier
                        .widthIn(max = 880.dp)
                        .fillMaxSize(),
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = s.timerTitle,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 16.dp, bottom = 12.dp),
                        )

                        if (state.timers.size == 1) {
                            val single = state.timers.first()
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .padding(bottom = 84.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                SingleHeroTimerView(
                                    item = single,
                                    isWideLandscape = isWideLandscape,
                                    onPause = { onPauseTimer(single.id) },
                                    onResume = { onResumeTimer(single.id) },
                                    onReset = { onResetTimer(single.id) },
                                    onAddOneMinute = { onAddOneMinute(single.id) },
                                    onDelete = { onDeleteTimer(single.id) },
                                    onEditLabel = { editingLabelTarget = single },
                                    onStopAlert = { onStopAlert(single.id) },
                                )
                            }
                        } else if (isWideLandscape) {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(2),
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(bottom = 96.dp),
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                items(state.timers, key = { it.id }) { timer ->
                                    MultiTimerCard(
                                        item = timer,
                                        onPause = { onPauseTimer(timer.id) },
                                        onResume = { onResumeTimer(timer.id) },
                                        onReset = { onResetTimer(timer.id) },
                                        onAddOneMinute = { onAddOneMinute(timer.id) },
                                        onDelete = { onDeleteTimer(timer.id) },
                                        onEditLabel = { editingLabelTarget = timer },
                                        onStopAlert = { onStopAlert(timer.id) },
                                    )
                                }
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(bottom = 96.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                items(state.timers, key = { it.id }) { timer ->
                                    MultiTimerCard(
                                        item = timer,
                                        onPause = { onPauseTimer(timer.id) },
                                        onResume = { onResumeTimer(timer.id) },
                                        onReset = { onResetTimer(timer.id) },
                                        onAddOneMinute = { onAddOneMinute(timer.id) },
                                        onDelete = { onDeleteTimer(timer.id) },
                                        onEditLabel = { editingLabelTarget = timer },
                                        onStopAlert = { onStopAlert(timer.id) },
                                    )
                                }
                            }
                        }
                    }

                    FloatingActionButton(
                        onClick = onOpenAddPad,
                        shape = CircleShape,
                        containerColor = ClockWhite,
                        contentColor = ClockBlack,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 20.dp)
                            .size(64.dp)
                            .testTag("timer_add_fab"),
                    ) {
                        GoogleSymbolIcon(
                            symbol = GoogleSymbols.Add,
                            contentDescription = s.timerAddAnother,
                            tint = ClockBlack,
                            size = 28.dp,
                        )
                    }
                }
            }
        }
    }

    editingLabelTarget?.let { target ->
        TimerLabelDialog(
            initialLabel = target.label,
            onDismiss = { editingLabelTarget = null },
            onSave = { newLabel ->
                onUpdateTimerLabel(target.id, newLabel)
                editingLabelTarget = null
            },
        )
    }
}

@Composable
private fun TimerReadout(state: MultiTimerUiState) {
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
    state: MultiTimerUiState,
    onSelectPreset: (Long) -> Unit,
) {
    val s = LocalAppStrings.current
    val presets = listOf(1, 3, 5, 10, 15, 25).map { minutes ->
        (minutes * 60_000L) to s.timerPresetLabel(minutes)
    }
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
                selected = state.pendingDurationMs == ms,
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
    val s = LocalAppStrings.current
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
                    GoogleSymbolIcon(
                        symbol = GoogleSymbols.Backspace,
                        contentDescription = s.timerBackspaceDesc,
                        tint = MaterialTheme.colorScheme.onSurface,
                        size = 24.dp,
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
    val s = LocalAppStrings.current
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
                Text(s.timerClear)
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
            GoogleSymbolIcon(
                symbol = GoogleSymbols.PlayArrow,
                contentDescription = s.timerStart,
                size = 26.dp,
            )
            Text(s.timerStart, modifier = Modifier.padding(start = 6.dp))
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
private fun SingleHeroTimerView(
    item: TimerItemState,
    isWideLandscape: Boolean,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onReset: () -> Unit,
    onAddOneMinute: () -> Unit,
    onDelete: () -> Unit,
    onEditLabel: () -> Unit,
    onStopAlert: () -> Unit,
) {
    val s = LocalAppStrings.current
    val animatedProgress by animateFloatAsState(
        targetValue = item.progress,
        animationSpec = tween(durationMillis = 120),
        label = "heroTimerProgress",
    )
    val ringColor by animateColorAsState(
        targetValue = when (item.phase) {
            TimerPhase.FINISHED -> SlowestCoral
            TimerPhase.PAUSED -> TextSecondary
            else -> ClockWhite
        },
        label = "heroTimerRingColor",
    )
    val cornerRadius by animateDpAsState(
        targetValue = if (item.phase == TimerPhase.RUNNING) 24.dp else 44.dp,
        animationSpec = tween(200),
        label = "heroTimerPlayCorner",
    )

    val ringBlock: @Composable (Dp) -> Unit = { ringSize ->
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(ringSize),
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeWidth = 8.dp.toPx()
                val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)

                drawArc(
                    color = OutlineSubtle.copy(alpha = 0.72f),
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

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 16.dp),
            ) {
                Text(
                    text = item.label.ifBlank { s.timerAddLabel },
                    style = MaterialTheme.typography.labelLarge,
                    color = if (item.label.isNotBlank()) ClockWhite.copy(alpha = 0.85f) else TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onEditLabel)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = formatRemainingTime(item.remainingMs),
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = if (item.remainingMs >= 3_600_000L) 34.sp else 46.sp,
                    color = if (item.phase == TimerPhase.FINISHED) SlowestCoral else ClockWhite,
                    style = MaterialTheme.typography.displayMedium.copy(fontFeatureSettings = "tnum"),
                    modifier = Modifier.testTag("timer_readout_${item.id}"),
                )
                item.expectedEndEpochMs?.let { endEpoch ->
                    val endFormatted = WorldCityCatalog.formatTime(
                        epochMillis = endEpoch,
                        tz = TimeZone.getDefault(),
                        showSeconds = false,
                    )
                    Text(
                        text = "${s.timerEndsAtPrefix} $endFormatted",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextSecondary,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
            }
        }
    }

    val controlsBlock: @Composable () -> Unit = {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (item.phase == TimerPhase.FINISHED) {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = SlowestCoral.copy(alpha = 0.18f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 380.dp)
                        .padding(bottom = 14.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            GoogleSymbolIcon(
                                symbol = GoogleSymbols.NotificationsActive,
                                contentDescription = null,
                                tint = SlowestCoral,
                                size = 22.dp,
                            )
                            Text(
                                text = s.timerFinished,
                                style = MaterialTheme.typography.titleMedium,
                                color = SlowestCoral,
                            )
                        }
                        Button(
                            onClick = onStopAlert,
                            colors = ButtonDefaults.buttonColors(containerColor = SlowestCoral),
                        ) {
                            Text(s.timerStop)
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
                    color = SurfaceBlackVariant,
                    modifier = Modifier
                        .size(56.dp)
                        .testTag("timer_reset_${item.id}"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        GoogleSymbolIcon(
                            symbol = GoogleSymbols.RestartAlt,
                            contentDescription = s.timerResetDesc,
                            tint = ClockWhite,
                            size = 24.dp,
                        )
                    }
                }

                Button(
                    onClick = {
                        when (item.phase) {
                            TimerPhase.RUNNING -> onPause()
                            TimerPhase.FINISHED -> onStopAlert()
                            else -> onResume()
                        }
                    },
                    shape = RoundedCornerShape(cornerRadius),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (item.phase == TimerPhase.FINISHED) SlowestCoral else ClockWhite,
                        contentColor = ClockBlack,
                    ),
                    modifier = Modifier
                        .size(width = 96.dp, height = 68.dp)
                        .testTag("timer_toggle_${item.id}"),
                ) {
                    GoogleSymbolIcon(
                        symbol = when (item.phase) {
                            TimerPhase.RUNNING -> GoogleSymbols.Pause
                            TimerPhase.FINISHED -> GoogleSymbols.Stop
                            else -> GoogleSymbols.PlayArrow
                        },
                        contentDescription = when (item.phase) {
                            TimerPhase.RUNNING -> s.timerPause
                            TimerPhase.FINISHED -> s.timerStop
                            else -> s.timerResume
                        },
                        tint = ClockBlack,
                        size = 32.dp,
                    )
                }

                Surface(
                    onClick = onAddOneMinute,
                    shape = CircleShape,
                    color = SurfaceBlackVariant,
                    modifier = Modifier
                        .size(56.dp)
                        .testTag("timer_add_min_${item.id}"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = s.timerAddOneMin,
                            style = MaterialTheme.typography.labelLarge,
                            color = ClockWhite,
                        )
                    }
                }

                Surface(
                    onClick = onDelete,
                    shape = CircleShape,
                    color = SurfaceBlackVariant,
                    modifier = Modifier
                        .size(56.dp)
                        .testTag("timer_delete_${item.id}"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        GoogleSymbolIcon(
                            symbol = GoogleSymbols.Delete,
                            contentDescription = s.timerDeleteDesc,
                            tint = SlowestCoral,
                            size = 22.dp,
                        )
                    }
                }
            }
        }
    }

    if (isWideLandscape) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(28.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                ringBlock(218.dp)
            }
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                controlsBlock()
            }
        }
    } else {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            ringBlock(254.dp)
            Spacer(modifier = Modifier.height(24.dp))
            controlsBlock()
        }
    }
}

@Composable
private fun MultiTimerCard(
    item: TimerItemState,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onReset: () -> Unit,
    onAddOneMinute: () -> Unit,
    onDelete: () -> Unit,
    onEditLabel: () -> Unit,
    onStopAlert: () -> Unit,
) {
    val s = LocalAppStrings.current
    val animatedProgress by animateFloatAsState(
        targetValue = item.progress,
        animationSpec = tween(durationMillis = 120),
        label = "cardTimerProgress",
    )
    val ringColor by animateColorAsState(
        targetValue = when (item.phase) {
            TimerPhase.FINISHED -> SlowestCoral
            TimerPhase.PAUSED -> TextSecondary
            else -> ClockWhite
        },
        label = "cardTimerRingColor",
    )
    val cornerRadius by animateDpAsState(
        targetValue = if (item.phase == TimerPhase.RUNNING) 18.dp else 32.dp,
        animationSpec = tween(180),
        label = "cardTimerPlayCorner",
    )

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (item.phase == TimerPhase.FINISHED) 1.dp else 0.5.dp,
            color = if (item.phase == TimerPhase.FINISHED) SlowestCoral else OutlineSubtle.copy(alpha = 0.55f),
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("timer_card_${item.id}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onEditLabel)
                        .padding(vertical = 4.dp, horizontal = 4.dp),
                ) {
                    GoogleSymbolIcon(
                        symbol = GoogleSymbols.Label,
                        contentDescription = null,
                        tint = TextSecondary,
                        size = 18.dp,
                    )
                    Text(
                        text = item.label.ifBlank { s.timerDefaultLabel(item.id) },
                        style = MaterialTheme.typography.titleMedium,
                        color = ClockWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("timer_delete_${item.id}"),
                ) {
                    GoogleSymbolIcon(
                        symbol = GoogleSymbols.Close,
                        contentDescription = s.timerDeleteDesc,
                        tint = TextSecondary,
                        size = 20.dp,
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(88.dp),
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokeWidth = 5.5.dp.toPx()
                        val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                        val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)

                        drawArc(
                            color = OutlineSubtle.copy(alpha = 0.7f),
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
                    Text(
                        text = "${(item.progress * 100).toInt()}%",
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary,
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = formatRemainingTime(item.remainingMs),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = if (item.remainingMs >= 3_600_000L) 28.sp else 36.sp,
                        color = if (item.phase == TimerPhase.FINISHED) SlowestCoral else ClockWhite,
                        style = MaterialTheme.typography.headlineLarge.copy(fontFeatureSettings = "tnum"),
                        modifier = Modifier.testTag("timer_readout_${item.id}"),
                    )
                    if (item.phase == TimerPhase.FINISHED) {
                        Text(
                            text = s.timerFinished,
                            style = MaterialTheme.typography.labelLarge,
                            color = SlowestCoral,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    } else {
                        item.expectedEndEpochMs?.let { endEpoch ->
                            val endFormatted = WorldCityCatalog.formatTime(
                                epochMillis = endEpoch,
                                tz = TimeZone.getDefault(),
                                showSeconds = false,
                            )
                            Text(
                                text = "${s.timerEndsAtPrefix} $endFormatted",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextSecondary,
                                modifier = Modifier.padding(top = 2.dp),
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    onClick = onReset,
                    shape = CircleShape,
                    color = SurfaceBlackVariant,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("timer_reset_${item.id}"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        GoogleSymbolIcon(
                            symbol = GoogleSymbols.RestartAlt,
                            contentDescription = s.timerResetDesc,
                            tint = ClockWhite,
                            size = 20.dp,
                        )
                    }
                }

                Button(
                    onClick = {
                        when (item.phase) {
                            TimerPhase.RUNNING -> onPause()
                            TimerPhase.FINISHED -> onStopAlert()
                            else -> onResume()
                        }
                    },
                    shape = RoundedCornerShape(cornerRadius),
                    contentPadding = PaddingValues(0.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (item.phase == TimerPhase.FINISHED) SlowestCoral else ClockWhite,
                        contentColor = ClockBlack,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("timer_toggle_${item.id}"),
                ) {
                    GoogleSymbolIcon(
                        symbol = when (item.phase) {
                            TimerPhase.RUNNING -> GoogleSymbols.Pause
                            TimerPhase.FINISHED -> GoogleSymbols.Stop
                            else -> GoogleSymbols.PlayArrow
                        },
                        contentDescription = when (item.phase) {
                            TimerPhase.RUNNING -> s.timerPause
                            TimerPhase.FINISHED -> s.timerStop
                            else -> s.timerResume
                        },
                        tint = ClockBlack,
                        size = 24.dp,
                    )
                }

                Surface(
                    onClick = onAddOneMinute,
                    shape = CircleShape,
                    color = SurfaceBlackVariant,
                    modifier = Modifier
                        .height(48.dp)
                        .widthIn(min = 64.dp)
                        .testTag("timer_add_min_${item.id}"),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 12.dp),
                    ) {
                        Text(
                            text = s.timerAddOneMin,
                            style = MaterialTheme.typography.labelLarge,
                            color = ClockWhite,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TimerLabelDialog(
    initialLabel: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    val s = LocalAppStrings.current
    var text by remember(initialLabel) { mutableStateOf(initialLabel) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(s.timerAddLabel) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                placeholder = { Text(s.timerLabelPlaceholder) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("timer_label_input"),
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(text) },
                modifier = Modifier.testTag("timer_label_save"),
            ) {
                Text(s.alarmSave)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(s.alarmCancel)
            }
        },
    )
}

private fun formatRemainingTime(remainingMs: Long): String {
    val totalSeconds = ((remainingMs + 999L) / 1000L).coerceAtLeast(0L)
    val hrs = (totalSeconds / 3600L).toInt()
    val mins = ((totalSeconds % 3600L) / 60L).toInt()
    val secs = (totalSeconds % 60L).toInt()
    return if (hrs > 0) {
        String.format(Locale.US, "%02d:%02d:%02d", hrs, mins, secs)
    } else {
        String.format(Locale.US, "%02d:%02d", mins, secs)
    }
}
