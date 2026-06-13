package com.openwatch.connect.data

import android.content.Context
import com.openwatch.connect.data.ble.BleManager
import com.openwatch.connect.data.database.OpenWatchDatabase
import com.openwatch.connect.data.protocol.GenericSmartwatchProtocolInterpreter
import com.openwatch.connect.data.repository.BleRepository
import com.openwatch.connect.data.repository.FeatureRepository

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    private val database = OpenWatchDatabase.create(appContext)
    private val protocolInterpreter = GenericSmartwatchProtocolInterpreter()

    val bleManager: BleManager = BleManager(appContext)
    val repository: BleRepository = BleRepository(
        context = appContext,
        bleManager = bleManager,
        logDao = database.bleLogDao(),
        deviceDao = database.deviceDao(),
        metricDao = database.metricDao(),
        protocolInterpreter = protocolInterpreter
    )
    val featureRepository: FeatureRepository = FeatureRepository(repository)
}
