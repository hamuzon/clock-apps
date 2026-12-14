package com.example.alarm

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.Ringtone
import android.media.RingtoneManager
import android.media.ToneGenerator
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

data class AlarmSoundOption(
    val uriString: String,
    val title: String,
    val isDefault: Boolean = false,
)

data class RingingAlarmInfo(
    val alarmId: Int,
    val label: String,
    val hour: Int,
    val minute: Int,
    val soundEnabled: Boolean,
    val vibrateEnabled: Boolean,
    val soundUri: String,
    val isSnooze: Boolean = false,
    val startedAtMillis: Long = System.currentTimeMillis(),
)

class AlertSoundPlayer(context: Context) {
    private val appContext = context.applicationContext
    private var ringtone: Ringtone? = null
    private var fallbackToneGenerator: ToneGenerator? = null

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val vm = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        vm?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    fun startAlert(
        playSound: Boolean = true,
        vibrate: Boolean = true,
        soundUriString: String = "",
    ) {
        stopAlert()
        if (playSound) {
            var played = false
            try {
                val targetUri = soundUriString
                    .takeIf { it.isNotBlank() }
                    ?.let { Uri.parse(it) }
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)

                val rt = targetUri?.let { RingtoneManager.getRingtone(appContext, it) }
                if (rt != null) {
                    rt.audioAttributes = AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        rt.isLooping = true
                    }
                    rt.play()
                    ringtone = rt
                    played = true
                }
            } catch (_: Exception) {
            }

            if (!played) {
                try {
                    val tg = ToneGenerator(AudioManager.STREAM_ALARM, 85)
                    tg.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 1200)
                    fallbackToneGenerator = tg
                } catch (_: Exception) {
                }
            }
        }
        if (vibrate) {
            try {
                val pattern = longArrayOf(0, 450, 350, 450, 700)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator?.vibrate(VibrationEffect.createWaveform(pattern, 0))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator?.vibrate(pattern, 0)
                }
            } catch (_: Exception) {
            }
        }
    }

    fun stopAlert() {
        try {
            ringtone?.stop()
        } catch (_: Exception) {
        }
        ringtone = null
        try {
            fallbackToneGenerator?.stopTone()
            fallbackToneGenerator?.release()
        } catch (_: Exception) {
        }
        fallbackToneGenerator = null
        try {
            vibrator?.cancel()
        } catch (_: Exception) {
        }
    }

    fun tapHaptic() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createOneShot(18, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(18)
            }
        } catch (_: Exception) {
        }
    }

    companion object {
        fun resolveSoundTitle(context: Context, uriString: String, defaultLabel: String): String {
            if (uriString.isBlank()) return defaultLabel
            return try {
                val uri = Uri.parse(uriString)
                val rt = RingtoneManager.getRingtone(context, uri)
                rt?.getTitle(context)?.takeIf { it.isNotBlank() } ?: defaultLabel
            } catch (_: Exception) {
                defaultLabel
            }
        }

        fun loadSystemAlarmSounds(context: Context, defaultLabel: String): List<AlarmSoundOption> {
            val result = mutableListOf(
                AlarmSoundOption(
                    uriString = "",
                    title = defaultLabel,
                    isDefault = true,
                ),
            )
            val seenUris = mutableSetOf<String>()
            try {
                val rm = RingtoneManager(context).apply {
                    setType(RingtoneManager.TYPE_ALARM)
                }
                val cursor = rm.cursor
                cursor?.use { c ->
                    while (c.moveToNext()) {
                        val pos = c.position
                        val uri = rm.getRingtoneUri(pos)?.toString() ?: continue
                        if (!seenUris.add(uri)) continue
                        val title = c.getString(RingtoneManager.TITLE_COLUMN_INDEX)
                            ?.takeIf { it.isNotBlank() }
                            ?: continue
                        result.add(AlarmSoundOption(uriString = uri, title = title))
                    }
                }
            } catch (_: Exception) {
            }
            return result
        }
    }
}

object ActiveAlarmRingController {
    @Volatile
    private var activePlayer: AlertSoundPlayer? = null

    private val _ringingAlarm = MutableStateFlow<RingingAlarmInfo?>(null)
    val ringingAlarm: StateFlow<RingingAlarmInfo?> = _ringingAlarm.asStateFlow()

    @Synchronized
    fun start(
        context: Context,
        playSound: Boolean,
        vibrate: Boolean,
        soundUriString: String,
        info: RingingAlarmInfo? = null,
    ) {
        activePlayer?.stopAlert()
        if (playSound || vibrate) {
            val player = AlertSoundPlayer(context.applicationContext)
            player.startAlert(
                playSound = playSound,
                vibrate = vibrate,
                soundUriString = soundUriString,
            )
            activePlayer = player
        } else {
            activePlayer = null
        }
        _ringingAlarm.value = info
    }

    @Synchronized
    fun stop() {
        activePlayer?.stopAlert()
        activePlayer = null
        _ringingAlarm.value = null
    }
}

object ActiveTimerAlertController {
    private val _stopRequests = MutableSharedFlow<Int>(extraBufferCapacity = 16)
    val stopRequests: SharedFlow<Int> = _stopRequests.asSharedFlow()

    fun requestStop(notificationId: Int) {
        _stopRequests.tryEmit(notificationId)
    }
}
