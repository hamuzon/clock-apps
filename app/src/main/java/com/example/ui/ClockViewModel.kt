package com.example.ui

import android.app.Application
import android.app.PendingIntent
import android.content.Intent
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.alarm.ActiveAlarmRingController
import com.example.alarm.ActiveTimerAlertController
import com.example.alarm.AlarmNotificationHelper
import com.example.alarm.AlarmReceiver
import com.example.alarm.AlarmScheduler
import com.example.alarm.AlertSoundPlayer
import com.example.data.AlarmEntity
import com.example.data.AppLanguage
import com.example.data.ClockDatabase
import com.example.data.ClockSettings
import com.example.data.DEFAULT_WORLD_CITIES
import com.example.data.TimeSyncClient
import com.example.data.WorldClockDisplayMode
import com.example.data.WorldClockPreferencesRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import com.example.data.TimeSyncSource

enum class TimerPhase {
    IDLE,
    RUNNING,
    PAUSED,
    FINISHED,
}

data class TimerItemState(
    val id: Int,
    val label: String = "",
    val totalDurationMs: Long,
    val remainingMs: Long,
    val phase: TimerPhase = TimerPhase.RUNNING,
    val expectedEndEpochMs: Long? = null,
    val deadlineElapsedMs: Long = 0L,
) {
    val progress: Float
        get() = if (totalDurationMs <= 0L) 0f else (remainingMs.toFloat() / totalDurationMs.toFloat()).coerceIn(0f, 1f)
}

data class MultiTimerUiState(
    val timers: List<TimerItemState> = emptyList(),
    val showAddPad: Boolean = true,
    /** Up to 6 digits representing HHMMSS entered on the numpad, e.g. "500" -> 00h 05m 00s */
    val rawDigits: String = "500",
    val pendingDurationMs: Long = 5 * 60_000L,
) {
    val paddedSixDigits: String
        get() = rawDigits.padStart(6, '0')
    val inputHours: Int
        get() = paddedSixDigits.substring(0, 2).toIntOrNull() ?: 0
    val inputMinutes: Int
        get() = paddedSixDigits.substring(2, 4).toIntOrNull() ?: 0
    val inputSeconds: Int
        get() = paddedSixDigits.substring(4, 6).toIntOrNull() ?: 0
}

data class LapRecord(
    val lapNumber: Int,
    val lapDurationMs: Long,
    val totalElapsedMs: Long,
)

data class StopwatchUiState(
    val elapsedMs: Long = 0L,
    val isRunning: Boolean = false,
    val laps: List<LapRecord> = emptyList(),
)

data class TimeSyncStatus(
    val synced: Boolean = false,
    val isSyncing: Boolean = false,
    val endpointUrl: String? = null,
    val offsetMs: Long = 0L,
    val lastSyncEpochMs: Long? = null,
    val colo: String? = null,
    val errorMessage: String? = null,
)

class ClockViewModel(application: Application) : AndroidViewModel(application) {

    private val worldRepo = WorldClockPreferencesRepository(application)
    private val alarmDao = ClockDatabase.getInstance(application).alarmDao()
    private val soundPlayer = AlertSoundPlayer(application)

    @Volatile
    private var synced: Boolean = false

    @Volatile
    private var anchorServerEpochMs: Long = 0L

    @Volatile
    private var anchorElapsedMs: Long = 0L

    val worldCityIds: StateFlow<List<String>> = worldRepo.worldCityIdsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DEFAULT_WORLD_CITIES,
    )

    val worldDisplayMode: StateFlow<WorldClockDisplayMode> = worldRepo.worldDisplayModeFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = WorldClockDisplayMode.DATE,
    )

    val clockSettings: StateFlow<ClockSettings> = worldRepo.clockSettingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ClockSettings(),
    )

    val alarms: StateFlow<List<AlarmEntity>> = alarmDao.observeAll().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    private val _nowMillis = MutableStateFlow(System.currentTimeMillis())
    val nowMillis: StateFlow<Long> = _nowMillis.asStateFlow()

    private val _syncStatus = MutableStateFlow(TimeSyncStatus())
    val syncStatus: StateFlow<TimeSyncStatus> = _syncStatus.asStateFlow()

    private val _multiTimerState = MutableStateFlow(MultiTimerUiState())
    val multiTimerState: StateFlow<MultiTimerUiState> = _multiTimerState.asStateFlow()

    private val _stopwatchState = MutableStateFlow(StopwatchUiState())
    val stopwatchState: StateFlow<StopwatchUiState> = _stopwatchState.asStateFlow()

    private val _previewingAlarmId = MutableStateFlow<Int?>(null)
    val previewingAlarmId: StateFlow<Int?> = _previewingAlarmId.asStateFlow()

    private val _previewingSoundUri = MutableStateFlow<String?>(null)
    val previewingSoundUri: StateFlow<String?> = _previewingSoundUri.asStateFlow()

    private var timerJob: Job? = null
    private var nextTimerId: Int = 1

    private var stopwatchJob: Job? = null
    private var stopwatchAccumulatedMs: Long = 0L
    private var stopwatchLastStartElapsedMs: Long = 0L

    init {
        viewModelScope.launch {
            while (isActive) {
                val now = currentEpochMillis()
                _nowMillis.value = now
                val millisToNextSecond = 1000L - (now % 1000L)
                delay(millisToNextSecond.coerceIn(16L, 1000L))
            }
        }
        viewModelScope.launch {
            ActiveTimerAlertController.stopRequests.collect { notificationId ->
                val timerId = notificationId - 9000
                if (timerId > 0) {
                    stopTimerAlert(timerId)
                } else {
                    soundPlayer.stopAlert()
                }
            }
        }
        viewModelScope.launch {
            performSync()
            while (isActive) {
                val now = currentEpochMillis()
                val delayMs = TimeSyncClient.SYNC_INTERVAL_MS - (now % TimeSyncClient.SYNC_INTERVAL_MS)
                delay(delayMs.coerceAtLeast(1_000L))
                performSync()
            }
        }
    }

    fun currentEpochMillis(): Long {
        return if (synced) {
            anchorServerEpochMs + (SystemClock.elapsedRealtime() - anchorElapsedMs)
        } else {
            System.currentTimeMillis()
        }
    }

    private suspend fun performSync(
        overrideSource: TimeSyncSource? = null,
        overrideCustomDomain: String? = null,
    ) {
        val currentSettings = worldRepo.clockSettingsFlow.first()
        val source = overrideSource ?: currentSettings.timeSyncSource
        val customDomain = overrideCustomDomain ?: currentSettings.customNtpDomain

        _syncStatus.update { it.copy(isSyncing = true, errorMessage = null) }
        val result = TimeSyncClient.syncTime(source = source, customDomain = customDomain)
        if (result.success) {
            anchorServerEpochMs = result.anchorServerEpochMs
            anchorElapsedMs = result.anchorElapsedMs
            synced = true
            _nowMillis.value = currentEpochMillis()
            _syncStatus.value = TimeSyncStatus(
                synced = true,
                isSyncing = false,
                endpointUrl = result.endpointUrl,
                offsetMs = result.offsetMs,
                lastSyncEpochMs = result.syncedAtEpochMs,
                colo = result.colo,
                errorMessage = null,
            )
        } else {
            synced = false
            _syncStatus.value = TimeSyncStatus(
                synced = false,
                isSyncing = false,
                endpointUrl = null,
                offsetMs = 0L,
                lastSyncEpochMs = null,
                colo = null,
                errorMessage = result.errorMessage,
            )
        }
    }

    // --- Settings ---
    fun updateClockSettings(transform: (ClockSettings) -> ClockSettings) {
        viewModelScope.launch {
            worldRepo.updateClockSettings(transform)
        }
    }

    fun selectTimeSyncSource(source: TimeSyncSource) {
        viewModelScope.launch {
            worldRepo.updateClockSettings { it.copy(timeSyncSource = source) }
            if (source != TimeSyncSource.CUSTOM_NTP || clockSettings.value.customNtpDomain.isNotBlank()) {
                performSync(overrideSource = source)
            }
        }
    }

    fun saveAndSyncCustomNtpDomain(domain: String) {
        val cleaned = domain.trim()
        viewModelScope.launch {
            worldRepo.updateClockSettings {
                it.copy(
                    timeSyncSource = TimeSyncSource.CUSTOM_NTP,
                    customNtpDomain = cleaned,
                )
            }
            performSync(
                overrideSource = TimeSyncSource.CUSTOM_NTP,
                overrideCustomDomain = cleaned,
            )
        }
    }

    fun resetClockSettings() {
        viewModelScope.launch {
            worldRepo.updateClockSettings { ClockSettings() }
            performSync(overrideSource = TimeSyncSource.AUTO, overrideCustomDomain = "")
        }
    }

    fun resyncTimeNow() {
        viewModelScope.launch {
            performSync()
        }
    }

    // --- World Clock ---
    fun setWorldDisplayMode(mode: WorldClockDisplayMode) {
        viewModelScope.launch {
            worldRepo.setWorldDisplayMode(mode)
        }
    }

    fun addWorldCity(zoneId: String) {
        val current = worldCityIds.value
        if (zoneId !in current) {
            viewModelScope.launch {
                worldRepo.setWorldCities(current + zoneId)
            }
        }
    }

    fun removeWorldCity(zoneId: String) {
        val current = worldCityIds.value
        viewModelScope.launch {
            worldRepo.setWorldCities(current.filterNot { it == zoneId })
        }
    }

    // --- Multi-Timer ---
    fun openAddTimerPad() {
        _multiTimerState.update { it.copy(showAddPad = true) }
    }

    fun closeAddTimerPad() {
        _multiTimerState.update { state ->
            if (state.timers.isNotEmpty()) state.copy(showAddPad = false) else state
        }
    }

    fun setTimerPreset(durationMs: Long) {
        val totalSec = (durationMs / 1000L).toInt()
        val h = totalSec / 3600
        val m = (totalSec % 3600) / 60
        val s = totalSec % 60
        val six = String.format(java.util.Locale.US, "%02d%02d%02d", h, m, s)
        val trimmed = six.trimStart('0')
        _multiTimerState.update {
            it.copy(
                rawDigits = trimmed,
                pendingDurationMs = durationMs,
            )
        }
    }

    fun appendTimerDigits(digitsToAppend: String) {
        var current = _multiTimerState.value.rawDigits
        for (ch in digitsToAppend) {
            if (ch !in '0'..'9') continue
            if (current.isEmpty() && ch == '0') continue
            if (current.length < 6) {
                current += ch
            }
        }
        applyRawDigits(current)
    }

    fun backspaceTimerDigit() {
        val current = _multiTimerState.value.rawDigits
        if (current.isNotEmpty()) {
            applyRawDigits(current.dropLast(1))
        }
    }

    fun clearTimerInput() {
        applyRawDigits("")
    }

    private fun applyRawDigits(raw: String) {
        val padded = raw.padStart(6, '0')
        val h = padded.substring(0, 2).toIntOrNull() ?: 0
        val m = padded.substring(2, 4).toIntOrNull() ?: 0
        val s = padded.substring(4, 6).toIntOrNull() ?: 0
        val totalMs = ((h * 3600L) + (m * 60L) + s) * 1000L
        _multiTimerState.update {
            it.copy(
                rawDigits = raw,
                pendingDurationMs = totalMs,
            )
        }
    }

    fun createAndStartTimer() {
        val durationMs = _multiTimerState.value.pendingDurationMs
        if (durationMs <= 0L) return
        val nowElapsed = SystemClock.elapsedRealtime()
        val newId = nextTimerId++
        val newTimer = TimerItemState(
            id = newId,
            label = "",
            totalDurationMs = durationMs,
            remainingMs = durationMs,
            phase = TimerPhase.RUNNING,
            expectedEndEpochMs = currentEpochMillis() + durationMs,
            deadlineElapsedMs = nowElapsed + durationMs,
        )
        _multiTimerState.update { state ->
            state.copy(
                timers = state.timers + newTimer,
                showAddPad = false,
            )
        }
        ensureMultiTimerTickerRunning()
    }

    fun pauseTimer(timerId: Int) {
        val nowElapsed = SystemClock.elapsedRealtime()
        _multiTimerState.update { state ->
            state.copy(
                timers = state.timers.map { item ->
                    if (item.id == timerId && item.phase == TimerPhase.RUNNING) {
                        val rem = (item.deadlineElapsedMs - nowElapsed).coerceAtLeast(0L)
                        item.copy(
                            remainingMs = rem,
                            phase = TimerPhase.PAUSED,
                            expectedEndEpochMs = null,
                        )
                    } else {
                        item
                    }
                },
            )
        }
        stopTickerIfNoRunningTimers()
    }

    fun resumeTimer(timerId: Int) {
        val nowElapsed = SystemClock.elapsedRealtime()
        val nowEpoch = currentEpochMillis()
        _multiTimerState.update { state ->
            state.copy(
                timers = state.timers.map { item ->
                    if (item.id == timerId && item.phase == TimerPhase.PAUSED && item.remainingMs > 0L) {
                        item.copy(
                            phase = TimerPhase.RUNNING,
                            deadlineElapsedMs = nowElapsed + item.remainingMs,
                            expectedEndEpochMs = nowEpoch + item.remainingMs,
                        )
                    } else {
                        item
                    }
                },
            )
        }
        ensureMultiTimerTickerRunning()
    }

    fun addOneMinuteToTimer(timerId: Int) {
        val extraMs = 60_000L
        val nowElapsed = SystemClock.elapsedRealtime()
        val nowEpoch = currentEpochMillis()
        var stoppedAlertForFinished = false

        _multiTimerState.update { state ->
            state.copy(
                timers = state.timers.map { item ->
                    if (item.id != timerId) return@map item
                    when (item.phase) {
                        TimerPhase.RUNNING -> {
                            val newDeadline = item.deadlineElapsedMs + extraMs
                            val newRem = (newDeadline - nowElapsed).coerceAtLeast(0L)
                            item.copy(
                                totalDurationMs = item.totalDurationMs + extraMs,
                                remainingMs = newRem,
                                deadlineElapsedMs = newDeadline,
                                expectedEndEpochMs = nowEpoch + newRem,
                            )
                        }
                        TimerPhase.FINISHED -> {
                            stoppedAlertForFinished = true
                            item.copy(
                                totalDurationMs = item.totalDurationMs + extraMs,
                                remainingMs = extraMs,
                                phase = TimerPhase.RUNNING,
                                deadlineElapsedMs = nowElapsed + extraMs,
                                expectedEndEpochMs = nowEpoch + extraMs,
                            )
                        }
                        else -> {
                            val newRem = item.remainingMs + extraMs
                            item.copy(
                                totalDurationMs = item.totalDurationMs + extraMs,
                                remainingMs = newRem,
                            )
                        }
                    }
                },
            )
        }
        if (stoppedAlertForFinished) {
            soundPlayer.stopAlert()
            AlarmNotificationHelper.cancelNotification(getApplication(), 9000 + timerId)
        }
        ensureMultiTimerTickerRunning()
    }

    fun resetTimer(timerId: Int) {
        var wasFinished = false
        _multiTimerState.update { state ->
            state.copy(
                timers = state.timers.map { item ->
                    if (item.id == timerId) {
                        if (item.phase == TimerPhase.FINISHED) wasFinished = true
                        item.copy(
                            remainingMs = item.totalDurationMs,
                            phase = TimerPhase.PAUSED,
                            expectedEndEpochMs = null,
                        )
                    } else {
                        item
                    }
                },
            )
        }
        if (wasFinished) {
            soundPlayer.stopAlert()
            AlarmNotificationHelper.cancelNotification(getApplication(), 9000 + timerId)
        }
        stopTickerIfNoRunningTimers()
    }

    fun stopTimerAlert(timerId: Int) {
        soundPlayer.stopAlert()
        AlarmNotificationHelper.cancelNotification(getApplication(), 9000 + timerId)
        resetTimer(timerId)
    }

    fun deleteTimer(timerId: Int) {
        val wasFinished = _multiTimerState.value.timers.any { it.id == timerId && it.phase == TimerPhase.FINISHED }
        if (wasFinished) {
            soundPlayer.stopAlert()
            AlarmNotificationHelper.cancelNotification(getApplication(), 9000 + timerId)
        }
        _multiTimerState.update { state ->
            val remaining = state.timers.filterNot { it.id == timerId }
            state.copy(
                timers = remaining,
                showAddPad = if (remaining.isEmpty()) true else state.showAddPad,
            )
        }
        stopTickerIfNoRunningTimers()
    }

    fun updateTimerLabel(timerId: Int, label: String) {
        _multiTimerState.update { state ->
            state.copy(
                timers = state.timers.map { item ->
                    if (item.id == timerId) item.copy(label = label.trim()) else item
                },
            )
        }
    }

    private fun ensureMultiTimerTickerRunning() {
        if (timerJob?.isActive == true) return
        timerJob = viewModelScope.launch {
            while (isActive) {
                val nowElapsed = SystemClock.elapsedRealtime()
                val newlyFinished = mutableListOf<TimerItemState>()
                var hasRunning = false

                _multiTimerState.update { state ->
                    val updated = state.timers.map { item ->
                        if (item.phase == TimerPhase.RUNNING) {
                            val rem = item.deadlineElapsedMs - nowElapsed
                            if (rem <= 0L) {
                                val done = item.copy(
                                    remainingMs = 0L,
                                    phase = TimerPhase.FINISHED,
                                    expectedEndEpochMs = null,
                                )
                                newlyFinished.add(done)
                                done
                            } else {
                                hasRunning = true
                                item.copy(remainingMs = rem)
                            }
                        } else {
                            item
                        }
                    }
                    state.copy(timers = updated)
                }

                newlyFinished.forEach { finished ->
                    onTimerFinished(finished)
                }

                if (!hasRunning) break
                delay(50L)
            }
        }
    }

    private fun stopTickerIfNoRunningTimers() {
        if (_multiTimerState.value.timers.none { it.phase == TimerPhase.RUNNING }) {
            timerJob?.cancel()
            timerJob = null
        }
    }

    private fun onTimerFinished(timer: TimerItemState) {
        val currentSettings = clockSettings.value
        val isEnglish = currentSettings.appLanguage == AppLanguage.EN
        soundPlayer.startAlert(
            playSound = currentSettings.timerSoundEnabled,
            vibrate = currentSettings.timerVibrateEnabled,
            soundUriString = currentSettings.defaultAlertSoundUri,
        )
        val title = if (timer.label.isNotBlank()) {
            timer.label
        } else if (isEnglish) {
            "Timer #${timer.id} finished"
        } else {
            "タイマー ${timer.id} 終了"
        }
        val app = getApplication<Application>()
        val notifId = 9000 + timer.id
        val stopIntent = Intent(app, AlarmReceiver::class.java).apply {
            action = AlarmNotificationHelper.ACTION_STOP_TIMER
            putExtra(AlarmNotificationHelper.EXTRA_ALARM_ID, notifId)
        }
        val stopPendingIntent = PendingIntent.getBroadcast(
            app,
            notifId + 40_000,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        AlarmNotificationHelper.showNotification(
            context = app,
            notificationId = notifId,
            title = title,
            body = if (isEnglish) "Your timer has completed." else "設定した時間が経過しました。",
            stopActionIntent = stopPendingIntent,
            isEnglish = isEnglish,
        )
    }

    // --- Stopwatch ---
    fun toggleStopwatch() {
        val current = _stopwatchState.value
        if (current.isRunning) {
            stopwatchJob?.cancel()
            val nowElapsed = SystemClock.elapsedRealtime()
            stopwatchAccumulatedMs += (nowElapsed - stopwatchLastStartElapsedMs)
            _stopwatchState.update {
                it.copy(
                    elapsedMs = stopwatchAccumulatedMs,
                    isRunning = false,
                )
            }
        } else {
            stopwatchLastStartElapsedMs = SystemClock.elapsedRealtime()
            _stopwatchState.update { it.copy(isRunning = true) }
            stopwatchJob?.cancel()
            stopwatchJob = viewModelScope.launch {
                while (isActive) {
                    val total = stopwatchAccumulatedMs + (SystemClock.elapsedRealtime() - stopwatchLastStartElapsedMs)
                    _stopwatchState.update { it.copy(elapsedMs = total) }
                    delay(33L)
                }
            }
        }
    }

    fun recordStopwatchLap() {
        val current = _stopwatchState.value
        if (!current.isRunning && current.elapsedMs == 0L) return
        val total = if (current.isRunning) {
            stopwatchAccumulatedMs + (SystemClock.elapsedRealtime() - stopwatchLastStartElapsedMs)
        } else {
            current.elapsedMs
        }
        val prevTotal = current.laps.firstOrNull()?.totalElapsedMs ?: 0L
        val lapDuration = (total - prevTotal).coerceAtLeast(0L)
        val newLap = LapRecord(
            lapNumber = current.laps.size + 1,
            lapDurationMs = lapDuration,
            totalElapsedMs = total,
        )
        soundPlayer.tapHaptic()
        _stopwatchState.update {
            it.copy(
                elapsedMs = total,
                laps = listOf(newLap) + it.laps,
            )
        }
    }

    fun resetStopwatch() {
        stopwatchJob?.cancel()
        stopwatchAccumulatedMs = 0L
        stopwatchLastStartElapsedMs = 0L
        _stopwatchState.value = StopwatchUiState()
    }

    // --- Alarms ---
    fun saveAlarm(alarm: AlarmEntity) {
        viewModelScope.launch {
            val rowId = alarmDao.upsert(alarm)
            val savedId = if (alarm.id != 0) alarm.id else rowId.toInt()
            AlarmScheduler.schedule(getApplication(), alarm.copy(id = savedId))
        }
    }

    fun toggleAlarmEnabled(alarm: AlarmEntity) {
        val updated = alarm.copy(enabled = !alarm.enabled)
        viewModelScope.launch {
            alarmDao.upsert(updated)
            AlarmScheduler.schedule(getApplication(), updated)
        }
    }

    fun deleteAlarm(alarm: AlarmEntity) {
        if (_previewingAlarmId.value == alarm.id) {
            stopAlarmPreview()
        }
        viewModelScope.launch {
            AlarmScheduler.cancel(getApplication(), alarm)
            alarmDao.delete(alarm)
        }
    }

    fun toggleAlarmPreview(alarm: AlarmEntity) {
        ActiveAlarmRingController.stop()
        if (_previewingAlarmId.value == alarm.id) {
            stopAlarmPreview()
        } else {
            _previewingSoundUri.value = null
            _previewingAlarmId.value = alarm.id
            soundPlayer.startAlert(
                playSound = alarm.soundEnabled,
                vibrate = alarm.vibrateEnabled,
                soundUriString = alarm.soundUri,
            )
        }
    }

    fun toggleSoundUriPreview(uriString: String) {
        ActiveAlarmRingController.stop()
        if (_previewingSoundUri.value == uriString) {
            stopAlarmPreview()
        } else {
            _previewingAlarmId.value = null
            _previewingSoundUri.value = uriString
            soundPlayer.startAlert(
                playSound = true,
                vibrate = false,
                soundUriString = uriString,
            )
        }
    }

    fun stopAlarmPreview() {
        _previewingAlarmId.value = null
        _previewingSoundUri.value = null
        soundPlayer.stopAlert()
        ActiveAlarmRingController.stop()
    }

    override fun onCleared() {
        super.onCleared()
        soundPlayer.stopAlert()
    }
}
