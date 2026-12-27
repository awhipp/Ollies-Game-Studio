package com.example

import com.example.gamelets.busyboard.DOORBELL_GLOW_DURATION_SEC
import com.example.gamelets.busyboard.GEAR_CLICK_STEP_DEG
import com.example.gamelets.busyboard.MAX_GEAR_VELOCITY_DEG_PER_SEC
import com.example.gamelets.busyboard.createInitialBusyBoardState
import com.example.gamelets.busyboard.dragLatch
import com.example.gamelets.busyboard.dragSpinGears
import com.example.gamelets.busyboard.dragZipper
import com.example.gamelets.busyboard.pressDoorbell
import com.example.gamelets.busyboard.pressSpringButton
import com.example.gamelets.busyboard.releaseLatch
import com.example.gamelets.busyboard.stepBusyBoard
import com.example.gamelets.busyboard.tapSpinGears
import com.example.gamelets.busyboard.toggleLatchTapFallback
import com.example.gamelets.busyboard.toggleLightSwitch
import com.example.gamelets.busyboard.toggleZipperTapFallback
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class BusyBoardStateTest {

    @Test
    fun lightSwitchDoorbellAndSpring_toggleAndDecaySmoothly() {
        var state = createInitialBusyBoardState()
        assertTrue(state.lightOn)

        state = toggleLightSwitch(state)
        assertFalse(state.lightOn)
        state = toggleLightSwitch(state)
        assertTrue(state.lightOn)

        // Idle state returns identical instance without allocating a copy
        assertSame(state, stepBusyBoard(state, 0.016f))
        assertSame(state, stepBusyBoard(state, 0f))
        assertSame(state, stepBusyBoard(state, -0.05f))
        assertSame(state, stepBusyBoard(state, Float.NaN))
        assertSame(state, stepBusyBoard(state, Float.POSITIVE_INFINITY))

        state = pressDoorbell(state)
        assertEquals(1, state.doorbellPressCount)
        assertEquals(DOORBELL_GLOW_DURATION_SEC, state.doorbellGlowSec, 0.001f)
        // NaN dt must never poison glow state; dt > 0.05f clamps to 0.05f
        assertEquals(DOORBELL_GLOW_DURATION_SEC, stepBusyBoard(state, Float.NaN).doorbellGlowSec, 0.001f)
        assertEquals(DOORBELL_GLOW_DURATION_SEC - 0.05f, stepBusyBoard(state, 0.5f).doorbellGlowSec, 0.001f)
        repeat(25) { state = stepBusyBoard(state, 0.05f) }
        assertEquals(0f, state.doorbellGlowSec, 0.001f)

        state = pressSpringButton(state)
        assertEquals(1, state.springWobbleCount)
        assertEquals(1f, state.springEnergy, 0.001f)
        state = stepBusyBoard(state, 0.05f)
        assertTrue(state.springPhase > 0f)
        assertTrue(state.springEnergy in 0.1f..0.99f)
        repeat(45) { state = stepBusyBoard(state, 0.05f) }
        assertEquals(0f, state.springEnergy, 0.001f)
    }

    @Test
    fun gears_tapImpulseDragStepClicksWrapAndFrictionDecay() {
        var state = createInitialBusyBoardState()
        repeat(5) { state = tapSpinGears(state) }
        assertEquals(MAX_GEAR_VELOCITY_DEG_PER_SEC, state.gearAngularVelocityDegPerSec, 0.001f)

        // integrateGears = false pauses gear coasting while actively dragging
        val paused = stepBusyBoard(state, 0.05f, integrateGears = false)
        assertEquals(state.gearAngleDeg, paused.gearAngleDeg, 0.001f)
        assertEquals(state.gearAngularVelocityDegPerSec, paused.gearAngularVelocityDegPerSec, 0.001f)

        val beforeAngle = state.gearAngleDeg
        state = stepBusyBoard(state, 0.05f)
        assertTrue(state.gearAngleDeg > beforeAngle)
        assertTrue(state.gearAngularVelocityDegPerSec < MAX_GEAR_VELOCITY_DEG_PER_SEC)

        val (spunSmall, clickedSmall) = dragSpinGears(createInitialBusyBoardState(), 5f)
        assertFalse(clickedSmall)
        val (_, clickedAcross) = dragSpinGears(spunSmall, GEAR_CLICK_STEP_DEG)
        assertTrue(clickedAcross)

        // Counter-clockwise drag wraps cleanly within [0, 3600) and clamps extreme delta to ±120°
        val (ccw, ccwClicked) = dragSpinGears(createInitialBusyBoardState(), -200f)
        assertTrue(ccwClicked)
        assertEquals(3480f, ccw.gearAngleDeg, 0.001f)
        assertTrue(ccw.gearAngularVelocityDegPerSec < 0f)

        // Crossing 3600° wraps smoothly to 10° and reports one bucket click
        val nearWrap = createInitialBusyBoardState().copy(gearAngleDeg = 3590f)
        val (wrapped, wrapClicked) = dragSpinGears(nearWrap, 20f)
        assertEquals(10f, wrapped.gearAngleDeg, 0.001f)
        assertTrue(wrapClicked)

        // Non-finite drag deltas are ignored safely
        val (nanState, nanClicked) = dragSpinGears(spunSmall, Float.NaN)
        assertEquals(spunSmall, nanState)
        assertFalse(nanClicked)
        val (infState, infClicked) = dragSpinGears(spunSmall, Float.POSITIVE_INFINITY)
        assertEquals(spunSmall, infState)
        assertFalse(infClicked)
    }

    @Test
    fun zipperAndLatch_clampBoundsNonFiniteSnapCancelAndTapFallbacks() {
        val state = createInitialBusyBoardState()

        val (clampedLow, _) = dragZipper(state, -0.5f)
        assertEquals(0f, clampedLow.zipperProgress, 0.001f)
        val (zipped, crossed) = dragZipper(clampedLow, 0.65f)
        assertTrue(crossed)
        assertEquals(0.65f, zipped.zipperProgress, 0.001f)
        val (clampedHigh, _) = dragZipper(zipped, 1.8f)
        assertEquals(1f, clampedHigh.zipperProgress, 0.001f)

        // Non-finite zipper/latch targets are ignored safely
        assertEquals(zipped, dragZipper(zipped, Float.NaN).first)
        assertFalse(dragZipper(zipped, Float.NEGATIVE_INFINITY).second)
        assertEquals(0.4f, dragLatch(dragLatch(state, 0.4f), Float.NaN).latchSlideProgress, 0.001f)
        assertEquals(0.4f, dragLatch(dragLatch(state, 0.4f), Float.POSITIVE_INFINITY).latchSlideProgress, 0.001f)

        // Tap fallback toggles closed <-> open across exact 0.5f boundary
        assertEquals(1f, toggleZipperTapFallback(state.copy(zipperProgress = 0.49f)).zipperProgress, 0.001f)
        assertEquals(0f, toggleZipperTapFallback(state.copy(zipperProgress = 0.50f)).zipperProgress, 0.001f)

        // Latch below midpoint snaps back closed without change
        val partial = dragLatch(state, 0.42f)
        val (snappedClosed, changedClosed) = releaseLatch(partial)
        assertFalse(changedClosed)
        assertFalse(snappedClosed.latchOpen)
        assertEquals(0f, snappedClosed.latchSlideProgress, 0.001f)

        // Cancelled drag past midpoint restores closed state without changing
        val pastMid = dragLatch(state, 0.80f)
        val (cancelled, changedCancel) = releaseLatch(pastMid, cancelled = true)
        assertFalse(changedCancel)
        assertFalse(cancelled.latchOpen)
        assertEquals(0f, cancelled.latchSlideProgress, 0.001f)

        // Normal release past midpoint snaps open and reports changed = true
        val (snappedOpen, changedOpen) = releaseLatch(pastMid)
        assertTrue(changedOpen)
        assertTrue(snappedOpen.latchOpen)
        assertEquals(1f, snappedOpen.latchSlideProgress, 0.001f)

        // Starting from open: cancel restores open, drag below midpoint snaps closed
        val openPulledLow = dragLatch(snappedOpen, 0.25f)
        val (openCancelled, openCancelChanged) = releaseLatch(openPulledLow, cancelled = true)
        assertFalse(openCancelChanged)
        assertTrue(openCancelled.latchOpen)
        assertEquals(1f, openCancelled.latchSlideProgress, 0.001f)

        val (openSnappedClosed, openSnapChanged) = releaseLatch(openPulledLow)
        assertTrue(openSnapChanged)
        assertFalse(openSnappedClosed.latchOpen)
        assertEquals(0f, openSnappedClosed.latchSlideProgress, 0.001f)

        // Tap fallback flips open -> closed -> open
        val closedByTap = toggleLatchTapFallback(snappedOpen)
        assertFalse(closedByTap.latchOpen)
        assertEquals(0f, closedByTap.latchSlideProgress, 0.001f)
        assertTrue(toggleLatchTapFallback(closedByTap).latchOpen)
    }
}
