package com.example

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import com.example.audio.SoundEffect
import com.example.gamelets.abcsoup.AbcSoupGameletScreen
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
class AbcSoupUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun scoopStirAndFinish_speakOnlyBareLetters() {
        val audio = RecordingAudioCallbacks()
        // The pot animates forever, so frames are advanced by hand.
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            OlliesStudioTheme { AbcSoupGameletScreen(audio = audio) }
        }
        fun tap(tag: String) {
            composeTestRule.onNodeWithTag(tag).performClick()
            composeTestRule.mainClock.advanceTimeBy(50L)
        }
        composeTestRule.mainClock.advanceTimeBy(100L)
        tap("abcsoup_strip_m")
        composeTestRule.onNodeWithTag("abcsoup_pot").performTouchInput {
            down(Offset(width * 0.2f, height * 0.5f))
            repeat(8) { moveBy(Offset(width * 0.07f, 0f)) }
            up()
        }
        assertTrue(audio.spokenItems.isEmpty())
        assertTrue(SoundEffect.WATER_SPRINKLE in audio.effects)

        tap("abcsoup_tile_m")
        composeTestRule.mainClock.advanceTimeBy(1000L)
        composeTestRule.onNodeWithTag("abcsoup_tile_m").assertDoesNotExist()
        tap("abcsoup_strip_m")
        assertEquals(listOf("M", "M"), audio.spokenItems.map { it.first })
        assertTrue(SoundEffect.POP in audio.effects)

        composeTestRule.onNodeWithTag("abcsoup_reset").assertDoesNotExist()
        ('a'..'z').filter { it != 'm' }.forEach {
            tap("abcsoup_tile_$it")
        }
        assertEquals(27, audio.spokenItems.size)
        assertTrue(SoundEffect.SPARKLE in audio.effects)

        tap("abcsoup_reset")
        composeTestRule.onNodeWithTag("abcsoup_tile_m").assertExists()
        assertTrue(SoundEffect.CLEAR_PAGE in audio.effects)
        assertEquals(27, audio.spokenItems.size)
        assertTrue(audio.spokenPrompts.isEmpty())
    }

    @Test
    @Config(sdk = [36], qualifiers = "w1024dp-h600dp-land")
    fun compactTablet_stripAndTilesFitClearOfHeaderToggle() {
        val engine = createTestAudioEngine()
        val viewModel = StudioViewModel()
        try {
            composeTestRule.mainClock.autoAdvance = false
            composeTestRule.setContent {
                OlliesStudioTheme {
                    OlliesStudioApp(audioEngine = engine, onLockedStateChanged = {}, viewModel = viewModel)
                }
            }
            composeTestRule.runOnIdle { viewModel.openGamelet("abcsoup") }
            composeTestRule.mainClock.advanceTimeBy(1000L)
            val toggle = composeTestRule.onNodeWithTag("stage_header_toggle_button").getUnclippedBoundsInRoot()
            ('a'..'z').forEach { letter ->
                listOf("strip" to 48f, "tile" to 60f).forEach { (kind, minSize) ->
                    val bounds = composeTestRule.onNodeWithTag("abcsoup_${kind}_$letter").getUnclippedBoundsInRoot()
                    assertFalse("Toggle overlaps $kind $letter", toggle.overlaps(bounds))
                    assertTrue("$kind $letter too small ($bounds)", bounds.right.value - bounds.left.value >= minSize)
                    assertTrue("$kind $letter off screen ($bounds)", bounds.bottom.value <= 600f && bounds.right.value <= 1024f)
                }
            }
        } finally {
            engine.release()
        }
    }
}
