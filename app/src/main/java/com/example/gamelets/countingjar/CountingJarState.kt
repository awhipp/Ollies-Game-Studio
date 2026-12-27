package com.example.gamelets.countingjar

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

const val JAR_TEN_FRAME_COUNT: Int = 10
const val JAR_ITEM_RADIUS_FRAC: Float = 0.112f
const val MIN_JAR_ITEM_RADIUS_FRAC: Float = 0.022f
const val JAR_ASPECT_RATIO: Float = 1.06f // jarHeight / jarWidth
const val JAR_GRAVITY: Float = 3.2f
const val JAR_SUBSTEP_SEC: Float = 1f / 120f
const val JAR_MAX_SUBSTEPS_PER_FRAME: Int = 6
const val JAR_COLLISION_ITERATIONS: Int = 6
const val JAR_BOUNCE_RESTITUTION: Float = 0.26f
const val JAR_DUMP_DURATION_SEC: Float = 2.0f
const val JAR_DUMP_TARGET_TILT_DEG: Float = 118f

/**
 * Returns the circle radius fraction for [count] items inside the jar.
 * Keeps the original chunky size up to 10 items, then scales by `sqrt(10 / count)`
 * so total cross-sectional area stays constant and all items remain inside the jar.
 */
fun radiusFracForItemCount(count: Int): Float {
    if (count <= JAR_TEN_FRAME_COUNT) return JAR_ITEM_RADIUS_FRAC
    return (JAR_ITEM_RADIUS_FRAC * sqrt(JAR_TEN_FRAME_COUNT.toFloat() / count.toFloat()))
        .coerceAtLeast(MIN_JAR_ITEM_RADIUS_FRAC)
}

enum class JarItemTheme {
    STARS,
    MARBLES,
    DUCKS,
}

enum class JarPhase {
    FILLING,
    DUMPING,
}

enum class DropJarOutcome {
    DROPPED,
    MILESTONE_TEN,
}

/**
 * Physical item inside the counting jar in normalized jar-interior coordinates:
 * `xFrac` in `[0..1]` across jar width, `yFrac` in `[0..1]` across jar height
 * (`y = 0` is open mouth, `y = 1` is jar floor). [kind] is stored per item so
 * Stars, Marbles, and Ducks can be freely mixed and matched.
 */
data class JarItem(
    val id: Long,
    val kind: JarItemTheme,
    val colorIndex: Int,
    val xFrac: Float,
    val yFrac: Float,
    val vxFrac: Float = 0f,
    val vyFrac: Float = 0f,
    val rotationDeg: Float = 0f,
    val angularVelDeg: Float = 0f,
    val radiusFrac: Float = JAR_ITEM_RADIUS_FRAC,
)

data class CountingJarState(
    val selectedTheme: JarItemTheme = JarItemTheme.STARS,
    val phase: JarPhase = JarPhase.FILLING,
    val items: List<JarItem> = emptyList(),
    val nextId: Long = 1L,
    val accumulatorSec: Float = 0f,
    val dropTrigger: Int = 0,
    val celebrationTrigger: Int = 0,
    val dumpTrigger: Int = 0,
    val dumpElapsedSec: Float = 0f,
) {
    val count: Int
        get() = if (phase == JarPhase.DUMPING) 0 else items.size

    val isAtMilestone: Boolean
        get() = phase == JarPhase.FILLING && items.isNotEmpty() && items.size % JAR_TEN_FRAME_COUNT == 0

    val tiltDeg: Float
        get() = if (phase == JarPhase.DUMPING) {
            val t = (dumpElapsedSec / 0.55f).coerceIn(0f, 1f)
            val eased = 1f - (1f - t) * (1f - t)
            JAR_DUMP_TARGET_TILT_DEG * eased
        } else {
            0f
        }
}

data class DropJarResult(
    val nextState: CountingJarState,
    val outcome: DropJarOutcome,
    val newCount: Int,
)

fun createInitialCountingJarState(
    selectedTheme: JarItemTheme = JarItemTheme.STARS,
): CountingJarState = CountingJarState(selectedTheme = selectedTheme)

/**
 * Drops a physical item of [CountingJarState.selectedTheme] at [dropXFrac]
 * (clamped inside the jar mouth). Counting proceeds endlessly past 10 while
 * shrinking all items smoothly to keep them inside the jar. Existing items
 * retain their own [JarItem.kind]. Dumping resets immediately on drop (zero wait).
 */
fun dropJarItem(
    state: CountingJarState,
    dropXFrac: Float? = null,
    random: Random = Random.Default,
): DropJarResult {
    val baseState = if (state.phase == JarPhase.DUMPING) {
        state.copy(
            phase = JarPhase.FILLING,
            items = emptyList(),
            dumpElapsedSec = 0f,
            accumulatorSec = 0f,
        )
    } else {
        state
    }

    val index = baseState.items.size
    val newCount = index + 1
    val targetRadius = radiusFracForItemCount(newCount)
    val minX = targetRadius + 0.04f
    val maxX = 1f - targetRadius - 0.04f
    val spawnX = if (dropXFrac != null) {
        dropXFrac.coerceIn(minX, maxX)
    } else {
        (0.50f + (random.nextFloat() * 2f - 1f) * 0.24f).coerceIn(minX, maxX)
    }
    val resizedExisting = if (baseState.items.isNotEmpty() && baseState.items.first().radiusFrac != targetRadius) {
        baseState.items.map { item -> item.copy(radiusFrac = targetRadius) }
    } else {
        baseState.items
    }
    val newItem = JarItem(
        id = baseState.nextId,
        kind = baseState.selectedTheme,
        colorIndex = index,
        xFrac = spawnX,
        yFrac = -0.14f,
        vxFrac = (random.nextFloat() * 2f - 1f) * 0.14f,
        vyFrac = 0.28f,
        rotationDeg = (random.nextFloat() * 2f - 1f) * 18f,
        angularVelDeg = (random.nextFloat() * 2f - 1f) * 110f,
        radiusFrac = targetRadius,
    )
    val updatedItems = resizedExisting + newItem
    val hitMilestone = newCount % JAR_TEN_FRAME_COUNT == 0
    val nextState = baseState.copy(
        phase = JarPhase.FILLING,
        items = updatedItems,
        nextId = baseState.nextId + 1,
        dropTrigger = baseState.dropTrigger + 1,
        celebrationTrigger = if (hitMilestone) {
            baseState.celebrationTrigger + 1
        } else {
            baseState.celebrationTrigger
        },
    )
    return DropJarResult(
        nextState = nextState,
        outcome = if (hitMilestone) DropJarOutcome.MILESTONE_TEN else DropJarOutcome.DROPPED,
        newCount = newCount,
    )
}

/**
 * Selects the item type for future drops only, keeping all items already inside
 * the jar unchanged so toddlers can mix and match Stars, Marbles, and Ducks.
 */
fun selectJarTheme(
    state: CountingJarState,
    theme: JarItemTheme,
): CountingJarState = state.copy(selectedTheme = theme)

/**
 * Smoothly tips the jar on its side so gravity physically pours all mixed items
 * out through the open mouth.
 */
fun dumpJar(
    state: CountingJarState,
    random: Random = Random.Default,
): CountingJarState {
    if (state.items.isEmpty() || state.phase == JarPhase.DUMPING) {
        return state
    }

    val nudged = state.items.map { item ->
        item.copy(
            vxFrac = item.vxFrac + 0.18f + random.nextFloat() * 0.15f,
            vyFrac = item.vyFrac - (0.20f + random.nextFloat() * 0.20f),
            angularVelDeg = item.angularVelDeg + (random.nextFloat() * 2f - 1f) * 120f,
        )
    }

    return state.copy(
        phase = JarPhase.DUMPING,
        items = nudged,
        dumpTrigger = state.dumpTrigger + 1,
        dumpElapsedSec = 0f,
    )
}

/**
 * Advances fixed-timestep 2D circle physics inside the jar cavity (or pouring
 * out the open mouth during [JarPhase.DUMPING]).
 */
fun stepCountingJar(
    state: CountingJarState,
    dtSec: Float,
): CountingJarState {
    val clampedDt = dtSec.coerceIn(0f, 0.05f)
    if (clampedDt == 0f || state.items.isEmpty()) {
        return if (state.phase == JarPhase.DUMPING && state.items.isEmpty()) {
            state.copy(phase = JarPhase.FILLING, dumpElapsedSec = 0f, accumulatorSec = 0f)
        } else {
            state
        }
    }

    var acc = state.accumulatorSec + clampedDt
    var current = state
    var steps = 0
    while (acc >= JAR_SUBSTEP_SEC && steps < JAR_MAX_SUBSTEPS_PER_FRAME) {
        current = substepJarPhysics(current, JAR_SUBSTEP_SEC)
        acc -= JAR_SUBSTEP_SEC
        steps++
        if (current.items.isEmpty()) {
            acc = 0f
            break
        }
    }
    if (steps == JAR_MAX_SUBSTEPS_PER_FRAME && acc > JAR_SUBSTEP_SEC * 2f) {
        acc = 0f
    }

    return current.copy(accumulatorSec = acc)
}

private fun substepJarPhysics(state: CountingJarState, dt: Float): CountingJarState {
    val nextDumpElapsed = if (state.phase == JarPhase.DUMPING) state.dumpElapsedSec + dt else 0f
    val tiltRad = (if (state.phase == JarPhase.DUMPING) {
        val t = (nextDumpElapsed / 0.55f).coerceIn(0f, 1f)
        JAR_DUMP_TARGET_TILT_DEG * (1f - (1f - t) * (1f - t))
    } else {
        0f
    }) * (PI.toFloat() / 180f)

    // Screen gravity (0, +g) projected into the tilted jar's local frame
    val gx = JAR_GRAVITY * sin(tiltRad)
    val gy = JAR_GRAVITY * cos(tiltRad) / JAR_ASPECT_RATIO

    val work = state.items.map { item ->
        var vx = item.vxFrac + gx * dt
        var vy = item.vyFrac + gy * dt
        val damp = if (state.phase == JarPhase.FILLING) 0.994f else 0.998f
        vx *= damp
        vy *= damp
        val x = item.xFrac + vx * dt
        val y = item.yFrac + vy * dt
        val angVel = item.angularVelDeg * 0.992f
        val rot = item.rotationDeg + angVel * dt
        MutableJarBody(
            id = item.id,
            kind = item.kind,
            colorIndex = item.colorIndex,
            x = x,
            y = y,
            vx = vx,
            vy = vy,
            rotDeg = rot,
            angVelDeg = angVel,
            r = item.radiusFrac,
        )
    }.toMutableList()

    val isDumping = state.phase == JarPhase.DUMPING
    for (iter in 0 until JAR_COLLISION_ITERATIONS) {
        // Pairwise circle-circle collisions in isotropic width units
        for (i in work.indices) {
            for (j in i + 1 until work.size) {
                val a = work[i]
                val b = work[j]
                val dx = b.x - a.x
                val dy = (b.y - a.y) * JAR_ASPECT_RATIO
                val minDist = a.r + b.r
                val distSq = dx * dx + dy * dy
                if (distSq < minDist * minDist) {
                    val dist = if (distSq > 1e-8f) hypot(dx, dy) else 0.001f
                    val nx = if (distSq > 1e-8f) dx / dist else 1f
                    val ny = if (distSq > 1e-8f) dy / dist else 0f
                    val overlap = minDist - dist

                    // Separate equally
                    val sepX = nx * overlap * 0.5f
                    val sepY = (ny * overlap * 0.5f) / JAR_ASPECT_RATIO
                    a.x -= sepX
                    a.y -= sepY
                    b.x += sepX
                    b.y += sepY

                    // Velocity impulse in isotropic units
                    val rvx = b.vx - a.vx
                    val rvy = (b.vy - a.vy) * JAR_ASPECT_RATIO
                    val vn = rvx * nx + rvy * ny
                    if (vn < 0f) {
                        val e = if (-vn > 0.35f) JAR_BOUNCE_RESTITUTION else 0f
                        val jImp = -(1f + e) * vn * 0.5f
                        a.vx -= nx * jImp
                        a.vy -= (ny * jImp) / JAR_ASPECT_RATIO
                        b.vx += nx * jImp
                        b.vy += (ny * jImp) / JAR_ASPECT_RATIO

                        // Subtle tangential friction + playful roll spin
                        val tx = -ny
                        val ty = nx
                        val vt = rvx * tx + rvy * ty
                        val friction = (-vt * 0.22f).coerceIn(-0.4f, 0.4f)
                        a.vx -= tx * friction
                        a.vy -= (ty * friction) / JAR_ASPECT_RATIO
                        b.vx += tx * friction
                        b.vy += (ty * friction) / JAR_ASPECT_RATIO
                        a.angVelDeg -= friction * 160f
                        b.angVelDeg += friction * 160f
                    }
                }
            }
        }

        // Jar interior wall constraints (open top mouth at y <= 0.02f lets items enter & pour out)
        for (body in work) {
            val rX = body.r
            val rY = body.r / JAR_ASPECT_RATIO
            val insideMouth = body.y > 0.02f
            if (insideMouth) {
                if (body.x < rX) {
                    body.x = rX
                    if (body.vx < 0f) body.vx = -body.vx * JAR_BOUNCE_RESTITUTION
                    body.angVelDeg += body.vy * 45f
                }
                if (body.x > 1f - rX) {
                    body.x = 1f - rX
                    if (body.vx > 0f) body.vx = -body.vx * JAR_BOUNCE_RESTITUTION
                    body.angVelDeg -= body.vy * 45f
                }
                if (body.y > 1f - rY) {
                    body.y = 1f - rY
                    if (body.vy > 0f) {
                        body.vy = if (body.vy > 0.30f) -body.vy * JAR_BOUNCE_RESTITUTION else 0f
                    }
                    body.vx *= 0.90f
                    body.angVelDeg += body.vx * 55f
                }
            } else if (!isDumping) {
                // While filling, gently guide newly dropped items toward the open mouth
                if (body.x < rX) {
                    body.x = rX
                    if (body.vx < 0f) body.vx = -body.vx * 0.2f
                }
                if (body.x > 1f - rX) {
                    body.x = 1f - rX
                    if (body.vx > 0f) body.vx = -body.vx * 0.2f
                }
            }
        }
    }

    val updated = work.mapNotNull { body ->
        if (isDumping && (body.y < -1.1f || abs(body.x) > 2.4f || body.y > 2.4f)) {
            null
        } else {
            // Settle tiny micro-drift during filling so piled toys look restful
            val speedSq = body.vx * body.vx + body.vy * body.vy
            val vx = if (!isDumping && speedSq < 0.0005f) 0f else body.vx
            val vy = if (!isDumping && speedSq < 0.0005f) 0f else body.vy
            val angVel = if (!isDumping && abs(body.angVelDeg) < 2.0f && speedSq < 0.001f) 0f else body.angVelDeg
            JarItem(
                id = body.id,
                kind = body.kind,
                colorIndex = body.colorIndex,
                xFrac = body.x,
                yFrac = body.y,
                vxFrac = vx,
                vyFrac = vy,
                rotationDeg = body.rotDeg,
                angularVelDeg = angVel,
                radiusFrac = body.r,
            )
        }
    }

    return if (isDumping && (updated.isEmpty() || nextDumpElapsed >= JAR_DUMP_DURATION_SEC)) {
        state.copy(
            phase = JarPhase.FILLING,
            items = emptyList(),
            dumpElapsedSec = 0f,
            accumulatorSec = 0f,
        )
    } else {
        state.copy(
            items = updated,
            dumpElapsedSec = nextDumpElapsed,
        )
    }
}

private class MutableJarBody(
    val id: Long,
    val kind: JarItemTheme,
    val colorIndex: Int,
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var rotDeg: Float,
    var angVelDeg: Float,
    val r: Float,
)
