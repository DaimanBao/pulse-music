package com.example.presentation.screens.equalizer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.domain.model.EqualizerSettings
import com.example.domain.usecase.equalizer.ApplyEqualizerUseCase
import com.example.domain.usecase.equalizer.GetEqualizerSettingsUseCase
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class EqualizerViewModel(
    private val getEqualizerSettingsUseCase: GetEqualizerSettingsUseCase,
    private val applyEqualizerUseCase: ApplyEqualizerUseCase
) : ViewModel() {

    val settings: StateFlow<EqualizerSettings> = getEqualizerSettingsUseCase()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = EqualizerSettings()
        )

    fun toggleEqualizer(isEnabled: Boolean) {
        viewModelScope.launch {
            applyEqualizerUseCase(settings.value.copy(isEnabled = isEnabled))
        }
    }

    fun selectPreset(preset: String) {
        viewModelScope.launch {
            val bands = when (preset) {
                "Normal" -> listOf(0, 0, 0, 0, 0)
                "Classical" -> listOf(300, 200, 0, 200, 300)
                "Dance" -> listOf(600, 0, 200, 400, 0)
                "Flat" -> listOf(0, 0, 0, 0, 0)
                "Folk" -> listOf(150, 0, 0, 200, -100)
                "Heavy Metal" -> listOf(400, 100, 900, 300, 0)
                "Hip Hop" -> listOf(500, 300, 0, 100, 200)
                "Jazz" -> listOf(400, 200, -200, 200, 500)
                "Pop" -> listOf(-100, 200, 500, 100, -200)
                "Rock" -> listOf(400, 300, -100, 200, 500)
                else -> listOf(0, 0, 0, 0, 0)
            }
            applyEqualizerUseCase(settings.value.copy(presetName = preset, bandLevels = bands))
        }
    }

    fun updateBand(band: Int, level: Int) {
        viewModelScope.launch {
            val newBands = settings.value.bandLevels.toMutableList()
            if (band in newBands.indices) {
                newBands[band] = level
            }
            applyEqualizerUseCase(
                settings.value.copy(
                    presetName = "Custom",
                    bandLevels = newBands
                )
            )
        }
    }

    fun updateBassBoost(strength: Int) {
        viewModelScope.launch {
            applyEqualizerUseCase(settings.value.copy(bassBoostStrength = strength))
        }
    }

    fun updateVirtualizer(strength: Int) {
        viewModelScope.launch {
            applyEqualizerUseCase(settings.value.copy(virtualizerStrength = strength))
        }
    }
}
