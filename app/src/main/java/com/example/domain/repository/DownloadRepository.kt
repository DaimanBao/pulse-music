package com.example.domain.repository

import com.example.domain.model.DownloadItem
import kotlinx.coroutines.flow.Flow

interface DownloadRepository {
    suspend fun searchTracks(query: String): List<DownloadItem>
    fun getDownloadHistory(): Flow<List<DownloadItem>>
    suspend fun startDownload(item: DownloadItem): Flow<Int>
    suspend fun cancelDownload(id: String)
    suspend fun updateDownloadStatus(id: String, status: String, progress: Int, filePath: String? = null)
}
