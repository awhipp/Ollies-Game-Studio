package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.audio.VoiceMode
import com.example.gamelets.GameletRegistry
import com.example.ui.hub.HubFilter
import com.example.ui.hub.recordRecentGameletId
import com.example.ui.hub.sanitizeFavoriteIds
import com.example.ui.hub.sanitizeRecentIds
import com.example.ui.hub.toggleFavoriteId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class StudioUiState(
    val activeGameletId: String? = null,
    val isLocked: Boolean = false,
    val soundEffectsEnabled: Boolean = true,
    val voiceMode: VoiceMode = VoiceMode.GENTLE,
    val selectedHubFilter: HubFilter = HubFilter.All,
    val favoriteGameletIds: Set<String> = emptySet(),
    val recentGameletIds: List<String> = emptyList(),
)

class StudioViewModel(
    private val preferencesStore: StudioPreferencesStore? = null,
    private val validGameletIds: Set<String> = GameletRegistry.allGamelets.map { it.id }.toSet(),
) : ViewModel() {

    private val prefsWriteLock = Any()

    private val _uiState = MutableStateFlow(
        StudioUiState(
            soundEffectsEnabled = preferencesStore?.loadSoundEffectsEnabled(true) ?: true,
            voiceMode = preferencesStore?.loadVoiceMode(VoiceMode.GENTLE) ?: VoiceMode.GENTLE,
            favoriteGameletIds = sanitizeFavoriteIds(
                rawIds = preferencesStore?.loadFavoriteGameletIds().orEmpty(),
                validIds = validGameletIds,
            ),
            recentGameletIds = sanitizeRecentIds(
                rawIds = preferencesStore?.loadRecentGameletIds().orEmpty(),
                validIds = validGameletIds,
            ),
        ),
    )
    val uiState: StateFlow<StudioUiState> = _uiState.asStateFlow()

    fun openGamelet(gameletId: String) {
        synchronized(prefsWriteLock) {
            var updatedRecents: List<String>? = null
            _uiState.update { state ->
                val recents = recordRecentGameletId(
                    current = state.recentGameletIds,
                    openedId = gameletId,
                    validIds = validGameletIds,
                )
                updatedRecents = if (recents != state.recentGameletIds) recents else null
                state.copy(
                    activeGameletId = gameletId,
                    isLocked = false,
                    recentGameletIds = recents,
                )
            }
            updatedRecents?.let { preferencesStore?.saveRecentGameletIds(it) }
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

    fun selectHubFilter(filter: HubFilter): Boolean {
        var changed = false
        _uiState.update { state ->
            if (state.selectedHubFilter == filter) {
                changed = false
                state
            } else {
                changed = true
                state.copy(selectedHubFilter = filter)
            }
        }
        return changed
    }

    /**
     * Toggles favorite membership for [gameletId], persists the updated set, and
     * returns `true` when [gameletId] is now favorited.
     */
    fun toggleFavoriteGamelet(gameletId: String): Boolean {
        synchronized(prefsWriteLock) {
            var isNowFavorite = false
            var updatedFavorites: Set<String>? = null
            _uiState.update { state ->
                val (next, starred) = toggleFavoriteId(
                    current = state.favoriteGameletIds,
                    gameletId = gameletId,
                    validIds = validGameletIds,
                )
                isNowFavorite = starred
                updatedFavorites = if (next != state.favoriteGameletIds) next else null
                state.copy(favoriteGameletIds = next)
            }
            updatedFavorites?.let { preferencesStore?.saveFavoriteGameletIds(it) }
            return isNowFavorite
        }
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
