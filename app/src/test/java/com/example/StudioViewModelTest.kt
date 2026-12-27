package com.example

import com.example.audio.VoiceMode
import com.example.ui.StudioUiState
import com.example.ui.StudioViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StudioViewModelTest {

    @Test
    fun initialState_hasExpectedDefaults() {
        val vm = StudioViewModel()
        assertEquals(
            StudioUiState(
                activeGameletId = null,
                isLocked = false,
                soundEffectsEnabled = true,
                voiceMode = VoiceMode.GENTLE,
            ),
            vm.uiState.value,
        )
    }

    @Test
    fun openGamelet_alwaysOpensUnlocked() {
        val vm = StudioViewModel()
        vm.openGamelet("coloring")
        assertEquals("coloring", vm.uiState.value.activeGameletId)
        assertFalse(vm.uiState.value.isLocked)

        vm.lockCurrentGamelet()
        assertTrue(vm.uiState.value.isLocked)

        vm.openGamelet("animals")
        assertEquals("animals", vm.uiState.value.activeGameletId)
        assertFalse(vm.uiState.value.isLocked)
    }

    @Test
    fun lockCurrentGamelet_ignoredWhenNoActiveGamelet() {
        val vm = StudioViewModel()
        vm.lockCurrentGamelet()
        assertFalse(vm.uiState.value.isLocked)
    }

    @Test
    fun closeGamelet_blockedWhileLocked_andAllowedWhenUnlocked() {
        val vm = StudioViewModel()
        vm.openGamelet("shapes")
        vm.lockCurrentGamelet()

        vm.closeGamelet()
        assertEquals("shapes", vm.uiState.value.activeGameletId)
        assertTrue(vm.uiState.value.isLocked)

        vm.unlockCurrentGamelet()
        assertEquals("shapes", vm.uiState.value.activeGameletId)
        assertFalse(vm.uiState.value.isLocked)

        vm.closeGamelet()
        assertNull(vm.uiState.value.activeGameletId)
    }

    @Test
    fun toggleSoundEffects_andCycleVoiceMode_areIndependent() {
        val vm = StudioViewModel()

        vm.cycleVoiceMode()
        assertEquals(VoiceMode.NORMAL, vm.uiState.value.voiceMode)
        assertTrue(vm.uiState.value.soundEffectsEnabled)

        vm.toggleSoundEffects()
        assertFalse(vm.uiState.value.soundEffectsEnabled)
        assertEquals(VoiceMode.NORMAL, vm.uiState.value.voiceMode)

        vm.cycleVoiceMode()
        assertEquals(VoiceMode.OFF, vm.uiState.value.voiceMode)
        assertFalse(vm.uiState.value.soundEffectsEnabled)

        vm.cycleVoiceMode()
        assertEquals(VoiceMode.GENTLE, vm.uiState.value.voiceMode)

        vm.toggleSoundEffects()
        assertTrue(vm.uiState.value.soundEffectsEnabled)
    }

    @Test
    fun preferencesStore_loadsInitialAudioSettings_andPersistsUpdates() {
        val fakeStore = object : com.example.ui.StudioPreferencesStore {
            var sounds = false
            var mode = VoiceMode.NORMAL
            override fun loadSoundEffectsEnabled(defaultValue: Boolean): Boolean = sounds
            override fun saveSoundEffectsEnabled(enabled: Boolean) { sounds = enabled }
            override fun loadVoiceMode(defaultValue: VoiceMode): VoiceMode = mode
            override fun saveVoiceMode(mode: VoiceMode) { this.mode = mode }
        }

        val vm = StudioViewModel(preferencesStore = fakeStore)
        assertFalse(vm.uiState.value.soundEffectsEnabled)
        assertEquals(VoiceMode.NORMAL, vm.uiState.value.voiceMode)

        vm.toggleSoundEffects()
        vm.cycleVoiceMode()
        assertTrue(fakeStore.sounds)
        assertEquals(VoiceMode.OFF, fakeStore.mode)
    }

    @Test
    fun hubOrganization_favoritesRecentsFilterPersistenceAndStaleIdPruning() {
        val fakeStore = object : com.example.ui.StudioPreferencesStore {
            var sounds = true
            var mode = VoiceMode.GENTLE
            var favorites = setOf("coloring", "removed_old_game")
            var recents = listOf("animals", "stale_id", "animals", "drums")
            override fun loadSoundEffectsEnabled(defaultValue: Boolean): Boolean = sounds
            override fun saveSoundEffectsEnabled(enabled: Boolean) { sounds = enabled }
            override fun loadVoiceMode(defaultValue: VoiceMode): VoiceMode = mode
            override fun saveVoiceMode(mode: VoiceMode) { this.mode = mode }
            override fun loadFavoriteGameletIds(): Set<String> = favorites
            override fun saveFavoriteGameletIds(ids: Set<String>) { favorites = ids }
            override fun loadRecentGameletIds(): List<String> = recents
            override fun saveRecentGameletIds(ids: List<String>) { recents = ids }
        }

        val vm = StudioViewModel(preferencesStore = fakeStore)
        assertEquals(setOf("coloring"), vm.uiState.value.favoriteGameletIds)
        assertEquals(listOf("animals", "drums"), vm.uiState.value.recentGameletIds)

        // Toggle favorite on/off and ignore unknown IDs
        assertFalse(vm.toggleFavoriteGamelet("unknown"))
        assertTrue(vm.toggleFavoriteGamelet("bubbles"))
        assertEquals(setOf("coloring", "bubbles"), vm.uiState.value.favoriteGameletIds)
        assertEquals(setOf("coloring", "bubbles"), fakeStore.favorites)

        assertFalse(vm.toggleFavoriteGamelet("coloring"))
        assertEquals(setOf("bubbles"), vm.uiState.value.favoriteGameletIds)
        assertEquals(setOf("bubbles"), fakeStore.favorites)

        // Opening gamelets moves to front, deduplicates, ignores unknown, and caps at 6
        listOf("drums", "colors", "shapes", "blocks", "popup", "garden", "unknown").forEach {
            vm.openGamelet(it)
        }
        assertEquals(
            listOf("garden", "popup", "blocks", "shapes", "colors", "drums"),
            vm.uiState.value.recentGameletIds,
        )
        assertEquals(vm.uiState.value.recentGameletIds, fakeStore.recents)

        // Filter selection updates state cleanly
        vm.selectHubFilter(com.example.ui.hub.HubFilter.Favorites)
        assertEquals(com.example.ui.hub.HubFilter.Favorites, vm.uiState.value.selectedHubFilter)
    }
}
