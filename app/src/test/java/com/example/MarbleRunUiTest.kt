package com.example

import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.audio.SoundEffect
import com.example.gamelets.marblerun.WoodenMarbleRunGameletScreen
import com.example.ui.OlliesStudioApp
import com.example.ui.StudioViewModel
import com.example.ui.theme.OlliesStudioTheme
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], qualifiers = "w1280dp-h800dp-land")
class MarbleRunUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun marbleRun_controlsEmitSfxAndNotesWithStrictlyZeroTts() {
        val fakeAudio = RecordingAudioCallbacks()
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            OlliesStudioTheme {
                WoodenMarbleRunGameletScreen(audio = fakeAudio)
            }
        }
        composeTestRule.mainClock.advanceTimeBy(120L)

        composeTestRule.onNodeWithTag("marblerun_style_glass").performClick()
        composeTestRule.onNodeWithTag("marblerun_switch").performClick()
        composeTestRule.onNodeWithTag("marblerun_hopper").performClick()
        composeTestRule.mainClock.advanceTimeBy(1500L)
        composeTestRule.onNodeWithTag("marblerun_pour_again").performClick()
        composeTestRule.mainClock.advanceTimeBy(120L)

        assertTrue(fakeAudio.effects.contains(SoundEffect.SWITCH_CLICK))
        assertTrue(fakeAudio.effects.contains(SoundEffect.BLOCK_DROP))
        assertTrue(fakeAudio.effects.contains(SoundEffect.CLEAR_PAGE))
        assertTrue(fakeAudio.spokenItems.isEmpty())
        assertTrue(fakeAudio.spokenPrompts.isEmpty())
    }

    @Test
    @Config(sdk = [36], qualifiers = "w1024dp-h600dp-land")
    fun marbleRun_compactTablet_lockButtonNeverOverlapsTopControls() {
        val audioEngine = createTestAudioEngine()
        val viewModel = StudioViewModel()
        try {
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
            composeTestRule.mainClock.advanceTimeBy(300L)
            composeTestRule.runOnIdle {
                viewModel.openGamelet("marblerun")
                viewModel.lockCurrentGamelet()
            }
            composeTestRule.mainClock.advanceTimeBy(500L)
            composeTestRule.onNodeWithTag("parent_hold_to_unlock_button").assertDoesNotExist()
            val toggleBounds = composeTestRule.onNodeWithTag("stage_header_toggle_button").getUnclippedBoundsInRoot()
            listOf(
                "marblerun_hopper",
                "marblerun_switch",
                "marblerun_style_wooden",
                "marblerun_style_glass",
                "marblerun_style_star",
                "marblerun_pour_again",
                "marblerun_count_badge",
            ).forEach { tag ->
                val bounds = composeTestRule.onNodeWithTag(tag).getUnclippedBoundsInRoot()
                assertFalse("Header toggle ($toggleBounds) must not overlap $tag ($bounds)", toggleBounds.overlaps(bounds))
            }
            composeTestRule.onNodeWithTag("stage_header_toggle_button").performClick()
            composeTestRule.mainClock.advanceTimeBy(400L)
            val overlay = composeTestRule.onNodeWithTag("stage_header_overlay").getUnclippedBoundsInRoot()
            val unlock = composeTestRule.onNodeWithTag("parent_hold_to_unlock_button").getUnclippedBoundsInRoot()
            assertTrue("Expected unlock ($unlock) inside overlay ($overlay)", unlock.bottom <= overlay.bottom)
        } finally {
            audioEngine.release()
        }
    }
}
