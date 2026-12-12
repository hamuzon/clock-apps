package com.example.alarm

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ClockSettings
import com.example.data.WorldClockPreferencesRepository
import com.example.ui.LocalAppStrings
import com.example.ui.components.AlarmRingingScreen
import com.example.ui.stringsForLanguage
import com.example.ui.theme.ClockAppTheme

class AlarmRingingActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureShowOverLockScreen()
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
        )

        val fallbackInfo = RingingAlarmInfo(
            alarmId = intent.getIntExtra(AlarmNotificationHelper.EXTRA_ALARM_ID, 1001),
            label = intent.getStringExtra(AlarmNotificationHelper.EXTRA_ALARM_LABEL).orEmpty(),
            hour = intent.getIntExtra(AlarmNotificationHelper.EXTRA_ALARM_HOUR, 0),
            minute = intent.getIntExtra(AlarmNotificationHelper.EXTRA_ALARM_MINUTE, 0),
            soundEnabled = intent.getBooleanExtra(AlarmNotificationHelper.EXTRA_ALARM_SOUND_ENABLED, true),
            vibrateEnabled = intent.getBooleanExtra(AlarmNotificationHelper.EXTRA_ALARM_VIBRATE_ENABLED, true),
            soundUri = intent.getStringExtra(AlarmNotificationHelper.EXTRA_ALARM_SOUND_URI).orEmpty(),
            isSnooze = intent.getBooleanExtra(AlarmNotificationHelper.EXTRA_IS_SNOOZE, false),
        )

        val prefsRepo = WorldClockPreferencesRepository(applicationContext)

        setContent {
            val ringingAlarm by ActiveAlarmRingController.ringingAlarm.collectAsStateWithLifecycle()
            val settings by prefsRepo.clockSettingsFlow.collectAsStateWithLifecycle(initialValue = ClockSettings())

            LaunchedEffect(ringingAlarm) {
                if (ringingAlarm == null) {
                    finish()
                }
            }

            val currentInfo = ringingAlarm ?: fallbackInfo
            val appStrings = stringsForLanguage(settings.appLanguage)

            ClockAppTheme {
                CompositionLocalProvider(LocalAppStrings provides appStrings) {
                    BackHandler {
                        // Prevent accidental dismissal via back button without Stop or Snooze
                    }
                    AlarmRingingScreen(
                        alarm = currentInfo,
                        use24HourFormat = settings.use24HourFormat,
                        onStop = {
                            AlarmControllerActions.stopRingingAlarm(applicationContext, currentInfo.alarmId)
                            finish()
                        },
                        onSnooze = {
                            AlarmControllerActions.snoozeRingingAlarm(applicationContext, currentInfo)
                            finish()
                        },
                    )
                }
            }
        }
    }

    private fun configureShowOverLockScreen() {
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
            val km = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
            km?.requestDismissKeyguard(this, null)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD,
            )
        }
    }

    companion object {
        fun buildIntent(context: Context, info: RingingAlarmInfo): Intent {
            return Intent(context, AlarmRingingActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_NO_USER_ACTION
                putExtra(AlarmNotificationHelper.EXTRA_ALARM_ID, info.alarmId)
                putExtra(AlarmNotificationHelper.EXTRA_ALARM_LABEL, info.label)
                putExtra(AlarmNotificationHelper.EXTRA_ALARM_HOUR, info.hour)
                putExtra(AlarmNotificationHelper.EXTRA_ALARM_MINUTE, info.minute)
                putExtra(AlarmNotificationHelper.EXTRA_ALARM_SOUND_ENABLED, info.soundEnabled)
                putExtra(AlarmNotificationHelper.EXTRA_ALARM_VIBRATE_ENABLED, info.vibrateEnabled)
                putExtra(AlarmNotificationHelper.EXTRA_ALARM_SOUND_URI, info.soundUri)
                putExtra(AlarmNotificationHelper.EXTRA_IS_SNOOZE, info.isSnooze)
            }
        }
    }
}
