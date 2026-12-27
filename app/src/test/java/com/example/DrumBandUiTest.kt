package com.example

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.audio.DrumInstrument
import com.example.gamelets.drums.DefaultDrumPads
import com.example.gamelets.drums.DrumBandGameletScreen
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
class DrumBandUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun drumBand_lockedUnlockButtonNeverOverlapsPads_andPadsDoNotOverlapEachOther() {
        verifyPadClearance()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w1024dp-h600dp-land")
    fun drumBand_compactTablet_padsFitWithoutOverlapAndClearUnlockButton() {
        verifyPadClearance()
    }

    private fun verifyPadClearance() {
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
                viewModel.openGamelet("drums")
                viewModel.lockCurrentGamelet()
            }
            composeTestRule.waitForIdle()

            val fieldBounds = composeTestRule.onNodeWithTag("drum_playfield").getUnclippedBoundsInRoot()
            assertTrue(fieldBounds.right > fieldBounds.left && fieldBounds.bottom > fieldBounds.top)

            composeTestRule.onNodeWithTag("parent_hold_to_unlock_button").assertDoesNotExist()
            composeTestRule.onNodeWithTag("stage_header_toggle_button").performClick()
            composeTestRule.waitForIdle()
            val overlayBounds = composeTestRule.onNodeWithTag("stage_header_overlay").getUnclippedBoundsInRoot()
            val unlockBounds = composeTestRule.onNodeWithTag("parent_hold_to_unlock_button").getUnclippedBoundsInRoot()
            assertTrue("Expected unlock inside overlay", unlockBounds.bottom <= overlayBounds.bottom)
            val padBounds = DefaultDrumPads.map { pad ->
                val bounds = composeTestRule.onNodeWithTag("drum_pad_${pad.instrument.id}").getUnclippedBoundsInRoot()
                assertTrue(
                    "Pad ${pad.instrument.id} ($bounds) must fit inside playfield ($fieldBounds)",
                    bounds.top >= fieldBounds.top && bounds.bottom <= fieldBounds.bottom &&
                        bounds.left >= fieldBounds.left && bounds.right <= fieldBounds.right,
                )
                pad.instrument.id to bounds
            }
            for (i in padBounds.indices) {
                for (j in i + 1 until padBounds.size) {
                    assertFalse(
                        "Pad ${padBounds[i].first} must not overlap ${padBounds[j].first}",
                        padBounds[i].second.overlaps(padBounds[j].second),
                    )
                }
            }
        } finally {
            audioEngine.release()
        }
    }

    @Test
    fun drumBand_multiTouchOutAndBackAndAccessibleTapsPlayInstrumentsWithZeroTts() {
        val fakeAudio = RecordingAudioCallbacks()
        composeTestRule.setContent {
            OlliesStudioTheme {
                DrumBandGameletScreen(audio = fakeAudio)
            }
        }

        // Simultaneous multi-touch on top-left (Cymbal) and bottom-right (Woodblock)
        composeTestRule.onNodeWithTag("drum_playfield").performTouchInput {
            down(pointerId = 0, position = Offset(width * 0.16f, height * 0.25f))
            down(pointerId = 1, position = Offset(width * 0.84f, height * 0.75f))
            up(pointerId = 0)
            up(pointerId = 1)
        }

        // Slide across bottom row: Snare -> Boom Drum -> Woodblock
        composeTestRule.onNodeWithTag("drum_playfield").performTouchInput {
            down(pointerId = 2, position = Offset(width * 0.16f, height * 0.75f))
            moveTo(pointerId = 2, position = Offset(width * 0.50f, height * 0.75f))
            moveTo(pointerId = 2, position = Offset(width * 0.84f, height * 0.75f))
            up(pointerId = 2)
        }

        // Slide outside playfield and re-enter Cymbal -> triggers again
        composeTestRule.onNodeWithTag("drum_playfield").performTouchInput {
            down(pointerId = 3, position = Offset(width * 0.16f, height * 0.25f))
            moveTo(pointerId = 3, position = Offset(-10f, height * 0.25f))
            moveTo(pointerId = 3, position = Offset(width * 0.16f, height * 0.25f))
            cancel()
        }

        // Accessibility tap on Triangle & Tambourine
        composeTestRule.onNodeWithTag("drum_pad_triangle").performSemanticsAction(SemanticsActions.OnClick)
        composeTestRule.onNodeWithTag("drum_pad_tambourine").performSemanticsAction(SemanticsActions.OnClick)

        assertEquals(
            listOf(
                DrumInstrument.CYMBAL,
                DrumInstrument.WOODBLOCK,
                DrumInstrument.SNARE,
                DrumInstrument.BOOM_DRUM,
                DrumInstrument.WOODBLOCK,
                DrumInstrument.CYMBAL,
                DrumInstrument.CYMBAL,
                DrumInstrument.TRIANGLE,
                DrumInstrument.TAMBOURINE,
            ),
            fakeAudio.drums,
        )
        assertTrue(fakeAudio.spokenPrompts.isEmpty())
        assertTrue(fakeAudio.spokenItems.isEmpty())
        assertTrue(fakeAudio.spokenAnimals.isEmpty())
        assertTrue(fakeAudio.notes.isEmpty())
        assertTrue(fakeAudio.effects.isEmpty())
    }
}
