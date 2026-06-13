package com.openwatch.connect.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun HomeScreen(
    onScan: () -> Unit,
    onDevices: () -> Unit,
    onDashboard: () -> Unit,
    onFeatures: () -> Unit,
    onMonitor: () -> Unit,
    onSettings: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("OpenWatch Connect", style = MaterialTheme.typography.headlineMedium)
        Text(
            "Ferramenta profissional para descobrir, monitorar e evoluir protocolos BLE de smartwatches genéricos.",
            style = MaterialTheme.typography.bodyLarge
        )
        Button(onClick = onScan) { Text("Escanear Dispositivos") }
        Button(onClick = onDevices) { Text("Dispositivos Conectados") }
        Button(onClick = onDashboard) { Text("Dashboard") }
        Button(onClick = onFeatures) { Text("Módulos HryFine/S11") }
        Button(onClick = onMonitor) { Text("Monitor BLE") }
        Button(onClick = onSettings) { Text("Configurações") }
    }
}
