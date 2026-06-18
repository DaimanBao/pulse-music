package com.example.domain.usecase.song

import com.example.domain.model.Song
import com.example.domain.repository.SongRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.launch

class GetAllSongsUseCase(private val songRepository: SongRepository) {
    operator fun invoke(): Flow<List<Song>> {
        return songRepository.getAllSongs()
            .map { list ->
                list.filter { song ->
                    if (song.filePath.isEmpty()) {
                        false
                    } else if (song.filePath.startsWith("http") || song.filePath.startsWith("content://")) {
                        true
                    } else {
                        val file = java.io.File(song.filePath)
                        val exists = file.exists()
                        if (!exists) {
                            // Asynchronously clean up database details
                            kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                                try {
                                    val updated = song.copy(filePath = "", syncStatus = com.example.domain.model.SyncStatus.PENDING_DOWNLOAD)
                                    songRepository.insertSong(updated)
                                } catch (e: Exception) {
                                    e.printStackTrace()
                                }
                            }
                        }
                        exists
                    }
                }
            }
            .onStart {
                try {
                    songRepository.scanMediaStore()
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
    }
}
