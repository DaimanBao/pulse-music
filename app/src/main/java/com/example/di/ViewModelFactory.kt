package com.example.di

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.presentation.screens.home.HomeViewModel
import com.example.presentation.screens.library.LibraryViewModel
import com.example.presentation.screens.player.PlayerViewModel
import com.example.presentation.screens.search.SearchViewModel
import com.example.presentation.screens.playlist.PlaylistViewModel
import com.example.presentation.screens.equalizer.EqualizerViewModel
import com.example.presentation.screens.download.DownloadViewModel
import com.example.presentation.screens.profile.ProfileViewModel

// ViewModelFactory kế thừa từ ViewModelProvider.Factory, đóng vai trò là "Nhà máy sản xuất" 
// cung cấp cơ chế khởi tạo và gán nạp phụ thuộc (Dependency Injection) an toàn từ AppContainer 
// trực tiếp vào các ViewModel tương ứng trong kiến trúc MVVM nâng cao của Pulse Music.
class ViewModelFactory(private val container: AppContainer) : ViewModelProvider.Factory {
    
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            // Khởi động HomeViewModel: gán quyền truy xuất danh mục bài hát, lịch sử phát và kho bài hát chính.
            modelClass.isAssignableFrom(HomeViewModel::class.java) -> {
                HomeViewModel(
                    container.getAllSongsUseCase,
                    container.historyRepository,
                    container.songRepository
                ) as T
            }
            
            // Khởi tạo LibraryViewModel: quản lý danh sách bài hát offline, hiển thị Playlist, hỗ trợ các usecase tạo/xóa Playlist nhanh.
            modelClass.isAssignableFrom(LibraryViewModel::class.java) -> {
                LibraryViewModel(
                    container.getAllSongsUseCase,
                    container.playlistRepository,
                    container.createPlaylistUseCase,
                    container.deletePlaylistUseCase,
                    container.songRepository
                ) as T
            }
            
            // Thiết lập PlayerViewModel: quản trị trạng thái trình phát MediaController, ghi nhận lịch sử nghe và thay đổi Equalizer.
            modelClass.isAssignableFrom(PlayerViewModel::class.java) -> {
                PlayerViewModel(
                    container.historyRepository,
                    container.equalizerRepository,
                    container.songRepository
                ) as T
            }
            
            // Tạo dựng SearchViewModel: quản lý thanh tìm kiếm bài hát nội bộ và tính năng Ghi Âm nhận diện nhạc bằng Micro tích hợp AudD API.
            modelClass.isAssignableFrom(SearchViewModel::class.java) -> {
                SearchViewModel(
                    container.searchSongUseCase,
                    container.recognizeSongUseCase,
                    container.historyRepository,
                    container.songRepository
                ) as T
            }
            
            // Cấu hình PlaylistViewModel: chuyên biệt hóa việc đọc dữ liệu nhạc bên trong phác thảo từng Album hay Playlist riêng lẻ.
            modelClass.isAssignableFrom(PlaylistViewModel::class.java) -> {
                PlaylistViewModel(
                    container.playlistRepository
                ) as T
            }
            
            // Thành lập EqualizerViewModel: điều khiển bảng tăng âm trầm (Bass), tạo hiệu ứng vòm (Virtualizer) và dải dội tần số (Bands).
            modelClass.isAssignableFrom(EqualizerViewModel::class.java) -> {
                EqualizerViewModel(
                    container.getEqualizerSettingsUseCase,
                    container.applyEqualizerUseCase
                ) as T
            }
            
            // Tạo lập DownloadViewModel: hỗ trợ tìm nhạc bản quyền mở miễn phí trên Jamendo, xử lý tải về máy và cấu hình hàng chờ.
            modelClass.isAssignableFrom(DownloadViewModel::class.java) -> {
                DownloadViewModel(
                    container.searchJamendoTracksUseCase,
                    container.downloadTrackUseCase,
                    container.downloadRepository
                ) as T
            }
            
            // Gán dựng ProfileViewModel: quản lý phiên đăng nhập Google Firebase, thực hiện Sao Lưu và khôi phục dữ liệu nhạc từ Cloud Firestore.
            modelClass.isAssignableFrom(ProfileViewModel::class.java) -> {
                ProfileViewModel(
                    container.context,
                    container.authRepository,
                    container.signInWithGoogleUseCase,
                    container.uploadPlaylistsUseCase,
                    container.syncFromCloudUseCase,
                    container.downloadRepository,
                    container.songRepository,
                    container.playlistRepository
                ) as T
            }
            
            else -> throw IllegalArgumentException("Lớp ViewModel không được hỗ trợ trong Factory này: ${modelClass.name}")
        }
    }
}
