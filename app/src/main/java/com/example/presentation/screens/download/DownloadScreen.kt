package com.example.presentation.screens.download

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.domain.model.DownloadItem
import com.example.ui.theme.MusicMagenta
import com.example.ui.theme.AccentIceBlue
import com.example.ui.theme.MusicPurple

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DownloadScreen(
    viewModel: DownloadViewModel,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    val downloadHistory by viewModel.downloadHistory.collectAsState()

    var searchQuery by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = "Tải nhạc từ Jamendo 🎵",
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
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = 1.dp,
                            brush = Brush.horizontalGradient(
                                colors = listOf(MusicMagenta.copy(alpha = 0.2f), AccentIceBlue.copy(alpha = 0.2f))
                            ),
                            shape = RoundedCornerShape(20.dp)
                        ),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFF131722).copy(alpha = 0.7f)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(
                            text = "Tìm bài hát (Creative Commons, Miễn phí) ⚡",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold
                            ),
                            color = Color.White
                        )

                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            label = { Text("Tên bài hát hoặc nghệ sĩ", color = AccentIceBlue.copy(alpha = 0.7f)) },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Tìm kiếm", tint = AccentIceBlue) },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Text("Xóa", color = MusicMagenta, fontWeight = FontWeight.Bold)
                                    }
                                }
                            },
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
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("search_query_input")
                        )

                        Button(
                            onClick = { viewModel.searchTracks(searchQuery) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .shadow(6.dp, RoundedCornerShape(12.dp))
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(MusicMagenta, AccentIceBlue)
                                    ),
                                    RoundedCornerShape(12.dp)
                                )
                                .testTag("search_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.Transparent,
                                contentColor = Color.White
                            )
                        ) {
                            Text("Tìm kiếm", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        }
                    }
                }
            }

            item {
                when (val state = uiState) {
                    is DownloadUiState.Idle -> {
                        // Giữ khoảng trống sạch sẽ khi nhàn rỗi
                    }
                    is DownloadUiState.Searching -> {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF131722).copy(alpha = 0.5f))
                        ) {
                            Row(
                                modifier = Modifier.padding(20.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(24.dp), color = AccentIceBlue)
                                Spacer(modifier = Modifier.width(16.dp))
                                Text("Đang tìm bài hát trên Jamendo...", color = Color.White)
                            }
                        }
                    }
                    is DownloadUiState.Results -> {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            state.items.forEach { trackItem ->
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, Color(0xFF2C3149), RoundedCornerShape(14.dp)),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(containerColor = Color(0xFF131722).copy(alpha = 0.4f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                                    ) {
                                        AsyncImage(
                                            model = trackItem.thumbnail,
                                            contentDescription = "Cover Preview",
                                            modifier = Modifier
                                                .size(56.dp)
                                                .clip(RoundedCornerShape(10.dp)),
                                            contentScale = ContentScale.Crop
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(text = trackItem.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = Color.White, maxLines = 1)
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(text = trackItem.artist, style = MaterialTheme.typography.bodySmall, color = Color(0xFFBAC7DB).copy(alpha = 0.8f), maxLines = 1)
                                        }
                                        IconButton(
                                            onClick = { viewModel.startDownload(trackItem) },
                                            modifier = Modifier.testTag("download_button_${trackItem.id}")
                                        ) {
                                            Icon(Icons.Default.Download, contentDescription = "Tải bài nhạc", tint = AccentIceBlue)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    is DownloadUiState.Downloading -> {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, AccentIceBlue.copy(alpha = 0.4f), RoundedCornerShape(16.dp)),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF131722).copy(alpha = 0.8f))
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(text = "Đang tải nhạc...", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = AccentIceBlue)
                                Text(text = state.item.title, style = MaterialTheme.typography.bodyMedium, color = Color.White, maxLines = 1)
                                LinearProgressIndicator(
                                    progress = { state.progress.toFloat() / 100f },
                                    color = MusicMagenta,
                                    trackColor = Color(0xFF21273D),
                                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp))
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(text = "Định dạng: ${state.item.fileType}", style = MaterialTheme.typography.labelSmall, color = Color(0xFFBAC7DB).copy(alpha = 0.6f))
                                    Text(text = "${state.progress}%", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = MusicMagenta)
                                }
                            }
                        }
                    }
                    is DownloadUiState.Done -> {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MusicMagenta.copy(alpha = 0.4f), RoundedCornerShape(16.dp)),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = Color(0xFF131722).copy(alpha = 0.8f)
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(text = "Tải thành công! 🎉", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = AccentIceBlue)
                                Text(text = state.item.title, style = MaterialTheme.typography.bodySmall, color = Color.White, maxLines = 1)
                                Spacer(modifier = Modifier.height(4.dp))
                                Button(
                                    onClick = { viewModel.resetState() },
                                    colors = ButtonDefaults.buttonColors(containerColor = MusicMagenta)
                                ) {
                                    Text("Tìm bài khác", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                    is DownloadUiState.Error -> {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, Color(0xFFE53935).copy(alpha = 0.4f), RoundedCornerShape(16.dp)),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = Color(0xFF331314)
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(Icons.Default.Info, contentDescription = "Error Logo", tint = Color(0xFFE53935))
                                Text(text = state.message, color = Color.White)
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = "Lịch sử tải về từ thiết bị 💾",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    modifier = Modifier.padding(top = 10.dp)
                )
            }

            if (downloadHistory.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Chưa có bài tải về nào", style = MaterialTheme.typography.bodyMedium, color = Color(0xFFBAC7DB).copy(alpha = 0.5f))
                    }
                }
            } else {
                items(downloadHistory) { history ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, Color(0xFF2C3149).copy(alpha = 0.5f), RoundedCornerShape(12.dp)),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF131722).copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AsyncImage(
                                model = history.thumbnail,
                                contentDescription = "Cover Image Art",
                                modifier = Modifier
                                    .size(50.dp)
                                    .clip(RoundedCornerShape(8.dp)),
                                contentScale = ContentScale.Crop
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = history.title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = Color.White, maxLines = 1)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(text = "Định dạng: ${history.fileType} • Done", style = MaterialTheme.typography.labelSmall, color = AccentIceBlue)
                            }
                        }
                    }
                }
            }
        }
    }
}
