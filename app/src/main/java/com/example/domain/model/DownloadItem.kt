package com.example.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class DownloadItem(
    val id: String,
    val youtubeUrl: String,
    val title: String,
    val artist: String,
    val thumbnail: String? = null,
    val fileType: String, // "MP3" or "MP4"
    val status: String, // "PENDING", "DOWNLOADING", "DONE", "FAILED"
    val filePath: String? = null,
    val progress: Int = 0,
    val fileSize: Long = 0,
    val downloadedAt: Long = System.currentTimeMillis()
)
