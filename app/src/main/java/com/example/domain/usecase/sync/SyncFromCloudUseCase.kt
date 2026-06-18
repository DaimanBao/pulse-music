package com.example.domain.usecase.sync

import android.util.Log
import com.example.domain.model.DownloadItem
import com.example.domain.model.Playlist
import com.example.domain.model.Song
import com.example.domain.model.SyncResult
import com.example.domain.repository.AuthRepository
import com.example.domain.repository.DownloadRepository
import com.example.domain.repository.PlaylistRepository
import com.example.domain.repository.SongRepository
import com.example.domain.repository.SyncRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class SyncFromCloudUseCase(
    private val authRepository: AuthRepository,
    private val syncRepository: SyncRepository,
    private val songRepository: SongRepository,
    private val playlistRepository: PlaylistRepository,
    private val downloadRepository: DownloadRepository
) {
    suspend operator fun invoke() = flow {
        val user = authRepository.getCurrentUser()
        if (user == null) {
            emit(Result.failure<SyncResult>(IllegalStateException("Vui lòng đăng nhập để đồng bộ!")))
            return@flow
        }

        val cloudDataResult = syncRepository.downloadPlaylistsAndFavorites(user.uid)
        if (cloudDataResult.isFailure) {
            emit(Result.failure(cloudDataResult.exceptionOrNull() ?: Exception("Lỗi tải thông tin từ Cloud")))
            return@flow
        }

        val (cloudPlaylists, cloudFavorites) = cloudDataResult.getOrThrow()

        // Lấy danh sách local songs để check
        val localSongs = songRepository.getAllSongs().first()

        val availableSongs = mutableListOf<Song>()
        val pendingDownloadSongs = mutableListOf<Song>()
        val missingSongs = mutableListOf<Song>()

        // Gộp tất cả các bài từ playlist và favorites để kiểm tra sự tồn tại
        val allCloudSongs = (cloudPlaylists.flatMap { it.songs } + cloudFavorites).distinctBy { "${it.title}_${it.artist}" }

        allCloudSongs.forEach { cloudSong ->
            // Check trùng theo title + artist
            val localMatch = localSongs.find { 
                it.title.equals(cloudSong.title, ignoreCase = true) && 
                it.artist.equals(cloudSong.artist, ignoreCase = true) 
            }

            val isPhysicallyPresent = if (localMatch == null) {
                false
            } else if (localMatch.filePath.isEmpty()) {
                false
            } else if (localMatch.filePath.startsWith("http") || localMatch.filePath.startsWith("content://")) {
                true
            } else {
                java.io.File(localMatch.filePath).exists()
            }

            if (isPhysicallyPresent) {
                availableSongs.add(cloudSong)
            } else if (cloudSong.id.startsWith("jamendo_")) {
                pendingDownloadSongs.add(cloudSong)
            } else {
                missingSongs.add(cloudSong)
            }
        }

        emit(Result.success(SyncResult(availableSongs, pendingDownloadSongs, missingSongs, cloudPlaylists, cloudFavorites)))
    }

    private fun extractVideoId(url: String): String? {
        return when {
            url.contains("v=") -> {
                url.substringAfter("v=").substringBefore("&")
            }
            url.contains("youtu.be/") -> {
                url.substringAfter("youtu.be/").substringBefore("?")
            }
            else -> {
                if (url.length in 10..12) url else null
            }
        }
    }
}
