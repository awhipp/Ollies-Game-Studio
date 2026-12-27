package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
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

class StudioViewModel(
    private val preferencesStore: StudioPreferencesStore? = null,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        StudioUiState(
            soundEffectsEnabled = preferencesStore?.loadSoundEffectsEnabled(true) ?: true,
            voiceMode = preferencesStore?.loadVoiceMode(VoiceMode.GENTLE) ?: VoiceMode.GENTLE,
        ),
    )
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
        var updated = true
        _uiState.update { state ->
            updated = !state.soundEffectsEnabled
            state.copy(soundEffectsEnabled = updated)
        }
        preferencesStore?.saveSoundEffectsEnabled(updated)
    }

    fun cycleVoiceMode() {
        var updated = VoiceMode.GENTLE
        _uiState.update { state ->
            updated = state.voiceMode.next()
            state.copy(voiceMode = updated)
        }
        preferencesStore?.saveVoiceMode(updated)
    }

    companion object {
        fun factory(preferencesStore: StudioPreferencesStore): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return StudioViewModel(preferencesStore = preferencesStore) as T
                }
            }
    }
}
