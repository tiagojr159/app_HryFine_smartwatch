package com.openwatch.connect.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.openwatch.connect.domain.model.BleLog
import com.openwatch.connect.viewmodel.MonitorViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MonitorScreen(viewModel: MonitorViewModel) {
    val logs by viewModel.logs.collectAsState()
    var exportText by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Sniffer BLE", style = MaterialTheme.typography.headlineSmall)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { viewModel.exportJson { exportText = it } }) { Text("Exportar JSON") }
            Button(onClick = { viewModel.exportCsv { exportText = it } }) { Text("Exportar CSV") }
        }
        if (exportText.isNotBlank()) {
            OutlinedTextField(
                value = exportText,
                onValueChange = { exportText = it },
                modifier = Modifier.fillMaxWidth(),
                maxLines = 8,
                label = { Text("Export") }
            )
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(logs, key = { it.id }) { log -> BleLogItem(log) }
        }
    }
}

@Composable
private fun BleLogItem(log: BleLog) {
    Column(Modifier.fillMaxWidth()) {
        Text(formatTime(log.timestampMillis), style = MaterialTheme.typography.titleSmall)
        Text("Tipo: ${log.type}")
        Text("Service:\n${log.serviceUuid.orEmpty()}", fontFamily = FontFamily.Monospace)
        Text("Characteristic:\n${log.characteristicUuid.orEmpty()}", fontFamily = FontFamily.Monospace)
        Text("HEX:\n${log.hex}", fontFamily = FontFamily.Monospace)
        Text("ASCII:\n${log.ascii}", fontFamily = FontFamily.Monospace)
        log.message?.let { Text("Mensagem: $it") }
    }
}

private fun formatTime(timestampMillis: Long): String =
    SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(timestampMillis))
