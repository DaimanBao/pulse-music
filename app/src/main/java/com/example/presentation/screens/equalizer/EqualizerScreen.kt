package com.example.presentation.screens.equalizer

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.EqualizerSettings
import com.example.ui.theme.MusicMagenta
import com.example.ui.theme.AccentIceBlue
import com.example.ui.theme.MusicPurple

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EqualizerScreen(
    viewModel: EqualizerViewModel,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val settings by viewModel.settings.collectAsState()
    val scrollState = rememberScrollState()

    val presets = listOf("Normal", "Classical", "Dance", "Flat", "Folk", "Heavy Metal", "Hip Hop", "Jazz", "Pop", "Rock")
    val bandLabels = listOf("60 Hz", "230 Hz", "910 Hz", "3.6 kHz", "14 kHz")

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = "Bộ cân bằng âm thanh 🎚️",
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(scrollState)
                .padding(20.dp)
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = 1.dp,
                        brush = Brush.horizontalGradient(
                            colors = listOf(MusicMagenta.copy(alpha = 0.3f), AccentIceBlue.copy(alpha = 0.3f))
                        ),
                        shape = RoundedCornerShape(16.dp)
                    ),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFF131722).copy(alpha = 0.7f)
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Kích hoạt hiệu ứng",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold
                            ),
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Bật để áp dụng hiệu ứng âm thanh",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFBAC7DB).copy(alpha = 0.7f)
                        )
                    }
                    Switch(
                        checked = settings.isEnabled,
                        onCheckedChange = { viewModel.toggleEqualizer(it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = MusicMagenta,
                            uncheckedThumbColor = Color(0xFF6B7280),
                            uncheckedTrackColor = Color(0xFF1B1E2E)
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            if (settings.isEnabled) {
                Text(
                    text = "Cấu hình mẫu (Presets)",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold
                    ),
                    color = AccentIceBlue,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
                
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(bottom = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    presets.forEach { preset ->
                        FilterChip(
                            selected = settings.presetName == preset,
                            onClick = { viewModel.selectPreset(preset) },
                            label = { 
                                Text(
                                    preset,
                                    color = if (settings.presetName == preset) AccentIceBlue else Color.White.copy(alpha = 0.6f),
                                    fontWeight = if (settings.presetName == preset) FontWeight.Bold else FontWeight.Medium
                                ) 
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AccentIceBlue.copy(alpha = 0.15f),
                                selectedLabelColor = AccentIceBlue,
                                containerColor = Color(0xFF1B1E2E).copy(alpha = 0.6f),
                                labelColor = Color.White.copy(alpha = 0.6f)
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = settings.presetName == preset,
                                selectedBorderColor = AccentIceBlue,
                                borderColor = Color(0xFF2C3149)
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Tần số dải âm bộ lọc",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold
                    ),
                    color = AccentIceBlue,
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                settings.bandLevels.forEachIndexed { index, level ->
                    val label = bandLabels.getOrNull(index) ?: "Dải âm ${index + 1}"
                    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(text = label, style = MaterialTheme.typography.bodyMedium, color = Color.White)
                            Text(
                                text = "${level / 100} dB", 
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), 
                                color = MusicMagenta
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Slider(
                            value = level.toFloat(),
                            onValueChange = { viewModel.updateBand(index, it.toInt()) },
                            valueRange = -1500f..1500f, 
                            colors = SliderDefaults.colors(
                                thumbColor = AccentIceBlue,
                                activeTrackColor = AccentIceBlue,
                                inactiveTrackColor = Color(0xFF21273D)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Text(
                    text = "Cường độ âm vòm & Trầm",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold
                    ),
                    color = AccentIceBlue,
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                Column(modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = "Tăng cường siêu trầm (Bass Boost)", style = MaterialTheme.typography.bodyMedium, color = Color.White)
                        Text(
                            text = "${(settings.bassBoostStrength / 10)}%", 
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), 
                            color = MusicMagenta
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Slider(
                        value = settings.bassBoostStrength.toFloat(),
                        onValueChange = { viewModel.updateBassBoost(it.toInt()) },
                        valueRange = 0f..1000f,
                        colors = SliderDefaults.colors(
                            thumbColor = AccentIceBlue,
                            activeTrackColor = AccentIceBlue,
                            inactiveTrackColor = Color(0xFF21273D)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Column(modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = "Hiệu ứng không gian 3D (Virtualizer)", style = MaterialTheme.typography.bodyMedium, color = Color.White)
                        Text(
                            text = "${(settings.virtualizerStrength / 10)}%", 
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), 
                            color = MusicMagenta
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Slider(
                        value = settings.virtualizerStrength.toFloat(),
                        onValueChange = { viewModel.updateVirtualizer(it.toInt()) },
                        valueRange = 0f..1000f,
                        colors = SliderDefaults.colors(
                            thumbColor = AccentIceBlue,
                            activeTrackColor = AccentIceBlue,
                            inactiveTrackColor = Color(0xFF21273D)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "Bộ lọc đang ở chế độ tắt. Vui lòng bật công tắc kích hoạt phía trên. 🔌",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFBAC7DB).copy(alpha = 0.6f),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }
        }
    }
}
