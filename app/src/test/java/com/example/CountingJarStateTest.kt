package com.example

import com.example.gamelets.countingjar.DUMP_DURATION_SEC
import com.example.gamelets.countingjar.DropJarOutcome
import com.example.gamelets.countingjar.JAR_SLOTS
import com.example.gamelets.countingjar.JarItemTheme
import com.example.gamelets.countingjar.JarPhase
import com.example.gamelets.countingjar.MAX_JAR_COUNT
import com.example.gamelets.countingjar.createInitialCountingJarState
import com.example.gamelets.countingjar.dropJarItem
import com.example.gamelets.countingjar.dumpJar
import com.example.gamelets.countingjar.selectJarTheme
import com.example.gamelets.countingjar.stepCountingJar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class CountingJarStateTest {

    @Test
    fun dropJarItem_countsOneToTen_staysFullUntilExplicitDump() {
        val random = Random(17)
        var state = createInitialCountingJarState()
        assertEquals(0, state.count)
        assertEquals(JarItemTheme.STARS, state.theme)
        assertEquals(MAX_JAR_COUNT, JAR_SLOTS.size)

        // All 10 pyramid slots should be distinct
        assertEquals(MAX_JAR_COUNT, JAR_SLOTS.toSet().size)

        for (expected in 1 until MAX_JAR_COUNT) {
            val res = dropJarItem(state, random)
            assertEquals(DropJarOutcome.DROPPED, res.outcome)
            assertEquals(expected, res.newCount)
            state = res.nextState
            assertEquals(expected, state.count)
            assertFalse(state.isFull)
        }

        val tenth = dropJarItem(state, random)
        assertEquals(DropJarOutcome.FILLED_TO_TEN, tenth.outcome)
        assertEquals(MAX_JAR_COUNT, tenth.newCount)
        state = tenth.nextState
        assertTrue(state.isFull)
        assertEquals(1, state.celebrationTrigger)

        // Stepping well past settling never auto-dumps — items stay until Dump!
        repeat(120) {
            state = stepCountingJar(state, 0.05f)
        }
        assertEquals(JarPhase.FILLING, state.phase)
        assertEquals(MAX_JAR_COUNT, state.count)
        assertTrue(state.items.all { it.settled })

        // Tapping while full keeps all 10 items and bumps celebration trigger
        val extraTap = dropJarItem(state, random)
        assertEquals(DropJarOutcome.ALREADY_FULL, extraTap.outcome)
        assertEquals(MAX_JAR_COUNT, extraTap.nextState.count)
        assertEquals(2, extraTap.nextState.celebrationTrigger)
    }

    @Test
    fun selectJarTheme_preservesCountAndItems() {
        var state = createInitialCountingJarState(JarItemTheme.STARS)
        repeat(4) {
            state = dropJarItem(state, Random(it)).nextState
        }

        val marbles = selectJarTheme(state, JarItemTheme.MARBLES)
        assertEquals(JarItemTheme.MARBLES, marbles.theme)
        assertEquals(4, marbles.count)
        assertEquals(state.items, marbles.items)

        val ducks = selectJarTheme(marbles, JarItemTheme.DUCKS)
        assertEquals(JarItemTheme.DUCKS, ducks.theme)
        assertEquals(4, ducks.count)
    }

    @Test
    fun dumpJar_tumblesAndResets_andAllowsZeroWaitDropWhileDumping() {
        val random = Random(23)
        var state = createInitialCountingJarState()
        // Empty dump is a safe no-op
        assertEquals(state, dumpJar(state, random))

        repeat(5) {
            state = dropJarItem(state, random).nextState
        }
        val dumping = dumpJar(state, random)
        assertEquals(JarPhase.DUMPING, dumping.phase)
        assertEquals(0, dumping.count)
        assertEquals(1, dumping.dumpTrigger)

        val midDump = stepCountingJar(dumping, 0.05f)
        assertEquals(JarPhase.DUMPING, midDump.phase)
        assertTrue(midDump.items.any { it.dumpXFrac != 0f })

        // Zero-wait drop during dump starts next round at 1 immediately
        val instantDrop = dropJarItem(midDump, random)
        assertEquals(DropJarOutcome.DROPPED, instantDrop.outcome)
        assertEquals(JarPhase.FILLING, instantDrop.nextState.phase)
        assertEquals(1, instantDrop.newCount)

        // Full dump duration clears back to FILLING with 0 items
        var reset = dumping
        val steps = (DUMP_DURATION_SEC / 0.04f).toInt() + 2
        repeat(steps) {
            reset = stepCountingJar(reset, 0.04f)
        }
        assertEquals(JarPhase.FILLING, reset.phase)
        assertTrue(reset.items.isEmpty())
        assertEquals(0, reset.count)
    }
}
