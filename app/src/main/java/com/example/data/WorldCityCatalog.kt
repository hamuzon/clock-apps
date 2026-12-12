package com.example.data

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs

data class WorldCityInfo(
    val zoneId: String,
    val nameJa: String,
    val countryJa: String,
)

object WorldCityCatalog {
    val cities: List<WorldCityInfo> = listOf(
        WorldCityInfo("Asia/Tokyo", "東京", "日本"),
        WorldCityInfo("UTC", "協定世界時 (UTC)", "世界標準時"),
        WorldCityInfo("Europe/London", "ロンドン", "イギリス"),
        WorldCityInfo("America/New_York", "ニューヨーク", "アメリカ"),
        WorldCityInfo("America/Los_Angeles", "ロサンゼルス", "アメリカ"),
        WorldCityInfo("America/Chicago", "シカゴ", "アメリカ"),
        WorldCityInfo("America/Toronto", "トロント", "カナダ"),
        WorldCityInfo("America/Sao_Paulo", "サンパウロ", "ブラジル"),
        WorldCityInfo("Europe/Paris", "パリ", "フランス"),
        WorldCityInfo("Europe/Berlin", "ベルリン", "ドイツ"),
        WorldCityInfo("Europe/Rome", "ローマ", "イタリア"),
        WorldCityInfo("Europe/Madrid", "マドリード", "スペイン"),
        WorldCityInfo("Europe/Zurich", "チューリッヒ", "スイス"),
        WorldCityInfo("Europe/Amsterdam", "アムステルダム", "オランダ"),
        WorldCityInfo("Europe/Stockholm", "ストックホルム", "スウェーデン"),
        WorldCityInfo("Europe/Istanbul", "イスタンブール", "トルコ"),
        WorldCityInfo("Asia/Seoul", "ソウル", "韓国"),
        WorldCityInfo("Asia/Taipei", "台北", "台湾"),
        WorldCityInfo("Asia/Shanghai", "上海", "中国"),
        WorldCityInfo("Asia/Hong_Kong", "香港", "中国"),
        WorldCityInfo("Asia/Singapore", "シンガポール", "シンガポール"),
        WorldCityInfo("Asia/Bangkok", "バンコク", "タイ"),
        WorldCityInfo("Asia/Jakarta", "ジャカルタ", "インドネシア"),
        WorldCityInfo("Asia/Manila", "マニラ", "フィリピン"),
        WorldCityInfo("Asia/Kolkata", "ニューデリー", "インド"),
        WorldCityInfo("Asia/Dubai", "ドバイ", "アラブ首長国連邦"),
        WorldCityInfo("Asia/Riyadh", "リヤド", "サウジアラビア"),
        WorldCityInfo("Australia/Sydney", "シドニー", "オーストラリア"),
        WorldCityInfo("Australia/Melbourne", "メルボルン", "オーストラリア"),
        WorldCityInfo("Pacific/Auckland", "オークランド", "ニュージーランド"),
        WorldCityInfo("Pacific/Honolulu", "ホノルル", "アメリカ"),
        WorldCityInfo("America/Anchorage", "アンカレッジ", "アメリカ"),
        WorldCityInfo("America/Mexico_City", "メキシコシティ", "メキシコ"),
        WorldCityInfo("America/Buenos_Aires", "ブエノスアイレス", "アルゼンチン"),
        WorldCityInfo("Africa/Cairo", "カイロ", "エジプト"),
        WorldCityInfo("Africa/Johannesburg", "ヨハネスブルグ", "南アフリカ"),
        WorldCityInfo("Africa/Nairobi", "ナイロビ", "ケニア"),
    )

    fun findByZoneId(zoneId: String): WorldCityInfo {
        return cities.find { it.zoneId == zoneId } ?: run {
            val shortName = zoneId.substringAfterLast("/").replace('_', ' ')
            WorldCityInfo(zoneId, shortName, zoneId.substringBefore("/"))
        }
    }

    fun formatUtcOffset(tz: TimeZone, epochMillis: Long): String {
        val offsetMs = tz.getOffset(epochMillis)
        val sign = if (offsetMs >= 0) "+" else "-"
        val totalMinutes = abs(offsetMs) / 60_000
        val hours = totalMinutes / 60
        val minutes = totalMinutes % 60
        return String.format(Locale.US, "UTC%s%02d:%02d", sign, hours, minutes)
    }

    fun formatDiffFromLocal(targetTz: TimeZone, localTz: TimeZone, epochMillis: Long): String {
        val diffMs = targetTz.getOffset(epochMillis) - localTz.getOffset(epochMillis)
        if (diffMs == 0) return "時差なし"
        val sign = if (diffMs > 0) "+" else "-"
        val totalMinutes = abs(diffMs) / 60_000
        val hours = totalMinutes / 60
        val mins = totalMinutes % 60
        return if (mins == 0) "${sign}${hours}時間" else "${sign}${hours}時間${mins}分"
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
        val pattern = when {
            use24Hour && showSeconds -> "HH:mm:ss"
            use24Hour && !showSeconds -> "HH:mm"
            !use24Hour && showSeconds -> "hh:mm:ss a"
            else -> "hh:mm a"
        }
        return SimpleDateFormat(pattern, Locale.US).apply { timeZone = tz }.format(Date(epochMillis))
    }

    fun formatShortDate(epochMillis: Long, tz: TimeZone): String {
        return SimpleDateFormat("yy/MM/dd (E)", Locale.JAPAN).apply { timeZone = tz }.format(Date(epochMillis))
    }
}
