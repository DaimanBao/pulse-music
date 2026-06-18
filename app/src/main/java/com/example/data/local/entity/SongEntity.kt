package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.domain.model.Song
import com.example.domain.model.SyncStatus

@Entity(tableName = "songs")
data class SongEntity(
    @PrimaryKey val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val duration: Long,
    val filePath: String,
    val albumArtUri: String? = null,
    val isFavorite: Boolean = false,
    val isVideo: Boolean = false,
    val addedAt: Long = System.currentTimeMillis(),
    val youtubeUrl: String? = null,
    val syncStatus: String = "AVAILABLE"
) {
    fun toDomain(): Song = Song(
        id = id,
        title = title,
        artist = artist,
        album = album,
        duration = duration,
        filePath = filePath,
        albumArtUri = albumArtUri,
        isFavorite = isFavorite,
        isVideo = isVideo,
        youtubeUrl = youtubeUrl,
        syncStatus = try { SyncStatus.valueOf(syncStatus) } catch (e: Exception) { SyncStatus.AVAILABLE }
    )

    companion object {
        fun fromDomain(song: Song): SongEntity = SongEntity(
            id = song.id,
            title = song.title,
            artist = song.artist,
            album = song.album,
            duration = song.duration,
            filePath = song.filePath,
            albumArtUri = song.albumArtUri,
            isFavorite = song.isFavorite,
            isVideo = song.isVideo,
            youtubeUrl = song.youtubeUrl,
            syncStatus = song.syncStatus.name
        )
    }
}
