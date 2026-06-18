package com.example.domain.repository

import com.example.domain.model.EqualizerSettings
import kotlinx.coroutines.flow.Flow

interface EqualizerRepository {
    fun getSettings(): Flow<EqualizerSettings>
    suspend fun saveSettings(settings: EqualizerSettings)
    suspend fun applySettings(settings: EqualizerSettings)
    fun getPresets(): List<String>
    suspend fun initAudioSession(audioSessionId: Int)
    suspend fun release()
}
