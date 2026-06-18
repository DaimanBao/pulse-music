package com.example.presentation.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.domain.model.History
import com.example.domain.model.Song
import com.example.domain.repository.HistoryRepository
import com.example.domain.usecase.song.GetAllSongsUseCase
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class HomeViewModel(
    private val getAllSongsUseCase: GetAllSongsUseCase,
    private val historyRepository: HistoryRepository,
    private val songRepository: com.example.domain.repository.SongRepository
) : ViewModel() {

    fun deleteSong(songId: String) {
        viewModelScope.launch {
            songRepository.deleteSong(songId)
        }
    }

    private val _recentSongs = MutableStateFlow<List<Song>>(emptyList())
    val recentSongs: StateFlow<List<Song>> = _recentSongs.asStateFlow()

    private val _lastPlayed = MutableStateFlow<History?>(null)
    val lastPlayed: StateFlow<History?> = _lastPlayed.asStateFlow()

    val localSongs: StateFlow<List<Song>> = getAllSongsUseCase()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    init {
        loadHistory()
    }

    fun loadHistory() {
        viewModelScope.launch {
            historyRepository.getHistory().collect { historyList ->
                _recentSongs.value = historyList.map { it.song }.distinctBy { it.id }.take(6)
            }
        }
        viewModelScope.launch {
            _lastPlayed.value = historyRepository.getLastPlayed()
        }
    }
}
