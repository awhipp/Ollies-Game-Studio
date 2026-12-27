package com.example.gamelets.paintbycolor

import androidx.annotation.StringRes
import com.example.R
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class PaintTemplate(
    val id: String,
    @StringRes val labelRes: Int,
) {
    DINO("dino", R.string.coloring_template_dino),
    RAINBOW("rainbow", R.string.paintbycolor_template_rainbow),
    ROCKET("rocket", R.string.coloring_template_rocket),
    WHALE("whale", R.string.coloring_template_whale),
    BUTTERFLY("butterfly", R.string.coloring_template_butterfly),
}

/**
 * Normalized point inside a square [0..1] x [0..1] drawing viewport.
 * Both Canvas rendering and pure-Kotlin point-in-polygon hit testing read
 * these exact coordinates so painted fills always match tappable regions.
 */
data class NormPoint(
    val x: Float,
    val y: Float,
)

data class PaintSegment(
    val id: String,
    val polygon: List<NormPoint>,
    val tapCenter: NormPoint,
)

sealed interface PaintDecoration {
    data class FilledDot(val center: NormPoint, val radiusNorm: Float) : PaintDecoration
    data class Polyline(val points: List<NormPoint>) : PaintDecoration
    data class StrokedCircle(val center: NormPoint, val radiusNorm: Float) : PaintDecoration
}

data class PaintTemplateGeometry(
    val template: PaintTemplate,
    val segments: List<PaintSegment>,
    val decorations: List<PaintDecoration>,
)

fun templateGeometry(template: PaintTemplate): PaintTemplateGeometry =
    TemplateGeometries.getValue(template)

fun templateSegments(template: PaintTemplate): List<PaintSegment> =
    templateGeometry(template).segments

/**
 * Standard ray-casting even-odd point-in-polygon test in pure Kotlin so hit
 * testing runs deterministically in JVM unit tests without android.graphics.Region.
 */
fun pointInPolygon(
    x: Float,
    y: Float,
    polygon: List<NormPoint>,
): Boolean {
    if (polygon.size < 3) return false
    var inside = false
    var j = polygon.lastIndex
    for (i in polygon.indices) {
        val pi = polygon[i]
        val pj = polygon[j]
        val crossesY = (pi.y > y) != (pj.y > y)
        if (crossesY) {
            val intersectX = (pj.x - pi.x) * (y - pi.y) / (pj.y - pi.y) + pi.x
            if (x < intersectX) {
                inside = !inside
            }
        }
        j = i
    }
    return inside
}

/**
 * Returns the topmost tappable segment containing normalized point ([xNorm], [yNorm]),
 * or null if the tap landed outside every segment. Iterates in reverse draw order so
 * inner details (spots, porthole, wing dots) always win over enclosing shapes.
 */
fun hitTestSegment(
    template: PaintTemplate,
    xNorm: Float,
    yNorm: Float,
): PaintSegment? {
    if (xNorm !in 0f..1f || yNorm !in 0f..1f) return null
    val segments = templateSegments(template)
    for (i in segments.lastIndex downTo 0) {
        val segment = segments[i]
        if (pointInPolygon(xNorm, yNorm, segment.polygon)) {
            return segment
        }
    }
    return null
}

private val TemplateGeometries: Map<PaintTemplate, PaintTemplateGeometry> = mapOf(
    PaintTemplate.DINO to buildDinoGeometry(),
    PaintTemplate.RAINBOW to buildRainbowGeometry(),
    PaintTemplate.ROCKET to buildRocketGeometry(),
    PaintTemplate.WHALE to buildWhaleGeometry(),
    PaintTemplate.BUTTERFLY to buildButterflyGeometry(),
)

private fun buildDinoGeometry(): PaintTemplateGeometry {
    val tail = listOf(
        NormPoint(0.62f, 0.48f),
        NormPoint(0.76f, 0.50f),
        NormPoint(0.88f, 0.45f),
        NormPoint(0.94f, 0.49f),
        NormPoint(0.90f, 0.60f),
        NormPoint(0.78f, 0.66f),
        NormPoint(0.62f, 0.65f),
    )
    val neck = roundedRectPolygon(left = 0.23f, top = 0.27f, right = 0.36f, bottom = 0.58f, cornerR = 0.055f)
    val head = ovalPolygon(cx = 0.24f, cy = 0.25f, rx = 0.145f, ry = 0.105f, steps = 28)
    val frontLeg = roundedRectPolygon(left = 0.32f, top = 0.64f, right = 0.45f, bottom = 0.89f, cornerR = 0.048f)
    val backLeg = roundedRectPolygon(left = 0.54f, top = 0.64f, right = 0.67f, bottom = 0.89f, cornerR = 0.048f)
    val body = ovalPolygon(cx = 0.50f, cy = 0.56f, rx = 0.24f, ry = 0.175f, steps = 32)
    val belly = ovalPolygon(cx = 0.50f, cy = 0.645f, rx = 0.145f, ry = 0.078f, steps = 28)
    val plate1 = circlePolygon(cx = 0.42f, cy = 0.355f, r = 0.060f, steps = 22)
    val plate2 = circlePolygon(cx = 0.54f, cy = 0.340f, r = 0.064f, steps = 22)
    val plate3 = circlePolygon(cx = 0.66f, cy = 0.385f, r = 0.056f, steps = 22)
    val spot1 = circlePolygon(cx = 0.45f, cy = 0.505f, r = 0.050f, steps = 22)
    val spot2 = circlePolygon(cx = 0.61f, cy = 0.525f, r = 0.044f, steps = 22)

    val segments = listOf(
        PaintSegment("tail", tail, NormPoint(0.81f, 0.56f)),
        PaintSegment("front_leg", frontLeg, NormPoint(0.385f, 0.78f)),
        PaintSegment("back_leg", backLeg, NormPoint(0.605f, 0.78f)),
        PaintSegment("body", body, NormPoint(0.53f, 0.50f)),
        PaintSegment("belly", belly, NormPoint(0.50f, 0.65f)),
        PaintSegment("neck", neck, NormPoint(0.295f, 0.45f)),
        PaintSegment("head", head, NormPoint(0.27f, 0.24f)),
        PaintSegment("plate_1", plate1, NormPoint(0.42f, 0.355f)),
        PaintSegment("plate_2", plate2, NormPoint(0.54f, 0.340f)),
        PaintSegment("plate_3", plate3, NormPoint(0.66f, 0.385f)),
        PaintSegment("spot_1", spot1, NormPoint(0.45f, 0.505f)),
        PaintSegment("spot_2", spot2, NormPoint(0.61f, 0.525f)),
    )

    val decorations = listOf(
        PaintDecoration.FilledDot(NormPoint(0.19f, 0.225f), 0.017f),
        PaintDecoration.Polyline(
            quadraticCurve(
                p0 = NormPoint(0.125f, 0.28f),
                p1 = NormPoint(0.18f, 0.32f),
                p2 = NormPoint(0.235f, 0.28f),
            ),
        ),
    )

    return PaintTemplateGeometry(PaintTemplate.DINO, segments, decorations)
}

private fun buildRainbowGeometry(): PaintTemplateGeometry {
    val cx = 0.50f
    val baseY = 0.74f

    val segments = listOf(
        PaintSegment(
            id = "band_outer",
            polygon = annularArcPolygon(cx, baseY, innerR = 0.36f, outerR = 0.44f, startDeg = 180f, sweepDeg = 180f),
            tapCenter = NormPoint(0.50f, 0.34f),
        ),
        PaintSegment(
            id = "band_upper",
            polygon = annularArcPolygon(cx, baseY, innerR = 0.28f, outerR = 0.36f, startDeg = 180f, sweepDeg = 180f),
            tapCenter = NormPoint(0.50f, 0.42f),
        ),
        PaintSegment(
            id = "band_lower",
            polygon = annularArcPolygon(cx, baseY, innerR = 0.20f, outerR = 0.28f, startDeg = 180f, sweepDeg = 180f),
            tapCenter = NormPoint(0.50f, 0.50f),
        ),
        PaintSegment(
            id = "band_inner",
            polygon = annularArcPolygon(cx, baseY, innerR = 0.12f, outerR = 0.20f, startDeg = 180f, sweepDeg = 180f),
            tapCenter = NormPoint(0.50f, 0.58f),
        ),
        PaintSegment(
            id = "cloud_left",
            polygon = cloudPolygon(cx = 0.20f, cy = 0.76f, width = 0.32f, height = 0.18f),
            tapCenter = NormPoint(0.20f, 0.76f),
        ),
        PaintSegment(
            id = "cloud_right",
            polygon = cloudPolygon(cx = 0.80f, cy = 0.76f, width = 0.32f, height = 0.18f),
            tapCenter = NormPoint(0.80f, 0.76f),
        ),
        PaintSegment(
            id = "sun",
            polygon = circlePolygon(cx = 0.84f, cy = 0.20f, r = 0.105f, steps = 28),
            tapCenter = NormPoint(0.84f, 0.20f),
        ),
    )

    val sunCx = 0.84f
    val sunCy = 0.20f
    val sunR = 0.105f
    val decorations = buildList {
        for (i in 0 until 8) {
            val angle = (2.0 * PI * i) / 8.0
            add(
                PaintDecoration.Polyline(
                    listOf(
                        NormPoint(sunCx + (cos(angle) * sunR * 1.24f).toFloat(), sunCy + (sin(angle) * sunR * 1.24f).toFloat()),
                        NormPoint(sunCx + (cos(angle) * sunR * 1.56f).toFloat(), sunCy + (sin(angle) * sunR * 1.56f).toFloat()),
                    ),
                ),
            )
        }
        add(PaintDecoration.FilledDot(NormPoint(sunCx - 0.032f, sunCy - 0.015f), 0.012f))
        add(PaintDecoration.FilledDot(NormPoint(sunCx + 0.032f, sunCy - 0.015f), 0.012f))
        add(
            PaintDecoration.Polyline(
                quadraticCurve(
                    p0 = NormPoint(sunCx - 0.036f, sunCy + 0.022f),
                    p1 = NormPoint(sunCx, sunCy + 0.056f),
                    p2 = NormPoint(sunCx + 0.036f, sunCy + 0.022f),
                ),
            ),
        )
    }

    return PaintTemplateGeometry(PaintTemplate.RAINBOW, segments, decorations)
}

private fun buildRocketGeometry(): PaintTemplateGeometry {
    val leftFin = listOf(
        NormPoint(0.36f, 0.54f),
        NormPoint(0.20f, 0.72f),
        NormPoint(0.28f, 0.74f),
        NormPoint(0.37f, 0.69f),
    )
    val rightFin = listOf(
        NormPoint(0.64f, 0.54f),
        NormPoint(0.80f, 0.72f),
        NormPoint(0.72f, 0.74f),
        NormPoint(0.63f, 0.69f),
    )
    val flame = buildList {
        add(NormPoint(0.41f, 0.72f))
        addAll(quadraticCurve(NormPoint(0.41f, 0.72f), NormPoint(0.39f, 0.84f), NormPoint(0.50f, 0.93f), 10).drop(1))
        addAll(quadraticCurve(NormPoint(0.50f, 0.93f), NormPoint(0.61f, 0.84f), NormPoint(0.59f, 0.72f), 10).drop(1))
    }
    val bodyLower = roundedRectPolygon(left = 0.36f, top = 0.33f, right = 0.64f, bottom = 0.72f, cornerR = 0.035f)
    val noseCone = buildList {
        add(NormPoint(0.50f, 0.08f))
        addAll(quadraticCurve(NormPoint(0.50f, 0.08f), NormPoint(0.62f, 0.20f), NormPoint(0.64f, 0.35f), 12).drop(1))
        add(NormPoint(0.36f, 0.35f))
        addAll(quadraticCurve(NormPoint(0.36f, 0.35f), NormPoint(0.38f, 0.20f), NormPoint(0.50f, 0.08f), 12).drop(1))
    }
    val portholeRing = circlePolygon(cx = 0.50f, cy = 0.48f, r = 0.105f, steps = 28)
    val portholeGlass = circlePolygon(cx = 0.50f, cy = 0.48f, r = 0.068f, steps = 24)
    val starLeft = starPolygon(cx = 0.18f, cy = 0.28f, outerR = 0.095f, innerR = 0.048f)
    val starRight = starPolygon(cx = 0.82f, cy = 0.25f, outerR = 0.088f, innerR = 0.045f)
    val planet = circlePolygon(cx = 0.82f, cy = 0.72f, r = 0.092f, steps = 28)

    val segments = listOf(
        PaintSegment("left_fin", leftFin, NormPoint(0.28f, 0.66f)),
        PaintSegment("right_fin", rightFin, NormPoint(0.72f, 0.66f)),
        PaintSegment("flame", flame, NormPoint(0.50f, 0.82f)),
        PaintSegment("body_lower", bodyLower, NormPoint(0.50f, 0.64f)),
        PaintSegment("nose_cone", noseCone, NormPoint(0.50f, 0.24f)),
        PaintSegment("porthole_ring", portholeRing, NormPoint(0.50f, 0.392f)),
        PaintSegment("porthole_glass", portholeGlass, NormPoint(0.50f, 0.48f)),
        PaintSegment("star_left", starLeft, NormPoint(0.18f, 0.28f)),
        PaintSegment("star_right", starRight, NormPoint(0.82f, 0.25f)),
        PaintSegment("planet", planet, NormPoint(0.82f, 0.72f)),
    )

    val decorations = listOf(
        PaintDecoration.Polyline(
            quadraticCurve(
                p0 = NormPoint(0.69f, 0.75f),
                p1 = NormPoint(0.82f, 0.79f),
                p2 = NormPoint(0.95f, 0.69f),
            ),
        ),
    )

    return PaintTemplateGeometry(PaintTemplate.ROCKET, segments, decorations)
}

private fun buildWhaleGeometry(): PaintTemplateGeometry {
    val spoutLeft = ovalPolygon(cx = 0.30f, cy = 0.19f, rx = 0.072f, ry = 0.088f, steps = 24)
    val spoutRight = ovalPolygon(cx = 0.47f, cy = 0.19f, rx = 0.072f, ry = 0.088f, steps = 24)
    val tail = listOf(
        NormPoint(0.68f, 0.48f),
        NormPoint(0.78f, 0.40f),
        NormPoint(0.84f, 0.29f),
        NormPoint(0.92f, 0.36f),
        NormPoint(0.88f, 0.47f),
        NormPoint(0.95f, 0.56f),
        NormPoint(0.85f, 0.62f),
        NormPoint(0.74f, 0.55f),
    )
    val body = ovalPolygon(cx = 0.44f, cy = 0.50f, rx = 0.31f, ry = 0.20f, steps = 36)
    val belly = ovalPolygon(cx = 0.40f, cy = 0.61f, rx = 0.22f, ry = 0.085f, steps = 28)
    val bubble1 = circlePolygon(cx = 0.16f, cy = 0.25f, r = 0.056f, steps = 22)
    val bubble2 = circlePolygon(cx = 0.72f, cy = 0.22f, r = 0.050f, steps = 22)
    val water = buildList {
        add(NormPoint(0.06f, 0.78f))
        addAll(quadraticCurve(NormPoint(0.06f, 0.78f), NormPoint(0.20f, 0.71f), NormPoint(0.35f, 0.78f), 10).drop(1))
        addAll(quadraticCurve(NormPoint(0.35f, 0.78f), NormPoint(0.50f, 0.84f), NormPoint(0.65f, 0.78f), 10).drop(1))
        addAll(quadraticCurve(NormPoint(0.65f, 0.78f), NormPoint(0.80f, 0.71f), NormPoint(0.94f, 0.78f), 10).drop(1))
        add(NormPoint(0.94f, 0.90f))
        add(NormPoint(0.06f, 0.90f))
    }

    val segments = listOf(
        PaintSegment("spout_left", spoutLeft, NormPoint(0.30f, 0.19f)),
        PaintSegment("spout_right", spoutRight, NormPoint(0.47f, 0.19f)),
        PaintSegment("tail", tail, NormPoint(0.84f, 0.46f)),
        PaintSegment("body", body, NormPoint(0.46f, 0.44f)),
        PaintSegment("belly", belly, NormPoint(0.40f, 0.61f)),
        PaintSegment("bubble_1", bubble1, NormPoint(0.16f, 0.25f)),
        PaintSegment("bubble_2", bubble2, NormPoint(0.72f, 0.22f)),
        PaintSegment("water", water, NormPoint(0.50f, 0.85f)),
    )

    val decorations = listOf(
        PaintDecoration.FilledDot(NormPoint(0.26f, 0.46f), 0.018f),
        PaintDecoration.Polyline(
            quadraticCurve(
                p0 = NormPoint(0.15f, 0.54f),
                p1 = NormPoint(0.24f, 0.59f),
                p2 = NormPoint(0.31f, 0.53f),
            ),
        ),
    )

    return PaintTemplateGeometry(PaintTemplate.WHALE, segments, decorations)
}

private fun buildButterflyGeometry(): PaintTemplateGeometry {
    val leftUpper = ovalPolygon(cx = 0.28f, cy = 0.37f, rx = 0.195f, ry = 0.165f, steps = 30)
    val rightUpper = ovalPolygon(cx = 0.72f, cy = 0.37f, rx = 0.195f, ry = 0.165f, steps = 30)
    val leftLower = ovalPolygon(cx = 0.32f, cy = 0.66f, rx = 0.155f, ry = 0.150f, steps = 28)
    val rightLower = ovalPolygon(cx = 0.68f, cy = 0.66f, rx = 0.155f, ry = 0.150f, steps = 28)
    val spotTopLeft = circlePolygon(cx = 0.25f, cy = 0.36f, r = 0.075f, steps = 24)
    val spotTopRight = circlePolygon(cx = 0.75f, cy = 0.36f, r = 0.075f, steps = 24)
    val spotBotLeft = circlePolygon(cx = 0.30f, cy = 0.67f, r = 0.060f, steps = 22)
    val spotBotRight = circlePolygon(cx = 0.70f, cy = 0.67f, r = 0.060f, steps = 22)
    val body = roundedRectPolygon(left = 0.445f, top = 0.31f, right = 0.555f, bottom = 0.80f, cornerR = 0.052f)
    val head = circlePolygon(cx = 0.50f, cy = 0.245f, r = 0.080f, steps = 24)

    val segments = listOf(
        PaintSegment("left_upper_wing", leftUpper, NormPoint(0.37f, 0.31f)),
        PaintSegment("right_upper_wing", rightUpper, NormPoint(0.63f, 0.31f)),
        PaintSegment("left_lower_wing", leftLower, NormPoint(0.38f, 0.61f)),
        PaintSegment("right_lower_wing", rightLower, NormPoint(0.62f, 0.61f)),
        PaintSegment("spot_top_left", spotTopLeft, NormPoint(0.25f, 0.36f)),
        PaintSegment("spot_top_right", spotTopRight, NormPoint(0.75f, 0.36f)),
        PaintSegment("spot_bot_left", spotBotLeft, NormPoint(0.30f, 0.67f)),
        PaintSegment("spot_bot_right", spotBotRight, NormPoint(0.70f, 0.67f)),
        PaintSegment("body", body, NormPoint(0.50f, 0.56f)),
        PaintSegment("head", head, NormPoint(0.50f, 0.245f)),
    )

    val decorations = listOf(
        PaintDecoration.Polyline(
            quadraticCurve(
                p0 = NormPoint(0.46f, 0.17f),
                p1 = NormPoint(0.38f, 0.08f),
                p2 = NormPoint(0.33f, 0.12f),
            ),
        ),
        PaintDecoration.Polyline(
            quadraticCurve(
                p0 = NormPoint(0.54f, 0.17f),
                p1 = NormPoint(0.62f, 0.08f),
                p2 = NormPoint(0.67f, 0.12f),
            ),
        ),
        PaintDecoration.FilledDot(NormPoint(0.472f, 0.232f), 0.011f),
        PaintDecoration.FilledDot(NormPoint(0.528f, 0.232f), 0.011f),
    )

    return PaintTemplateGeometry(PaintTemplate.BUTTERFLY, segments, decorations)
}

private fun circlePolygon(cx: Float, cy: Float, r: Float, steps: Int): List<NormPoint> =
    ovalPolygon(cx, cy, r, r, steps)

private fun ovalPolygon(cx: Float, cy: Float, rx: Float, ry: Float, steps: Int): List<NormPoint> =
    List(steps) { i ->
        val angle = (2.0 * PI * i) / steps
        NormPoint(
            x = cx + (cos(angle) * rx).toFloat(),
            y = cy + (sin(angle) * ry).toFloat(),
        )
    }

private fun roundedRectPolygon(
    left: Float,
    top: Float,
    right: Float,
    bottom: Float,
    cornerR: Float,
    stepsPerCorner: Int = 5,
): List<NormPoint> {
    val r = cornerR.coerceAtMost(((right - left) / 2f).coerceAtMost((bottom - top) / 2f))
    val corners = listOf(
        Triple(right - r, top + r, -90.0),
        Triple(right - r, bottom - r, 0.0),
        Triple(left + r, bottom - r, 90.0),
        Triple(left + r, top + r, 180.0),
    )
    return buildList {
        corners.forEach { (ccx, ccy, startDeg) ->
            for (s in 0..stepsPerCorner) {
                val rad = (startDeg + (90.0 * s) / stepsPerCorner) * PI / 180.0
                add(NormPoint(ccx + (cos(rad) * r).toFloat(), ccy + (sin(rad) * r).toFloat()))
            }
        }
    }
}

private fun starPolygon(
    cx: Float,
    cy: Float,
    outerR: Float,
    innerR: Float,
    points: Int = 5,
): List<NormPoint> = List(points * 2) { i ->
    val angle = -PI / 2.0 + i * PI / points
    val r = if (i % 2 == 0) outerR else innerR
    NormPoint(
        x = cx + (cos(angle) * r).toFloat(),
        y = cy + (sin(angle) * r).toFloat(),
    )
}

private fun annularArcPolygon(
    cx: Float,
    cy: Float,
    innerR: Float,
    outerR: Float,
    startDeg: Float,
    sweepDeg: Float,
    steps: Int = 28,
): List<NormPoint> = buildList {
    for (i in 0..steps) {
        val rad = (startDeg + (sweepDeg * i) / steps) * PI / 180.0
        add(NormPoint(cx + (cos(rad) * outerR).toFloat(), cy + (sin(rad) * outerR).toFloat()))
    }
    for (i in steps downTo 0) {
        val rad = (startDeg + (sweepDeg * i) / steps) * PI / 180.0
        add(NormPoint(cx + (cos(rad) * innerR).toFloat(), cy + (sin(rad) * innerR).toFloat()))
    }
}

private fun cloudPolygon(
    cx: Float,
    cy: Float,
    width: Float,
    height: Float,
): List<NormPoint> {
    val hw = width / 2f
    val hh = height / 2f
    return buildList {
        add(NormPoint(cx - hw * 0.72f, cy + hh * 0.75f))
        addAll(quadraticCurve(NormPoint(cx - hw * 0.72f, cy + hh * 0.75f), NormPoint(cx - hw * 1.12f, cy + hh * 0.10f), NormPoint(cx - hw * 0.56f, cy - hh * 0.28f), 8).drop(1))
        addAll(quadraticCurve(NormPoint(cx - hw * 0.56f, cy - hh * 0.28f), NormPoint(cx, cy - hh * 1.25f), NormPoint(cx + hw * 0.56f, cy - hh * 0.28f), 10).drop(1))
        addAll(quadraticCurve(NormPoint(cx + hw * 0.56f, cy - hh * 0.28f), NormPoint(cx + hw * 1.12f, cy + hh * 0.10f), NormPoint(cx + hw * 0.72f, cy + hh * 0.75f), 8).drop(1))
    }
}

private fun quadraticCurve(
    p0: NormPoint,
    p1: NormPoint,
    p2: NormPoint,
    steps: Int = 10,
): List<NormPoint> = List(steps + 1) { i ->
    val t = i.toFloat() / steps
    val inv = 1f - t
    NormPoint(
        x = inv * inv * p0.x + 2f * inv * t * p1.x + t * t * p2.x,
        y = inv * inv * p0.y + 2f * inv * t * p1.y + t * t * p2.y,
    )
}
