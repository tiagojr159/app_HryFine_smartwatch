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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.openwatch.connect.domain.model.BleCharacteristicNode
import com.openwatch.connect.viewmodel.ConsoleViewModel
import java.util.UUID

@Composable
fun ConsoleScreen(viewModel: ConsoleViewModel) {
    val services by viewModel.services.collectAsState()
    var serviceUuid by remember { mutableStateOf("") }
    var characteristicUuid by remember { mutableStateOf("") }
    var hex by remember { mutableStateOf("AA550101") }
    var status by remember { mutableStateOf("") }

    LaunchedEffect(services) {
        if (serviceUuid.isBlank() && characteristicUuid.isBlank()) {
            val writable = services
                .flatMap { it.characteristics }
                .firstOrNull { it.canWrite() }
            val fallback = writable ?: services.firstOrNull()?.characteristics?.firstOrNull()
            if (fallback != null) {
                serviceUuid = fallback.serviceUuid.toString()
                characteristicUuid = fallback.uuid.toString()
                status = if (fallback.canWrite()) {
                    "UUID de escrita preenchido automaticamente."
                } else {
                    "UUID preenchido automaticamente, mas talvez nao aceite escrita."
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Console BLE", style = MaterialTheme.typography.headlineSmall)
        OutlinedTextField(
            value = serviceUuid,
            onValueChange = { serviceUuid = it },
            label = { Text("Service UUID") },
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = characteristicUuid,
            onValueChange = { characteristicUuid = it },
            label = { Text("Characteristic UUID") },
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = hex,
            onValueChange = { hex = it },
            label = { Text("HEX") },
            modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = {
                runBleCommand(serviceUuid, characteristicUuid, statusSetter = { status = it }) { s, c ->
                    viewModel.read(s, c)
                }
            }) { Text("Ler") }
            Button(onClick = {
                runBleCommand(serviceUuid, characteristicUuid, statusSetter = { status = it }) { s, c ->
                    viewModel.write(s, c, hex).onFailure { status = it.message.orEmpty() }
                }
            }) { Text("Enviar") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = {
                runBleCommand(serviceUuid, characteristicUuid, statusSetter = { status = it }) { s, c ->
                    viewModel.notify(s, c)
                }
            }) { Text("Notifications") }
            Button(onClick = {
                runBleCommand(serviceUuid, characteristicUuid, statusSetter = { status = it }) { s, c ->
                    viewModel.indicate(s, c)
                }
            }) { Text("Indications") }
        }
        if (status.isNotBlank()) Text(status)

        Text("Characteristics descobertas", style = MaterialTheme.typography.titleLarge)
        if (services.isEmpty()) {
            Text(
                "Ainda nao apareceu nenhum UUID. Volte em Scan, toque em Conectar e espere aparecer Conectado. Depois abra Dispositivos ou Console novamente."
            )
        } else {
            services.forEach { service ->
                Text("Service: ${service.uuid}", style = MaterialTheme.typography.titleMedium)
                service.characteristics.forEach { characteristic ->
                    CharacteristicRow(
                        characteristic = characteristic,
                        onUse = {
                            serviceUuid = characteristic.serviceUuid.toString()
                            characteristicUuid = characteristic.uuid.toString()
                            status = "UUID selecionado. Agora toque em Ler, Enviar ou Notifications."
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun CharacteristicRow(
    characteristic: BleCharacteristicNode,
    onUse: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, top = 6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text("|-- Characteristic: ${characteristic.uuid}")
        Text("    Props: ${characteristic.propertiesLabel()}")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onUse) { Text("Usar") }
            if (characteristic.canWrite()) {
                Text("boa para enviar comandos", modifier = Modifier.padding(top = 10.dp))
            }
        }
    }
}

private fun BleCharacteristicNode.canRead(): Boolean =
    properties and 0x02 != 0

private fun BleCharacteristicNode.canWrite(): Boolean =
    properties and 0x08 != 0 || properties and 0x04 != 0

private fun BleCharacteristicNode.canNotify(): Boolean =
    properties and 0x10 != 0

private fun BleCharacteristicNode.canIndicate(): Boolean =
    properties and 0x20 != 0

private fun BleCharacteristicNode.propertiesLabel(): String =
    buildList {
        if (canRead()) add("READ")
        if (properties and 0x04 != 0) add("WRITE_NO_RESPONSE")
        if (properties and 0x08 != 0) add("WRITE")
        if (canNotify()) add("NOTIFY")
        if (canIndicate()) add("INDICATE")
    }.ifEmpty { listOf("desconhecida") }.joinToString()

private fun runBleCommand(
    serviceUuid: String,
    characteristicUuid: String,
    statusSetter: (String) -> Unit,
    action: (UUID, UUID) -> Unit
) {
    runCatching {
        action(UUID.fromString(serviceUuid), UUID.fromString(characteristicUuid))
    }.onSuccess {
        statusSetter("Comando enviado.")
    }.onFailure {
        statusSetter("UUID invalido ou comando falhou: ${it.message}")
    }
}
