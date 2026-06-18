package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.domain.model.DownloadItem

@Entity(tableName = "downloads")
data class DownloadEntity(
    @PrimaryKey val id: String,
    val youtubeUrl: String,
    val title: String,
    val artist: String,
    val thumbnail: String? = null,
    val fileType: String,
    val status: String,
    val filePath: String? = null,
    val progress: Int = 0,
    val fileSize: Long = 0,
    val downloadedAt: Long = System.currentTimeMillis()
) {
    fun toDomain(): DownloadItem = DownloadItem(
        id = id,
        youtubeUrl = youtubeUrl,
        title = title,
        artist = artist,
        thumbnail = thumbnail,
        fileType = fileType,
        status = status,
        filePath = filePath,
        progress = progress,
        fileSize = fileSize,
        downloadedAt = downloadedAt
    )

    companion object {
        fun fromDomain(item: DownloadItem): DownloadEntity = DownloadEntity(
            id = item.id,
            youtubeUrl = item.youtubeUrl,
            title = item.title,
            artist = item.artist,
            thumbnail = item.thumbnail,
            fileType = item.fileType,
            status = item.status,
            filePath = item.filePath,
            progress = item.progress,
            fileSize = item.fileSize,
            downloadedAt = item.downloadedAt
        )
    }
}
