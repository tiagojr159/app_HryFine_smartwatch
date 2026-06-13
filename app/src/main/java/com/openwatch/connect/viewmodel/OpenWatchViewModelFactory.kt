package com.openwatch.connect.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.openwatch.connect.data.repository.BleRepository
import com.openwatch.connect.data.repository.FeatureRepository

class OpenWatchViewModelFactory(
    private val repository: BleRepository,
    private val featureRepository: FeatureRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
        when (modelClass) {
            ScanViewModel::class.java -> ScanViewModel(repository)
            DeviceViewModel::class.java -> DeviceViewModel(repository)
            MonitorViewModel::class.java -> MonitorViewModel(repository)
            ConsoleViewModel::class.java -> ConsoleViewModel(repository)
            DashboardViewModel::class.java -> DashboardViewModel(repository)
            SettingsViewModel::class.java -> SettingsViewModel(repository)
            FeatureViewModel::class.java -> FeatureViewModel(featureRepository)
            else -> error("ViewModel desconhecida: ${modelClass.name}")
        } as T
}
