package com.openwatch.connect.data.fitness

import com.openwatch.connect.data.repository.FeatureRepository

class FitnessManager(private val featureRepository: FeatureRepository) {
    val fitness = featureRepository.fitness
}
