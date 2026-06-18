package com.example.data.repository

import com.example.domain.model.Playlist
import com.example.domain.model.Song
import com.example.domain.repository.SyncRepository
import com.google.android.gms.tasks.Task
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.UUID
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class SyncRepositoryImpl : SyncRepository {
    private val firestore: FirebaseFirestore by lazy { FirebaseFirestore.getInstance() }

    override suspend fun uploadPlaylistsAndFavorites(
        userId: String,
        playlists: List<Playlist>,
        favorites: List<Song>
    ): Result<Unit> {
        return try {
            // 1. Upload Playlists
            val userPlaylistsRef = firestore.collection("users").document(userId).collection("playlists")
            
            // Delete old playlists first (to sync properly without duplicates)
            val existingPlaylists = userPlaylistsRef.get().await()
            for (doc in existingPlaylists.documents) {
                userPlaylistsRef.document(doc.id).delete().await()
            }

            for (playlist in playlists) {
                val playlistData = hashMapOf(
                    "name" to playlist.name,
                    "coverUri" to playlist.coverUri,
                    "createdAt" to System.currentTimeMillis(),
                    "songs" to playlist.songs.map { song ->
                        mapOf(
                            "id" to song.id,
                            "title" to song.title,
                            "artist" to song.artist,
                            "album" to song.album,
                            "duration" to song.duration,
                            "albumArtUri" to song.albumArtUri,
                            "youtubeUrl" to song.youtubeUrl
                        )
                    }
                )
                userPlaylistsRef.document(playlist.id.toString()).set(playlistData).await()
            }

            // 2. Upload Favorites
            val userFavRef = firestore.collection("users").document(userId).collection("favorites").document("data")
            val favData = hashMapOf(
                "songs" to favorites.map { song ->
                    mapOf(
                        "id" to song.id,
                        "title" to song.title,
                        "artist" to song.artist,
                        "album" to song.album,
                        "duration" to song.duration,
                        "albumArtUri" to song.albumArtUri,
                        "youtubeUrl" to song.youtubeUrl
                    )
                }
            )
            userFavRef.set(favData).await()

            // Update Sync Profile info
            val profileRef = firestore.collection("users").document(userId).collection("profile").document("data")
            profileRef.set(mapOf("lastSyncAt" to System.currentTimeMillis())).await()

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    @Suppress("UNCHECKED_CAST")
    override suspend fun downloadPlaylistsAndFavorites(userId: String): Result<Pair<List<Playlist>, List<Song>>> {
        return try {
            // 1. Download Playlists
            val userPlaylistsRef = firestore.collection("users").document(userId).collection("playlists")
            val playlistDocs = userPlaylistsRef.get().await()
            
            val playlists = playlistDocs.documents.map { doc ->
                val idStr = doc.id
                val name = doc.getString("name") ?: "Danh sách phát mới"
                val coverUri = doc.getString("coverUri")
                val songsListRaw = doc.get("songs") as? List<Map<String, Any>> ?: emptyList()

                val songs = songsListRaw.map { rawSong ->
                    Song(
                        id = rawSong["id"] as? String ?: ("sync_" + UUID.randomUUID().toString()),
                        title = rawSong["title"] as? String ?: "Chưa xác định",
                        artist = rawSong["artist"] as? String ?: "Chưa xác định",
                        album = rawSong["album"] as? String ?: "Độc lập",
                        duration = (rawSong["duration"] as? Number)?.toLong() ?: 180000L,
                        filePath = "",
                        albumArtUri = rawSong["albumArtUri"] as? String,
                        isFavorite = false,
                        isVideo = false,
                        youtubeUrl = rawSong["youtubeUrl"] as? String
                    )
                }

                Playlist(
                    id = idStr.toLongOrNull() ?: UUID.randomUUID().toString().hashCode().toLong(),
                    name = name,
                    songs = songs,
                    coverUri = coverUri
                )
            }

            // 2. Download Favorites
            val userFavRef = firestore.collection("users").document(userId).collection("favorites").document("data")
            val favDoc = userFavRef.get().await()
            
            val favorites = mutableListOf<Song>()
            if (favDoc.exists()) {
                val songsListRaw = favDoc.get("songs") as? List<Map<String, Any>> ?: emptyList()
                songsListRaw.forEach { rawSong ->
                    favorites.add(
                        Song(
                            id = rawSong["id"] as? String ?: ("fav_sync_" + UUID.randomUUID().toString()),
                            title = rawSong["title"] as? String ?: "Chưa xác định",
                            artist = rawSong["artist"] as? String ?: "Chưa xác định",
                            album = rawSong["album"] as? String ?: "Độc lập",
                            duration = (rawSong["duration"] as? Number)?.toLong() ?: 180000L,
                            filePath = "",
                            albumArtUri = rawSong["albumArtUri"] as? String,
                            isFavorite = true,
                            isVideo = false,
                            youtubeUrl = rawSong["youtubeUrl"] as? String
                        )
                    )
                }
            }

            Result.success(Pair(playlists, favorites))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun <T> Task<T>.await(): T = suspendCancellableCoroutine { continuation ->
        addOnCompleteListener { task ->
            if (task.isSuccessful) {
                continuation.resume(task.result)
            } else {
                continuation.resumeWithException(task.exception ?: RuntimeException("Firestore Task failed"))
            }
        }
    }
}
