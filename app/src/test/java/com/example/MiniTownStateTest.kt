package com.example

import com.example.gamelets.minitown.MAX_PUFFS
import com.example.gamelets.minitown.SceneryId
import com.example.gamelets.minitown.VehicleType
import com.example.gamelets.minitown.advanceMiniTown
import com.example.gamelets.minitown.buildTrackPolyline
import com.example.gamelets.minitown.createInitialMiniTownState
import com.example.gamelets.minitown.normalizeProgress
import com.example.gamelets.minitown.sampleTrackPose
import com.example.gamelets.minitown.selectVehicle
import com.example.gamelets.minitown.tapScenery
import com.example.gamelets.minitown.toggleAutoCruise
import com.example.gamelets.minitown.triggerGo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.hypot

class MiniTownStateTest {

    @Test
    fun trackProgress_wrapsCleanlyAndHasContinuousSeam() {
        assertEquals(0.25f, normalizeProgress(1.25f), 1e-4f)
        assertEquals(0.75f, normalizeProgress(-0.25f), 1e-4f)

        val start = sampleTrackPose(0f)
        val beforeSeam = sampleTrackPose(0.999f)
        val distAtSeam = hypot(start.xNorm - beforeSeam.xNorm, start.yNorm - beforeSeam.yNorm)
        assertTrue("Seam discontinuity too large: $distAtSeam", distAtSeam < 0.02f)

        val points = buildTrackPolyline(64)
        assertEquals(64, points.size)
        points.forEach { (x, y) ->
            assertTrue("Track X out of bounds: $x", x in 0.05f..0.95f)
            assertTrue("Track Y out of bounds: $y", y in 0.15f..0.96f)
        }
    }

    @Test
    fun selectVehicle_andAutoCruise_advanceWithBoundedPuffs() {
        var state = createInitialMiniTownState()
        assertEquals(VehicleType.TRAIN, state.selectedVehicle)

        state = selectVehicle(state, VehicleType.FIRE_TRUCK)
        assertEquals(VehicleType.FIRE_TRUCK, state.selectedVehicle)
        assertTrue(state.isSirenActive)

        state = toggleAutoCruise(state)
        assertTrue(state.isAutoCruising)
        val startProgress = state.trackProgress

        repeat(40) {
            state = advanceMiniTown(state, 0.05f)
        }
        assertTrue("Expected vehicle to move while cruising", state.trackProgress != startProgress)
        assertTrue("Expected puffs bounded <= $MAX_PUFFS, got ${state.puffs.size}", state.puffs.size <= MAX_PUFFS)
    }

    @Test
    fun triggerGo_boostsAndDecaysBackToRestWhenNotCruising() {
        var state = triggerGo(createInitialMiniTownState())
        assertTrue(state.boostVelocity > 0f)
        assertTrue(state.isMoving)

        repeat(60) {
            state = advanceMiniTown(state, 0.05f)
        }
        assertEquals(0f, state.boostVelocity, 1e-4f)
        assertFalse(state.isMoving)
    }

    @Test
    fun tapScenery_togglesCrossingGateAndTracksIndependentBounces() {
        var state = createInitialMiniTownState()
        assertFalse(state.crossingGateDown)

        val (downState, isDown) = tapScenery(state, SceneryId.CROSSING_GATE)
        assertTrue(isDown)
        assertTrue(downState.crossingGateDown)
        assertEquals(1, downState.bounceCount(SceneryId.CROSSING_GATE))
        assertEquals(0, downState.bounceCount(SceneryId.BARN_COW))

        state = tapScenery(downState, SceneryId.BARN_COW).first
        assertEquals(1, state.bounceCount(SceneryId.BARN_COW))

        val (upState, isDownAgain) = tapScenery(state, SceneryId.CROSSING_GATE)
        assertFalse(isDownAgain)
        assertFalse(upState.crossingGateDown)
        assertEquals(2, upState.bounceCount(SceneryId.CROSSING_GATE))
    }

    @Test
    fun sceneryLandmarks_areSpacedApartAndClearOfTrackCenterline() {
        val landmarks = SceneryId.entries
        val trackPoints = buildTrackPolyline(128)

        for (i in landmarks.indices) {
            val a = landmarks[i]
            for (j in i + 1 until landmarks.size) {
                val b = landmarks[j]
                val pairDist = hypot(a.xNorm - b.xNorm, a.yNorm - b.yNorm)
                assertTrue("$a and $b too close ($pairDist)", pairDist > 0.16f)
            }
            val minTrackDist = trackPoints.minOf { (tx, ty) -> hypot(tx - a.xNorm, ty - a.yNorm) }
            assertTrue("$a too close to track centerline ($minTrackDist)", minTrackDist > 0.11f)
        }
    }
}
