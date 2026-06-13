package com.openwatch.connect.viewmodel

import androidx.lifecycle.ViewModel
import com.openwatch.connect.data.ble.BlePacketFormat.hexToBytes
import com.openwatch.connect.data.repository.BleRepository
import java.util.UUID

class ConsoleViewModel(private val repository: BleRepository) : ViewModel() {
    val services = repository.bleManager.services

    fun read(serviceUuid: UUID, characteristicUuid: UUID) =
        repository.read(serviceUuid, characteristicUuid)

    fun write(serviceUuid: UUID, characteristicUuid: UUID, hex: String): Result<Unit> =
        runCatching { repository.write(serviceUuid, characteristicUuid, hex.hexToBytes()) }

    fun notify(serviceUuid: UUID, characteristicUuid: UUID) =
        repository.enableNotifications(serviceUuid, characteristicUuid)

    fun indicate(serviceUuid: UUID, characteristicUuid: UUID) =
        repository.enableIndications(serviceUuid, characteristicUuid)
}
