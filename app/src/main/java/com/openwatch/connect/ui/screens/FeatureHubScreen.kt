package com.openwatch.connect.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.openwatch.connect.data.repository.FitnessAction
import com.openwatch.connect.data.repository.HealthAction
import com.openwatch.connect.domain.model.BleCharacteristicNode
import com.openwatch.connect.domain.model.BleServiceNode
import com.openwatch.connect.domain.model.DeveloperMode
import com.openwatch.connect.domain.model.SocialAppChannel
import com.openwatch.connect.domain.model.SportMode
import com.openwatch.connect.domain.model.UtilityAction
import com.openwatch.connect.viewmodel.FeatureViewModel
import java.util.UUID

private val UartServiceUuid: UUID = UUID.fromString("6e400001-b5a3-f393-e0a9-e50e24dcca9f")
private val UartWriteUuid: UUID = UUID.fromString("6e400002-b5a3-f393-e0a9-e50e24dcca9f")
private val UartNotifyUuid: UUID = UUID.fromString("6e400003-b5a3-f393-e0a9-e50e24dcca9f")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FeatureHubScreen(viewModel: FeatureViewModel) {
    val services by viewModel.services.collectAsState()
    val connectionState by viewModel.connectionState.collectAsState()
    val health by viewModel.health.collectAsState()
    val fitness by viewModel.fitness.collectAsState()
    val developerModes by viewModel.developerModes.collectAsState()

    var writeServiceUuid by remember { mutableStateOf("") }
    var writeCharacteristicUuid by remember { mutableStateOf("") }
    var notifyServiceUuid by remember { mutableStateOf("") }
    var notifyCharacteristicUuid by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("") }
    var phoneNumber by remember { mutableStateOf("") }
    var weather by remember { mutableStateOf("Sol, 28C") }
    var calendar by remember { mutableStateOf("Compromisso de hoje") }
    var language by remember { mutableStateOf("pt-BR") }
    var brightness by remember { mutableFloatStateOf(70f) }
    var stepGoal by remember { mutableStateOf(fitness.dailyStepGoal.toString()) }
    var calorieGoal by remember { mutableStateOf("500") }

    LaunchedEffect(services) {
        val uart = services.find { it.uuid == UartServiceUuid }
        if (uart != null) {
            writeServiceUuid = UartServiceUuid.toString()
            writeCharacteristicUuid = UartWriteUuid.toString()
            notifyServiceUuid = UartServiceUuid.toString()
            notifyCharacteristicUuid = UartNotifyUuid.toString()
            status = "S11 UART detectado: escrever em 6e400002 e escutar em 6e400003."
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
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Modulos HryFine/S11", style = MaterialTheme.typography.headlineSmall)
        Text("Estado: $connectionState")
        Text("Use primeiro as acoes seguras. Os comandos experimentais podem variar por modelo.")

        FeatureSection("Conexao BLE") {
            OutlinedTextField(
                value = writeServiceUuid,
                onValueChange = { writeServiceUuid = it },
                label = { Text("Service UUID de escrita") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = writeCharacteristicUuid,
                onValueChange = { writeCharacteristicUuid = it },
                label = { Text("Characteristic UUID de escrita") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = notifyCharacteristicUuid,
                onValueChange = { notifyCharacteristicUuid = it },
                label = { Text("Characteristic UUID de notificacao") },
                modifier = Modifier.fillMaxWidth()
            )
            if (services.isEmpty()) {
                Text("Nenhum service descoberto. Conecte o relogio pela tela Scan antes de usar os modulos.")
            }
            if (status.isNotBlank()) Text(status)
        }

        FeatureSection("Saude") {
            Text("Batimentos: ${health.heartRate ?: "--"} | SpO2: ${health.spo2 ?: "--"} | Pressao: ${health.bloodPressureSystolic ?: "--"}/${health.bloodPressureDiastolic ?: "--"}")
            Text("Sono leve: ${health.sleepLightMinutes} min | Profundo: ${health.sleepDeepMinutes} min | Acordado: ${health.awakeMinutes} min")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = {
                    runNotify(notifyServiceUuid.ifBlank { writeServiceUuid }, notifyCharacteristicUuid, { status = it }) { s, c ->
                        viewModel.enableNotifications(s, c)
                    }
                    status = "Escuta ativada. Inicie a medicao de batimentos no relogio e veja o Monitor."
                }) { Text("Escutar batimentos") }
                ExperimentalButton("FC manual") { write(writeServiceUuid, writeCharacteristicUuid, statusSetter = { status = it }) { s, c -> viewModel.health(s, c, HealthAction.HEART_RATE_MANUAL) } }
                ExperimentalButton("FC auto") { write(writeServiceUuid, writeCharacteristicUuid, statusSetter = { status = it }) { s, c -> viewModel.health(s, c, HealthAction.HEART_RATE_AUTO_ON) } }
                ExperimentalButton("Historico FC") { write(writeServiceUuid, writeCharacteristicUuid, statusSetter = { status = it }) { s, c -> viewModel.health(s, c, HealthAction.HEART_RATE_HISTORY) } }
                ExperimentalButton("SpO2") { write(writeServiceUuid, writeCharacteristicUuid, statusSetter = { status = it }) { s, c -> viewModel.health(s, c, HealthAction.SPO2) } }
                ExperimentalButton("Pressao") { write(writeServiceUuid, writeCharacteristicUuid, statusSetter = { status = it }) { s, c -> viewModel.health(s, c, HealthAction.BLOOD_PRESSURE) } }
                ExperimentalButton("Sono") { write(writeServiceUuid, writeCharacteristicUuid, statusSetter = { status = it }) { s, c -> viewModel.health(s, c, HealthAction.SLEEP_REPORT) } }
                ExperimentalButton("Alertas FC") { write(writeServiceUuid, writeCharacteristicUuid, statusSetter = { status = it }) { s, c -> viewModel.health(s, c, HealthAction.HEART_RATE_ALERTS) } }
            }
        }

        FeatureSection("Atividade Fisica") {
            Text("Passos: ${fitness.steps} | Distancia: ${fitness.distanceMeters.toInt()} m | Calorias: ${fitness.calories}")
            OutlinedTextField(value = stepGoal, onValueChange = { stepGoal = it }, label = { Text("Meta diaria de passos") })
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ExperimentalButton("Pedir passos") { write(writeServiceUuid, writeCharacteristicUuid, { status = it }) { s, c -> viewModel.fitness(s, c, FitnessAction.STEPS) } }
                ExperimentalButton("Historico") { write(writeServiceUuid, writeCharacteristicUuid, { status = it }) { s, c -> viewModel.fitness(s, c, FitnessAction.ACTIVITY_HISTORY) } }
                ExperimentalButton("Salvar meta") {
                    viewModel.setDailyStepGoal(stepGoal.toIntOrNull() ?: 8000)
                    write(writeServiceUuid, writeCharacteristicUuid, { status = it }) { s, c -> viewModel.fitness(s, c, FitnessAction.SET_GOAL) }
                }
            }
            SportMode.entries.forEach { mode ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExperimentalButton("Iniciar ${mode.label}") { write(writeServiceUuid, writeCharacteristicUuid, { status = it }) { s, c -> viewModel.startWorkout(s, c, mode) } }
                    ExperimentalButton("Parar") { write(writeServiceUuid, writeCharacteristicUuid, { status = it }) { s, c -> viewModel.stopWorkout(s, c) } }
                }
            }
        }

        FeatureSection("Comunicacao") {
            Text("Play Protect bloqueia acesso real a notificacoes se o servico sensivel estiver ativo. Aqui ficam comandos de configuracao do relogio.")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SocialAppChannel.entries.forEach { channel ->
                    ExperimentalButton(channel.label) {
                        write(writeServiceUuid, writeCharacteristicUuid, { status = it }) { s, c -> viewModel.notification(s, c, channel, true) }
                    }
                }
            }
            OutlinedTextField(value = phoneNumber, onValueChange = { phoneNumber = it }, label = { Text("Numero para discador Bluetooth") })
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ExperimentalButton("Sincronizar contatos") { write(writeServiceUuid, writeCharacteristicUuid, { status = it }) { s, c -> viewModel.syncContacts(s, c) } }
                ExperimentalButton("Historico chamadas") { write(writeServiceUuid, writeCharacteristicUuid, { status = it }) { s, c -> viewModel.requestCallHistory(s, c) } }
            }
            ExperimentalButton("Discador Bluetooth") { write(writeServiceUuid, writeCharacteristicUuid, { status = it }) { s, c -> viewModel.dial(s, c, phoneNumber) } }
        }

        FeatureSection("Bluetooth") {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    UtilityAction.FIND_WATCH,
                    UtilityAction.FIND_PHONE,
                    UtilityAction.ANTI_LOST_ON,
                    UtilityAction.ANTI_LOST_OFF
                ).forEach { action ->
                    ExperimentalButton(action.label) {
                        write(writeServiceUuid, writeCharacteristicUuid, { status = it }) { s, c -> viewModel.bluetoothUtility(s, c, action) }
                    }
                }
            }
        }

        FeatureSection("Personalizacao") {
            Text("Watchfaces, papel de parede, brilho, idioma e formato de hora dependem do protocolo real do modelo.")
            Slider(value = brightness, onValueChange = { brightness = it }, valueRange = 0f..100f)
            OutlinedTextField(value = language, onValueChange = { language = it }, label = { Text("Idioma") })
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ExperimentalButton("Watchfaces online") { write(writeServiceUuid, writeCharacteristicUuid, { status = it }) { s, c -> viewModel.requestOnlineWatchfaces(s, c) } }
                ExperimentalButton("Foto propria") { write(writeServiceUuid, writeCharacteristicUuid, { status = it }) { s, c -> viewModel.setPhotoWatchface(s, c) } }
                ExperimentalButton("Papel vermelho") { write(writeServiceUuid, writeCharacteristicUuid, { status = it }) { s, c -> viewModel.wallpaper(s, c, 0xF800) } }
                ExperimentalButton("Papel azul") { write(writeServiceUuid, writeCharacteristicUuid, { status = it }) { s, c -> viewModel.wallpaper(s, c, 0x001F) } }
                ExperimentalButton("Brilho") { write(writeServiceUuid, writeCharacteristicUuid, { status = it }) { s, c -> viewModel.brightness(s, c, brightness.toInt()) } }
                ExperimentalButton("Idioma") { write(writeServiceUuid, writeCharacteristicUuid, { status = it }) { s, c -> viewModel.language(s, c, language) } }
                ExperimentalButton("24 horas") { write(writeServiceUuid, writeCharacteristicUuid, { status = it }) { s, c -> viewModel.timeFormat(s, c, true) } }
                ExperimentalButton("12 horas") { write(writeServiceUuid, writeCharacteristicUuid, { status = it }) { s, c -> viewModel.timeFormat(s, c, false) } }
            }
        }

        FeatureSection("Utilidades") {
            OutlinedTextField(value = weather, onValueChange = { weather = it }, label = { Text("Previsao do tempo") })
            OutlinedTextField(value = calendar, onValueChange = { calendar = it }, label = { Text("Calendario") })
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                UtilityAction.entries.filterNot {
                    it in listOf(UtilityAction.FIND_WATCH, UtilityAction.FIND_PHONE, UtilityAction.ANTI_LOST_ON, UtilityAction.ANTI_LOST_OFF)
                }.forEach { action ->
                    ExperimentalButton(action.label) {
                        write(writeServiceUuid, writeCharacteristicUuid, { status = it }) { s, c -> viewModel.utility(s, c, action) }
                    }
                }
                ExperimentalButton("Enviar clima") { write(writeServiceUuid, writeCharacteristicUuid, { status = it }) { s, c -> viewModel.weather(s, c, weather) } }
                ExperimentalButton("Enviar calendario") { write(writeServiceUuid, writeCharacteristicUuid, { status = it }) { s, c -> viewModel.calendar(s, c, calendar) } }
            }
        }

        FeatureSection("Configuracoes Avancadas") {
            OutlinedTextField(value = calorieGoal, onValueChange = { calorieGoal = it }, label = { Text("Meta de calorias") })
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ExperimentalButton("Configurar metas") {
                    write(writeServiceUuid, writeCharacteristicUuid, { status = it }) { s, c ->
                        viewModel.configureGoal(s, c, stepGoal.toIntOrNull() ?: 8000, calorieGoal.toIntOrNull() ?: 500)
                    }
                }
                ExperimentalButton("Sincronizar hora") { write(writeServiceUuid, writeCharacteristicUuid, { status = it }) { s, c -> viewModel.syncTime(s, c) } }
                ExperimentalButton("Sincronizar data") { write(writeServiceUuid, writeCharacteristicUuid, { status = it }) { s, c -> viewModel.syncDate(s, c) } }
                ExperimentalButton("OTA handshake") { write(writeServiceUuid, writeCharacteristicUuid, { status = it }) { s, c -> viewModel.ota(s, c) } }
                ExperimentalButton("Cloud sync") { write(writeServiceUuid, writeCharacteristicUuid, { status = it }) { s, c -> viewModel.cloud(s, c) } }
            }
        }

        FeatureSection("Modo Desenvolvedor") {
            Text("Ativos: ${developerModes.joinToString { it.label }.ifBlank { "nenhum" }}")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DeveloperMode.entries.forEach { mode ->
                    ExperimentalButton(mode.label) {
                        write(writeServiceUuid, writeCharacteristicUuid, { status = it }) { s, c -> viewModel.developer(s, c, mode) }
                    }
                }
            }
        }
    }
}

@Composable
private fun FeatureSection(title: String, content: @Composable () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleLarge)
            content()
        }
    }
}

@Composable
private fun ExperimentalButton(label: String, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick) {
        Text(label)
    }
}

private fun List<BleServiceNode>.firstWritableOrNull(): BleCharacteristicNode? =
    flatMap { it.characteristics }.firstOrNull { it.canWrite() }

private fun List<BleServiceNode>.firstNotifyOrNull(): BleCharacteristicNode? =
    flatMap { it.characteristics }.firstOrNull { it.canNotify() }

private fun BleCharacteristicNode.canWrite(): Boolean =
    properties and 0x08 != 0 || properties and 0x04 != 0

private fun BleCharacteristicNode.canNotify(): Boolean =
    properties and 0x10 != 0 || properties and 0x20 != 0

private fun runNotify(
    serviceUuid: String,
    characteristicUuid: String,
    statusSetter: (String) -> Unit,
    action: (UUID, UUID) -> Unit
) = runUuid(serviceUuid, characteristicUuid, "notificacao", statusSetter, action)

private fun write(
    serviceUuid: String,
    characteristicUuid: String,
    statusSetter: (String) -> Unit,
    action: (UUID, UUID) -> Unit
) = runUuid(serviceUuid, characteristicUuid, "comando experimental", statusSetter, action)

private fun runUuid(
    serviceUuid: String,
    characteristicUuid: String,
    actionName: String,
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
        statusSetter("$actionName enviado. Confira a resposta no Monitor BLE.")
    }.onFailure {
        statusSetter("UUID invalido ou acao falhou: ${it.message}")
    }
}
