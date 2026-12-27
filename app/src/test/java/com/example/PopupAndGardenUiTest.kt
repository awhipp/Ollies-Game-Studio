package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.audio.SoundEffect
import com.example.gamelets.garden.GardenGameletScreen
import com.example.gamelets.popup.POPUP_STEPS_TO_OPEN
import com.example.gamelets.popup.PopupMelodyNotes
import com.example.gamelets.popup.PopupToyGameletScreen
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
class PopupAndGardenUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun popupAndGarden_lockedUnlockButtonNeverOverlapsInteractiveControls() {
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

        // Check Pop-Up Crank Toy clearances
        composeTestRule.runOnIdle {
            viewModel.openGamelet("popup")
            viewModel.lockCurrentGamelet()
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("parent_hold_to_unlock_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("stage_header_toggle_button").performClick()
        composeTestRule.waitForIdle()
        val popupOverlay = composeTestRule.onNodeWithTag("stage_header_overlay").getUnclippedBoundsInRoot()
        val popupUnlock = composeTestRule.onNodeWithTag("parent_hold_to_unlock_button").getUnclippedBoundsInRoot()
        assertTrue("Expected unlock inside overlay", popupUnlock.bottom <= popupOverlay.bottom)
        listOf("popup_crank_handle", "popup_lid", "popup_box", "popup_tuck_in_button").forEach { tag ->
            composeTestRule.onNodeWithTag(tag).assertExists()
        }

        // Check Garden Grow clearances
        composeTestRule.runOnIdle {
            viewModel.openGamelet("garden")
            viewModel.lockCurrentGamelet()
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("parent_hold_to_unlock_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("stage_header_toggle_button").performClick()
        composeTestRule.waitForIdle()
        val gardenOverlay = composeTestRule.onNodeWithTag("stage_header_overlay").getUnclippedBoundsInRoot()
        val gardenUnlock = composeTestRule.onNodeWithTag("parent_hold_to_unlock_button").getUnclippedBoundsInRoot()
        assertTrue("Expected unlock inside overlay", gardenUnlock.bottom <= gardenOverlay.bottom)
        listOf(
            "garden_tool_seed",
            "garden_tool_water",
            "garden_tool_sun",
            "garden_plot_0",
            "garden_plot_1",
            "garden_plot_2",
            "garden_plot_3",
            "garden_plot_4",
            "garden_reset_button",
        ).forEach { tag ->
            composeTestRule.onNodeWithTag(tag).assertExists()
        }

        audioEngine.release()
    }

    @Test
    fun popup_crankBuildsUpSilentlyThenPops_andTuckBackInIsSfxOnly() {
        val fakeAudio = RecordingAudioCallbacks()
        composeTestRule.setContent {
            OlliesStudioTheme {
                PopupToyGameletScreen(audio = fakeAudio)
            }
        }

        // Turns 1..5 emit pentatonic notes with zero speech
        repeat(POPUP_STEPS_TO_OPEN - 1) {
            composeTestRule.onNodeWithTag("popup_crank_handle").performClick()
        }
        assertEquals(PopupMelodyNotes, fakeAudio.notes)
        assertTrue(fakeAudio.spokenPrompts.isEmpty())
        assertTrue(fakeAudio.spokenAnimals.isEmpty())
        composeTestRule.onNodeWithTag("popup_friend").assertDoesNotExist()

        // Final turn pops with BOING + SPARKLE + bare spoken label or animal sound
        composeTestRule.onNodeWithTag("popup_crank_handle").performClick()
        composeTestRule.waitForIdle()
        assertTrue(fakeAudio.effects.contains(SoundEffect.BOING))
        assertTrue(fakeAudio.effects.contains(SoundEffect.SPARKLE))
        val speechCountAfterPop = fakeAudio.spokenPrompts.size + fakeAudio.spokenAnimals.size
        assertEquals(1, speechCountAfterPop)
        composeTestRule.onNodeWithTag("popup_friend").assertIsDisplayed()

        // Re-tapping popped friend bounces with BOING and repeats bare name/animal
        composeTestRule.onNodeWithTag("popup_friend").performClick()
        assertEquals(2, fakeAudio.effects.count { it == SoundEffect.BOING })
        assertEquals(2, fakeAudio.spokenPrompts.size + fakeAudio.spokenAnimals.size)

        // Tuck Back In! resets silently with UNDO SFX only
        val promptsBeforeTuck = fakeAudio.spokenPrompts.size
        val animalsBeforeTuck = fakeAudio.spokenAnimals.size
        composeTestRule.onNodeWithTag("popup_tuck_in_button").performClick()
        composeTestRule.waitForIdle()
        assertTrue(fakeAudio.effects.contains(SoundEffect.UNDO))
        assertEquals(promptsBeforeTuck, fakeAudio.spokenPrompts.size)
        assertEquals(animalsBeforeTuck, fakeAudio.spokenAnimals.size)
        composeTestRule.onNodeWithTag("popup_friend").assertDoesNotExist()

        // Tapping the open lid also tucks back in silently
        repeat(POPUP_STEPS_TO_OPEN) {
            composeTestRule.onNodeWithTag("popup_crank_handle").performClick()
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("popup_friend").assertIsDisplayed()
        val promptsBeforeLidTuck = fakeAudio.spokenPrompts.size
        val animalsBeforeLidTuck = fakeAudio.spokenAnimals.size
        composeTestRule.onNodeWithTag("popup_lid").performClick()
        composeTestRule.waitForIdle()
        assertEquals(2, fakeAudio.effects.count { it == SoundEffect.UNDO })
        assertEquals(promptsBeforeLidTuck, fakeAudio.spokenPrompts.size)
        assertEquals(animalsBeforeLidTuck, fakeAudio.spokenAnimals.size)
        composeTestRule.onNodeWithTag("popup_friend").assertDoesNotExist()
    }

    @Test
    fun garden_toolsAndPlotsAdvanceSilentlyUntilBloom_andFreshGardenIsSfxOnly() {
        val fakeAudio = RecordingAudioCallbacks()
        composeTestRule.setContent {
            OlliesStudioTheme {
                GardenGameletScreen(audio = fakeAudio)
            }
        }

        // Out-of-order taps emit soft POP with zero speech
        composeTestRule.onNodeWithTag("garden_tool_water").performClick()
        composeTestRule.onNodeWithTag("garden_tool_sun").performClick()
        assertEquals(2, fakeAudio.effects.count { it == SoundEffect.POP })
        assertTrue(fakeAudio.spokenPrompts.isEmpty())

        // Advance plot 0 through Seed -> Rain -> Sun -> Bloom via tool buttons
        composeTestRule.onNodeWithTag("garden_tool_seed").performClick()
        assertTrue(fakeAudio.effects.contains(SoundEffect.BLOCK_DROP))
        assertTrue(fakeAudio.spokenPrompts.isEmpty())

        composeTestRule.onNodeWithTag("garden_tool_water").performClick()
        assertTrue(fakeAudio.effects.contains(SoundEffect.WATER_SPRINKLE))
        assertTrue(fakeAudio.spokenPrompts.isEmpty())

        composeTestRule.onNodeWithTag("garden_tool_sun").performClick()
        assertTrue(fakeAudio.effects.contains(SoundEffect.SPARKLE))
        assertEquals(1, fakeAudio.spokenPrompts.size)
        assertTrue(fakeAudio.notes.containsAll(listOf(0, 2, 3)))

        // Tapping the bloomed plant repeats its bare name
        val bloomedName = fakeAudio.spokenPrompts.first()
        composeTestRule.onNodeWithTag("garden_plot_0").performClick()
        assertEquals(listOf(bloomedName, bloomedName), fakeAudio.spokenPrompts)

        // Fresh Garden resets silently with CLEAR_PAGE SFX only
        composeTestRule.onNodeWithTag("garden_reset_button").performClick()
        assertTrue(fakeAudio.effects.contains(SoundEffect.CLEAR_PAGE))
        assertEquals(2, fakeAudio.spokenPrompts.size)
    }
}
