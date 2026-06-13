package com.openwatch.connect.viewmodel

import androidx.lifecycle.ViewModel
import com.openwatch.connect.data.repository.BleRepository
import java.util.UUID

class DashboardViewModel(private val repository: BleRepository) : ViewModel() {
    val dashboard = repository.dashboard
    val dashboardJson = repository.dashboardJson
    val services = repository.bleManager.services
    val connectionState = repository.bleManager.connectionState

    fun requestSteps(serviceUuid: UUID, characteristicUuid: UUID) =
        repository.requestSteps(serviceUuid, characteristicUuid)

    fun requestHeartRate(serviceUuid: UUID, characteristicUuid: UUID) =
        repository.requestHeartRate(serviceUuid, characteristicUuid)

    fun requestBattery(serviceUuid: UUID, characteristicUuid: UUID) =
        repository.requestBattery(serviceUuid, characteristicUuid)

    fun enableNotifications(serviceUuid: UUID, characteristicUuid: UUID) =
        repository.enableNotifications(serviceUuid, characteristicUuid)

    fun startMonitoring(serviceUuid: UUID, notifyCharacteristicUuid: UUID) {
        repository.enableNotifications(serviceUuid, notifyCharacteristicUuid)
        repository.markMonitoringStarted()
    }
}
