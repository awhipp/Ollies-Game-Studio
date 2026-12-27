package com.example

import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.audio.SoundEffect
import com.example.gamelets.lilypadhop.LilypadHopGameletScreen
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
class LilypadHopUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun lilypadHop_hopsAndSceneryEmitSfxAndNotesWithStrictlyZeroTts() {
        val fakeAudio = RecordingAudioCallbacks()
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            OlliesStudioTheme {
                LilypadHopGameletScreen(audio = fakeAudio)
            }
        }
        composeTestRule.mainClock.advanceTimeBy(120L)

        for (i in 1..5) {
            composeTestRule.onNodeWithTag("lilypadhop_pad_$i").performClick()
            composeTestRule.mainClock.advanceTimeBy(150L)
        }
        composeTestRule.onNodeWithTag("lilypadhop_scenery_duck").performClick()
        composeTestRule.onNodeWithTag("lilypadhop_scenery_dragonfly").performClick()
        composeTestRule.onNodeWithTag("lilypadhop_scenery_cattails").performClick()
        composeTestRule.onNodeWithTag("lilypadhop_scenery_cloud").performClick()
        composeTestRule.mainClock.advanceTimeBy(150L)

        assertTrue(fakeAudio.effects.contains(SoundEffect.WATER_SPRINKLE))
        assertTrue(fakeAudio.effects.contains(SoundEffect.SPARKLE))
        assertTrue(fakeAudio.notes.isNotEmpty())
        assertTrue(fakeAudio.spokenItems.isEmpty())
        assertTrue(fakeAudio.spokenPrompts.isEmpty())
        assertTrue(fakeAudio.spokenAnimals.isEmpty())
    }

    @Test
    @Config(sdk = [36], qualifiers = "w1024dp-h600dp-land")
    fun lilypadHop_compactTablet_lockButtonNeverOverlapsPadsOrScenery() {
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
                viewModel.openGamelet("lilypadhop")
                viewModel.lockCurrentGamelet()
            }
            composeTestRule.mainClock.advanceTimeBy(500L)
            composeTestRule.onNodeWithTag("parent_hold_to_unlock_button").assertDoesNotExist()
            val toggleBounds = composeTestRule.onNodeWithTag("stage_header_toggle_button").getUnclippedBoundsInRoot()
            listOf(
                "lilypadhop_pad_0",
                "lilypadhop_pad_5",
                "lilypadhop_scenery_duck",
                "lilypadhop_scenery_dragonfly",
                "lilypadhop_scenery_cattails",
                "lilypadhop_scenery_cloud",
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
