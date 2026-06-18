package com.example.domain.usecase.playlist

import com.example.domain.repository.PlaylistRepository

class DeletePlaylistUseCase(private val playlistRepository: PlaylistRepository) {
    suspend operator fun invoke(playlistId: Long) {
        playlistRepository.deletePlaylist(playlistId)
    }
}
