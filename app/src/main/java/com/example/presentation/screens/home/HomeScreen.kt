package com.example.presentation.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.MusicNote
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.domain.model.Song
import com.example.presentation.ui.components.SongItem
import com.example.ui.theme.MusicMagenta
import com.example.ui.theme.AccentIceBlue
import com.example.ui.theme.MusicPurple

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onSongPlay: (List<Song>, Int) -> Unit,
    onNavigateToEqualizer: () -> Unit,
    onNavigateToDownload: () -> Unit,
    onNavigateToProfile: () -> Unit,
    onAddToPlaylist: (Song) -> Unit,
    onFavoriteToggle: (Song) -> Unit,
    modifier: Modifier = Modifier
) {
    val localSongs by viewModel.localSongs.collectAsState()
    val recentSongs by viewModel.recentSongs.collectAsState()
    val lastPlayed by viewModel.lastPlayed.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.loadHistory()
    }

    // Gradient dọc ngoài rìa thể hiện không gian âm nhạc huyền bí (Music Universe)
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0F111E), // Màu xanh tím không gian
                        Color(0xFF06070B)  // Màu đen obsidian tinh khiết
                    )
                )
            )
            .padding(bottom = 16.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 26.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    // Tiêu đề ứng dụng sử dụng công nghệ Masking Gradient Neon rực rỡ
                    Text(
                        text = "Pulse Music 🎵",
                        fontWeight = FontWeight.ExtraBold,
                        style = MaterialTheme.typography.headlineMedium.copy(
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
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "Khơi nguồn nhịp sống âm nhạc",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.Medium
                        ),
                        color = Color(0xFFBAC7DB).copy(alpha = 0.7f)
                    )
                }
                
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = onNavigateToEqualizer,
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = Color(0xFF1E2130),
                            contentColor = AccentIceBlue
                        ),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(Icons.Default.Equalizer, contentDescription = "Equalizer dashboard link", modifier = Modifier.size(20.dp))
                    }
                    IconButton(
                        onClick = onNavigateToDownload,
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = Color(0xFF1E2130),
                            contentColor = MusicMagenta
                        ),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(Icons.Default.Download, contentDescription = "Youtube download link", modifier = Modifier.size(20.dp))
                    }
                    IconButton(
                        onClick = onNavigateToProfile,
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = Color(0xFF1E2130),
                            contentColor = Color.White
                        ),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(Icons.Default.Cloud, contentDescription = "Profile cloud sync link", modifier = Modifier.size(20.dp))
                    }
                }
            }
        }

        lastPlayed?.let { history ->
            item {
                val resumeCardBorder = Brush.linearGradient(
                    colors = listOf(MusicMagenta.copy(alpha = 0.5f), MusicPurple.copy(alpha = 0.5f))
                )

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .shadow(
                            elevation = 12.dp,
                            shape = RoundedCornerShape(20.dp),
                            clip = false,
                            ambientColor = MusicMagenta.copy(alpha = 0.25f),
                            spotColor = MusicPurple.copy(alpha = 0.25f)
                        )
                        .border(
                            width = 1.3.dp,
                            brush = resumeCardBorder,
                            shape = RoundedCornerShape(20.dp)
                        ),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFF1A1C29).copy(alpha = 0.8f) // Nền thẻ bo góc mờ ảo quyến rũ
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF0F111E)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (history.song.albumArtUri != null && history.song.albumArtUri.isNotEmpty()) {
                                AsyncImage(
                                    model = history.song.albumArtUri,
                                    contentDescription = "Cover Art",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.MusicNote,
                                    contentDescription = "Song Placeholder Default",
                                    tint = MusicMagenta,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(16.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .background(MusicMagenta.copy(alpha = 0.2f), RoundedCornerShape(6.dp))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        "NGHE TIẾP BÀI HÁT DỞ 🎧",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 9.sp,
                                        color = MusicMagenta
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                history.song.title,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold
                                ),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                history.song.artist,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFFBAC7DB).copy(alpha = 0.8f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        IconButton(
                            onClick = { onSongPlay(listOf(history.song), 0) },
                            colors = IconButtonDefaults.iconButtonColors(
                                containerColor = MusicMagenta,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .size(48.dp)
                                .shadow(8.dp, CircleShape)
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = "Play Button Detail", modifier = Modifier.size(28.dp))
                        }
                    }
                }
            }
        }

        if (recentSongs.isNotEmpty()) {
            item {
                Text(
                    text = "Gần đây gần nhất",
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = Color.White,
                    modifier = Modifier.padding(start = 20.dp, top = 24.dp, bottom = 12.dp)
                )
            }
            item {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(recentSongs) { song ->
                        val recentCardBorder = Brush.verticalGradient(
                            colors = listOf(Color.White.copy(alpha = 0.15f), Color.Transparent)
                        )

                        Card(
                            modifier = Modifier
                                .width(136.dp)
                                .clickable { onSongPlay(recentSongs, recentSongs.indexOf(song)) }
                                .border(1.dp, recentCardBorder, RoundedCornerShape(16.dp)),
                            colors = CardDefaults.cardColors(
                                containerColor = Color(0xFF131622).copy(alpha = 0.5f)
                            ),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(116.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0xFF0F111E)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (song.albumArtUri != null && song.albumArtUri.isNotEmpty()) {
                                        AsyncImage(
                                            model = song.albumArtUri,
                                            contentDescription = "Cover Image Art",
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Crop
                                        )
                                    } else {
                                        Icon(
                                            Icons.Default.MusicNote, 
                                            contentDescription = "Cover Placeholder Default", 
                                            tint = AccentIceBlue,
                                            modifier = Modifier.size(36.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    song.title,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    song.artist,
                                    fontSize = 12.sp,
                                    color = Color(0xFFBAC7DB).copy(alpha = 0.75f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "Danh sách bài hát 🎶",
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                color = Color.White,
                modifier = Modifier.padding(start = 20.dp, top = 28.dp, bottom = 12.dp)
            )
        }

        if (localSongs.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(40.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.MusicNote, contentDescription = null, tint = AccentIceBlue.copy(alpha = 0.3f), modifier = Modifier.size(48.dp))
                        Text(
                            "Không tìm thấy bài hát nào trên thiết bị",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFBAC7DB).copy(alpha = 0.6f)
                        )
                    }
                }
            }
        } else {
            items(localSongs) { song ->
                SongItem(
                    song = song,
                    onSongClick = { onSongPlay(localSongs, localSongs.indexOf(song)) },
                    onFavoriteClick = { onFavoriteToggle(song) },
                    onDeleteClick = { viewModel.deleteSong(song.id) },
                    onAddToPlaylistClick = { onAddToPlaylist(song) }
                )
            }
        }
    }
}
