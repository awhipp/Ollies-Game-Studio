package com.example

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import com.example.audio.SoundEffect
import com.example.gamelets.lettertrace.LetterGlyphs
import com.example.gamelets.lettertrace.LetterTraceGameletScreen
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
class LetterTraceUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun speaksOnlyOnColorPickLetterPickAndCompletion() {
        val audio = RecordingAudioCallbacks()
        composeTestRule.setContent {
            OlliesStudioTheme { LetterTraceGameletScreen(audio = audio) }
        }
        composeTestRule.onNodeWithTag("lettertrace_color_blue").performClick()
        assertEquals(listOf("Blue"), audio.spokenItems.map { it.first })
        audio.spokenItems.clear()

        listOf("next", "prev", "case_toggle", "case_toggle", "undo", "clear").forEach {
            composeTestRule.onNodeWithTag("lettertrace_$it").performClick()
        }
        assertTrue(audio.spokenItems.isEmpty())

        LetterGlyphs.getValue('A').forEach { path ->
            composeTestRule.onNodeWithTag("lettertrace_canvas").performTouchInput {
                down(Offset(path.first().x * width, path.first().y * height))
                path.drop(1).forEach { moveTo(Offset(it.x * width, it.y * height)) }
                up()
            }
        }
        composeTestRule.waitForIdle()
        assertEquals(listOf("A"), audio.spokenItems.map { it.first })
        assertTrue(SoundEffect.SPARKLE in audio.effects)
        audio.spokenItems.clear()

        composeTestRule.onNodeWithTag("lettertrace_letter_m").performScrollTo().performClick()
        assertEquals(listOf("M"), audio.spokenItems.map { it.first })
        assertTrue(audio.spokenPrompts.isEmpty())
    }

    @Test
    @Config(sdk = [36], qualifiers = "w1024dp-h600dp-land")
    fun compactTablet_controlsFitAndClearHeaderToggle() {
        val engine = createTestAudioEngine()
        val viewModel = StudioViewModel()
        try {
            composeTestRule.setContent {
                OlliesStudioTheme {
                    OlliesStudioApp(audioEngine = engine, onLockedStateChanged = {}, viewModel = viewModel)
                }
            }
            composeTestRule.runOnIdle { viewModel.openGamelet("lettertrace") }
            composeTestRule.waitForIdle()
            val toggle = composeTestRule.onNodeWithTag("stage_header_toggle_button").getUnclippedBoundsInRoot()
            val tags = listOf("canvas", "case_toggle", "prev", "next", "undo", "clear", "color_red", "color_rainbow", "letter_a")
            tags.forEach { tag ->
                val bounds = composeTestRule.onNodeWithTag("lettertrace_$tag").getUnclippedBoundsInRoot()
                assertFalse("Toggle overlaps $tag", toggle.overlaps(bounds))
                assertTrue("$tag off screen ($bounds)", bounds.bottom.value <= 600f && bounds.right.value <= 1024f)
                assertTrue("$tag too small ($bounds)", bounds.bottom.value - bounds.top.value >= 48f)
            }
        } finally {
            engine.release()
        }
    }
}
