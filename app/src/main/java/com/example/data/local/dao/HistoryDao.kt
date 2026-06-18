package com.example.data.local.dao

import androidx.room.*
import com.example.data.local.entity.HistoryEntity
import com.example.data.local.entity.SongEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface HistoryDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(history: HistoryEntity)

    @Query("""
        SELECT s.* FROM songs s
        INNER JOIN history h ON s.id = h.songId
        ORDER BY h.playedAt DESC
    """)
    fun getRecentHistorySongs(): Flow<List<SongEntity>>

    @Query("""
        SELECT h.* FROM history h
        ORDER BY h.playedAt DESC
        LIMIT 1
    """)
    suspend fun getLastPlayedHistory(): HistoryEntity?

    @Query("SELECT * FROM songs WHERE id = :songId")
    suspend fun getSongById(songId: String): SongEntity?

    @Query("DELETE FROM history")
    suspend fun clearHistory()
}
