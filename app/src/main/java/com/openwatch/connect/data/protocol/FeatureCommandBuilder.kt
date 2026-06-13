package com.openwatch.connect.data.protocol

import com.openwatch.connect.domain.model.SocialAppChannel
import com.openwatch.connect.domain.model.SportMode
import com.openwatch.connect.domain.model.UtilityAction

class FeatureCommandBuilder {
    fun requestHeartRateManual(): ByteArray = framed(0x11, 0x01)
    fun setHeartRateAuto(enabled: Boolean): ByteArray = framed(0x11, if (enabled) 0x02 else 0x00)
    fun requestHeartRateHistory(): ByteArray = framed(0x11, 0x03)
    fun requestSpo2(): ByteArray = framed(0x16, 0x01)
    fun requestBloodPressureEstimate(): ByteArray = framed(0x17, 0x01)
    fun requestSleepReport(): ByteArray = framed(0x18, 0x01)
    fun setHeartRateAlerts(low: Int, high: Int): ByteArray = framed(0x19, low, high)

    fun requestSteps(): ByteArray = framed(0x10, 0x01)
    fun requestActivityHistory(): ByteArray = framed(0x20, 0x01)
    fun setDailyGoal(steps: Int): ByteArray = framed(0x21, steps and 0xFF, (steps shr 8) and 0xFF)
    fun startWorkout(mode: SportMode): ByteArray = framed(0x22, mode.ordinal + 1, 0x01)
    fun stopWorkout(mode: SportMode): ByteArray = framed(0x22, mode.ordinal + 1, 0x00)

    fun setNotificationChannel(channel: SocialAppChannel, enabled: Boolean): ByteArray =
        framed(0x40, channel.ordinal + 1, if (enabled) 0x01 else 0x00)

    fun syncContacts(): ByteArray = textCommand("CONTACTS:SYNC")
    fun requestCallHistory(): ByteArray = framed(0x41, 0x01)
    fun dialBluetooth(number: String): ByteArray = textCommand("DIAL:$number")

    fun findWatch(): ByteArray = framed(0x50, 0x01)
    fun findPhoneAck(): ByteArray = framed(0x51, 0x01)
    fun antiLost(enabled: Boolean): ByteArray = framed(0x52, if (enabled) 0x01 else 0x00)

    fun requestOnlineWatchfaces(): ByteArray = framed(0x60, 0x01)
    fun setPhotoWatchface(): ByteArray = framed(0x61, 0x01)
    fun setWallpaperColor(rgb565: Int): ByteArray =
        framed(0x62, rgb565 and 0xFF, (rgb565 shr 8) and 0xFF)

    fun setBrightness(percent: Int): ByteArray = framed(0x63, percent.coerceIn(0, 100))
    fun setLanguage(languageCode: String): ByteArray = textCommand("LANG:$languageCode")
    fun setTimeFormat24h(enabled: Boolean): ByteArray = framed(0x64, if (enabled) 0x18 else 0x12)

    fun utility(action: UtilityAction): ByteArray = framed(0x70, action.ordinal + 1)
    fun syncWeather(summary: String): ByteArray = textCommand("WEATHER:${summary.take(120)}")
    fun syncCalendar(title: String): ByteArray = textCommand("CAL:${title.take(120)}")

    fun configureGoal(steps: Int, calories: Int): ByteArray =
        framed(0x80, steps and 0xFF, (steps shr 8) and 0xFF, calories and 0xFF, (calories shr 8) and 0xFF)

    fun otaHandshake(): ByteArray = framed(0x90, 0x01)
    fun cloudSyncMarker(): ByteArray = textCommand("CLOUD:SYNC")
    fun developerMode(enabled: Boolean): ByteArray = framed(0xA0, if (enabled) 0x01 else 0x00)

    private fun framed(command: Int, vararg payload: Int): ByteArray {
        val body = byteArrayOf(command.toByte()) + payload.map { it.toByte() }
        val checksum = body.fold(0xA5) { acc, byte -> acc xor (byte.toInt() and 0xFF) }
        return byteArrayOf(0xA5.toByte()) + body + checksum.toByte()
    }

    private fun textCommand(value: String): ByteArray =
        value.encodeToByteArray().take(180).toByteArray()
}
