package com.example.domain.usecase.equalizer

import com.example.domain.model.EqualizerSettings
import com.example.domain.repository.EqualizerRepository

class ApplyEqualizerUseCase(private val equalizerRepository: EqualizerRepository) {
    suspend operator fun invoke(settings: EqualizerSettings) {
        val boundedLevels = settings.bandLevels.map { level ->
            level.coerceIn(-1500, 1500)
        }
        val validatedSettings = settings.copy(
            bandLevels = boundedLevels,
            bassBoostStrength = settings.bassBoostStrength.coerceIn(0, 1000),
            virtualizerStrength = settings.virtualizerStrength.coerceIn(0, 1000)
        )
        equalizerRepository.saveSettings(validatedSettings)
        equalizerRepository.applySettings(validatedSettings)
    }
}
