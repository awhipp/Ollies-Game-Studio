package com.example

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.audio.SoundEffect
import com.example.gamelets.fireflies.FireflyLanternGameletScreen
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
class FireflyLanternUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun fireflyLantern_catchSpeaksBareCount_sceneryAndLanternEmitNoPrompts() {
        val fakeAudio = RecordingAudioCallbacks()
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            OlliesStudioTheme {
                FireflyLanternGameletScreen(audio = fakeAudio)
            }
        }
        composeTestRule.mainClock.advanceTimeBy(120L)

        composeTestRule.onNodeWithTag("fireflies_playfield")
            .performSemanticsAction(SemanticsActions.OnClick)
        composeTestRule.mainClock.advanceTimeBy(600L)

        assertEquals(listOf("One" to 0), fakeAudio.spokenItems)
        assertTrue(fakeAudio.effects.contains(SoundEffect.SPARKLE))
        assertTrue(fakeAudio.spokenPrompts.isEmpty())

        fakeAudio.spokenItems.clear()
        fakeAudio.effects.clear()
        composeTestRule.onNodeWithTag("fireflies_lantern").performClick()
        composeTestRule.onNodeWithTag("fireflies_scenery_moon").performClick()
        composeTestRule.onNodeWithTag("fireflies_scenery_owl").performClick()
        composeTestRule.onNodeWithTag("fireflies_scenery_reeds").performClick()
        composeTestRule.mainClock.advanceTimeBy(200L)

        assertTrue(fakeAudio.spokenItems.isEmpty())
        assertTrue(fakeAudio.spokenPrompts.isEmpty())
        assertTrue(fakeAudio.notes.isNotEmpty())
    }

    @Test
    @Config(sdk = [36], qualifiers = "w1024dp-h600dp-land")
    fun fireflyLantern_compactTablet_lockButtonNeverOverlapsInteractiveControls() {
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
                viewModel.openGamelet("fireflies")
                viewModel.lockCurrentGamelet()
            }
            composeTestRule.mainClock.advanceTimeBy(500L)
            composeTestRule.onNodeWithTag("parent_hold_to_unlock_button").assertDoesNotExist()
            val toggleBounds = composeTestRule.onNodeWithTag("stage_header_toggle_button").getUnclippedBoundsInRoot()
            listOf(
                "fireflies_lantern",
                "fireflies_count_badge",
                "fireflies_scenery_moon",
                "fireflies_scenery_owl",
                "fireflies_scenery_reeds",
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
