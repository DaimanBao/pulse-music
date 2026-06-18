package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.example.di.ViewModelFactory
import com.example.domain.model.Playlist
import com.example.domain.model.Song
import com.example.presentation.screens.download.DownloadScreen
import com.example.presentation.screens.download.DownloadViewModel
import com.example.presentation.screens.equalizer.EqualizerScreen
import com.example.presentation.screens.equalizer.EqualizerViewModel
import com.example.presentation.screens.home.HomeScreen
import com.example.presentation.screens.home.HomeViewModel
import com.example.presentation.screens.library.LibraryScreen
import com.example.presentation.screens.library.LibraryViewModel
import com.example.presentation.screens.player.PlayerScreen
import com.example.presentation.screens.player.PlayerViewModel
import com.example.presentation.screens.playlist.PlaylistScreen
import com.example.presentation.screens.playlist.PlaylistViewModel
import com.example.presentation.screens.search.SearchScreen
import com.example.presentation.screens.search.SearchViewModel
import com.example.presentation.screens.profile.ProfileScreen
import com.example.presentation.screens.profile.ProfileViewModel
import com.example.presentation.ui.components.MiniPlayer
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.*
import kotlinx.coroutines.launch

// MainActivity là Điểm khởi chạy chính (Main Entry Point) và duy nhất của ứng dụng Pulse Music.
// Nó chịu trách nhiệm thiết lập giao diện tràn viền Edge-to-Edge, xin quyền truy cập lưu trữ hệ thống,
// khởi tạo các ViewModel liên kết với AppContainer, điều phối điều hướng (Navigation Host) 
// và quản lý các trạng thái giao diện chung toàn ứng dụng (như Mini Player hay hộp thoại thêm nhạc).
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge() // Kích hoạt giao diện tràn màn hình tuyệt đối

        val container = (application as PulseMusicApp).container

        setContent {
            MyApplicationTheme {
                // Khởi tạo Nhà máy sản xuất (Factory) ViewModel duy nhất chia sẻ cấu hình DI Container
                val viewModelFactory = remember { ViewModelFactory(container) }
                val homeViewModel: HomeViewModel = viewModel(factory = viewModelFactory)
                val libraryViewModel: LibraryViewModel = viewModel(factory = viewModelFactory)
                val searchViewModel: SearchViewModel = viewModel(factory = viewModelFactory)
                val playerViewModel: PlayerViewModel = viewModel(factory = viewModelFactory)
                val playlistViewModel: PlaylistViewModel = viewModel(factory = viewModelFactory)
                val equalizerViewModel: EqualizerViewModel = viewModel(factory = viewModelFactory)
                val downloadViewModel: DownloadViewModel = viewModel(factory = viewModelFactory)
                val profileViewModel: ProfileViewModel = viewModel(factory = viewModelFactory)

                val scope = rememberCoroutineScope()
                val navController = rememberNavController()

                // Thiết lập launcher bất đồng bộ để yêu cầu xin quyền đọc tệp đa phương tiện từ hệ điều hành
                val permissionLauncher = rememberLauncherForActivityResult(
                    contract = androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions()
                ) { permissions ->
                    val isGranted = permissions.values.all { it }
                    if (isGranted) {
                        scope.launch {
                            try {
                                // Nếu người dùng cấp quyền đọc tệp, bắt đầu quét nhanh bộ nhớ thiết bị
                                container.songRepository.scanMediaStore()
                            } catch (e: Exception) {
                                e.printStackTrace()
                            }
                        }
                    }
                }

                // Luồng khởi chạy một lần khi ứng dụng bắt đầu hoạt động
                LaunchedEffect(Unit) {
                    // Liên kết MediaController của View Model với MusicService chạy ngầm
                    playerViewModel.initController(applicationContext)

                    // Phân loại các quyền yêu cầu tùy thuộc vào phiên bản hệ điều hành Android hiện tại
                    val permissionsNeeded = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                        arrayOf(
                            android.Manifest.permission.READ_MEDIA_AUDIO,    // Đọc file âm thanh (Android 13+)
                            android.Manifest.permission.READ_MEDIA_VIDEO,    // Đọc file video (Android 13+)
                            android.Manifest.permission.POST_NOTIFICATIONS   // Đẩy thông báo chơi nhạc lên thanh trạng thái (Android 13+)
                        )
                    } else {
                        arrayOf(
                            android.Manifest.permission.READ_EXTERNAL_STORAGE,  // Quyền đọc thẻ nhớ (Dưới Android 13)
                            android.Manifest.permission.WRITE_EXTERNAL_STORAGE // Quyền ghi thẻ nhớ (Dưới Android 13)
                        )
                    }
                    permissionLauncher.launch(permissionsNeeded)

                    try {
                        container.songRepository.scanMediaStore()
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }

                // Khai báo hộp thoại thêm nhạc vào Playlist dùng chung trên mọi phân cảnh
                var songToAddToPlaylist by remember { mutableStateOf<Song?>(null) }
                val playlists by libraryViewModel.playlists.collectAsState()

                // Theo dõi trạng thái trượt mở toàn màn hình của trình phát nhạc PlayerScreen
                var isPlayerExpanded by remember { mutableStateOf(false) }

                Scaffold(
                    bottomBar = {
                        val navBackStackEntry by navController.currentBackStackEntryAsState()
                        val currentDestination = navBackStackEntry?.destination
                        
                        // Thanh điều hướng đáy được vẽ đường kẻ mờ ngăn cách tinh tế
                        NavigationBar(
                            containerColor = Color(0xFF0D0F18),
                            tonalElevation = 0.dp,
                            modifier = Modifier.drawBehind {
                                val strokeWidth = 1.dp.toPx()
                                drawLine(
                                    color = Color.White.copy(alpha = 0.05f),
                                    start = androidx.compose.ui.geometry.Offset(0f, 0f),
                                    end = androidx.compose.ui.geometry.Offset(size.width, 0f),
                                    strokeWidth = strokeWidth
                                )
                            }
                        ) {
                            val items = listOf(
                                Screen.Home,
                                Screen.Search,
                                Screen.Library
                            )
                            items.forEach { screen ->
                                val isSelected = currentDestination?.hierarchy?.any { it.route == screen.route } == true
                                NavigationBarItem(
                                    icon = { Icon(screen.icon, contentDescription = screen.label) },
                                    label = { Text(screen.label) },
                                    selected = isSelected,
                                    onClick = {
                                        navController.navigate(screen.route) {
                                            popUpTo(navController.graph.findStartDestination().id) {
                                                saveState = true
                                            }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = AccentIceBlue,
                                        selectedTextColor = AccentIceBlue,
                                        unselectedIconColor = Color(0xFF6B7280),
                                        unselectedTextColor = Color(0xFF6B7280),
                                        indicatorColor = MusicMagenta.copy(alpha = 0.15f)
                                    ),
                                    modifier = Modifier.testTag("nav_item_${screen.route}")
                                )
                            }
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = innerPadding.calculateBottomPadding()) // Chừa khoảng trống đẩy Mini Player lên trên thanh bottomBar
                    ) {
                        NavHost(
                            navController = navController,
                            startDestination = Screen.Home.route,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            // Màn hình chính - Khám phá đề xuất âm nhạc và lịch sử phát gần đây
                            composable(Screen.Home.route) {
                                HomeScreen(
                                    viewModel = homeViewModel,
                                    onSongPlay = { songList, index ->
                                        playerViewModel.playSongs(songList, index)
                                    },
                                    onNavigateToEqualizer = {
                                        navController.navigate("equalizer")
                                    },
                                    onNavigateToDownload = {
                                        navController.navigate("download")
                                    },
                                    onNavigateToProfile = {
                                        navController.navigate("profile")
                                    },
                                    onAddToPlaylist = { song ->
                                        songToAddToPlaylist = song
                                    },
                                    onFavoriteToggle = { song ->
                                        scope.launch {
                                            container.songRepository.toggleFavorite(song.id)
                                        }
                                    }
                                )
                            }

                            // Màn hình Tìm kiếm bài hát nội bộ và nhận dạng nhạc qua tần phổ Micro
                            composable(Screen.Search.route) {
                                SearchScreen(
                                    viewModel = searchViewModel,
                                    onSongPlay = { songList, index ->
                                        playerViewModel.playSongs(songList, index)
                                    },
                                    onAddToPlaylist = { song ->
                                        songToAddToPlaylist = song
                                    },
                                    onFavoriteToggle = { song ->
                                        scope.launch {
                                            container.songRepository.toggleFavorite(song.id)
                                        }
                                    }
                                )
                            }

                            // Màn hình Thư viện: Quản lý danh mục nhạc local và Playlist tự tạo
                            composable(Screen.Library.route) {
                                LibraryScreen(
                                    viewModel = libraryViewModel,
                                    onSongPlay = { songList, index ->
                                        playerViewModel.playSongs(songList, index)
                                    },
                                    onNavigateToPlaylist = { id ->
                                        navController.navigate("playlist/$id")
                                    },
                                    onFavoriteToggle = { song ->
                                        scope.launch {
                                            container.songRepository.toggleFavorite(song.id)
                                        }
                                    },
                                    onAddToPlaylist = { song ->
                                        songToAddToPlaylist = song
                                    }
                                )
                            }

                            // Tuyến điều hướng phụ tới giao diện xem và phát Playlist cá nhân hóa
                            composable(
                                route = "playlist/{playlistId}",
                                arguments = listOf(navArgument("playlistId") { type = NavType.LongType })
                            ) { backStackEntry ->
                                val playlistId = backStackEntry.arguments?.getLong("playlistId") ?: 0L
                                PlaylistScreen(
                                    playlistId = playlistId,
                                    viewModel = playlistViewModel,
                                    onBackClick = {
                                        navController.popBackStack()
                                    },
                                    onSongPlay = { songList, index ->
                                        playerViewModel.playSongs(songList, index)
                                    },
                                    onFavoriteToggle = { song ->
                                        scope.launch {
                                            container.songRepository.toggleFavorite(song.id)
                                        }
                                    }
                                )
                            }

                            // Tuyến điều hướng tới Bảng cân bằng âm thanh phần cứng Equalizer
                            composable("equalizer") {
                                EqualizerScreen(
                                    viewModel = equalizerViewModel,
                                    onBackClick = {
                                        navController.popBackStack()
                                    }
                                )
                            }

                            // Tuyến điều hướng tới giao diện Tải Nhạc miễn phí Jamendo
                            composable("download") {
                                DownloadScreen(
                                    viewModel = downloadViewModel,
                                    onBackClick = {
                                        navController.popBackStack()
                                    }
                                )
                            }

                            // Tuyến điều hướng tới trang cá nhân Tài khoản: Xem sao lưu đồng bộ đám mây
                            composable("profile") {
                                ProfileScreen(
                                    viewModel = profileViewModel,
                                    onBackClick = {
                                        navController.popBackStack()
                                    }
                                )
                            }
                        }

                        // Hiển thị Mini Player nổi mờ ảo ở đáy màn hình khi có bài hát đang phát
                        val currentSong by playerViewModel.currentSong.collectAsState()
                        val isPlaying by playerViewModel.isPlaying.collectAsState()
                        val isMiniPlayerDismissed by playerViewModel.isMiniPlayerDismissed.collectAsState()

                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                        ) {
                            if (currentSong != null && !isMiniPlayerDismissed) {
                                MiniPlayer(
                                    currentSong = currentSong,
                                    isPlaying = isPlaying,
                                    onPlayPauseClick = { playerViewModel.togglePlayPause() },
                                    onNextClick = { playerViewModel.next() },
                                    onClick = { isPlayerExpanded = true },
                                    onDismiss = { playerViewModel.dismissMiniPlayer() }
                                )
                            }
                        }

                        // Hoạt họa kéo trượt trình phát mở rộng (Full screen PlayerScreen) mượt mà
                        AnimatedVisibility(
                            visible = isPlayerExpanded,
                            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            PlayerScreen(
                                viewModel = playerViewModel,
                                onMinimize = { isPlayerExpanded = false },
                                onFavoriteToggle = { song ->
                                    scope.launch {
                                        container.songRepository.toggleFavorite(song.id)
                                    }
                                }
                            )
                        }

                        // Hộp thoại popup Modal cho phép lựa chọn và thêm nhạc vào Playlist
                        if (songToAddToPlaylist != null) {
                            AddSongToPlaylistDialog(
                                song = songToAddToPlaylist!!,
                                playlists = playlists,
                                onPlaylistSelected = { p ->
                                    scope.launch {
                                        container.playlistRepository.addSongToPlaylist(p.id, songToAddToPlaylist!!)
                                        songToAddToPlaylist = null
                                    }
                                },
                                onDismiss = { songToAddToPlaylist = null }
                            )
                        }
                    }
                }
            }
        }
    }
}

sealed class Screen(val route: String, val label: String, val icon: ImageVector) {
    object Home : Screen("home", "Khám phá", Icons.Default.Home)
    object Search : Screen("search", "Tìm kiếm", Icons.Default.Search)
    object Library : Screen("library", "Thư viện", Icons.Default.Favorite)
}

@Composable
fun AddSongToPlaylistDialog(
    song: Song,
    playlists: List<Playlist>,
    onPlaylistSelected: (Playlist) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Thêm vào Danh sách phát ⚡", fontWeight = FontWeight.Bold) },
        text = {
            if (playlists.isEmpty()) {
                Text("Chưa có danh sách phát nào trong Thư viện. Hãy truy cập Thư viện và tạo một danh sách phát mới trước!")
            } else {
                LazyColumn(modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 280.dp)) {
                    items(playlists) { playlist ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onPlaylistSelected(playlist) }
                                .padding(vertical = 12.dp, horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.FeaturedPlayList,
                                contentDescription = null,
                                tint = AccentIceBlue,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Column {
                                Text(playlist.name, style = MaterialTheme.typography.bodyLarge, color = Color.White)
                                Text("${playlist.songs.size} bài hát", style = MaterialTheme.typography.bodySmall, color = Color(0xFFBAC7DB))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Đóng", color = MusicMagenta)
            }
        },
        containerColor = Color(0xFF131722),
        titleContentColor = Color.White,
        textContentColor = Color(0xFFBAC7DB)
    )
}

