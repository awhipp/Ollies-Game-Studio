package com.example

import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.DpRect
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.audio.SoundEffect
import com.example.audio.StudioAudioEngine
import com.example.audio.TtsBackend
import com.example.gamelets.GameletAudioCallbacks
import com.example.gamelets.coloring.ColoringGameletScreen
import com.example.ui.OlliesStudioApp
import com.example.ui.StudioViewModel
import com.example.ui.theme.OlliesStudioTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], qualifiers = "w1280dp-h800dp-land")
class StudioUiQoLTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private class NoOpTtsBackend : TtsBackend {
        override fun configureDefaults() = Unit
        override fun setSpeechRate(speechRate: Float) = Unit
        override fun setPitch(pitch: Float) = Unit
        override fun speak(text: String, utteranceId: String) = Unit
        override fun stop() = Unit
        override fun shutdown() = Unit
    }

    private fun createTestAudioEngine(effects: MutableList<SoundEffect> = mutableListOf()): StudioAudioEngine =
        StudioAudioEngine(
            onPlayMarimba = {},
            onPlayEffect = { effects += it },
            onReleaseSynth = {},
            ttsFactory = { onReady ->
                onReady()
                NoOpTtsBackend()
            },
        )

    private fun DpRect.overlaps(other: DpRect): Boolean =
        left < other.right && right > other.left && top < other.bottom && bottom > other.top

    @Test
    fun hub_hasNoPlayAndLock_opensUnlocked_andSettingsCyclesVoiceMode() {
        val audioEngine = createTestAudioEngine()
        val viewModel = StudioViewModel()

        composeTestRule.setContent {
            OlliesStudioTheme {
                OlliesStudioApp(
                    audioEngine = audioEngine,
                    onLockedStateChanged = {},
                    viewModel = viewModel,
                )
            }
        }

        // Play & Lock button removed
        composeTestRule.onNodeWithTag("gamelet_play_lock_coloring").assertDoesNotExist()
        composeTestRule.onNodeWithTag("hub_toggle_sounds_button").assertDoesNotExist()

        // Settings popup exposes Sounds, Voice cycle, version, and Check for updates
        composeTestRule.onNodeWithTag("hub_settings_button").performClick()
        composeTestRule.onNodeWithTag("studio_settings_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_toggle_sounds_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_version_text").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_check_updates_button").assertIsDisplayed()

        composeTestRule.onNodeWithText("Gentle Voice").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_toggle_voice_mode_button").performClick()
        composeTestRule.onNodeWithText("Normal Voice").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_toggle_voice_mode_button").performClick()
        composeTestRule.onNodeWithText("Voice Off").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_toggle_voice_mode_button").performClick()
        composeTestRule.onNodeWithText("Gentle Voice").assertIsDisplayed()

        composeTestRule.onNodeWithTag("settings_close_button").performClick()
        composeTestRule.onNodeWithTag("studio_settings_dialog").assertDoesNotExist()

        // Tapping a gamelet card always opens unlocked
        composeTestRule.onNodeWithTag("gamelet_card_coloring").performClick()
        composeTestRule.onNodeWithTag("stage_lock_for_ollie_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("stage_settings_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("parent_hold_to_unlock_button").assertDoesNotExist()
        assertFalse(viewModel.uiState.value.isLocked)

        audioEngine.release()
    }

    @Test
    fun stage_requires3sHoldToLockAndUnlock_hidesSettingsWhenLocked_andNeverOverlapsOrShiftsCanvas() {
        val audioEngine = createTestAudioEngine()
        val viewModel = StudioViewModel()
        viewModel.openGamelet("coloring")

        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            OlliesStudioTheme {
                OlliesStudioApp(
                    audioEngine = audioEngine,
                    onLockedStateChanged = {},
                    viewModel = viewModel,
                )
            }
        }
        composeTestRule.mainClock.advanceTimeBy(500L)

        val unlockedCanvasBounds = composeTestRule.onNodeWithTag("coloring_canvas").getUnclippedBoundsInRoot()

        // Quick tap on Lock for Ollie does NOT lock
        composeTestRule.onNodeWithTag("stage_lock_for_ollie_button").performTouchInput { click() }
        composeTestRule.mainClock.advanceTimeBy(300L)
        assertFalse(viewModel.uiState.value.isLocked)

        // Partial 1.5s hold on Lock for Ollie does NOT lock
        composeTestRule.onNodeWithTag("stage_lock_for_ollie_button").performTouchInput { down(center) }
        composeTestRule.mainClock.advanceTimeBy(1500L)
        composeTestRule.onNodeWithTag("stage_lock_for_ollie_button").performTouchInput { up() }
        composeTestRule.mainClock.advanceTimeBy(300L)
        assertFalse(viewModel.uiState.value.isLocked)

        // Continuous 3s+ hold locks the stage
        composeTestRule.onNodeWithTag("stage_lock_for_ollie_button").performTouchInput { down(center) }
        composeTestRule.mainClock.advanceTimeBy(3200L)
        composeTestRule.onNodeWithTag("stage_lock_for_ollie_button").performTouchInput { up() }
        composeTestRule.mainClock.advanceTimeBy(500L)

        assertTrue(viewModel.uiState.value.isLocked)
        composeTestRule.onNodeWithTag("stage_settings_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("stage_back_to_studio_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("parent_hold_to_unlock_button").assertIsDisplayed()

        // Unlock button never overlaps Small brush, and canvas height/top do not jump
        val unlockBounds = composeTestRule.onNodeWithTag("parent_hold_to_unlock_button").getUnclippedBoundsInRoot()
        val smallBrushBounds = composeTestRule.onNodeWithTag("coloring_brush_small").getUnclippedBoundsInRoot()
        val lockedCanvasBounds = composeTestRule.onNodeWithTag("coloring_canvas").getUnclippedBoundsInRoot()

        assertFalse(
            "Expected HoldToUnlockButton ($unlockBounds) not to overlap Small brush ($smallBrushBounds)",
            unlockBounds.overlaps(smallBrushBounds),
        )
        assertEquals(unlockedCanvasBounds.top, lockedCanvasBounds.top)
        assertEquals(unlockedCanvasBounds.bottom, lockedCanvasBounds.bottom)

        // Partial 1.5s hold on Unlock keeps locked
        composeTestRule.onNodeWithTag("parent_hold_to_unlock_button").performTouchInput { down(center) }
        composeTestRule.mainClock.advanceTimeBy(1500L)
        composeTestRule.onNodeWithTag("parent_hold_to_unlock_button").performTouchInput { up() }
        composeTestRule.mainClock.advanceTimeBy(300L)
        assertTrue(viewModel.uiState.value.isLocked)

        // Continuous 3s+ hold unlocks
        composeTestRule.onNodeWithTag("parent_hold_to_unlock_button").performTouchInput { down(center) }
        composeTestRule.mainClock.advanceTimeBy(3200L)
        composeTestRule.onNodeWithTag("parent_hold_to_unlock_button").performTouchInput { up() }
        composeTestRule.mainClock.advanceTimeBy(500L)
        assertFalse(viewModel.uiState.value.isLocked)
        composeTestRule.onNodeWithTag("stage_settings_button").assertIsDisplayed()

        audioEngine.release()
    }

    @Test
    fun learnGamelets_lockedUnlockButtonDoesNotOverlapTopRightCard() {
        val topRightCards = listOf(
            "animals" to "animals_item_duck",
            "colors" to "colors_item_green",
            "shapes" to "shapes_item_star",
        )

        val audioEngine = createTestAudioEngine()
        val viewModel = StudioViewModel()

        composeTestRule.setContent {
            OlliesStudioTheme {
                OlliesStudioApp(
                    audioEngine = audioEngine,
                    onLockedStateChanged = {},
                    viewModel = viewModel,
                )
            }
        }

        topRightCards.forEach { (gameletId, cardTag) ->
            composeTestRule.runOnIdle {
                viewModel.openGamelet(gameletId)
                viewModel.lockCurrentGamelet()
            }
            composeTestRule.waitForIdle()

            val unlockBounds = composeTestRule.onNodeWithTag("parent_hold_to_unlock_button").getUnclippedBoundsInRoot()
            val cardBounds = composeTestRule.onNodeWithTag(cardTag).getUnclippedBoundsInRoot()
            assertFalse(
                "Expected HoldToUnlockButton ($unlockBounds) not to overlap $cardTag ($cardBounds)",
                unlockBounds.overlaps(cardBounds),
            )
        }

        audioEngine.release()
    }

    @Test
    fun coloringStudio_defaultsToSmallBrush_andClearsWithSingleTap() {
        val effects = mutableListOf<SoundEffect>()
        val prompts = mutableListOf<String>()
        val fakeAudio = object : GameletAudioCallbacks {
            override fun speakItem(text: String, noteIndex: Int) = Unit
            override fun speakPrompt(text: String) {
                prompts += text
            }
            override fun playEffect(effect: SoundEffect) {
                effects += effect
            }
            override fun playNote(noteIndex: Int) = Unit
            override fun speakAnimal(animalId: String, text: String, noteIndex: Int) = Unit
        }

        composeTestRule.setContent {
            OlliesStudioTheme {
                ColoringGameletScreen(audio = fakeAudio)
            }
        }

        composeTestRule.onNodeWithTag("coloring_brush_small").assertIsSelected()
        composeTestRule.onNodeWithTag("coloring_clear_button").assertContentDescriptionEquals("Clear")

        // Draw one stroke so Clear becomes enabled
        composeTestRule.onNodeWithTag("coloring_canvas").performTouchInput {
            swipe(start = center, end = centerRight, durationMillis = 120L)
        }

        // Single tap immediately clears and announces Fresh page
        composeTestRule.onNodeWithTag("coloring_clear_button").performClick()
        assertTrue(effects.contains(SoundEffect.CLEAR_PAGE))
        assertTrue(prompts.contains("Fresh page"))
    }
}
