package com.example.ui

import androidx.lifecycle.ViewModel
import com.example.audio.VoiceMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class StudioUiState(
    val activeGameletId: String? = null,
    val isLocked: Boolean = false,
    val soundEffectsEnabled: Boolean = true,
    val voiceMode: VoiceMode = VoiceMode.GENTLE,
)

class StudioViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(StudioUiState())
    val uiState: StateFlow<StudioUiState> = _uiState.asStateFlow()

    fun openGamelet(gameletId: String) {
        _uiState.update {
            it.copy(
                activeGameletId = gameletId,
                isLocked = false,
            )
        }
    }

    fun closeGamelet() {
        _uiState.update { state ->
            if (state.isLocked) state else state.copy(activeGameletId = null)
        }
    }

    fun lockCurrentGamelet() {
        _uiState.update { state ->
            if (state.activeGameletId != null) state.copy(isLocked = true) else state
        }
    }

    fun unlockCurrentGamelet() {
        _uiState.update { it.copy(isLocked = false) }
    }

    fun toggleSoundEffects() {
        _uiState.update { it.copy(soundEffectsEnabled = !it.soundEffectsEnabled) }
    }

    fun cycleVoiceMode() {
        _uiState.update { it.copy(voiceMode = it.voiceMode.next()) }
    }
}
