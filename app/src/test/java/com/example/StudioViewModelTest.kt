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
}
