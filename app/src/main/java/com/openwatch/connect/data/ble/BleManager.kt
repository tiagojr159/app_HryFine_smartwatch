package com.openwatch.connect.data.ble

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothGattService
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.openwatch.connect.domain.model.BleCharacteristicNode
import com.openwatch.connect.domain.model.BleDevice
import com.openwatch.connect.domain.model.BleLog
import com.openwatch.connect.domain.model.BleLogType
import com.openwatch.connect.domain.model.BleServiceNode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

@SuppressLint("MissingPermission")
class BleManager(private val context: Context) {
    private val bluetoothManager =
        context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
    private val adapter: BluetoothAdapter? = bluetoothManager.adapter
    private val scope = CoroutineScope(Dispatchers.Main)

    private var gatt: BluetoothGatt? = null
    private var scanCallback: ScanCallback? = null
    private var reconnectJob: Job? = null
    private var lastDeviceAddress: String? = null
    private var autoReconnectEnabled: Boolean = false
    private val indicationSubscriptions = mutableSetOf<String>()

    private val _scanResults = MutableStateFlow<List<BleDevice>>(emptyList())
    val scanResults: StateFlow<List<BleDevice>> = _scanResults.asStateFlow()

    private val _services = MutableStateFlow<List<BleServiceNode>>(emptyList())
    val services: StateFlow<List<BleServiceNode>> = _services.asStateFlow()

    private val _connectionState = MutableStateFlow("Desconectado")
    val connectionState: StateFlow<String> = _connectionState.asStateFlow()

    private val _logs = MutableSharedFlow<BleLog>(extraBufferCapacity = 128)
    val logs: SharedFlow<BleLog> = _logs.asSharedFlow()

    fun hasBlePermissions(): Boolean {
        val connectGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) ==
            PackageManager.PERMISSION_GRANTED
        val scanGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_SCAN) ==
            PackageManager.PERMISSION_GRANTED
        val locationGranted = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        return connectGranted && scanGranted && locationGranted
    }

    fun startScan() {
        if (!hasBlePermissions()) {
            emitSystemLog(BleLogType.ERROR, "Permissões Bluetooth/localização ausentes.")
            return
        }
        val scanner = adapter?.bluetoothLeScanner
        if (scanner == null) {
            emitSystemLog(BleLogType.ERROR, "Bluetooth LE não disponível neste aparelho.")
            return
        }

        stopScan()
        _scanResults.value = emptyList()

        scanCallback = object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult) {
                val device = BleDevice(
                    name = result.device.name,
                    address = result.device.address,
                    rssi = result.rssi
                )
                _scanResults.value = (_scanResults.value
                    .filterNot { it.address == device.address } + device)
                    .sortedByDescending { it.rssi }
            }

            override fun onScanFailed(errorCode: Int) {
                emitSystemLog(BleLogType.ERROR, "Falha no scan BLE: código $errorCode.")
            }
        }

        val settings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .build()
        scanner.startScan(null, settings, scanCallback)
        _connectionState.value = "Escaneando"
    }

    fun stopScan() {
        val callback = scanCallback ?: return
        runCatching { adapter?.bluetoothLeScanner?.stopScan(callback) }
        scanCallback = null
        if (gatt == null) _connectionState.value = "Desconectado"
    }

    fun connect(address: String) {
        if (!hasBlePermissions()) {
            emitSystemLog(BleLogType.ERROR, "Permissões Bluetooth ausentes para conectar.")
            return
        }
        stopScan()
        autoReconnectEnabled = false
        reconnectJob?.cancel()
        closeGatt()
        autoReconnectEnabled = true
        lastDeviceAddress = address
        val device = adapter?.getRemoteDevice(address)
        if (device == null) {
            emitSystemLog(BleLogType.ERROR, "Dispositivo $address não encontrado.")
            return
        }
        _connectionState.value = "Conectando a $address"
        gatt = device.connectGatt(context, false, callback, BluetoothDeviceTransportLe)
    }

    fun disconnect() {
        autoReconnectEnabled = false
        reconnectJob?.cancel()
        reconnectJob = null
        closeGatt()
        _services.value = emptyList()
        _connectionState.value = "Desconectado"
    }

    private fun closeGatt() {
        gatt?.disconnect()
        gatt?.close()
        gatt = null
    }

    fun read(serviceUuid: UUID, characteristicUuid: UUID) {
        val characteristic = findCharacteristic(serviceUuid, characteristicUuid)
        if (characteristic == null) {
            emitSystemLog(BleLogType.ERROR, "Characteristic não encontrada para leitura.")
            return
        }
        gatt?.readCharacteristic(characteristic)
    }

    fun write(serviceUuid: UUID, characteristicUuid: UUID, payload: ByteArray) {
        val characteristic = findCharacteristic(serviceUuid, characteristicUuid)
        if (characteristic == null) {
            emitSystemLog(BleLogType.ERROR, "Characteristic não encontrada para escrita.")
            return
        }

        val writeType = if (
            characteristic.properties and BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE != 0
        ) {
            BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE
        } else {
            BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            gatt?.writeCharacteristic(
                characteristic,
                payload,
                writeType
            )
        } else {
            characteristic.writeType = writeType
            characteristic.value = payload
            gatt?.writeCharacteristic(characteristic)
        }
        emitPacketLog(BleLogType.WRITE, serviceUuid, characteristicUuid, payload, "Escrita enviada")
    }

    fun setNotifyOrIndicate(
        serviceUuid: UUID,
        characteristicUuid: UUID,
        enable: Boolean,
        indication: Boolean
    ) {
        val characteristic = findCharacteristic(serviceUuid, characteristicUuid)
        if (characteristic == null) {
            emitSystemLog(BleLogType.ERROR, "Characteristic não encontrada para notificação.")
            return
        }
        val descriptor = characteristic.getDescriptor(CLIENT_CONFIG_DESCRIPTOR_UUID)
        if (descriptor == null) {
            emitSystemLog(BleLogType.ERROR, "Descriptor CCCD 0x2902 não encontrado.")
            return
        }

        gatt?.setCharacteristicNotification(characteristic, enable)
        val subscriptionKey = "${serviceUuid}:${characteristicUuid}"
        if (enable && indication) {
            indicationSubscriptions += subscriptionKey
        } else {
            indicationSubscriptions -= subscriptionKey
        }
        val value = when {
            !enable -> BluetoothGattDescriptor.DISABLE_NOTIFICATION_VALUE
            indication -> BluetoothGattDescriptor.ENABLE_INDICATION_VALUE
            else -> BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            gatt?.writeDescriptor(descriptor, value)
        } else {
            descriptor.value = value
            gatt?.writeDescriptor(descriptor)
        }
        emitSystemLog(
            if (indication) BleLogType.INDICATION else BleLogType.NOTIFICATION,
            if (enable) "Assinatura habilitada." else "Assinatura desabilitada."
        )
    }

    private fun findCharacteristic(
        serviceUuid: UUID,
        characteristicUuid: UUID
    ): BluetoothGattCharacteristic? =
        gatt?.getService(serviceUuid)?.getCharacteristic(characteristicUuid)

    private val callback = object : BluetoothGattCallback() {
        override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
            when (newState) {
                BluetoothProfile.STATE_CONNECTED -> {
                    this@BleManager.gatt = gatt
                    _connectionState.value = "Conectado: ${gatt.device.address}"
                    emitSystemLog(BleLogType.CONNECTION, "Conectado. Descobrindo services BLE.")
                    gatt.discoverServices()
                }

                BluetoothProfile.STATE_DISCONNECTED -> {
                    _connectionState.value = "Desconectado"
                    emitSystemLog(BleLogType.CONNECTION, "Desconectado. Reconexão automática preparada.")
                    scheduleReconnect()
                }
            }
        }

        override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
            if (status != BluetoothGatt.GATT_SUCCESS) {
                emitSystemLog(BleLogType.ERROR, "Falha ao descobrir services: status $status.")
                return
            }
            _services.value = gatt.services.map { service -> service.toNode() }
            autoEnableKnownHealthCharacteristics(gatt)
        }

        @Deprecated("Usado abaixo do Android 13")
        override fun onCharacteristicRead(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            status: Int
        ) {
            if (status == BluetoothGatt.GATT_SUCCESS) {
                logCharacteristic(BleLogType.READ, characteristic, characteristic.value)
            }
        }

        override fun onCharacteristicRead(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            value: ByteArray,
            status: Int
        ) {
            if (status == BluetoothGatt.GATT_SUCCESS) {
                logCharacteristic(BleLogType.READ, characteristic, value)
            }
        }

        @Deprecated("Usado abaixo do Android 13")
        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic
        ) {
            logCharacteristic(BleLogType.NOTIFICATION, characteristic, characteristic.value)
        }

        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            value: ByteArray
        ) {
            logCharacteristic(BleLogType.NOTIFICATION, characteristic, value)
        }
    }

    private fun BluetoothGattService.toNode(): BleServiceNode =
        BleServiceNode(
            uuid = uuid,
            characteristics = characteristics.map {
                BleCharacteristicNode(
                    serviceUuid = uuid,
                    uuid = it.uuid,
                    properties = it.properties
                )
            }
        )

    private fun autoEnableKnownHealthCharacteristics(gatt: BluetoothGatt) {
        gatt.getService(BATTERY_SERVICE_UUID)
            ?.getCharacteristic(BATTERY_LEVEL_UUID)
            ?.let { characteristic ->
                gatt.readCharacteristic(characteristic)
                emitSystemLog(BleLogType.CONNECTION, "Leitura automática de bateria solicitada.")
            }

        gatt.getService(HEART_RATE_SERVICE_UUID)
            ?.getCharacteristic(HEART_RATE_MEASUREMENT_UUID)
            ?.let { characteristic ->
                val descriptor = characteristic.getDescriptor(CLIENT_CONFIG_DESCRIPTOR_UUID)
                gatt.setCharacteristicNotification(characteristic, true)
                if (descriptor != null) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        gatt.writeDescriptor(
                            descriptor,
                            BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                        )
                    } else {
                        descriptor.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                        gatt.writeDescriptor(descriptor)
                    }
                    emitSystemLog(BleLogType.CONNECTION, "Notificação automática de batimentos habilitada.")
                }
            }

        gatt.getService(UART_SERVICE_UUID)
            ?.getCharacteristic(UART_NOTIFY_UUID)
            ?.let { characteristic ->
                val descriptor = characteristic.getDescriptor(CLIENT_CONFIG_DESCRIPTOR_UUID)
                gatt.setCharacteristicNotification(characteristic, true)
                if (descriptor != null) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        gatt.writeDescriptor(
                            descriptor,
                            BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                        )
                    } else {
                        descriptor.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                        gatt.writeDescriptor(descriptor)
                    }
                    emitSystemLog(BleLogType.CONNECTION, "Notificação UART do relógio habilitada.")
                }
            }
    }

    private fun logCharacteristic(
        type: BleLogType,
        characteristic: BluetoothGattCharacteristic,
        value: ByteArray
    ) {
        val resolvedType = if (
            type == BleLogType.NOTIFICATION &&
            "${characteristic.service.uuid}:${characteristic.uuid}" in indicationSubscriptions
        ) {
            BleLogType.INDICATION
        } else {
            type
        }
        emitPacketLog(
            type = resolvedType,
            serviceUuid = characteristic.service.uuid,
            characteristicUuid = characteristic.uuid,
            payload = value,
            message = null
        )
    }

    private fun emitPacketLog(
        type: BleLogType,
        serviceUuid: UUID?,
        characteristicUuid: UUID?,
        payload: ByteArray,
        message: String?
    ) {
        _logs.tryEmit(
            BleLog(
                timestampMillis = System.currentTimeMillis(),
                deviceAddress = lastDeviceAddress,
                type = type,
                serviceUuid = serviceUuid?.toString(),
                characteristicUuid = characteristicUuid?.toString(),
                hex = BlePacketFormat.bytesToHex(payload),
                ascii = BlePacketFormat.bytesToAscii(payload),
                message = message
            )
        )
    }

    private fun emitSystemLog(type: BleLogType, message: String) {
        _logs.tryEmit(
            BleLog(
                timestampMillis = System.currentTimeMillis(),
                deviceAddress = lastDeviceAddress,
                type = type,
                serviceUuid = null,
                characteristicUuid = null,
                hex = "",
                ascii = "",
                message = message
            )
        )
    }

    private fun scheduleReconnect() {
        if (!autoReconnectEnabled) return
        val address = lastDeviceAddress ?: return
        reconnectJob?.cancel()
        reconnectJob = scope.launch {
            delay(4_000)
            if (gatt == null || connectionState.value == "Desconectado") {
                connect(address)
            }
        }
    }

    companion object {
        private val CLIENT_CONFIG_DESCRIPTOR_UUID: UUID =
            UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")
        private val BATTERY_SERVICE_UUID: UUID =
            UUID.fromString("0000180f-0000-1000-8000-00805f9b34fb")
        private val BATTERY_LEVEL_UUID: UUID =
            UUID.fromString("00002a19-0000-1000-8000-00805f9b34fb")
        private val HEART_RATE_SERVICE_UUID: UUID =
            UUID.fromString("0000180d-0000-1000-8000-00805f9b34fb")
        private val HEART_RATE_MEASUREMENT_UUID: UUID =
            UUID.fromString("00002a37-0000-1000-8000-00805f9b34fb")
        private val UART_SERVICE_UUID: UUID =
            UUID.fromString("6e400001-b5a3-f393-e0a9-e50e24dcca9f")
        private val UART_NOTIFY_UUID: UUID =
            UUID.fromString("6e400003-b5a3-f393-e0a9-e50e24dcca9f")

        private val BluetoothDeviceTransportLe: Int
            get() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                android.bluetooth.BluetoothDevice.TRANSPORT_LE
            } else {
                0
            }
    }
}
