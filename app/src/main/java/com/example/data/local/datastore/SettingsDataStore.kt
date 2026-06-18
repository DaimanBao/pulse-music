package com.example.data.local.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.EqualizerSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "pulse_music_settings")

class SettingsDataStore(private val context: Context) {
    companion object {
        val EQ_ENABLED = booleanPreferencesKey("eq_enabled")
        val EQ_PRESET_NAME = stringPreferencesKey("eq_preset_name")
        val EQ_BANDS = stringPreferencesKey("eq_bands") 
        val EQ_BASS = intPreferencesKey("eq_bass")
        val EQ_VIRTUALIZER = intPreferencesKey("eq_virtualizer")
        
        val LAST_PLAYED_SONG_ID = stringPreferencesKey("last_played_song_id")
        val LAST_PLAYED_SEEK = longPreferencesKey("last_played_seek")
    }

    val equalizerSettings: Flow<EqualizerSettings> = context.dataStore.data.map { preferences ->
        val bandsStr = preferences[EQ_BANDS] ?: "0,0,0,0,0"
        val bands = try {
            bandsStr.split(",").map { it.toInt() }
        } catch (e: Exception) {
            listOf(0, 0, 0, 0, 0)
        }
        EqualizerSettings(
            isEnabled = preferences[EQ_ENABLED] ?: false,
            presetName = preferences[EQ_PRESET_NAME] ?: "Normal",
            bandLevels = bands,
            bassBoostStrength = preferences[EQ_BASS] ?: 0,
            virtualizerStrength = preferences[EQ_VIRTUALIZER] ?: 0
        )
    }

    suspend fun saveEqualizerSettings(settings: EqualizerSettings) {
        context.dataStore.edit { preferences ->
            preferences[EQ_ENABLED] = settings.isEnabled
            preferences[EQ_PRESET_NAME] = settings.presetName
            preferences[EQ_BANDS] = settings.bandLevels.joinToString(",")
            preferences[EQ_BASS] = settings.bassBoostStrength
            preferences[EQ_VIRTUALIZER] = settings.virtualizerStrength
        }
    }

    val lastPlayedSongId: Flow<String?> = context.dataStore.data.map { it[LAST_PLAYED_SONG_ID] }
    val lastPlayedSeek: Flow<Long> = context.dataStore.data.map { it[LAST_PLAYED_SEEK] ?: 0L }

    suspend fun saveLastPlayed(songId: String, seekPosition: Long) {
        context.dataStore.edit { preferences ->
            preferences[LAST_PLAYED_SONG_ID] = songId
            preferences[LAST_PLAYED_SEEK] = seekPosition
        }
    }

    suspend fun clearLastPlayedIfMatches(songId: String) {
        context.dataStore.edit { preferences ->
            if (preferences[LAST_PLAYED_SONG_ID] == songId) {
                preferences.remove(LAST_PLAYED_SONG_ID)
                preferences.remove(LAST_PLAYED_SEEK)
            }
        }
    }
}
