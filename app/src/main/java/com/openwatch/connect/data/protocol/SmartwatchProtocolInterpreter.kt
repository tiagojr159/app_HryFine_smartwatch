package com.openwatch.connect.data.protocol

import com.openwatch.connect.domain.model.WatchDashboard

interface SmartwatchProtocolInterpreter {
    fun interpret(packetHex: String, current: WatchDashboard): WatchDashboard
    fun buildStepsRequestCommand(): ByteArray
    fun buildHeartRateRequestCommand(): ByteArray
    fun buildBatteryRequestCommand(): ByteArray
    fun buildTimeSyncCommand(epochSeconds: Long): ByteArray
    fun buildDateSyncCommand(epochSeconds: Long): ByteArray
    fun buildSettingsCommand(key: String, value: String): ByteArray
    fun buildNotificationCommand(app: String, title: String, text: String): ByteArray
    fun buildWallpaperCommand(colorRgb565: Int): ByteArray
}
