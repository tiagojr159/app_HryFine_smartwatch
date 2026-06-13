package com.openwatch.connect.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.openwatch.connect.data.repository.BleRepository
import com.openwatch.connect.domain.model.BleLog
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MonitorViewModel(private val repository: BleRepository) : ViewModel() {
    val logs: StateFlow<List<BleLog>> = repository.persistedLogs.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    fun exportJson(onReady: (String) -> Unit) {
        viewModelScope.launch { onReady(repository.exportLogsJson()) }
    }

    fun exportCsv(onReady: (String) -> Unit) {
        viewModelScope.launch { onReady(repository.exportLogsCsv()) }
    }
}
