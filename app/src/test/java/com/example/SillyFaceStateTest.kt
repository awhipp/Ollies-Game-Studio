package com.example

import com.example.gamelets.sillyface.FaceAccessory
import com.example.gamelets.sillyface.FaceEyes
import com.example.gamelets.sillyface.FaceHat
import com.example.gamelets.sillyface.FaceMouth
import com.example.gamelets.sillyface.FaceNose
import com.example.gamelets.sillyface.SillyFaceCategory
import com.example.gamelets.sillyface.SillyFaceState
import com.example.gamelets.sillyface.createInitialSillyFaceState
import com.example.gamelets.sillyface.cycleCategory
import com.example.gamelets.sillyface.resetSillyFace
import com.example.gamelets.sillyface.shuffleSillyFace
import com.example.gamelets.sillyface.tickleFace
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class SillyFaceStateTest {

    @Test
    fun cycleCategory_wrapsAroundAndIsolatesOtherCategories() {
        var state = createInitialSillyFaceState()
        val seenHats = mutableListOf(state.hat)
        repeat(FaceHat.entries.size) {
            state = cycleCategory(state, SillyFaceCategory.HAT)
            seenHats += state.hat
            assertEquals(FaceEyes.HAPPY, state.eyes)
            assertEquals(FaceNose.BUTTON, state.nose)
            assertEquals(FaceMouth.BIG_GRIN, state.mouth)
            assertEquals(FaceAccessory.NONE, state.accessory)
        }
        assertEquals(FaceHat.entries.toSet(), seenHats.dropLast(1).toSet())
        assertEquals(seenHats.first(), seenHats.last())

        val seenEyes = mutableListOf(state.eyes)
        repeat(FaceEyes.entries.size) {
            state = cycleCategory(state, SillyFaceCategory.EYES)
            seenEyes += state.eyes
            assertEquals(FaceHat.PARTY_HAT, state.hat)
        }
        assertEquals(FaceEyes.entries.toSet(), seenEyes.dropLast(1).toSet())
        assertEquals(seenEyes.first(), seenEyes.last())

        val seenNoses = mutableListOf(state.nose)
        repeat(FaceNose.entries.size) {
            state = cycleCategory(state, SillyFaceCategory.NOSE)
            seenNoses += state.nose
            assertEquals(FaceEyes.HAPPY, state.eyes)
        }
        assertEquals(FaceNose.entries.toSet(), seenNoses.dropLast(1).toSet())
        assertEquals(seenNoses.first(), seenNoses.last())

        val seenMouths = mutableListOf(state.mouth)
        repeat(FaceMouth.entries.size) {
            state = cycleCategory(state, SillyFaceCategory.MOUTH)
            seenMouths += state.mouth
            assertEquals(FaceNose.BUTTON, state.nose)
        }
        assertEquals(FaceMouth.entries.toSet(), seenMouths.dropLast(1).toSet())
        assertEquals(seenMouths.first(), seenMouths.last())

        val seenAccessories = mutableListOf(state.accessory)
        repeat(FaceAccessory.entries.size) {
            state = cycleCategory(state, SillyFaceCategory.ACCESSORY)
            seenAccessories += state.accessory
            assertEquals(FaceMouth.BIG_GRIN, state.mouth)
        }
        assertEquals(FaceAccessory.entries.toSet(), seenAccessories.dropLast(1).toSet())
        assertEquals(seenAccessories.first(), seenAccessories.last())

        val totalCycles = FaceHat.entries.size +
            FaceEyes.entries.size +
            FaceNose.entries.size +
            FaceMouth.entries.size +
            FaceAccessory.entries.size
        assertEquals(totalCycles, state.giggleTrigger)
        assertEquals(0, state.sparkleTrigger)
    }

    @Test
    fun shuffleSillyFace_alwaysChangesAppearance_includingLastEnumWraparound() {
        val initial = createInitialSillyFaceState()
        val zeroRng = object : Random() {
            override fun nextBits(bitCount: Int): Int = 0
            override fun nextInt(until: Int): Int = 0
        }

        val forcedChange = shuffleSillyFace(initial, zeroRng)
        assertFalse(forcedChange.hasSameAppearance(initial))
        assertEquals(FaceHat.CROWN, forcedChange.hat)
        assertEquals(initial.giggleTrigger + 1, forcedChange.giggleTrigger)
        assertEquals(initial.sparkleTrigger + 1, forcedChange.sparkleTrigger)

        // Collision when every part is at its last enum index must wrap hat cleanly back to PARTY_HAT
        val lastState = SillyFaceState(
            hat = FaceHat.entries.last(),
            eyes = FaceEyes.entries.last(),
            nose = FaceNose.entries.last(),
            mouth = FaceMouth.entries.last(),
            accessory = FaceAccessory.entries.last(),
        )
        val lastIndexRng = object : Random() {
            override fun nextBits(bitCount: Int): Int = 0
            override fun nextInt(until: Int): Int = until - 1
        }
        val wrappedChange = shuffleSillyFace(lastState, lastIndexRng)
        assertFalse(wrappedChange.hasSameAppearance(lastState))
        assertEquals(FaceHat.PARTY_HAT, wrappedChange.hat)

        // Seeded sweep across multiple shuffles verifies difference and trigger progression
        var current = initial
        val seeded = Random(42)
        repeat(25) {
            val next = shuffleSillyFace(current, seeded)
            assertFalse(next.hasSameAppearance(current))
            assertEquals(current.giggleTrigger + 1, next.giggleTrigger)
            assertEquals(current.sparkleTrigger + 1, next.sparkleTrigger)
            current = next
        }
    }

    @Test
    fun resetAndTickle_updateExpectedPartsAndTriggers() {
        var state = createInitialSillyFaceState()
        state = cycleCategory(state, SillyFaceCategory.HAT)
        state = cycleCategory(state, SillyFaceCategory.ACCESSORY)
        val shuffled = shuffleSillyFace(state, Random(7))

        val tickled = tickleFace(shuffled)
        assertTrue(tickled.hasSameAppearance(shuffled))
        assertEquals(shuffled.giggleTrigger + 1, tickled.giggleTrigger)
        assertEquals(shuffled.sparkleTrigger, tickled.sparkleTrigger)

        val reset = resetSillyFace(tickled)
        assertTrue(reset.hasSameAppearance(createInitialSillyFaceState()))
        assertEquals(tickled.giggleTrigger + 1, reset.giggleTrigger)
        assertEquals(tickled.sparkleTrigger, reset.sparkleTrigger)
    }
}
