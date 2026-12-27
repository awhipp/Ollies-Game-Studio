package com.example

import com.example.gamelets.paintbycolor.PaintTemplate
import com.example.gamelets.paintbycolor.clearActiveTemplate
import com.example.gamelets.paintbycolor.createInitialPaintByColorState
import com.example.gamelets.paintbycolor.fillSegment
import com.example.gamelets.paintbycolor.hitTestSegment
import com.example.gamelets.paintbycolor.mapCanvasPointToTemplateNorm
import com.example.gamelets.paintbycolor.selectPaintColor
import com.example.gamelets.paintbycolor.selectPaintTemplate
import com.example.gamelets.paintbycolor.templateSegments
import com.example.gamelets.paintbycolor.undoActiveTemplate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PaintByColorStateTest {

    @Test
    fun hitTest_everySegmentTapCenterHitsItsOwnSegmentAcrossAllTemplates() {
        PaintTemplate.entries.forEach { template ->
            val segments = templateSegments(template)
            assertTrue("Template $template should have segments", segments.isNotEmpty())
            segments.forEach { segment ->
                val hit = hitTestSegment(template, segment.tapCenter.x, segment.tapCenter.y)
                assertNotNull(
                    "Expected hit at ${segment.tapCenter} for ${template.id}.${segment.id}",
                    hit,
                )
                assertEquals(
                    "Wrong segment at ${segment.tapCenter} for ${template.id}",
                    segment.id,
                    hit?.id,
                )
            }
        }
    }

    @Test
    fun hitTest_returnsNullOutsideBoundsAndEmptySpace() {
        assertNull(hitTestSegment(PaintTemplate.DINO, -0.1f, 0.5f))
        assertNull(hitTestSegment(PaintTemplate.DINO, 0.5f, 1.2f))
        assertNull(hitTestSegment(PaintTemplate.RAINBOW, 0.05f, 0.05f))
        assertNull(hitTestSegment(PaintTemplate.ROCKET, 0.1f, 0.9f))
    }

    @Test
    fun mapCanvasPointToTemplateNorm_centersSquareViewportOnLandscapeCanvas() {
        val center = mapCanvasPointToTemplateNorm(
            x = 500f,
            y = 300f,
            canvasWidth = 1000f,
            canvasHeight = 600f,
            paddingFraction = 0.04f,
        )
        assertEquals(0.5f, center.x, 0.001f)
        assertEquals(0.5f, center.y, 0.001f)

        val outsideLeft = mapCanvasPointToTemplateNorm(
            x = 100f,
            y = 300f,
            canvasWidth = 1000f,
            canvasHeight = 600f,
            paddingFraction = 0.04f,
        )
        assertTrue("Wide landscape letterbox area should map left of 0", outsideLeft.x < 0f)
    }

    @Test
    fun fillUndoClear_preservesFillsAcrossTemplatesAndRestoresAfterClear() {
        var state = createInitialPaintByColorState()
        assertFalse(state.canUndo)
        assertFalse(state.canClear)

        // Fill Dino body red, then redundant tap is a no-op
        val firstFill = fillSegment(state, "body")
        assertTrue(firstFill.didFill)
        assertFalse(firstFill.didCompleteTemplate)
        state = firstFill.nextState
        assertEquals("red", state.activeFills["body"])
        assertTrue(state.canUndo)
        assertTrue(state.canClear)

        val redundant = fillSegment(state, "body")
        assertFalse(redundant.didFill)

        // Switch to Rainbow and fill outer band blue — Dino keeps its red body
        state = selectPaintTemplate(state, PaintTemplate.RAINBOW)
        state = selectPaintColor(state, "blue")
        state = fillSegment(state, "band_outer").nextState
        assertEquals("blue", state.activeFills["band_outer"])

        state = selectPaintTemplate(state, PaintTemplate.DINO)
        assertEquals("red", state.activeFills["body"])

        // Clear wipes Dino, and Undo brings Dino back immediately
        val cleared = clearActiveTemplate(state)
        assertTrue(cleared.didClear)
        state = cleared.nextState
        assertTrue(state.activeFills.isEmpty())
        assertTrue(state.canUndo)

        val undoneClear = undoActiveTemplate(state)
        assertTrue(undoneClear.didUndo)
        state = undoneClear.nextState
        assertEquals("red", state.activeFills["body"])

        // Second Undo restores blank Dino
        state = undoActiveTemplate(state).nextState
        assertTrue(state.activeFills.isEmpty())
        assertFalse(state.canUndo)
    }

    @Test
    fun completion_firesExactlyOnceUntilClearedAndRepainted() {
        var state = selectPaintTemplate(createInitialPaintByColorState(), PaintTemplate.RAINBOW)
        val segments = templateSegments(PaintTemplate.RAINBOW)

        segments.dropLast(1).forEach { seg ->
            val result = fillSegment(state, seg.id)
            assertTrue(result.didFill)
            assertFalse(result.didCompleteTemplate)
            state = result.nextState
        }

        val finalResult = fillSegment(state, segments.last().id)
        assertTrue(finalResult.didFill)
        assertTrue(finalResult.didCompleteTemplate)
        state = finalResult.nextState
        assertEquals(1, state.celebrationTrigger)

        // Recoloring an already-complete picture does not re-trigger celebration
        state = selectPaintColor(state, "purple")
        val recolor = fillSegment(state, segments.first().id)
        assertTrue(recolor.didFill)
        assertFalse(recolor.didCompleteTemplate)
        assertEquals(1, recolor.nextState.celebrationTrigger)

        // Clearing resets completion eligibility
        state = clearActiveTemplate(recolor.nextState).nextState
        segments.forEach { seg ->
            state = fillSegment(state, seg.id).nextState
        }
        assertEquals(2, state.celebrationTrigger)
    }
}
