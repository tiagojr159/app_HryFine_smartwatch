package com.openwatch.connect.viewmodel

import androidx.lifecycle.ViewModel
import com.openwatch.connect.data.repository.FeatureRepository
import com.openwatch.connect.data.repository.FitnessAction
import com.openwatch.connect.data.repository.HealthAction
import com.openwatch.connect.domain.model.DeveloperMode
import com.openwatch.connect.domain.model.SocialAppChannel
import com.openwatch.connect.domain.model.SportMode
import com.openwatch.connect.domain.model.UtilityAction
import java.util.UUID

class FeatureViewModel(private val repository: FeatureRepository) : ViewModel() {
    val services = repository.services
    val connectionState = repository.connectionState
    val health = repository.health
    val fitness = repository.fitness
    val developerModes = repository.developerModes

    fun enableNotifications(serviceUuid: UUID, characteristicUuid: UUID) =
        repository.enableNotifications(serviceUuid, characteristicUuid)

    fun health(serviceUuid: UUID, characteristicUuid: UUID, action: HealthAction) =
        repository.healthCommand(serviceUuid, characteristicUuid, action)

    fun setHeartRateAlertLimits(low: Int, high: Int) =
        repository.setHeartRateAlertLimits(low, high)

    fun fitness(serviceUuid: UUID, characteristicUuid: UUID, action: FitnessAction) =
        repository.fitnessCommand(serviceUuid, characteristicUuid, action)

    fun setDailyStepGoal(steps: Int) = repository.setDailyStepGoal(steps)

    fun startWorkout(serviceUuid: UUID, characteristicUuid: UUID, mode: SportMode) =
        repository.startWorkout(serviceUuid, characteristicUuid, mode)

    fun stopWorkout(serviceUuid: UUID, characteristicUuid: UUID) =
        repository.stopWorkout(serviceUuid, characteristicUuid)

    fun notification(serviceUuid: UUID, characteristicUuid: UUID, channel: SocialAppChannel, enabled: Boolean) =
        repository.setNotificationChannel(serviceUuid, characteristicUuid, channel, enabled)

    fun syncContacts(serviceUuid: UUID, characteristicUuid: UUID) =
        repository.syncContacts(serviceUuid, characteristicUuid)

    fun requestCallHistory(serviceUuid: UUID, characteristicUuid: UUID) =
        repository.requestCallHistory(serviceUuid, characteristicUuid)

    fun dial(serviceUuid: UUID, characteristicUuid: UUID, number: String) =
        repository.dialBluetooth(serviceUuid, characteristicUuid, number)

    fun bluetoothUtility(serviceUuid: UUID, characteristicUuid: UUID, action: UtilityAction) =
        repository.bluetoothUtility(serviceUuid, characteristicUuid, action)

    fun requestOnlineWatchfaces(serviceUuid: UUID, characteristicUuid: UUID) =
        repository.requestOnlineWatchfaces(serviceUuid, characteristicUuid)

    fun setPhotoWatchface(serviceUuid: UUID, characteristicUuid: UUID) =
        repository.setPhotoWatchface(serviceUuid, characteristicUuid)

    fun wallpaper(serviceUuid: UUID, characteristicUuid: UUID, rgb565: Int) =
        repository.setWallpaperColor(serviceUuid, characteristicUuid, rgb565)

    fun brightness(serviceUuid: UUID, characteristicUuid: UUID, percent: Int) =
        repository.setBrightness(serviceUuid, characteristicUuid, percent)

    fun language(serviceUuid: UUID, characteristicUuid: UUID, languageCode: String) =
        repository.setLanguage(serviceUuid, characteristicUuid, languageCode)

    fun timeFormat(serviceUuid: UUID, characteristicUuid: UUID, enabled24h: Boolean) =
        repository.setTimeFormat24h(serviceUuid, characteristicUuid, enabled24h)

    fun utility(serviceUuid: UUID, characteristicUuid: UUID, action: UtilityAction) =
        repository.utility(serviceUuid, characteristicUuid, action)

    fun weather(serviceUuid: UUID, characteristicUuid: UUID, summary: String) =
        repository.syncWeather(serviceUuid, characteristicUuid, summary)

    fun calendar(serviceUuid: UUID, characteristicUuid: UUID, title: String) =
        repository.syncCalendar(serviceUuid, characteristicUuid, title)

    fun configureGoal(serviceUuid: UUID, characteristicUuid: UUID, steps: Int, calories: Int) =
        repository.configureGoal(serviceUuid, characteristicUuid, steps, calories)

    fun syncTime(serviceUuid: UUID, characteristicUuid: UUID) =
        repository.syncTime(serviceUuid, characteristicUuid)

    fun syncDate(serviceUuid: UUID, characteristicUuid: UUID) =
        repository.syncDate(serviceUuid, characteristicUuid)

    fun ota(serviceUuid: UUID, characteristicUuid: UUID) =
        repository.otaHandshake(serviceUuid, characteristicUuid)

    fun cloud(serviceUuid: UUID, characteristicUuid: UUID) =
        repository.cloudSyncMarker(serviceUuid, characteristicUuid)

    fun developer(serviceUuid: UUID, characteristicUuid: UUID, mode: DeveloperMode) =
        repository.toggleDeveloperMode(serviceUuid, characteristicUuid, mode)
}
