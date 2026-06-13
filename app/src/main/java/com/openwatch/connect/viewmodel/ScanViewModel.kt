package com.openwatch.connect.viewmodel

import androidx.lifecycle.ViewModel
import com.openwatch.connect.data.repository.BleRepository

class ScanViewModel(private val repository: BleRepository) : ViewModel() {
    val devices = repository.bleManager.scanResults
    val connectionState = repository.bleManager.connectionState

    fun startScan() = repository.startScan()
    fun stopScan() = repository.stopScan()
    fun connect(address: String) = repository.connect(address)
}
