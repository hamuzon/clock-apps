package com.example.alarm

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.AlarmEntity
import com.example.data.ClockDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale

object AlarmNotificationHelper {
    const val CHANNEL_ID = "clock_alarms_channel"
    const val ACTION_STOP_ALARM = "com.example.alarm.ACTION_STOP_ALARM"
    const val ACTION_SNOOZE_ALARM = "com.example.alarm.ACTION_SNOOZE_ALARM"
    const val ACTION_STOP_TIMER = "com.example.alarm.ACTION_STOP_TIMER"

    const val EXTRA_ALARM_ID = "extra_alarm_id"
    const val EXTRA_ALARM_LABEL = "extra_alarm_label"
    const val EXTRA_ALARM_HOUR = "extra_alarm_hour"
    const val EXTRA_ALARM_MINUTE = "extra_alarm_minute"
    const val EXTRA_ALARM_SOUND_ENABLED = "extra_alarm_sound_enabled"
    const val EXTRA_ALARM_VIBRATE_ENABLED = "extra_alarm_vibrate_enabled"
    const val EXTRA_ALARM_SOUND_URI = "extra_alarm_sound_uri"
    const val EXTRA_IS_SNOOZE = "extra_is_snooze"

    const val SNOOZE_DURATION_MS = 5 * 60_000L

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "アラーム・タイマー",
                    NotificationManager.IMPORTANCE_HIGH,
                ).apply {
                    description = "アラームとタイマー完了の通知"
                    enableVibration(true)
                    setBypassDnd(true)
                    lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
                }
                nm.createNotificationChannel(channel)
            }
        }
    }

    fun showNotification(
        context: Context,
        notificationId: Int,
        title: String,
        body: String,
        stopActionIntent: PendingIntent? = null,
        snoozeActionIntent: PendingIntent? = null,
        fullScreenPendingIntent: PendingIntent? = null,
        ongoing: Boolean = false,
        isEnglish: Boolean = Locale.getDefault().language == "en",
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }
        ensureChannel(context)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val defaultContentIntent = PendingIntent.getActivity(
            context,
            notificationId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_clock)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(ongoing)
            .setAutoCancel(!ongoing)
            .setContentIntent(fullScreenPendingIntent ?: defaultContentIntent)

        if (fullScreenPendingIntent != null) {
            builder.setFullScreenIntent(fullScreenPendingIntent, true)
        }

        if (stopActionIntent != null) {
            val stopLabel = if (isEnglish) "Stop" else "停止"
            builder.addAction(0, stopLabel, stopActionIntent)
            if (!ongoing) {
                builder.setDeleteIntent(stopActionIntent)
            }
        }
        if (snoozeActionIntent != null) {
            val snoozeLabel = if (isEnglish) "Snooze" else "スヌーズ"
            builder.addAction(0, snoozeLabel, snoozeActionIntent)
        }

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(notificationId, builder.build())
    }

    fun cancelNotification(context: Context, notificationId: Int) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.cancel(notificationId)
    }
}

object AlarmControllerActions {
    fun stopRingingAlarm(context: Context, alarmId: Int) {
        val appContext = context.applicationContext
        ActiveAlarmRingController.stop()
        AlarmNotificationHelper.cancelNotification(appContext, alarmId)
        AlarmScheduler.cancelSnooze(appContext, alarmId)

        if (alarmId > 0) {
            CoroutineScope(Dispatchers.IO).launch {
                runCatching {
                    val dao = ClockDatabase.getInstance(appContext).alarmDao()
                    val alarm = dao.getById(alarmId) ?: return@runCatching
                    if (alarm.repeatDaysMask == 0) {
                        if (alarm.enabled) {
                            val disabled = alarm.copy(enabled = false)
                            dao.upsert(disabled)
                            AlarmScheduler.cancel(appContext, disabled)
                        }
                    } else if (alarm.enabled) {
                        AlarmScheduler.schedule(appContext, alarm)
                    }
                }
            }
        }
    }

    fun snoozeRingingAlarm(context: Context, info: RingingAlarmInfo) {
        val appContext = context.applicationContext
        ActiveAlarmRingController.stop()
        AlarmNotificationHelper.cancelNotification(appContext, info.alarmId)
        AlarmScheduler.scheduleSnooze(
            context = appContext,
            alarmId = info.alarmId,
            label = info.label,
            soundEnabled = info.soundEnabled,
            vibrateEnabled = info.vibrateEnabled,
            soundUri = info.soundUri,
        )
    }

    fun stopTimerAlert(context: Context, notificationId: Int) {
        ActiveTimerAlertController.requestStop(notificationId)
        AlarmNotificationHelper.cancelNotification(context.applicationContext, notificationId)
    }
}

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val alarmId = intent.getIntExtra(AlarmNotificationHelper.EXTRA_ALARM_ID, 1001)
        when (intent.action) {
            AlarmNotificationHelper.ACTION_STOP_ALARM -> {
                AlarmControllerActions.stopRingingAlarm(context, alarmId)
                return
            }
            AlarmNotificationHelper.ACTION_SNOOZE_ALARM -> {
                val active = ActiveAlarmRingController.ringingAlarm.value
                val info = active ?: RingingAlarmInfo(
                    alarmId = alarmId,
                    label = intent.getStringExtra(AlarmNotificationHelper.EXTRA_ALARM_LABEL).orEmpty(),
                    hour = intent.getIntExtra(AlarmNotificationHelper.EXTRA_ALARM_HOUR, 0),
                    minute = intent.getIntExtra(AlarmNotificationHelper.EXTRA_ALARM_MINUTE, 0),
                    soundEnabled = intent.getBooleanExtra(AlarmNotificationHelper.EXTRA_ALARM_SOUND_ENABLED, true),
                    vibrateEnabled = intent.getBooleanExtra(AlarmNotificationHelper.EXTRA_ALARM_VIBRATE_ENABLED, true),
                    soundUri = intent.getStringExtra(AlarmNotificationHelper.EXTRA_ALARM_SOUND_URI).orEmpty(),
                    isSnooze = intent.getBooleanExtra(AlarmNotificationHelper.EXTRA_IS_SNOOZE, false),
                )
                AlarmControllerActions.snoozeRingingAlarm(context, info)
                return
            }
            AlarmNotificationHelper.ACTION_STOP_TIMER -> {
                AlarmControllerActions.stopTimerAlert(context, alarmId)
                return
            }
        }

        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val wakeLock = runCatching {
            @Suppress("DEPRECATION")
            pm?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "hamuclock:alarm_wake")?.apply {
                acquire(4_000L)
            }
        }.getOrNull()

        try {
            val rawLabel = intent.getStringExtra(AlarmNotificationHelper.EXTRA_ALARM_LABEL).orEmpty()
            val displayLabel = rawLabel.takeIf { it.isNotBlank() } ?: context.getString(R.string.app_name)
            val hour = intent.getIntExtra(AlarmNotificationHelper.EXTRA_ALARM_HOUR, 0)
            val minute = intent.getIntExtra(AlarmNotificationHelper.EXTRA_ALARM_MINUTE, 0)
            val soundEnabled = intent.getBooleanExtra(AlarmNotificationHelper.EXTRA_ALARM_SOUND_ENABLED, true)
            val vibrateEnabled = intent.getBooleanExtra(AlarmNotificationHelper.EXTRA_ALARM_VIBRATE_ENABLED, true)
            val soundUri = intent.getStringExtra(AlarmNotificationHelper.EXTRA_ALARM_SOUND_URI) ?: ""
            val isSnooze = intent.getBooleanExtra(AlarmNotificationHelper.EXTRA_IS_SNOOZE, false)

            val info = RingingAlarmInfo(
                alarmId = alarmId,
                label = rawLabel,
                hour = hour,
                minute = minute,
                soundEnabled = soundEnabled,
                vibrateEnabled = vibrateEnabled,
                soundUri = soundUri,
                isSnooze = isSnooze,
            )

            ActiveAlarmRingController.start(
                context = context,
                playSound = soundEnabled,
                vibrate = vibrateEnabled,
                soundUriString = soundUri,
                info = info,
            )

            val stopIntent = Intent(context, AlarmReceiver::class.java).apply {
                action = AlarmNotificationHelper.ACTION_STOP_ALARM
                putExtra(AlarmNotificationHelper.EXTRA_ALARM_ID, alarmId)
            }
            val stopPendingIntent = PendingIntent.getBroadcast(
                context,
                alarmId + 50_000,
                stopIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            val snoozeIntent = Intent(context, AlarmReceiver::class.java).apply {
                action = AlarmNotificationHelper.ACTION_SNOOZE_ALARM
                putExtra(AlarmNotificationHelper.EXTRA_ALARM_ID, alarmId)
                putExtra(AlarmNotificationHelper.EXTRA_ALARM_LABEL, rawLabel)
                putExtra(AlarmNotificationHelper.EXTRA_ALARM_HOUR, hour)
                putExtra(AlarmNotificationHelper.EXTRA_ALARM_MINUTE, minute)
                putExtra(AlarmNotificationHelper.EXTRA_ALARM_SOUND_ENABLED, soundEnabled)
                putExtra(AlarmNotificationHelper.EXTRA_ALARM_VIBRATE_ENABLED, vibrateEnabled)
                putExtra(AlarmNotificationHelper.EXTRA_ALARM_SOUND_URI, soundUri)
            }
            val snoozePendingIntent = PendingIntent.getBroadcast(
                context,
                alarmId + 60_000,
                snoozeIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            val fullScreenIntent = AlarmRingingActivity.buildIntent(context, info)
            val fullScreenPendingIntent = PendingIntent.getActivity(
                context,
                alarmId + 70_000,
                fullScreenIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            val timeBadge = String.format(Locale.US, "%02d:%02d", hour, minute)
            val bodyText = if (Locale.getDefault().language == "en") {
                "Alarm ringing • $timeBadge"
            } else {
                "アラーム鳴動中 • $timeBadge"
            }

            AlarmNotificationHelper.showNotification(
                context = context,
                notificationId = alarmId,
                title = displayLabel,
                body = bodyText,
                stopActionIntent = stopPendingIntent,
                snoozeActionIntent = snoozePendingIntent,
                fullScreenPendingIntent = fullScreenPendingIntent,
                ongoing = true,
            )
        } finally {
            runCatching {
                if (wakeLock?.isHeld == true) {
                    wakeLock.release()
                }
            }
        }
    }
}

object AlarmScheduler {
    fun canScheduleExactAlarms(context: Context): Boolean {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            am.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun computeNextTriggerMillis(alarm: AlarmEntity, nowMillis: Long = System.currentTimeMillis()): Long {
        val nowCal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val candidate = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, alarm.hour)
            set(Calendar.MINUTE, alarm.minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        if (alarm.repeatDaysMask == 0) {
            if (!candidate.after(nowCal)) {
                candidate.add(Calendar.DAY_OF_YEAR, 1)
            }
            return candidate.timeInMillis
        }

        for (offset in 0..7) {
            val check = (candidate.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, offset)
            }
            val dayZeroSun = check.get(Calendar.DAY_OF_WEEK) - 1
            if (alarm.isDaySelected(dayZeroSun) && check.after(nowCal)) {
                return check.timeInMillis
            }
        }
        candidate.add(Calendar.DAY_OF_YEAR, 1)
        return candidate.timeInMillis
    }

    fun schedule(context: Context, alarm: AlarmEntity) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pendingIntent = buildPendingIntent(context, alarm)
        if (!alarm.enabled) {
            am.cancel(pendingIntent)
            cancelSnooze(context, alarm.id)
            return
        }
        val triggerAt = computeNextTriggerMillis(alarm)
        scheduleTrigger(context, am, triggerAt, pendingIntent, alarm.id)
    }

    fun scheduleSnooze(
        context: Context,
        alarmId: Int,
        label: String,
        soundEnabled: Boolean,
        vibrateEnabled: Boolean,
        soundUri: String,
    ) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val triggerAt = System.currentTimeMillis() + AlarmNotificationHelper.SNOOZE_DURATION_MS
        val cal = Calendar.getInstance().apply { timeInMillis = triggerAt }
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra(AlarmNotificationHelper.EXTRA_ALARM_ID, alarmId)
            putExtra(AlarmNotificationHelper.EXTRA_ALARM_LABEL, label)
            putExtra(AlarmNotificationHelper.EXTRA_ALARM_HOUR, cal.get(Calendar.HOUR_OF_DAY))
            putExtra(AlarmNotificationHelper.EXTRA_ALARM_MINUTE, cal.get(Calendar.MINUTE))
            putExtra(AlarmNotificationHelper.EXTRA_ALARM_SOUND_ENABLED, soundEnabled)
            putExtra(AlarmNotificationHelper.EXTRA_ALARM_VIBRATE_ENABLED, vibrateEnabled)
            putExtra(AlarmNotificationHelper.EXTRA_ALARM_SOUND_URI, soundUri)
            putExtra(AlarmNotificationHelper.EXTRA_IS_SNOOZE, true)
        }
        val snoozePendingIntent = PendingIntent.getBroadcast(
            context,
            alarmId + 20_000,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        scheduleTrigger(context, am, triggerAt, snoozePendingIntent, alarmId + 20_000)
    }

    fun cancelSnooze(context: Context, alarmId: Int) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, AlarmReceiver::class.java)
        val snoozePendingIntent = PendingIntent.getBroadcast(
            context,
            alarmId + 20_000,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        )
        if (snoozePendingIntent != null) {
            am.cancel(snoozePendingIntent)
        }
    }

    fun cancel(context: Context, alarm: AlarmEntity) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        am.cancel(buildPendingIntent(context, alarm))
        cancelSnooze(context, alarm.id)
    }

    private fun scheduleTrigger(
        context: Context,
        am: AlarmManager,
        triggerAt: Long,
        pendingIntent: PendingIntent,
        showRequestCode: Int,
    ) {
        val showIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val showPendingIntent = PendingIntent.getActivity(
            context,
            showRequestCode + 80_000,
            showIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        if (canScheduleExactAlarms(context)) {
            runCatching {
                am.setAlarmClock(
                    AlarmManager.AlarmClockInfo(triggerAt, showPendingIntent),
                    pendingIntent,
                )
            }.onFailure {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
                } else {
                    am.set(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
                }
            }
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
        } else {
            am.set(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
        }
    }

    private fun buildPendingIntent(context: Context, alarm: AlarmEntity): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra(AlarmNotificationHelper.EXTRA_ALARM_ID, alarm.id)
            putExtra(AlarmNotificationHelper.EXTRA_ALARM_LABEL, alarm.label)
            putExtra(AlarmNotificationHelper.EXTRA_ALARM_HOUR, alarm.hour)
            putExtra(AlarmNotificationHelper.EXTRA_ALARM_MINUTE, alarm.minute)
            putExtra(AlarmNotificationHelper.EXTRA_ALARM_SOUND_ENABLED, alarm.soundEnabled)
            putExtra(AlarmNotificationHelper.EXTRA_ALARM_VIBRATE_ENABLED, alarm.vibrateEnabled)
            putExtra(AlarmNotificationHelper.EXTRA_ALARM_SOUND_URI, alarm.soundUri)
            putExtra(AlarmNotificationHelper.EXTRA_IS_SNOOZE, false)
        }
        return PendingIntent.getBroadcast(
            context,
            alarm.id,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    fun formatTimeUntilNextAlarm(
        alarms: List<AlarmEntity>,
        nowMillis: Long = System.currentTimeMillis(),
        isEnglish: Boolean = false,
    ): String? {
        val enabled = alarms.filter { it.enabled }
        if (enabled.isEmpty()) return null
        val nextMillis = enabled.minOf { computeNextTriggerMillis(it, nowMillis) }
        val diffMinutes = ((nextMillis - nowMillis) / 60_000L).coerceAtLeast(1L)
        val days = diffMinutes / (24 * 60)
        val hours = (diffMinutes % (24 * 60)) / 60
        val mins = diffMinutes % 60
        return if (isEnglish) {
            buildString {
                append("Next alarm in ")
                if (days > 0) append("${days}d ")
                if (hours > 0) append("${hours}h ")
                append("${mins}m")
            }
        } else {
            buildString {
                append("次のアラームまで ")
                if (days > 0) append("${days}日")
                if (hours > 0) append("${hours}時間")
                append("${mins}分")
            }
        }
    }
}
