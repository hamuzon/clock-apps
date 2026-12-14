package com.example.ui.components

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.BuildConfig
import com.example.alarm.AlarmScheduler
import com.example.data.AppLanguage
import com.example.data.ClockSettings
import com.example.data.TimeSyncClient
import com.example.data.TimeSyncSource
import com.example.data.WorldCityCatalog
import com.example.data.WorldClockDisplayMode
import com.example.ui.LocalAppStrings
import com.example.ui.TimeSyncStatus
import com.example.ui.theme.FastestGreen
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.SlowestCoral
import java.util.Locale
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsTab(
    settings: ClockSettings,
    worldDisplayMode: WorldClockDisplayMode,
    syncStatus: TimeSyncStatus,
    previewingSoundUri: String?,
    onToggleSoundUriPreview: (String) -> Unit,
    onStopPreview: () -> Unit,
    onUpdateSettings: ((ClockSettings) -> ClockSettings) -> Unit,
    onSelectWorldDisplayMode: (WorldClockDisplayMode) -> Unit,
    onSelectTimeSyncSource: (TimeSyncSource) -> Unit,
    onSaveCustomNtpDomain: (String) -> Unit,
    onResyncNow: () -> Unit,
    onResetSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val s = LocalAppStrings.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    fun checkFullScreenIntent(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.canUseFullScreenIntent()
        } else {
            true
        }
    }

    var canExactAlarm by remember { mutableStateOf(AlarmScheduler.canScheduleExactAlarms(context)) }
    var canFullScreenAlarm by remember { mutableStateOf(checkFullScreenIntent()) }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                canExactAlarm = AlarmScheduler.canScheduleExactAlarms(context)
                canFullScreenAlarm = checkFullScreenIntent()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var showClockZoneSheet by remember { mutableStateOf(false) }
    var showDefaultSoundSheet by remember { mutableStateOf(false) }
    var customDomainInput by remember(settings.customNtpDomain) {
        mutableStateOf(settings.customNtpDomain)
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        val isWideLandscape = maxWidth >= 540.dp && maxWidth > maxHeight

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = if (isWideLandscape) 1040.dp else 640.dp)
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (isWideLandscape) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = s.settingsTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = s.settingsSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(start = 16.dp),
                    )
                }
            } else {
                Text(
                    text = s.settingsTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = s.settingsSubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                )
            }

            Spacer(modifier = Modifier.height(if (isWideLandscape) 14.dp else 18.dp))

            if (isWideLandscape) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        SettingsLanguageSection(
                            settings = settings,
                            onUpdateSettings = onUpdateSettings,
                        )
                        SettingsClockBarSection(
                            settings = settings,
                            onUpdateSettings = onUpdateSettings,
                        )
                        SettingsFormatSection(
                            settings = settings,
                            onUpdateSettings = onUpdateSettings,
                            onOpenClockZoneSheet = { showClockZoneSheet = true },
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        SettingsWorldSection(
                            settings = settings,
                            worldDisplayMode = worldDisplayMode,
                            onSelectWorldDisplayMode = onSelectWorldDisplayMode,
                            onUpdateSettings = onUpdateSettings,
                        )
                        SettingsTimerAlarmSection(
                            settings = settings,
                            canExactAlarm = canExactAlarm,
                            canFullScreenAlarm = canFullScreenAlarm,
                            onUpdateSettings = onUpdateSettings,
                            onOpenDefaultSoundSheet = { showDefaultSoundSheet = true },
                        )
                        SettingsSyncSection(
                            settings = settings,
                            syncStatus = syncStatus,
                            customDomainInput = customDomainInput,
                            onCustomDomainChange = { customDomainInput = it },
                            onSelectTimeSyncSource = onSelectTimeSyncSource,
                            onSaveCustomNtpDomain = onSaveCustomNtpDomain,
                            onResyncNow = onResyncNow,
                        )
                        SettingsInfoSection(
                            onResetSettings = onResetSettings,
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    SettingsLanguageSection(
                        settings = settings,
                        onUpdateSettings = onUpdateSettings,
                    )
                    SettingsClockBarSection(
                        settings = settings,
                        onUpdateSettings = onUpdateSettings,
                    )
                    SettingsFormatSection(
                        settings = settings,
                        onUpdateSettings = onUpdateSettings,
                        onOpenClockZoneSheet = { showClockZoneSheet = true },
                    )
                    SettingsWorldSection(
                        settings = settings,
                        worldDisplayMode = worldDisplayMode,
                        onSelectWorldDisplayMode = onSelectWorldDisplayMode,
                        onUpdateSettings = onUpdateSettings,
                    )
                    SettingsTimerAlarmSection(
                        settings = settings,
                        canExactAlarm = canExactAlarm,
                        canFullScreenAlarm = canFullScreenAlarm,
                        onUpdateSettings = onUpdateSettings,
                        onOpenDefaultSoundSheet = { showDefaultSoundSheet = true },
                    )
                    SettingsSyncSection(
                        settings = settings,
                        syncStatus = syncStatus,
                        customDomainInput = customDomainInput,
                        onCustomDomainChange = { customDomainInput = it },
                        onSelectTimeSyncSource = onSelectTimeSyncSource,
                        onSaveCustomNtpDomain = onSaveCustomNtpDomain,
                        onResyncNow = onResyncNow,
                    )
                    SettingsInfoSection(
                        onResetSettings = onResetSettings,
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showDefaultSoundSheet) {
        AlarmSoundPickerSheet(
            currentSoundEnabled = true,
            currentSoundUri = settings.defaultAlertSoundUri,
            currentSoundName = settings.defaultAlertSoundName,
            allowSilentOption = false,
            previewingSoundUri = previewingSoundUri,
            onTogglePreviewUri = onToggleSoundUriPreview,
            onStopPreview = onStopPreview,
            onSelectSound = { _, uri, title ->
                onUpdateSettings {
                    it.copy(
                        defaultAlertSoundUri = uri,
                        defaultAlertSoundName = title,
                    )
                }
            },
            onDismiss = { showDefaultSoundSheet = false },
        )
    }

    if (showClockZoneSheet) {
        ClockTimeZonePickerSheet(
            currentZoneId = settings.clockTimeZoneId,
            use24HourFormat = settings.use24HourFormat,
            nowMs = System.currentTimeMillis(),
            onSelectZoneId = { zoneId ->
                onUpdateSettings { it.copy(clockTimeZoneId = zoneId) }
            },
            onDismiss = { showClockZoneSheet = false },
        )
    }
}

@Composable
private fun SettingsLanguageSection(
    settings: ClockSettings,
    onUpdateSettings: ((ClockSettings) -> ClockSettings) -> Unit,
) {
    val s = LocalAppStrings.current
    Column(modifier = Modifier.fillMaxWidth()) {
        SettingsSectionTitle(s.settingsSectionLanguage)
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth(),
        ) {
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
                    GoogleSymbolIcon(
                        symbol = GoogleSymbols.Language,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        size = 22.dp,
                    )
                    Column {
                        Text(
                            text = s.settingsLanguageTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = s.settingsLanguageSubtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                val languages = AppLanguage.entries
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    languages.forEachIndexed { index, lang ->
                        SegmentedButton(
                            selected = settings.appLanguage == lang,
                            onClick = {
                                onUpdateSettings { it.copy(appLanguage = lang) }
                            },
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = languages.size,
                            ),
                            modifier = Modifier.testTag("settings_language_${lang.id}"),
                        ) {
                            Text(text = lang.displayLabel, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsClockBarSection(
    settings: ClockSettings,
    onUpdateSettings: ((ClockSettings) -> ClockSettings) -> Unit,
) {
    val s = LocalAppStrings.current
    Column(modifier = Modifier.fillMaxWidth()) {
        SettingsSectionTitle(s.settingsSectionClockBar)
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                SettingsSwitchRow(
                    symbol = GoogleSymbols.VisibilityOff,
                    title = s.settingsAutoHideTitle,
                    subtitle = s.settingsAutoHideSubtitle,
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
                            text = s.settingsBarDelayTitle,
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
                                    Text(s.settingsSecondsSuffix(sec))
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = OutlineSubtle.copy(alpha = 0.5f))

                SettingsSwitchRow(
                    symbol = GoogleSymbols.BrightnessHigh,
                    title = s.settingsKeepScreenOnTitle,
                    subtitle = s.settingsKeepScreenOnSubtitle,
                    checked = settings.keepScreenOn,
                    onCheckedChange = { enabled ->
                        onUpdateSettings { it.copy(keepScreenOn = enabled) }
                    },
                    testTag = "settings_keep_screen_on",
                )

                HorizontalDivider(color = OutlineSubtle.copy(alpha = 0.5f))

                SettingsSwitchRow(
                    symbol = GoogleSymbols.DisplaySettings,
                    title = s.settingsBurnInTitle,
                    subtitle = s.settingsBurnInSubtitle,
                    checked = settings.burnInProtection,
                    onCheckedChange = { enabled ->
                        onUpdateSettings { it.copy(burnInProtection = enabled) }
                    },
                    testTag = "settings_burn_in_protection",
                )
            }
        }
    }
}

@Composable
private fun SettingsFormatSection(
    settings: ClockSettings,
    onUpdateSettings: ((ClockSettings) -> ClockSettings) -> Unit,
    onOpenClockZoneSheet: () -> Unit,
) {
    val s = LocalAppStrings.current
    Column(modifier = Modifier.fillMaxWidth()) {
        SettingsSectionTitle(s.settingsSectionFormat)
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                SettingsSwitchRow(
                    symbol = GoogleSymbols.Schedule,
                    title = s.settings24HourTitle,
                    subtitle = if (settings.use24HourFormat) {
                        if (s.isEnglish) "e.g. 14:30:05" else "例: 14:30:05"
                    } else {
                        if (s.isEnglish) "e.g. 02:30:05 PM" else "例: 02:30:05"
                    },
                    checked = settings.use24HourFormat,
                    onCheckedChange = { enabled ->
                        onUpdateSettings { it.copy(use24HourFormat = enabled) }
                    },
                    testTag = "settings_24_hour",
                )

                HorizontalDivider(color = OutlineSubtle.copy(alpha = 0.5f))

                SettingsSwitchRow(
                    symbol = GoogleSymbols.Timer,
                    title = s.settingsShowSecondsTitle,
                    subtitle = s.settingsShowSecondsSubtitle,
                    checked = settings.showSeconds,
                    onCheckedChange = { enabled ->
                        onUpdateSettings { it.copy(showSeconds = enabled) }
                    },
                    testTag = "settings_show_seconds",
                )

                HorizontalDivider(color = OutlineSubtle.copy(alpha = 0.5f))

                SettingsSwitchRow(
                    symbol = GoogleSymbols.CalendarToday,
                    title = s.settingsShowDateTitle,
                    subtitle = s.settingsShowDateSubtitle,
                    checked = settings.showDate,
                    onCheckedChange = { enabled ->
                        onUpdateSettings { it.copy(showDate = enabled) }
                    },
                    testTag = "settings_show_date",
                )

                HorizontalDivider(color = OutlineSubtle.copy(alpha = 0.5f))

                val activeClockTz = WorldCityCatalog.getTimeZone(settings.clockTimeZoneId)
                val clockZoneSummary = if (settings.clockTimeZoneId.isBlank()) {
                    "${s.settingsClockTimezoneAutoPrefix}: ${activeClockTz.id})"
                } else {
                    val info = WorldCityCatalog.findByZoneId(settings.clockTimeZoneId)
                    "${info.displayName(s.isEnglish)} (${settings.clockTimeZoneId})"
                }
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
                        GoogleSymbolIcon(
                            symbol = GoogleSymbols.Language,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            size = 22.dp,
                        )
                        Column {
                            Text(
                                text = s.settingsClockTimezoneTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = clockZoneSummary,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    TextButton(
                        onClick = onOpenClockZoneSheet,
                        modifier = Modifier.testTag("settings_clock_timezone_button"),
                    ) {
                        Text(s.settingsChangeButton)
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsWorldSection(
    settings: ClockSettings,
    worldDisplayMode: WorldClockDisplayMode,
    onSelectWorldDisplayMode: (WorldClockDisplayMode) -> Unit,
    onUpdateSettings: ((ClockSettings) -> ClockSettings) -> Unit,
) {
    val s = LocalAppStrings.current
    Column(modifier = Modifier.fillMaxWidth()) {
        SettingsSectionTitle(s.settingsSectionWorld)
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
                        GoogleSymbolIcon(
                            symbol = GoogleSymbols.Public,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            size = 22.dp,
                        )
                        Column {
                            Text(
                                text = s.settingsWorldModeTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = s.settingsWorldModeSubtitle,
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
                                Text(text = mode.label(s.isEnglish), maxLines = 1)
                            }
                        }
                    }
                }

                HorizontalDivider(color = OutlineSubtle.copy(alpha = 0.5f))

                SettingsSwitchRow(
                    symbol = GoogleSymbols.VisibilityOff,
                    title = s.settingsHideWorldModeBarTitle,
                    subtitle = s.settingsHideWorldModeBarSubtitle,
                    checked = settings.hideWorldClockModeBar,
                    onCheckedChange = { hidden ->
                        onUpdateSettings { it.copy(hideWorldClockModeBar = hidden) }
                    },
                    testTag = "settings_hide_world_mode_bar",
                )
            }
        }
    }
}

@Composable
private fun SettingsTimerAlarmSection(
    settings: ClockSettings,
    canExactAlarm: Boolean,
    canFullScreenAlarm: Boolean,
    onUpdateSettings: ((ClockSettings) -> ClockSettings) -> Unit,
    onOpenDefaultSoundSheet: () -> Unit,
) {
    val s = LocalAppStrings.current
    val context = LocalContext.current
    Column(modifier = Modifier.fillMaxWidth()) {
        SettingsSectionTitle(s.settingsSectionTimerAlarm)
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                SettingsSwitchRow(
                    symbol = GoogleSymbols.VolumeUp,
                    title = s.settingsTimerSoundTitle,
                    subtitle = s.settingsTimerSoundSubtitle,
                    checked = settings.timerSoundEnabled,
                    onCheckedChange = { enabled ->
                        onUpdateSettings { it.copy(timerSoundEnabled = enabled) }
                    },
                    testTag = "settings_timer_sound",
                )

                HorizontalDivider(color = OutlineSubtle.copy(alpha = 0.5f))

                SettingsSwitchRow(
                    symbol = GoogleSymbols.MobileVibrate,
                    title = s.settingsTimerVibrateTitle,
                    subtitle = s.settingsTimerVibrateSubtitle,
                    checked = settings.timerVibrateEnabled,
                    onCheckedChange = { enabled ->
                        onUpdateSettings { it.copy(timerVibrateEnabled = enabled) }
                    },
                    testTag = "settings_timer_vibrate",
                )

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
                        GoogleSymbolIcon(
                            symbol = GoogleSymbols.MusicNote,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            size = 22.dp,
                        )
                        Column {
                            Text(
                                text = s.settingsDefaultAlertSoundTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = settings.defaultAlertSoundName.ifBlank { s.alarmDefaultSound },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    TextButton(
                        onClick = onOpenDefaultSoundSheet,
                        modifier = Modifier.testTag("settings_default_sound_button"),
                    ) {
                        Text(s.settingsChangeButton)
                    }
                }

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
                            GoogleSymbolIcon(
                                symbol = GoogleSymbols.Alarm,
                                contentDescription = null,
                                tint = if (canExactAlarm) FastestGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                size = 22.dp,
                            )
                            Column {
                                Text(
                                    text = s.settingsExactAlarmTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = if (canExactAlarm) s.settingsExactAlarmGranted else s.settingsExactAlarmDenied,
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
                            Text(if (canExactAlarm) s.settingsCheckButton else s.settingsAllowButton)
                        }
                    }
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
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
                            GoogleSymbolIcon(
                                symbol = GoogleSymbols.NotificationsActive,
                                contentDescription = null,
                                tint = if (canFullScreenAlarm) FastestGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                size = 22.dp,
                            )
                            Column {
                                Text(
                                    text = s.settingsFullScreenAlarmTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = if (canFullScreenAlarm) s.settingsFullScreenAlarmGranted else s.settingsFullScreenAlarmDenied,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        TextButton(
                            onClick = {
                                val intent = Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT).apply {
                                    data = Uri.parse("package:${context.packageName}")
                                }
                                runCatching { context.startActivity(intent) }
                            },
                            modifier = Modifier.testTag("settings_fullscreen_alarm_button"),
                        ) {
                            Text(if (canFullScreenAlarm) s.settingsCheckButton else s.settingsAllowButton)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SettingsSyncSection(
    settings: ClockSettings,
    syncStatus: TimeSyncStatus,
    customDomainInput: String,
    onCustomDomainChange: (String) -> Unit,
    onSelectTimeSyncSource: (TimeSyncSource) -> Unit,
    onSaveCustomNtpDomain: (String) -> Unit,
    onResyncNow: () -> Unit,
) {
    val s = LocalAppStrings.current
    Column(modifier = Modifier.fillMaxWidth()) {
        SettingsSectionTitle(s.settingsSectionSync)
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
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        GoogleSymbolIcon(
                            symbol = if (syncStatus.synced) GoogleSymbols.CheckCircle else GoogleSymbols.Sync,
                            contentDescription = null,
                            tint = if (syncStatus.synced) FastestGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                            size = 24.dp,
                        )
                        Column {
                            Text(
                                text = when {
                                    syncStatus.isSyncing -> s.settingsSyncing
                                    syncStatus.synced -> s.settingsSynced
                                    else -> s.settingsSyncDeviceTime
                                },
                                style = MaterialTheme.typography.titleMedium,
                            )
                            val hostLabel = syncStatus.endpointUrl
                                ?.removePrefix("https://")
                                ?.removePrefix("http://")
                                ?: when (settings.timeSyncSource) {
                                    TimeSyncSource.AUTO -> "api-time.hamusata.f5.si / hamuzon-jp.f5.si"
                                    TimeSyncSource.HAMUSATA -> "api-time.hamusata.f5.si"
                                    TimeSyncSource.HAMUZON_JP -> "api-time.hamuzon-jp.f5.si"
                                    TimeSyncSource.CUSTOM_NTP -> settings.customNtpDomain.ifBlank { s.settingsCustomNtpPlaceholder }
                                }
                            val endpointSummary = if (syncStatus.colo != null) "$hostLabel (${syncStatus.colo})" else hostLabel
                            Text(
                                text = endpointSummary,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (!syncStatus.isSyncing && !syncStatus.synced && !syncStatus.errorMessage.isNullOrBlank()) {
                                Text(
                                    text = "${s.settingsSyncFailedPrefix}: ${syncStatus.errorMessage}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SlowestCoral,
                                    modifier = Modifier.padding(top = 2.dp),
                                )
                            }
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
                        text = s.settingsLastSync(lastSyncTime, offsetLabel),
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                HorizontalDivider(color = OutlineSubtle.copy(alpha = 0.45f))

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = s.settingsSyncSourceTitle,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        TimeSyncSource.entries.forEach { source ->
                            FilterChip(
                                selected = settings.timeSyncSource == source,
                                onClick = { onSelectTimeSyncSource(source) },
                                label = { Text(source.label(s.isEnglish)) },
                                modifier = Modifier.testTag("settings_sync_source_${source.id}"),
                            )
                        }
                    }
                }

                AnimatedVisibility(visible = settings.timeSyncSource == TimeSyncSource.CUSTOM_NTP) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = customDomainInput,
                            onValueChange = onCustomDomainChange,
                            label = { Text(s.settingsCustomNtpLabel) },
                            placeholder = { Text(s.settingsCustomNtpPlaceholder) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    if (customDomainInput.isNotBlank() && !syncStatus.isSyncing) {
                                        onSaveCustomNtpDomain(customDomainInput)
                                    }
                                },
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_custom_ntp_input"),
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            TimeSyncClient.suggestedExternalNtpDomains.forEach { domain ->
                                SuggestionChip(
                                    onClick = {
                                        onCustomDomainChange(domain)
                                        onSaveCustomNtpDomain(domain)
                                    },
                                    label = { Text(domain) },
                                )
                            }
                        }

                        Button(
                            onClick = { onSaveCustomNtpDomain(customDomainInput) },
                            enabled = customDomainInput.isNotBlank() && !syncStatus.isSyncing,
                            shape = CircleShape,
                            modifier = Modifier
                                .align(Alignment.End)
                                .testTag("settings_custom_ntp_apply"),
                        ) {
                            Text(s.settingsCustomNtpApply)
                        }
                    }
                }

                FilledTonalButton(
                    onClick = onResyncNow,
                    enabled = !syncStatus.isSyncing,
                    shape = CircleShape,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .testTag("settings_resync_button"),
                ) {
                    GoogleSymbolIcon(
                        symbol = GoogleSymbols.Sync,
                        contentDescription = null,
                        size = 18.dp,
                    )
                    Text(
                        text = s.settingsResyncNow,
                        modifier = Modifier.padding(start = 6.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsInfoSection(
    onResetSettings: () -> Unit,
) {
    val s = LocalAppStrings.current
    Column(modifier = Modifier.fillMaxWidth()) {
        SettingsSectionTitle(s.settingsSectionInfo)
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
                    GoogleSymbolIcon(
                        symbol = GoogleSymbols.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        size = 24.dp,
                    )
                    Column {
                        Text(
                            text = "hamu-clock (${BuildConfig.APPLICATION_ID})",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = s.settingsVersionLabel(BuildConfig.APP_VERSION_NAME),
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
                    GoogleSymbolIcon(
                        symbol = GoogleSymbols.SettingsBackupRestore,
                        contentDescription = null,
                        size = 18.dp,
                    )
                    Text(
                        text = s.settingsResetDefaults,
                        modifier = Modifier.padding(start = 6.dp),
                    )
                }
            }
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
        textAlign = TextAlign.Start,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp)
            .padding(bottom = 6.dp),
    )
}

@Composable
private fun SettingsSwitchRow(
    symbol: String,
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
            GoogleSymbolIcon(
                symbol = symbol,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                size = 22.dp,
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
