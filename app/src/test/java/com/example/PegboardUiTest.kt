package com.example

import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.audio.SoundEffect
import com.example.gamelets.pegboard.RainbowPegboardGameletScreen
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
class PegboardUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun pegboard_speaksOnlyOnPalettePick_notOnPegUndoClearOrPattern() {
        val fakeAudio = RecordingAudioCallbacks()
        composeTestRule.setContent {
            OlliesStudioTheme {
                RainbowPegboardGameletScreen(audio = fakeAudio)
            }
        }

        // Palette pick speaks bare color name
        composeTestRule.onNodeWithTag("pegboard_color_blue").performClick()
        assertEquals(listOf("Blue" to 4), fakeAudio.spokenItems)
        fakeAudio.spokenItems.clear()

        // Placing pegs, switching patterns, undo, clear are strictly SFX / note only
        composeTestRule.onNodeWithTag("pegboard_cell_0_0").performClick()
        composeTestRule.onNodeWithTag("pegboard_cell_1_1").performClick()
        composeTestRule.onNodeWithTag("pegboard_pattern_heart").performClick()
        composeTestRule.onNodeWithTag("pegboard_undo").performClick()
        composeTestRule.onNodeWithTag("pegboard_clear").performClick()

        assertTrue(fakeAudio.spokenItems.isEmpty())
        assertTrue(fakeAudio.spokenPrompts.isEmpty())
        assertTrue(fakeAudio.effects.contains(SoundEffect.BLOCK_DROP))
        assertTrue(fakeAudio.effects.contains(SoundEffect.UNDO))
        assertTrue(fakeAudio.effects.contains(SoundEffect.CLEAR_PAGE))
    }

    @Test
    @Config(sdk = [36], qualifiers = "w1024dp-h600dp-land")
    fun pegboard_compactTablet_lockButtonNeverOverlapsTopControls() {
        val audioEngine = createTestAudioEngine()
        val viewModel = StudioViewModel()
        try {
            composeTestRule.setContent {
                OlliesStudioTheme {
                    OlliesStudioApp(
                        audioEngine = audioEngine,
                        onLockedStateChanged = {},
                        viewModel = viewModel,
                    )
                }
            }
            composeTestRule.runOnIdle {
                viewModel.openGamelet("pegboard")
                viewModel.lockCurrentGamelet()
            }
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("parent_hold_to_unlock_button").assertDoesNotExist()
            val toggleBounds = composeTestRule.onNodeWithTag("stage_header_toggle_button").getUnclippedBoundsInRoot()
            listOf(
                "pegboard_pattern_blank",
                "pegboard_pattern_heart",
                "pegboard_pattern_sun",
                "pegboard_pattern_boat",
                "pegboard_pattern_flower",
                "pegboard_undo",
                "pegboard_clear",
            ).forEach { tag ->
                val bounds = composeTestRule.onNodeWithTag(tag).getUnclippedBoundsInRoot()
                assertFalse("Header toggle ($toggleBounds) must not overlap $tag ($bounds)", toggleBounds.overlaps(bounds))
            }
            composeTestRule.onNodeWithTag("stage_header_toggle_button").performClick()
            composeTestRule.waitForIdle()
            val overlay = composeTestRule.onNodeWithTag("stage_header_overlay").getUnclippedBoundsInRoot()
            val unlock = composeTestRule.onNodeWithTag("parent_hold_to_unlock_button").getUnclippedBoundsInRoot()
            assertTrue("Expected unlock ($unlock) inside overlay ($overlay)", unlock.bottom <= overlay.bottom)
        } finally {
            audioEngine.release()
        }
    }
}
