package com.example.data.repository

import android.content.Context
import android.provider.Settings
import android.util.Log
import com.example.data.local.dao.PlaylistDao
import com.example.data.local.entity.PlaylistEntity
import com.example.data.local.entity.PlaylistSongCrossRef
import com.example.domain.model.Playlist
import com.example.domain.model.Song
import com.example.domain.repository.PlaylistRepository
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class PlaylistRepositoryImpl(
    private val context: Context,
    private val playlistDao: PlaylistDao,
    private val songRepositoryProvider: () -> com.example.domain.repository.SongRepository
) : PlaylistRepository {

    private val androidId: String by lazy {
        Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID) ?: "default_device"
    }

    private val firestore: FirebaseFirestore? by lazy {
        try {
            FirebaseFirestore.getInstance()
        } catch (e: Exception) {
            Log.e("PlaylistRepositoryImpl", "Firebase/Firestore is not configured. Sync is disabled.", e)
            null
        }
    }

    override fun getPlaylists(): Flow<List<Playlist>> {
        return playlistDao.getAllPlaylists().flatMapLatest { playlistEntities ->
            if (playlistEntities.isEmpty()) {
                flowOf(emptyList())
            } else {
                val flows = playlistEntities.map { entity ->
                    playlistDao.getSongsInPlaylist(entity.id).map { songEntities ->
                        Playlist(
                            id = entity.id,
                            name = entity.name,
                            coverUri = entity.coverUri,
                            songs = songEntities.map { it.toDomain() },
                            createdAt = entity.createdAt
                        )
                    }
                }
                combine(flows) { it.toList() }
            }
        }
    }

    override suspend fun createPlaylist(name: String): Long {
        val id = playlistDao.createPlaylist(PlaylistEntity(name = name))
        syncPlaylistsWithCloud()
        return id
    }

    override suspend fun deletePlaylist(id: Long) {
        try {
            // Get all songs currently in this playlist
            val songsInPlaylist = playlistDao.getSongsInPlaylistOnce(id)
            
            // Get all other playlist IDs
            val allPlaylists = playlistDao.getAllPlaylistsOnce()
            val otherPlaylists = allPlaylists.filter { it.id != id }
            
            val otherPlaylistSongs = mutableSetOf<String>()
            otherPlaylists.forEach { pl ->
                val songs = playlistDao.getSongsInPlaylistOnce(pl.id)
                otherPlaylistSongs.addAll(songs.map { it.id })
            }
            
            val songRepository = songRepositoryProvider()
            // For each song in the playlist being deleted
            for (songEntity in songsInPlaylist) {
                // If it's not favorited AND not in any other playlist
                if (!songEntity.isFavorite && !otherPlaylistSongs.contains(songEntity.id)) {
                    // Delete the song (physical file + DB record)
                    songRepository.deleteSong(songEntity.id)
                }
            }
        } catch (e: Exception) {
            Log.e("PlaylistRepositoryImpl", "Error during cascade delete playlist", e)
        }

        playlistDao.deletePlaylist(id)
        playlistDao.deleteCrossRefsForPlaylist(id)
        syncPlaylistsWithCloud()
    }

    override suspend fun addSongToPlaylist(playlistId: Long, song: Song) {
        playlistDao.insertCrossRef(PlaylistSongCrossRef(playlistId, song.id))
        syncPlaylistsWithCloud()
    }

    override suspend fun removeSongFromPlaylist(playlistId: Long, songId: String) {
        playlistDao.deleteCrossRef(playlistId, songId)
        
        try {
            val allPlaylists = playlistDao.getAllPlaylistsOnce()
            val otherPlaylistSongs = mutableSetOf<String>()
            allPlaylists.forEach { pl ->
                val songs = playlistDao.getSongsInPlaylistOnce(pl.id)
                otherPlaylistSongs.addAll(songs.map { it.id })
            }
            
            val songRepository = songRepositoryProvider()
            val songInDb = songRepository.getAllSongs().first().find { it.id == songId }
            if (songInDb != null) {
                val isLocalMedia = songId.toLongOrNull() != null || songId.startsWith("video_")
                if (!songInDb.isFavorite && !otherPlaylistSongs.contains(songId) && !isLocalMedia) {
                    songRepository.deleteSong(songId)
                }
            }
        } catch (e: Exception) {
            Log.e("PlaylistRepositoryImpl", "Error during cascading cleanup in removeSongFromPlaylist", e)
        }

        syncPlaylistsWithCloud()
    }

    override suspend fun syncPlaylistsWithCloud() {
        val db = firestore ?: return
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val playlists = getPlaylists().first()
                val playlistsMap = playlists.map { playlist ->
                    mapOf(
                        "id" to playlist.id,
                        "name" to playlist.name,
                        "coverUri" to playlist.coverUri,
                        "createdAt" to playlist.createdAt,
                        "songs" to playlist.songs.map { song ->
                            mapOf(
                                "id" to song.id,
                                "title" to song.title,
                                "artist" to song.artist,
                                "album" to song.album,
                                "duration" to song.duration,
                                "filePath" to song.filePath,
                                "albumArtUri" to song.albumArtUri,
                                "isFavorite" to song.isFavorite,
                                "isVideo" to song.isVideo
                            )
                        }
                    )
                }

                val documentData = mapOf(
                    "deviceId" to androidId,
                    "updatedAt" to System.currentTimeMillis(),
                    "playlists" to playlistsMap
                )

                db.collection("users")
                    .document(androidId)
                    .set(documentData)
                    .await()
                Log.d("PlaylistRepository", "Synced playlists with Firestore for device: $androidId")
            } catch (e: Exception) {
                Log.e("PlaylistRepository", "Failed to sync playlists with cloud: ${e.message}")
            }
        }
    }
}
