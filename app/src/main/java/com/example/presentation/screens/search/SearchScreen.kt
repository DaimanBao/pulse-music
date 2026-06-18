package com.example.presentation.screens.search

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicNone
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.domain.model.Song
import com.example.presentation.ui.components.SongItem
import com.example.ui.theme.MusicMagenta
import com.example.ui.theme.AccentIceBlue
import com.example.ui.theme.MusicPurple
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    viewModel: SearchViewModel,
    onSongPlay: (List<Song>, Int) -> Unit,
    onAddToPlaylist: (Song) -> Unit,
    onFavoriteToggle: (Song) -> Unit,
    modifier: Modifier = Modifier
) {
    val searchQuery by viewModel.searchQuery.collectAsState()
    val searchUiState by viewModel.searchUiState.collectAsState()
    val recognizeUiState by viewModel.recognizeUiState.collectAsState()

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var isRecording by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            isRecording = true
        } else {
            Log.e("SearchScreen", "Audio record permission denied")
        }
    }

    Scaffold(
        topBar = {
            // Elegant center-aligned translucent Header Bar
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = "Tìm kiếm bài hát 🔍",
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
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp)
            ) {
                // Glow search bar row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val textBorderBrush = Brush.horizontalGradient(
                        colors = listOf(MusicMagenta.copy(alpha = 0.4f), AccentIceBlue.copy(alpha = 0.4f))
                    )

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { viewModel.onSearchQueryChanged(it) },
                        placeholder = { Text("Tìm kiếm theo tên hoặc ca sĩ...", color = Color(0xFFBAC7DB).copy(alpha = 0.5f)) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search icon", tint = AccentIceBlue) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AccentIceBlue,
                            unfocusedBorderColor = Color(0xFF202330),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedContainerColor = Color(0xFF131622).copy(alpha = 0.8f),
                            unfocusedContainerColor = Color(0xFF131622).copy(alpha = 0.4f)
                        ),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("search_field")
                    )

                    // Big glowing mic record button
                    IconButton(
                        onClick = {
                            val holdsPermission = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED

                            if (holdsPermission) {
                                isRecording = true
                            } else {
                                permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = Color(0xFF1E2130),
                            contentColor = MusicMagenta
                        ),
                        modifier = Modifier
                            .size(52.dp)
                            .shadow(
                                elevation = 4.dp,
                                shape = RoundedCornerShape(16.dp),
                                clip = false,
                                ambientColor = MusicMagenta.copy(alpha = 0.3f),
                                spotColor = AccentIceBlue.copy(alpha = 0.3f)
                            )
                            .border(1.dp, textBorderBrush, RoundedCornerShape(16.dp))
                            .testTag("acr_recognize_button")
                    ) {
                        Icon(Icons.Default.Mic, contentDescription = "Nhận diện bài hát", modifier = Modifier.size(24.dp))
                    }
                }

                when (val state = searchUiState) {
                    is SearchUiState.Idle -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "Nhập từ khóa hoặc chạm vào biểu tượng Microphone để nhận diện giai điệu đang phát quanh bạn ✨",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFFBAC7DB).copy(alpha = 0.6f),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                modifier = Modifier.padding(32.dp)
                            )
                        }
                    }
                    is SearchUiState.Searching -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = MusicMagenta)
                        }
                    }
                    is SearchUiState.Success -> {
                        if (state.songs.isEmpty()) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Không tìm thấy kết quả nào phù hợp", color = Color(0xFFBAC7DB).copy(alpha = 0.6f))
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(vertical = 8.dp)
                            ) {
                                items(state.songs) { song ->
                                    SongItem(
                                        song = song,
                                        onSongClick = { onSongPlay(state.songs, state.songs.indexOf(song)) },
                                        onFavoriteClick = { onFavoriteToggle(song) },
                                        onDeleteClick = { viewModel.deleteSong(song.id) },
                                        onAddToPlaylistClick = { onAddToPlaylist(song) }
                                    )
                                }
                            }
                        }
                    }
                    is SearchUiState.Error -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = state.message, color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }

            if (isRecording) {
                ACRRecordingOverlay(
                    uiState = recognizeUiState,
                    onDismiss = {
                        isRecording = false
                        viewModel.resetRecognizeState()
                    },
                    onStartRecording = {
                        scope.launch {
                            viewModel.setRecordingState()
                            val audioBytes = captureMicrophoneAudio(16000)
                            if (audioBytes != null && audioBytes.isNotEmpty()) {
                                viewModel.identifySong(audioBytes)
                            } else {
                                Log.e("SearchScreen", "Audio capture returned empty data")
                            }
                        }
                    }
                )
            }
        }
    }
}

private fun addWavHeader(pcmBytes: ByteArray, sampleRate: Int): ByteArray {
    val header = ByteArray(44)
    val totalDataLen = pcmBytes.size + 36
    val bitrate = sampleRate * 1 * 2 // 1 channel * 16-bit = 2 bytes per sample

    header[0] = 'R'.code.toByte()     // RIFF
    header[1] = 'I'.code.toByte()
    header[2] = 'F'.code.toByte()
    header[3] = 'F'.code.toByte()
    header[4] = (totalDataLen and 0xff).toByte()
    header[5] = ((totalDataLen shr 8) and 0xff).toByte()
    header[6] = ((totalDataLen shr 16) and 0xff).toByte()
    header[7] = ((totalDataLen shr 24) and 0xff).toByte()
    header[8] = 'W'.code.toByte()     // WAVE
    header[9] = 'A'.code.toByte()
    header[10] = 'V'.code.toByte()
    header[11] = 'E'.code.toByte()
    header[12] = 'f'.code.toByte()    // 'fmt ' chunk
    header[13] = 'm'.code.toByte()
    header[14] = 't'.code.toByte()
    header[15] = ' '.code.toByte()
    header[16] = 16                   // size of 'fmt' chunk (4 bytes)
    header[17] = 0
    header[18] = 0
    header[19] = 0
    header[20] = 1                    // Format: 1 (PCM)
    header[21] = 0
    header[22] = 1                    // Channels: 1 (Mono)
    header[23] = 0
    header[24] = (sampleRate and 0xff).toByte()
    header[25] = ((sampleRate shr 8) and 0xff).toByte()
    header[26] = ((sampleRate shr 16) and 0xff).toByte()
    header[27] = ((sampleRate shr 24) and 0xff).toByte()
    header[28] = (bitrate and 0xff).toByte()
    header[29] = ((bitrate shr 8) and 0xff).toByte()
    header[30] = ((bitrate shr 16) and 0xff).toByte()
    header[31] = ((bitrate shr 24) and 0xff).toByte()
    header[32] = 2                    // block align: channels * bitsPerSample / 8 = 2
    header[33] = 0
    header[34] = 16                   // bits per sample: 16
    header[35] = 0
    header[36] = 'd'.code.toByte()    // 'data' chunk
    header[37] = 'a'.code.toByte()
    header[38] = 't'.code.toByte()
    header[39] = 'a'.code.toByte()
    header[40] = (pcmBytes.size and 0xff).toByte()
    header[41] = ((pcmBytes.size shr 8) and 0xff).toByte()
    header[42] = ((pcmBytes.size shr 16) and 0xff).toByte()
    header[43] = ((pcmBytes.size shr 24) and 0xff).toByte()

    return header + pcmBytes
}

@SuppressLint("MissingPermission")
private suspend fun captureMicrophoneAudio(sampleRate: Int): ByteArray? = withContext(Dispatchers.IO) {
    val audioSource = MediaRecorder.AudioSource.MIC
    val channelConfig = AudioFormat.CHANNEL_IN_MONO
    val audioFormat = AudioFormat.ENCODING_PCM_16BIT
    val minBufferSize = AudioRecord.getMinBufferSize(sampleRate, channelConfig, audioFormat)
    
    if (minBufferSize == AudioRecord.ERROR_BAD_VALUE || minBufferSize == AudioRecord.ERROR) {
        return@withContext null
    }

    try {
        val recorder = AudioRecord(audioSource, sampleRate, channelConfig, audioFormat, minBufferSize)
        if (recorder.state != AudioRecord.STATE_INITIALIZED) {
            return@withContext null
        }

        val outStream = ByteArrayOutputStream()
        val buffer = ByteArray(minBufferSize)
        recorder.startRecording()

        val maxDurationMs = 8000L 
        val startTime = System.currentTimeMillis()

        while (System.currentTimeMillis() - startTime < maxDurationMs) {
            val bytesRead = recorder.read(buffer, 0, buffer.size)
            if (bytesRead > 0) {
                outStream.write(buffer, 0, bytesRead)
            }
            delay(10)
        }

        recorder.stop()
        recorder.release()
        
        val rawPcm = outStream.toByteArray()
        addWavHeader(rawPcm, sampleRate)
    } catch (e: Exception) {
        e.printStackTrace()
        null
    }
}

@Composable
fun ACRRecordingOverlay(
    uiState: RecognizeUiState,
    onDismiss: () -> Unit,
    onStartRecording: () -> Unit
) {
    LaunchedEffect(Unit) {
        onStartRecording()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.85f))
            .clickable { /* Block dynamic clicks outside */ },
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.85f)
                .padding(16.dp),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "Nhận diện âm nhạc 🎵",
                    style = MaterialTheme.typography.titleLarge
                )

                Spacer(modifier = Modifier.height(16.dp))

                when (uiState) {
                    is RecognizeUiState.Idle -> {
                        CircularProgressIndicator()
                        Text("Đang khởi động...")
                    }
                    is RecognizeUiState.Recording -> {
                        Box(
                            modifier = Modifier
                                .size(100.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.MicNone,
                                contentDescription = "Recording Icon",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(48.dp)
                            )
                        }
                        Text("Hãy đưa máy gần nguồn âm thanh...")
                        Text("Đang thu âm phân tích trong 8s...", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    is RecognizeUiState.Recognizing -> {
                        CircularProgressIndicator()
                        Text("Đang đối chiếu dữ liệu đám mây...")
                    }
                    is RecognizeUiState.Success -> {
                        val localContext = androidx.compose.ui.platform.LocalContext.current

                        Box(
                            modifier = Modifier
                                .size(100.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Mic,
                                contentDescription = "Success Mic",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(48.dp)
                            )
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(text = "Nhận diện thành công! 🎉", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(text = uiState.song.title, style = MaterialTheme.typography.bodyLarge, maxLines = 1)
                            Text(text = uiState.song.artist, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                        }

                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    try {
                                        val query = java.net.URLEncoder.encode("${uiState.song.title} ${uiState.song.artist}", "UTF-8")
                                        val searchUri = android.net.Uri.parse("https://www.google.com/search?q=$query")
                                        val intent = android.content.Intent(android.content.Intent.ACTION_VIEW, searchUri)
                                        localContext.startActivity(intent)
                                    } catch (e: Exception) {
                                        e.printStackTrace()
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                            ) {
                                Text("Tìm trên Google 🔍")
                            }

                            Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                                Text("Đóng")
                            }
                        }
                    }
                    is RecognizeUiState.Error -> {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = "Error detail",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(48.dp)
                        )
                        Text(text = uiState.message, color = MaterialTheme.colorScheme.error)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                                Text("Đóng")
                            }
                            Button(onClick = onStartRecording, modifier = Modifier.weight(1f)) {
                                Text("Thử lại")
                            }
                        }
                    }
                }
            }
        }
    }
}
