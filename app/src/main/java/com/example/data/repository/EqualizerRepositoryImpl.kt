package com.example.data.repository

import com.example.data.audiofx.EqualizerManager
import com.example.data.local.datastore.SettingsDataStore
import com.example.domain.model.EqualizerSettings
import com.example.domain.repository.EqualizerRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class EqualizerRepositoryImpl(
    private val settingsDataStore: SettingsDataStore,
    private val equalizerManager: EqualizerManager
) : EqualizerRepository {

    override fun getSettings(): Flow<EqualizerSettings> {
        return settingsDataStore.equalizerSettings
    }

    override suspend fun saveSettings(settings: EqualizerSettings) {
        settingsDataStore.saveEqualizerSettings(settings)
    }

    override suspend fun applySettings(settings: EqualizerSettings) {
        equalizerManager.applyEqualizerSettings(settings)
    }

    override fun getPresets(): List<String> {
        return listOf("Normal", "Classical", "Dance", "Flat", "Folk", "Heavy Metal", "Hip Hop", "Jazz", "Pop", "Rock")
    }

    override suspend fun initAudioSession(audioSessionId: Int) {
        val settings = getSettings().first()
        equalizerManager.init(audioSessionId, settings)
    }

    override suspend fun release() {
        equalizerManager.release()
    }
}
