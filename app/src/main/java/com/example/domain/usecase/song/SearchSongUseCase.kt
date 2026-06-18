package com.example.domain.usecase.song

import com.example.domain.model.Song
import com.example.domain.repository.SongRepository
import kotlinx.coroutines.flow.Flow

class SearchSongUseCase(private val songRepository: SongRepository) {
    operator fun invoke(query: String): Flow<List<Song>> {
        if (query.isBlank()) return songRepository.getAllSongs()
        return songRepository.searchSongs(query)
    }
}
