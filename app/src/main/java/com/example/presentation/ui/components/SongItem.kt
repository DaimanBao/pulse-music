package com.example.presentation.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.domain.model.Song
import com.example.ui.theme.MusicMagenta
import com.example.ui.theme.AccentIceBlue

@Composable
fun SongItem(
    song: Song,
    onSongClick: () -> Unit,
    onFavoriteClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onAddToPlaylistClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showMenu by remember { mutableStateOf(false) }

    // Viền Gradient phong cách Cyberpunk cuốn hút
    val borderBrush = Brush.linearGradient(
        colors = listOf(
            MusicMagenta.copy(alpha = 0.5f),
            AccentIceBlue.copy(alpha = 0.5f)
        )
    )

    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp, horizontal = 16.dp)
            .testTag("song_item_${song.id}")
            .shadow(
                elevation = 4.dp, 
                shape = RoundedCornerShape(16.dp), 
                clip = false,
                ambientColor = MusicMagenta.copy(alpha = 0.1f),
                spotColor = AccentIceBlue.copy(alpha = 0.12f)
            )
            .border(
                width = 1.dp,
                brush = borderBrush,
                shape = RoundedCornerShape(16.dp)
            ),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF13161F).copy(alpha = 0.75f) // Phong cách phủ mờ glassmorphic quyến rũ
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onSongClick() }
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Khung ảnh bìa album bo tròn nghệ thuật kết hợp hiệu ứng gradient chìm bóng
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xFF202535), Color(0xFF0F111A))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (song.albumArtUri != null && song.albumArtUri.isNotEmpty()) {
                    AsyncImage(
                        model = song.albumArtUri,
                        contentDescription = "Cover Image",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.MusicNote,
                        contentDescription = "Musical Note Placeholder Icon",
                        tint = AccentIceBlue,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(16.dp))
 
            // Khu vực hiển thị tên bài hát cùng thông tin nghệ sĩ trình bày
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = song.title,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        letterSpacing = 0.25.sp
                    ),
                    color = Color.White,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = song.artist,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFBAC7DB).copy(alpha = 0.85f),
                    maxLines = 1
                )
            }

            // Thanh chứa các thao tác nhanh (Yêu thích và nút Tùy chọn Menu)
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onFavoriteClick) {
                    Icon(
                        imageVector = if (song.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = "Favorite Toggle Switch Icon",
                        tint = if (song.isFavorite) MusicMagenta else Color(0xFFBAC7DB).copy(alpha = 0.6f),
                        modifier = Modifier.size(24.dp)
                    )
                }
                
                Box {
                    IconButton(onClick = { showMenu = true }) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "More Vert Option Trigger",
                            tint = Color(0xFFBAC7DB).copy(alpha = 0.7f)
                        )
                    }
                    
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false },
                        modifier = Modifier.background(Color(0xFF1B1F2D))
                    ) {
                        DropdownMenuItem(
                            text = { Text("Thêm vào danh sách phát", color = Color.White) },
                            onClick = {
                                showMenu = false
                                onAddToPlaylistClick()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Xóa bài này", color = MusicMagenta) },
                            onClick = {
                                showMenu = false
                                onDeleteClick()
                            }
                        )
                    }
                }
            }
        }
    }
}
