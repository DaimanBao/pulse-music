package com.example.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class EqualizerSettings(
    val isEnabled: Boolean = false,
    val presetName: String = "Normal",
    val bandLevels: List<Int> = listOf(0, 0, 0, 0, 0), // 5 bands in milli-dB
    val bassBoostStrength: Int = 0, // 0-1000 range
    val virtualizerStrength: Int = 0 // 0-1000 range
)
