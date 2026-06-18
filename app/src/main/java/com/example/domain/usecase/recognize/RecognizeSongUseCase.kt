package com.example.domain.usecase.recognize

import com.example.domain.model.Song
import com.example.domain.repository.SongRepository

class RecognizeSongUseCase(private val songRepository: SongRepository) {
    suspend operator fun invoke(audioData: ByteArray): Song? {
        if (audioData.isEmpty()) return null
        return songRepository.recognizeFromAudio(audioData)
    }
}
