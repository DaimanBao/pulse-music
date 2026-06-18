package com.example.data.repository

import com.example.data.local.dao.DownloadDao
import com.example.data.local.dao.SongDao
import com.example.data.local.dao.PlaylistDao
import com.example.data.local.entity.DownloadEntity
import com.example.data.local.entity.SongEntity
import com.example.data.downloader.JamendoTrackFetcher
import com.example.data.downloader.MusicDownloadManager
import com.example.domain.model.DownloadItem
import com.example.domain.model.Song
import com.example.domain.repository.DownloadRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.*

class DownloadRepositoryImpl(
    private val context: android.content.Context,
    private val downloadDao: DownloadDao,
    private val songDao: SongDao,
    private val playlistDao: PlaylistDao,
    private val jamendoTrackFetcher: JamendoTrackFetcher,
    private val musicDownloadManager: MusicDownloadManager,
    private val externalScope: CoroutineScope
) : DownloadRepository {

    override suspend fun searchTracks(query: String): List<DownloadItem> {
        return jamendoTrackFetcher.searchTracks(query)
    }

    override fun getDownloadHistory(): Flow<List<DownloadItem>> {
        return downloadDao.getAllDownloads().map { list ->
            list.map { it.toDomain() }
        }
    }

    override suspend fun startDownload(item: DownloadItem): Flow<Int> {
        val flowState = MutableStateFlow(0)

        externalScope.launch {
            try {
                var finalItem = item
                var streamUrl = if (item.youtubeUrl.isNotEmpty()) jamendoTrackFetcher.resolveDownloadUrl(item) else null

                if (streamUrl == null) {
                    val searchResults = jamendoTrackFetcher.searchTracks("${item.title} ${item.artist}", limit = 1)
                    if (searchResults.isNotEmpty()) {
                        val foundItem = searchResults.first()
                        finalItem = item.copy(id = foundItem.id, youtubeUrl = foundItem.youtubeUrl)
                        streamUrl = jamendoTrackFetcher.resolveDownloadUrl(finalItem)
                    }
                }

                if (streamUrl == null) {
                    val searchResults = jamendoTrackFetcher.searchTracks(item.title, limit = 1)
                    if (searchResults.isNotEmpty()) {
                        val foundItem = searchResults.first()
                        finalItem = item.copy(id = foundItem.id, youtubeUrl = foundItem.youtubeUrl)
                        streamUrl = jamendoTrackFetcher.resolveDownloadUrl(finalItem)
                    }
                }

                val resolvedUrl = streamUrl ?: throw IllegalStateException("Không thể lấy đường dẫn tải từ Jamendo!")

                val downloadEntity = DownloadEntity.fromDomain(finalItem.copy(status = "DOWNLOADING"))
                downloadDao.insertDownload(downloadEntity)

                val downloadId = musicDownloadManager.startDownload(finalItem, resolvedUrl)

                musicDownloadManager.getDownloadProgress(downloadId).collect { progress ->
                    flowState.value = progress
                    if (progress == 100) {
                        val filePath = musicDownloadManager.getDownloadedFilePath(downloadId) ?: ""
                        updateDownloadStatus(finalItem.id, "DONE", 100, filePath)

                        val originalSong = songDao.getSongById("jamendo_" + item.id)
                        val existingSong = songDao.getSongById("jamendo_" + finalItem.id)
                        val isFav = (originalSong?.isFavorite == true) || (existingSong?.isFavorite == true)

                        if (finalItem.id != item.id) {
                            // Cập nhật tất cả các danh sách phát đang tham chiếu tới ID bài hát cũ
                            playlistDao.updateSongIdInPlaylists("jamendo_" + item.id, "jamendo_" + finalItem.id)
                            // Xóa bài hát placeholder cũ (tránh trùng)
                            songDao.deleteSong("jamendo_" + item.id)
                        }

                        val insertJob = {
                            val newSong = Song(
                                id = "jamendo_" + finalItem.id,
                                title = finalItem.title,
                                artist = finalItem.artist,
                                album = "Pulse Downloads",
                                duration = 180000L,
                                filePath = filePath,
                                albumArtUri = finalItem.thumbnail,
                                isFavorite = isFav,
                                isVideo = false,
                                youtubeUrl = finalItem.youtubeUrl,
                                syncStatus = com.example.domain.model.SyncStatus.AVAILABLE
                            )
                            externalScope.launch {
                                songDao.insertSong(SongEntity.fromDomain(newSong))
                            }
                        }
                        insertJob()

                    } else if (progress == -1) {
                        updateDownloadStatus(finalItem.id, "FAILED", 0)
                    } else {
                        updateDownloadStatus(finalItem.id, "DOWNLOADING", progress)
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
                flowState.value = -1
                updateDownloadStatus(item.id, "FAILED", 0)
            }
        }

        return flowState
    }

    override suspend fun cancelDownload(id: String) {
        downloadDao.deleteDownload(id)
    }

    override suspend fun updateDownloadStatus(id: String, status: String, progress: Int, filePath: String?) {
        downloadDao.updateDownloadStatus(id, status, progress, filePath)
    }
}
