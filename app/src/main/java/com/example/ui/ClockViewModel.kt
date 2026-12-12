package com.example.ui

import android.app.Application
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.alarm.AlarmNotificationHelper
import com.example.alarm.AlarmScheduler
import com.example.alarm.AlertSoundPlayer
import com.example.data.AlarmEntity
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
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class TimerPhase {
    IDLE,
    RUNNING,
    PAUSED,
    FINISHED,
}

data class TimerUiState(
    val totalDurationMs: Long = 5 * 60_000L,
    val remainingMs: Long = 5 * 60_000L,
    val phase: TimerPhase = TimerPhase.IDLE,
    /** Up to 6 digits representing HHMMSS entered on the numpad, e.g. "500" -> 00h 05m 00s */
    val rawDigits: String = "500",
    val expectedEndEpochMs: Long? = null,
) {
    val paddedSixDigits: String
        get() = rawDigits.padStart(6, '0')
    val inputHours: Int
        get() = paddedSixDigits.substring(0, 2).toIntOrNull() ?: 0
    val inputMinutes: Int
        get() = paddedSixDigits.substring(2, 4).toIntOrNull() ?: 0
    val inputSeconds: Int
        get() = paddedSixDigits.substring(4, 6).toIntOrNull() ?: 0
    val progress: Float
        get() = if (totalDurationMs <= 0L) 0f else (remainingMs.toFloat() / totalDurationMs.toFloat()).coerceIn(0f, 1f)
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

    private val _timerState = MutableStateFlow(TimerUiState())
    val timerState: StateFlow<TimerUiState> = _timerState.asStateFlow()

    private val _stopwatchState = MutableStateFlow(StopwatchUiState())
    val stopwatchState: StateFlow<StopwatchUiState> = _stopwatchState.asStateFlow()

    private val _previewingAlarmId = MutableStateFlow<Int?>(null)
    val previewingAlarmId: StateFlow<Int?> = _previewingAlarmId.asStateFlow()

    private var timerJob: Job? = null
    private var timerDeadlineElapsedMs: Long = 0L

    private var stopwatchJob: Job? = null
    private var stopwatchAccumulatedMs: Long = 0L
    private var stopwatchLastStartElapsedMs: Long = 0L

    init {
        viewModelScope.launch {
            while (isActive) {
                _nowMillis.value = currentEpochMillis()
                delay(200L)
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

    private suspend fun performSync() {
        _syncStatus.update { it.copy(isSyncing = true) }
        val result = TimeSyncClient.syncTime()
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
            )
        } else {
            _syncStatus.update { it.copy(isSyncing = false) }
        }
    }

    // --- Settings ---
    fun updateClockSettings(transform: (ClockSettings) -> ClockSettings) {
        viewModelScope.launch {
            worldRepo.updateClockSettings(transform)
        }
    }

    fun resetClockSettings() {
        viewModelScope.launch {
            worldRepo.updateClockSettings { ClockSettings() }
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

    // --- Timer ---
    fun setTimerPreset(durationMs: Long) {
        timerJob?.cancel()
        soundPlayer.stopAlert()
        val totalSec = (durationMs / 1000L).toInt()
        val h = totalSec / 3600
        val m = (totalSec % 3600) / 60
        val s = totalSec % 60
        val six = String.format(java.util.Locale.US, "%02d%02d%02d", h, m, s)
        val trimmed = six.trimStart('0')
        _timerState.value = TimerUiState(
            totalDurationMs = durationMs,
            remainingMs = durationMs,
            phase = TimerPhase.IDLE,
            rawDigits = trimmed,
            expectedEndEpochMs = null,
        )
    }

    fun appendTimerDigits(digitsToAppend: String) {
        if (_timerState.value.phase != TimerPhase.IDLE) return
        var current = _timerState.value.rawDigits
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
        if (_timerState.value.phase != TimerPhase.IDLE) return
        val current = _timerState.value.rawDigits
        if (current.isNotEmpty()) {
            applyRawDigits(current.dropLast(1))
        }
    }

    fun clearTimerInput() {
        if (_timerState.value.phase != TimerPhase.IDLE) return
        applyRawDigits("")
    }

    private fun applyRawDigits(raw: String) {
        val padded = raw.padStart(6, '0')
        val h = padded.substring(0, 2).toIntOrNull() ?: 0
        val m = padded.substring(2, 4).toIntOrNull() ?: 0
        val s = padded.substring(4, 6).toIntOrNull() ?: 0
        val totalMs = ((h * 3600L) + (m * 60L) + s) * 1000L
        _timerState.value = TimerUiState(
            totalDurationMs = totalMs,
            remainingMs = totalMs,
            phase = TimerPhase.IDLE,
            rawDigits = raw,
            expectedEndEpochMs = null,
        )
    }

    fun startOrResumeTimer() {
        val current = _timerState.value
        if (current.remainingMs <= 0L) return
        soundPlayer.stopAlert()
        val nowElapsed = SystemClock.elapsedRealtime()
        timerDeadlineElapsedMs = nowElapsed + current.remainingMs
        val expectedEndEpoch = currentEpochMillis() + current.remainingMs
        _timerState.update {
            it.copy(
                phase = TimerPhase.RUNNING,
                expectedEndEpochMs = expectedEndEpoch,
            )
        }
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (isActive) {
                val rem = timerDeadlineElapsedMs - SystemClock.elapsedRealtime()
                if (rem <= 0L) {
                    _timerState.update {
                        it.copy(
                            remainingMs = 0L,
                            phase = TimerPhase.FINISHED,
                            expectedEndEpochMs = null,
                        )
                    }
                    onTimerFinished()
                    break
                } else {
                    _timerState.update { it.copy(remainingMs = rem) }
                }
                delay(50L)
            }
        }
    }

    fun pauseTimer() {
        if (_timerState.value.phase != TimerPhase.RUNNING) return
        timerJob?.cancel()
        val rem = (timerDeadlineElapsedMs - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
        _timerState.update {
            it.copy(
                remainingMs = rem,
                phase = TimerPhase.PAUSED,
                expectedEndEpochMs = null,
            )
        }
    }

    fun addOneMinuteToTimer() {
        val current = _timerState.value
        val extraMs = 60_000L
        if (current.phase == TimerPhase.RUNNING) {
            timerDeadlineElapsedMs += extraMs
            val newRem = (timerDeadlineElapsedMs - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
            _timerState.update {
                it.copy(
                    totalDurationMs = it.totalDurationMs + extraMs,
                    remainingMs = newRem,
                    expectedEndEpochMs = currentEpochMillis() + newRem,
                )
            }
        } else {
            val newRem = current.remainingMs + extraMs
            val newTotal = if (current.phase == TimerPhase.IDLE) newRem else current.totalDurationMs + extraMs
            val totalSec = (newRem / 1000L).toInt()
            val h = (totalSec / 3600).coerceAtMost(99)
            val m = (totalSec % 3600) / 60
            val s = totalSec % 60
            val trimmed = String.format(java.util.Locale.US, "%02d%02d%02d", h, m, s).trimStart('0')
            _timerState.update {
                it.copy(
                    totalDurationMs = newTotal,
                    remainingMs = newRem,
                    phase = if (it.phase == TimerPhase.FINISHED) TimerPhase.PAUSED else it.phase,
                    rawDigits = trimmed,
                )
            }
            if (current.phase == TimerPhase.FINISHED) {
                soundPlayer.stopAlert()
            }
        }
    }

    fun resetTimer() {
        timerJob?.cancel()
        soundPlayer.stopAlert()
        _timerState.update { state ->
            val restoreMs = ((state.inputHours * 3600L) + (state.inputMinutes * 60L) + state.inputSeconds) * 1000L
            val targetMs = if (restoreMs > 0L) restoreMs else state.totalDurationMs
            state.copy(
                totalDurationMs = targetMs,
                remainingMs = targetMs,
                phase = TimerPhase.IDLE,
                expectedEndEpochMs = null,
            )
        }
    }

    fun stopTimerAlert() {
        soundPlayer.stopAlert()
        resetTimer()
    }

    private fun onTimerFinished() {
        val currentSettings = clockSettings.value
        soundPlayer.startAlert(
            playSound = currentSettings.timerSoundEnabled,
            vibrate = currentSettings.timerVibrateEnabled,
        )
        AlarmNotificationHelper.showNotification(
            context = getApplication(),
            notificationId = 9001,
            title = "タイマー終了",
            body = "設定した時間が経過しました。",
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
        if (_previewingAlarmId.value == alarm.id) {
            stopAlarmPreview()
        } else {
            _previewingAlarmId.value = alarm.id
            soundPlayer.startAlert(playSound = alarm.soundEnabled, vibrate = alarm.vibrateEnabled)
        }
    }

    fun stopAlarmPreview() {
        _previewingAlarmId.value = null
        soundPlayer.stopAlert()
    }

    override fun onCleared() {
        super.onCleared()
        soundPlayer.stopAlert()
    }
}
