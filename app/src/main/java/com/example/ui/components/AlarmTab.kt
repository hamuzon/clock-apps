package com.example.ui.components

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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alarm.AlarmScheduler
import com.example.data.AlarmEntity
import com.example.ui.theme.JetBrainsMonoFontFamily
import java.util.Calendar
import java.util.Locale

private val WEEKDAY_SHORT = listOf("日", "月", "火", "水", "木", "金", "土")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlarmTab(
    alarms: List<AlarmEntity>,
    nowMillis: Long,
    previewingAlarmId: Int?,
    use24HourFormat: Boolean,
    onToggleAlarm: (AlarmEntity) -> Unit,
    onSaveAlarm: (AlarmEntity) -> Unit,
    onDeleteAlarm: (AlarmEntity) -> Unit,
    onTogglePreview: (AlarmEntity) -> Unit,
    onRequestNotificationPermission: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var editingAlarm by remember { mutableStateOf<AlarmEntity?>(null) }
    var showEditor by remember { mutableStateOf(false) }

    val nextAlarmLabel = remember(alarms, nowMillis / 15_000L) {
        AlarmScheduler.formatTimeUntilNextAlarm(alarms, nowMillis)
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
                    .padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = "アラーム",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(
                        text = nextAlarmLabel ?: "有効なアラームはありません",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (nextAlarmLabel != null) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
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
                        Icon(
                            imageVector = Icons.Default.Alarm,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(52.dp),
                        )
                        Text(
                            text = "アラームがまだありません",
                            style = MaterialTheme.typography.titleMedium,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = "右下の「+」ボタンから時刻を指定してアラームを作成できます。",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(alarms, key = { it.id }) { alarm ->
                        val isPreviewing = previewingAlarmId == alarm.id
                        val timeText = formatAlarmCardTime(alarm.hour, alarm.minute, use24HourFormat)
                        val repeatSummary = formatRepeatSummary(alarm.repeatDaysMask)

                        Surface(
                            onClick = {
                                editingAlarm = alarm
                                showEditor = true
                            },
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("alarm_card_${alarm.id}"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = timeText,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 30.sp,
                                        color = if (alarm.enabled) {
                                            MaterialTheme.colorScheme.onSurface
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                                        },
                                        style = MaterialTheme.typography.displaySmall.copy(
                                            fontFeatureSettings = "tnum",
                                        ),
                                    )
                                    val subLine = buildString {
                                        if (alarm.label.isNotBlank()) {
                                            append(alarm.label)
                                            append(" • ")
                                        }
                                        append(repeatSummary)
                                    }
                                    Text(
                                        text = subLine,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    IconButton(
                                        onClick = { onTogglePreview(alarm) },
                                        modifier = Modifier.testTag("alarm_preview_${alarm.id}"),
                                    ) {
                                        Icon(
                                            imageVector = if (isPreviewing) Icons.Default.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                                            contentDescription = if (isPreviewing) "停止" else "試聴",
                                            tint = if (isPreviewing) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                        )
                                    }
                                    Switch(
                                        checked = alarm.enabled,
                                        onCheckedChange = {
                                            onRequestNotificationPermission()
                                            onToggleAlarm(alarm)
                                        },
                                        modifier = Modifier.testTag("alarm_switch_${alarm.id}"),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

            FloatingActionButton(
                onClick = {
                    val cal = Calendar.getInstance()
                    editingAlarm = AlarmEntity(
                        hour = cal.get(Calendar.HOUR_OF_DAY),
                        minute = cal.get(Calendar.MINUTE),
                        label = "",
                        enabled = true,
                    )
                    showEditor = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(20.dp)
                    .testTag("add_alarm_fab"),
            ) {
                Icon(Icons.Default.Add, contentDescription = "アラーム追加")
            }
        }
    }

    if (showEditor && editingAlarm != null) {
        AlarmEditorSheet(
            initial = editingAlarm!!,
            use24HourFormat = use24HourFormat,
            onDismiss = { showEditor = false },
            onSave = { saved ->
                onRequestNotificationPermission()
                onSaveAlarm(saved)
                showEditor = false
            },
            onDelete = { toDelete ->
                onDeleteAlarm(toDelete)
                showEditor = false
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AlarmEditorSheet(
    initial: AlarmEntity,
    use24HourFormat: Boolean,
    onDismiss: () -> Unit,
    onSave: (AlarmEntity) -> Unit,
    onDelete: (AlarmEntity) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val timePickerState = rememberTimePickerState(
        initialHour = initial.hour,
        initialMinute = initial.minute,
        is24Hour = use24HourFormat,
    )
    var draft by remember(initial) { mutableStateOf(initial) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .align(Alignment.CenterHorizontally)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = if (initial.id == 0) "アラーム追加" else "アラーム編集",
                style = MaterialTheme.typography.titleLarge,
            )
            Spacer(modifier = Modifier.height(16.dp))

            TimePicker(state = timePickerState)

            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = draft.label,
                onValueChange = { draft = draft.copy(label = it) },
                placeholder = { Text("ラベル（例：起床、会議）") },
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("alarm_label_input"),
            )

            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "繰り返し",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.Start),
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                WEEKDAY_SHORT.forEachIndexed { dayIndex, dayName ->
                    val selected = draft.isDaySelected(dayIndex)
                    FilterChip(
                        selected = selected,
                        onClick = { draft = draft.withToggledDay(dayIndex) },
                        label = { Text(dayName, fontSize = 12.sp) },
                        shape = CircleShape,
                        modifier = Modifier.testTag("alarm_day_$dayIndex"),
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Default.Notifications, contentDescription = null)
                    Text("アラーム音", style = MaterialTheme.typography.bodyLarge)
                }
                Switch(
                    checked = draft.soundEnabled,
                    onCheckedChange = { draft = draft.copy(soundEnabled = it) },
                    modifier = Modifier.testTag("alarm_sound_switch"),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Default.Vibration, contentDescription = null)
                    Text("バイブレーション", style = MaterialTheme.typography.bodyLarge)
                }
                Switch(
                    checked = draft.vibrateEnabled,
                    onCheckedChange = { draft = draft.copy(vibrateEnabled = it) },
                    modifier = Modifier.testTag("alarm_vibrate_switch"),
                )
            }

            Spacer(modifier = Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (initial.id != 0) {
                    OutlinedButton(
                        onClick = { onDelete(initial) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("alarm_delete_button"),
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text("削除", modifier = Modifier.padding(start = 4.dp))
                    }
                } else {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("キャンセル")
                    }
                }

                Button(
                    onClick = {
                        onSave(
                            draft.copy(
                                hour = timePickerState.hour,
                                minute = timePickerState.minute,
                                enabled = true,
                            ),
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("alarm_save_button"),
                ) {
                    Text("保存")
                }
            }
        }
    }
}

private fun formatAlarmCardTime(hour: Int, minute: Int, use24HourFormat: Boolean): String {
    if (use24HourFormat) {
        return String.format(Locale.US, "%02d:%02d", hour, minute)
    }
    val amPm = if (hour < 12) "AM" else "PM"
    val h12 = (hour % 12).let { if (it == 0) 12 else it }
    return String.format(Locale.US, "%02d:%02d %s", h12, minute, amPm)
}

private fun formatRepeatSummary(mask: Int): String {
    return when (mask) {
        0 -> "1回のみ"
        0b1111111 -> "毎日"
        0b0111110 -> "平日"
        0b1000001 -> "週末"
        else -> (0..6)
            .filter { (mask and (1 shl it)) != 0 }
            .joinToString(" ") { WEEKDAY_SHORT[it] }
    }
}
