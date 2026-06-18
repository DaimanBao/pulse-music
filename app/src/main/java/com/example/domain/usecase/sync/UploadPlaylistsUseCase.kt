package com.example.domain.usecase.sync

import com.example.domain.repository.AuthRepository
import com.example.domain.repository.PlaylistRepository
import com.example.domain.repository.SongRepository
import com.example.domain.repository.SyncRepository
import kotlinx.coroutines.flow.first

class UploadPlaylistsUseCase(
    private val authRepository: AuthRepository,
    private val playlistRepository: PlaylistRepository,
    private val songRepository: SongRepository,
    private val syncRepository: SyncRepository
) {
    suspend operator fun invoke(): Result<Unit> {
        val user = authRepository.getCurrentUser() 
            ?: return Result.failure(IllegalStateException("Người dùng chưa đăng nhập. Vui lòng đăng nhập Google để đồng bộ!"))
        
        val playlists = playlistRepository.getPlaylists().first()
        val favorites = songRepository.getAllSongs().first().filter { it.isFavorite }

        return syncRepository.uploadPlaylistsAndFavorites(user.uid, playlists, favorites)
    }
}
