package com.example

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.DpRect
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.audio.SoundEffect
import com.example.gamelets.shapetrain.ShapeSorterTrainGameletScreen
import com.example.gamelets.shapetrain.TrainShapeSpec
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
class ShapeTrainUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun slotShape(slotIndex: Int): TrainShapeSpec {
        val node = composeTestRule.onNodeWithTag("shapetrain_slot_$slotIndex").fetchSemanticsNode()
        val desc = node.config.getOrNull(SemanticsProperties.ContentDescription)?.firstOrNull()
            ?: error("Missing contentDescription for slot $slotIndex")
        return TrainShapeSpec.entries.first { spec ->
            desc.startsWith(spec.id, ignoreCase = true)
        }
    }

    private fun dpCenterInPx(bounds: DpRect): Offset = with(composeTestRule.density) {
        Offset(
            x = (bounds.left.toPx() + bounds.right.toPx()) / 2f,
            y = (bounds.top.toPx() + bounds.bottom.toPx()) / 2f,
        )
    }

    private fun dpTopLeftInPx(bounds: DpRect): Offset = with(composeTestRule.density) {
        Offset(bounds.left.toPx(), bounds.top.toPx())
    }

    private fun dragTrayToPoint(
        trayTag: String,
        targetRootPx: Offset,
        midDragCheck: (() -> Unit)? = null,
    ) {
        val trayNode = composeTestRule.onNodeWithTag(trayTag)
        val trayBounds = trayNode.getUnclippedBoundsInRoot()
        val trayTopLeft = dpTopLeftInPx(trayBounds)
        val trayCenter = dpCenterInPx(trayBounds)
        val startLocal = trayCenter - trayTopLeft
        val endLocal = targetRootPx - trayTopLeft
        val midLocal = (startLocal + endLocal) / 2f

        trayNode.performTouchInput {
            down(startLocal)
            moveTo(midLocal)
        }
        composeTestRule.mainClock.advanceTimeBy(120L)
        midDragCheck?.invoke()
        trayNode.performTouchInput {
            moveTo(endLocal)
            up()
        }
        composeTestRule.mainClock.advanceTimeBy(160L)
    }

    @Test
    fun shapeTrain_engineEmitsOnlySfxAndZeroSpeechPrompts() {
        val fakeAudio = RecordingAudioCallbacks()
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            OlliesStudioTheme {
                ShapeSorterTrainGameletScreen(audio = fakeAudio)
            }
        }
        composeTestRule.mainClock.advanceTimeBy(120L)

        composeTestRule.onNodeWithTag("shapetrain_engine").performClick()
        composeTestRule.mainClock.advanceTimeBy(120L)

        assertTrue(fakeAudio.effects.contains(SoundEffect.TRAIN_CHOO))
        assertTrue(fakeAudio.spokenItems.isEmpty())
        assertTrue(fakeAudio.spokenPrompts.isEmpty())
    }

    @Test
    fun shapeTrain_dragOntoMatchingSlot_showsOverlayLoadsCarAndSpeaksOnce() {
        val fakeAudio = RecordingAudioCallbacks()
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            OlliesStudioTheme {
                ShapeSorterTrainGameletScreen(audio = fakeAudio)
            }
        }
        composeTestRule.mainClock.advanceTimeBy(120L)

        val shape = slotShape(0)
        val slotCenter = dpCenterInPx(composeTestRule.onNodeWithTag("shapetrain_slot_0").getUnclippedBoundsInRoot())

        dragTrayToPoint(
            trayTag = "shapetrain_tray_${shape.id}",
            targetRootPx = slotCenter,
            midDragCheck = {
                composeTestRule.onNodeWithTag("shapetrain_dragged_block").assertIsDisplayed()
            },
        )

        composeTestRule.onNodeWithTag("shapetrain_dragged_block").assertDoesNotExist()
        assertTrue(fakeAudio.effects.contains(SoundEffect.BLOCK_DROP))
        assertEquals(1, fakeAudio.spokenItems.size)
        assertTrue(fakeAudio.spokenItems.first().first.equals(shape.id, ignoreCase = true))
        assertTrue(fakeAudio.spokenPrompts.isEmpty())
        val filledDesc = composeTestRule.onNodeWithTag("shapetrain_slot_0")
            .fetchSemanticsNode().config.getOrNull(SemanticsProperties.ContentDescription)?.firstOrNull().orEmpty()
        assertTrue("Expected filled slot description, got: $filledDesc", filledDesc.contains("loaded", ignoreCase = true))
    }

    @Test
    fun shapeTrain_dragAllThreeBlocks_completesTrainAndIncrementsCount() {
        val fakeAudio = RecordingAudioCallbacks()
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            OlliesStudioTheme {
                ShapeSorterTrainGameletScreen(audio = fakeAudio)
            }
        }
        composeTestRule.mainClock.advanceTimeBy(120L)

        for (slotIndex in 0..2) {
            val shape = slotShape(slotIndex)
            val slotCenter = dpCenterInPx(
                composeTestRule.onNodeWithTag("shapetrain_slot_$slotIndex").getUnclippedBoundsInRoot(),
            )
            dragTrayToPoint(trayTag = "shapetrain_tray_${shape.id}", targetRootPx = slotCenter)
        }

        assertTrue(fakeAudio.effects.contains(SoundEffect.TRAIN_CHOO))
        assertTrue(fakeAudio.effects.contains(SoundEffect.SPARKLE))
        assertEquals(3, fakeAudio.spokenItems.size)
        assertTrue(fakeAudio.spokenPrompts.isEmpty())
        composeTestRule.onNodeWithTag("shapetrain_count_badge", useUnmergedTree = true)
            .assertExists()
        val countDesc = composeTestRule.onNodeWithTag("shapetrain_count_badge")
            .fetchSemanticsNode().config.getOrNull(SemanticsProperties.ContentDescription)?.firstOrNull().orEmpty()
        assertTrue("Expected count description for 1 train, got: $countDesc", countDesc.contains("1"))
    }

    @Test
    fun shapeTrain_dragOntoWrongSlot_bouncesWithoutSpeech() {
        val fakeAudio = RecordingAudioCallbacks()
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            OlliesStudioTheme {
                ShapeSorterTrainGameletScreen(audio = fakeAudio)
            }
        }
        composeTestRule.mainClock.advanceTimeBy(120L)

        val wrongShape = slotShape(1)
        val slot0Center = dpCenterInPx(composeTestRule.onNodeWithTag("shapetrain_slot_0").getUnclippedBoundsInRoot())

        dragTrayToPoint(trayTag = "shapetrain_tray_${wrongShape.id}", targetRootPx = slot0Center)

        assertTrue(fakeAudio.effects.contains(SoundEffect.BOING))
        assertFalse(fakeAudio.effects.contains(SoundEffect.BLOCK_DROP))
        assertTrue(fakeAudio.spokenItems.isEmpty())
        assertTrue(fakeAudio.spokenPrompts.isEmpty())
    }

    @Test
    fun shapeTrain_dragIntoEmptySpace_cancelsSilently() {
        val fakeAudio = RecordingAudioCallbacks()
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            OlliesStudioTheme {
                ShapeSorterTrainGameletScreen(audio = fakeAudio)
            }
        }
        composeTestRule.mainClock.advanceTimeBy(120L)

        val shape = slotShape(0)
        val playfieldBounds = composeTestRule.onNodeWithTag("shapetrain_playfield").getUnclippedBoundsInRoot()
        val emptyTopLeft = with(composeTestRule.density) {
            Offset(playfieldBounds.left.toPx() + 80f, playfieldBounds.top.toPx() + 80f)
        }

        dragTrayToPoint(trayTag = "shapetrain_tray_${shape.id}", targetRootPx = emptyTopLeft)

        composeTestRule.onNodeWithTag("shapetrain_dragged_block").assertDoesNotExist()
        assertTrue(fakeAudio.effects.isEmpty())
        assertTrue(fakeAudio.spokenItems.isEmpty())
        assertTrue(fakeAudio.spokenPrompts.isEmpty())
    }

    @Test
    fun shapeTrain_tapThenTap_stillMatchesAndSpeaksOnce() {
        val fakeAudio = RecordingAudioCallbacks()
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            OlliesStudioTheme {
                ShapeSorterTrainGameletScreen(audio = fakeAudio)
            }
        }
        composeTestRule.mainClock.advanceTimeBy(120L)

        val shape = slotShape(0)
        composeTestRule.onNodeWithTag("shapetrain_tray_${shape.id}").performClick()
        composeTestRule.mainClock.advanceTimeBy(120L)
        assertEquals(1, fakeAudio.spokenItems.size)

        composeTestRule.onNodeWithTag("shapetrain_slot_0").performClick()
        composeTestRule.mainClock.advanceTimeBy(120L)

        assertTrue(fakeAudio.effects.contains(SoundEffect.BLOCK_DROP))
        assertEquals(1, fakeAudio.spokenItems.size)
        assertTrue(fakeAudio.spokenPrompts.isEmpty())
    }

    @Test
    @Config(sdk = [36], qualifiers = "w1024dp-h600dp-land")
    fun shapeTrain_compactTablet_lockButtonNeverOverlapsCountOrEngine() {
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
                viewModel.openGamelet("shapetrain")
                viewModel.lockCurrentGamelet()
            }
            composeTestRule.mainClock.advanceTimeBy(500L)
            composeTestRule.onNodeWithTag("parent_hold_to_unlock_button").assertDoesNotExist()
            val toggleBounds = composeTestRule.onNodeWithTag("stage_header_toggle_button").getUnclippedBoundsInRoot()
            listOf("shapetrain_count_badge", "shapetrain_engine").forEach { tag ->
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
