package com.example

import com.example.gamelets.countingjar.DropJarOutcome
import com.example.gamelets.countingjar.JAR_ASPECT_RATIO
import com.example.gamelets.countingjar.JAR_DUMP_DURATION_SEC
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
import kotlin.math.hypot
import kotlin.random.Random

class CountingJarStateTest {

    @Test
    fun mixAndMatch_preservesPerItemKindsAcrossThemeSwitches() {
        val random = Random(17)
        var state = createInitialCountingJarState(JarItemTheme.STARS)
        state = dropJarItem(state, dropXFrac = 0.25f, random = random).nextState
        state = dropJarItem(state, dropXFrac = 0.50f, random = random).nextState

        state = selectJarTheme(state, JarItemTheme.MARBLES)
        state = dropJarItem(state, dropXFrac = 0.75f, random = random).nextState

        state = selectJarTheme(state, JarItemTheme.DUCKS)
        state = dropJarItem(state, dropXFrac = 0.40f, random = random).nextState

        assertEquals(4, state.count)
        assertEquals(JarItemTheme.DUCKS, state.selectedTheme)
        assertEquals(
            listOf(
                JarItemTheme.STARS,
                JarItemTheme.STARS,
                JarItemTheme.MARBLES,
                JarItemTheme.DUCKS,
            ),
            state.items.map { it.kind },
        )
    }

    @Test
    fun dropJarItem_fillsToTen_settlesPhysicallyWithoutOverlap_andStaysFull() {
        val random = Random(31)
        var state = createInitialCountingJarState()
        for (expected in 1 until MAX_JAR_COUNT) {
            val res = dropJarItem(state, random = random)
            assertEquals(DropJarOutcome.DROPPED, res.outcome)
            assertEquals(expected, res.newCount)
            state = res.nextState
            repeat(18) { state = stepCountingJar(state, 0.03f) }
        }

        val tenth = dropJarItem(state, random = random)
        assertEquals(DropJarOutcome.FILLED_TO_TEN, tenth.outcome)
        assertEquals(MAX_JAR_COUNT, tenth.newCount)
        state = tenth.nextState
        assertTrue(state.isFull)

        repeat(100) { state = stepCountingJar(state, 0.03f) }
        assertEquals(JarPhase.FILLING, state.phase)
        assertEquals(MAX_JAR_COUNT, state.count)

        // All 10 items remain inside the jar walls and separated cleanly
        state.items.forEach { item ->
            assertFalse(item.xFrac.isNaN() || item.yFrac.isNaN())
            assertTrue("Expected x in jar bounds, got ${item.xFrac}", item.xFrac in 0.08f..0.92f)
            assertTrue("Expected y in jar bounds, got ${item.yFrac}", item.yFrac in -0.25f..0.96f)
        }
        for (i in state.items.indices) {
            for (j in i + 1 until state.items.size) {
                val a = state.items[i]
                val b = state.items[j]
                val dist = hypot(b.xFrac - a.xFrac, (b.yFrac - a.yFrac) * JAR_ASPECT_RATIO)
                assertTrue(
                    "Expected minimal overlap between items $i and $j (dist=$dist, min=${a.radiusFrac + b.radiusFrac})",
                    dist >= (a.radiusFrac + b.radiusFrac) - 0.025f,
                )
            }
        }

        val extra = dropJarItem(state, random = random)
        assertEquals(DropJarOutcome.ALREADY_FULL, extra.outcome)
        assertEquals(MAX_JAR_COUNT, extra.nextState.count)
    }

    @Test
    fun dumpJar_tiltsAndPhysicallyPoursOut_andAllowsZeroWaitDrop() {
        val random = Random(23)
        var state = createInitialCountingJarState()
        assertEquals(state, dumpJar(state, random))

        repeat(4) {
            state = dropJarItem(state, random = random).nextState
        }
        repeat(40) { state = stepCountingJar(state, 0.03f) }

        val dumping = dumpJar(state, random)
        assertEquals(JarPhase.DUMPING, dumping.phase)
        assertEquals(0, dumping.count)
        assertEquals(1, dumping.dumpTrigger)

        val midDump = stepCountingJar(dumping, 0.05f)
        assertTrue(midDump.tiltDeg > 0f)

        // Zero-wait drop during dump immediately starts next round at 1
        val instant = dropJarItem(midDump, dropXFrac = 0.5f, random = random)
        assertEquals(DropJarOutcome.DROPPED, instant.outcome)
        assertEquals(JarPhase.FILLING, instant.nextState.phase)
        assertEquals(1, instant.newCount)

        // Full pour empties back to FILLING
        var poured = dumping
        val steps = (JAR_DUMP_DURATION_SEC / 0.04f).toInt() + 4
        repeat(steps) {
            poured = stepCountingJar(poured, 0.04f)
        }
        assertEquals(JarPhase.FILLING, poured.phase)
        assertTrue(poured.items.isEmpty())
    }
}
