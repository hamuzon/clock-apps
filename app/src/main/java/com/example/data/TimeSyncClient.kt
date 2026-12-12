package com.example.data

import android.os.SystemClock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToLong

enum class EndpointType {
    NTP_SYNC,
    WORLD_TIME,
}

data class TimeEndpoint(
    val url: String,
    val type: EndpointType,
)

data class SyncResult(
    val success: Boolean,
    val anchorServerEpochMs: Long = 0L,
    val anchorElapsedMs: Long = 0L,
    val endpointUrl: String? = null,
    val offsetMs: Long = 0L,
    val syncedAtEpochMs: Long = 0L,
    val colo: String? = null,
)

object TimeSyncClient {
    const val SYNC_INTERVAL_MS: Long = 5 * 60 * 1000L
    private const val TIMEOUT_MS = 5000

    val endpoints = listOf(
        TimeEndpoint(
            url = "https://api-time.hamusata.f5.si/api/sync",
            type = EndpointType.NTP_SYNC,
        ),
        TimeEndpoint(
            url = "https://api-time.hamusata.f5.si/api/ip",
            type = EndpointType.WORLD_TIME,
        ),
        TimeEndpoint(
            url = "https://api-time.hamuzon-jp.f5.si/api/sync",
            type = EndpointType.NTP_SYNC,
        ),
        TimeEndpoint(
            url = "https://api-time.hamuzon-jp.f5.si/api/ip",
            type = EndpointType.WORLD_TIME,
        ),
    )

    suspend fun syncTime(): SyncResult = withContext(Dispatchers.IO) {
        for (endpoint in endpoints) {
            var connection: HttpURLConnection? = null
            try {
                val t1EpochMs = System.currentTimeMillis()
                val startElapsed = SystemClock.elapsedRealtime()
                connection = (URL(endpoint.url).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = TIMEOUT_MS
                    readTimeout = TIMEOUT_MS
                    useCaches = false
                    setRequestProperty("Cache-Control", "no-store")
                }

                val code = connection.responseCode
                if (code !in 200..299) {
                    continue
                }

                val body = connection.inputStream.bufferedReader().use { it.readText() }
                val receivedElapsed = SystemClock.elapsedRealtime()
                val t4EpochMs = t1EpochMs + (receivedElapsed - startElapsed).coerceAtLeast(0L)

                val json = JSONObject(body)
                val estimatedServerTimeMs = when (endpoint.type) {
                    EndpointType.NTP_SYNC -> {
                        val receiveSec = json.optDouble("receive_time", Double.NaN)
                        val transmitSec = json.optDouble("transmit_time", Double.NaN)
                        if (receiveSec.isNaN() || transmitSec.isNaN()) {
                            null
                        } else {
                            computeNtpEstimatedServerEpochMs(
                                t1ClientSendMs = t1EpochMs,
                                t2ServerReceiveSec = receiveSec,
                                t3ServerTransmitSec = transmitSec,
                                t4ClientReceiveMs = t4EpochMs,
                            )
                        }
                    }

                    EndpointType.WORLD_TIME -> {
                        val iso = json.optString("utc_datetime").ifBlank { json.optString("datetime") }
                        parseIso8601ToEpochMillis(iso)?.let { serverMs ->
                            val roundTrip = (receivedElapsed - startElapsed).coerceAtLeast(0L)
                            serverMs + roundTrip / 2L
                        }
                    }
                } ?: continue

                val colo = json.optString("colo").takeIf { it.isNotBlank() && it != "UNKNOWN" }
                return@withContext SyncResult(
                    success = true,
                    anchorServerEpochMs = estimatedServerTimeMs,
                    anchorElapsedMs = receivedElapsed,
                    endpointUrl = endpoint.url,
                    offsetMs = estimatedServerTimeMs - t4EpochMs,
                    syncedAtEpochMs = estimatedServerTimeMs,
                    colo = colo,
                )
            } catch (_: Exception) {
                // Try next API endpoint
            } finally {
                connection?.disconnect()
            }
        }
        SyncResult(success = false)
    }

    internal fun computeNtpEstimatedServerEpochMs(
        t1ClientSendMs: Long,
        t2ServerReceiveSec: Double,
        t3ServerTransmitSec: Double,
        t4ClientReceiveMs: Long,
    ): Long {
        val t1Sec = t1ClientSendMs / 1000.0
        val t4Sec = t4ClientReceiveMs / 1000.0
        val offsetSec = ((t2ServerReceiveSec - t1Sec) + (t3ServerTransmitSec - t4Sec)) / 2.0
        return t4ClientReceiveMs + (offsetSec * 1000.0).roundToLong()
    }

    internal fun parseIso8601ToEpochMillis(raw: String?): Long? {
        if (raw.isNullOrBlank()) return null
        val trimmed = raw.trim()

        val regex = Regex(
            """^(\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2})(?:\.(\d+))?(Z|[+-]\d{2}:?\d{2})?$""",
        )
        val match = regex.matchEntire(trimmed) ?: return null
        val basePart = match.groupValues[1]
        val fracPart = match.groupValues[2]
        val tzPart = match.groupValues[3]

        val millis = if (fracPart.isNotEmpty()) {
            fracPart.take(3).padEnd(3, '0').toIntOrNull() ?: 0
        } else {
            0
        }

        val tzOffsetMillis = when {
            tzPart.isEmpty() || tzPart == "Z" -> 0L
            else -> {
                val clean = tzPart.replace(":", "")
                val sign = if (clean.startsWith("-")) -1L else 1L
                val hrs = clean.substring(1, 3).toLongOrNull() ?: 0L
                val mins = clean.substring(3, 5).toLongOrNull() ?: 0L
                sign * ((hrs * 60L) + mins) * 60_000L
            }
        }

        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val baseEpoch = sdf.parse(basePart)?.time ?: return null
        return baseEpoch + millis - tzOffsetMillis
    }
}
