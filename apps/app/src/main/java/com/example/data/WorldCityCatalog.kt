package com.example.data

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs

data class WorldCityInfo(
    val zoneId: String,
    val nameJa: String,
    val countryJa: String,
    val nameEn: String = nameJa,
    val countryEn: String = countryJa,
    val searchKeywords: String = "",
) {
    fun displayName(isEnglish: Boolean): String = if (isEnglish) nameEn else nameJa
    fun displayCountry(isEnglish: Boolean): String = if (isEnglish) countryEn else countryJa
}

object WorldCityCatalog {
    private val timeZoneCache = ConcurrentHashMap<String, TimeZone>()

    fun getTimeZone(zoneId: String): TimeZone {
        if (zoneId.isBlank()) return TimeZone.getDefault()
        return timeZoneCache.getOrPut(zoneId) { TimeZone.getTimeZone(zoneId) }
    }

    private val shortDateFormatEn = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue(): SimpleDateFormat = SimpleDateFormat("yy/MM/dd (E)", Locale.US)
    }
    private val shortDateFormatJa = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue(): SimpleDateFormat = SimpleDateFormat("yy/MM/dd (E)", Locale.JAPAN)
    }

    private val priorityZoneOrder = listOf(
        "Asia/Tokyo",
        "UTC",
    )

    val cities: List<WorldCityInfo> by lazy {
        priorityZoneOrder.map { buildZoneInfo(it) }
    }

    val allTimeZones: List<WorldCityInfo> by lazy {
        val prioritySet = priorityZoneOrder.toSet()
        val jaMapKeys = JapaneseTimezoneNames.cityJaMap.keys
        val allSystemIds = TimeZone.getAvailableIDs().toSet()

        val orderedIds = buildList {
            priorityZoneOrder.forEach { if (it in allSystemIds || it in jaMapKeys) add(it) }
            jaMapKeys.filter { it !in prioritySet }.sorted().forEach { add(it) }
            allSystemIds
                .filter { it !in prioritySet && it !in jaMapKeys }
                .sortedWith(
                    compareBy<String>(
                        { id ->
                            when {
                                id.startsWith("Etc/") -> 2
                                id.contains('/') -> 0
                                else -> 1
                            }
                        },
                        { it },
                    ),
                )
                .forEach { add(it) }
        }.distinct()

        orderedIds.map { buildZoneInfo(it) }
    }

    private val allTimeZonesMap: Map<String, WorldCityInfo> by lazy {
        allTimeZones.associateBy { it.zoneId }
    }

    private fun buildZoneInfo(zoneId: String): WorldCityInfo {
        val mappedJa = JapaneseTimezoneNames.cityJaMap[zoneId]
        val englishCity = if (zoneId == "UTC" || zoneId == "Etc/UTC") {
            "UTC"
        } else if (zoneId.contains('/')) {
            zoneId.substringAfterLast('/').replace('_', ' ')
        } else {
            zoneId
        }
        val tz = TimeZone.getTimeZone(zoneId)
        val longNameEn = tz.getDisplayName(false, TimeZone.LONG, Locale.US)
        val englishRegion = when {
            zoneId == "UTC" || zoneId == "Etc/UTC" -> "Coordinated Universal Time"
            zoneId.contains('/') -> zoneId.substringBefore('/')
            else -> longNameEn
        }

        val (nameJa, countryJa) = if (mappedJa != null) {
            parseCityAndCountry(mappedJa, zoneId)
        } else {
            englishCity to regionNameJa(zoneId)
        }

        val nowMs = System.currentTimeMillis()
        val shortNameEn = formatZoneAbbreviation(tz, nowMs)
        val longNameJa = tz.getDisplayName(false, TimeZone.LONG, Locale.JAPAN)
        val utcStr = formatUtcOffset(tz, nowMs)
        val extraAlias = when (zoneId) {
            "Asia/Tokyo" -> "JST 日本標準時 Japan"
            "UTC", "Etc/UTC" -> "UTC UCT 協定世界時 GMT"
            else -> ""
        }

        return WorldCityInfo(
            zoneId = zoneId,
            nameJa = nameJa,
            countryJa = countryJa,
            nameEn = englishCity,
            countryEn = englishRegion,
            searchKeywords = "$zoneId $nameJa $countryJa $englishCity $englishRegion $shortNameEn $longNameJa $longNameEn $utcStr $extraAlias"
                .lowercase(Locale.US),
        )
    }

    private fun parseCityAndCountry(rawJa: String, zoneId: String): Pair<String, String> {
        val openIdx = rawJa.indexOf('（')
        val closeIdx = rawJa.lastIndexOf('）')
        if (openIdx > 0 && closeIdx > openIdx) {
            val city = rawJa.substring(0, openIdx).trim()
            val country = rawJa.substring(openIdx + 1, closeIdx).trim()
            return city to country
        }
        val subtitle = when (zoneId) {
            "UTC", "GMT" -> "世界標準時"
            else -> regionNameJa(zoneId)
        }
        return rawJa to subtitle
    }

    private fun regionNameJa(zoneId: String): String {
        return when (zoneId.substringBefore('/', "")) {
            "Asia" -> "アジア"
            "Europe" -> "ヨーロッパ"
            "America" -> "アメリカ大陸"
            "Africa" -> "アフリカ"
            "Pacific" -> "太平洋"
            "Atlantic" -> "大西洋"
            "Indian" -> "インド洋"
            "Australia" -> "オーストラリア"
            "Antarctica" -> "南極"
            "Arctic" -> "北極"
            "Etc" -> "UTC / GMT"
            "US" -> "アメリカ合衆国"
            "Canada" -> "カナダ"
            "Brazil" -> "ブラジル"
            "Mexico" -> "メキシコ"
            else -> "標準タイムゾーン"
        }
    }

    fun findByZoneId(zoneId: String): WorldCityInfo {
        return allTimeZonesMap[zoneId] ?: buildZoneInfo(zoneId)
    }

    fun searchTimeZones(
        query: String,
        excludedZoneIds: Set<String> = emptySet(),
    ): List<WorldCityInfo> {
        val q = query.trim().lowercase(Locale.US)
        if (q.isEmpty()) {
            return if (excludedZoneIds.isEmpty()) {
                allTimeZones
            } else {
                allTimeZones.filter { it.zoneId !in excludedZoneIds }
            }
        }
        return allTimeZones.filter { zone ->
            zone.zoneId !in excludedZoneIds && (
                zone.searchKeywords.contains(q) ||
                    zone.nameJa.lowercase(Locale.US).contains(q) ||
                    zone.countryJa.lowercase(Locale.US).contains(q) ||
                    zone.zoneId.lowercase(Locale.US).contains(q)
                )
        }
    }

    fun formatZoneAbbreviation(tz: TimeZone, epochMillis: Long): String {
        if (tz.id == "UTC" || tz.id == "Etc/UTC") return "UTC"
        if (tz.id == "Asia/Tokyo") return "JST"
        val isDst = tz.inDaylightTime(Date(epochMillis))
        return tz.getDisplayName(isDst, TimeZone.SHORT, Locale.US)
    }

    fun isDaylightSavingActive(tz: TimeZone, epochMillis: Long): Boolean {
        return tz.inDaylightTime(Date(epochMillis))
    }

    fun formatUtcOffset(tz: TimeZone, epochMillis: Long): String {
        val offsetMs = tz.getOffset(epochMillis)
        val sign = if (offsetMs >= 0) "+" else "-"
        val totalMinutes = abs(offsetMs) / 60_000
        val hours = totalMinutes / 60
        val minutes = totalMinutes % 60
        return String.format(Locale.US, "UTC%s%02d:%02d", sign, hours, minutes)
    }

    fun formatDiffFromLocal(
        targetTz: TimeZone,
        localTz: TimeZone,
        epochMillis: Long,
        isEnglish: Boolean = false,
    ): String {
        val diffMs = targetTz.getOffset(epochMillis) - localTz.getOffset(epochMillis)
        if (diffMs == 0) return if (isEnglish) "Same time" else "時差なし"
        val sign = if (diffMs > 0) "+" else "-"
        val totalMinutes = abs(diffMs) / 60_000
        val hours = totalMinutes / 60
        val mins = totalMinutes % 60
        return if (isEnglish) {
            if (mins == 0) "${sign}${hours}h" else "${sign}${hours}h ${mins}m"
        } else {
            if (mins == 0) "${sign}${hours}時間" else "${sign}${hours}時間${mins}分"
        }
    }

    fun getRelativeDayLabel(targetTz: TimeZone, localTz: TimeZone, epochMillis: Long): String {
        val localCal = Calendar.getInstance(localTz).apply { timeInMillis = epochMillis }
        val targetCal = Calendar.getInstance(targetTz).apply { timeInMillis = epochMillis }
        val localDayVal = localCal.get(Calendar.YEAR) * 400 + localCal.get(Calendar.DAY_OF_YEAR)
        val targetDayVal = targetCal.get(Calendar.YEAR) * 400 + targetCal.get(Calendar.DAY_OF_YEAR)
        return when {
            targetDayVal > localDayVal -> "明日"
            targetDayVal < localDayVal -> "昨日"
            else -> "今日"
        }
    }

    fun isDaytime(tz: TimeZone, epochMillis: Long): Boolean {
        val cal = Calendar.getInstance(tz).apply { timeInMillis = epochMillis }
        return cal.get(Calendar.HOUR_OF_DAY) in 6..17
    }

    fun formatTime(
        epochMillis: Long,
        tz: TimeZone,
        showSeconds: Boolean = true,
        use24Hour: Boolean = true,
    ): String {
        val cal = Calendar.getInstance(tz).apply { timeInMillis = epochMillis }
        val hour24 = cal.get(Calendar.HOUR_OF_DAY)
        val minute = cal.get(Calendar.MINUTE)
        val second = cal.get(Calendar.SECOND)
        return if (use24Hour) {
            if (showSeconds) {
                String.format(Locale.US, "%02d:%02d:%02d", hour24, minute, second)
            } else {
                String.format(Locale.US, "%02d:%02d", hour24, minute)
            }
        } else {
            val hour12 = (hour24 % 12).let { if (it == 0) 12 else it }
            val amPm = if (hour24 < 12) "AM" else "PM"
            if (showSeconds) {
                String.format(Locale.US, "%02d:%02d:%02d %s", hour12, minute, second, amPm)
            } else {
                String.format(Locale.US, "%02d:%02d %s", hour12, minute, amPm)
            }
        }
    }

    fun formatShortDate(
        epochMillis: Long,
        tz: TimeZone,
        isEnglish: Boolean = false,
    ): String {
        val fmt = (if (isEnglish) shortDateFormatEn else shortDateFormatJa).get()!!
        fmt.timeZone = tz
        return fmt.format(Date(epochMillis))
    }
}
