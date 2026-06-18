package com.example.domain.repository

import com.example.domain.model.History
import com.example.domain.model.Song
import kotlinx.coroutines.flow.Flow

interface HistoryRepository {
    fun getHistory(): Flow<List<History>>
    suspend fun addToHistory(song: Song)
    suspend fun clearHistory()
    suspend fun saveSeekPosition(songId: String, position: Long)
    suspend fun getSeekPosition(songId: String): Long
    suspend fun getLastPlayed(): History?
}
