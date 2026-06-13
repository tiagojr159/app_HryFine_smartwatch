package com.openwatch.connect.data.repository

import android.content.Context
import com.openwatch.connect.data.ble.BleManager
import com.openwatch.connect.data.database.BleLogDao
import com.openwatch.connect.data.database.DeviceDao
import com.openwatch.connect.data.database.DeviceEntity
import com.openwatch.connect.data.database.WatchMetricDao
import com.openwatch.connect.data.database.toEntity
import com.openwatch.connect.data.protocol.SmartwatchProtocolInterpreter
import com.openwatch.connect.domain.model.BleLog
import com.openwatch.connect.domain.model.BleLogType
import com.openwatch.connect.domain.model.WatchDashboard
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.Serializable
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.io.File

class BleRepository(
    context: Context,
    val bleManager: BleManager,
    private val logDao: BleLogDao,
    private val deviceDao: DeviceDao,
    private val metricDao: WatchMetricDao,
    private val protocolInterpreter: SmartwatchProtocolInterpreter
) {
    private val snapshotFile = File(context.filesDir, "watch_data.json")
    private val scope = CoroutineScope(Dispatchers.IO)
    private val _dashboard = MutableStateFlow(WatchDashboard())
    val dashboard: StateFlow<WatchDashboard> = _dashboard.asStateFlow()
    private val _dashboardJson = MutableStateFlow("{}")
    val dashboardJson: StateFlow<String> = _dashboardJson.asStateFlow()

    val persistedLogs: Flow<List<BleLog>> =
        logDao.observeAll().map { entities -> entities.map { it.toDomain() } }

    init {
        scope.launch {
            bleManager.logs.collect { log ->
                logDao.insert(log.toEntity())
                if (log.type in incomingPacketTypes) {
                    updateDashboard(interpretIncomingLog(log, _dashboard.value))
                }
            }
        }
    }

    fun startScan() = bleManager.startScan()
    fun stopScan() = bleManager.stopScan()

    fun connect(address: String) {
        bleManager.scanResults.value.firstOrNull { it.address == address }?.let { device ->
            scope.launch {
                deviceDao.upsert(
                    DeviceEntity(
                        address = device.address,
                        name = device.name,
                        lastRssi = device.rssi,
                        lastSeenMillis = device.lastSeenMillis,
                        connectedOnce = true
                    )
                )
            }
        }
        bleManager.connect(address)
    }

    fun disconnect() = bleManager.disconnect()

    fun read(serviceUuid: UUID, characteristicUuid: UUID) =
        bleManager.read(serviceUuid, characteristicUuid)

    fun write(serviceUuid: UUID, characteristicUuid: UUID, payload: ByteArray) =
        bleManager.write(serviceUuid, characteristicUuid, payload)

    fun enableNotifications(serviceUuid: UUID, characteristicUuid: UUID) =
        bleManager.setNotifyOrIndicate(serviceUuid, characteristicUuid, true, indication = false)

    fun enableIndications(serviceUuid: UUID, characteristicUuid: UUID) =
        bleManager.setNotifyOrIndicate(serviceUuid, characteristicUuid, true, indication = true)

    fun syncTime(serviceUuid: UUID, characteristicUuid: UUID) {
        write(
            serviceUuid,
            characteristicUuid,
            protocolInterpreter.buildTimeSyncCommand(System.currentTimeMillis() / 1000)
        )
    }

    fun syncDate(serviceUuid: UUID, characteristicUuid: UUID) {
        write(
            serviceUuid,
            characteristicUuid,
            protocolInterpreter.buildDateSyncCommand(System.currentTimeMillis() / 1000)
        )
    }

    fun requestSteps(serviceUuid: UUID, characteristicUuid: UUID) {
        write(serviceUuid, characteristicUuid, protocolInterpreter.buildStepsRequestCommand())
    }

    fun requestHeartRate(serviceUuid: UUID, characteristicUuid: UUID) {
        write(serviceUuid, characteristicUuid, protocolInterpreter.buildHeartRateRequestCommand())
    }

    fun requestBattery(serviceUuid: UUID, characteristicUuid: UUID) {
        write(serviceUuid, characteristicUuid, protocolInterpreter.buildBatteryRequestCommand())
    }

    fun markMonitoringStarted() {
        updateDashboard(_dashboard.value.copy(lastUpdatedMillis = System.currentTimeMillis()))
    }

    fun sendWallpaperColor(serviceUuid: UUID, characteristicUuid: UUID, colorRgb565: Int) {
        write(serviceUuid, characteristicUuid, protocolInterpreter.buildWallpaperCommand(colorRgb565))
    }

    suspend fun exportLogsJson(): String {
        val logs = logDao.getAllAscending().map {
            ExportLog(
                timestamp = iso8601(it.timestampMillis),
                deviceAddress = it.deviceAddress,
                type = it.type,
                serviceUuid = it.serviceUuid,
                characteristicUuid = it.characteristicUuid,
                hex = it.hex,
                ascii = it.ascii,
                message = it.message
            )
        }
        return Json { prettyPrint = true }.encodeToString(logs)
    }

    suspend fun exportLogsCsv(): String {
        val header = "timestamp,deviceAddress,type,serviceUuid,characteristicUuid,hex,ascii,message"
        val rows = logDao.getAllAscending().joinToString("\n") {
            listOf(
                iso8601(it.timestampMillis),
                it.deviceAddress.orEmpty(),
                it.type,
                it.serviceUuid.orEmpty(),
                it.characteristicUuid.orEmpty(),
                it.hex,
                it.ascii,
                it.message.orEmpty()
            ).joinToString(",") { cell -> "\"${cell.replace("\"", "\"\"")}\"" }
        }
        return "$header\n$rows"
    }

    private fun iso8601(timestampMillis: Long): String =
        SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSSZ", Locale.US).format(Date(timestampMillis))

    private fun interpretIncomingLog(log: BleLog, current: WatchDashboard): WatchDashboard {
        val characteristic = log.characteristicUuid?.lowercase().orEmpty()
        val bytes = log.hex.toByteList()
        val touched = current.copy(
            lastPacketHex = log.hex,
            lastUpdatedMillis = log.timestampMillis
        )

        return when {
            characteristic == HEART_RATE_MEASUREMENT_UUID && bytes.size >= 2 -> {
                val flags = bytes[0]
                val heartRate = if ((flags and 0x01) == 0) {
                    bytes[1]
                } else {
                    val low = bytes.getOrNull(1) ?: 0
                    val high = bytes.getOrNull(2) ?: 0
                    low + (high shl 8)
                }
                touched.copy(heartRate = heartRate)
            }

            characteristic == BATTERY_LEVEL_UUID && bytes.isNotEmpty() -> {
                touched.copy(batteryPercent = bytes[0].coerceIn(0, 100))
            }

            characteristic == UART_NOTIFY_UUID -> {
                val heartRate = bytes.plausibleHeartRate()
                val steps = bytes.plausibleSteps()
                val pressure = bytes.plausiblePressure()
                val spo2 = bytes.plausibleSpo2()
                touched.copy(
                    heartRate = heartRate ?: touched.heartRate,
                    steps = steps ?: touched.steps,
                    distanceMeters = (steps ?: touched.steps) * 0.72,
                    calories = ((steps ?: touched.steps) * 0.04).toInt(),
                    bloodPressureSystolic = pressure?.first ?: touched.bloodPressureSystolic,
                    bloodPressureDiastolic = pressure?.second ?: touched.bloodPressureDiastolic,
                    spo2Percent = spo2 ?: touched.spo2Percent
                )
            }

            else -> protocolInterpreter.interpret(log.hex, touched).copy(
                lastPacketHex = log.hex,
                lastUpdatedMillis = log.timestampMillis
            )
        }
    }

    private fun updateDashboard(next: WatchDashboard) {
        _dashboard.value = next
        val json = Json { prettyPrint = true }.encodeToString(next.toSnapshot())
        _dashboardJson.value = json
        runCatching { snapshotFile.writeText(json) }
    }

    private fun String.toByteList(): List<Int> =
        split(" ")
            .mapNotNull { part -> part.takeIf { it.isNotBlank() }?.toIntOrNull(16) }

    private fun List<Int>.plausibleHeartRate(): Int? =
        filter { it in 40..220 && it !in setOf(0xA5, 0xAA, 0xFF) }
            .sortedBy { value -> if (value in 50..130) 0 else 1 }
            .firstOrNull()

    private fun List<Int>.plausibleSteps(): Int? {
        if (size < 4) return null
        val candidates = mutableListOf<Int>()
        for (index in 0..size - 4) {
            val value = this[index] or
                (this[index + 1] shl 8) or
                (this[index + 2] shl 16) or
                (this[index + 3] shl 24)
            if (value in 1..200_000) candidates += value
        }
        return candidates.maxOrNull()
    }

    private fun List<Int>.plausiblePressure(): Pair<Int, Int>? {
        for (index in 0 until size - 1) {
            val systolic = this[index]
            val diastolic = this[index + 1]
            if (systolic in 80..180 && diastolic in 45..120 && systolic > diastolic) {
                return systolic to diastolic
            }
        }
        return null
    }

    private fun List<Int>.plausibleSpo2(): Int? =
        firstOrNull { it in 85..100 }

    private val incomingPacketTypes = setOf(
        BleLogType.READ,
        BleLogType.NOTIFICATION,
        BleLogType.INDICATION
    )

    private val HEART_RATE_MEASUREMENT_UUID = "00002a37-0000-1000-8000-00805f9b34fb"
    private val BATTERY_LEVEL_UUID = "00002a19-0000-1000-8000-00805f9b34fb"
    private val UART_NOTIFY_UUID = "6e400003-b5a3-f393-e0a9-e50e24dcca9f"

    @Serializable
    private data class ExportLog(
        val timestamp: String,
        val deviceAddress: String?,
        val type: String,
        val serviceUuid: String?,
        val characteristicUuid: String?,
        val hex: String,
        val ascii: String,
        val message: String?
    )

    @Serializable
    private data class WatchDataSnapshot(
        val updatedAt: String,
        val steps: Int,
        val heartRate: Int?,
        val spo2Percent: Int?,
        val bloodPressure: String?,
        val sleepMinutes: Int,
        val lightSleepMinutes: Int,
        val deepSleepMinutes: Int,
        val awakeMinutes: Int,
        val batteryPercent: Int?,
        val distanceMeters: Double,
        val calories: Int,
        val runningMinutes: Int,
        val lastPacketHex: String
    )

    private fun WatchDashboard.toSnapshot(): WatchDataSnapshot =
        WatchDataSnapshot(
            updatedAt = if (lastUpdatedMillis > 0L) iso8601(lastUpdatedMillis) else iso8601(System.currentTimeMillis()),
            steps = steps,
            heartRate = heartRate,
            spo2Percent = spo2Percent,
            bloodPressure = if (bloodPressureSystolic != null && bloodPressureDiastolic != null) {
                "$bloodPressureSystolic/$bloodPressureDiastolic"
            } else {
                null
            },
            sleepMinutes = sleepMinutes,
            lightSleepMinutes = lightSleepMinutes,
            deepSleepMinutes = deepSleepMinutes,
            awakeMinutes = awakeMinutes,
            batteryPercent = batteryPercent,
            distanceMeters = distanceMeters,
            calories = calories,
            runningMinutes = runningMinutes,
            lastPacketHex = lastPacketHex
        )
}
