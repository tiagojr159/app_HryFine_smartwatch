package com.openwatch.connect.domain.usecases

import com.openwatch.connect.data.repository.BleRepository
import java.util.UUID

class StartBleScanUseCase(private val repository: BleRepository) {
    operator fun invoke() = repository.startScan()
}

class ConnectBleDeviceUseCase(private val repository: BleRepository) {
    operator fun invoke(address: String) = repository.connect(address)
}

class ReadCharacteristicUseCase(private val repository: BleRepository) {
    operator fun invoke(serviceUuid: UUID, characteristicUuid: UUID) =
        repository.read(serviceUuid, characteristicUuid)
}

class WriteCharacteristicUseCase(private val repository: BleRepository) {
    operator fun invoke(serviceUuid: UUID, characteristicUuid: UUID, payload: ByteArray) =
        repository.write(serviceUuid, characteristicUuid, payload)
}
