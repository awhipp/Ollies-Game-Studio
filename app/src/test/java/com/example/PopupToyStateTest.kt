package com.example

import com.example.gamelets.popup.DEFAULT_CRANK_STEP_RADIANS
import com.example.gamelets.popup.DefaultPopupFriendIds
import com.example.gamelets.popup.DragCrankTracker
import com.example.gamelets.popup.POPUP_RESOLVE_NOTE_INDEX
import com.example.gamelets.popup.POPUP_STEPS_TO_OPEN
import com.example.gamelets.popup.PopupMelodyNotes
import com.example.gamelets.popup.crankStep
import com.example.gamelets.popup.createInitialPopupToyState
import com.example.gamelets.popup.tapPoppedFriend
import com.example.gamelets.popup.tuckBackIn
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.random.Random

class PopupToyStateTest {

    @Test
    fun initialState_startsClosedWithValidFriendAndFullQueue() {
        val state = createInitialPopupToyState(random = Random(42))
        assertEquals(0, state.turnCount)
        assertFalse(state.isPopped)
        assertTrue(state.currentFriendId in DefaultPopupFriendIds)
        assertEquals(DefaultPopupFriendIds.size - 1, state.remainingQueue.size)
        assertFalse(state.currentFriendId in state.remainingQueue)
    }

    @Test
    fun crankStep_playsAscendingPentatonicBuildupAndPopsOnFinalTurn() {
        var state = createInitialPopupToyState(random = Random(7))
        val expectedFriend = state.currentFriendId
        val notes = mutableListOf<Int>()

        repeat(POPUP_STEPS_TO_OPEN - 1) { step ->
            val result = crankStep(state)
            assertFalse("Should not pop on turn ${step + 1}", result.didPop)
            assertFalse(result.nextState.isPopped)
            assertEquals(step + 1, result.nextState.turnCount)
            notes += result.noteIndex
            state = result.nextState
        }
        assertEquals(PopupMelodyNotes, notes)

        val popResult = crankStep(state)
        assertTrue(popResult.didPop)
        assertTrue(popResult.nextState.isPopped)
        assertEquals(POPUP_STEPS_TO_OPEN, popResult.nextState.turnCount)
        assertEquals(POPUP_RESOLVE_NOTE_INDEX, popResult.noteIndex)
        assertEquals(expectedFriend, popResult.friendId)
        assertEquals(1, popResult.nextState.sparkleTrigger)
    }

    @Test
    fun tapPoppedFriend_bouncesWithoutClosingOrChangingRound() {
        var state = createInitialPopupToyState(random = Random(9))
        // Tapping before popped is a no-op
        assertEquals(0, tapPoppedFriend(state).bounceTrigger)

        repeat(POPUP_STEPS_TO_OPEN) {
            state = crankStep(state).nextState
        }
        val bounced = tapPoppedFriend(state)
        assertTrue(bounced.isPopped)
        assertEquals(state.currentFriendId, bounced.currentFriendId)
        assertEquals(state.round, bounced.round)
        assertEquals(state.bounceTrigger + 1, bounced.bounceTrigger)
    }

    @Test
    fun tuckBackIn_cyclesAllFriendsWithoutImmediateRepeatAndResetsTurns() {
        val pool = listOf("lion", "dino", "star")
        var state = createInitialPopupToyState(friendPool = pool, random = Random(13))
        val seenFirstCycle = mutableSetOf(state.currentFriendId)

        repeat(pool.size - 1) {
            val prev = state.currentFriendId
            repeat(POPUP_STEPS_TO_OPEN) { state = crankStep(state).nextState }
            state = tuckBackIn(state, friendPool = pool, random = Random(13 + it))
            assertFalse(state.isPopped)
            assertEquals(0, state.turnCount)
            assertNotEquals(prev, state.currentFriendId)
            seenFirstCycle += state.currentFriendId
        }
        assertEquals(pool.toSet(), seenFirstCycle)

        // Reshuffle after exhaustion still avoids repeating immediately
        val lastBeforeReshuffle = state.currentFriendId
        state = tuckBackIn(state, friendPool = pool, random = Random(99))
        assertNotEquals(lastBeforeReshuffle, state.currentFriendId)
        assertEquals(pool.size, state.round)
    }

    @Test
    fun dragCrankTracker_handlesBothDirectionsWraparoundAndSmallJitter() {
        val tracker = DragCrankTracker(stepRadians = DEFAULT_CRANK_STEP_RADIANS)
        tracker.onDown(0f)

        // Tiny wiggle produces zero steps
        assertEquals(0, tracker.onMove(0.25f))

        // Counter-clockwise across 0 -> -pi/2 -> -pi -> +3pi/4
        assertEquals(0, tracker.onMove(-1.0f))
        assertEquals(1, tracker.onMove(-2.2f))

        // Wraparound from near -pi to +pi is a small delta, NOT a giant 2pi jump
        tracker.onDown((-PI + 0.1).toFloat())
        assertEquals(0, tracker.onMove((PI - 0.1).toFloat()))
        tracker.onUp()
    }
}
