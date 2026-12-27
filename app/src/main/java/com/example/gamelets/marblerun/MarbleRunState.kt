package com.example.gamelets.marblerun

import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

const val MARBLE_WORLD_WIDTH: Float = 1.6f
const val MARBLE_WORLD_HEIGHT: Float = 1.0f
const val MARBLE_RADIUS: Float = 0.036f
const val MAX_LIVE_MARBLES: Int = 12
const val PHYSICS_SUBSTEP_SEC: Float = 1f / 120f
private const val GRAVITY_Y: Float = 1.45f
private const val WALL_BOUNCE: Float = 0.36f
private const val MARBLE_BOUNCE: Float = 0.42f
private const val AIR_DRAG: Float = 0.999f
private const val TRAY_FLOOR_Y: Float = 0.89f
private const val TRAY_LEFT_X: Float = 0.24f
private const val TRAY_RIGHT_X: Float = 1.36f

enum class MarbleStyle(val id: String) {
    WOODEN("wooden"),
    GLASS("glass"),
    STAR("star"),
}

data class TrackSegment(
    val x1: Float,
    val y1: Float,
    val x2: Float,
    val y2: Float,
    val noteIndex: Int? = null,
    val isFinishRamp: Boolean = false,
)

data class ChimePeg(
    val id: Int,
    val x: Float,
    val y: Float,
    val radius: Float,
    val noteIndex: Int,
)

data class MarbleEntity(
    val id: Long,
    val style: MarbleStyle,
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val angleRad: Float = 0f,
    val rangBell: Boolean = false,
    val settledInTray: Boolean = false,
    val chimeCooldownSec: Float = 0f,
)

data class MarbleRunEvent(
    val noteIndex: Int? = null,
    val rangBell: Boolean = false,
    val hitPegId: Int? = null,
)

data class MarbleRunState(
    val selectedStyle: MarbleStyle = MarbleStyle.WOODEN,
    val switchRight: Boolean = false,
    val marbles: List<MarbleEntity> = emptyList(),
    val nextMarbleId: Long = 1L,
    val bellCount: Int = 0,
    val bellRingTrigger: Int = 0,
    val seesawTiltRad: Float = 0f,
    val peggedPulseTriggers: Map<Int, Int> = emptyMap(),
    val physicsAccumSec: Float = 0f,
) {
    fun pegPulse(pegId: Int): Int = peggedPulseTriggers[pegId] ?: 0
}

data class MarbleTickResult(
    val nextState: MarbleRunState,
    val events: List<MarbleRunEvent>,
)

// Static wooden tabletop ramps in 1.6 x 1.0 world coordinates
val StaticRunSegments: List<TrackSegment> = listOf(
    // Left Rainbow Xylophone Bridge
    TrackSegment(0.72f, 0.25f, 0.22f, 0.43f, noteIndex = 0),
    // Left lower return ramp -> catch tray
    TrackSegment(0.06f, 0.61f, 0.58f, 0.77f, isFinishRamp = true),
    // Right Seesaw Ramp
    TrackSegment(0.88f, 0.25f, 1.38f, 0.43f, noteIndex = 5),
    // Right lower return ramp -> catch tray
    TrackSegment(1.54f, 0.61f, 1.02f, 0.77f, isFinishRamp = true),
    // Tray bottom floor and walls
    TrackSegment(TRAY_LEFT_X, TRAY_FLOOR_Y, TRAY_RIGHT_X, TRAY_FLOOR_Y),
    TrackSegment(TRAY_LEFT_X, 0.80f, TRAY_LEFT_X, TRAY_FLOOR_Y),
    TrackSegment(TRAY_RIGHT_X, 0.80f, TRAY_RIGHT_X, TRAY_FLOOR_Y),
    // Outer safety walls
    TrackSegment(0.04f, 0.04f, 0.04f, 0.94f),
    TrackSegment(1.56f, 0.04f, 1.56f, 0.94f),
)

// Musical rainbow chime dots nestled smoothly under each downhill bridge
val RunChimePegs: List<ChimePeg> = listOf(
    ChimePeg(id = 0, x = 0.56f, y = 0.30f, radius = 0.032f, noteIndex = 1),
    ChimePeg(id = 1, x = 0.41f, y = 0.36f, radius = 0.032f, noteIndex = 2),
    ChimePeg(id = 2, x = 0.26f, y = 0.42f, radius = 0.032f, noteIndex = 3),
    ChimePeg(id = 3, x = 1.04f, y = 0.30f, radius = 0.032f, noteIndex = 6),
    ChimePeg(id = 4, x = 1.19f, y = 0.36f, radius = 0.032f, noteIndex = 7),
    ChimePeg(id = 5, x = 1.34f, y = 0.42f, radius = 0.032f, noteIndex = 8),
)

fun diverterSegment(switchRight: Boolean): TrackSegment =
    if (switchRight) {
        TrackSegment(0.70f, 0.18f, 0.90f, 0.24f)
    } else {
        TrackSegment(0.90f, 0.18f, 0.70f, 0.24f)
    }

fun createInitialMarbleRunState(): MarbleRunState = MarbleRunState()

fun selectMarbleStyle(state: MarbleRunState, style: MarbleStyle): MarbleRunState =
    state.copy(selectedStyle = style)

fun toggleDiverterSwitch(state: MarbleRunState): MarbleRunState =
    state.copy(switchRight = !state.switchRight)

/**
 * Drops one new marble of the currently selected style from the top center hopper.
 * Existing marbles retain their own style for mix-and-match play.
 */
fun dropMarble(state: MarbleRunState): MarbleRunState {
    val jitter = ((state.nextMarbleId % 5) - 2) * 0.008f
    val spawned = MarbleEntity(
        id = state.nextMarbleId,
        style = state.selectedStyle,
        x = 0.80f + jitter,
        y = 0.11f,
        vx = if (state.switchRight) 0.18f else -0.18f,
        vy = 0.04f,
    )
    val trimmed = if (state.marbles.size >= MAX_LIVE_MARBLES) {
        state.marbles.drop(state.marbles.size - MAX_LIVE_MARBLES + 1)
    } else {
        state.marbles
    }
    return state.copy(
        marbles = trimmed + spawned,
        nextMarbleId = state.nextMarbleId + 1L,
    )
}

fun clearMarbleTray(state: MarbleRunState): MarbleRunState =
    state.copy(marbles = emptyList(), seesawTiltRad = 0f)

fun hopMarbleAt(state: MarbleRunState, worldX: Float, worldY: Float): Boolean =
    state.marbles.any { hypot(it.x - worldX, it.y - worldY) <= MARBLE_RADIUS * 2.2f }

fun nudgeMarbleAt(state: MarbleRunState, worldX: Float, worldY: Float): MarbleRunState {
    var bestIdx = -1
    var bestDist = Float.MAX_VALUE
    state.marbles.forEachIndexed { idx, m ->
        val d = hypot(m.x - worldX, m.y - worldY)
        if (d <= MARBLE_RADIUS * 2.2f && d < bestDist) {
            bestDist = d
            bestIdx = idx
        }
    }
    if (bestIdx < 0) return state
    val next = state.marbles.toMutableList()
    val m = next[bestIdx]
    next[bestIdx] = m.copy(vy = (m.vy - 0.55f).coerceAtLeast(-0.75f), settledInTray = false)
    return state.copy(marbles = next)
}

/**
 * Deterministic fixed-timestep (1/120s) circle-vs-segment and circle-vs-circle
 * physics simulation with zero external physics dependencies.
 */
fun stepMarbleRun(state: MarbleRunState, dtSec: Float): MarbleTickResult {
    val safeDt = dtSec.coerceIn(0f, 0.05f)
    if (safeDt <= 0f || state.marbles.isEmpty()) {
        return MarbleTickResult(state.copy(seesawTiltRad = state.seesawTiltRad * 0.92f), emptyList())
    }

    var accum = state.physicsAccumSec + safeDt
    val marbles = state.marbles.toMutableList()
    val events = mutableListOf<MarbleRunEvent>()
    val allSegments = StaticRunSegments + diverterSegment(state.switchRight)
    var bellCount = state.bellCount
    var bellTrigger = state.bellRingTrigger
    val pegPulses = state.peggedPulseTriggers.toMutableMap()
    var seesawTilt = state.seesawTiltRad

    while (accum >= PHYSICS_SUBSTEP_SEC) {
        accum -= PHYSICS_SUBSTEP_SEC

        for (i in marbles.indices) {
            var m = marbles[i]
            val cooldown = max(0f, m.chimeCooldownSec - PHYSICS_SUBSTEP_SEC)
            var vx = m.vx * AIR_DRAG
            var vy = (m.vy + GRAVITY_Y * PHYSICS_SUBSTEP_SEC) * AIR_DRAG
            var x = m.x + vx * PHYSICS_SUBSTEP_SEC
            var y = m.y + vy * PHYSICS_SUBSTEP_SEC
            var rangBell = m.rangBell
            var chimeCd = cooldown

            // Collide against static wooden ramps + diverter switch
            for (seg in allSegments) {
                val col = collideCircleSegment(x, y, vx, vy, MARBLE_RADIUS, seg)
                if (col != null) {
                    x = col.x
                    y = col.y
                    vx = col.vx
                    vy = col.vy
                    if (seg.noteIndex != null && col.impactSpeed > 0.18f && chimeCd <= 0f) {
                        events += MarbleRunEvent(noteIndex = seg.noteIndex)
                        chimeCd = 0.22f
                    }
                    if (seg.isFinishRamp && x in 0.52f..1.08f && !rangBell) {
                        rangBell = true
                        bellCount += 1
                        bellTrigger += 1
                        events += MarbleRunEvent(rangBell = true)
                    }
                }
            }

            // Smooth musical chime sensors nestled along the rainbow bridges
            for (peg in RunChimePegs) {
                val dist = hypot(x - peg.x, y - peg.y)
                if (dist <= MARBLE_RADIUS + peg.radius + 0.045f && chimeCd <= 0f) {
                    events += MarbleRunEvent(noteIndex = peg.noteIndex, hitPegId = peg.id)
                    pegPulses[peg.id] = (pegPulses[peg.id] ?: 0) + 1
                    chimeCd = 0.26f
                    if (peg.id >= 3) {
                        seesawTilt = 0.18f
                    }
                }
            }

            // Clamp inside outer frame as final safety net
            if (x < MARBLE_RADIUS + 0.04f) {
                x = MARBLE_RADIUS + 0.04f
                vx = kotlin.math.abs(vx) * WALL_BOUNCE
            } else if (x > MARBLE_WORLD_WIDTH - MARBLE_RADIUS - 0.04f) {
                x = MARBLE_WORLD_WIDTH - MARBLE_RADIUS - 0.04f
                vx = -kotlin.math.abs(vx) * WALL_BOUNCE
            }
            if (y > TRAY_FLOOR_Y - MARBLE_RADIUS && x in TRAY_LEFT_X..TRAY_RIGHT_X) {
                y = TRAY_FLOOR_Y - MARBLE_RADIUS
                if (vy > 0f) vy = -vy * 0.24f
                vx *= 0.96f
                if (!rangBell) {
                    rangBell = true
                    bellCount += 1
                    bellTrigger += 1
                    events += MarbleRunEvent(rangBell = true)
                }
            } else if (y > MARBLE_WORLD_HEIGHT - MARBLE_RADIUS - 0.03f) {
                y = MARBLE_WORLD_HEIGHT - MARBLE_RADIUS - 0.03f
                vy = -kotlin.math.abs(vy) * 0.24f
            }

            val settled = y >= TRAY_FLOOR_Y - MARBLE_RADIUS - 0.015f && hypot(vx, vy) < 0.05f
            marbles[i] = m.copy(
                x = x,
                y = y,
                vx = vx,
                vy = vy,
                angleRad = m.angleRad + (vx / MARBLE_RADIUS) * PHYSICS_SUBSTEP_SEC,
                rangBell = rangBell,
                settledInTray = settled,
                chimeCooldownSec = chimeCd,
            )
        }

        // Pairwise marble-vs-marble elastic separation
        for (i in 0 until marbles.size) {
            for (j in i + 1 until marbles.size) {
                val a = marbles[i]
                val b = marbles[j]
                val dx = b.x - a.x
                val dy = b.y - a.y
                val dist = hypot(dx, dy)
                val minDist = MARBLE_RADIUS * 2f
                if (dist in 0.0001f..minDist) {
                    val nx = dx / dist
                    val ny = dy / dist
                    val push = (minDist - dist) * 0.5f
                    val rvx = b.vx - a.vx
                    val rvy = b.vy - a.vy
                    val relNormal = rvx * nx + rvy * ny
                    val impulse = if (relNormal < 0f) -(1f + MARBLE_BOUNCE) * relNormal * 0.5f else 0f
                    marbles[i] = a.copy(
                        x = a.x - nx * push,
                        y = a.y - ny * push,
                        vx = a.vx - impulse * nx,
                        vy = a.vy - impulse * ny,
                    )
                    marbles[j] = b.copy(
                        x = b.x + nx * push,
                        y = b.y + ny * push,
                        vx = b.vx + impulse * nx,
                        vy = b.vy + impulse * ny,
                    )
                }
            }
        }
        seesawTilt *= 0.992f
    }

    return MarbleTickResult(
        nextState = state.copy(
            marbles = marbles,
            bellCount = bellCount,
            bellRingTrigger = bellTrigger,
            seesawTiltRad = seesawTilt,
            peggedPulseTriggers = pegPulses,
            physicsAccumSec = accum,
        ),
        events = events,
    )
}

private data class SegmentCollision(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val impactSpeed: Float,
)

private fun collideCircleSegment(
    cx: Float,
    cy: Float,
    vx: Float,
    vy: Float,
    radius: Float,
    seg: TrackSegment,
): SegmentCollision? {
    val sx = seg.x2 - seg.x1
    val sy = seg.y2 - seg.y1
    val lenSq = sx * sx + sy * sy
    if (lenSq <= 0.000001f) return null
    val t = (((cx - seg.x1) * sx + (cy - seg.y1) * sy) / lenSq).coerceIn(0f, 1f)
    val px = seg.x1 + sx * t
    val py = seg.y1 + sy * t
    val dx = cx - px
    val dy = cy - py
    val dist = hypot(dx, dy)
    val thickness = 0.016f
    val minDist = radius + thickness
    if (dist >= minDist || dist <= 0.00001f) return null

    val nx = dx / dist
    val ny = dy / dist
    val overlap = minDist - dist
    val vn = vx * nx + vy * ny
    if (vn >= 0f) {
        return SegmentCollision(cx + nx * overlap, cy + ny * overlap, vx, vy, 0f)
    }
    val nextVx = vx - (1f + WALL_BOUNCE) * vn * nx
    val nextVy = vy - (1f + WALL_BOUNCE) * vn * ny
    return SegmentCollision(
        x = cx + nx * overlap,
        y = cy + ny * overlap,
        vx = nextVx * 0.992f,
        vy = nextVy * 0.992f,
        impactSpeed = min(kotlin.math.abs(vn), 5f),
    )
}
