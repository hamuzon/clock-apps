package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.alarm.AlarmScheduler
import com.example.data.AlarmEntity
import com.example.ui.AppStrings
import com.example.ui.LocalAppStrings
import com.example.ui.theme.ClockBlack
import com.example.ui.theme.ClockWhite
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.SlowestCoral
import com.example.ui.theme.SurfaceBlackVariant
import com.example.ui.theme.TextSecondary
import java.util.Calendar
import java.util.Locale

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
    var expandedAlarmId by remember { mutableStateOf<Int?>(null) }
    var pendingExpandLatest by remember { mutableStateOf(false) }

    var timePickerTarget by remember { mutableStateOf<AlarmEntity?>(null) }
    var showTimePicker by remember { mutableStateOf(false) }

    var labelTarget by remember { mutableStateOf<AlarmEntity?>(null) }
    var soundPickerTarget by remember { mutableStateOf<AlarmEntity?>(null) }

    LaunchedEffect(alarms.size, pendingExpandLatest) {
        if (pendingExpandLatest && alarms.isNotEmpty()) {
            expandedAlarmId = alarms.maxByOrNull { it.id }?.id
            pendingExpandLatest = false
        }
    }

    val nextAlarmLabel = remember(alarms, nowMillis / 15_000L, s.isEnglish) {
        AlarmScheduler.formatTimeUntilNextAlarm(alarms, nowMillis, isEnglish = s.isEnglish)
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = s.alarmTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(
                        text = nextAlarmLabel ?: s.alarmNoActive,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (nextAlarmLabel != null) {
                            ClockWhite.copy(alpha = 0.85f)
                        } else {
                            TextSecondary
                        },
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                if (alarms.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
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
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 96.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(alarms, key = { it.id }) { alarm ->
                            val isExpanded = expandedAlarmId == alarm.id
                            val isPreviewing = previewingAlarmId == alarm.id
                            GoogleClockAlarmCard(
                                alarm = alarm,
                                nowMillis = nowMillis,
                                isExpanded = isExpanded,
                                isPreviewing = isPreviewing,
                                use24HourFormat = use24HourFormat,
                                onToggleExpand = {
                                    expandedAlarmId = if (isExpanded) null else alarm.id
                                },
                                onEditTime = {
                                    timePickerTarget = alarm
                                    showTimePicker = true
                                },
                                onToggleEnabled = {
                                    onRequestNotificationPermission()
                                    onToggleAlarm(alarm)
                                },
                                onToggleDay = { dayIndex ->
                                    onSaveAlarm(alarm.withToggledDay(dayIndex).copy(enabled = true))
                                },
                                onEditLabel = {
                                    labelTarget = alarm
                                },
                                onPickSound = {
                                    soundPickerTarget = alarm
                                },
                                onToggleVibrate = {
                                    onSaveAlarm(alarm.copy(vibrateEnabled = !alarm.vibrateEnabled))
                                },
                                onTogglePreview = {
                                    onTogglePreview(alarm)
                                },
                                onDelete = {
                                    if (expandedAlarmId == alarm.id) expandedAlarmId = null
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
                    timePickerTarget = AlarmEntity(
                        id = 0,
                        hour = cal.get(Calendar.HOUR_OF_DAY),
                        minute = cal.get(Calendar.MINUTE),
                        label = "",
                        enabled = true,
                        soundUri = defaultAlertSoundUri,
                        soundName = defaultAlertSoundName,
                    )
                    showTimePicker = true
                },
                shape = CircleShape,
                containerColor = ClockWhite,
                contentColor = ClockBlack,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 20.dp)
                    .size(64.dp)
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

    if (showTimePicker && timePickerTarget != null) {
        val target = timePickerTarget!!
        GoogleClockTimePickerDialog(
            title = if (target.id == 0) s.alarmAddTitle else s.alarmEditTitle,
            initialHour = target.hour,
            initialMinute = target.minute,
            use24HourFormat = use24HourFormat,
            onDismiss = { showTimePicker = false },
            onConfirm = { hour, minute ->
                onRequestNotificationPermission()
                val updated = target.copy(
                    hour = hour,
                    minute = minute,
                    enabled = true,
                )
                if (target.id == 0) {
                    pendingExpandLatest = true
                }
                onSaveAlarm(updated)
                showTimePicker = false
            },
        )
    }

    labelTarget?.let { target ->
        AlarmLabelDialog(
            initialLabel = target.label,
            onDismiss = { labelTarget = null },
            onSave = { newLabel ->
                onSaveAlarm(target.copy(label = newLabel.trim()))
                labelTarget = null
            },
        )
    }

    soundPickerTarget?.let { target ->
        AlarmSoundPickerSheet(
            currentSoundEnabled = target.soundEnabled,
            currentSoundUri = target.soundUri,
            currentSoundName = target.soundName,
            allowSilentOption = true,
            previewingSoundUri = previewingSoundUri,
            onTogglePreviewUri = onToggleSoundUriPreview,
            onStopPreview = onStopPreview,
            onSelectSound = { soundEnabled, uri, title ->
                val updated = target.copy(
                    soundEnabled = soundEnabled,
                    soundUri = uri,
                    soundName = title,
                )
                soundPickerTarget = updated
                onSaveAlarm(updated)
            },
            onDismiss = { soundPickerTarget = null },
        )
    }
}

@Composable
private fun GoogleClockAlarmCard(
    alarm: AlarmEntity,
    nowMillis: Long,
    isExpanded: Boolean,
    isPreviewing: Boolean,
    use24HourFormat: Boolean,
    onToggleExpand: () -> Unit,
    onEditTime: () -> Unit,
    onToggleEnabled: () -> Unit,
    onToggleDay: (Int) -> Unit,
    onEditLabel: () -> Unit,
    onPickSound: () -> Unit,
    onToggleVibrate: () -> Unit,
    onTogglePreview: () -> Unit,
    onDelete: () -> Unit,
) {
    val s = LocalAppStrings.current
    val scheduleText = remember(alarm.repeatDaysMask, alarm.hour, alarm.minute, alarm.enabled, nowMillis / 60_000L, s.isEnglish) {
        formatGoogleClockScheduleLine(alarm, nowMillis, s)
    }
    val soundLabel = when {
        !alarm.soundEnabled -> s.alarmSilent
        alarm.soundName.isNotBlank() -> alarm.soundName
        else -> s.alarmDefaultSound
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (isExpanded) 1.dp else 0.5.dp,
            color = if (isExpanded) OutlineSubtle.copy(alpha = 0.9f) else OutlineSubtle.copy(alpha = 0.45f),
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("alarm_card_${alarm.id}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggleExpand)
                .padding(horizontal = 18.dp, vertical = 14.dp),
        ) {
            // Optional label line above time (Google Clock style)
            if (alarm.label.isNotBlank() && !isExpanded) {
                Text(
                    text = alarm.label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (alarm.enabled) ClockWhite.copy(alpha = 0.85f) else TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(bottom = 2.dp),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                // Tapping time directly edits hour/minute
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onEditTime)
                        .padding(vertical = 2.dp, horizontal = 2.dp),
                ) {
                    AlarmTimeFormattedText(
                        hour = alarm.hour,
                        minute = alarm.minute,
                        enabled = alarm.enabled,
                        use24HourFormat = use24HourFormat,
                    )
                    if (!isExpanded) {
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
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Switch(
                        checked = alarm.enabled,
                        onCheckedChange = { onToggleEnabled() },
                        modifier = Modifier.testTag("alarm_switch_${alarm.id}"),
                    )
                    IconButton(
                        onClick = onToggleExpand,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("alarm_expand_${alarm.id}"),
                    ) {
                        GoogleSymbolIcon(
                            symbol = if (isExpanded) GoogleSymbols.ExpandLess else GoogleSymbols.ExpandMore,
                            contentDescription = if (isExpanded) s.alarmCollapseDesc else s.alarmExpandDesc,
                            tint = TextSecondary,
                            size = 22.dp,
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                ) {
                    // 7 Circular Day-of-Week toggles right inside card (Google Clock signature)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        s.alarmWeekdaysShort.forEachIndexed { dayIndex, dayName ->
                            val selected = alarm.isDaySelected(dayIndex)
                            Surface(
                                onClick = { onToggleDay(dayIndex) },
                                shape = CircleShape,
                                color = if (selected) ClockWhite else SurfaceBlackVariant,
                                contentColor = if (selected) ClockBlack else TextSecondary,
                                modifier = Modifier
                                    .size(38.dp)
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

                    Spacer(modifier = Modifier.height(10.dp))

                    // Inline Label row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onEditLabel)
                            .padding(vertical = 10.dp, horizontal = 4.dp)
                            .testTag("alarm_label_row_${alarm.id}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        GoogleSymbolIcon(
                            symbol = GoogleSymbols.Label,
                            contentDescription = null,
                            tint = TextSecondary,
                            size = 20.dp,
                        )
                        Text(
                            text = alarm.label.ifBlank { s.alarmAddLabel },
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (alarm.label.isNotBlank()) ClockWhite else TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    // Alarm Sound row (persisted per alarm)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onPickSound)
                            .padding(vertical = 10.dp, horizontal = 4.dp)
                            .testTag("alarm_sound_row_${alarm.id}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        GoogleSymbolIcon(
                            symbol = if (alarm.soundEnabled) GoogleSymbols.MusicNote else GoogleSymbols.VolumeOff,
                            contentDescription = null,
                            tint = if (alarm.soundEnabled) ClockWhite else TextSecondary,
                            size = 20.dp,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = soundLabel,
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (alarm.soundEnabled) ClockWhite else TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    // Vibrate row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onToggleVibrate)
                            .padding(vertical = 6.dp, horizontal = 4.dp)
                            .testTag("alarm_vibrate_row_${alarm.id}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            GoogleSymbolIcon(
                                symbol = GoogleSymbols.MobileVibrate,
                                contentDescription = null,
                                tint = TextSecondary,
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
                            onCheckedChange = { onToggleVibrate() },
                            modifier = Modifier.testTag("alarm_vibrate_switch_${alarm.id}"),
                        )
                    }

                    HorizontalDivider(
                        color = OutlineSubtle.copy(alpha = 0.45f),
                        modifier = Modifier.padding(top = 6.dp, bottom = 4.dp),
                    )

                    // Delete & Preview actions
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(
                            onClick = onDelete,
                            modifier = Modifier.testTag("alarm_delete_${alarm.id}"),
                        ) {
                            GoogleSymbolIcon(
                                symbol = GoogleSymbols.Delete,
                                contentDescription = null,
                                tint = SlowestCoral,
                                size = 18.dp,
                            )
                            Text(
                                text = s.alarmDelete,
                                color = SlowestCoral,
                                modifier = Modifier.padding(start = 6.dp),
                            )
                        }

                        TextButton(
                            onClick = onTogglePreview,
                            modifier = Modifier.testTag("alarm_preview_${alarm.id}"),
                        ) {
                            GoogleSymbolIcon(
                                symbol = if (isPreviewing) GoogleSymbols.Stop else GoogleSymbols.VolumeUp,
                                contentDescription = null,
                                tint = ClockWhite,
                                size = 18.dp,
                            )
                            Text(
                                text = if (isPreviewing) s.alarmStopDesc else s.alarmPreviewDesc,
                                color = ClockWhite,
                                modifier = Modifier.padding(start = 6.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AlarmTimeFormattedText(
    hour: Int,
    minute: Int,
    enabled: Boolean,
    use24HourFormat: Boolean,
) {
    val textColor = if (enabled) ClockWhite else TextSecondary.copy(alpha = 0.6f)
    if (use24HourFormat) {
        Text(
            text = String.format(Locale.US, "%02d:%02d", hour, minute),
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 38.sp,
            color = textColor,
            style = MaterialTheme.typography.displaySmall.copy(fontFeatureSettings = "tnum"),
        )
    } else {
        val amPm = if (hour < 12) "AM" else "PM"
        val h12 = (hour % 12).let { if (it == 0) 12 else it }
        val annotated = buildAnnotatedString {
            append(String.format(Locale.US, "%d:%02d", h12, minute))
            append(" ")
            withStyle(SpanStyle(fontSize = 16.sp, fontWeight = FontWeight.Medium)) {
                append(amPm)
            }
        }
        Text(
            text = annotated,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 38.sp,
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

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, OutlineSubtle.copy(alpha = 0.6f)),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextSecondary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp),
                )
                TimePicker(state = timePickerState)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(s.alarmCancel)
                    }
                    TextButton(
                        onClick = { onConfirm(timePickerState.hour, timePickerState.minute) },
                        modifier = Modifier.testTag("alarm_time_picker_confirm"),
                    ) {
                        Text(s.alarmSave)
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
