package com.example.presentation.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FeaturedPlayList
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.domain.model.Playlist
import com.example.ui.theme.MusicMagenta
import com.example.ui.theme.AccentIceBlue

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PlaylistCard(
    playlist: Playlist,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Viền Gradient mỏng nhẹ quyến rũ
    val borderBrush = Brush.linearGradient(
        colors = listOf(
            MusicMagenta.copy(alpha = 0.4f),
            AccentIceBlue.copy(alpha = 0.4f)
        )
    )

    Card(
        modifier = modifier
            .width(160.dp)
            .padding(6.dp)
            .testTag("playlist_card_${playlist.id}")
            .shadow(
                elevation = 6.dp,
                shape = RoundedCornerShape(20.dp),
                clip = false,
                ambientColor = MusicMagenta.copy(alpha = 0.08f),
                spotColor = AccentIceBlue.copy(alpha = 0.1f)
            )
            .border(
                width = 1.dp,
                brush = borderBrush,
                shape = RoundedCornerShape(20.dp)
            ),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF13161F).copy(alpha = 0.8f)
        ),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(
            modifier = Modifier
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = onLongClick
                )
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            val coverUri = playlist.coverUri ?: playlist.songs.firstOrNull()?.albumArtUri
            if (coverUri != null && coverUri.isNotEmpty()) {
                AsyncImage(
                    model = coverUri,
                    contentDescription = "Playlist Cover",
                    modifier = Modifier
                        .size(120.dp)
                        .clip(RoundedCornerShape(14.dp)),
                    contentScale = ContentScale.Crop
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(120.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.sweepGradient(
                                colors = listOf(MusicMagenta.copy(alpha = 0.15f), AccentIceBlue.copy(alpha = 0.15f), MusicMagenta.copy(alpha = 0.15f))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.FeaturedPlayList,
                        contentDescription = "Playlist Icon Default",
                        tint = AccentIceBlue,
                        modifier = Modifier.size(44.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = playlist.name,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold
                ),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = "${playlist.songs.size} bài hát",
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFFBAC7DB).copy(alpha = 0.75f),
                maxLines = 1
            )
        }
    }
}
