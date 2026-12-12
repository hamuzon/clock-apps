package com.example.ui.components

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.BrightnessHigh
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.ScreenLockPortrait
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.alarm.AlarmScheduler
import com.example.data.ClockSettings
import com.example.data.WorldCityCatalog
import com.example.data.WorldClockDisplayMode
import com.example.ui.TimeSyncStatus
import com.example.ui.theme.FastestGreen
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OutlineSubtle
import java.util.Locale
import java.util.TimeZone

@Composable
fun SettingsTab(
    settings: ClockSettings,
    worldDisplayMode: WorldClockDisplayMode,
    syncStatus: TimeSyncStatus,
    onUpdateSettings: ((ClockSettings) -> ClockSettings) -> Unit,
    onSelectWorldDisplayMode: (WorldClockDisplayMode) -> Unit,
    onResyncNow: () -> Unit,
    onResetSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val canExactAlarm = AlarmScheduler.canScheduleExactAlarms(context)

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "設定",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                text = "表示・世界時計・タイマー・同期設定をまとめて管理",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
            )

            Spacer(modifier = Modifier.height(18.dp))

            SettingsSectionTitle("時計画面とバー表示")
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SettingsSwitchRow(
                        icon = Icons.Default.VisibilityOff,
                        title = "下のバーを自動で隠す",
                        subtitle = "初期表示ではバーを隠し、タップで数秒間表示します",
                        checked = settings.autoHideClockBar,
                        onCheckedChange = { enabled ->
                            onUpdateSettings { it.copy(autoHideClockBar = enabled) }
                        },
                        testTag = "settings_auto_hide_bar",
                    )

                    AnimatedVisibility(visible = settings.autoHideClockBar) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                        ) {
                            Text(
                                text = "タップ時のバー表示時間",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 8.dp),
                            )
                            val durations = listOf(3, 5, 8)
                            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                durations.forEachIndexed { index, sec ->
                                    SegmentedButton(
                                        selected = settings.barAutoHideSeconds == sec,
                                        onClick = {
                                            onUpdateSettings { it.copy(barAutoHideSeconds = sec) }
                                        },
                                        shape = SegmentedButtonDefaults.itemShape(
                                            index = index,
                                            count = durations.size,
                                        ),
                                        modifier = Modifier.testTag("settings_bar_delay_$sec"),
                                    ) {
                                        Text("${sec}秒")
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = OutlineSubtle.copy(alpha = 0.5f))

                    SettingsSwitchRow(
                        icon = Icons.Default.BrightnessHigh,
                        title = "常時点灯（スリープ防止）",
                        subtitle = "時計画面を表示している間は画面を消灯しません",
                        checked = settings.keepScreenOn,
                        onCheckedChange = { enabled ->
                            onUpdateSettings { it.copy(keepScreenOn = enabled) }
                        },
                        testTag = "settings_keep_screen_on",
                    )

                    HorizontalDivider(color = OutlineSubtle.copy(alpha = 0.5f))

                    SettingsSwitchRow(
                        icon = Icons.Default.ScreenLockPortrait,
                        title = "OLED焼き付き防止シフト",
                        subtitle = "1分ごとに表示位置をわずかに移動させます",
                        checked = settings.burnInProtection,
                        onCheckedChange = { enabled ->
                            onUpdateSettings { it.copy(burnInProtection = enabled) }
                        },
                        testTag = "settings_burn_in_protection",
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            SettingsSectionTitle("時刻フォーマット")
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SettingsSwitchRow(
                        icon = Icons.Default.Schedule,
                        title = "24時間表記",
                        subtitle = if (settings.use24HourFormat) "例: 14:30:05" else "例: 02:30:05",
                        checked = settings.use24HourFormat,
                        onCheckedChange = { enabled ->
                            onUpdateSettings { it.copy(use24HourFormat = enabled) }
                        },
                        testTag = "settings_24_hour",
                    )

                    HorizontalDivider(color = OutlineSubtle.copy(alpha = 0.5f))

                    SettingsSwitchRow(
                        icon = Icons.Default.Timer,
                        title = "秒を表示",
                        subtitle = "時:分:秒 までリアルタイム表示します",
                        checked = settings.showSeconds,
                        onCheckedChange = { enabled ->
                            onUpdateSettings { it.copy(showSeconds = enabled) }
                        },
                        testTag = "settings_show_seconds",
                    )

                    HorizontalDivider(color = OutlineSubtle.copy(alpha = 0.5f))

                    SettingsSwitchRow(
                        icon = Icons.Default.CalendarToday,
                        title = "日付を表示",
                        subtitle = "時計の下に YY/MM/DD の日付を表示します",
                        checked = settings.showDate,
                        onCheckedChange = { enabled ->
                            onUpdateSettings { it.copy(showDate = enabled) }
                        },
                        testTag = "settings_show_date",
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            SettingsSectionTitle("世界時計設定")
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(bottom = 10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Public,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp),
                            )
                            Column {
                                Text(
                                    text = "世界時計の表示項目",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "日付・時差・時刻のみから選択します",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        val modes = WorldClockDisplayMode.entries
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            modes.forEachIndexed { index, mode ->
                                SegmentedButton(
                                    selected = worldDisplayMode == mode,
                                    onClick = { onSelectWorldDisplayMode(mode) },
                                    shape = SegmentedButtonDefaults.itemShape(
                                        index = index,
                                        count = modes.size,
                                    ),
                                    modifier = Modifier.testTag("settings_world_mode_${mode.id}"),
                                ) {
                                    Text(text = mode.labelJa, maxLines = 1)
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = OutlineSubtle.copy(alpha = 0.5f))

                    SettingsSwitchRow(
                        icon = Icons.Default.VisibilityOff,
                        title = "世界時計下に表示切替を出さない",
                        subtitle = "世界時計画面には都市リストと追加ボタンのみ表示します",
                        checked = settings.hideWorldClockModeBar,
                        onCheckedChange = { hidden ->
                            onUpdateSettings { it.copy(hideWorldClockModeBar = hidden) }
                        },
                        testTag = "settings_hide_world_mode_bar",
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            SettingsSectionTitle("タイマー・アラーム設定")
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SettingsSwitchRow(
                        icon = Icons.AutoMirrored.Filled.VolumeUp,
                        title = "タイマー終了音",
                        subtitle = "タイマー終了時にアラート音を鳴らします",
                        checked = settings.timerSoundEnabled,
                        onCheckedChange = { enabled ->
                            onUpdateSettings { it.copy(timerSoundEnabled = enabled) }
                        },
                        testTag = "settings_timer_sound",
                    )

                    HorizontalDivider(color = OutlineSubtle.copy(alpha = 0.5f))

                    SettingsSwitchRow(
                        icon = Icons.Default.Vibration,
                        title = "タイマーバイブレーション",
                        subtitle = "タイマー終了時に振動でお知らせします",
                        checked = settings.timerVibrateEnabled,
                        onCheckedChange = { enabled ->
                            onUpdateSettings { it.copy(timerVibrateEnabled = enabled) }
                        },
                        testTag = "settings_timer_vibrate",
                    )

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        HorizontalDivider(color = OutlineSubtle.copy(alpha = 0.5f))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 12.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Alarm,
                                    contentDescription = null,
                                    tint = if (canExactAlarm) FastestGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(22.dp),
                                )
                                Column {
                                    Text(
                                        text = "正確なアラーム権限",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = if (canExactAlarm) "許可済み" else "未許可（正確な時刻鳴動に推奨）",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            TextButton(
                                onClick = {
                                    val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                        data = Uri.parse("package:${context.packageName}")
                                    }
                                    runCatching { context.startActivity(intent) }
                                },
                                modifier = Modifier.testTag("settings_exact_alarm_button"),
                            ) {
                                Text(if (canExactAlarm) "確認" else "許可")
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            SettingsSectionTitle("オンライン時刻同期")
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = if (syncStatus.synced) Icons.Default.CheckCircle else Icons.Default.Sync,
                                contentDescription = null,
                                tint = if (syncStatus.synced) FastestGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Column {
                                Text(
                                    text = when {
                                        syncStatus.isSyncing -> "同期中..."
                                        syncStatus.synced -> "サーバー時刻と同期済み"
                                        else -> "端末時刻を使用中"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Text(
                                    text = syncStatus.endpointUrl?.removePrefix("https://") ?: "api-time.hamusata.f5.si",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        if (syncStatus.isSyncing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.dp,
                            )
                        }
                    }

                    if (syncStatus.synced && syncStatus.lastSyncEpochMs != null) {
                        val lastSyncTime = WorldCityCatalog.formatTime(
                            epochMillis = syncStatus.lastSyncEpochMs,
                            tz = TimeZone.getDefault(),
                            showSeconds = true,
                            use24Hour = settings.use24HourFormat,
                        )
                        val offsetLabel = String.format(
                            Locale.US,
                            "%+d ms",
                            syncStatus.offsetMs,
                        )
                        Text(
                            text = "最終同期 $lastSyncTime  •  補正値 $offsetLabel",
                            fontFamily = JetBrainsMonoFontFamily,
                            style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    FilledTonalButton(
                        onClick = onResyncNow,
                        enabled = !syncStatus.isSyncing,
                        shape = CircleShape,
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .testTag("settings_resync_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Sync,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "今すぐ再同期",
                            modifier = Modifier.padding(start = 6.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            SettingsSectionTitle("アプリ情報")
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Column {
                            Text(
                                text = "hamu-clock (${BuildConfig.APPLICATION_ID})",
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = "バージョン ${BuildConfig.VERSION_NAME}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onResetSettings,
                        shape = CircleShape,
                        modifier = Modifier.testTag("settings_reset_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Restore,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "初期設定に戻す",
                            modifier = Modifier.padding(start = 6.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SettingsSectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp),
    )
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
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
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
        )
    }
}
