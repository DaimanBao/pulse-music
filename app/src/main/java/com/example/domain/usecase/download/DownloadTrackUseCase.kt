package com.example.domain.usecase.download

import com.example.domain.model.DownloadItem
import com.example.domain.repository.DownloadRepository
import kotlinx.coroutines.flow.Flow

class DownloadTrackUseCase(private val downloadRepository: DownloadRepository) {
    suspend operator fun invoke(item: DownloadItem): Flow<Int> {
        return downloadRepository.startDownload(item)
    }
}
