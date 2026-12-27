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
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.audio.SoundEffect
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

    @Test
    fun hub_hasNoPlayAndLock_opensSilentlyUnlocked_andSettingsCyclesVoiceMode() {
        val backend = NoOpTtsBackend()
        val audioEngine = createTestAudioEngine(backend = backend)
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

        composeTestRule.onNodeWithTag("gamelet_play_lock_coloring").assertDoesNotExist()
        composeTestRule.onNodeWithTag("hub_toggle_sounds_button").assertDoesNotExist()

        // Settings popup exposes Sounds, Voice cycle, version, and Check for updates
        composeTestRule.onNodeWithTag("hub_settings_button").performClick()
        composeTestRule.onNodeWithTag("studio_settings_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_toggle_sounds_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_version_text").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_check_updates_button").assertIsDisplayed()

        composeTestRule.onNodeWithText("Voice On").assertIsDisplayed()
        composeTestRule.onNodeWithText(
            "For a clearer voice, download an offline US English voice in Android Settings > Accessibility > Text-to-speech output.",
        ).assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_toggle_voice_mode_button").performClick()
        composeTestRule.onNodeWithText("Voice Off").assertIsDisplayed()
        assertTrue("Expected zero speech when toggling voice off, got: ${backend.spoken}", backend.spoken.isEmpty())
        composeTestRule.onNodeWithTag("settings_toggle_voice_mode_button").performClick()
        composeTestRule.onNodeWithText("Voice On").assertIsDisplayed()
        assertEquals(listOf("Voice On"), backend.spoken)

        composeTestRule.onNodeWithTag("settings_close_button").performClick()
        composeTestRule.onNodeWithTag("studio_settings_dialog").assertDoesNotExist()

        backend.spoken.clear()
        // Tapping a gamelet card opens unlocked with header hidden by default and zero title speech
        composeTestRule.onNodeWithTag("gamelet_card_coloring").performClick()
        composeTestRule.onNodeWithTag("stage_header_toggle_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("stage_lock_for_ollie_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("stage_settings_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("parent_hold_to_unlock_button").assertDoesNotExist()
        assertFalse(viewModel.uiState.value.isLocked)
        assertTrue("Expected zero title speech on open, got: ${backend.spoken}", backend.spoken.isEmpty())

        // Tapping the pull-tab reveals unlocked controls without TTS
        composeTestRule.onNodeWithTag("stage_header_toggle_button").performClick()
        composeTestRule.onNodeWithTag("stage_lock_for_ollie_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("stage_settings_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("parent_hold_to_unlock_button").assertDoesNotExist()
        assertTrue("Expected zero speech toggling stage header, got: ${backend.spoken}", backend.spoken.isEmpty())

        audioEngine.release()
    }

    @Test
    fun stage_requires3sHoldToLockAndUnlock_autoCollapsesHeader_andNeverShiftsCanvas() {
        val backend = NoOpTtsBackend()
        val effects = mutableListOf<SoundEffect>()
        val audioEngine = createTestAudioEngine(backend = backend, effects = effects)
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

        // Header starts hidden so canvas fills full stage height
        composeTestRule.onNodeWithTag("stage_header_overlay").assertDoesNotExist()
        val hiddenCanvasBounds = composeTestRule.onNodeWithTag("coloring_canvas").getUnclippedBoundsInRoot()

        // Expand floating header overlay — canvas bounds MUST NOT shift
        composeTestRule.onNodeWithTag("stage_header_toggle_button").performClick()
        composeTestRule.mainClock.advanceTimeBy(400L)
        val unlockedExpandedCanvasBounds = composeTestRule.onNodeWithTag("coloring_canvas").getUnclippedBoundsInRoot()
        assertEquals(hiddenCanvasBounds.top, unlockedExpandedCanvasBounds.top)
        assertEquals(hiddenCanvasBounds.bottom, unlockedExpandedCanvasBounds.bottom)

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

        // Continuous 3s+ hold locks the stage, auto-collapses overlay, plays LOCK chime, zero speech
        composeTestRule.onNodeWithTag("stage_lock_for_ollie_button").performTouchInput { down(center) }
        composeTestRule.mainClock.advanceTimeBy(3200L)
        composeTestRule.onNodeWithTag("stage_lock_for_ollie_button").performTouchInput { up() }
        composeTestRule.mainClock.advanceTimeBy(500L)

        assertTrue(viewModel.uiState.value.isLocked)
        assertTrue(effects.contains(SoundEffect.LOCK))
        assertTrue(backend.spoken.isEmpty())
        composeTestRule.onNodeWithTag("stage_header_overlay").assertDoesNotExist()
        composeTestRule.onNodeWithTag("parent_hold_to_unlock_button").assertDoesNotExist()

        // Tapping pull-tab while locked reveals only HoldToUnlockButton (no Settings/Studio)
        composeTestRule.onNodeWithTag("stage_header_toggle_button").performClick()
        composeTestRule.mainClock.advanceTimeBy(400L)
        composeTestRule.onNodeWithTag("stage_settings_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("stage_back_to_studio_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("parent_hold_to_unlock_button").assertIsDisplayed()

        val lockedCanvasBounds = composeTestRule.onNodeWithTag("coloring_canvas").getUnclippedBoundsInRoot()
        assertEquals(hiddenCanvasBounds.top, lockedCanvasBounds.top)
        assertEquals(hiddenCanvasBounds.bottom, lockedCanvasBounds.bottom)

        val toggleBounds = composeTestRule.onNodeWithTag("stage_header_toggle_button").getUnclippedBoundsInRoot()
        val smallBrushBounds = composeTestRule.onNodeWithTag("coloring_brush_small").getUnclippedBoundsInRoot()
        assertFalse(toggleBounds.overlaps(smallBrushBounds))

        // Partial 1.5s hold on Unlock keeps locked
        composeTestRule.onNodeWithTag("parent_hold_to_unlock_button").performTouchInput { down(center) }
        composeTestRule.mainClock.advanceTimeBy(1500L)
        composeTestRule.onNodeWithTag("parent_hold_to_unlock_button").performTouchInput { up() }
        composeTestRule.mainClock.advanceTimeBy(300L)
        assertTrue(viewModel.uiState.value.isLocked)

        // Continuous 3s+ hold unlocks with UNLOCK chime and zero speech
        composeTestRule.onNodeWithTag("parent_hold_to_unlock_button").performTouchInput { down(center) }
        composeTestRule.mainClock.advanceTimeBy(3200L)
        composeTestRule.onNodeWithTag("parent_hold_to_unlock_button").performTouchInput { up() }
        composeTestRule.mainClock.advanceTimeBy(500L)
        assertFalse(viewModel.uiState.value.isLocked)
        assertTrue(effects.contains(SoundEffect.UNLOCK))
        assertTrue(backend.spoken.isEmpty())
        composeTestRule.onNodeWithTag("stage_settings_button").assertIsDisplayed()

        audioEngine.release()
    }

    @Test
    fun learnGamelets_hiddenHeaderDefaultsClosedAndToggleRevealsUnlockButton() {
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

            composeTestRule.onNodeWithTag("parent_hold_to_unlock_button").assertDoesNotExist()
            val toggleBounds = composeTestRule.onNodeWithTag("stage_header_toggle_button").getUnclippedBoundsInRoot()
            assertTrue("Expected toggle >= 48dp tall, got $toggleBounds", (toggleBounds.bottom - toggleBounds.top) >= 48.dp)
            composeTestRule.onNodeWithTag(cardTag).assertIsDisplayed()

            composeTestRule.onNodeWithTag("stage_header_toggle_button").performClick()
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("parent_hold_to_unlock_button").assertIsDisplayed()
            val overlayBounds = composeTestRule.onNodeWithTag("stage_header_overlay").getUnclippedBoundsInRoot()
            val unlockBounds = composeTestRule.onNodeWithTag("parent_hold_to_unlock_button").getUnclippedBoundsInRoot()
            assertTrue("Expected unlock button inside overlay", unlockBounds.bottom <= overlayBounds.bottom)
        }

        audioEngine.release()
    }

    @Test
    fun coloringStudio_defaultsToSmallBrush_andEraserClearBlankHaveNoSpeechChatter() {
        val fakeAudio = RecordingAudioCallbacks()

        composeTestRule.setContent {
            OlliesStudioTheme {
                ColoringGameletScreen(audio = fakeAudio)
            }
        }

        composeTestRule.onNodeWithTag("coloring_brush_small").assertIsSelected()
        composeTestRule.onNodeWithTag("coloring_clear_button").assertContentDescriptionEquals("Clear")

        // Eraser plays a note without speaking "Eraser"
        composeTestRule.onNodeWithTag("coloring_eraser_button").performClick()
        assertEquals(listOf(4), fakeAudio.notes)
        assertTrue(fakeAudio.spokenItems.isEmpty())

        // Blank template plays POP without speaking "Blank"
        composeTestRule.onNodeWithTag("coloring_template_blank").performClick()
        assertTrue(fakeAudio.effects.contains(SoundEffect.POP))
        assertTrue(fakeAudio.spokenItems.isEmpty())

        // Draw one stroke so Clear becomes enabled
        composeTestRule.onNodeWithTag("coloring_canvas").performTouchInput {
            swipe(start = center, end = centerRight, durationMillis = 120L)
        }

        // Single tap immediately clears with CLEAR_PAGE effect and zero TTS prompts
        composeTestRule.onNodeWithTag("coloring_clear_button").performClick()
        assertTrue(fakeAudio.effects.contains(SoundEffect.CLEAR_PAGE))
        assertTrue(fakeAudio.spokenPrompts.isEmpty())
    }
}
