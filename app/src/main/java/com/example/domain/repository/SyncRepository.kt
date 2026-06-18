package com.example.domain.repository

import com.example.domain.model.Playlist
import com.example.domain.model.Song

interface SyncRepository {
    suspend fun uploadPlaylistsAndFavorites(
        userId: String,
        playlists: List<Playlist>,
        favorites: List<Song>
    ): Result<Unit>
    
    suspend fun downloadPlaylistsAndFavorites(userId: String): Result<Pair<List<Playlist>, List<Song>>>
}
