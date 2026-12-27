package com.example

import com.example.gamelets.stickers.MAX_STICKERS
import com.example.gamelets.stickers.MAX_UNDO_STEPS
import com.example.gamelets.stickers.STICKER_MARGIN_X
import com.example.gamelets.stickers.STICKER_MARGIN_Y
import com.example.gamelets.stickers.StickerBackdrop
import com.example.gamelets.stickers.bringStickerToFront
import com.example.gamelets.stickers.clampStickerPosition
import com.example.gamelets.stickers.clearStickers
import com.example.gamelets.stickers.createInitialStickerSceneState
import com.example.gamelets.stickers.hitTestSticker
import com.example.gamelets.stickers.moveSticker
import com.example.gamelets.stickers.pushUndoSnapshot
import com.example.gamelets.stickers.selectBackdrop
import com.example.gamelets.stickers.selectSticker
import com.example.gamelets.stickers.stampSticker
import com.example.gamelets.stickers.undoStickerAction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StickerSceneStateTest {

    @Test
    fun clampStickerPosition_enforcesSafeMargins() {
        val (minX, minY) = clampStickerPosition(-0.5f, -1.0f)
        val (maxX, maxY) = clampStickerPosition(1.5f, 2.0f)
        assertEquals(STICKER_MARGIN_X, minX, 1e-4f)
        assertEquals(STICKER_MARGIN_Y, minY, 1e-4f)
        assertEquals(1f - STICKER_MARGIN_X, maxX, 1e-4f)
        assertEquals(1f - STICKER_MARGIN_Y, maxY, 1e-4f)
    }

    @Test
    fun stampAndSelectBackdrop_preservePlacedStickersAndOrder() {
        var state = createInitialStickerSceneState()
        state = selectSticker(state, "cow")
        val first = stampSticker(state, 0.2f, 0.3f)
        assertTrue(first.didStamp)
        state = first.nextState

        state = selectBackdrop(state, StickerBackdrop.SPACE)
        state = selectSticker(state, "rocket")
        val second = stampSticker(state, 0.8f, 0.7f)
        assertTrue(second.didStamp)
        state = second.nextState

        assertEquals(StickerBackdrop.SPACE, state.backdrop)
        assertEquals(2, state.stickers.size)
        assertTrue(state.stickers[1].zOrder > state.stickers[0].zOrder)
        assertEquals("cow", state.stickers[0].stickerId)
        assertEquals("rocket", state.stickers[1].stickerId)
    }

    @Test
    fun hitTestAndBringToFront_pickTopmostStickerAndRaiseZOrder() {
        var state = createInitialStickerSceneState()
        state = stampSticker(state, 0.5f, 0.5f).nextState
        state = selectSticker(state, "duck")
        state = stampSticker(state, 0.5f, 0.5f).nextState

        val firstId = state.stickers[0].instanceId
        val secondId = state.stickers[1].instanceId

        val topHit = hitTestSticker(state, 0.5f, 0.5f, 0.08f, 0.1f)
        assertEquals(secondId, topHit?.instanceId)

        state = bringStickerToFront(state, firstId, bumpBounce = true)
        val raisedHit = hitTestSticker(state, 0.5f, 0.5f, 0.08f, 0.1f)
        assertEquals(firstId, raisedHit?.instanceId)
        assertEquals(2, raisedHit?.bounceTrigger)

        assertNull(hitTestSticker(state, 0.1f, 0.1f, 0.05f, 0.05f))
    }

    @Test
    fun moveUndoAndClear_restoreSnapshotsAndBoundUndoStack() {
        var state = createInitialStickerSceneState()
        assertFalse(undoStickerAction(state).second)
        assertFalse(clearStickers(state).second)

        state = stampSticker(state, 0.3f, 0.4f).nextState
        val id = state.stickers.single().instanceId

        // Simulate drag start + move past edge
        state = pushUndoSnapshot(state)
        state = moveSticker(state, id, 1.5f, -0.2f)
        assertEquals(1f - STICKER_MARGIN_X, state.stickers.single().xNorm, 1e-4f)
        assertEquals(STICKER_MARGIN_Y, state.stickers.single().yNorm, 1e-4f)

        // Undo drag move
        val afterUndoMove = undoStickerAction(state)
        assertTrue(afterUndoMove.second)
        state = afterUndoMove.first
        assertEquals(0.3f, state.stickers.single().xNorm, 1e-4f)
        assertEquals(0.4f, state.stickers.single().yNorm, 1e-4f)

        // One-tap Clear + Undo Clear restores sticker
        val afterClear = clearStickers(state)
        assertTrue(afterClear.second)
        assertTrue(afterClear.first.stickers.isEmpty())
        val restored = undoStickerAction(afterClear.first)
        assertTrue(restored.second)
        assertEquals(1, restored.first.stickers.size)

        // Undo stack stays bounded
        var capped = createInitialStickerSceneState()
        repeat(MAX_UNDO_STEPS + 5) { idx ->
            capped = stampSticker(capped, 0.2f + (idx % 5) * 0.1f, 0.5f).nextState
        }
        assertEquals(MAX_UNDO_STEPS, capped.undoStack.size)
    }

    @Test
    fun hardCap_stopsAtMaxStickersAndBumpsFeedbackWithoutDroppingExisting() {
        var state = createInitialStickerSceneState()
        repeat(MAX_STICKERS) { idx ->
            val result = stampSticker(state, 0.1f + (idx % 8) * 0.1f, 0.2f + (idx / 8) * 0.18f)
            assertTrue(result.didStamp)
            assertNotNull(result.placedSticker)
            state = result.nextState
        }
        assertTrue(state.isAtCapacity)
        val extra = stampSticker(state, 0.5f, 0.5f)
        assertFalse(extra.didStamp)
        assertNull(extra.placedSticker)
        assertEquals(MAX_STICKERS, extra.nextState.stickers.size)
        assertEquals(1, extra.nextState.capBounceTrigger)
        assertEquals(1L, extra.nextState.stickers.first().instanceId)
    }
}
