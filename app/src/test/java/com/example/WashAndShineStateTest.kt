package com.example

import com.example.gamelets.wash.DefaultWashSubjects
import com.example.gamelets.wash.WASH_COMPLETION_THRESHOLD
import com.example.gamelets.wash.advanceWashSubject
import com.example.gamelets.wash.createInitialWashState
import com.example.gamelets.wash.generateMessBlobs
import com.example.gamelets.wash.mapWashPointerToNorm
import com.example.gamelets.wash.playAgainWash
import com.example.gamelets.wash.scrubAt
import com.example.gamelets.wash.selectWashSubject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.ceil
import kotlin.random.Random

class WashAndShineStateTest {

    @Test
    fun generateMessBlobs_isDeterministicForSeedAndStaysInBounds() {
        val first = generateMessBlobs(Random(42))
        val second = generateMessBlobs(Random(42))

        assertEquals(first, second)
        assertTrue("Expected rich blob coverage", first.size >= 25)
        first.forEach { blob ->
            assertTrue(blob.xNorm in 0.1f..0.9f)
            assertTrue(blob.yNorm in 0.1f..0.9f)
            assertTrue(blob.radiusNorm > 0.08f)
            assertFalse(blob.cleared)
        }
    }

    @Test
    fun scrubAt_clearsNearbyBlobsAndLeavesDistantBlobsIntact() {
        val state = createInitialWashState(subjectId = "dog", random = Random(7))
        val target = state.blobs.first()
        val result = scrubAt(state, target.xNorm, target.yNorm, brushRadiusNorm = 0.04f)

        assertTrue(result.clearedBlobIds.contains(target.id))
        assertTrue(result.nextState.clearedCount >= 1)
        assertTrue(result.nextState.remainingCount > 0)
        assertFalse(result.didComplete)
    }

    @Test
    fun scrubAt_autoCompletesAtThresholdAndFiresExactlyOnce() {
        var state = createInitialWashState(subjectId = "duck", random = Random(11))
        val total = state.totalCount
        val targetBeforeThreshold = ceil(total * WASH_COMPLETION_THRESHOLD).toInt() - 1

        // Pre-clear just under threshold to verify isComplete stays false
        val partialBlobs = state.blobs.mapIndexed { idx, blob ->
            blob.copy(cleared = idx < targetBeforeThreshold)
        }
        state = state.copy(blobs = partialBlobs)
        assertFalse(state.isComplete)
        assertTrue(state.clearedFraction < WASH_COMPLETION_THRESHOLD)

        // Scrub the next uncleared blob to cross >= 85%
        val triggerBlob = state.blobs.first { !it.cleared }
        val completedResult = scrubAt(state, triggerBlob.xNorm, triggerBlob.yNorm, brushRadiusNorm = 0.01f)
        assertTrue(completedResult.didComplete)
        assertTrue(completedResult.nextState.isComplete)
        assertEquals(0, completedResult.nextState.remainingCount)
        assertEquals(1, completedResult.nextState.celebrationTrigger)
        assertTrue(completedResult.autoClearedBlobIds.isNotEmpty())

        // Subsequent scrubs after completion are no-ops
        val again = scrubAt(completedResult.nextState, 0.5f, 0.5f)
        assertFalse(again.didComplete)
        assertTrue(again.clearedBlobIds.isEmpty())
        assertTrue(again.autoClearedBlobIds.isEmpty())
        assertEquals(1, again.nextState.celebrationTrigger)
    }

    @Test
    fun selectSubjectAndPlayAgain_resetMessAndIncrementRound() {
        var state = createInitialWashState(subjectId = "dog", random = Random(5))
        // Sweep across entire board to finish
        for (row in 0..4) {
            for (col in 0..4) {
                state = scrubAt(
                    state,
                    xNorm = 0.15f + col * 0.175f,
                    yNorm = 0.18f + row * 0.16f,
                ).nextState
            }
        }
        assertTrue(state.isComplete)

        // Switch picture resets mess cleanly
        val switched = selectWashSubject(state, "rocket", Random(9))
        assertEquals("rocket", switched.activeSubjectId)
        assertFalse(switched.isComplete)
        assertEquals(0, switched.clearedCount)
        assertEquals(1, switched.round)

        // Play Again re-messes the current picture
        val replayed = playAgainWash(switched, Random(12))
        assertEquals("rocket", replayed.activeSubjectId)
        assertFalse(replayed.isComplete)
        assertEquals(0, replayed.clearedCount)
        assertEquals(2, replayed.round)
    }

    @Test
    fun advanceWashSubject_cyclesThroughAllSubjectsAndResetsMess() {
        var state = createInitialWashState(subjectId = DefaultWashSubjects.first().id, random = Random(3))
        state = state.copy(isComplete = true, blobs = state.blobs.map { it.copy(cleared = true) })

        val seen = mutableListOf(state.activeSubjectId)
        repeat(DefaultWashSubjects.size) { idx ->
            state = advanceWashSubject(state, Random(10 + idx))
            assertFalse(state.isComplete)
            assertEquals(0, state.clearedCount)
            assertEquals(idx + 1, state.round)
            seen += state.activeSubjectId
        }

        val expectedOrder = DefaultWashSubjects.map { it.id } + DefaultWashSubjects.first().id
        assertEquals(expectedOrder, seen)
    }

    @Test
    fun mapWashPointerToNorm_mapsCenteredSquareCorrectly() {
        val (nx, ny) = mapWashPointerToNorm(x = 500f, y = 300f, width = 1000f, height = 600f)
        assertEquals(0.5f, nx, 0.001f)
        assertEquals(0.5f, ny, 0.001f)
    }
}
