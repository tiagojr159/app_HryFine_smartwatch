package com.openwatch.connect.data.protocol

import com.openwatch.connect.data.ble.BlePacketFormat.hexToBytes
import com.openwatch.connect.domain.model.WatchDashboard
import java.nio.ByteBuffer
import java.nio.ByteOrder

class GenericSmartwatchProtocolInterpreter : SmartwatchProtocolInterpreter {
    override fun interpret(packetHex: String, current: WatchDashboard): WatchDashboard {
        val bytes = runCatching { packetHex.hexToBytes() }.getOrDefault(ByteArray(0))
        if (bytes.isEmpty()) return current

        // Camada intencionalmente abstrata: modelos S11/D20 variam bastante.
        // Estes identificadores são placeholders documentados para evoluir via Sniffer BLE.
        return when (bytes.first().toInt() and 0xFF) {
            0x10 -> current.copy(steps = bytes.readUInt16OrNull(1) ?: current.steps)
            0x11 -> current.copy(heartRate = bytes.getOrNull(1)?.toInt()?.and(0xFF))
            0x12 -> current.copy(batteryPercent = bytes.getOrNull(1)?.toInt()?.and(0xFF))
            0x13 -> current.copy(calories = bytes.readUInt16OrNull(1) ?: current.calories)
            0x14 -> current.copy(distanceMeters = (bytes.readUInt16OrNull(1) ?: 0) * 1.0)
            0x15 -> current.copy(sleepMinutes = bytes.readUInt16OrNull(1) ?: current.sleepMinutes)
            else -> current
        }
    }

    override fun buildStepsRequestCommand(): ByteArray =
        byteArrayOf(0xA5.toByte(), 0x10, 0x00, 0xAF.toByte())

    override fun buildHeartRateRequestCommand(): ByteArray =
        byteArrayOf(0xA5.toByte(), 0x11, 0x01, 0xB1.toByte())

    override fun buildBatteryRequestCommand(): ByteArray =
        byteArrayOf(0xA5.toByte(), 0x12, 0x00, 0xB7.toByte())

    override fun buildTimeSyncCommand(epochSeconds: Long): ByteArray =
        byteArrayOf(0xA5.toByte(), 0x01) + epochSeconds.toLittleEndian()

    override fun buildDateSyncCommand(epochSeconds: Long): ByteArray =
        byteArrayOf(0xA5.toByte(), 0x02) + epochSeconds.toLittleEndian()

    override fun buildSettingsCommand(key: String, value: String): ByteArray =
        ("SET:$key=$value").encodeToByteArray()

    override fun buildNotificationCommand(app: String, title: String, text: String): ByteArray =
        ("NOTIFY:$app:$title:$text").take(180).encodeToByteArray()

    override fun buildWallpaperCommand(colorRgb565: Int): ByteArray {
        val low = (colorRgb565 and 0xFF).toByte()
        val high = ((colorRgb565 shr 8) and 0xFF).toByte()
        return byteArrayOf(0xA5.toByte(), 0x30, low, high, 0x00, 0xCF.toByte())
    }

    private fun Long.toLittleEndian(): ByteArray =
        ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN).putLong(this).array()

    private fun ByteArray.readUInt16OrNull(index: Int): Int? {
        val low = getOrNull(index)?.toInt()?.and(0xFF) ?: return null
        val high = getOrNull(index + 1)?.toInt()?.and(0xFF) ?: return null
        return low or (high shl 8)
    }
}
