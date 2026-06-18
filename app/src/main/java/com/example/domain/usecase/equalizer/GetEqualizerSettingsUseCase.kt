package com.example.domain.usecase.equalizer

import com.example.domain.model.EqualizerSettings
import com.example.domain.repository.EqualizerRepository
import kotlinx.coroutines.flow.Flow

class GetEqualizerSettingsUseCase(private val equalizerRepository: EqualizerRepository) {
    operator fun invoke(): Flow<EqualizerSettings> {
        return equalizerRepository.getSettings()
    }
}
