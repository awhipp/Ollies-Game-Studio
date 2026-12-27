package com.example

import com.example.gamelets.learn.AllAnimalIds
import com.example.gamelets.peekaboo.HidingSpotStyle
import com.example.gamelets.peekaboo.PEEKABOO_DOOR_COUNT
import com.example.gamelets.peekaboo.createInitialPeekabooState
import com.example.gamelets.peekaboo.hideAgain
import com.example.gamelets.peekaboo.tapDoor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class PeekabooStateTest {

    @Test
    fun initialState_hasSixClosedDistinctDoorsAndAnimals() {
        val state = createInitialPeekabooState(AllAnimalIds, Random(42))

        assertEquals(PEEKABOO_DOOR_COUNT, state.doors.size)
        assertEquals(0, state.round)
        assertEquals(0, state.revealedCount)
        assertFalse(state.allRevealed)
        assertEquals(HidingSpotStyle.entries.size, state.doors.map { it.style }.toSet().size)
        assertEquals(PEEKABOO_DOOR_COUNT, state.doors.map { it.animalId }.toSet().size)
        assertTrue(state.doors.all { !it.isRevealed && it.bounceTrigger == 0 })
    }

    @Test
    fun tapDoor_revealsClosedDoor_replaysOpenDoor_andTracksAllRevealed() {
        var state = createInitialPeekabooState(AllAnimalIds, Random(7))
        val targetAnimal = state.doors[2].animalId

        // First tap reveals door 2
        val firstTap = tapDoor(state, 2)
        state = firstTap.nextState
        assertTrue(firstTap.wasNewlyRevealed)
        assertEquals(targetAnimal, firstTap.animalId)
        assertTrue(state.doors[2].isRevealed)
        assertEquals(1, state.doors[2].bounceTrigger)
        assertEquals(1, state.revealedCount)
        assertFalse(state.allRevealed)

        // Second tap replays without closing
        val secondTap = tapDoor(state, 2)
        state = secondTap.nextState
        assertFalse(secondTap.wasNewlyRevealed)
        assertEquals(targetAnimal, secondTap.animalId)
        assertTrue(state.doors[2].isRevealed)
        assertEquals(2, state.doors[2].bounceTrigger)

        // Out-of-bounds tap is a safe no-op
        val badTap = tapDoor(state, 99)
        assertFalse(badTap.wasNewlyRevealed)
        assertEquals("", badTap.animalId)
        assertEquals(state, badTap.nextState)

        // Open remaining doors
        listOf(0, 1, 3, 4, 5).forEach { slot ->
            val res = tapDoor(state, slot)
            assertTrue(res.wasNewlyRevealed)
            state = res.nextState
        }
        assertTrue(state.allRevealed)
        assertEquals(PEEKABOO_DOOR_COUNT, state.revealedCount)
    }

    @Test
    fun hideAgain_closesAllDoors_incrementsRound_andReshufflesDistinctAnimals() {
        var state = createInitialPeekabooState(AllAnimalIds, Random(123))
        val initialAnimals = state.doors.map { it.animalId }
        state = tapDoor(state, 0).nextState
        state = tapDoor(state, 3).nextState

        val next = hideAgain(state, AllAnimalIds, Random(124))
        assertEquals(1, next.round)
        assertEquals(0, next.revealedCount)
        assertFalse(next.allRevealed)
        assertTrue(next.doors.all { !it.isRevealed && it.bounceTrigger == 0 })
        assertEquals(PEEKABOO_DOOR_COUNT, next.doors.map { it.animalId }.toSet().size)
        assertNotEquals(initialAnimals, next.doors.map { it.animalId })
    }
}
