package com.openwatch.connect.data.health

import com.openwatch.connect.data.repository.FeatureRepository

class HealthManager(private val featureRepository: FeatureRepository) {
    val health = featureRepository.health
}
