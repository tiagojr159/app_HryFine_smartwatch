package com.openwatch.connect.domain.model

import java.util.UUID

data class BleDevice(
    val name: String?,
    val address: String,
    val rssi: Int,
    val lastSeenMillis: Long = System.currentTimeMillis()
)

data class BleServiceNode(
    val uuid: UUID,
    val characteristics: List<BleCharacteristicNode>
)

data class BleCharacteristicNode(
    val serviceUuid: UUID,
    val uuid: UUID,
    val properties: Int
)

enum class BleLogType {
    READ,
    WRITE,
    NOTIFICATION,
    INDICATION,
    CONNECTION,
    ERROR
}

data class BleLog(
    val id: Long = 0,
    val timestampMillis: Long,
    val deviceAddress: String?,
    val type: BleLogType,
    val serviceUuid: String?,
    val characteristicUuid: String?,
    val hex: String,
    val ascii: String,
    val message: String?
)

data class WatchDashboard(
    val steps: Int = 0,
    val heartRate: Int? = null,
    val spo2Percent: Int? = null,
    val bloodPressureSystolic: Int? = null,
    val bloodPressureDiastolic: Int? = null,
    val sleepMinutes: Int = 0,
    val lightSleepMinutes: Int = 0,
    val deepSleepMinutes: Int = 0,
    val awakeMinutes: Int = 0,
    val batteryPercent: Int? = null,
    val distanceMeters: Double = 0.0,
    val calories: Int = 0,
    val runningMinutes: Int = 0,
    val lastPacketHex: String = "",
    val lastUpdatedMillis: Long = 0L
)
