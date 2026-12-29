package com.example

import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.example.audio.ItemSound
import com.example.audio.SoundEffect
import com.example.gamelets.abcsoundboard.AbcSoundboardGameletScreen
import com.example.ui.OlliesStudioApp
import com.example.ui.StudioViewModel
import com.example.ui.theme.OlliesStudioTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w1280dp-h800dp-land")
class AbcSoundboardUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun tappingLetter_speaksBarePhraseWithItsSoundOnly() {
        val audio = RecordingAudioCallbacks()
        composeTestRule.setContent {
            OlliesStudioTheme { AbcSoundboardGameletScreen(audio = audio) }
        }
        composeTestRule.onNodeWithTag("abcsoundboard_key_e").performClick()
        composeTestRule.onNodeWithTag("abcsoundboard_key_a").performClick()
        composeTestRule.onNodeWithTag("abcsoundboard_preview").performClick()

        assertEquals(
            listOf(
                "E. Elephant." to ItemSound.Animal("elephant"),
                "A. Apple." to ItemSound.Effect(SoundEffect.CHOMP),
            ),
            audio.itemSounds,
        )
        assertTrue(audio.spokenItems.isEmpty())
        assertTrue(audio.spokenPrompts.isEmpty())
    }

    @Test
    @Config(sdk = [36], qualifiers = "w1024dp-h600dp-land")
    fun compactTablet_allKeysAreLargeAndClearOfHeaderToggle() {
        val engine = createTestAudioEngine()
        val viewModel = StudioViewModel()
        try {
            composeTestRule.setContent {
                OlliesStudioTheme {
                    OlliesStudioApp(audioEngine = engine, onLockedStateChanged = {}, viewModel = viewModel)
                }
            }
            composeTestRule.runOnIdle { viewModel.openGamelet("abcsoundboard") }
            composeTestRule.waitForIdle()
            val toggle = composeTestRule.onNodeWithTag("stage_header_toggle_button").getUnclippedBoundsInRoot()
            ('a'..'z').forEach { letter ->
                val key = composeTestRule.onNodeWithTag("abcsoundboard_key_$letter").getUnclippedBoundsInRoot()
                assertFalse("Toggle overlaps $letter", toggle.overlaps(key))
                assertTrue("Key $letter too small ($key)", key.right.value - key.left.value >= 80f)
                assertTrue("Key $letter too short ($key)", key.bottom.value - key.top.value >= 90f)
                assertTrue("Key $letter off screen ($key)", key.bottom.value <= 600f && key.right.value <= 1024f)
            }
        } finally {
            engine.release()
        }
    }
}
