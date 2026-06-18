package com.example.presentation.screens.playlist

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FeaturedPlayList
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.domain.model.Song
import com.example.presentation.ui.components.SongItem
import com.example.ui.theme.MusicMagenta
import com.example.ui.theme.AccentIceBlue
import com.example.ui.theme.MusicPurple

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistScreen(
    playlistId: Long,
    viewModel: PlaylistViewModel,
    onBackClick: () -> Unit,
    onSongPlay: (List<Song>, Int) -> Unit,
    onFavoriteToggle: (Song) -> Unit,
    modifier: Modifier = Modifier
) {
    val playlist by viewModel.getPlaylist(playlistId).collectAsState()
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = playlist?.name ?: "Danh sách phát",
                        fontWeight = FontWeight.ExtraBold,
                        style = MaterialTheme.typography.titleLarge.copy(
                            letterSpacing = (-0.5).sp
                        ),
                        modifier = Modifier
                            .graphicsLayer(alpha = 0.99f)
                            .drawWithCache {
                                val brush = Brush.horizontalGradient(
                                    colors = listOf(MusicMagenta, AccentIceBlue)
                                )
                                onDrawWithContent {
                                    drawContent()
                                    drawRect(brush, blendMode = BlendMode.SrcAtop)
                                }
                            }
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Trở lại", tint = Color.White)
                    }
                },
                actions = {
                    if (playlist != null) {
                        IconButton(onClick = { showDeleteConfirmDialog = true }) {
                            Icon(Icons.Default.Delete, contentDescription = "Xóa danh sách phát", tint = MusicMagenta)
                        }
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = Color.Transparent
                )
            )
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
        if (showDeleteConfirmDialog) {
            AlertDialog(
                onDismissRequest = { showDeleteConfirmDialog = false },
                title = { Text("Xóa danh sách phát? 🗑️", fontWeight = FontWeight.Bold, color = Color.White) },
                text = { Text("Bạn có chắc chắn muốn xóa danh sách phát này không? Thao tác này không thể hoàn tác.", color = Color(0xFFBAC7DB)) },
                confirmButton = {
                    Button(
                        onClick = {
                            showDeleteConfirmDialog = false
                            viewModel.deletePlaylist(playlistId)
                            onBackClick()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MusicMagenta)
                    ) {
                        Text("Xóa", fontWeight = FontWeight.Bold, color = Color.White)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDeleteConfirmDialog = false }) {
                        Text("Hủy", color = Color.White)
                    }
                },
                containerColor = Color(0xFF131722),
                titleContentColor = Color.White,
                textContentColor = Color(0xFFBAC7DB)
            )
        }

        val currentPlaylist = playlist
        if (currentPlaylist == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = AccentIceBlue)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        val coverUri = currentPlaylist.coverUri ?: currentPlaylist.songs.firstOrNull()?.albumArtUri
                        if (coverUri != null && coverUri.isNotEmpty()) {
                            AsyncImage(
                                model = coverUri,
                                contentDescription = "Cover Lớn",
                                modifier = Modifier
                                    .size(190.dp)
                                    .shadow(
                                        elevation = 16.dp,
                                        shape = RoundedCornerShape(20.dp),
                                        clip = false,
                                        ambientColor = MusicMagenta.copy(alpha = 0.3f),
                                        spotColor = AccentIceBlue.copy(alpha = 0.3f)
                                    )
                                    .clip(RoundedCornerShape(20.dp)),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            val placeholderBrush = Brush.linearGradient(
                                colors = listOf(MusicMagenta.copy(alpha = 0.2f), MusicPurple.copy(alpha = 0.2f))
                            )
                            Box(
                                modifier = Modifier
                                    .size(190.dp)
                                    .shadow(
                                        elevation = 16.dp,
                                        shape = RoundedCornerShape(20.dp),
                                        clip = false,
                                        ambientColor = MusicMagenta.copy(alpha = 0.3f),
                                        spotColor = AccentIceBlue.copy(alpha = 0.3f)
                                    )
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(placeholderBrush),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.FeaturedPlayList,
                                    contentDescription = "Cover Lớn Placeholder",
                                    tint = AccentIceBlue,
                                    modifier = Modifier.size(76.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        Text(
                            text = currentPlaylist.name,
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = Color.White
                        )

                        Spacer(modifier = Modifier.height(2.dp))

                        Text(
                            text = "${currentPlaylist.songs.size} bài hát",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFBAC7DB).copy(alpha = 0.8f)
                        )

                        Spacer(modifier = Modifier.height(20.dp))

                        if (currentPlaylist.songs.isNotEmpty()) {
                            Button(
                                onClick = { onSongPlay(currentPlaylist.songs, 0) },
                                modifier = Modifier
                                    .width(190.dp)
                                    .shadow(6.dp, RoundedCornerShape(12.dp))
                                    .background(
                                        Brush.linearGradient(
                                            colors = listOf(MusicMagenta, AccentIceBlue)
                                        ),
                                        RoundedCornerShape(12.dp)
                                    ),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.Transparent,
                                    contentColor = Color.White
                                )
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = "Phát tất cả")
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Phát tất cả", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                if (currentPlaylist.songs.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(40.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "Danh sách phát này đang trống",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFFBAC7DB).copy(alpha = 0.6f)
                            )
                        }
                    }
                } else {
                    items(currentPlaylist.songs) { song ->
                        SongItem(
                            song = song,
                            onSongClick = { onSongPlay(currentPlaylist.songs, currentPlaylist.songs.indexOf(song)) },
                            onFavoriteClick = { onFavoriteToggle(song) },
                            onDeleteClick = { viewModel.removeSong(playlistId, song.id) },
                            onAddToPlaylistClick = { /* Inside playlist screen */ }
                        )
                    }
                }
            }
        }
    }
}
