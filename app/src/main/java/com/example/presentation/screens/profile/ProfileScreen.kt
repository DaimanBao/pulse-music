package com.example.presentation.screens.profile

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.border
import coil.compose.AsyncImage
import com.example.domain.model.SyncResult
import com.example.ui.theme.MusicMagenta
import com.example.ui.theme.AccentIceBlue
import com.example.ui.theme.MusicPurple
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    viewModel: ProfileViewModel,
    onBackClick: () -> Unit
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()

    // Cấu hình trình gọi khởi chạy và tùy chọn đăng nhập Google Sign-In
    val googleSignInOptions = remember {
        GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestIdToken("378248110404-07mh42tsqugh25adksj0tktk1j8vrajt.apps.googleusercontent.com") // Client ID Web (Type 3) từ tệp cấu hình json
            .requestEmail()
            .build()
    }
    val googleSignInClient = remember {
        GoogleSignIn.getClient(context, googleSignInOptions)
    }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
        try {
            val account = task.getResult(ApiException::class.java)
            val idToken = account.idToken
            if (idToken != null) {
                viewModel.handleGoogleSignIn(idToken)
            } else {
                Toast.makeText(context, "Không thể chứng thực Google ID Token", Toast.LENGTH_SHORT).show()
            }
        } catch (e: ApiException) {
            Toast.makeText(context, "Đăng nhập thất bại: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = "Đồng bộ & Đám mây ☁️",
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
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Quay lại",
                            tint = Color.White
                        )
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = Color.Transparent
                )
            )
        },
        containerColor = Color.Transparent
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xFF0F111E), Color(0xFF06070B))
                    )
                )
                .padding(24.dp)
        ) {
            when (val state = uiState) {
                is ProfileUiState.NotLoggedIn -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = 40.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Top
                    ) {
                        Box(
                            modifier = Modifier
                                .size(120.dp)
                                .background(Color(0xFF1B1E2E), CircleShape)
                                .border(1.dp, Brush.linearGradient(listOf(MusicMagenta, AccentIceBlue)), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.CloudSync,
                                contentDescription = null,
                                tint = AccentIceBlue,
                                modifier = Modifier.size(64.dp)
                            )
                        }
                        
                        Spacer(modifier = Modifier.height(32.dp))
                        
                        Text(
                            text = "Trải nghiệm đồng bộ mượt mà",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                        
                        Spacer(modifier = Modifier.height(12.dp))
                        
                        Text(
                            text = "Đăng nhập Google để lưu trữ danh sách phát và các bài hát yêu thích lên đám mây Firestore, giúp bạn tự động phục hồi khi chuyển sang thiết bị mới.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFBAC7DB),
                            textAlign = TextAlign.Center,
                            lineHeight = 22.sp,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                        
                        Spacer(modifier = Modifier.height(56.dp))

                        Button(
                            onClick = { launcher.launch(googleSignInClient.signInIntent) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .shadow(8.dp, RoundedCornerShape(16.dp))
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(MusicMagenta, AccentIceBlue)
                                    ),
                                    RoundedCornerShape(16.dp)
                                ),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.Transparent,
                                contentColor = Color.White
                            )
                        ) {
                            Icon(Icons.Default.Login, contentDescription = null)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text("Đăng nhập bằng Google", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                        }
                    }
                }
                is ProfileUiState.Loading -> {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator(color = Color(0xFF3B82F6))
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(state.message, color = Color(0xFFBAC7DB))
                    }
                }
                is ProfileUiState.Error -> {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Error,
                            contentDescription = null,
                            tint = Color.Red,
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(state.message, color = Color.White, textAlign = TextAlign.Center)
                        Spacer(modifier = Modifier.height(24.dp))
                        Button(onClick = { viewModel.checkUserStatus() }) {
                            Text("Thử lại")
                        }
                    }
                }
                is ProfileUiState.LoggedIn -> {
                    val user = state.user
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        AsyncImage(
                            model = user.photoUrl,
                            contentDescription = "Avatar",
                            modifier = Modifier
                                .size(100.dp)
                                .clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = user.displayName ?: "Tài khoản Google",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = user.email ?: "",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFBAC7DB)
                        )

                        Spacer(modifier = Modifier.height(8.dp))
                        val lastSyncText = if (state.lastSyncTime != null && state.lastSyncTime > 0) {
                            val formatter = java.text.SimpleDateFormat("dd/MM/yyyy HH:mm:ss", java.util.Locale.getDefault())
                            "Đồng bộ lần cuối: ${formatter.format(java.util.Date(state.lastSyncTime))}"
                        } else {
                            "Trạng thái: Chưa đồng bộ với Cloud"
                        }
                        Text(
                            text = lastSyncText,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (state.lastSyncTime != null) Color(0xFF10B981) else Color(0xFFF59E0B),
                            fontWeight = FontWeight.Medium
                        )
                        
                        Spacer(modifier = Modifier.height(48.dp))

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
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF131722).copy(alpha = 0.7f))
                        ) {
                            Column(modifier = Modifier.padding(24.dp)) {
                                Text(
                                    "HÀNH ĐỘNG ĐỒNG BỘ",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = AccentIceBlue
                                )
                                Spacer(modifier = Modifier.height(16.dp))

                                Button(
                                    onClick = { 
                                        viewModel.uploadToCloud { message ->
                                            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                                        } 
                                    },
                                    enabled = !state.isSyncing,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981))
                                ) {
                                    if (state.isSyncing) {
                                        CircularProgressIndicator(modifier = Modifier.size(24.dp), color = Color.White, strokeWidth = 2.dp)
                                    } else {
                                        Icon(Icons.Default.CloudUpload, contentDescription = null)
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Text("Đồng bộ lên Cloud ☁️", fontWeight = FontWeight.Bold)
                                    }
                                }

                                Spacer(modifier = Modifier.height(16.dp))

                                Button(
                                    onClick = { 
                                        viewModel.downloadFromCloud { message ->
                                            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                                        } 
                                    },
                                    enabled = !state.isSyncing,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB))
                                ) {
                                    if (state.isSyncing) {
                                        CircularProgressIndicator(modifier = Modifier.size(24.dp), color = Color.White, strokeWidth = 2.dp)
                                    } else {
                                        Icon(Icons.Default.CloudDownload, contentDescription = null)
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Text("Kéo danh sách về 📥", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.weight(1f))

                        TextButton(
                            onClick = { viewModel.signOut() },
                            colors = ButtonDefaults.textButtonColors(contentColor = Color.Red.copy(alpha = 0.8f))
                        ) {
                            Icon(Icons.Default.Logout, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Đăng xuất", fontWeight = FontWeight.SemiBold)
                        }
                    }

                    // Dialog kết quả đồng bộ (SyncResult Dialog) theo đúng Section IV trong tài liệu .md
                    if (state.syncResult != null) {
                        SyncResultDialog(
                            result = state.syncResult,
                            viewModel = viewModel,
                            onDismiss = { viewModel.clearResult() }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SyncResultDialog(
    result: SyncResult,
    viewModel: ProfileViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var showSelectSongsDialog by remember { mutableStateOf(false) }
    var selectedSongs by remember { mutableStateOf(result.pendingDownload.toSet()) }

    if (showSelectSongsDialog) {
        AlertDialog(
            onDismissRequest = { showSelectSongsDialog = false },
            title = {
                Text("Chọn bài hát muốn tải về 📥", fontWeight = FontWeight.Bold)
            },
            text = {
                Column(modifier = Modifier.fillMaxWidth().heightIn(max = 300.dp)) {
                    Text(
                        "Chọn các bài hát từ Cloud bạn muốn tải về thư mục Music:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFBAC7DB)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    androidx.compose.foundation.lazy.LazyColumn(
                        modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(result.pendingDownload.size) { index ->
                            val song = result.pendingDownload[index]
                            val isChecked = selectedSongs.contains(song)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedSongs = if (isChecked) {
                                            selectedSongs - song
                                        } else {
                                            selectedSongs + song
                                        }
                                    }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = isChecked,
                                    onCheckedChange = null,
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = AccentIceBlue,
                                        uncheckedColor = Color(0xFF5A6275)
                                    )
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(song.title, color = Color.White, style = MaterialTheme.typography.bodyLarge)
                                    Text(song.artist, color = Color(0xFFBAC7DB), style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(onClick = { showSelectSongsDialog = false }) {
                        Text("Trở lại", color = Color.Gray)
                    }
                    Button(
                        onClick = {
                            viewModel.downloadAndSaveSelected(selectedSongs.toList(), result)
                            Toast.makeText(context, "Bắt đầu tải ${selectedSongs.size} bài hát từ Jamendo!", Toast.LENGTH_LONG).show()
                            showSelectSongsDialog = false
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MusicMagenta)
                    ) {
                        Text("Tải ${selectedSongs.size} bài", fontWeight = FontWeight.Bold)
                    }
                }
            },
            containerColor = Color(0xFF131722),
            titleContentColor = Color.White,
            textContentColor = Color(0xFFBAC7DB)
        )
    } else {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = Color(0xFF10B981),
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text("Báo cáo Đồng bộ ✨", fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Divider(color = Color.White.copy(alpha = 0.1f))
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Done, contentDescription = null, tint = Color(0xFF10B981))
                            Spacer(modifier = Modifier.width(12.dp))
                            Text("Có sẵn trên thiết bị", color = Color(0xFFE2E2E6))
                        }
                        Text("${result.available.size} bài", fontWeight = FontWeight.Bold, color = Color(0xFF10B981))
                    }
                    
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.HourglassEmpty, contentDescription = null, tint = Color(0xFFF59E0B))
                            Spacer(modifier = Modifier.width(12.dp))
                            Text("Chờ tải về (Jamendo)", color = Color(0xFFE2E2E6))
                        }
                        Text("${result.pendingDownload.size} bài", fontWeight = FontWeight.Bold, color = Color(0xFFF59E0B))
                    }
                    
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = Color(0xFFEF4444))
                            Spacer(modifier = Modifier.width(12.dp))
                            Text("Không có liên kết tải", color = Color(0xFFE2E2E6))
                        }
                        Text("${result.missing.size} bài", fontWeight = FontWeight.Bold, color = Color(0xFFEF4444))
                    }

                    Spacer(modifier = Modifier.height(20.dp))
                    Divider(color = Color.White.copy(alpha = 0.1f))
                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "Bạn có muốn tải về các bài hát tìm thấy trên Cloud?",
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            },
            confirmButton = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    if (result.pendingDownload.isNotEmpty()) {
                        Button(
                            onClick = {
                                viewModel.downloadAndSaveSelected(result.pendingDownload, result)
                                Toast.makeText(context, "Bắt đầu tải toàn bộ ${result.pendingDownload.size} bài hát từ Jamendo!", Toast.LENGTH_SHORT).show()
                                onDismiss()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = AccentIceBlue, contentColor = Color.Black),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Tải toàn bộ (${result.pendingDownload.size} bài)", fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = {
                                showSelectSongsDialog = true
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MusicMagenta),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Chọn tải một số bài...", fontWeight = FontWeight.Bold)
                        }
                    }

                    TextButton(
                        onClick = onDismiss,
                        colors = ButtonDefaults.textButtonColors(contentColor = Color.Gray),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Bỏ qua / Không tải về", fontWeight = FontWeight.Bold)
                    }
                }
            },
            containerColor = Color(0xFF131722),
            titleContentColor = Color.White,
            textContentColor = Color(0xFFBAC7DB)
        )
    }
}
