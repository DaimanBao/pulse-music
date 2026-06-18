package com.example.data.repository

import com.example.data.local.dao.HistoryDao
import com.example.data.local.datastore.SettingsDataStore
import com.example.data.local.entity.HistoryEntity
import com.example.domain.model.History
import com.example.domain.model.Song
import com.example.domain.repository.HistoryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

class HistoryRepositoryImpl(
    private val historyDao: HistoryDao,
    private val settingsDataStore: SettingsDataStore
) : HistoryRepository {

    override fun getHistory(): Flow<List<History>> {
        return historyDao.getRecentHistorySongs().map { list ->
            list.map { entity ->
                History(
                    song = entity.toDomain(),
                    playedAt = System.currentTimeMillis()
                )
            }
        }
    }

    override suspend fun addToHistory(song: Song) {
        historyDao.insertHistory(
            HistoryEntity(
                songId = song.id,
                playedAt = System.currentTimeMillis(),
                seekPosition = 0
            )
        )
        settingsDataStore.saveLastPlayed(song.id, 0L)
    }

    override suspend fun clearHistory() {
        historyDao.clearHistory()
    }

    override suspend fun saveSeekPosition(songId: String, position: Long) {
        settingsDataStore.saveLastPlayed(songId, position)
    }

    override suspend fun getSeekPosition(songId: String): Long {
        val lastSongId = settingsDataStore.lastPlayedSongId.first()
        return if (lastSongId == songId) {
            settingsDataStore.lastPlayedSeek.first()
        } else {
            0L
        }
    }

    override suspend fun getLastPlayed(): History? {
        val lastHistory = historyDao.getLastPlayedHistory() ?: return null
        val songEntity = historyDao.getSongById(lastHistory.songId) ?: return null
        val lastSeek = settingsDataStore.lastPlayedSeek.first()
        return History(
            id = lastHistory.id,
            song = songEntity.toDomain(),
            playedAt = lastHistory.playedAt,
            seekPosition = lastSeek
        )
    }
}
