package com.example.presentation.screens.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.domain.model.SyncResult
import com.example.domain.repository.AuthRepository
import com.example.domain.usecase.sync.SignInWithGoogleUseCase
import com.example.domain.usecase.sync.SyncFromCloudUseCase
import com.example.domain.usecase.sync.UploadPlaylistsUseCase
import android.content.Context
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

sealed interface ProfileUiState {
    object NotLoggedIn : ProfileUiState
    data class LoggedIn(
        val user: FirebaseUser, 
        val syncResult: SyncResult? = null, 
        val isSyncing: Boolean = false,
        val lastSyncTime: Long? = null
    ) : ProfileUiState
    data class Loading(val message: String) : ProfileUiState
    data class Error(val message: String) : ProfileUiState
}

// ProfileViewModel quản lý trạng thái tài khoản người dùng, đăng nhập Google,
// và thực hiện đồng bộ hai chiều (Upload/Download) danh sách nhạc, playlist giữa thiết bị và Cloud.
class ProfileViewModel(
    private val context: Context,
    private val authRepository: AuthRepository,
    private val signInWithGoogleUseCase: SignInWithGoogleUseCase,
    private val uploadPlaylistsUseCase: UploadPlaylistsUseCase,
    private val syncFromCloudUseCase: SyncFromCloudUseCase,
    private val downloadRepository: com.example.domain.repository.DownloadRepository,
    private val songRepository: com.example.domain.repository.SongRepository,
    private val playlistRepository: com.example.domain.repository.PlaylistRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<ProfileUiState>(ProfileUiState.NotLoggedIn)
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    private val sharedPrefs = context.getSharedPreferences("pulse_sync_prefs", Context.MODE_PRIVATE)

    init {
        checkUserStatus()
    }

    private fun getLastSyncTime(): Long {
        val userId = authRepository.getCurrentUser()?.uid ?: return 0L
        return sharedPrefs.getLong("last_sync_$userId", 0L)
    }

    private fun setLastSyncTime(time: Long) {
        val userId = authRepository.getCurrentUser()?.uid ?: return
        sharedPrefs.edit().putLong("last_sync_$userId", time).apply()
    }

    /**
     * Kiểm tra trạng thái đăng nhập hiện tại của người dùng khi ứng dụng khởi tạo.
     * Thực hiện:
     * 1. Truy vấn Firebase Auth để lấy thông tin tài khoản hiện hành.
     * 2. Nếu người dùng đã đăng nhập, đọc thời gian đồng bộ lưu trong Shared Preferences.
     * 3. Chuyển đổi trạng thái UI sang LoggedIn hoặc NotLoggedIn tương ứng.
     */
    fun checkUserStatus() {
        val currentUser = authRepository.getCurrentUser()
        if (currentUser != null) {
            val lastSync = getLastSyncTime()
            _uiState.value = ProfileUiState.LoggedIn(
                user = currentUser,
                lastSyncTime = if (lastSync > 0) lastSync else null
            )
        } else {
            _uiState.value = ProfileUiState.NotLoggedIn
        }
    }

    /**
     * Xử lý luồng đăng nhập bằng tài khoản Google.
     * Phân tích các bước:
     * 1. Nhận chuỗi idToken từ giao diện người chơi gửi lên.
     * 2. Thực hiện đăng nhập Firebase Auth bằng cấu hình Google credentials.
     * 3. Đọc mốc thời gian đồng bộ hóa trước đó và chuyển đổi trạng thái giao diện thành LoggedIn nếu xác thực thành công.
     */
    fun handleGoogleSignIn(idToken: String) {
        viewModelScope.launch {
            _uiState.value = ProfileUiState.Loading("Đang kết nối tài khoản Google...")
            val result = signInWithGoogleUseCase(idToken)
            result.fold(
                onSuccess = { user ->
                    if (user != null) {
                        val lastSync = getLastSyncTime()
                        _uiState.value = ProfileUiState.LoggedIn(
                            user = user,
                            lastSyncTime = if (lastSync > 0) lastSync else null
                        )
                    } else {
                        _uiState.value = ProfileUiState.Error("Không thể xác thực thông tin người dùng Google")
                    }
                },
                onFailure = { error ->
                    _uiState.value = ProfileUiState.Error(error.localizedMessage ?: "Lỗi đăng nhập Google")
                }
            )
        }
    }

    /**
     * Đồng bộ hóa (Tải lên - Upload) danh sách nhạc yêu thích và Playlist của thiết bị lên Cloud (Firestore).
     * Các bước xử lý cụ thể:
     * 1. Xác thực người dùng đã đăng nhập.
     * 2. Bật cờ isSyncing thành true để hiển thị vòng xoay tải trên giao diện.
     * 3. Gọi Usecase uploadPlaylistsUseCase để lưu trữ thông tin lên Firestore.
     * 4. Ghi nhận thời gian cập nhật thành công mới nhất vào máy và trả về thông điệp thông báo.
     */
    fun uploadToCloud(onResult: (String) -> Unit) {
        val currentState = _uiState.value
        if (currentState is ProfileUiState.LoggedIn) {
            _uiState.value = currentState.copy(isSyncing = true)
            viewModelScope.launch {
                val result = uploadPlaylistsUseCase()
                result.fold(
                    onSuccess = {
                        val newTime = System.currentTimeMillis()
                        setLastSyncTime(newTime)
                        _uiState.value = currentState.copy(
                            isSyncing = false,
                            lastSyncTime = newTime
                        )
                        onResult("Đồng bộ dữ liệu lên Cloud thành công! ✨")
                    },
                    onFailure = { error ->
                        _uiState.value = currentState.copy(isSyncing = false)
                        onResult("Đồng bộ thất bại: ${error.localizedMessage ?: "Lỗi không xác định"}")
                    }
                )
            }
        }
    }

    /**
     * Đồng bộ hóa (Tải xuống - Download) thông tin danh mục nhạc và Playlist từ Cloud (Firestore).
     * Các bước xử lý chi tiết:
     * 1. Thiết lập trạng thái đang đồng bộ thông tin.
     * 2. Gọi syncFromCloudUseCase để lấy dữ liệu danh mục thô bao gồm: cloudPlaylists, cloudFavorites, v.v.
     * 3. Trả về kết quả so sánh (SyncResult) để người chơi lựa chọn những bài hát muốn tải về máy vật lý.
     */
    fun downloadFromCloud(onResult: (String) -> Unit) {
        val currentState = _uiState.value
        if (currentState is ProfileUiState.LoggedIn) {
            _uiState.value = currentState.copy(isSyncing = true)
            viewModelScope.launch {
                syncFromCloudUseCase().collect { result ->
                    result.fold(
                        onSuccess = { syncResult ->
                            val newTime = System.currentTimeMillis()
                            setLastSyncTime(newTime)
                            _uiState.value = currentState.copy(
                                isSyncing = false,
                                syncResult = syncResult,
                                lastSyncTime = newTime
                            )
                            onResult("Kéo dữ liệu từ Cloud hoàn tất! 📥")
                        },
                        onFailure = { error ->
                            _uiState.value = currentState.copy(isSyncing = false)
                            onResult("Tải dữ liệu thất bại: ${error.localizedMessage ?: "Lỗi không xác định"}")
                        }
                    )
                }
            }
        }
    }

    /**
     * Thiết lập và ghi nhận danh sách bài hát người dùng lựa chọn tải xuống từ kết quả đồng bộ.
     * Quy trình đồng bộ hóa dữ liệu bao gồm các bước phức tạp sau:
     * 1. Xác định nhanh nhóm bài hát đã có sẵn trên máy (availableSet) và nhóm được chọn tải (selectedSet).
     * 2. Duyệt qua từng Playlist lấy từ Cloud:
     *    a. Lọc ra những bài hát trong Playlist đó trùng khớp với danh sách có sẵn hoặc danh sách được chọn tải.
     *    b. Nếu Playlist chưa tồn tại ở Local, tạo một Playlist mới với tên tương ứng.
     *    c. Duyệt qua các bài hát hợp lệ: Nếu chưa có file vật lý cục bộ, tiến hành chèn một bản ghi rỗng (Bookmark)
     *       với trạng thái PENDING_DOWNLOAD vào Cơ sở dữ liệu và liên kết với Playlist này.
     * 3. Duyệt qua danh mục yêu thích (Cloud Favorites):
     *    a. Tìm bài hát tương ứng ở Cơ sở dữ liệu Local. If chưa có, tạo bản ghi trống có gắn sao Yêu thích và đợi tải về sau.
     *    b. Nếu bài hát đã có sẵn trên máy nhưng chưa được gắn sao yêu thích, tiến hành cập nhật trạng thái Yêu thích.
     * 4. Kích hoạt luồng chạy ngầm tải các tập tin MP3 vật lý thực sự từ đám mây (Jamendo ID / Youtube URL) về bộ nhớ máy điện thoại.
     */
    fun downloadAndSaveSelected(
        selectedSongs: List<com.example.domain.model.Song>,
        syncResult: SyncResult
    ) {
        val availableSet = syncResult.available.map { "${it.title}_${it.artist}".lowercase() }.toSet()
        val selectedSet = selectedSongs.map { "${it.title}_${it.artist}".lowercase() }.toSet()

        viewModelScope.launch {
            // Bước 1: Khôi phục cấu trúc các Playlist từ đám mây vào cục bộ thiết bị
            syncResult.cloudPlaylists.forEach { cloudPlaylist ->
                val localPlaylists = playlistRepository.getPlaylists().first()
                val hasLocalPlaylist = localPlaylists.any { it.name.equals(cloudPlaylist.name, ignoreCase = true) }
                val currentSongs = songRepository.getAllSongs().first()

                // Chỉ giữ lại những bài hát đã có sẵn trên máy hoặc nằm trong mục chọn tải về
                val songsToInclude = cloudPlaylist.songs.filter {
                    val key = "${it.title}_${it.artist}".lowercase()
                    availableSet.contains(key) || selectedSet.contains(key)
                }

                if (songsToInclude.isNotEmpty()) {
                    val playlistId = if (!hasLocalPlaylist) {
                        playlistRepository.createPlaylist(cloudPlaylist.name)
                    } else {
                        localPlaylists.find { it.name.equals(cloudPlaylist.name, ignoreCase = true) }?.id
                    }

                    if (playlistId != null) {
                        songsToInclude.forEach { songInCloud ->
                            val existing = currentSongs.find { 
                                it.title.equals(songInCloud.title, ignoreCase = true) && 
                                it.artist.equals(songInCloud.artist, ignoreCase = true) 
                            }
                            val hasLocalRes = existing != null && existing.filePath.isNotEmpty() && java.io.File(existing.filePath).exists()
                            
                            if (!hasLocalRes) {
                                val placeholder = songInCloud.copy(
                                    filePath = "",
                                    isFavorite = existing?.isFavorite ?: false,
                                    syncStatus = com.example.domain.model.SyncStatus.PENDING_DOWNLOAD
                                )
                                songRepository.insertSong(placeholder)
                                playlistRepository.addSongToPlaylist(playlistId, placeholder)
                            } else {
                                if (existing != null) {
                                    playlistRepository.addSongToPlaylist(playlistId, existing)
                                }
                            }
                        }
                    }
                }
            }

            // Bước 2: Đồng bộ hóa danh mục bài hát Yêu thích (Favorite Songs)
            syncResult.cloudFavorites.forEach { cloudFav ->
                val key = "${cloudFav.title}_${cloudFav.artist}".lowercase()
                if (availableSet.contains(key) || selectedSet.contains(key)) {
                    val currentSongs = songRepository.getAllSongs().first()
                    val existing = currentSongs.find { 
                        it.title.equals(cloudFav.title, ignoreCase = true) && 
                        it.artist.equals(cloudFav.artist, ignoreCase = true) 
                    }
                    val hasLocalRes = existing != null && existing.filePath.isNotEmpty() && java.io.File(existing.filePath).exists()

                    if (!hasLocalRes) {
                        val placeholder = cloudFav.copy(
                            filePath = "",
                            isFavorite = true,
                            syncStatus = com.example.domain.model.SyncStatus.PENDING_DOWNLOAD
                        )
                        songRepository.insertSong(placeholder)
                    } else {
                        if (existing != null && !existing.isFavorite) {
                            songRepository.toggleFavorite(existing.id)
                        }
                    }
                }
            }

            // Bước 3: Kích hoạt tải về tập tin nhạc vật lý lưu trữ vào thư mục công cộng Music của hệ thống
            selectedSongs.forEach { song ->
                // Trích xuất Jamendo ID gốc từ mã song.id 
                val jamendoId = song.id.substringAfter("jamendo_")
                val downloadItem = com.example.domain.model.DownloadItem(
                    id = jamendoId,
                    youtubeUrl = song.youtubeUrl ?: "",
                    title = song.title,
                    artist = song.artist,
                    thumbnail = song.albumArtUri,
                    fileType = "MP3",
                    status = "PENDING",
                    progress = 0
                )
                launch(kotlinx.coroutines.Dispatchers.IO) {
                    try {
                        downloadRepository.startDownload(downloadItem).collect { progress ->
                            // Tải về ngầm không làm văng app
                            android.util.Log.d("ProfileViewModel", "Downloading synced song: ${song.title} ($progress%)")
                        }
                    } catch (e: Exception) {
                        android.util.Log.e("ProfileViewModel", "Lỗi tải bài hát: ${song.title}", e)
                    }
                }
            }
        }
    }

    /**
     * Tải về các bài hát cụ thể được chỉ định từ kho lưu trữ.
     */
    fun downloadSelectedSongs(songs: List<com.example.domain.model.Song>) {
        viewModelScope.launch {
            songs.forEach { song ->
                // Trích xuất Jamendo ID gốc từ song.id để đặt lệnh tải xuống chính xác
                val jamendoId = song.id.substringAfter("jamendo_")
                val downloadItem = com.example.domain.model.DownloadItem(
                    id = jamendoId,
                    youtubeUrl = song.youtubeUrl ?: "",
                    title = song.title,
                    artist = song.artist,
                    thumbnail = song.albumArtUri,
                    fileType = "MP3",
                    status = "PENDING",
                    progress = 0
                )
                launch(kotlinx.coroutines.Dispatchers.IO) {
                    try {
                        downloadRepository.startDownload(downloadItem).collect { progress ->
                            // Tải về ngầm không làm văng app
                            android.util.Log.d("ProfileViewModel", "Downloading synced song: ${song.title} ($progress%)")
                        }
                    } catch (e: Exception) {
                        android.util.Log.e("ProfileViewModel", "Lỗi tải bài hát: ${song.title}", e)
                    }
                }
            }
        }
    }

    /**
     * Thực hiện đăng xuất tài khoản Google hiện tại ra khỏi hệ thống Firebase.
     */
    fun signOut() {
        authRepository.signOut()
        _uiState.value = ProfileUiState.NotLoggedIn
    }

    /**
     * Dọn dẹp kết quả hiển thị của hộp thoại đồng bộ.
     */
    fun clearResult() {
        val currentState = _uiState.value
        if (currentState is ProfileUiState.LoggedIn) {
            _uiState.value = currentState.copy(syncResult = null)
        }
    }
}
