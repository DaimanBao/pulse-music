package com.example.di

import android.content.Context
import com.example.BuildConfig
import com.example.data.audiofx.EqualizerManager
import com.example.data.local.database.AppDatabase
import com.example.data.local.datastore.SettingsDataStore
import com.example.data.provider.MediaStoreHelper
import com.example.data.remote.audd.AudDClient
import com.example.data.downloader.JamendoTrackFetcher
import com.example.data.downloader.MusicDownloadManager
import com.example.data.repository.*
import com.example.domain.repository.*
import com.example.domain.usecase.download.*
import com.example.domain.usecase.equalizer.*
import com.example.domain.usecase.playlist.*
import com.example.domain.usecase.recognize.*
import com.example.domain.usecase.song.*
import com.example.domain.usecase.sync.*
import okhttp3.OkHttpClient

// AppContainer đóng vai trò là Trình quản lý Phụ thuộc Thủ công (Manual Dependency Injection Container) 
// trung tâm của toàn bộ ứng dụng Pulse Music. Nó chịu trách nhiệm khởi tạo, lưu trữ 
// và cung cấp các thực thể đơn độc (Singletons) như Cơ sở dữ liệu, Lớp mạng, Kho lưu trữ (Repositories), 
// và các Trường hợp sử dụng (Use Cases) nhằm duy trì cấu trúc tối giản, nhất quán và tránh rò rỉ bộ nhớ.
class AppContainer(val context: Context) {
    
    // CoroutineScope cấp ứng dụng sử dụng để chạy các tác vụ nền dài hạn không liên quan UI (như tải nhạc nền).
    // Tận dụng SupervisorJob để một tiến trình con gặp lỗi không làm ảnh hưởng hay sập toàn bộ luồng tải khác.
    val applicationScope: kotlinx.coroutines.CoroutineScope by lazy {
        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.IO)
    }

    // --- CÁC ĐƠN THỂ CỐT LÕI (CORE SINGLETONS) ---
    
    // Khởi tạo cơ sở dữ liệu SQLite cục bộ thông qua Room Database để truy cập Dao
    val database: AppDatabase by lazy { AppDatabase.getDatabase(context) }
    
    // Quản lý lưu trữ cặp khóa-giá trị bảo mật và tối ưu với Jetpack DataStore Settings
    val settingsDataStore: SettingsDataStore by lazy { SettingsDataStore(context) }
    
    // Bộ khách mạng OkHttpClient chung dùng cho mọi truy vấn mạng (API AudD, API Jamendo) giúp tái sử dụng kết nối
    val okHttpClient: OkHttpClient by lazy { OkHttpClient() }
    
    // Bộ cân bằng phần cứng âm thanh điều khiển trực tiếp các hiệu ứng bộ lọc của thiết bị
    val equalizerManager: EqualizerManager by lazy { EqualizerManager() }
    
    // Đối tượng quét nguồn tài nguyên đa phương tiện (Âm thanh/Video) trên hệ thống Android
    val mediaStoreHelper: MediaStoreHelper by lazy { MediaStoreHelper(context) }
    
    // Cài đặt API nhận diện nhạc chuyên nghiệp AudD sử dụng Token bảo mật lưu trữ trong BuildConfig
    val audDClient: AudDClient by lazy {
        AudDClient(
            okHttpClient = okHttpClient,
            apiToken     = BuildConfig.AUDD_API_TOKEN
        )
    }

    // Tích hợp tìm kiếm bài nhạc hợp pháp từ hệ thống Jamendo sử dụng ClientID định danh
    val jamendoTrackFetcher: JamendoTrackFetcher by lazy {
        JamendoTrackFetcher(context, okHttpClient, clientId = BuildConfig.JAMENDO_CLIENT_ID)
    }
    
    // Điều hành quá trình tải tệp tin vật lý dựa trên các quy chuẩn hàng chờ hệ thống
    val musicDownloadManager: MusicDownloadManager by lazy { MusicDownloadManager(context) }

    // --- CÁC KHO LƯU TRỮ DỮ LIỆU (REPOSITORIES) ---
    // Repositories cung cấp cầu nối đồng bộ và chuyển dịch dữ liệu giữa các nguồn (Local DB, Network API, MediaStore) và Domain Layer.
    
    // SongRepository điều dưỡng toàn bộ danh sách bài hát, cập nhật trạng thái LIKE hay nhận dạng nhạc từ Micro
    val songRepository: SongRepository by lazy {
        SongRepositoryImpl(context, database.songDao(), database.playlistDao(), database.downloadDao(), mediaStoreHelper, audDClient, settingsDataStore)
    }
    
    // PlaylistRepository gán ghép các thông số liên quan danh mục playlist và cập nhật bảng liên kết trung gian
    val playlistRepository: PlaylistRepository by lazy {
        PlaylistRepositoryImpl(context, database.playlistDao(), { songRepository })
    }
    
    // HistoryRepository ghi nhận dấu thời gian nghe từng bài hát và đồng bộ vị trí phát hiện thời
    val historyRepository: HistoryRepository by lazy {
        HistoryRepositoryImpl(database.historyDao(), settingsDataStore)
    }
    
    // EqualizerRepository gạch ra và nạp dải cấu hình hiệu ứng nâng âm vào bộ nhớ cục bộ
    val equalizerRepository: EqualizerRepository by lazy {
        EqualizerRepositoryImpl(settingsDataStore, equalizerManager)
    }
    
    // DownloadRepository quản trị tiến trình tải nhạc, lưu thông tin tải thô và chuyển đổi sang danh mục nhạc offline
    val downloadRepository: DownloadRepository by lazy {
        DownloadRepositoryImpl(context, database.downloadDao(), database.songDao(), database.playlistDao(), jamendoTrackFetcher, musicDownloadManager, applicationScope)
    }
    
    // AuthRepository phụ trách đăng nhập Firebase Auth, lưu trữ tài khoản Google người dùng
    val authRepository: AuthRepository by lazy {
        AuthRepositoryImpl()
    }
    
    // SyncRepository chịu trách nhiệm gọi Firestore để đồng bộ sao lưu và phục hồi dữ liệu đám mây
    val syncRepository: SyncRepository by lazy {
        SyncRepositoryImpl()
    }

    // --- CÁC TRƯỜNG HỢP SỬ DỤNG (USE CASES) ---
    // UseCases đại diện cho tầng nghiệp vụ (Business Rules - Domain) cô lập hoàn toàn Logic khỏi View và Data Layer.
    
    val getAllSongsUseCase: GetAllSongsUseCase by lazy { GetAllSongsUseCase(songRepository) }
    val searchSongUseCase: SearchSongUseCase by lazy { SearchSongUseCase(songRepository) }
    val recognizeSongUseCase: RecognizeSongUseCase by lazy { RecognizeSongUseCase(songRepository) }

    val createPlaylistUseCase: CreatePlaylistUseCase by lazy { CreatePlaylistUseCase(playlistRepository) }
    val addSongToPlaylistUseCase: AddSongToPlaylistUseCase by lazy { AddSongToPlaylistUseCase(playlistRepository) }
    val deletePlaylistUseCase: DeletePlaylistUseCase by lazy { DeletePlaylistUseCase(playlistRepository) }

    val getEqualizerSettingsUseCase: GetEqualizerSettingsUseCase by lazy { GetEqualizerSettingsUseCase(equalizerRepository) }
    val applyEqualizerUseCase: ApplyEqualizerUseCase by lazy { ApplyEqualizerUseCase(equalizerRepository) }

    val searchJamendoTracksUseCase: SearchJamendoTracksUseCase by lazy { SearchJamendoTracksUseCase(downloadRepository) }
    val downloadTrackUseCase: DownloadTrackUseCase by lazy { DownloadTrackUseCase(downloadRepository) }

    val signInWithGoogleUseCase: SignInWithGoogleUseCase by lazy { SignInWithGoogleUseCase(authRepository) }
    val uploadPlaylistsUseCase: UploadPlaylistsUseCase by lazy { UploadPlaylistsUseCase(authRepository, playlistRepository, songRepository, syncRepository) }
    val syncFromCloudUseCase: SyncFromCloudUseCase by lazy { SyncFromCloudUseCase(authRepository, syncRepository, songRepository, playlistRepository, downloadRepository) }
}
