package com.example

import com.example.alarm.AlarmScheduler
import com.example.data.AlarmEntity
import com.example.data.AppLanguage
import com.example.data.ClockSettings
import com.example.data.DEFAULT_WORLD_CITIES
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
        val utc = WorldCityCatalog.getTimeZone("UTC")
        val sampleUtcMs = 1797082205000L // 2026-12-12 13:30:05 UTC
        assertEquals("13:30:05", WorldCityCatalog.formatTime(sampleUtcMs, utc, showSeconds = true, use24Hour = true))
        assertEquals("01:30:05 PM", WorldCityCatalog.formatTime(sampleUtcMs, utc, showSeconds = true, use24Hour = false))
        assertEquals("01:30 PM", WorldCityCatalog.formatTime(sampleUtcMs, utc, showSeconds = false, use24Hour = false))

        val midnightUtcMs = 1797033605000L // 2026-12-12 00:00:05 UTC
        assertEquals("00:00:05", WorldCityCatalog.formatTime(midnightUtcMs, utc, showSeconds = true, use24Hour = true))
        assertEquals("12:00:05 AM", WorldCityCatalog.formatTime(midnightUtcMs, utc, showSeconds = true, use24Hour = false))
        assertTrue(WorldCityCatalog.formatShortDate(sampleUtcMs, utc, isEnglish = true).startsWith("26/12/12"))
    }

    @Test
    fun clockSettingsDefaultValuesEnableAutoHideBar() {
        val defaults = ClockSettings()
        assertEquals(AppLanguage.JA, defaults.appLanguage)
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
    fun allIanaTimeZonesAreSupportedAndSearchable() {
        val allIds = TimeZone.getAvailableIDs().toSet()
        val catalogIds = WorldCityCatalog.allTimeZones.map { it.zoneId }.toSet()
        assertTrue(catalogIds.containsAll(allIds))
        assertEquals(listOf("Asia/Tokyo", "UTC"), DEFAULT_WORLD_CITIES)

        val tokyo = WorldCityCatalog.findByZoneId("Asia/Tokyo")
        assertEquals("東京", tokyo.nameJa)
        assertEquals("日本", tokyo.countryJa)

        val syowa = WorldCityCatalog.findByZoneId("Antarctica/Syowa")
        assertEquals("昭和基地", syowa.nameJa)
        assertEquals("南極", syowa.countryJa)

        assertTrue(WorldCityCatalog.searchTimeZones("JST").any { it.zoneId == "Asia/Tokyo" })
        assertTrue(WorldCityCatalog.searchTimeZones("Chatham").any { it.zoneId == "Pacific/Chatham" })
        assertTrue(WorldCityCatalog.searchTimeZones("UTC+05:45").any { it.zoneId == "Asia/Kathmandu" })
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

    @Test
    fun bilingualCatalogAndAlarmFormattingWorkInBothLanguages() {
        val tokyo = WorldCityCatalog.findByZoneId("Asia/Tokyo")
        assertEquals("東京", tokyo.displayName(isEnglish = false))
        assertEquals("Tokyo", tokyo.displayName(isEnglish = true))

        val tokyoTz = TimeZone.getTimeZone("Asia/Tokyo")
        val utcTz = TimeZone.getTimeZone("UTC")
        assertEquals("+9時間", WorldCityCatalog.formatDiffFromLocal(tokyoTz, utcTz, 1_700_000_000_000L, isEnglish = false))
        assertEquals("+9h", WorldCityCatalog.formatDiffFromLocal(tokyoTz, utcTz, 1_700_000_000_000L, isEnglish = true))

        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 11, 8, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val alarm = AlarmEntity(id = 2, hour = 9, minute = 30, enabled = true, repeatDaysMask = 0)
        assertEquals(
            "次のアラームまで 1時間30分",
            AlarmScheduler.formatTimeUntilNextAlarm(listOf(alarm), cal.timeInMillis, isEnglish = false),
        )
        assertEquals(
            "Next alarm in 1h 30m",
            AlarmScheduler.formatTimeUntilNextAlarm(listOf(alarm), cal.timeInMillis, isEnglish = true),
        )
    }

    @Test
    fun alarmSoundFieldsAndMultiTimerProgressAreConsistent() {
        val alarm = AlarmEntity(
            id = 5,
            hour = 6,
            minute = 45,
            soundUri = "content://media/internal/audio/media/42",
            soundName = "Argon",
        )
        assertEquals("content://media/internal/audio/media/42", alarm.soundUri)
        assertEquals("Argon", alarm.soundName)

        val item = com.example.ui.TimerItemState(
            id = 2,
            label = "Pasta",
            totalDurationMs = 120_000L,
            remainingMs = 60_000L,
        )
        assertEquals(0.5f, item.progress, 0.001f)
    }

    @Test
    fun customNtpTargetParsingAndTimestampRoundTrip() {
        val nict = TimeSyncClient.parseCustomSyncTarget("ntp.nict.jp")
        assertEquals(com.example.data.CustomSyncTarget.NtpServer("ntp.nict.jp", 123), nict)

        val customPort = TimeSyncClient.parseCustomSyncTarget("ntp://time.google.com:1123")
        assertEquals(com.example.data.CustomSyncTarget.NtpServer("time.google.com", 1123), customPort)

        val httpTarget = TimeSyncClient.parseCustomSyncTarget("https://api-time.hamusata.f5.si/api/sync")
        assertEquals(
            com.example.data.CustomSyncTarget.HttpApi("https://api-time.hamusata.f5.si/api/sync"),
            httpTarget,
        )

        assertEquals(com.example.data.CustomSyncTarget.Invalid, TimeSyncClient.parseCustomSyncTarget("   "))

        val packet = ByteArray(48)
        val expectedMs = 1_797_082_205_500L
        TimeSyncClient.writeNtpTimestamp(packet, 40, expectedMs)
        val decodedMs = TimeSyncClient.readNtpTimestampMillis(packet, 40)
        assertTrue(kotlin.math.abs(decodedMs - expectedMs) <= 2L)
    }
}
