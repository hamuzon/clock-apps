package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerLayoutType
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.alarm.AlarmScheduler
import com.example.data.AlarmEntity
import com.example.ui.AppStrings
import com.example.ui.LocalAppStrings
import com.example.ui.theme.ClockBlack
import com.example.ui.theme.ClockWhite
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.SlowestCoral
import com.example.ui.theme.SurfaceBlackElevated
import com.example.ui.theme.SurfaceBlackVariant
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun AlarmTab(
    alarms: List<AlarmEntity>,
    nowMillis: Long,
    previewingAlarmId: Int?,
    previewingSoundUri: String?,
    use24HourFormat: Boolean,
    defaultAlertSoundUri: String,
    defaultAlertSoundName: String,
    onToggleAlarm: (AlarmEntity) -> Unit,
    onSaveAlarm: (AlarmEntity) -> Unit,
    onDeleteAlarm: (AlarmEntity) -> Unit,
    onTogglePreview: (AlarmEntity) -> Unit,
    onToggleSoundUriPreview: (String) -> Unit,
    onStopPreview: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val s = LocalAppStrings.current
    var editorDraft by remember { mutableStateOf<AlarmEntity?>(null) }

    var timePickerTarget by remember { mutableStateOf<AlarmEntity?>(null) }
    var timePickerIsDraftEdit by remember { mutableStateOf(false) }

    var showLabelDialog by remember { mutableStateOf(false) }
    var showSoundPicker by remember { mutableStateOf(false) }

    val nextAlarmLabel = remember(alarms, nowMillis / 15_000L, s.isEnglish) {
        AlarmScheduler.formatTimeUntilNextAlarm(alarms, nowMillis, isEnglish = s.isEnglish)
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        val isWideLandscape = maxWidth >= 500.dp && maxWidth > maxHeight

        Box(
            modifier = Modifier
                .widthIn(max = if (isWideLandscape) 980.dp else 680.dp)
                .fillMaxSize(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp),
            ) {
                if (isWideLandscape) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = s.alarmTitle,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = nextAlarmLabel ?: s.alarmNoActive,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (nextAlarmLabel != null) {
                                ClockWhite.copy(alpha = 0.82f)
                            } else {
                                TextSecondary
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(start = 16.dp),
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 16.dp),
                    ) {
                        Text(
                            text = s.alarmTitle,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = nextAlarmLabel ?: s.alarmNoActive,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (nextAlarmLabel != null) {
                                ClockWhite.copy(alpha = 0.82f)
                            } else {
                                TextSecondary
                            },
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(if (isWideLandscape) 10.dp else 14.dp))

                if (alarms.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            GoogleSymbolIcon(
                                symbol = GoogleSymbols.Alarm,
                                contentDescription = null,
                                tint = TextSecondary,
                                size = 54.dp,
                            )
                            Text(
                                text = s.alarmEmptyTitle,
                                style = MaterialTheme.typography.titleMedium,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = s.alarmEmptySubtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                } else if (isWideLandscape) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 96.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(alarms, key = { it.id }) { alarm ->
                            GoogleClockAlarmCard(
                                alarm = alarm,
                                nowMillis = nowMillis,
                                use24HourFormat = use24HourFormat,
                                onOpenEditor = { editorDraft = alarm },
                                onToggleEnabled = {
                                    onRequestNotificationPermission()
                                    onToggleAlarm(alarm)
                                },
                                onDelete = {
                                    onStopPreview()
                                    onDeleteAlarm(alarm)
                                },
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 96.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(alarms, key = { it.id }) { alarm ->
                            GoogleClockAlarmCard(
                                alarm = alarm,
                                nowMillis = nowMillis,
                                use24HourFormat = use24HourFormat,
                                onOpenEditor = { editorDraft = alarm },
                                onToggleEnabled = {
                                    onRequestNotificationPermission()
                                    onToggleAlarm(alarm)
                                },
                                onDelete = {
                                    onStopPreview()
                                    onDeleteAlarm(alarm)
                                },
                            )
                        }
                    }
                }
            }

            FloatingActionButton(
                onClick = {
                    val cal = Calendar.getInstance()
                    timePickerIsDraftEdit = false
                    timePickerTarget = AlarmEntity(
                        id = 0,
                        hour = cal.get(Calendar.HOUR_OF_DAY),
                        minute = cal.get(Calendar.MINUTE),
                        label = "",
                        enabled = true,
                        soundUri = defaultAlertSoundUri,
                        soundName = defaultAlertSoundName,
                    )
                },
                shape = RoundedCornerShape(18.dp),
                containerColor = ClockWhite,
                contentColor = ClockBlack,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 20.dp, bottom = 20.dp)
                    .size(60.dp)
                    .testTag("add_alarm_fab"),
            ) {
                GoogleSymbolIcon(
                    symbol = GoogleSymbols.Add,
                    contentDescription = s.alarmAddDesc,
                    tint = ClockBlack,
                    size = 28.dp,
                )
            }
        }
    }

    editorDraft?.let { draft ->
        val isPreviewing = previewingAlarmId == draft.id ||
            (previewingSoundUri != null && previewingSoundUri == draft.soundUri)
        AlarmEditorBottomSheet(
            alarm = draft,
            nowMillis = nowMillis,
            use24HourFormat = use24HourFormat,
            isPreviewing = isPreviewing,
            onUpdateDraft = { updated -> editorDraft = updated },
            onEditTime = {
                timePickerIsDraftEdit = true
                timePickerTarget = draft
            },
            onEditLabel = { showLabelDialog = true },
            onPickSound = { showSoundPicker = true },
            onTogglePreview = { onTogglePreview(draft) },
            onDelete = {
                onStopPreview()
                if (draft.id != 0) {
                    onDeleteAlarm(draft)
                }
                editorDraft = null
            },
            onSave = {
                onStopPreview()
                onRequestNotificationPermission()
                onSaveAlarm(draft)
                editorDraft = null
            },
            onDismiss = {
                onStopPreview()
                editorDraft = null
            },
        )
    }

    timePickerTarget?.let { target ->
        GoogleClockTimePickerDialog(
            title = if (target.id == 0 && !timePickerIsDraftEdit) s.alarmAddTitle else s.alarmEditTitle,
            initialHour = target.hour,
            initialMinute = target.minute,
            use24HourFormat = use24HourFormat,
            onDismiss = { timePickerTarget = null },
            onConfirm = { hour, minute ->
                if (timePickerIsDraftEdit) {
                    editorDraft = editorDraft?.copy(hour = hour, minute = minute)
                } else {
                    onRequestNotificationPermission()
                    onSaveAlarm(target.copy(hour = hour, minute = minute, enabled = true))
                }
                timePickerTarget = null
            },
        )
    }

    if (showLabelDialog && editorDraft != null) {
        val draft = editorDraft!!
        AlarmLabelDialog(
            initialLabel = draft.label,
            onDismiss = { showLabelDialog = false },
            onSave = { newLabel ->
                editorDraft = draft.copy(label = newLabel.trim())
                showLabelDialog = false
            },
        )
    }

    if (showSoundPicker && editorDraft != null) {
        val draft = editorDraft!!
        AlarmSoundPickerSheet(
            currentSoundEnabled = draft.soundEnabled,
            currentSoundUri = draft.soundUri,
            currentSoundName = draft.soundName,
            allowSilentOption = true,
            previewingSoundUri = previewingSoundUri,
            onTogglePreviewUri = onToggleSoundUriPreview,
            onStopPreview = onStopPreview,
            onSelectSound = { soundEnabled, uri, title ->
                editorDraft = draft.copy(
                    soundEnabled = soundEnabled,
                    soundUri = uri,
                    soundName = title,
                )
            },
            onDismiss = { showSoundPicker = false },
        )
    }
}

private const val SWIPE_DELETE_THRESHOLD_FRACTION = 0.3f

@Composable
private fun GoogleClockAlarmCard(
    alarm: AlarmEntity,
    nowMillis: Long,
    use24HourFormat: Boolean,
    onOpenEditor: () -> Unit,
    onToggleEnabled: () -> Unit,
    onDelete: () -> Unit,
) {
    val s = LocalAppStrings.current
    val scheduleText = remember(alarm.repeatDaysMask, alarm.hour, alarm.minute, alarm.enabled, nowMillis / 60_000L, s.isEnglish) {
        formatGoogleClockScheduleLine(alarm, nowMillis, s)
    }

    val scope = rememberCoroutineScope()
    val swipeOffset = remember(alarm.id) { Animatable(0f) }
    var cardWidthPx by remember(alarm.id) { mutableFloatStateOf(0f) }
    val revealProgress = if (cardWidthPx > 0f) {
        (abs(swipeOffset.value) / (cardWidthPx * SWIPE_DELETE_THRESHOLD_FRACTION)).coerceIn(0f, 1f)
    } else {
        0f
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .onSizeChanged { cardWidthPx = it.width.toFloat() },
    ) {
        // スワイプでカードが動いた分だけ見える削除ヒント
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(SlowestCoral.copy(alpha = 0.12f + 0.58f * revealProgress)),
        )
        Row(
            modifier = Modifier
                .align(if (swipeOffset.value >= 0f) Alignment.CenterStart else Alignment.CenterEnd)
                .padding(horizontal = 24.dp)
                .alpha(revealProgress),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            GoogleSymbolIcon(
                symbol = GoogleSymbols.Delete,
                contentDescription = null,
                tint = ClockWhite,
                size = 22.dp,
            )
            Text(
                text = s.alarmDelete,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = ClockWhite,
            )
        }

        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(
                width = 0.6.dp,
                color = if (alarm.enabled) OutlineSubtle.copy(alpha = 0.85f) else OutlineSubtle.copy(alpha = 0.45f),
            ),
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(swipeOffset.value.roundToInt(), 0) }
                .pointerInput(alarm.id) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            val width = size.width.toFloat()
                            val current = swipeOffset.value
                            if (width > 0f && abs(current) >= width * SWIPE_DELETE_THRESHOLD_FRACTION) {
                                scope.launch {
                                    swipeOffset.animateTo(
                                        targetValue = if (current > 0f) width else -width,
                                        animationSpec = tween(durationMillis = 180),
                                    )
                                    onDelete()
                                }
                            } else {
                                // 削除途中（しきい値未満）で指を離した場合は削除をキャンセルして元に戻す
                                scope.launch {
                                    swipeOffset.animateTo(
                                        targetValue = 0f,
                                        animationSpec = spring(
                                            dampingRatio = Spring.DampingRatioMediumBouncy,
                                            stiffness = Spring.StiffnessMediumLow,
                                        ),
                                    )
                                }
                            }
                        },
                        onDragCancel = {
                            scope.launch {
                                swipeOffset.animateTo(
                                    targetValue = 0f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                        stiffness = Spring.StiffnessMediumLow,
                                    ),
                                )
                            }
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            val width = size.width.toFloat()
                            if (width > 0f) {
                                scope.launch {
                                    swipeOffset.snapTo(
                                        (swipeOffset.value + dragAmount).coerceIn(-width, width),
                                    )
                                }
                            }
                        },
                    )
                }
                .testTag("alarm_card_${alarm.id}"),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenEditor)
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp),
                ) {
                    if (alarm.label.isNotBlank()) {
                        Text(
                            text = alarm.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (alarm.enabled) ClockWhite.copy(alpha = 0.88f) else TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(bottom = 2.dp),
                        )
                    }

                    AlarmTimeFormattedText(
                        hour = alarm.hour,
                        minute = alarm.minute,
                        enabled = alarm.enabled,
                        use24HourFormat = use24HourFormat,
                        fontSizeSp = 38,
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(top = 4.dp),
                    ) {
                        Text(
                            text = scheduleText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (alarm.enabled) ClockWhite.copy(alpha = 0.78f) else TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (alarm.soundName.isNotBlank() || !alarm.soundEnabled) {
                            Text(
                                text = "•",
                                color = TextSecondary,
                                style = MaterialTheme.typography.bodySmall,
                            )
                            GoogleSymbolIcon(
                                symbol = if (alarm.soundEnabled) GoogleSymbols.MusicNote else GoogleSymbols.VolumeOff,
                                contentDescription = null,
                                tint = TextSecondary,
                                size = 14.dp,
                            )
                        }
                    }
                }

                Switch(
                    checked = alarm.enabled,
                    onCheckedChange = { onToggleEnabled() },
                    modifier = Modifier.testTag("alarm_switch_${alarm.id}"),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AlarmEditorBottomSheet(
    alarm: AlarmEntity,
    nowMillis: Long,
    use24HourFormat: Boolean,
    isPreviewing: Boolean,
    onUpdateDraft: (AlarmEntity) -> Unit,
    onEditTime: () -> Unit,
    onEditLabel: () -> Unit,
    onPickSound: () -> Unit,
    onTogglePreview: () -> Unit,
    onDelete: () -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
) {
    val s = LocalAppStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val soundLabel = when {
        !alarm.soundEnabled -> s.alarmSilent
        alarm.soundName.isNotBlank() -> alarm.soundName
        else -> s.alarmDefaultSound
    }
    val nextSummary = remember(alarm.enabled, alarm.hour, alarm.minute, alarm.repeatDaysMask, nowMillis / 15_000L, s.isEnglish) {
        if (!alarm.enabled) {
            s.alarmStatusOff
        } else {
            AlarmScheduler.formatTimeUntilNextAlarm(listOf(alarm), nowMillis, isEnglish = s.isEnglish)
                ?: s.alarmStatusOn
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        sheetMaxWidth = 860.dp,
        containerColor = SurfaceBlackElevated,
        contentColor = ClockWhite,
        dragHandle = {
            BottomSheetDefaults.DragHandle(color = OutlineSubtle)
        },
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val isLandscapeSheet = maxWidth >= 560.dp

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 18.dp),
            ) {
                if (isLandscapeSheet) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column(modifier = Modifier.weight(0.95f)) {
                            AlarmEditorTimeHeader(
                                alarm = alarm,
                                use24HourFormat = use24HourFormat,
                                onEditTime = onEditTime,
                                editLabel = s.alarmEditButton,
                                fontSizeSp = 40,
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            AlarmEditorWeekdayRow(
                                alarm = alarm,
                                weekdaysShort = s.alarmWeekdaysShort,
                                onUpdateDraft = onUpdateDraft,
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            AlarmEditorStatusSwitchRow(
                                alarm = alarm,
                                nextSummary = nextSummary,
                                onUpdateDraft = onUpdateDraft,
                            )
                        }

                        Column(
                            modifier = Modifier.weight(1.05f),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            AlarmEditorOptionGroup(
                                alarm = alarm,
                                soundLabel = soundLabel,
                                isPreviewing = isPreviewing,
                                onEditLabel = onEditLabel,
                                onPickSound = onPickSound,
                                onUpdateDraft = onUpdateDraft,
                                onTogglePreview = onTogglePreview,
                            )
                        }
                    }
                } else {
                    AlarmEditorTimeHeader(
                        alarm = alarm,
                        use24HourFormat = use24HourFormat,
                        onEditTime = onEditTime,
                        editLabel = s.alarmEditButton,
                        fontSizeSp = 44,
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    AlarmEditorWeekdayRow(
                        alarm = alarm,
                        weekdaysShort = s.alarmWeekdaysShort,
                        onUpdateDraft = onUpdateDraft,
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    AlarmEditorStatusSwitchRow(
                        alarm = alarm,
                        nextSummary = nextSummary,
                        onUpdateDraft = onUpdateDraft,
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        AlarmEditorOptionGroup(
                            alarm = alarm,
                            soundLabel = soundLabel,
                            isPreviewing = isPreviewing,
                            onEditLabel = onEditLabel,
                            onPickSound = onPickSound,
                            onUpdateDraft = onUpdateDraft,
                            onTogglePreview = onTogglePreview,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(if (isLandscapeSheet) 14.dp else 20.dp))

                // Bottom Delete & Save pill actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        onClick = onDelete,
                        shape = CircleShape,
                        color = SurfaceBlackVariant,
                        modifier = Modifier.testTag("alarm_delete_${alarm.id}"),
                    ) {
                        Text(
                            text = s.alarmDelete,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = SlowestCoral,
                            modifier = Modifier.padding(horizontal = 22.dp, vertical = 13.dp),
                        )
                    }

                    Button(
                        onClick = onSave,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ClockWhite,
                            contentColor = ClockBlack,
                        ),
                        modifier = Modifier.testTag("alarm_sheet_save"),
                    ) {
                        Text(
                            text = s.alarmSave,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AlarmEditorTimeHeader(
    alarm: AlarmEntity,
    use24HourFormat: Boolean,
    onEditTime: () -> Unit,
    editLabel: String,
    fontSizeSp: Int,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onEditTime)
                .padding(vertical = 4.dp, horizontal = 2.dp),
        ) {
            AlarmTimeFormattedText(
                hour = alarm.hour,
                minute = alarm.minute,
                enabled = true,
                use24HourFormat = use24HourFormat,
                fontSizeSp = fontSizeSp,
            )
        }

        Surface(
            onClick = onEditTime,
            shape = CircleShape,
            color = SurfaceBlackVariant,
            modifier = Modifier.testTag("alarm_sheet_edit_time"),
        ) {
            Text(
                text = editLabel,
                style = MaterialTheme.typography.labelLarge,
                color = ClockWhite,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
            )
        }
    }
}

@Composable
private fun AlarmEditorWeekdayRow(
    alarm: AlarmEntity,
    weekdaysShort: List<String>,
    onUpdateDraft: (AlarmEntity) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        weekdaysShort.forEachIndexed { dayIndex, dayName ->
            val selected = alarm.isDaySelected(dayIndex)
            Surface(
                onClick = {
                    onUpdateDraft(alarm.withToggledDay(dayIndex).copy(enabled = true))
                },
                shape = CircleShape,
                color = if (selected) ClockWhite else SurfaceBlackVariant,
                contentColor = if (selected) ClockBlack else TextSecondary,
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
                    .testTag("alarm_${alarm.id}_day_$dayIndex"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = dayName,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    )
                }
            }
        }
    }
}

@Composable
private fun AlarmEditorStatusSwitchRow(
    alarm: AlarmEntity,
    nextSummary: String,
    onUpdateDraft: (AlarmEntity) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = nextSummary,
            style = MaterialTheme.typography.bodyMedium,
            color = if (alarm.enabled) ClockWhite.copy(alpha = 0.85f) else TextSecondary,
            modifier = Modifier.weight(1f).padding(end = 8.dp),
        )
        Switch(
            checked = alarm.enabled,
            onCheckedChange = { enabled ->
                onUpdateDraft(alarm.copy(enabled = enabled))
            },
            modifier = Modifier.testTag("alarm_sheet_enable_switch"),
        )
    }
}

@Composable
private fun AlarmEditorOptionGroup(
    alarm: AlarmEntity,
    soundLabel: String,
    isPreviewing: Boolean,
    onEditLabel: () -> Unit,
    onPickSound: () -> Unit,
    onUpdateDraft: (AlarmEntity) -> Unit,
    onTogglePreview: () -> Unit,
) {
    val s = LocalAppStrings.current
    AlarmSheetOptionRow(
        icon = GoogleSymbols.Label,
        title = s.alarmAddLabel,
        trailingText = alarm.label.ifBlank { s.alarmLabelPlaceholder },
        trailingMuted = alarm.label.isBlank(),
        onClick = onEditLabel,
        testTag = "alarm_label_row_${alarm.id}",
    )

    AlarmSheetOptionRow(
        icon = if (alarm.soundEnabled) GoogleSymbols.MusicNote else GoogleSymbols.VolumeOff,
        title = s.alarmSound,
        trailingText = soundLabel,
        trailingMuted = !alarm.soundEnabled,
        onClick = onPickSound,
        testTag = "alarm_sound_row_${alarm.id}",
    )

    Surface(
        onClick = { onUpdateDraft(alarm.copy(vibrateEnabled = !alarm.vibrateEnabled)) },
        shape = RoundedCornerShape(16.dp),
        color = SurfaceBlackVariant,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("alarm_vibrate_row_${alarm.id}"),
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
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                GoogleSymbolIcon(
                    symbol = GoogleSymbols.MobileVibrate,
                    contentDescription = null,
                    tint = ClockWhite.copy(alpha = 0.85f),
                    size = 20.dp,
                )
                Text(
                    text = s.alarmVibrate,
                    style = MaterialTheme.typography.bodyLarge,
                    color = ClockWhite,
                )
            }
            Switch(
                checked = alarm.vibrateEnabled,
                onCheckedChange = {
                    onUpdateDraft(alarm.copy(vibrateEnabled = it))
                },
                modifier = Modifier.testTag("alarm_vibrate_switch_${alarm.id}"),
            )
        }
    }

    Surface(
        onClick = onTogglePreview,
        shape = RoundedCornerShape(16.dp),
        color = SurfaceBlackVariant,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("alarm_preview_${alarm.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                GoogleSymbolIcon(
                    symbol = if (isPreviewing) GoogleSymbols.Stop else GoogleSymbols.VolumeUp,
                    contentDescription = null,
                    tint = if (isPreviewing) SlowestCoral else ClockWhite.copy(alpha = 0.85f),
                    size = 20.dp,
                )
                Text(
                    text = if (isPreviewing) s.alarmStopDesc else s.alarmPreviewDesc,
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (isPreviewing) SlowestCoral else ClockWhite,
                )
            }
        }
    }
}

@Composable
private fun AlarmSheetOptionRow(
    icon: String,
    title: String,
    trailingText: String,
    trailingMuted: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = SurfaceBlackVariant,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            GoogleSymbolIcon(
                symbol = icon,
                contentDescription = null,
                tint = ClockWhite.copy(alpha = 0.85f),
                size = 20.dp,
            )
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = ClockWhite,
            )
            Text(
                text = trailingText,
                style = MaterialTheme.typography.bodyMedium,
                color = if (trailingMuted) TextSecondary else ClockWhite.copy(alpha = 0.78f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun AlarmTimeFormattedText(
    hour: Int,
    minute: Int,
    enabled: Boolean,
    use24HourFormat: Boolean,
    fontSizeSp: Int,
) {
    val textColor = if (enabled) ClockWhite else TextSecondary.copy(alpha = 0.6f)
    if (use24HourFormat) {
        Text(
            text = String.format(Locale.US, "%02d:%02d", hour, minute),
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = fontSizeSp.sp,
            color = textColor,
            style = MaterialTheme.typography.displaySmall.copy(fontFeatureSettings = "tnum"),
        )
    } else {
        val amPm = if (hour < 12) "AM" else "PM"
        val h12 = (hour % 12).let { if (it == 0) 12 else it }
        val annotated = buildAnnotatedString {
            append(String.format(Locale.US, "%d:%02d", h12, minute))
            append(" ")
            withStyle(SpanStyle(fontSize = (fontSizeSp * 0.42f).sp, fontWeight = FontWeight.Medium)) {
                append(amPm)
            }
        }
        Text(
            text = annotated,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = fontSizeSp.sp,
            color = textColor,
            style = MaterialTheme.typography.displaySmall.copy(fontFeatureSettings = "tnum"),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GoogleClockTimePickerDialog(
    title: String,
    initialHour: Int,
    initialMinute: Int,
    use24HourFormat: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (hour: Int, minute: Int) -> Unit,
) {
    val s = LocalAppStrings.current
    val timePickerState = rememberTimePickerState(
        initialHour = initialHour,
        initialMinute = initialMinute,
        is24Hour = use24HourFormat,
    )
    var useDialMode by remember { mutableStateOf(true) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            val isLandscapeDialog = maxWidth > maxHeight && maxWidth >= 520.dp
            val isShortLandscape = isLandscapeDialog && maxHeight < 410.dp
            val maxDialogWidth = if (isLandscapeDialog && useDialMode) 640.dp else 420.dp

            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, OutlineSubtle.copy(alpha = 0.6f)),
                modifier = Modifier.widthIn(max = maxDialogWidth),
            ) {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(
                            horizontal = if (isLandscapeDialog) 20.dp else 20.dp,
                            vertical = if (isShortLandscape) 10.dp else 18.dp,
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (!isShortLandscape || !useDialMode) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextSecondary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = if (isLandscapeDialog) 10.dp else 14.dp),
                        )
                    }

                    if (useDialMode) {
                        TimePicker(
                            state = timePickerState,
                            layoutType = if (isLandscapeDialog) {
                                TimePickerLayoutType.Horizontal
                            } else {
                                TimePickerLayoutType.Vertical
                            },
                        )
                    } else {
                        TimeInput(
                            state = timePickerState,
                            modifier = Modifier.padding(vertical = 4.dp),
                        )
                    }

                    Spacer(modifier = Modifier.height(if (isShortLandscape) 6.dp else 10.dp))

                    val toggleDesc = if (useDialMode) s.alarmPickerSwitchToInput else s.alarmPickerSwitchToDial
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            FilledTonalButton(
                                onClick = { useDialMode = !useDialMode },
                                shape = CircleShape,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = SurfaceBlackVariant,
                                    contentColor = ClockWhite,
                                ),
                                modifier = Modifier
                                    .semantics { contentDescription = toggleDesc }
                                    .testTag("alarm_time_picker_mode_toggle"),
                            ) {
                                GoogleSymbolIcon(
                                    symbol = if (useDialMode) GoogleSymbols.Keyboard else GoogleSymbols.Schedule,
                                    contentDescription = null,
                                    tint = ClockWhite,
                                    size = 18.dp,
                                )
                                Text(
                                    text = if (useDialMode) s.alarmPickerInputMode else s.alarmPickerDialMode,
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    modifier = Modifier.padding(start = 6.dp),
                                )
                            }

                            if (isShortLandscape && useDialMode) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            TextButton(onClick = onDismiss) {
                                Text(s.alarmCancel)
                            }
                            Button(
                                onClick = { onConfirm(timePickerState.hour, timePickerState.minute) },
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ClockWhite,
                                    contentColor = ClockBlack,
                                ),
                                modifier = Modifier.testTag("alarm_time_picker_confirm"),
                            ) {
                                Text(
                                    text = s.alarmSave,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 6.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AlarmLabelDialog(
    initialLabel: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    val s = LocalAppStrings.current
    var text by remember(initialLabel) { mutableStateOf(initialLabel) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(s.alarmAddLabel) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                placeholder = { Text(s.alarmLabelPlaceholder) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { onSave(text) }),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("alarm_label_input"),
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(text) },
                modifier = Modifier.testTag("alarm_label_save"),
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

private fun formatGoogleClockScheduleLine(
    alarm: AlarmEntity,
    nowMillis: Long,
    s: AppStrings,
): String {
    if (alarm.repeatDaysMask != 0) {
        return when (alarm.repeatDaysMask) {
            0b1111111 -> s.alarmEveryDay
            0b0111110 -> s.alarmWeekdays
            0b1000001 -> s.alarmWeekends
            else -> (0..6)
                .filter { (alarm.repeatDaysMask and (1 shl it)) != 0 }
                .joinToString(" ") { s.alarmWeekdaysShort[it] }
        }
    }
    if (!alarm.enabled) return s.alarmOnce
    val nextTrigger = AlarmScheduler.computeNextTriggerMillis(alarm, nowMillis)
    val nowCal = Calendar.getInstance().apply { timeInMillis = nowMillis }
    val nextCal = Calendar.getInstance().apply { timeInMillis = nextTrigger }
    val sameDay = nowCal.get(Calendar.YEAR) == nextCal.get(Calendar.YEAR) &&
        nowCal.get(Calendar.DAY_OF_YEAR) == nextCal.get(Calendar.DAY_OF_YEAR)
    return if (sameDay) s.alarmOnce else s.alarmTomorrow
}
