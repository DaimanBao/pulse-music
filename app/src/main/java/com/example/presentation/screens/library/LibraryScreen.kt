package com.example.presentation.screens.library

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.List
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.Playlist
import com.example.domain.model.Song
import com.example.presentation.ui.components.PlaylistCard
import com.example.presentation.ui.components.SongItem
import com.example.ui.theme.MusicMagenta
import com.example.ui.theme.AccentIceBlue
import com.example.ui.theme.MusicPurple

@Composable
fun LibraryScreen(
    viewModel: LibraryViewModel,
    onSongPlay: (List<Song>, Int) -> Unit,
    onNavigateToPlaylist: (Long) -> Unit,
    onFavoriteToggle: (Song) -> Unit,
    onAddToPlaylist: (Song) -> Unit,
    modifier: Modifier = Modifier
) {
    val favorites by viewModel.favorites.collectAsState()
    val playlists by viewModel.playlists.collectAsState()

    var selectedTab by remember { mutableStateOf(0) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var newPlaylistName by remember { mutableStateOf("") }
    var playlistToDelete by remember { mutableStateOf<Playlist?>(null) }

    Scaffold(
        floatingActionButton = {
            if (selectedTab == 0) {
                FloatingActionButton(
                    onClick = { showCreateDialog = true },
                    containerColor = Color.Transparent,
                    contentColor = Color.White,
                    modifier = Modifier
                        .size(56.dp)
                        .shadow(8.dp, CircleShape)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(MusicMagenta, AccentIceBlue)
                            ),
                            CircleShape
                        )
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Tạo danh sách phát")
                }
            }
        },
        containerColor = Color.Transparent,
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0F111E),
                        Color(0xFF06070B)
                    )
                )
            )
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Thanh điều hướng Tab styled chất lượng cao (Trình diễn trực quan giữa Bài hát và Playlist)
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = Color(0xFF0D0F18).copy(alpha = 0.5f),
                contentColor = AccentIceBlue,
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                        color = MusicMagenta,
                        height = 3.dp
                    )
                },
                divider = {
                    HorizontalDivider(color = Color.White.copy(alpha = 0.05f))
                }
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { 
                        Text(
                            "Danh sách phát", 
                            fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Medium,
                            color = if (selectedTab == 0) AccentIceBlue else Color.White.copy(alpha = 0.6f)
                        ) 
                    },
                    icon = { 
                        Icon(
                            Icons.Default.List, 
                            contentDescription = "Danh sách phát",
                            tint = if (selectedTab == 0) AccentIceBlue else Color.White.copy(alpha = 0.5f)
                        ) 
                    }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { 
                        Text(
                            "Yêu thích", 
                            fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Medium,
                            color = if (selectedTab == 1) MusicMagenta else Color.White.copy(alpha = 0.6f)
                        ) 
                    },
                    icon = { 
                        Icon(
                            Icons.Default.Favorite, 
                            contentDescription = "Danh sách yêu thích",
                            tint = if (selectedTab == 1) MusicMagenta else Color.White.copy(alpha = 0.5f)
                        ) 
                    }
                )
            }

            if (selectedTab == 0) {
                if (playlists.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "Nhấn '+' phía dưới để tạo danh sách phát đầu tiên! 📝",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFBAC7DB).copy(alpha = 0.6f)
                        )
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(playlists) { playlist ->
                            PlaylistCard(
                                playlist = playlist,
                                onClick = { onNavigateToPlaylist(playlist.id) },
                                onLongClick = { playlistToDelete = playlist }
                            )
                        }
                    }
                }
            } else {
                if (favorites.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "Chưa có bài hát yêu thích nào 💖",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFBAC7DB).copy(alpha = 0.6f)
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(vertical = 8.dp)
                    ) {
                        items(favorites) { song ->
                            SongItem(
                                song = song,
                                onSongClick = { onSongPlay(favorites, favorites.indexOf(song)) },
                                onFavoriteClick = { onFavoriteToggle(song) },
                                onDeleteClick = { viewModel.deleteSong(song.id) },
                                onAddToPlaylistClick = { onAddToPlaylist(song) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (playlistToDelete != null) {
        AlertDialog(
            onDismissRequest = { playlistToDelete = null },
            title = { Text("Xóa danh sách phát? 🗑️", fontWeight = FontWeight.Bold, color = Color.White) },
            text = { Text("Bạn có chắc chắn muốn xóa danh sách phát \"${playlistToDelete?.name}\" không? Thao tác này không thể hoàn tác.", color = Color(0xFFBAC7DB)) },
            confirmButton = {
                Button(
                    onClick = {
                        playlistToDelete?.let { viewModel.deletePlaylist(it.id) }
                        playlistToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MusicMagenta)
                ) {
                    Text("Xóa", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { playlistToDelete = null }) {
                    Text("Hủy", color = Color.White)
                }
            },
            containerColor = Color(0xFF131722),
            titleContentColor = Color.White,
            textContentColor = Color(0xFFBAC7DB)
        )
    }

    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = {
                showCreateDialog = false
                newPlaylistName = ""
            },
            title = { Text("Tạo danh sách phát mới 📂", fontWeight = FontWeight.Bold, color = Color.White) },
            text = {
                OutlinedTextField(
                    value = newPlaylistName,
                    onValueChange = { newPlaylistName = it },
                    label = { Text("Tên danh sách", color = AccentIceBlue.copy(alpha = 0.7f)) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AccentIceBlue,
                        unfocusedBorderColor = Color(0xFF2C3149),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedContainerColor = Color(0xFF1B1E2E),
                        unfocusedContainerColor = Color(0xFF1B1E2E)
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newPlaylistName.isNotBlank()) {
                            viewModel.createPlaylist(newPlaylistName.trim())
                            showCreateDialog = false
                            newPlaylistName = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MusicMagenta)
                ) {
                    Text("Tạo", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showCreateDialog = false
                        newPlaylistName = ""
                    }
                ) {
                    Text("Hủy", color = Color.White)
                }
            },
            containerColor = Color(0xFF131722),
            titleContentColor = Color.White,
            textContentColor = Color(0xFFBAC7DB)
        )
    }
}
