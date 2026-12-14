package com.example.data

import android.os.Build
import android.os.SystemClock
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.HttpURLConnection
import java.net.InetAddress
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
    val errorMessage: String? = null,
)

sealed interface CustomSyncTarget {
    data class NtpServer(val host: String, val port: Int) : CustomSyncTarget
    data class HttpApi(val url: String) : CustomSyncTarget
    data object Invalid : CustomSyncTarget
}

object TimeSyncClient {
    const val SYNC_INTERVAL_MS: Long = 5 * 60 * 1000L
    private const val HTTP_TIMEOUT_MS = 5000
    private const val NTP_TIMEOUT_MS = 4500
    private const val DEFAULT_NTP_PORT = 123
    private const val NTP_PACKET_SIZE = 48
    private const val NTP_MODE_CLIENT = 3
    private const val NTP_VERSION = 3
    private const val NTP_ORIGINATE_TIME_OFFSET = 24
    private const val NTP_RECEIVE_TIME_OFFSET = 32
    private const val NTP_TRANSMIT_TIME_OFFSET = 40
    private const val OFFSET_1900_TO_1970_SECONDS = 2_208_988_800L

    val hamusataEndpoints = listOf(
        TimeEndpoint(
            url = "https://api-time.hamusata.f5.si/api/sync",
            type = EndpointType.NTP_SYNC,
        ),
        TimeEndpoint(
            url = "https://api-time.hamusata.f5.si/api/ip",
            type = EndpointType.WORLD_TIME,
        ),
    )

    val hamuzonEndpoints = listOf(
        TimeEndpoint(
            url = "https://api-time.hamuzon-jp.f5.si/api/sync",
            type = EndpointType.NTP_SYNC,
        ),
        TimeEndpoint(
            url = "https://api-time.hamuzon-jp.f5.si/api/ip",
            type = EndpointType.WORLD_TIME,
        ),
    )

    val endpoints = hamusataEndpoints + hamuzonEndpoints

    val suggestedExternalNtpDomains = listOf(
        "ntp.nict.jp",
        "time.google.com",
        "time.cloudflare.com",
        "pool.ntp.org",
    )

    suspend fun syncTime(
        source: TimeSyncSource = TimeSyncSource.AUTO,
        customDomain: String = "",
    ): SyncResult = withContext(Dispatchers.IO) {
        when (source) {
            TimeSyncSource.AUTO -> syncFromHttpEndpoints(hamusataEndpoints + hamuzonEndpoints)
            TimeSyncSource.HAMUSATA -> syncFromHttpEndpoints(hamusataEndpoints)
            TimeSyncSource.HAMUZON_JP -> syncFromHttpEndpoints(hamuzonEndpoints)
            TimeSyncSource.CUSTOM_NTP -> syncFromCustomTarget(customDomain)
        }
    }

    private fun syncFromCustomTarget(rawInput: String): SyncResult {
        return when (val target = parseCustomSyncTarget(rawInput)) {
            is CustomSyncTarget.Invalid -> {
                SyncResult(
                    success = false,
                    errorMessage = "invalid_domain",
                )
            }

            is CustomSyncTarget.HttpApi -> {
                val cleanBase = target.url.trimEnd('/')
                val candidates = if (
                    cleanBase.endsWith("/api/sync") ||
                    cleanBase.endsWith("/api/ip")
                ) {
                    listOf(
                        TimeEndpoint(
                            url = cleanBase,
                            type = if (cleanBase.endsWith("/api/ip")) {
                                EndpointType.WORLD_TIME
                            } else {
                                EndpointType.NTP_SYNC
                            },
                        ),
                    )
                } else {
                    listOf(
                        TimeEndpoint("$cleanBase/api/sync", EndpointType.NTP_SYNC),
                        TimeEndpoint("$cleanBase/api/ip", EndpointType.WORLD_TIME),
                        TimeEndpoint(cleanBase, EndpointType.NTP_SYNC),
                        TimeEndpoint(cleanBase, EndpointType.WORLD_TIME),
                    )
                }
                syncFromHttpEndpoints(candidates)
            }

            is CustomSyncTarget.NtpServer -> {
                val ntpResult = querySntpServer(target.host, target.port)
                if (ntpResult.success) {
                    ntpResult
                } else {
                    val httpFallback = syncFromHttpEndpoints(
                        listOf(
                            TimeEndpoint(
                                "https://${target.host}/api/sync",
                                EndpointType.NTP_SYNC,
                            ),
                            TimeEndpoint(
                                "https://${target.host}/api/ip",
                                EndpointType.WORLD_TIME,
                            ),
                        ),
                    )
                    if (httpFallback.success) httpFallback else ntpResult
                }
            }
        }
    }

    private fun syncFromHttpEndpoints(targetEndpoints: List<TimeEndpoint>): SyncResult {
        var lastError: String? = null

        for (endpoint in targetEndpoints) {
            var connection: HttpURLConnection? = null

            try {
                val t1EpochMs = System.currentTimeMillis()
                val startElapsed = SystemClock.elapsedRealtime()

                connection = (URL(endpoint.url).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = HTTP_TIMEOUT_MS
                    readTimeout = HTTP_TIMEOUT_MS
                    useCaches = false

                    setRequestProperty("Cache-Control", "no-store")
                    setRequestProperty(
                        "User-Agent",
                        "HamuClock/${BuildConfig.APP_VERSION_NAME} (${BuildConfig.APPLICATION_ID}; Android ${Build.VERSION.RELEASE}; ${Build.MODEL})",
                    )
                }

                val code = connection.responseCode

                if (code !in 200..299) {
                    lastError = "HTTP $code"
                    continue
                }

                val body = connection.inputStream.bufferedReader().use { it.readText() }
                val receivedElapsed = SystemClock.elapsedRealtime()
                val t4EpochMs = t1EpochMs +
                    (receivedElapsed - startElapsed).coerceAtLeast(0L)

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
                        val iso = json.optString("utc_datetime")
                            .ifBlank { json.optString("datetime") }

                        parseIso8601ToEpochMillis(iso)?.let { serverMs ->
                            val roundTrip = (receivedElapsed - startElapsed).coerceAtLeast(0L)
                            serverMs + roundTrip / 2L
                        }
                    }
                } ?: continue

                val colo = json.optString("colo")
                    .takeIf { it.isNotBlank() && it != "UNKNOWN" }

                return SyncResult(
                    success = true,
                    anchorServerEpochMs = estimatedServerTimeMs,
                    anchorElapsedMs = receivedElapsed,
                    endpointUrl = endpoint.url,
                    offsetMs = estimatedServerTimeMs - t4EpochMs,
                    syncedAtEpochMs = estimatedServerTimeMs,
                    colo = colo,
                )
            } catch (e: Exception) {
                lastError = e.javaClass.simpleName
            } finally {
                connection?.disconnect()
            }
        }

        return SyncResult(
            success = false,
            errorMessage = lastError,
        )
    }

    private fun querySntpServer(host: String, port: Int): SyncResult {
        var socket: DatagramSocket? = null

        return try {
            val address = InetAddress.getByName(host)

            socket = DatagramSocket().apply {
                soTimeout = NTP_TIMEOUT_MS
            }

            val buffer = ByteArray(NTP_PACKET_SIZE)
            buffer[0] = ((NTP_VERSION shl 3) or NTP_MODE_CLIENT).toByte()

            val t1EpochMs = System.currentTimeMillis()
            val startElapsed = SystemClock.elapsedRealtime()

            writeNtpTimestamp(buffer, NTP_TRANSMIT_TIME_OFFSET, t1EpochMs)

            val request = DatagramPacket(buffer, buffer.size, address, port)
            socket.send(request)

            val response = DatagramPacket(buffer, buffer.size)
            socket.receive(response)

            val receivedElapsed = SystemClock.elapsedRealtime()
            val t4EpochMs = t1EpochMs +
                (receivedElapsed - startElapsed).coerceAtLeast(0L)

            val stratum = buffer[1].toInt() and 0xFF

            if (stratum == 0) {
                return SyncResult(
                    success = false,
                    errorMessage = "Stratum 0",
                )
            }

            val t2EpochMs = readNtpTimestampMillis(buffer, NTP_RECEIVE_TIME_OFFSET)
            val t3EpochMs = readNtpTimestampMillis(buffer, NTP_TRANSMIT_TIME_OFFSET)
            val t1ReadBack = readNtpTimestampMillis(buffer, NTP_ORIGINATE_TIME_OFFSET)

            val effectiveT1 = if (t1ReadBack > 0L) {
                t1ReadBack
            } else {
                t1EpochMs
            }

            val estimatedServerTimeMs = computeNtpEstimatedServerEpochMs(
                t1ClientSendMs = effectiveT1,
                t2ServerReceiveSec = t2EpochMs / 1000.0,
                t3ServerTransmitSec = t3EpochMs / 1000.0,
                t4ClientReceiveMs = t4EpochMs,
            )

            SyncResult(
                success = true,
                anchorServerEpochMs = estimatedServerTimeMs,
                anchorElapsedMs = receivedElapsed,
                endpointUrl = if (port == DEFAULT_NTP_PORT) {
                    "ntp://$host"
                } else {
                    "ntp://$host:$port"
                },
                offsetMs = estimatedServerTimeMs - t4EpochMs,
                syncedAtEpochMs = estimatedServerTimeMs,
                colo = "NTP Stratum $stratum",
            )
        } catch (e: Exception) {
            SyncResult(
                success = false,
                errorMessage = e.message ?: e.javaClass.simpleName,
            )
        } finally {
            socket?.close()
        }
    }

    internal fun parseCustomSyncTarget(raw: String): CustomSyncTarget {
        val trimmed = raw.trim()

        if (trimmed.isBlank()) {
            return CustomSyncTarget.Invalid
        }

        if (
            trimmed.startsWith("https://", ignoreCase = true) ||
            trimmed.startsWith("http://", ignoreCase = true)
        ) {
            return runCatching {
                val url = URL(trimmed)

                if (url.host.isNullOrBlank()) {
                    CustomSyncTarget.Invalid
                } else {
                    CustomSyncTarget.HttpApi(trimmed)
                }
            }.getOrDefault(CustomSyncTarget.Invalid)
        }

        val withoutScheme = trimmed
            .removePrefix("ntp://")
            .removePrefix("NTP://")
            .substringBefore("/")
            .trim()

        if (withoutScheme.isBlank() || withoutScheme.contains(" ")) {
            return CustomSyncTarget.Invalid
        }

        val colonIdx = withoutScheme.lastIndexOf(':')

        return if (colonIdx > 0 && !withoutScheme.startsWith("[")) {
            val host = withoutScheme.substring(0, colonIdx).trim()
            val port = withoutScheme.substring(colonIdx + 1).toIntOrNull()

            if (host.isBlank() || port == null || port !in 1..65535) {
                CustomSyncTarget.Invalid
            } else {
                CustomSyncTarget.NtpServer(host, port)
            }
        } else {
            val cleanHost = withoutScheme.trim('[', ']')

            if (cleanHost.isBlank()) {
                CustomSyncTarget.Invalid
            } else {
                CustomSyncTarget.NtpServer(cleanHost, DEFAULT_NTP_PORT)
            }
        }
    }

    internal fun writeNtpTimestamp(
        buffer: ByteArray,
        offset: Int,
        epochMillis: Long,
    ) {
        val seconds = (epochMillis / 1000L) + OFFSET_1900_TO_1970_SECONDS
        val millisRemainder = epochMillis % 1000L
        val fraction = (millisRemainder * 0x100000000L) / 1000L

        var sec = seconds

        buffer[offset] = ((sec ushr 24) and 0xFF).toByte()
        buffer[offset + 1] = ((sec ushr 16) and 0xFF).toByte()
        buffer[offset + 2] = ((sec ushr 8) and 0xFF).toByte()
        buffer[offset + 3] = (sec and 0xFF).toByte()

        buffer[offset + 4] = ((fraction ushr 24) and 0xFF).toByte()
        buffer[offset + 5] = ((fraction ushr 16) and 0xFF).toByte()
        buffer[offset + 6] = ((fraction ushr 8) and 0xFF).toByte()
        buffer[offset + 7] = (fraction and 0xFF).toByte()
    }

    internal fun readNtpTimestampMillis(
        buffer: ByteArray,
        offset: Int,
    ): Long {
        val seconds = readUnsigned32(buffer, offset)
        val fraction = readUnsigned32(buffer, offset + 4)

        if (seconds == 0L && fraction == 0L) {
            return 0L
        }

        val unixSeconds = seconds - OFFSET_1900_TO_1970_SECONDS
        val millis = (fraction * 1000L) / 0x100000000L

        return unixSeconds * 1000L + millis
    }

    private fun readUnsigned32(buffer: ByteArray, offset: Int): Long {
        val b0 = buffer[offset].toLong() and 0xFFL
        val b1 = buffer[offset + 1].toLong() and 0xFFL
        val b2 = buffer[offset + 2].toLong() and 0xFFL
        val b3 = buffer[offset + 3].toLong() and 0xFFL

        return (b0 shl 24) or (b1 shl 16) or (b2 shl 8) or b3
    }

    internal fun computeNtpEstimatedServerEpochMs(
        t1ClientSendMs: Long,
        t2ServerReceiveSec: Double,
        t3ServerTransmitSec: Double,
        t4ClientReceiveMs: Long,
    ): Long {
        val t1Sec = t1ClientSendMs / 1000.0
        val t4Sec = t4ClientReceiveMs / 1000.0

        val offsetSec = (
            (t2ServerReceiveSec - t1Sec) +
                (t3ServerTransmitSec - t4Sec)
            ) / 2.0

        return t4ClientReceiveMs + (offsetSec * 1000.0).roundToLong()
    }

    internal fun parseIso8601ToEpochMillis(raw: String?): Long? {
        if (raw.isNullOrBlank()) {
            return null
        }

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

        val sdf = SimpleDateFormat(
            "yyyy-MM-dd'T'HH:mm:ss",
            Locale.US,
        ).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }

        val baseEpoch = sdf.parse(basePart)?.time ?: return null

        return baseEpoch + millis - tzOffsetMillis
    }
}
