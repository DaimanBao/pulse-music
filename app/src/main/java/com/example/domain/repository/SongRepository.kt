package com.example.domain.repository

import com.example.domain.model.Song
import kotlinx.coroutines.flow.Flow

import kotlinx.coroutines.flow.SharedFlow

interface SongRepository {
    val deletedSongIdFlow: SharedFlow<String>
    fun getAllSongs(): Flow<List<Song>>
    fun searchSongs(query: String): Flow<List<Song>>
    suspend fun toggleFavorite(songId: String)
    suspend fun scanMediaStore()
    suspend fun recognizeFromAudio(audioData: ByteArray): Song?
    suspend fun insertSong(song: Song)
    suspend fun deleteSong(songId: String)
}
