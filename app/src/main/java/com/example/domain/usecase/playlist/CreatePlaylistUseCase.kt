package com.example.domain.usecase.playlist

import com.example.domain.repository.PlaylistRepository

class CreatePlaylistUseCase(private val playlistRepository: PlaylistRepository) {
    suspend operator fun invoke(name: String): Long {
        if (name.isBlank()) throw IllegalArgumentException("Tên danh sách phát không được để trống")
        return playlistRepository.createPlaylist(name.trim())
    }
}
