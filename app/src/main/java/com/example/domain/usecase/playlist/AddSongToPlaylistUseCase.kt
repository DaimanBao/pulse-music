package com.example.domain.usecase.playlist

import com.example.domain.model.Song
import com.example.domain.repository.PlaylistRepository

class AddSongToPlaylistUseCase(private val playlistRepository: PlaylistRepository) {
    suspend operator fun invoke(playlistId: Long, song: Song) {
        playlistRepository.addSongToPlaylist(playlistId, song)
    }
}
