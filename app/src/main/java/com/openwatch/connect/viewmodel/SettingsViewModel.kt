package com.openwatch.connect.viewmodel

import androidx.lifecycle.ViewModel
import com.openwatch.connect.data.repository.BleRepository
import java.util.UUID

class SettingsViewModel(private val repository: BleRepository) : ViewModel() {
    val services = repository.bleManager.services

    fun syncTime(serviceUuid: UUID, characteristicUuid: UUID) =
        repository.syncTime(serviceUuid, characteristicUuid)

    fun syncDate(serviceUuid: UUID, characteristicUuid: UUID) =
        repository.syncDate(serviceUuid, characteristicUuid)

    fun sendWallpaperColor(serviceUuid: UUID, characteristicUuid: UUID, colorRgb565: Int) =
        repository.sendWallpaperColor(serviceUuid, characteristicUuid, colorRgb565)
}
