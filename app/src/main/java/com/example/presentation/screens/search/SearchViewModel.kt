package com.example.presentation.screens.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.domain.model.Song
import com.example.domain.repository.HistoryRepository
import com.example.domain.usecase.recognize.RecognizeSongUseCase
import com.example.domain.usecase.song.SearchSongUseCase
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

sealed interface SearchUiState {
    object Idle : SearchUiState
    object Searching : SearchUiState
    data class Success(val songs: List<Song>) : SearchUiState
    data class Error(val message: String) : SearchUiState
}

sealed interface RecognizeUiState {
    object Idle : RecognizeUiState
    object Recording : RecognizeUiState
    object Recognizing : RecognizeUiState
    data class Success(val song: Song) : RecognizeUiState
    data class Error(val message: String) : RecognizeUiState
}

class SearchViewModel(
    private val searchSongUseCase: SearchSongUseCase,
    private val recognizeSongUseCase: RecognizeSongUseCase,
    private val historyRepository: HistoryRepository,
    private val songRepository: com.example.domain.repository.SongRepository
) : ViewModel() {

    fun deleteSong(songId: String) {
        viewModelScope.launch {
            songRepository.deleteSong(songId)
            // Re-trigger visual refresh if searching
            val query = _searchQuery.value
            if (query.isNotBlank()) {
                searchSongUseCase(query).collect { results ->
                    _searchUiState.value = SearchUiState.Success(results)
                }
            }
        }
    }

    private val _searchUiState = MutableStateFlow<SearchUiState>(SearchUiState.Idle)
    val searchUiState: StateFlow<SearchUiState> = _searchUiState.asStateFlow()

    private val _recognizeUiState = MutableStateFlow<RecognizeUiState>(RecognizeUiState.Idle)
    val recognizeUiState: StateFlow<RecognizeUiState> = _recognizeUiState.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    init {
        _searchQuery
            .debounce(350)
            .distinctUntilChanged()
            .onEach { query ->
                if (query.isBlank()) {
                    _searchUiState.value = SearchUiState.Idle
                } else {
                    _searchUiState.value = SearchUiState.Searching
                    searchSongUseCase(query).collect { results ->
                        _searchUiState.value = SearchUiState.Success(results)
                    }
                }
            }
            .launchIn(viewModelScope)
    }

    fun onSearchQueryChanged(newQuery: String) {
        _searchQuery.value = newQuery
    }

    fun identifySong(audioBytes: ByteArray) {
        _recognizeUiState.value = RecognizeUiState.Recognizing
        viewModelScope.launch {
            try {
                val song = recognizeSongUseCase(audioBytes)
                if (song != null) {
                    _recognizeUiState.value = RecognizeUiState.Success(song)
                    historyRepository.addToHistory(song)
                } else {
                    _recognizeUiState.value = RecognizeUiState.Error("Không thể nhận diện bài hát này!")
                }
            } catch (e: Exception) {
                _recognizeUiState.value = RecognizeUiState.Error(e.message ?: "Lỗi nhận diện âm thanh")
            }
        }
    }

    fun setRecordingState() {
        _recognizeUiState.value = RecognizeUiState.Recording
    }

    fun resetRecognizeState() {
        _recognizeUiState.value = RecognizeUiState.Idle
    }
}
