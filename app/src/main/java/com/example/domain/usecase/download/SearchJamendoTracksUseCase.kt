package com.example.domain.usecase.download

import com.example.domain.model.DownloadItem
import com.example.domain.repository.DownloadRepository

class SearchJamendoTracksUseCase(private val downloadRepository: DownloadRepository) {
    suspend operator fun invoke(query: String): List<DownloadItem> {
        val trimmed = query.trim()
        if (trimmed.isBlank()) {
            throw IllegalArgumentException("Vui lòng nhập tên bài hát hoặc nghệ sĩ!")
        }
        return downloadRepository.searchTracks(trimmed)
    }
}
