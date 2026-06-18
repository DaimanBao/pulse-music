package com.example.data.local.dao

import androidx.room.*
import com.example.data.local.entity.PlaylistEntity
import com.example.data.local.entity.PlaylistSongCrossRef
import com.example.data.local.entity.SongEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PlaylistDao {
    @Query("SELECT * FROM playlists ORDER BY createdAt DESC")
    fun getAllPlaylists(): Flow<List<PlaylistEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun createPlaylist(playlist: PlaylistEntity): Long

    @Query("DELETE FROM playlists WHERE id = :playlistId")
    suspend fun deletePlaylist(playlistId: Long)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCrossRef(crossRef: PlaylistSongCrossRef)

    @Query("DELETE FROM playlist_song_cross_ref WHERE playlistId = :playlistId AND songId = :songId")
    suspend fun deleteCrossRef(playlistId: Long, songId: String)

    @Query("UPDATE playlist_song_cross_ref SET songId = :newSongId WHERE songId = :oldSongId")
    suspend fun updateSongIdInPlaylists(oldSongId: String, newSongId: String)

    @Query("""
        SELECT s.* FROM songs s 
        INNER JOIN playlist_song_cross_ref r ON s.id = r.songId 
        WHERE r.playlistId = :playlistId
    """)
    fun getSongsInPlaylist(playlistId: Long): Flow<List<SongEntity>>

    @Query("SELECT * FROM playlists")
    suspend fun getAllPlaylistsOnce(): List<PlaylistEntity>

    @Query("""
        SELECT s.* FROM songs s 
        INNER JOIN playlist_song_cross_ref r ON s.id = r.songId 
        WHERE r.playlistId = :playlistId
    """)
    suspend fun getSongsInPlaylistOnce(playlistId: Long): List<SongEntity>

    @Query("DELETE FROM playlist_song_cross_ref WHERE playlistId = :playlistId")
    suspend fun deleteCrossRefsForPlaylist(playlistId: Long)

    @Query("DELETE FROM playlist_song_cross_ref WHERE songId = :songId")
    suspend fun deleteCrossRefsForSong(songId: String)
}
