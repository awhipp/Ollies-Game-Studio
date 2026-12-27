package com.example.gamelets.blocks

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

internal const val TOWER_GRAVITY: Float = -14.5f
internal const val PHYSICS_SUBSTEP_SEC: Float = 1f / 120f
internal const val MAX_SUBSTEPS_PER_FRAME: Int = 6
internal const val SOLVER_ITERATIONS: Int = 10
internal const val WOOD_FRICTION: Float = 0.70f
internal const val WOOD_RESTITUTION: Float = 0.14f
internal const val PLAYMAT_HALF_WIDTH: Float = 5.4f
internal const val FLOOR_COLLISION_HALF_WIDTH: Float = 6.8f
internal const val OFF_SCREEN_X_LIMIT: Float = 11.0f
internal const val OFF_SCREEN_Y_LIMIT: Float = -3.8f
internal const val MAX_ACTIVE_PHYSICS_BLOCKS: Int = 28

internal data class Vec2(val x: Float, val y: Float) {
    operator fun plus(other: Vec2) = Vec2(x + other.x, y + other.y)
    operator fun minus(other: Vec2) = Vec2(x - other.x, y - other.y)
    operator fun times(scalar: Float) = Vec2(x * scalar, y * scalar)
    operator fun unaryMinus() = Vec2(-x, -y)

    fun dot(other: Vec2): Float = x * other.x + y * other.y
    fun cross(other: Vec2): Float = x * other.y - y * other.x
    fun lengthSq(): Float = x * x + y * y
    fun length(): Float = hypot(x, y)
    fun normalized(): Vec2 {
        val len = length()
        return if (len > 1e-6f) Vec2(x / len, y / len) else Vec2(0f, 1f)
    }
}

private fun crossScalarVec(s: Float, v: Vec2): Vec2 = Vec2(-s * v.y, s * v.x)

private fun rotateVec(v: Vec2, cosA: Float, sinA: Float): Vec2 =
    Vec2(v.x * cosA - v.y * sinA, v.x * sinA + v.y * cosA)

/**
 * Single convex polygon in body-local coordinates (CCW winding).
 */
internal data class LocalConvexPoly(
    val vertices: List<Vec2>,
)

internal data class WorldConvexPoly(
    val vertices: List<Vec2>,
    val normals: List<Vec2>,
)

internal data class Aabb(
    val minX: Float,
    val minY: Float,
    val maxX: Float,
    val maxY: Float,
) {
    fun overlaps(other: Aabb): Boolean =
        minX <= other.maxX && maxX >= other.minX && minY <= other.maxY && maxY >= other.minY
}

/**
 * Exact centroid-centered collision and mass properties for each block shape.
 * Compound Tetris shapes (L_BLOCK, T_BLOCK) are decomposed into 2 convex boxes.
 */
internal data class BlockShapeSpec(
    val polys: List<LocalConvexPoly>,
    val area: Float,
    val inertia: Float,
    val halfWidth: Float,
    val halfHeight: Float,
)

private fun rectPoly(cx: Float, cy: Float, w: Float, h: Float): LocalConvexPoly {
    val hw = w / 2f
    val hh = h / 2f
    return LocalConvexPoly(
        listOf(
            Vec2(cx - hw, cy - hh),
            Vec2(cx + hw, cy - hh),
            Vec2(cx + hw, cy + hh),
            Vec2(cx - hw, cy + hh),
        ),
    )
}

private data class PolyMassProps(val area: Float, val centroid: Vec2, val inertiaOrigin: Float)

private fun computePolyMassProps(poly: LocalConvexPoly): PolyMassProps {
    var area2 = 0f
    var cx = 0f
    var cy = 0f
    var inertiaSum = 0f
    val verts = poly.vertices
    val n = verts.size
    for (i in 0 until n) {
        val a = verts[i]
        val b = verts[(i + 1) % n]
        val cross = a.cross(b)
        area2 += cross
        cx += (a.x + b.x) * cross
        cy += (a.y + b.y) * cross
        val termX = a.x * a.x + a.x * b.x + b.x * b.x
        val termY = a.y * a.y + a.y * b.y + b.y * b.y
        inertiaSum += cross * (termX + termY)
    }
    val area = abs(area2) * 0.5f
    val centroid = if (abs(area2) > 1e-6f) Vec2(cx / (3f * area2), cy / (3f * area2)) else Vec2(0f, 0f)
    val inertia = abs(inertiaSum) / 12f
    return PolyMassProps(area = area, centroid = centroid, inertiaOrigin = inertia)
}

private fun buildShapeSpec(rawPolys: List<LocalConvexPoly>): BlockShapeSpec {
    val props = rawPolys.map { computePolyMassProps(it) }
    val totalArea = props.sumOf { it.area.toDouble() }.toFloat().coerceAtLeast(0.1f)
    var comX = 0f
    var comY = 0f
    props.forEach { p ->
        comX += p.centroid.x * p.area
        comY += p.centroid.y * p.area
    }
    val com = Vec2(comX / totalArea, comY / totalArea)
    val centeredPolys = rawPolys.map { poly ->
        LocalConvexPoly(poly.vertices.map { it - com })
    }
    // Recompute inertia accurately about the combined center of mass
    val totalInertia = centeredPolys.sumOf { computePolyMassProps(it).inertiaOrigin.toDouble() }
        .toFloat()
        .coerceAtLeast(0.08f)

    var maxX = 0f
    var maxY = 0f
    centeredPolys.forEach { poly ->
        poly.vertices.forEach { v ->
            maxX = max(maxX, abs(v.x))
            maxY = max(maxY, abs(v.y))
        }
    }
    return BlockShapeSpec(
        polys = centeredPolys,
        area = totalArea,
        inertia = totalInertia,
        halfWidth = maxX,
        halfHeight = maxY,
    )
}

private val ShapeSpecs: Map<BlockShape, BlockShapeSpec> = mapOf(
    BlockShape.PLANK to buildShapeSpec(listOf(rectPoly(0f, 0f, 2.20f, 0.84f))),
    BlockShape.PILLAR to buildShapeSpec(listOf(rectPoly(0f, 0f, 0.90f, 1.80f))),
    BlockShape.CUBE to buildShapeSpec(listOf(rectPoly(0f, 0f, 1.18f, 1.18f))),
    BlockShape.ARCH to buildShapeSpec(listOf(rectPoly(0f, 0f, 1.90f, 0.94f))),
    BlockShape.TRIANGLE_ROOF to buildShapeSpec(
        listOf(
            LocalConvexPoly(
                listOf(
                    Vec2(-0.96f, 0f),
                    Vec2(0.96f, 0f),
                    Vec2(0f, 1.02f),
                ),
            ),
        ),
    ),
    BlockShape.T_BLOCK to buildShapeSpec(
        listOf(
            rectPoly(0f, 0.36f, 2.28f, 0.72f),
            rectPoly(0f, -0.36f, 0.76f, 0.72f),
        ),
    ),
    BlockShape.L_BLOCK to buildShapeSpec(
        listOf(
            rectPoly(0f, 0.37f, 1.76f, 0.74f),
            rectPoly(-0.51f, 1.14f, 0.74f, 0.80f),
        ),
    ),
)

internal fun blockShapeSpec(shape: BlockShape): BlockShapeSpec =
    ShapeSpecs.getValue(shape)

/**
 * Returns the axis-aligned half-extents of [shape] rotated by [quarterTurns] * 90 deg,
 * used to clamp the hovering dropper cleanly inside playmat bounds and draw drop guides.
 */
internal fun rotatedShapeExtents(shape: BlockShape, quarterTurns: Int): Vec2 {
    val angle = (quarterTurns % 4) * (PI / 2.0)
    val cosA = cos(angle).toFloat()
    val sinA = sin(angle).toFloat()
    var minX = Float.POSITIVE_INFINITY
    var maxX = Float.NEGATIVE_INFINITY
    var minY = Float.POSITIVE_INFINITY
    var maxY = Float.NEGATIVE_INFINITY
    blockShapeSpec(shape).polys.forEach { poly ->
        poly.vertices.forEach { v ->
            val r = rotateVec(v, cosA, sinA)
            minX = min(minX, r.x)
            maxX = max(maxX, r.x)
            minY = min(minY, r.y)
            maxY = max(maxY, r.y)
        }
    }
    return Vec2((maxX - minX) * 0.5f, (maxY - minY) * 0.5f)
}

internal fun rotatedShapeMinY(shape: BlockShape, quarterTurns: Int): Float {
    val angle = (quarterTurns % 4) * (PI / 2.0)
    val cosA = cos(angle).toFloat()
    val sinA = sin(angle).toFloat()
    var minY = Float.POSITIVE_INFINITY
    blockShapeSpec(shape).polys.forEach { poly ->
        poly.vertices.forEach { v ->
            minY = min(minY, rotateVec(v, cosA, sinA).y)
        }
    }
    return minY
}

internal fun rotatedShapeMaxY(shape: BlockShape, quarterTurns: Int): Float {
    val angle = (quarterTurns % 4) * (PI / 2.0)
    val cosA = cos(angle).toFloat()
    val sinA = sin(angle).toFloat()
    var maxY = Float.NEGATIVE_INFINITY
    blockShapeSpec(shape).polys.forEach { poly ->
        poly.vertices.forEach { v ->
            maxY = max(maxY, rotateVec(v, cosA, sinA).y)
        }
    }
    return maxY
}

internal fun worldPolys(block: TowerBlock): List<WorldConvexPoly> {
    val spec = blockShapeSpec(block.shape)
    val cosA = cos(block.angleRad)
    val sinA = sin(block.angleRad)
    val pos = Vec2(block.x, block.y)
    return spec.polys.map { poly ->
        val verts = poly.vertices.map { pos + rotateVec(it, cosA, sinA) }
        val normals = verts.indices.map { i ->
            val edge = verts[(i + 1) % verts.size] - verts[i]
            Vec2(edge.y, -edge.x).normalized()
        }
        WorldConvexPoly(verts, normals)
    }
}

internal fun worldAabb(polys: List<WorldConvexPoly>): Aabb {
    var minX = Float.POSITIVE_INFINITY
    var minY = Float.POSITIVE_INFINITY
    var maxX = Float.NEGATIVE_INFINITY
    var maxY = Float.NEGATIVE_INFINITY
    polys.forEach { poly ->
        poly.vertices.forEach { v ->
            minX = min(minX, v.x)
            minY = min(minY, v.y)
            maxX = max(maxX, v.x)
            maxY = max(maxY, v.y)
        }
    }
    return Aabb(minX, minY, maxX, maxY)
}

private data class ContactPoint(
    val bodyAIndex: Int,
    val bodyBIndex: Int, // -1 for static floor
    val position: Vec2,
    val normal: Vec2, // points from A -> B (for floor, points UP from floor into A: use bodyA=-1? Here: normal points from A toward B, so for floor normal=(0, -1))
    val penetration: Float,
    var normalImpulse: Float = 0f,
    var tangentImpulse: Float = 0f,
)

private data class EdgeClipResult(val points: List<Vec2>)

private fun clipSegmentToLine(vIn: List<Vec2>, normal: Vec2, offset: Float): EdgeClipResult {
    if (vIn.size < 2) return EdgeClipResult(vIn)
    val out = mutableListOf<Vec2>()
    val d0 = normal.dot(vIn[0]) - offset
    val d1 = normal.dot(vIn[1]) - offset
    if (d0 <= 0f) out.add(vIn[0])
    if (d1 <= 0f) out.add(vIn[1])
    if (d0 * d1 < 0f) {
        val t = d0 / (d0 - d1)
        out.add(vIn[0] + (vIn[1] - vIn[0]) * t)
    }
    return EdgeClipResult(out)
}

private data class MinAxis(val separation: Float, val edgeIndex: Int)

private fun findMaxSeparation(a: WorldConvexPoly, b: WorldConvexPoly): MinAxis {
    var bestSep = Float.NEGATIVE_INFINITY
    var bestEdge = 0
    for (i in a.normals.indices) {
        val n = a.normals[i]
        val vA = a.vertices[i]
        // Support point on B in direction -n
        var minProj = Float.POSITIVE_INFINITY
        for (vB in b.vertices) {
            val proj = (vB - vA).dot(n)
            if (proj < minProj) {
                minProj = proj
            }
        }
        if (minProj > bestSep) {
            bestSep = minProj
            bestEdge = i
        }
    }
    return MinAxis(bestSep, bestEdge)
}

private fun detectPolyPolyContacts(
    indexA: Int,
    polyA: WorldConvexPoly,
    indexB: Int,
    polyB: WorldConvexPoly,
    outContacts: MutableList<ContactPoint>,
) {
    val sepA = findMaxSeparation(polyA, polyB)
    if (sepA.separation > 0f) return
    val sepB = findMaxSeparation(polyB, polyA)
    if (sepB.separation > 0f) return

    val flip: Boolean
    val refPoly: WorldConvexPoly
    val incPoly: WorldConvexPoly
    val refEdgeIdx: Int
    if (sepB.separation > sepA.separation + 0.002f) {
        flip = true
        refPoly = polyB
        incPoly = polyA
        refEdgeIdx = sepB.edgeIndex
    } else {
        flip = false
        refPoly = polyA
        incPoly = polyB
        refEdgeIdx = sepA.edgeIndex
    }

    val refV1 = refPoly.vertices[refEdgeIdx]
    val refV2 = refPoly.vertices[(refEdgeIdx + 1) % refPoly.vertices.size]
    val refNormal = refPoly.normals[refEdgeIdx]
    val tangent = (refV2 - refV1).normalized()

    // Incident edge most anti-parallel to reference normal
    var incEdgeIdx = 0
    var minDot = Float.POSITIVE_INFINITY
    for (i in incPoly.normals.indices) {
        val d = refNormal.dot(incPoly.normals[i])
        if (d < minDot) {
            minDot = d
            incEdgeIdx = i
        }
    }
    val incV1 = incPoly.vertices[incEdgeIdx]
    val incV2 = incPoly.vertices[(incEdgeIdx + 1) % incPoly.vertices.size]

    val negOffset = -tangent.dot(refV1)
    val posOffset = tangent.dot(refV2)
    var clipped = clipSegmentToLine(listOf(incV1, incV2), -tangent, negOffset).points
    if (clipped.size < 2) return
    clipped = clipSegmentToLine(clipped, tangent, posOffset).points
    if (clipped.size < 2) return

    val refFaceOffset = refNormal.dot(refV1)
    val contactNormal = if (flip) -refNormal else refNormal

    for (p in clipped) {
        val sep = refNormal.dot(p) - refFaceOffset
        if (sep <= 0.005f) {
            outContacts.add(
                ContactPoint(
                    bodyAIndex = indexA,
                    bodyBIndex = indexB,
                    position = p,
                    normal = contactNormal,
                    penetration = (-sep).coerceAtLeast(0f),
                ),
            )
        }
    }
}

private fun detectFloorContacts(
    bodyIndex: Int,
    polys: List<WorldConvexPoly>,
    outContacts: MutableList<ContactPoint>,
) {
    val candidates = mutableListOf<Vec2>()
    for (poly in polys) {
        for (v in poly.vertices) {
            if (v.y <= 0.008f && abs(v.x) <= FLOOR_COLLISION_HALF_WIDTH) {
                candidates.add(v)
            }
        }
    }
    if (candidates.isEmpty()) return
    // Keep up to 2 lowest vertices spanning the widest base for stable resting contact
    val sorted = candidates.sortedBy { it.y }
    val lowest = sorted.first()
    val picked = mutableListOf(lowest)
    val second = sorted.drop(1).filter { abs(it.y - lowest.y) <= 0.08f }
        .maxByOrNull { abs(it.x - lowest.x) }
        ?: sorted.getOrNull(1)
    if (second != null && abs(second.x - lowest.x) > 0.04f) {
        picked.add(second)
    }
    picked.forEach { v ->
        outContacts.add(
            ContactPoint(
                bodyAIndex = bodyIndex,
                bodyBIndex = -1,
                position = Vec2(v.x, 0f),
                normal = Vec2(0f, -1f), // points from body A into floor B
                penetration = (-v.y).coerceAtLeast(0f),
            ),
        )
    }
}

private data class SimBody(
    var block: TowerBlock,
    val invMass: Float,
    val invInertia: Float,
    var polys: List<WorldConvexPoly> = emptyList(),
    var aabb: Aabb = Aabb(0f, 0f, 0f, 0f),
)

internal fun stepPhysicsBodies(
    inputBlocks: List<TowerBlock>,
    dtSec: Float,
): Pair<List<TowerBlock>, Float> {
    if (inputBlocks.isEmpty() || dtSec <= 0f) return inputBlocks to 0f

    val bodies = inputBlocks.map { block ->
        val spec = blockShapeSpec(block.shape)
        val mass = spec.area.coerceAtLeast(0.4f)
        val inertia = spec.inertia.coerceAtLeast(0.15f)
        SimBody(
            block = block,
            invMass = 1f / mass,
            invInertia = 1f / inertia,
        )
    }

    // Integrate forces & apply gentle wood damping
    val linDamp = (1f - 0.18f * dtSec).coerceIn(0.85f, 1f)
    val angDamp = (1f - 0.45f * dtSec).coerceIn(0.80f, 1f)
    for (body in bodies) {
        val b = body.block
        if (!b.isSleeping) {
            val nextVy = (b.vy + TOWER_GRAVITY * dtSec) * linDamp
            val nextVx = b.vx * linDamp
            val nextOmega = b.angularVelRad * angDamp
            body.block = b.copy(
                vx = nextVx.coerceIn(-22f, 22f),
                vy = nextVy.coerceIn(-22f, 22f),
                angularVelRad = nextOmega.coerceIn(-14f, 14f),
            )
        }
        val wp = worldPolys(body.block)
        body.polys = wp
        body.aabb = worldAabb(wp)
    }

    // Build contact list
    val contacts = mutableListOf<ContactPoint>()
    for (i in bodies.indices) {
        detectFloorContacts(i, bodies[i].polys, contacts)
        for (j in i + 1 until bodies.size) {
            val a = bodies[i]
            val b = bodies[j]
            if (a.block.isSleeping && b.block.isSleeping) continue
            if (!a.aabb.overlaps(b.aabb)) continue
            for (polyA in a.polys) {
                for (polyB in b.polys) {
                    detectPolyPolyContacts(i, polyA, j, polyB, contacts)
                }
            }
        }
    }

    // Wake sleeping bodies touched by active movers
    for (c in contacts) {
        if (c.bodyBIndex >= 0) {
            val a = bodies[c.bodyAIndex].block
            val b = bodies[c.bodyBIndex].block
            if (!a.isSleeping && b.isSleeping && (a.vx * a.vx + a.vy * a.vy > 0.15f || abs(a.angularVelRad) > 0.3f)) {
                bodies[c.bodyBIndex].block = b.copy(isSleeping = false, sleepTimerSec = 0f)
            } else if (!b.isSleeping && a.isSleeping && (b.vx * b.vx + b.vy * b.vy > 0.15f || abs(b.angularVelRad) > 0.3f)) {
                bodies[c.bodyAIndex].block = a.copy(isSleeping = false, sleepTimerSec = 0f)
            }
        }
    }

    var peakImpactSpeed = 0f

    // Sequential impulse velocity solver
    for (iter in 0 until SOLVER_ITERATIONS) {
        for (c in contacts) {
            val bodyA = bodies[c.bodyAIndex]
            val a = bodyA.block
            val bodyB = if (c.bodyBIndex >= 0) bodies[c.bodyBIndex] else null
            val b = bodyB?.block

            val rA = c.position - Vec2(a.x, a.y)
            val rB = if (b != null) c.position - Vec2(b.x, b.y) else Vec2(0f, 0f)

            val vA = Vec2(a.vx, a.vy) + crossScalarVec(a.angularVelRad, rA)
            val vB = if (b != null) Vec2(b.vx, b.vy) + crossScalarVec(b.angularVelRad, rB) else Vec2(0f, 0f)
            val rv = vB - vA
            val vn = rv.dot(c.normal)
            if (iter == 0 && -vn > peakImpactSpeed) {
                peakImpactSpeed = -vn
            }
            if (vn > 0f) continue

            val invMassA = if (a.isSleeping) 0f else bodyA.invMass
            val invInertiaA = if (a.isSleeping) 0f else bodyA.invInertia
            val invMassB = if (bodyB == null || b!!.isSleeping) 0f else bodyB.invMass
            val invInertiaB = if (bodyB == null || b!!.isSleeping) 0f else bodyB.invInertia

            val rACrossN = rA.cross(c.normal)
            val rBCrossN = rB.cross(c.normal)
            val invMassSum = invMassA + invMassB +
                rACrossN * rACrossN * invInertiaA +
                rBCrossN * rBCrossN * invInertiaB
            if (invMassSum <= 1e-6f) continue

            val restitution = if (-vn > 1.25f) WOOD_RESTITUTION else 0f
            val j = -(1f + restitution) * vn / invMassSum
            val oldImpulse = c.normalImpulse
            c.normalImpulse = max(oldImpulse + j, 0f)
            val deltaJ = c.normalImpulse - oldImpulse
            val impulse = c.normal * deltaJ

            bodyA.block = a.copy(
                vx = a.vx - impulse.x * invMassA,
                vy = a.vy - impulse.y * invMassA,
                angularVelRad = a.angularVelRad - rA.cross(impulse) * invInertiaA,
            )
            if (bodyB != null && b != null) {
                bodyB.block = b.copy(
                    vx = b.vx + impulse.x * invMassB,
                    vy = b.vy + impulse.y * invMassB,
                    angularVelRad = b.angularVelRad + rB.cross(impulse) * invInertiaB,
                )
            }

            // Coulomb tangent friction
            val ua = bodyA.block
            val ub = bodyB?.block
            val rv2 = (if (ub != null) Vec2(ub.vx, ub.vy) + crossScalarVec(ub.angularVelRad, rB) else Vec2(0f, 0f)) -
                (Vec2(ua.vx, ua.vy) + crossScalarVec(ua.angularVelRad, rA))
            val tRaw = rv2 - c.normal * rv2.dot(c.normal)
            if (tRaw.lengthSq() > 1e-8f) {
                val t = tRaw.normalized()
                val rACrossT = rA.cross(t)
                val rBCrossT = rB.cross(t)
                val invMassT = invMassA + invMassB +
                    rACrossT * rACrossT * invInertiaA +
                    rBCrossT * rBCrossT * invInertiaB
                if (invMassT > 1e-6f) {
                    val jt = -rv2.dot(t) / invMassT
                    val maxFriction = c.normalImpulse * WOOD_FRICTION
                    val oldT = c.tangentImpulse
                    c.tangentImpulse = (oldT + jt).coerceIn(-maxFriction, maxFriction)
                    val deltaT = c.tangentImpulse - oldT
                    val fImpulse = t * deltaT

                    bodyA.block = ua.copy(
                        vx = ua.vx - fImpulse.x * invMassA,
                        vy = ua.vy - fImpulse.y * invMassA,
                        angularVelRad = ua.angularVelRad - rA.cross(fImpulse) * invInertiaA,
                    )
                    if (bodyB != null && ub != null) {
                        bodyB.block = ub.copy(
                            vx = ub.vx + fImpulse.x * invMassB,
                            vy = ub.vy + fImpulse.y * invMassB,
                            angularVelRad = ub.angularVelRad + rB.cross(fImpulse) * invInertiaB,
                        )
                    }
                }
            }
        }
    }

    // Integrate positions
    for (body in bodies) {
        val b = body.block
        if (!b.isSleeping) {
            body.block = b.copy(
                x = b.x + b.vx * dtSec,
                y = b.y + b.vy * dtSec,
                angleRad = b.angleRad + b.angularVelRad * dtSec,
            )
        }
    }

    // Baumgarte positional correction to eliminate sinking
    val slop = 0.01f
    val percent = 0.30f
    for (c in contacts) {
        val depth = (c.penetration - slop).coerceAtLeast(0f)
        if (depth <= 0f) continue
        val bodyA = bodies[c.bodyAIndex]
        val bodyB = if (c.bodyBIndex >= 0) bodies[c.bodyBIndex] else null
        val invMassA = if (bodyA.block.isSleeping) 0f else bodyA.invMass
        val invMassB = if (bodyB == null || bodyB.block.isSleeping) 0f else bodyB.invMass
        val invSum = invMassA + invMassB
        if (invSum <= 1e-6f) continue
        val corrMag = min(depth * percent / invSum, 0.22f)
        val corr = c.normal * corrMag
        bodyA.block = bodyA.block.copy(
            x = bodyA.block.x - corr.x * invMassA,
            y = bodyA.block.y - corr.y * invMassA,
        )
        if (bodyB != null) {
            bodyB.block = bodyB.block.copy(
                x = bodyB.block.x + corr.x * invMassB,
                y = bodyB.block.y + corr.y * invMassB,
            )
        }
    }

    // Sleep check & off-screen cleanup
    val surviving = mutableListOf<TowerBlock>()
    for (body in bodies) {
        val b = body.block
        if (abs(b.x) > OFF_SCREEN_X_LIMIT || b.y < OFF_SCREEN_Y_LIMIT || b.x.isNaN() || b.y.isNaN() || b.angleRad.isNaN()) {
            continue
        }
        val speedSq = b.vx * b.vx + b.vy * b.vy
        val settled = speedSq < 0.045f && abs(b.angularVelRad) < 0.10f
        val updated = if (settled) {
            val timer = b.sleepTimerSec + dtSec
            if (timer >= 0.45f) {
                b.copy(vx = 0f, vy = 0f, angularVelRad = 0f, isSleeping = true, sleepTimerSec = timer)
            } else {
                b.copy(sleepTimerSec = timer)
            }
        } else {
            b.copy(isSleeping = false, sleepTimerSec = 0f)
        }
        surviving.add(updated)
    }

    return surviving to peakImpactSpeed
}

internal fun highestBlockTopUnits(blocks: List<TowerBlock>): Float {
    var top = 0f
    for (b in blocks) {
        if (abs(b.x) > PLAYMAT_HALF_WIDTH + 1.5f || b.y < 0f) continue
        val wp = worldPolys(b)
        val aabb = worldAabb(wp)
        if (aabb.maxY > top) top = aabb.maxY
    }
    return top
}

internal fun towerHorizontalSpanUnits(blocks: List<TowerBlock>): Pair<Float, Float>? {
    var minX = Float.POSITIVE_INFINITY
    var maxX = Float.NEGATIVE_INFINITY
    for (b in blocks) {
        if (abs(b.x) > PLAYMAT_HALF_WIDTH + 1.5f || b.y < 0f) continue
        val aabb = worldAabb(worldPolys(b))
        if (aabb.minX < minX) minX = aabb.minX
        if (aabb.maxX > maxX) maxX = aabb.maxX
    }
    return if (minX.isFinite() && maxX.isFinite()) minX to maxX else null
}
