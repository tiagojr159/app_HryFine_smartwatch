package com.openwatch.connect.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.openwatch.connect.viewmodel.SettingsViewModel
import java.util.UUID

@Composable
fun SettingsScreen(viewModel: SettingsViewModel) {
    var serviceUuid by remember { mutableStateOf("") }
    var characteristicUuid by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Configurações", style = MaterialTheme.typography.headlineSmall)
        Text("Sincronização de hora/data e estrutura para comandos de configuração.")
        OutlinedTextField(
            value = serviceUuid,
            onValueChange = { serviceUuid = it },
            label = { Text("Service UUID de escrita") },
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = characteristicUuid,
            onValueChange = { characteristicUuid = it },
            label = { Text("Characteristic UUID de escrita") },
            modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = {
                runCatching {
                    viewModel.syncTime(UUID.fromString(serviceUuid), UUID.fromString(characteristicUuid))
                }.onSuccess { status = "Hora sincronizada." }
                    .onFailure { status = "Erro: ${it.message}" }
            }) { Text("Sincronizar Hora") }
            Button(onClick = {
                runCatching {
                    viewModel.syncDate(UUID.fromString(serviceUuid), UUID.fromString(characteristicUuid))
                }.onSuccess { status = "Data sincronizada." }
                    .onFailure { status = "Erro: ${it.message}" }
            }) { Text("Sincronizar Data") }
        }
        Text(status)

        Text("Papel de parede", style = MaterialTheme.typography.titleLarge)
        Text("Envia um comando genérico de cor para relógios que aceitam customização por BLE.")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = {
                sendWallpaper(viewModel, serviceUuid, characteristicUuid, 0xF800) { status = it }
            }) { Text("Vermelho") }
            Button(onClick = {
                sendWallpaper(viewModel, serviceUuid, characteristicUuid, 0x07E0) { status = it }
            }) { Text("Verde") }
            Button(onClick = {
                sendWallpaper(viewModel, serviceUuid, characteristicUuid, 0x001F) { status = it }
            }) { Text("Azul") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = {
                sendWallpaper(viewModel, serviceUuid, characteristicUuid, 0xFFFF) { status = it }
            }) { Text("Claro") }
            Button(onClick = {
                sendWallpaper(viewModel, serviceUuid, characteristicUuid, 0x0000) { status = it }
            }) { Text("Preto") }
        }
    }
}

private fun sendWallpaper(
    viewModel: SettingsViewModel,
    serviceUuid: String,
    characteristicUuid: String,
    colorRgb565: Int,
    statusSetter: (String) -> Unit
) {
    runCatching {
        viewModel.sendWallpaperColor(
            UUID.fromString(serviceUuid),
            UUID.fromString(characteristicUuid),
            colorRgb565
        )
    }.onSuccess {
        statusSetter("Comando de papel de parede enviado.")
    }.onFailure {
        statusSetter("Informe UUIDs válidos de uma characteristic de escrita.")
    }
}
