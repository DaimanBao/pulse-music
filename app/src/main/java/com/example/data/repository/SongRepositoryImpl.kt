package com.example.data.repository

import android.content.ContentUris
import android.content.Context
import android.provider.MediaStore
import com.example.data.local.dao.SongDao
import com.example.data.local.entity.SongEntity
import com.example.data.provider.MediaStoreHelper
import com.example.data.remote.audd.AudDClient
import com.example.data.local.datastore.SettingsDataStore
import com.example.domain.model.Song
import com.example.domain.repository.SongRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.map

class SongRepositoryImpl(
    private val context: Context,
    private val songDao: SongDao,
    private val playlistDao: com.example.data.local.dao.PlaylistDao,
    private val downloadDao: com.example.data.local.dao.DownloadDao,
    private val mediaStoreHelper: MediaStoreHelper,
    private val audDClient: AudDClient,
    private val settingsDataStore: SettingsDataStore
) : SongRepository {

    private val _deletedSongIdFlow = MutableSharedFlow<String>(extraBufferCapacity = 1)
    override val deletedSongIdFlow: SharedFlow<String> = _deletedSongIdFlow.asSharedFlow()

    override fun getAllSongs(): Flow<List<Song>> {
        return songDao.getAllSongs().map { list ->
            list.map { it.toDomain() }
        }
    }

    override fun searchSongs(query: String): Flow<List<Song>> {
        return songDao.searchSongs(query).map { list ->
            list.map { it.toDomain() }
        }
    }

    override suspend fun toggleFavorite(songId: String) {
        songDao.toggleFavorite(songId)
    }

    override suspend fun scanMediaStore() {
        // 1. Scan the app's own private directory "PulseMusic-Music"
        val folderName = "PulseMusic-Music"
        val externalFilesDir = context.getExternalFilesDir(null) ?: context.filesDir
        val appMusicDir = java.io.File(externalFilesDir, folderName)
        if (!appMusicDir.exists()) {
            appMusicDir.mkdirs()
        }

        val appPrivateSongs = mutableListOf<Song>()
        val files = appMusicDir.listFiles()
        if (files != null) {
            for (file in files) {
                if (file.isFile && (file.name.endsWith(".mp3", ignoreCase = true) || 
                                    file.name.endsWith(".m4a", ignoreCase = true) || 
                                    file.name.endsWith(".wav", ignoreCase = true))) {
                    val filename = file.name
                    val idPart = try {
                        val lastUnderscore = filename.lastIndexOf('_')
                        val lastDot = filename.lastIndexOf('.')
                        if (lastUnderscore in 0 until lastDot) {
                            filename.substring(lastUnderscore + 1, lastDot)
                        } else {
                            null
                        }
                    } catch (e: Exception) {
                        null
                    }
                    val extractedId = if (!idPart.isNullOrEmpty()) {
                        "jamendo_$idPart"
                    } else {
                        "app_private_" + filename.hashCode().toString()
                    }

                    var title = filename.substringBeforeLast(".")
                    var artist = "Pulse Music"
                    var album = "Pulse Downloads"
                    var duration = 180000L

                    try {
                        val retriever = android.media.MediaMetadataRetriever()
                        retriever.setDataSource(file.absolutePath)
                        title = retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_TITLE) ?: filename.substringBeforeLast(".")
                        artist = retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_ARTIST) ?: "Pulse Music"
                        album = retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_ALBUM) ?: "Pulse Downloads"
                        val durStr = retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)
                        if (durStr != null) {
                            duration = durStr.toLongOrNull() ?: 180000L
                        }
                        retriever.release()
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }

                    appPrivateSongs.add(
                        Song(
                            id = extractedId,
                            title = title,
                            artist = artist,
                            album = album,
                            duration = duration,
                            filePath = file.absolutePath,
                            albumArtUri = null,
                            isFavorite = false,
                            isVideo = false,
                            syncStatus = com.example.domain.model.SyncStatus.AVAILABLE
                        )
                    )
                }
            }
        }

        // 2. Safely sync DB records of our private songs
        val currentDbSongs = songDao.getAllSongsOnce()
        val existingPrivatePaths = currentDbSongs.map { it.filePath }.filter { it.isNotEmpty() }.toSet()

        for (song in appPrivateSongs) {
            val existingSong = songDao.getSongById(song.id)
            if (existingSong == null) {
                if (!existingPrivatePaths.contains(song.filePath)) {
                    songDao.insertSong(SongEntity.fromDomain(song))
                }
            } else if (existingSong.filePath.isEmpty()) {
                val updatedSong = existingSong.toDomain().copy(
                    filePath = song.filePath,
                    syncStatus = com.example.domain.model.SyncStatus.AVAILABLE
                )
                songDao.insertSong(SongEntity.fromDomain(updatedSong))
            }
        }

        // 3. Get current local songs from MediaStore
        val localSongs = mediaStoreHelper.queryLocalSongs()
        val localSongIds = localSongs.map { it.id }.toSet()

        // 4. Safely align DB songs with actual storage
        val dbSongs = songDao.getAllSongsOnce()
        for (song in dbSongs) {
            val isLocalMedia = song.id.toLongOrNull() != null || song.id.startsWith("video_")
            if (isLocalMedia) {
                // If it is a local MediaStore song, delete it only if it's missing from current MediaStore scan
                if (!localSongIds.contains(song.id)) {
                    songDao.deleteSong(song.id)
                }
            } else {
                // For custom content (Jamendo / cloud-synced tracks):
                // NEVER delete them from the DB on scan as they are vital for user playlists and metadata.
                // If they have an active local path that can no longer be retrieved (e.g. deleted or Scoped Storage),
                // reset progress/filePath so they can be re-downloaded or streamed online.
                val songDomain = song.toDomain()
                if (songDomain.filePath.isNotEmpty() && songDomain.filePath.startsWith("/")) {
                    val file = java.io.File(songDomain.filePath)
                    if (!file.exists()) {
                        val updatedSyncStatus = if (!songDomain.youtubeUrl.isNullOrEmpty()) {
                            com.example.domain.model.SyncStatus.PENDING_DOWNLOAD
                        } else {
                            com.example.domain.model.SyncStatus.MISSING
                        }
                        val updatedSong = songDomain.copy(
                            filePath = "",
                            syncStatus = updatedSyncStatus
                        )
                        songDao.insertSong(SongEntity.fromDomain(updatedSong))
                    }
                }
            }
        }

        // 5. Add local songs from MediaStore if they aren't already in the database
        val latestDbSongs = songDao.getAllSongsOnce()
        val existingPaths = latestDbSongs.map { it.filePath }.filter { it.isNotEmpty() }.toSet()

        for (song in localSongs) {
            if (!existingPaths.contains(song.filePath)) {
                if (song.filePath.contains("PulseMusic_") || song.title.startsWith("PulseMusic_")) {
                    continue
                }
                songDao.insertSong(SongEntity.fromDomain(song))
            }
        }
    }

    override suspend fun recognizeFromAudio(audioData: ByteArray): Song? {
        return audDClient.identify(audioData)
    }

    override suspend fun insertSong(song: Song) {
        songDao.insertSong(SongEntity.fromDomain(song))
    }

    override suspend fun deleteSong(songId: String) {
        try {
            val songEntity = songDao.getSongById(songId)
            if (songEntity != null) {
                if (songEntity.filePath.startsWith("content://")) {
                    try {
                        val contentUri = android.net.Uri.parse(songEntity.filePath)
                        context.contentResolver.delete(contentUri, null, null)
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                } else {
                    // Delete from MediaStore by file path if possible
                    val uri = if (songEntity.isVideo) {
                        MediaStore.Video.Media.EXTERNAL_CONTENT_URI
                    } else {
                        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
                    }
                    try {
                        val selection = "${MediaStore.MediaColumns.DATA} = ?"
                        val selectionArgs = arrayOf(songEntity.filePath)
                        context.contentResolver.delete(uri, selection, selectionArgs)
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }

                    // Delete physical file (fallback delete)
                    val file = java.io.File(songEntity.filePath)
                    if (file.exists()) {
                        file.delete()
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        // Finally remove from local database
        songDao.deleteHistoryForSong(songId)
        settingsDataStore.clearLastPlayedIfMatches(songId)
        songDao.deleteSong(songId)
        playlistDao.deleteCrossRefsForSong(songId)
        val jamendoId = songId.substringAfter("jamendo_")
        downloadDao.deleteDownload(jamendoId)
        downloadDao.deleteDownload(songId)
        _deletedSongIdFlow.emit(songId)
    }
}
