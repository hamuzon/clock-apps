package com.example

import com.example.alarm.AlarmScheduler
import com.example.data.AlarmEntity
import com.example.data.ClockSettings
import com.example.data.TimeSyncClient
import com.example.data.WorldCityCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class ExampleUnitTest {
    @Test
    fun parseWorldTimeIso8601WithOffset() {
        val ms = TimeSyncClient.parseIso8601ToEpochMillis("2026-12-12T07:35:02.123456+00:00")
        assertEquals(1797060902123L, ms)
    }

    @Test
    fun parseUtcZTimestamp() {
        val ms = TimeSyncClient.parseIso8601ToEpochMillis("2026-12-12T07:35:02.5Z")
        assertEquals(1797060902500L, ms)
    }

    @Test
    fun parseInvalidIso8601ReturnsNull() {
        assertNull(TimeSyncClient.parseIso8601ToEpochMillis("not-a-date"))
    }

    @Test
    fun ntpOffsetCalculationCompensatesLatency() {
        val estimatedAtReceive = TimeSyncClient.computeNtpEstimatedServerEpochMs(
            t1ClientSendMs = 1_000_000L,
            t2ServerReceiveSec = 1000.550,
            t3ServerTransmitSec = 1000.550,
            t4ClientReceiveMs = 1_000_100L,
        )
        assertEquals(1_000_600L, estimatedAtReceive)
    }

    @Test
    fun worldCityUtcOffsetFormattingIsAccurate() {
        val tokyo = TimeZone.getTimeZone("Asia/Tokyo")
        val utc = TimeZone.getTimeZone("UTC")
        assertEquals("UTC+09:00", WorldCityCatalog.formatUtcOffset(tokyo, 1_700_000_000_000L))
        assertEquals("UTC+00:00", WorldCityCatalog.formatUtcOffset(utc, 1_700_000_000_000L))
    }

    @Test
    fun worldCityTimeFormatRespects12And24Hour() {
        val utc = TimeZone.getTimeZone("UTC")
        val sampleUtcMs = 1797082205000L // 2026-12-12 13:30:05 UTC
        assertEquals("13:30:05", WorldCityCatalog.formatTime(sampleUtcMs, utc, showSeconds = true, use24Hour = true))
        assertEquals("01:30:05 PM", WorldCityCatalog.formatTime(sampleUtcMs, utc, showSeconds = true, use24Hour = false))
    }

    @Test
    fun clockSettingsDefaultValuesEnableAutoHideBar() {
        val defaults = ClockSettings()
        assertTrue(defaults.autoHideClockBar)
        assertEquals(3, defaults.barAutoHideSeconds)
        assertTrue(defaults.keepScreenOn)
        assertTrue(defaults.use24HourFormat)
        assertTrue(defaults.showSeconds)
        assertTrue(defaults.showDate)
        assertTrue(defaults.burnInProtection)
        assertTrue(defaults.hideWorldClockModeBar)
        assertTrue(defaults.timerSoundEnabled)
        assertTrue(defaults.timerVibrateEnabled)
    }

    @Test
    fun oneTimeAlarmSchedulesIntoTheFuture() {
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 11, 10, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val alarm = AlarmEntity(id = 1, hour = 9, minute = 30, enabled = true, repeatDaysMask = 0)
        val trigger = AlarmScheduler.computeNextTriggerMillis(alarm, cal.timeInMillis)
        assertTrue(trigger > cal.timeInMillis)
    }
}
