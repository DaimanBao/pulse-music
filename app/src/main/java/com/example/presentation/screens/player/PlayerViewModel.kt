package com.example.presentation.screens.player

import android.content.ComponentName
import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.domain.model.Song
import com.example.domain.repository.HistoryRepository
import com.example.domain.repository.EqualizerRepository
import com.example.service.MusicService
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

// PlayerViewModel quản lý trạng thái phát nhạc, điều khiển luồng phát của MediaController
// và đồng bộ trạng thái giữa MusicService, cơ sở dữ liệu bài hát và lịch sử phát.
class PlayerViewModel(
    private val historyRepository: HistoryRepository,
    private val equalizerRepository: EqualizerRepository,
    private val songRepository: com.example.domain.repository.SongRepository
) : ViewModel() {

    private var mediaControllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null

    private val _currentSong = MutableStateFlow<Song?>(null)
    
    // Luồng dữ liệu lưu giữ bài hát hiện tại đang phát, đồng bộ động với database để lấy trạng thái Like mới nhất
    val currentSong: StateFlow<Song?> = combine(_currentSong, songRepository.getAllSongs()) { current, dbSongs ->
        if (current == null) null
        else {
            dbSongs.find { it.id == current.id } ?: current
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null
    )

    // Trạng thái cấu hình bộ cân bằng âm thanh (Equalizer) lấy từ thư viện lưu trữ cục bộ
    val equalizerSettings: StateFlow<com.example.domain.model.EqualizerSettings> = equalizerRepository.getSettings()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = com.example.domain.model.EqualizerSettings()
        )

    /**
     * Bật hoặc tắt bộ cân bằng âm thanh.
     * Thực hiện:
     * 1. Lấy cấu hình Equalizer hiện tại.
     * 2. Đảo ngược trạng thái kích hoạt (isEnabled).
     * 3. Lưu cấu hình mới vào cơ sở dữ liệu và áp dụng trực tiếp lên hiệu ứng âm thanh đang chạy.
     */
    fun toggleEqualizer() {
        viewModelScope.launch {
            val current = equalizerSettings.value
            val updated = current.copy(isEnabled = !current.isEnabled)
            equalizerRepository.saveSettings(updated)
            equalizerRepository.applySettings(updated)
        }
    }

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _isMiniPlayerDismissed = MutableStateFlow(false)
    val isMiniPlayerDismissed: StateFlow<Boolean> = _isMiniPlayerDismissed.asStateFlow()

    /**
     * Cho phép ẩn thanh phát nhạc thu nhỏ (Mini Player) khi người dùng chủ động vuốt hoặc đóng.
     */
    fun dismissMiniPlayer() {
        _isMiniPlayerDismissed.value = true
    }

    private val _playInitiatedFlow = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val playInitiatedFlow: SharedFlow<Unit> = _playInitiatedFlow.asSharedFlow()

    private val _currentPosition = MutableStateFlow(0L)
    val currentPosition: StateFlow<Long> = _currentPosition.asStateFlow()

    private val _duration = MutableStateFlow(0L)
    val duration: StateFlow<Long> = _duration.asStateFlow()

    private var progressJob: Job? = null
    private var currentPlaylistSongs = emptyList<Song>()

    init {
        viewModelScope.launch {
            // Lắng nghe tín hiệu khi có bài hát bị xóa khỏi bộ nhớ thiết bị hoặc cơ sở dữ liệu.
            // Nếu bài hát đang phát trùng với bài bị xóa, ta dừng phát và xóa khỏi danh sách hiện tại.
            songRepository.deletedSongIdFlow.collect { deletedId ->
                Log.d("PlayerViewModel", "Collect deletedSongIdFlow inside PlayerViewModel init: $deletedId")
                currentPlaylistSongs = currentPlaylistSongs.filter { it.id != deletedId }
                val isCurrentPlaying = _currentSong.value?.id == deletedId || mediaController?.currentMediaItem?.mediaId == deletedId
                if (isCurrentPlaying) {
                    try {
                        mediaController?.let { controller ->
                            if (controller.isPlaying) {
                                controller.stop()
                            }
                            controller.clearMediaItems()
                        }
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                    _currentSong.value = null
                }
            }
        }
    }

    /**
     * Khởi tạo đối tượng MediaController để liên kết ứng dụng với MusicService chạy ngầm.
     */
    fun initController(context: Context) {
        if (mediaController != null) return
        val sessionToken = SessionToken(context, ComponentName(context, MusicService::class.java))
        mediaControllerFuture = MediaController.Builder(context, sessionToken).buildAsync()
        mediaControllerFuture?.addListener({
            try {
                val controller = mediaControllerFuture?.get()
                mediaController = controller
                setupControllerListener(controller)
                Log.d("PlayerViewModel", "MediaController initialized successfully")
            } catch (e: Exception) {
                Log.e("PlayerViewModel", "Error attaching MediaService", e)
            }
        }, MoreExecutors.directExecutor())
    }

    /**
     * Thiết lập các sự kiện lắng nghe (listeners) từ MediaController.
     * Quy trình cụ thể:
     * 1. Cập nhật các trạng thái phát nhạc ban đầu (đang phát, tổng thời lượng, vị trí hiện tại).
     * 2. Lắng nghe thay đổi trạng thái phát (onIsPlayingChanged) để kích hoạt/ngừng bộ đếm thời gian.
     * 3. Lắng nghe sự kiện chuyển bài (onMediaItemTransition) để cập nhật thông tin bài hát mới và tự động ghi vào lịch sử phát.
     * 4. Lắng nghe trạng thái phát sẵn sàng để đồng bộ chính xác tổng thời lượng bài hát.
     */
    private fun setupControllerListener(controller: MediaController?) {
        controller ?: return
        _isPlaying.value = controller.isPlaying
        _duration.value = controller.duration.coerceAtLeast(0)
        _currentPosition.value = controller.currentPosition.coerceAtLeast(0)
        updateCurrentSongFromMediaItem(controller.currentMediaItem)

        controller.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _isPlaying.value = isPlaying
                if (isPlaying) {
                    startProgressTracker()
                } else {
                    stopProgressTracker()
                }
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                updateCurrentSongFromMediaItem(mediaItem)
                _duration.value = controller.duration.coerceAtLeast(0)
                _currentPosition.value = controller.currentPosition.coerceAtLeast(0)
                
                _currentSong.value?.let { song ->
                    viewModelScope.launch {
                        historyRepository.addToHistory(song)
                    }
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    _duration.value = controller.duration.coerceAtLeast(0)
                }
            }
        })

        if (controller.isPlaying) {
            startProgressTracker()
        }
    }

    /**
     * Chuyển đổi đối tượng MediaItem của hệ thống thành thực thể Song của ứng dụng.
     * Giúp đồng bộ hóa dữ liệu hiển thị trên giao diện người dùng chính xác.
     */
    private fun updateCurrentSongFromMediaItem(mediaItem: MediaItem?) {
        if (mediaItem == null) {
            _currentSong.value = null
            return
        }
        val id = mediaItem.mediaId
        val foundSong = currentPlaylistSongs.find { it.id == id }
        if (foundSong != null) {
            _currentSong.value = foundSong
        } else {
            val meta = mediaItem.mediaMetadata
            _currentSong.value = Song(
                id = id,
                title = meta.title?.toString() ?: "Không tên",
                artist = meta.artist?.toString() ?: "Nghệ sĩ ẩn danh",
                album = meta.albumTitle?.toString() ?: "Độc lập",
                duration = mediaController?.duration ?: 180000L,
                filePath = mediaItem.requestMetadata.mediaUri?.path ?: "",
                albumArtUri = meta.artworkUri?.toString()
            )
        }
    }

    /**
     * Thực hiện phát một danh sách bài hát bắt đầu tại một bài chỉ định.
     * Quy trình xử lý chi tiết:
     * 1. Đặt lại trạng thái ẩn Mini Player thành false để hiển thị trình phát nhạc thu nhỏ.
     * 2. Phát một luồng sự kiện báo hiệu trình phát nhạc chính vừa được kích hoạt để UI điều hướng nếu cần.
     * 3. Lọc bỏ các bài hát ngoại tuyến nhưng bị mất file vật lý trên thiết bị. Đối với các bài bị mất file,
     *    ta tự động cập nhật lại trạng thái trong database thành PENDING_DOWNLOAD (đang chờ tải lại).
     * 4. Dừng trình chơi hiện tại và xóa sạch danh sách MediaItem cũ trong MediaController.
     * 5. Điều chỉnh vị trí bắt đầu phát (startIndex) nếu danh sách bị thu hẹp sau khi lọc file lỗi.
     * 6. Thiết lập danh sách MediaItem mới tương ứng với đường dẫn file cục bộ hoặc link trực tuyến.
     * 7. Chuẩn bị (prepare) và bắt đầu phát nhạc (play).
     */
    fun playSongs(songs: List<Song>, startIndex: Int) {
        _isMiniPlayerDismissed.value = false
        _playInitiatedFlow.tryEmit(Unit)
        val controller = mediaController ?: return
        
        // Lọc bỏ những bài hát ngoại tuyến nhưng file vật lý đã bị xóa khỏi thiết bị
        val validSongs = songs.filter { song ->
            if (song.filePath.isNotEmpty() && !song.filePath.startsWith("http") && !song.filePath.startsWith("content://")) {
                val exists = java.io.File(song.filePath).exists()
                if (!exists) {
                    // Cập nhật lại cơ sở dữ liệu báo bài hát bị thiếu file vật lý
                    viewModelScope.launch(Dispatchers.IO) {
                        try {
                            val updated = song.copy(filePath = "", syncStatus = com.example.domain.model.SyncStatus.PENDING_DOWNLOAD)
                            songRepository.insertSong(updated)
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }
                    }
                }
                exists
            } else {
                true
            }
        }
        
        currentPlaylistSongs = validSongs
        controller.stop()
        controller.clearMediaItems()

        if (validSongs.isEmpty()) {
            return
        }

        // Đảm bảo chỉ mục bắt đầu nằm trong khoảng hợp lệ của danh sách sau lọc
        val targetIndex = if (startIndex in validSongs.indices) {
            startIndex
        } else {
            0
        }

        val mediaItems = validSongs.map { song ->
            val playPath = if (song.filePath.isEmpty() && !song.youtubeUrl.isNullOrEmpty()) {
                song.youtubeUrl
            } else {
                song.filePath
            }
            val uriString = if (playPath.startsWith("http://") || 
                playPath.startsWith("https://") || 
                playPath.startsWith("content://") || 
                playPath.startsWith("file://")
            ) {
                playPath
            } else {
                android.net.Uri.fromFile(java.io.File(playPath)).toString()
            }
            MediaItem.Builder()
                .setMediaId(song.id)
                .setUri(uriString)
                .build()
        }

        controller.setMediaItems(mediaItems, targetIndex, 0L)
        controller.prepare()
        controller.play()
    }

    /**
     * Tạm dừng phát nhạc hoặc tiếp tục phát tùy theo trạng thái phát hiện thời.
     */
    fun togglePlayPause() {
        val controller = mediaController ?: return
        if (controller.isPlaying) {
            controller.pause()
        } else {
            controller.play()
        }
    }

    /**
     * Tua qua bài hát tiếp theo trong danh sách phát.
     */
    fun next() {
        mediaController?.seekToNextMediaItem()
    }

    /**
     * Quay lại phát bài hát trước đó trong danh sách phát.
     */
    fun previous() {
        mediaController?.seekToPreviousMediaItem()
    }

    /**
     * Tua nhanh bài hát hiện tại tới một mốc thời gian cụ thể tính bằng giây/mili giây.
     */
    fun seekTo(position: Long) {
        mediaController?.seekTo(position)
        _currentPosition.value = position
    }

    /**
     * Đảo nhanh trạng thái yêu thích (Favorite) cục bộ ngay trực tiếp trên UI để tối ưu hóa tốc độ phản hồi.
     */
    fun toggleFavoriteLocally() {
        val current = _currentSong.value ?: return
        val updatedSong = current.copy(isFavorite = !current.isFavorite)
        _currentSong.value = updatedSong
        currentPlaylistSongs = currentPlaylistSongs.map {
            if (it.id == current.id) updatedSong else it
        }
    }

    /**
     * Khởi chạy trình theo dõi ngầm (Coroutine Tracker) cập nhật tiến trình phát của bài hát.
     * Thực hiện:
     * 1. Hủy bỏ tác vụ theo dõi cũ nếu đang hoạt động.
     * 2. Tạo một Coroutine lặp lại mỗi giây để lấy vị trí hiện tại từ MediaController.
     * 3. Đồng thời lưu vị trí phát hiện tại của bài hát này vào cơ sở dữ liệu để phục vụ việc tiếp tục phát sau.
     */
    private fun startProgressTracker() {
        progressJob?.cancel()
        progressJob = viewModelScope.launch {
            while (isActive) {
                mediaController?.let { controller ->
                    if (controller.isPlaying) {
                        _currentPosition.value = controller.currentPosition.coerceAtLeast(0)
                        _currentSong.value?.let { song ->
                            historyRepository.saveSeekPosition(song.id, controller.currentPosition)
                        }
                    }
                }
                delay(1000)
            }
        }
    }

    /**
     * Dừng trình theo dõi tiến trình chạy ngầm khi bài hát tạm dừng hoặc kết thúc.
     */
    private fun stopProgressTracker() {
        progressJob?.cancel()
        progressJob = null
    }

    override fun onCleared() {
        stopProgressTracker()
        mediaControllerFuture?.let { future ->
            MediaController.releaseFuture(future)
        }
        super.onCleared()
    }
}
