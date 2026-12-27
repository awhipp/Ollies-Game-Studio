package com.example

import com.example.gamelets.feedfriend.BELLY_BOUNCE_DURATION_SEC
import com.example.gamelets.feedfriend.CHOMP_DURATION_SEC
import com.example.gamelets.feedfriend.FLY_DURATION_SEC
import com.example.gamelets.feedfriend.FriendMood
import com.example.gamelets.feedfriend.HAPPY_DURATION_SEC
import com.example.gamelets.feedfriend.MOUTH_CENTER_NORM_X
import com.example.gamelets.feedfriend.MOUTH_CENTER_NORM_Y
import com.example.gamelets.feedfriend.MOUTH_SNAP_RADIUS_NORM
import com.example.gamelets.feedfriend.SnackKind
import com.example.gamelets.feedfriend.computeAnticipationMouthOpen
import com.example.gamelets.feedfriend.computeDinoMetrics
import com.example.gamelets.feedfriend.createInitialFeedFriendState
import com.example.gamelets.feedfriend.isInsideMouthSnapCircle
import com.example.gamelets.feedfriend.isInsideMouthSnapZone
import com.example.gamelets.feedfriend.releaseDraggedSnack
import com.example.gamelets.feedfriend.startDraggingSnack
import com.example.gamelets.feedfriend.stepFeedFriend
import com.example.gamelets.feedfriend.tapToFeedSnack
import com.example.gamelets.feedfriend.updateDragPosition
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FeedFriendStateTest {

    @Test
    fun magneticMouthHitTesting_andAspectTrueSnapCircle_respectBounds() {
        assertTrue(isInsideMouthSnapZone(MOUTH_CENTER_NORM_X, MOUTH_CENTER_NORM_Y))
        assertTrue(isInsideMouthSnapZone(MOUTH_CENTER_NORM_X + MOUTH_SNAP_RADIUS_NORM * 0.99f, MOUTH_CENTER_NORM_Y))
        assertFalse(isInsideMouthSnapZone(MOUTH_CENTER_NORM_X + MOUTH_SNAP_RADIUS_NORM + 0.05f, MOUTH_CENTER_NORM_Y))
        assertFalse(isInsideMouthSnapZone(MOUTH_CENTER_NORM_X, MOUTH_CENTER_NORM_Y, snapRadius = 0f))
        assertFalse(isInsideMouthSnapZone(MOUTH_CENTER_NORM_X, MOUTH_CENTER_NORM_Y, snapRadius = -0.1f))

        val metrics = computeDinoMetrics(stageWidthPx = 1280f, stageHeightPx = 731f, bottomReservedPx = 150f)
        val mouthNormY = metrics.mouthY / 731f
        assertTrue(isInsideMouthSnapCircle(0.50f, mouthNormY, 1280f, 731f, metrics))
        // Right outside the rendered circle horizontally must reject even on wide landscape screens
        val outsideXNorm = (metrics.centerX + metrics.snapRadiusPx + 10f) / 1280f
        assertFalse(isInsideMouthSnapCircle(outsideXNorm, mouthNormY, 1280f, 731f, metrics))

        // Dino feet/shadow clear the reserved tray area even on shorter 1024x600 / 1280x720 screens
        listOf(1280f to 731f, 1280f to 651f, 1280f to 579f, 1024f to 531f).forEach { (w, h) ->
            val m = computeDinoMetrics(w, h, 150f)
            val shadowBottom = m.mouthY + m.unit * 1.28f
            assertTrue("Shadow ($shadowBottom) must clear tray (${h - 150f}) on ${w}x${h}", shadowBottom <= h - 150f + 1f)
        }

        // Direct anticipation curve checks
        assertEquals(1f, computeAnticipationMouthOpen(MOUTH_CENTER_NORM_X, MOUTH_CENTER_NORM_Y), 0.001f)
        assertEquals(0.28f, computeAnticipationMouthOpen(0.99f, 0.99f), 0.001f)
    }

    @Test
    fun dragLifecycle_tracksGazeOpensMouth_snapsCancelsOrIgnoresForeignPointers() {
        val initial = createInitialFeedFriendState()

        // updateDragPosition is a no-op when nothing is dragged
        assertEquals(initial, updateDragPosition(initial, 0.2f, 0.3f))

        // Dragging on far left anticipates and gazes left
        val dragLeft = startDraggingSnack(initial, SnackKind.CARROT, 0.15f, 0.78f, pointerId = 1L)
        assertEquals(FriendMood.ANTICIPATING, dragLeft.mood)
        assertTrue(dragLeft.gazeTargetX < 0f)
        assertTrue(dragLeft.mouthOpenFraction > 0f)

        // Secondary finger (pointerId = 2) cannot steal, move, or drop Finger 1's carrot
        val stealAttempt = startDraggingSnack(dragLeft, SnackKind.COOKIE, 0.50f, 0.41f, pointerId = 2L)
        assertEquals(SnackKind.CARROT, stealAttempt.draggedSnack)
        assertEquals(1L, stealAttempt.dragOwnerPointerId)
        val foreignMove = updateDragPosition(dragLeft, 0.50f, 0.41f, pointerId = 2L)
        assertEquals(dragLeft, foreignMove)
        val foreignRelease = releaseDraggedSnack(dragLeft, pointerId = 2L)
        assertNull(foreignRelease.fedSnack)
        assertEquals(SnackKind.CARROT, foreignRelease.state.draggedSnack)

        // Cancelled drag over the mouth must NOT feed the snack
        val overMouth = updateDragPosition(dragLeft, MOUTH_CENTER_NORM_X, MOUTH_CENTER_NORM_Y, pointerId = 1L)
        val cancelled = releaseDraggedSnack(overMouth, pointerId = 1L, cancelled = true, isInsideSnap = true)
        assertNull(cancelled.fedSnack)
        assertEquals(0, cancelled.state.snacksFedCount)
        assertNull(cancelled.state.draggedSnack)

        // Dropping outside snap zone returns gently with zero penalty
        val droppedOutside = releaseDraggedSnack(dragLeft, pointerId = 1L, isInsideSnap = false)
        assertNull(droppedOutside.fedSnack)
        assertEquals(FriendMood.IDLE, droppedOutside.state.mood)
        assertEquals(0, droppedOutside.state.snacksFedCount)

        // Valid snap into CHOMPING
        val snapped = releaseDraggedSnack(overMouth, pointerId = 1L, isInsideSnap = true)
        assertEquals(SnackKind.CARROT, snapped.fedSnack)
        assertEquals(FriendMood.CHOMPING, snapped.state.mood)
        assertEquals(1, snapped.state.snacksFedCount)
        assertEquals(SnackKind.CARROT, snapped.state.lastFedSnack)
        assertNull(snapped.state.draggedSnack)
    }

    @Test
    fun tapAndDragCoexist_flyingLandingPreservesDraggedSnack_andClampsDt() {
        var state = createInitialFeedFriendState()

        // Launch Apple via tap, then begin dragging Cookie with Finger 1 before Apple lands
        val tap = tapToFeedSnack(state, SnackKind.APPLE, 0.1f, 0.88f)
        state = startDraggingSnack(tap.state, SnackKind.COOKIE, 0.80f, 0.80f, pointerId = 7L)
        assertNotNull(state.flyingSnack)
        assertEquals(SnackKind.COOKIE, state.draggedSnack)

        // Tap-while-dragging preserves Cookie drag while landing previous Apple immediately
        val secondTap = tapToFeedSnack(state, SnackKind.BANANA, 0.25f, 0.88f)
        assertEquals(SnackKind.APPLE, secondTap.immediatelyFedSnack)
        assertEquals(SnackKind.COOKIE, secondTap.state.draggedSnack)
        assertEquals(SnackKind.BANANA, secondTap.state.flyingSnack?.snack)
        state = secondTap.state

        // Releasing Cookie outside mouth while Banana is mid-flight keeps ANTICIPATING mood
        val releaseWhileFlying = releaseDraggedSnack(state, pointerId = 7L, isInsideSnap = false)
        assertEquals(FriendMood.ANTICIPATING, releaseWhileFlying.state.mood)

        // Restart drag and let Banana land: drag must survive landing!
        state = startDraggingSnack(state, SnackKind.COOKIE, 0.80f, 0.80f, pointerId = 7L)
        var landed: SnackKind? = null
        repeat((FLY_DURATION_SEC / 0.05f).toInt() + 2) {
            val step = stepFeedFriend(state, 0.05f)
            state = step.state
            if (step.landedSnack != null) landed = step.landedSnack
        }
        assertEquals(SnackKind.BANANA, landed)
        assertEquals(2, state.snacksFedCount)
        assertEquals(SnackKind.COOKIE, state.draggedSnack)
        assertEquals(7L, state.dragOwnerPointerId)
        assertEquals(FriendMood.CHOMPING, state.mood)

        // Stepping with huge rawDtSec clamps safely to 0.05f so belly bounce decays gradually
        val bounceBefore = state.bellyBounceSec
        state = stepFeedFriend(state, rawDtSec = 5.0f).state
        assertEquals(bounceBefore - 0.05f, state.bellyBounceSec, 0.001f)
        assertTrue(state.bellyBounceSec <= BELLY_BOUNCE_DURATION_SEC)

        // Finish chomp -> happy sparkle -> idle (after releasing drag)
        state = releaseDraggedSnack(state, pointerId = 7L, isInsideSnap = false).state
        assertEquals(FriendMood.CHOMPING, state.mood)
        var sawHappy = false
        repeat((CHOMP_DURATION_SEC / 0.05f).toInt() + 2) {
            val step = stepFeedFriend(state, 0.05f)
            state = step.state
            if (step.enteredHappy) sawHappy = true
        }
        assertTrue(sawHappy)
        assertEquals(FriendMood.HAPPY, state.mood)
        assertEquals(1, state.sparkleTrigger)

        repeat((HAPPY_DURATION_SEC / 0.05f).toInt() + 2) {
            state = stepFeedFriend(state, 0.05f).state
        }
        assertEquals(FriendMood.IDLE, state.mood)
        assertEquals(0f, state.mouthOpenFraction, 0.001f)
    }
}
