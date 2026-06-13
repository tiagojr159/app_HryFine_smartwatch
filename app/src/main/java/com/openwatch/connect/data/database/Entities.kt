package com.openwatch.connect.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.openwatch.connect.domain.model.BleLog
import com.openwatch.connect.domain.model.BleLogType

@Entity(tableName = "ble_logs")
data class BleLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestampMillis: Long,
    val deviceAddress: String?,
    val type: String,
    val serviceUuid: String?,
    val characteristicUuid: String?,
    val hex: String,
    val ascii: String,
    val message: String?
) {
    fun toDomain(): BleLog = BleLog(
        id = id,
        timestampMillis = timestampMillis,
        deviceAddress = deviceAddress,
        type = BleLogType.valueOf(type),
        serviceUuid = serviceUuid,
        characteristicUuid = characteristicUuid,
        hex = hex,
        ascii = ascii,
        message = message
    )
}

fun BleLog.toEntity(): BleLogEntity = BleLogEntity(
    id = id,
    timestampMillis = timestampMillis,
    deviceAddress = deviceAddress,
    type = type.name,
    serviceUuid = serviceUuid,
    characteristicUuid = characteristicUuid,
    hex = hex,
    ascii = ascii,
    message = message
)

@Entity(tableName = "devices")
data class DeviceEntity(
    @PrimaryKey val address: String,
    val name: String?,
    val lastRssi: Int,
    val lastSeenMillis: Long,
    val connectedOnce: Boolean
)

@Entity(tableName = "watch_metrics")
data class WatchMetricEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestampMillis: Long,
    val deviceAddress: String?,
    val kind: String,
    val value: Double,
    val rawHex: String
)
