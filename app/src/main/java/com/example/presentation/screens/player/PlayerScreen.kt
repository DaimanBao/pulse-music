package com.example.presentation.screens.player

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.domain.model.Song
import java.util.Locale

@Composable
fun PlayerScreen(
    viewModel: PlayerViewModel,
    onMinimize: () -> Unit,
    onFavoriteToggle: (Song) -> Unit,
    modifier: Modifier = Modifier
) {
    val currentSong by viewModel.currentSong.collectAsState()
    val isPlaying by viewModel.isPlaying.collectAsState()
    val currentPosition by viewModel.currentPosition.collectAsState()
    val duration by viewModel.duration.collectAsState()

    val scrollState = rememberScrollState()

    // Định nghĩa mã màu sắc nghệ thuật theo chủ đề Music Universe
    val darkBg = Color(0xFF0A0C14)
    val lightText = Color(0xFFFFFFFF)
    val accentBlue = Color(0xFF00E5FF)       // Xanh Neon lôi cuốn
    val darkIndigo = Color(0xFF011627)
    val mutedText = Color(0xFFBAC7DB)
    val cardBg = Color(0xFF131722)            // Màu nền Card tối huyền bí
    val magentaAccent = Color(0xFFFF2D7A)     // Mã màu hồng neon chủ đạo đại diện cho nhịp điệu

    val eqSettings by viewModel.equalizerSettings.collectAsState()
    val context = androidx.compose.ui.platform.LocalContext.current

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF131525), // Ánh tím không gian thanh lịch
                        Color(0xFF06070B)  // Nền obsidian sâu thẳm
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(scrollState)
        ) {
            // Phần đầu màn hình ứng dụng chứa nút thu nhỏ, tiêu đề và chỉnh âm Equalizer nhanh
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onMinimize,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = "Thu nhỏ trình phát",
                        tint = lightText,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "PLAYING FROM PLAYLIST",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 1.sp,
                            color = mutedText.copy(alpha = 0.7f)
                        )
                    )
                    Text(
                        text = "Pulse Music ⚡",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = lightText
                        )
                    )
                }

                IconButton(
                    onClick = {
                        viewModel.toggleEqualizer()
                        val message = if (eqSettings.isEnabled) "Đã tắt bộ lọc âm thanh Equalizer" else "Đã bật bộ lọc âm thanh Equalizer"
                        android.widget.Toast.makeText(context, message, android.widget.Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.Equalizer,
                        contentDescription = "Bật tắt Equalizer nhanh",
                        tint = if (eqSettings.isEnabled) accentBlue else lightText.copy(alpha = 0.5f)
                    )
                }
            }

            // Vùng nội dung chính hiển thị ảnh bìa Album, tiêu đề bài hát và hiệu ứng sóng âm
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 32.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                if (currentSong == null) {
                    // Trạng thái giao diện khi chưa chọn bài hát nào để phát
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .shadow(16.dp, RoundedCornerShape(32.dp))
                            .clip(RoundedCornerShape(32.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(Color(0xFF4A5568), Color(0xFF2D3748))
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.MusicNote,
                                contentDescription = "Logo",
                                tint = accentBlue,
                                modifier = Modifier.size(72.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                "Chưa phát bài nào",
                                color = lightText,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                } else {
                    val song = currentSong!!
                    // Khung container hiển thị ảnh bìa nổi bật nghệ thuật
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .padding(bottom = 24.dp)
                    ) {
                        // Thiết lập phần đổ bóng sâu 3D mềm mại làm nổi bật đĩa nhạc
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .shadow(24.dp, RoundedCornerShape(32.dp))
                                .clip(RoundedCornerShape(32.dp))
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(Color(0xFF4A5568), Color(0xFF2D3748))
                                    )
                                )
                        ) {
                            if (song.albumArtUri != null && song.albumArtUri!!.isNotEmpty()) {
                                AsyncImage(
                                    model = song.albumArtUri,
                                    contentDescription = "Cover Lớn",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                // Đường nét trang trí tối giản, nghệ thuật khi không tìm thấy ảnh bìa
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(128.dp)
                                            .background(Color.White.copy(alpha = 0.05f), CircleShape)
                                    )
                                    Icon(
                                        imageVector = Icons.Default.MusicNote,
                                        contentDescription = "Placeholder Note",
                                        tint = accentBlue.copy(alpha = 0.4f),
                                        modifier = Modifier.size(64.dp)
                                    )
                                }
                            }
                        }
 
                        // Biểu tượng nổi nhỏ trang trí ở góc dưới ảnh bìa thêm tính chất hiện đại
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .offset(x = 8.dp, y = 8.dp)
                                .size(48.dp)
                                .shadow(8.dp, RoundedCornerShape(16.dp))
                                .clip(RoundedCornerShape(16.dp))
                                .background(accentBlue),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.MusicNote,
                                contentDescription = "Music badge",
                                tint = darkIndigo,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
 
                    Spacer(modifier = Modifier.height(16.dp))
 
                    // Phần thể hiện tên bài hát và tên nghệ sĩ
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = song.title,
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.5).sp,
                                color = lightText
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = song.artist,
                            style = MaterialTheme.typography.titleMedium.copy(
                                color = mutedText,
                                fontWeight = FontWeight.Normal
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))
 
                    // Trình trực quan hóa sóng âm thanh sinh động khi nhạc đang phát
                    AudioWaveformVisualizer(
                        isPlaying = isPlaying,
                        activeColor = magentaAccent,
                        accentColor = accentBlue,
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .padding(vertical = 4.dp)
                    )
 
                    Spacer(modifier = Modifier.height(20.dp))
 
                    // Thanh trượt tiến trình phát nhạc (SeekBar) cùng mốc thời lượng
                    val resolvedDuration = if (duration > 0) duration else 180000L
                    val rawProgress = currentPosition.toFloat() / resolvedDuration.toFloat()
                    val progress = rawProgress.coerceIn(0f, 1f)

                    Column(modifier = Modifier.fillMaxWidth()) {
                        Slider(
                            value = progress,
                            onValueChange = { newProgress ->
                                val targetPosition = (newProgress * resolvedDuration).toLong()
                                viewModel.seekTo(targetPosition)
                            },
                            colors = SliderDefaults.colors(
                                thumbColor = magentaAccent,
                                activeTrackColor = magentaAccent,
                                inactiveTrackColor = Color.White.copy(alpha = 0.12f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = formatTime(currentPosition),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Medium,
                                    color = mutedText
                                )
                            )
                            Text(
                                text = formatTime(resolvedDuration),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Medium,
                                    color = mutedText
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // Bảng điều khiển chính của trình phát (Yêu thích, Lùi, Phát/Tạm dừng, Tiếp theo, Điệu lặp)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Nút yêu thích bài hát (Thả tim)
                        IconButton(onClick = { onFavoriteToggle(song) }) {
                            Icon(
                                imageVector = if (song.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                contentDescription = "Yêu thích",
                                tint = if (song.isFavorite) Color(0xFFFF5E5E) else mutedText,
                                modifier = Modifier.size(28.dp)
                            )
                        }
 
                        // Nhóm nút điều khiển nhạc chuyển tiếp bài
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            IconButton(
                                onClick = { viewModel.previous() },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SkipPrevious,
                                    contentDescription = "Trở lại bài trước",
                                    tint = lightText,
                                    modifier = Modifier.size(36.dp)
                                )
                            }
 
                            // Nút Phát / Tạm dừng siêu lớn cao cấp với hiệu ứng đổ bóng màu Gradient nổi bật
                            Box(
                                modifier = Modifier
                                    .size(76.dp)
                                    .shadow(
                                        elevation = 12.dp,
                                        shape = RoundedCornerShape(28.dp),
                                        clip = false,
                                        ambientColor = magentaAccent.copy(alpha = 0.4f),
                                        spotColor = accentBlue.copy(alpha = 0.4f)
                                    )
                                    .clip(RoundedCornerShape(28.dp))
                                    .background(
                                        Brush.linearGradient(
                                            colors = listOf(magentaAccent, accentBlue)
                                        )
                                    )
                                    .clickable { viewModel.togglePlayPause() }
                                    .testTag("player_play_pause_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = if (isPlaying) "Tạm dừng" else "Tiếp tục",
                                    tint = darkIndigo,
                                    modifier = Modifier.size(36.dp)
                                )
                            }
 
                            IconButton(
                                onClick = { viewModel.next() },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SkipNext,
                                    contentDescription = "Bài tiếp theo",
                                    tint = lightText,
                                    modifier = Modifier.size(36.dp)
                                )
                            }
                        }
 
                        // Chế độ lặp nhạc mặc định của ứng dụng
                        IconButton(onClick = { /* Loop behavior template */ }) {
                            Icon(
                                imageVector = Icons.Default.Repeat,
                                contentDescription = "Lặp bài hát",
                                tint = accentBlue,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))
 
                    // Khung xem trước thông tin bài hát tiếp theo - "Up Next"
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = cardBg)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color.White.copy(alpha = 0.05f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.MusicNote,
                                        contentDescription = "Up next placeholder icon",
                                        tint = mutedText,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Up next",
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontWeight = FontWeight.Medium,
                                            color = mutedText
                                        )
                                    )
                                    Text(
                                        text = "Chế độ phát tự động hoặc bài tiếp",
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = lightText
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowRight,
                                contentDescription = "Xem tiếp",
                                tint = mutedText,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun formatTime(ms: Long): String {
    val totalSeconds = ms / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return String.format(Locale.US, "%d:%02d", minutes, seconds)
}

@Composable
fun AudioWaveformVisualizer(
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    barCount: Int = 18,
    maxBarHeight: Int = 40,
    activeColor: Color = Color(0xFFFF2D7A),
    accentColor: Color = Color(0xFF00E5FF)
) {
    val transition = rememberInfiniteTransition(label = "WaveformTransition")

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val random = remember { java.util.Random(42) }
        for (i in 0 until barCount) {
            val duration = remember(i) { 500 + random.nextInt(600) }
            val delay = remember(i) { random.nextInt(250) }

            val heightFraction: Float by if (isPlaying) {
                transition.animateFloat(
                    initialValue = 0.15f,
                    targetValue = 1.0f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = duration, delayMillis = delay, easing = FastOutSlowInEasing),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "WaveBar$i"
                )
            } else {
                remember { mutableStateOf(0.12f) }
            }

            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height((heightFraction * maxBarHeight).dp)
                    .background(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                activeColor,
                                accentColor
                            )
                        ),
                        shape = CircleShape
                    )
            )
        }
    }
}
