package com.openwatch.connect.viewmodel

import androidx.lifecycle.ViewModel
import com.openwatch.connect.data.repository.BleRepository

class DeviceViewModel(private val repository: BleRepository) : ViewModel() {
    val services = repository.bleManager.services
    val connectionState = repository.bleManager.connectionState

    fun disconnect() = repository.disconnect()
}
