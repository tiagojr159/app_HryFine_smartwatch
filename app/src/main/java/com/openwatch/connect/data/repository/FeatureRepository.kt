package com.openwatch.connect.data.repository

import com.openwatch.connect.data.protocol.FeatureCommandBuilder
import com.openwatch.connect.domain.model.DeveloperMode
import com.openwatch.connect.domain.model.FitnessSnapshot
import com.openwatch.connect.domain.model.HealthSnapshot
import com.openwatch.connect.domain.model.SocialAppChannel
import com.openwatch.connect.domain.model.SportMode
import com.openwatch.connect.domain.model.UtilityAction
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

class FeatureRepository(
    private val bleRepository: BleRepository,
    private val commandBuilder: FeatureCommandBuilder = FeatureCommandBuilder()
) {
    val services = bleRepository.bleManager.services
    val connectionState = bleRepository.bleManager.connectionState

    private val _health = MutableStateFlow(HealthSnapshot())
    val health: StateFlow<HealthSnapshot> = _health.asStateFlow()

    private val _fitness = MutableStateFlow(FitnessSnapshot())
    val fitness: StateFlow<FitnessSnapshot> = _fitness.asStateFlow()

    private val _developerModes = MutableStateFlow(setOf<DeveloperMode>())
    val developerModes: StateFlow<Set<DeveloperMode>> = _developerModes.asStateFlow()

    fun healthCommand(serviceUuid: UUID, characteristicUuid: UUID, action: HealthAction) {
        val command = when (action) {
            HealthAction.HEART_RATE_MANUAL -> commandBuilder.requestHeartRateManual()
            HealthAction.HEART_RATE_AUTO_ON -> commandBuilder.setHeartRateAuto(true)
            HealthAction.HEART_RATE_AUTO_OFF -> commandBuilder.setHeartRateAuto(false)
            HealthAction.HEART_RATE_HISTORY -> commandBuilder.requestHeartRateHistory()
            HealthAction.SPO2 -> commandBuilder.requestSpo2()
            HealthAction.BLOOD_PRESSURE -> commandBuilder.requestBloodPressureEstimate()
            HealthAction.SLEEP_REPORT -> commandBuilder.requestSleepReport()
            HealthAction.HEART_RATE_ALERTS -> commandBuilder.setHeartRateAlerts(
                _health.value.lowHeartRateAlert,
                _health.value.highHeartRateAlert
            )
        }
        bleRepository.write(serviceUuid, characteristicUuid, command)
    }

    fun enableNotifications(serviceUuid: UUID, characteristicUuid: UUID) =
        bleRepository.enableNotifications(serviceUuid, characteristicUuid)

    fun setHeartRateAlertLimits(low: Int, high: Int) {
        _health.value = _health.value.copy(
            lowHeartRateAlert = low.coerceIn(30, 100),
            highHeartRateAlert = high.coerceIn(80, 220)
        )
    }

    fun fitnessCommand(serviceUuid: UUID, characteristicUuid: UUID, action: FitnessAction) {
        val command = when (action) {
            FitnessAction.STEPS -> commandBuilder.requestSteps()
            FitnessAction.ACTIVITY_HISTORY -> commandBuilder.requestActivityHistory()
            FitnessAction.SET_GOAL -> commandBuilder.setDailyGoal(_fitness.value.dailyStepGoal)
        }
        bleRepository.write(serviceUuid, characteristicUuid, command)
    }

    fun setDailyStepGoal(steps: Int) {
        _fitness.value = _fitness.value.copy(dailyStepGoal = steps.coerceIn(500, 100_000))
    }

    fun startWorkout(serviceUuid: UUID, characteristicUuid: UUID, mode: SportMode) {
        _fitness.value = _fitness.value.copy(activeSportMode = mode, workoutRunning = true)
        bleRepository.write(serviceUuid, characteristicUuid, commandBuilder.startWorkout(mode))
    }

    fun stopWorkout(serviceUuid: UUID, characteristicUuid: UUID) {
        val mode = _fitness.value.activeSportMode ?: SportMode.FREE_TRAINING
        _fitness.value = _fitness.value.copy(workoutRunning = false)
        bleRepository.write(serviceUuid, characteristicUuid, commandBuilder.stopWorkout(mode))
    }

    fun setNotificationChannel(serviceUuid: UUID, characteristicUuid: UUID, channel: SocialAppChannel, enabled: Boolean) {
        bleRepository.write(serviceUuid, characteristicUuid, commandBuilder.setNotificationChannel(channel, enabled))
    }

    fun syncContacts(serviceUuid: UUID, characteristicUuid: UUID) =
        bleRepository.write(serviceUuid, characteristicUuid, commandBuilder.syncContacts())

    fun requestCallHistory(serviceUuid: UUID, characteristicUuid: UUID) =
        bleRepository.write(serviceUuid, characteristicUuid, commandBuilder.requestCallHistory())

    fun dialBluetooth(serviceUuid: UUID, characteristicUuid: UUID, number: String) =
        bleRepository.write(serviceUuid, characteristicUuid, commandBuilder.dialBluetooth(number))

    fun bluetoothUtility(serviceUuid: UUID, characteristicUuid: UUID, action: UtilityAction) {
        val command = when (action) {
            UtilityAction.FIND_WATCH -> commandBuilder.findWatch()
            UtilityAction.FIND_PHONE -> commandBuilder.findPhoneAck()
            UtilityAction.ANTI_LOST_ON -> commandBuilder.antiLost(true)
            UtilityAction.ANTI_LOST_OFF -> commandBuilder.antiLost(false)
            else -> commandBuilder.utility(action)
        }
        bleRepository.write(serviceUuid, characteristicUuid, command)
    }

    fun requestOnlineWatchfaces(serviceUuid: UUID, characteristicUuid: UUID) =
        bleRepository.write(serviceUuid, characteristicUuid, commandBuilder.requestOnlineWatchfaces())

    fun setPhotoWatchface(serviceUuid: UUID, characteristicUuid: UUID) =
        bleRepository.write(serviceUuid, characteristicUuid, commandBuilder.setPhotoWatchface())

    fun setWallpaperColor(serviceUuid: UUID, characteristicUuid: UUID, rgb565: Int) =
        bleRepository.write(serviceUuid, characteristicUuid, commandBuilder.setWallpaperColor(rgb565))

    fun setBrightness(serviceUuid: UUID, characteristicUuid: UUID, percent: Int) =
        bleRepository.write(serviceUuid, characteristicUuid, commandBuilder.setBrightness(percent))

    fun setLanguage(serviceUuid: UUID, characteristicUuid: UUID, languageCode: String) =
        bleRepository.write(serviceUuid, characteristicUuid, commandBuilder.setLanguage(languageCode))

    fun setTimeFormat24h(serviceUuid: UUID, characteristicUuid: UUID, enabled: Boolean) =
        bleRepository.write(serviceUuid, characteristicUuid, commandBuilder.setTimeFormat24h(enabled))

    fun utility(serviceUuid: UUID, characteristicUuid: UUID, action: UtilityAction) =
        bleRepository.write(serviceUuid, characteristicUuid, commandBuilder.utility(action))

    fun syncWeather(serviceUuid: UUID, characteristicUuid: UUID, summary: String) =
        bleRepository.write(serviceUuid, characteristicUuid, commandBuilder.syncWeather(summary))

    fun syncCalendar(serviceUuid: UUID, characteristicUuid: UUID, title: String) =
        bleRepository.write(serviceUuid, characteristicUuid, commandBuilder.syncCalendar(title))

    fun configureGoal(serviceUuid: UUID, characteristicUuid: UUID, steps: Int, calories: Int) =
        bleRepository.write(serviceUuid, characteristicUuid, commandBuilder.configureGoal(steps, calories))

    fun syncTime(serviceUuid: UUID, characteristicUuid: UUID) =
        bleRepository.syncTime(serviceUuid, characteristicUuid)

    fun syncDate(serviceUuid: UUID, characteristicUuid: UUID) =
        bleRepository.syncDate(serviceUuid, characteristicUuid)

    fun otaHandshake(serviceUuid: UUID, characteristicUuid: UUID) =
        bleRepository.write(serviceUuid, characteristicUuid, commandBuilder.otaHandshake())

    fun cloudSyncMarker(serviceUuid: UUID, characteristicUuid: UUID) =
        bleRepository.write(serviceUuid, characteristicUuid, commandBuilder.cloudSyncMarker())

    fun toggleDeveloperMode(serviceUuid: UUID, characteristicUuid: UUID, mode: DeveloperMode) {
        val next = if (mode in _developerModes.value) {
            _developerModes.value - mode
        } else {
            _developerModes.value + mode
        }
        _developerModes.value = next
        bleRepository.write(serviceUuid, characteristicUuid, commandBuilder.developerMode(next.isNotEmpty()))
    }
}

enum class HealthAction {
    HEART_RATE_MANUAL,
    HEART_RATE_AUTO_ON,
    HEART_RATE_AUTO_OFF,
    HEART_RATE_HISTORY,
    SPO2,
    BLOOD_PRESSURE,
    SLEEP_REPORT,
    HEART_RATE_ALERTS
}

enum class FitnessAction {
    STEPS,
    ACTIVITY_HISTORY,
    SET_GOAL
}
