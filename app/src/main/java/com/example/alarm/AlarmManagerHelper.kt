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
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.AlarmEntity
import java.util.Calendar
import java.util.Locale

object AlarmNotificationHelper {
    const val CHANNEL_ID = "clock_alarms_channel"
    const val ACTION_STOP_ALARM = "com.example.alarm.ACTION_STOP_ALARM"
    const val EXTRA_ALARM_ID = "extra_alarm_id"
    const val EXTRA_ALARM_LABEL = "extra_alarm_label"
    const val EXTRA_ALARM_SOUND_ENABLED = "extra_alarm_sound_enabled"
    const val EXTRA_ALARM_VIBRATE_ENABLED = "extra_alarm_vibrate_enabled"
    const val EXTRA_ALARM_SOUND_URI = "extra_alarm_sound_uri"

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
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_clock)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)

        if (stopActionIntent != null) {
            val stopLabel = if (Locale.getDefault().language == "en") "Stop" else "停止"
            builder.addAction(0, stopLabel, stopActionIntent)
            builder.setDeleteIntent(stopActionIntent)
        }

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(notificationId, builder.build())
    }

    fun cancelNotification(context: Context, notificationId: Int) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.cancel(notificationId)
    }
}

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val alarmId = intent.getIntExtra(AlarmNotificationHelper.EXTRA_ALARM_ID, 1001)
        if (intent.action == AlarmNotificationHelper.ACTION_STOP_ALARM) {
            ActiveAlarmRingController.stop()
            AlarmNotificationHelper.cancelNotification(context, alarmId)
            return
        }

        val label = intent.getStringExtra(AlarmNotificationHelper.EXTRA_ALARM_LABEL)
            ?.takeIf { it.isNotBlank() } ?: context.getString(R.string.app_name)
        val soundEnabled = intent.getBooleanExtra(AlarmNotificationHelper.EXTRA_ALARM_SOUND_ENABLED, true)
        val vibrateEnabled = intent.getBooleanExtra(AlarmNotificationHelper.EXTRA_ALARM_VIBRATE_ENABLED, true)
        val soundUri = intent.getStringExtra(AlarmNotificationHelper.EXTRA_ALARM_SOUND_URI) ?: ""

        if (soundEnabled || vibrateEnabled) {
            ActiveAlarmRingController.start(
                context = context,
                playSound = soundEnabled,
                vibrate = vibrateEnabled,
                soundUriString = soundUri,
            )
        }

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

        AlarmNotificationHelper.showNotification(
            context = context,
            notificationId = alarmId,
            title = label,
            body = context.getString(R.string.app_name),
            stopActionIntent = stopPendingIntent,
        )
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
            return
        }
        val triggerAt = computeNextTriggerMillis(alarm)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (am.canScheduleExactAlarms()) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
            }
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
        } else {
            am.setExact(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
        }
    }

    fun cancel(context: Context, alarm: AlarmEntity) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        am.cancel(buildPendingIntent(context, alarm))
    }

    private fun buildPendingIntent(context: Context, alarm: AlarmEntity): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra(AlarmNotificationHelper.EXTRA_ALARM_ID, alarm.id)
            putExtra(AlarmNotificationHelper.EXTRA_ALARM_LABEL, alarm.label)
            putExtra(AlarmNotificationHelper.EXTRA_ALARM_SOUND_ENABLED, alarm.soundEnabled)
            putExtra(AlarmNotificationHelper.EXTRA_ALARM_VIBRATE_ENABLED, alarm.vibrateEnabled)
            putExtra(AlarmNotificationHelper.EXTRA_ALARM_SOUND_URI, alarm.soundUri)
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
