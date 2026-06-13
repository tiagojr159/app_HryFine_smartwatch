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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.openwatch.connect.domain.model.BleCharacteristicNode
import com.openwatch.connect.viewmodel.DeviceViewModel

@Composable
fun DevicesScreen(viewModel: DeviceViewModel, onConsole: () -> Unit) {
    val services by viewModel.services.collectAsState()
    val state by viewModel.connectionState.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Dispositivos Conectados", style = MaterialTheme.typography.headlineSmall)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(state)
            OutlinedButton(onClick = viewModel::disconnect) { Text("Desconectar") }
        }
        Button(onClick = onConsole) { Text("Abrir Console BLE") }
        Text("Arvore BLE", style = MaterialTheme.typography.titleLarge)
        if (services.isEmpty()) {
            Text(
                "Nenhum UUID descoberto ainda. Volte em Scan, toque em Conectar e aguarde aparecer Conectado. Se desconectar, o relogio nao aceitou a conexao BLE ou precisa estar sem outro app conectado."
            )
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(services, key = { it.uuid.toString() }) { service ->
                    Column {
                        Text("Service UUID: ${service.uuid}", style = MaterialTheme.typography.titleMedium)
                        service.characteristics.forEach { characteristic ->
                            Text("  |-- Characteristic UUID: ${characteristic.uuid}")
                            Text("      Props: ${characteristic.propertiesLabel()}")
                        }
                    }
                }
            }
        }
    }
}

private fun BleCharacteristicNode.propertiesLabel(): String =
    buildList {
        if (properties and 0x02 != 0) add("READ")
        if (properties and 0x04 != 0) add("WRITE_NO_RESPONSE")
        if (properties and 0x08 != 0) add("WRITE")
        if (properties and 0x10 != 0) add("NOTIFY")
        if (properties and 0x20 != 0) add("INDICATE")
    }.ifEmpty { listOf("desconhecida") }.joinToString()
