package com.example.domain.model

enum class SyncStatus {
    AVAILABLE,          // File có trên thiết bị, phát được ngay ✅
    PENDING_DOWNLOAD,   // Có YouTube URL, đang tự động tải về 🔄
    MISSING             // Không có file, không có YouTube URL ⚠️
}

data class SyncResult(
    val available: List<Song>,
    val pendingDownload: List<Song>,
    val missing: List<Song>,
    val cloudPlaylists: List<Playlist> = emptyList(),
    val cloudFavorites: List<Song> = emptyList()
)
