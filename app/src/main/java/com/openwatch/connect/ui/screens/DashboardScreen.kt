package com.openwatch.connect.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.openwatch.connect.domain.model.BleCharacteristicNode
import com.openwatch.connect.domain.model.BleServiceNode
import com.openwatch.connect.viewmodel.DashboardViewModel
import java.util.UUID

private val UartServiceUuid: UUID = UUID.fromString("6e400001-b5a3-f393-e0a9-e50e24dcca9f")
private val UartWriteUuid: UUID = UUID.fromString("6e400002-b5a3-f393-e0a9-e50e24dcca9f")
private val UartNotifyUuid: UUID = UUID.fromString("6e400003-b5a3-f393-e0a9-e50e24dcca9f")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(viewModel: DashboardViewModel) {
    val dashboard by viewModel.dashboard.collectAsState()
    val dashboardJson by viewModel.dashboardJson.collectAsState()
    val services by viewModel.services.collectAsState()
    val connectionState by viewModel.connectionState.collectAsState()
    var writeServiceUuid by remember { mutableStateOf("") }
    var writeCharacteristicUuid by remember { mutableStateOf("") }
    var notifyServiceUuid by remember { mutableStateOf("") }
    var notifyCharacteristicUuid by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("Aguardando relogio...") }
    var autoStarted by remember { mutableStateOf(false) }

    LaunchedEffect(services) {
        val uart = services.find { it.uuid == UartServiceUuid }
        if (uart != null) {
            writeServiceUuid = UartServiceUuid.toString()
            writeCharacteristicUuid = UartWriteUuid.toString()
            notifyServiceUuid = UartServiceUuid.toString()
            notifyCharacteristicUuid = UartNotifyUuid.toString()
            if (!autoStarted) {
                viewModel.startMonitoring(UartServiceUuid, UartNotifyUuid)
                autoStarted = true
                status = "Monitoramento automatico ligado. O JSON sera atualizado ao receber pacotes."
            }
        } else {
            services.firstWritableOrNull()?.let {
                if (writeServiceUuid.isBlank()) {
                    writeServiceUuid = it.serviceUuid.toString()
                    writeCharacteristicUuid = it.uuid.toString()
                }
            }
            services.firstNotifyOrNull()?.let {
                if (notifyServiceUuid.isBlank()) {
                    notifyServiceUuid = it.serviceUuid.toString()
                    notifyCharacteristicUuid = it.uuid.toString()
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF4F7FB))
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .padding(bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        HeroHeader(
            connectionState = connectionState,
            battery = dashboard.batteryPercent,
            heartRate = dashboard.heartRate
        )

        Button(
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                runDashboardCommand(notifyServiceUuid.ifBlank { writeServiceUuid }, notifyCharacteristicUuid, { status = it }) { s, c ->
                    viewModel.startMonitoring(s, c)
                }
                status = "Escuta automatica ligada. Para batimentos, inicie a medicao no relogio se ele nao enviar sozinho."
            }
        ) {
            Text("Iniciar monitoramento automatico")
        }

        Text(status, style = MaterialTheme.typography.bodyMedium, color = Color(0xFF475569))

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MetricCard("Batimentos", dashboard.heartRate?.let { "$it bpm" } ?: "--", Icons.Rounded.Favorite, Color(0xFFE11D48))
            MetricCard("Passos", dashboard.steps.toString(), Icons.Rounded.DirectionsRun, Color(0xFF0F766E))
            MetricCard("Bateria", dashboard.batteryPercent?.let { "$it%" } ?: "--", Icons.Rounded.Watch, Color(0xFF2563EB))
            MetricCard("Distancia", "${dashboard.distanceMeters.toInt()} m", Icons.Rounded.Route, Color(0xFF7C3AED))
            MetricCard("Calorias", dashboard.calories.toString(), Icons.Rounded.MonitorHeart, Color(0xFFF97316))
            MetricCard("Pressao", pressureText(dashboard.bloodPressureSystolic, dashboard.bloodPressureDiastolic), Icons.Rounded.MonitorHeart, Color(0xFFDB2777))
            MetricCard("SpO2", dashboard.spo2Percent?.let { "$it%" } ?: "--", Icons.Rounded.MonitorHeart, Color(0xFF0891B2))
            MetricCard("Corrida", "${dashboard.runningMinutes} min", Icons.Rounded.DirectionsRun, Color(0xFF16A34A))
        }

        ActionPanel(
            onHeart = {
                runDashboardCommand(notifyServiceUuid.ifBlank { writeServiceUuid }, notifyCharacteristicUuid, { status = it }) { s, c ->
                    viewModel.startMonitoring(s, c)
                }
                status = "Escutando batimentos. Abra a medicao no relogio se precisar."
            },
            onSteps = {
                runDashboardCommand(notifyServiceUuid.ifBlank { writeServiceUuid }, notifyCharacteristicUuid, { status = it }) { s, c ->
                    viewModel.startMonitoring(s, c)
                }
                status = "Escutando passos. Abra a tela de passos no relogio para tentar capturar o pacote."
            },
            onExperimentalSteps = {
                runDashboardCommand(writeServiceUuid, writeCharacteristicUuid, { status = it }) { s, c ->
                    viewModel.requestSteps(s, c)
                }
            },
            onBattery = {
                runDashboardCommand(writeServiceUuid, writeCharacteristicUuid, { status = it }) { s, c ->
                    viewModel.requestBattery(s, c)
                }
            }
        )

        UuidPanel(
            writeServiceUuid = writeServiceUuid,
            writeCharacteristicUuid = writeCharacteristicUuid,
            notifyCharacteristicUuid = notifyCharacteristicUuid,
            onWriteServiceChange = { writeServiceUuid = it },
            onWriteCharacteristicChange = { writeCharacteristicUuid = it },
            onNotifyCharacteristicChange = { notifyCharacteristicUuid = it }
        )

        JsonPanel(json = dashboardJson)

        if (services.isNotEmpty()) {
            UuidTree(services)
        }
    }
}

@Composable
private fun HeroHeader(connectionState: String, battery: Int?, heartRate: Int?) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF0F766E), Color(0xFF0EA5E9))
                )
            )
            .padding(22.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("OpenWatch Health", style = MaterialTheme.typography.headlineSmall, color = Color.White, fontWeight = FontWeight.Bold)
            Text(connectionState, style = MaterialTheme.typography.bodyLarge, color = Color(0xFFE0F2FE))
            Text(
                "Bateria ${battery?.let { "$it%" } ?: "--"}  |  Batimentos ${heartRate?.let { "$it bpm" } ?: "--"}",
                style = MaterialTheme.typography.titleMedium,
                color = Color.White
            )
        }
    }
}

@Composable
private fun MetricCard(label: String, value: String, icon: ImageVector, color: Color) {
    Card(
        modifier = Modifier.width(158.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(color = color.copy(alpha = 0.12f), shape = RoundedCornerShape(12.dp)) {
                Icon(icon, contentDescription = label, tint = color, modifier = Modifier.padding(8.dp))
            }
            Text(label, style = MaterialTheme.typography.titleSmall, color = Color(0xFF475569))
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun ActionPanel(
    onHeart: () -> Unit,
    onSteps: () -> Unit,
    onExperimentalSteps: () -> Unit,
    onBattery: () -> Unit
) {
    Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(20.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Captura rapida", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onHeart) { Text("Escutar batimentos") }
                Button(onClick = onSteps) { Text("Capturar passos") }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onExperimentalSteps) { Text("Forcar passos") }
                OutlinedButton(onClick = onBattery) { Text("Ler bateria") }
            }
        }
    }
}

@Composable
private fun UuidPanel(
    writeServiceUuid: String,
    writeCharacteristicUuid: String,
    notifyCharacteristicUuid: String,
    onWriteServiceChange: (String) -> Unit,
    onWriteCharacteristicChange: (String) -> Unit,
    onNotifyCharacteristicChange: (String) -> Unit
) {
    Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(20.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Canal BLE detectado", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            OutlinedTextField(writeServiceUuid, onWriteServiceChange, label = { Text("Service UUID de escrita") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(writeCharacteristicUuid, onWriteCharacteristicChange, label = { Text("Characteristic UUID de escrita") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(notifyCharacteristicUuid, onNotifyCharacteristicChange, label = { Text("Characteristic UUID de notificacao") }, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun JsonPanel(json: String) {
    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF0F172A)), shape = RoundedCornerShape(20.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("watch_data.json", style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.Bold)
            Text(
                json.ifBlank { "{}" },
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFE2E8F0),
                fontFamily = FontFamily.Monospace
            )
        }
    }
}

@Composable
private fun UuidTree(services: List<BleServiceNode>) {
    Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(20.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("UUIDs descobertos", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            services.forEach { service ->
                Text("Service: ${service.uuid}", color = Color(0xFF334155))
                service.characteristics.forEach { characteristic ->
                    Text("|-- ${characteristic.uuid} (${characteristic.propertiesLabel()})", color = Color(0xFF64748B))
                }
            }
        }
    }
}

private fun pressureText(systolic: Int?, diastolic: Int?): String =
    if (systolic != null && diastolic != null) "$systolic/$diastolic" else "--"

private fun List<BleServiceNode>.firstWritableOrNull(): BleCharacteristicNode? =
    flatMap { it.characteristics }.firstOrNull { it.canWrite() }

private fun List<BleServiceNode>.firstNotifyOrNull(): BleCharacteristicNode? =
    flatMap { it.characteristics }.firstOrNull { it.canNotify() }

private fun BleCharacteristicNode.canWrite(): Boolean =
    properties and 0x08 != 0 || properties and 0x04 != 0

private fun BleCharacteristicNode.canNotify(): Boolean =
    properties and 0x10 != 0 || properties and 0x20 != 0

private fun BleCharacteristicNode.propertiesLabel(): String =
    buildList {
        if (properties and 0x02 != 0) add("READ")
        if (properties and 0x04 != 0) add("WRITE_NO_RESPONSE")
        if (properties and 0x08 != 0) add("WRITE")
        if (properties and 0x10 != 0) add("NOTIFY")
        if (properties and 0x20 != 0) add("INDICATE")
    }.ifEmpty { listOf("desconhecida") }.joinToString()

private fun runDashboardCommand(
    serviceUuid: String,
    characteristicUuid: String,
    statusSetter: (String) -> Unit,
    action: (UUID, UUID) -> Unit
) {
    if (serviceUuid.isBlank() || characteristicUuid.isBlank()) {
        statusSetter("Conecte o relogio e aguarde os UUIDs serem preenchidos.")
        return
    }
    runCatching {
        action(UUID.fromString(serviceUuid), UUID.fromString(characteristicUuid))
    }.onSuccess {
        statusSetter("Acao enviada. O JSON sera atualizado quando o pacote chegar.")
    }.onFailure {
        statusSetter("UUID invalido ou acao falhou.")
    }
}
