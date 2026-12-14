package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class AppLanguage(val id: String, val displayLabel: String) {
    JA("ja", "日本語"),
    EN("en", "English");

    companion object {
        fun fromId(id: String?): AppLanguage =
            entries.find { it.id == id } ?: JA
    }
}

enum class WorldClockDisplayMode(
    val id: String,
    val labelJa: String,
    val labelEn: String,
) {
    DATE("date", "日付表示", "Date"),
    DATE_AND_DIFF("date_diff", "日付＋時差", "Date & Diff"),
    TIME_ONLY("time_only", "時刻のみ", "Time Only");

    fun label(isEnglish: Boolean): String = if (isEnglish) labelEn else labelJa

    companion object {
        fun fromId(id: String?): WorldClockDisplayMode =
            entries.find { it.id == id } ?: DATE
    }
}

enum class TimeSyncSource(
    val id: String,
    val labelJa: String,
    val labelEn: String,
) {
    AUTO("auto", "自動 (優先順)", "Auto"),
    HAMUSATA("hamusata", "hamusata.f5.si", "hamusata.f5.si"),
    HAMUZON_JP("hamuzon_jp", "hamuzon-jp.f5.si", "hamuzon-jp.f5.si"),
    CUSTOM_NTP("custom_ntp", "外部 NTP", "External NTP");

    fun label(isEnglish: Boolean): String = if (isEnglish) labelEn else labelJa

    companion object {
        fun fromId(id: String?): TimeSyncSource =
            entries.find { it.id == id } ?: AUTO
    }
}

data class ClockSettings(
    val appLanguage: AppLanguage = AppLanguage.JA,
    val autoHideClockBar: Boolean = true,
    val barAutoHideSeconds: Int = 3,
    val keepScreenOn: Boolean = true,
    val use24HourFormat: Boolean = true,
    val showSeconds: Boolean = true,
    val showDate: Boolean = true,
    val burnInProtection: Boolean = true,
    val hideWorldClockModeBar: Boolean = true,
    val timerSoundEnabled: Boolean = true,
    val timerVibrateEnabled: Boolean = true,
    val clockTimeZoneId: String = "",
    val defaultAlertSoundUri: String = "",
    val defaultAlertSoundName: String = "",
    val timeSyncSource: TimeSyncSource = TimeSyncSource.AUTO,
    val customNtpDomain: String = "",
)

val DEFAULT_WORLD_CITIES = listOf(
    "Asia/Tokyo",
    "UTC",
)

private val Context.worldClockStore: DataStore<Preferences> by preferencesDataStore(name = "world_clock_prefs")

class WorldClockPreferencesRepository(private val context: Context) {
    private val keyWorldCities = stringPreferencesKey("world_cities")
    private val keyWorldDisplayMode = stringPreferencesKey("world_display_mode")
    private val keyAppLanguage = stringPreferencesKey("app_language")
    private val keyAutoHideClockBar = booleanPreferencesKey("auto_hide_clock_bar")
    private val keyBarAutoHideSeconds = intPreferencesKey("bar_auto_hide_seconds")
    private val keyKeepScreenOn = booleanPreferencesKey("keep_screen_on")
    private val keyUse24Hour = booleanPreferencesKey("use_24_hour")
    private val keyShowSeconds = booleanPreferencesKey("show_seconds")
    private val keyShowDate = booleanPreferencesKey("show_date")
    private val keyBurnInProtection = booleanPreferencesKey("burn_in_protection")
    private val keyHideWorldClockModeBar = booleanPreferencesKey("hide_world_clock_mode_bar")
    private val keyTimerSoundEnabled = booleanPreferencesKey("timer_sound_enabled")
    private val keyTimerVibrateEnabled = booleanPreferencesKey("timer_vibrate_enabled")
    private val keyClockTimeZoneId = stringPreferencesKey("clock_time_zone_id")
    private val keyDefaultAlertSoundUri = stringPreferencesKey("default_alert_sound_uri")
    private val keyDefaultAlertSoundName = stringPreferencesKey("default_alert_sound_name")
    private val keyTimeSyncSource = stringPreferencesKey("time_sync_source")
    private val keyCustomNtpDomain = stringPreferencesKey("custom_ntp_domain")

    val worldCityIdsFlow: Flow<List<String>> = context.worldClockStore.data.map { prefs ->
        val raw = prefs[keyWorldCities]
        if (raw == null) {
            DEFAULT_WORLD_CITIES
        } else if (raw.isBlank()) {
            emptyList()
        } else {
            raw.split("|").filter { it.isNotBlank() }
        }
    }

    val worldDisplayModeFlow: Flow<WorldClockDisplayMode> = context.worldClockStore.data.map { prefs ->
        WorldClockDisplayMode.fromId(prefs[keyWorldDisplayMode])
    }

    val clockSettingsFlow: Flow<ClockSettings> = context.worldClockStore.data.map { prefs ->
        readClockSettings(prefs)
    }

    suspend fun setWorldCities(cities: List<String>) {
        context.worldClockStore.edit { prefs ->
            prefs[keyWorldCities] = cities.joinToString("|")
        }
    }

    suspend fun setWorldDisplayMode(mode: WorldClockDisplayMode) {
        context.worldClockStore.edit { prefs ->
            prefs[keyWorldDisplayMode] = mode.id
        }
    }

    suspend fun updateClockSettings(transform: (ClockSettings) -> ClockSettings) {
        context.worldClockStore.edit { prefs ->
            val updated = transform(readClockSettings(prefs))
            prefs[keyAppLanguage] = updated.appLanguage.id
            prefs[keyAutoHideClockBar] = updated.autoHideClockBar
            prefs[keyBarAutoHideSeconds] = updated.barAutoHideSeconds.coerceIn(2, 15)
            prefs[keyKeepScreenOn] = updated.keepScreenOn
            prefs[keyUse24Hour] = updated.use24HourFormat
            prefs[keyShowSeconds] = updated.showSeconds
            prefs[keyShowDate] = updated.showDate
            prefs[keyBurnInProtection] = updated.burnInProtection
            prefs[keyHideWorldClockModeBar] = updated.hideWorldClockModeBar
            prefs[keyTimerSoundEnabled] = updated.timerSoundEnabled
            prefs[keyTimerVibrateEnabled] = updated.timerVibrateEnabled
            prefs[keyClockTimeZoneId] = updated.clockTimeZoneId
            prefs[keyDefaultAlertSoundUri] = updated.defaultAlertSoundUri
            prefs[keyDefaultAlertSoundName] = updated.defaultAlertSoundName
            prefs[keyTimeSyncSource] = updated.timeSyncSource.id
            prefs[keyCustomNtpDomain] = updated.customNtpDomain.trim()
        }
    }

    private fun readClockSettings(prefs: Preferences): ClockSettings = ClockSettings(
        appLanguage = AppLanguage.fromId(prefs[keyAppLanguage]),
        autoHideClockBar = prefs[keyAutoHideClockBar] ?: true,
        barAutoHideSeconds = (prefs[keyBarAutoHideSeconds] ?: 3).coerceIn(2, 15),
        keepScreenOn = prefs[keyKeepScreenOn] ?: true,
        use24HourFormat = prefs[keyUse24Hour] ?: true,
        showSeconds = prefs[keyShowSeconds] ?: true,
        showDate = prefs[keyShowDate] ?: true,
        burnInProtection = prefs[keyBurnInProtection] ?: true,
        hideWorldClockModeBar = prefs[keyHideWorldClockModeBar] ?: true,
        timerSoundEnabled = prefs[keyTimerSoundEnabled] ?: true,
        timerVibrateEnabled = prefs[keyTimerVibrateEnabled] ?: true,
        clockTimeZoneId = prefs[keyClockTimeZoneId] ?: "",
        defaultAlertSoundUri = prefs[keyDefaultAlertSoundUri] ?: "",
        defaultAlertSoundName = prefs[keyDefaultAlertSoundName] ?: "",
        timeSyncSource = TimeSyncSource.fromId(prefs[keyTimeSyncSource]),
        customNtpDomain = prefs[keyCustomNtpDomain] ?: "",
    )
}
