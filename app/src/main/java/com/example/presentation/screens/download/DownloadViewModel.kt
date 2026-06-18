package com.example.presentation.screens.download

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.domain.model.DownloadItem
import com.example.domain.repository.DownloadRepository
import com.example.domain.usecase.download.DownloadTrackUseCase
import com.example.domain.usecase.download.SearchJamendoTracksUseCase
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

sealed interface DownloadUiState {
    object Idle : DownloadUiState
    object Searching : DownloadUiState
    data class Results(val items: List<DownloadItem>) : DownloadUiState
    data class Downloading(val item: DownloadItem, val progress: Int) : DownloadUiState
    data class Done(val item: DownloadItem) : DownloadUiState
    data class Error(val message: String) : DownloadUiState
}

class DownloadViewModel(
    private val searchJamendoTracksUseCase: SearchJamendoTracksUseCase,
    private val downloadTrackUseCase: DownloadTrackUseCase,
    private val downloadRepository: DownloadRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<DownloadUiState>(DownloadUiState.Idle)
    val uiState: StateFlow<DownloadUiState> = _uiState.asStateFlow()

    val downloadHistory: StateFlow<List<DownloadItem>> = downloadRepository.getDownloadHistory()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun searchTracks(query: String) {
        val trimmed = query.trim()
        if (trimmed.isBlank()) {
            _uiState.value = DownloadUiState.Error("Vui lòng nhập tên bài hát hoặc nghệ sĩ")
            return
        }
        _uiState.value = DownloadUiState.Searching
        viewModelScope.launch {
            try {
                val items = searchJamendoTracksUseCase(trimmed)
                if (items.isNotEmpty()) {
                    _uiState.value = DownloadUiState.Results(items)
                } else {
                    _uiState.value = DownloadUiState.Error("Không tìm thấy bài hát nào")
                }
            } catch (e: Exception) {
                _uiState.value = DownloadUiState.Error(e.message ?: "Lỗi tìm kiếm trên Jamendo")
            }
        }
    }

    fun startDownload(item: DownloadItem) {
        _uiState.value = DownloadUiState.Downloading(item, 0)
        viewModelScope.launch {
            try {
                downloadTrackUseCase(item).collect { progress ->
                    if (progress == 100) {
                        _uiState.value = DownloadUiState.Done(item)
                    } else if (progress == -1) {
                        _uiState.value = DownloadUiState.Error("Tải tập tin thất bại!")
                    } else {
                        _uiState.value = DownloadUiState.Downloading(item, progress)
                    }
                }
            } catch (e: Exception) {
                _uiState.value = DownloadUiState.Error(e.message ?: "Lỗi tải tập tin")
            }
        }
    }

    fun resetState() {
        _uiState.value = DownloadUiState.Idle
    }
}
