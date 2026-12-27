package com.example.gamelets.wash

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.example.ui.theme.InkNavy
import com.example.ui.theme.InkNavyMuted
import com.example.ui.theme.PaperWhite
import com.example.ui.theme.ToyAqua
import com.example.ui.theme.ToyAquaSoft
import com.example.ui.theme.ToySky
import com.example.ui.theme.ToySun
import com.example.ui.theme.ToySunDeep
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val MudShades = listOf(
    Color(0xFF7D4F30),
    Color(0xFF6B4126),
    Color(0xFF8F5C38),
)

private val FoamShades = listOf(
    Color(0xFFFFFFFF),
    Color(0xFFEAF8FF),
    Color(0xFFD9F3FC),
)

private val DustShades = listOf(
    Color(0xFF7B7F9E),
    Color(0xFF686D8C),
    Color(0xFF9094B2),
)

/**
 * Hub emblem showing a bright yellow bath sponge surrounded by glossy soap bubbles.
 */
@Composable
fun WashBadgeIllustration(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val u = size.minDimension * 0.42f
        val outline = Stroke(
            width = (u * 0.11f).coerceAtLeast(3f),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
        )

        // Chunky tilted yellow scrubbing sponge
        rotate(degrees = -14f, pivot = Offset(cx, cy + u * 0.08f)) {
            val w = u * 1.32f
            val h = u * 0.88f
            val topLeft = Offset(cx - w / 2f, cy - h / 2f + u * 0.08f)
            drawRoundRect(
                color = ToySunDeep,
                topLeft = Offset(topLeft.x, topLeft.y + u * 0.12f),
                size = Size(w, h),
                cornerRadius = CornerRadius(u * 0.22f, u * 0.22f),
            )
            drawRoundRect(
                color = ToySun,
                topLeft = topLeft,
                size = Size(w, h),
                cornerRadius = CornerRadius(u * 0.22f, u * 0.22f),
            )
            // Sponge pores
            val poreColor = ToySunDeep.copy(alpha = 0.65f)
            drawCircle(poreColor, u * 0.10f, Offset(topLeft.x + w * 0.28f, topLeft.y + h * 0.34f))
            drawCircle(poreColor, u * 0.07f, Offset(topLeft.x + w * 0.56f, topLeft.y + h * 0.26f))
            drawCircle(poreColor, u * 0.11f, Offset(topLeft.x + w * 0.72f, topLeft.y + h * 0.62f))
            drawCircle(poreColor, u * 0.08f, Offset(topLeft.x + w * 0.36f, topLeft.y + h * 0.72f))
            drawRoundRect(
                color = InkNavy,
                topLeft = topLeft,
                size = Size(w, h),
                cornerRadius = CornerRadius(u * 0.22f, u * 0.22f),
                style = outline,
            )
        }

        // Crisp soapy bubbles floating above the sponge
        val bubbles = listOf(
            Triple(cx - u * 0.54f, cy - u * 0.44f, u * 0.32f),
            Triple(cx + u * 0.04f, cy - u * 0.56f, u * 0.24f),
            Triple(cx + u * 0.56f, cy - u * 0.34f, u * 0.30f),
        )
        bubbles.forEach { (bx, by, br) ->
            drawCircle(ToyAquaSoft, br, Offset(bx, by))
            drawCircle(PaperWhite.copy(alpha = 0.85f), br * 0.32f, Offset(bx - br * 0.32f, by - br * 0.30f))
            drawCircle(InkNavy, br, Offset(bx, by), style = Stroke(outline.width * 0.85f))
        }
    }
}

/**
 * Draws a single chunky organic mess blob (Mud splat, soapy Foam bubble, or
 * cosmic Dust puff) scaled cleanly for pop-out shrink animations.
 */
fun DrawScope.drawMessBlob(
    messKind: MessKind,
    center: Offset,
    radius: Float,
    shadeVariant: Int,
    shapeSeed: Int,
    scale: Float = 1f,
    alpha: Float = 1f,
) {
    val r = radius * scale
    if (r <= 1.5f || alpha <= 0.02f) return

    when (messKind) {
        MessKind.MUD -> {
            val fill = MudShades[Math.floorMod(shadeVariant, MudShades.size)].copy(alpha = alpha)
            val outlineColor = Color(0xFF472814).copy(alpha = alpha)
            val path = organicBlobPath(center, r, lobes = 6, wobbleAmp = 0.14f, seed = shapeSeed)
            drawPath(path = path, color = fill)
            drawPath(
                path = path,
                color = outlineColor,
                style = Stroke(width = (r * 0.075f).coerceAtLeast(2.2f), cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
            // Soft mud gloss highlight
            drawOval(
                color = Color(0xFFA9744F).copy(alpha = 0.45f * alpha),
                topLeft = Offset(center.x - r * 0.48f, center.y - r * 0.50f),
                size = Size(r * 0.42f, r * 0.24f),
            )
        }
        MessKind.FOAM -> {
            val fill = FoamShades[Math.floorMod(shadeVariant, FoamShades.size)].copy(alpha = 0.96f * alpha)
            val rim = ToyAqua.copy(alpha = 0.72f * alpha)
            drawCircle(color = fill, radius = r, center = center)
            drawCircle(
                color = rim,
                radius = r,
                center = center,
                style = Stroke(width = (r * 0.075f).coerceAtLeast(2.2f)),
            )
            // Subtle inner bubble tint crescent
            drawCircle(
                color = ToySky.copy(alpha = 0.14f * alpha),
                radius = r * 0.72f,
                center = Offset(center.x + r * 0.14f, center.y + r * 0.16f),
            )
            // Glossy white highlight arc dot
            drawOval(
                color = PaperWhite.copy(alpha = 0.92f * alpha),
                topLeft = Offset(center.x - r * 0.46f, center.y - r * 0.50f),
                size = Size(r * 0.42f, r * 0.22f),
            )
        }
        MessKind.DUST -> {
            val fill = DustShades[Math.floorMod(shadeVariant, DustShades.size)].copy(alpha = 0.94f * alpha)
            val outlineColor = InkNavyMuted.copy(alpha = 0.85f * alpha)
            val path = organicBlobPath(center, r, lobes = 7, wobbleAmp = 0.11f, seed = shapeSeed)
            drawPath(path = path, color = fill)
            drawPath(
                path = path,
                color = outlineColor,
                style = Stroke(width = (r * 0.065f).coerceAtLeast(2f), cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
            // Tiny dusty puff highlight specks
            drawCircle(
                color = Color(0xFFD5D8EB).copy(alpha = 0.70f * alpha),
                radius = r * 0.18f,
                center = Offset(center.x - r * 0.28f, center.y - r * 0.26f),
            )
        }
    }
}

/**
 * Draws a playful floating scrubbing sponge icon under the active drag finger.
 */
fun DrawScope.drawSpongeCursor(
    center: Offset,
    radius: Float,
) {
    rotate(degrees = -16f, pivot = center) {
        val w = radius * 1.9f
        val h = radius * 1.3f
        val topLeft = Offset(center.x - w / 2f, center.y - h / 2f)
        val outline = Stroke(width = (radius * 0.14f).coerceAtLeast(3f), cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawRoundRect(
            color = ToySunDeep,
            topLeft = Offset(topLeft.x, topLeft.y + radius * 0.16f),
            size = Size(w, h),
            cornerRadius = CornerRadius(radius * 0.35f, radius * 0.35f),
        )
        drawRoundRect(
            color = ToySun,
            topLeft = topLeft,
            size = Size(w, h),
            cornerRadius = CornerRadius(radius * 0.35f, radius * 0.35f),
        )
        drawCircle(ToySunDeep.copy(alpha = 0.55f), radius * 0.14f, Offset(center.x - w * 0.22f, center.y - h * 0.14f))
        drawCircle(ToySunDeep.copy(alpha = 0.55f), radius * 0.11f, Offset(center.x + w * 0.20f, center.y + h * 0.16f))
        drawRoundRect(
            color = InkNavy,
            topLeft = topLeft,
            size = Size(w, h),
            cornerRadius = CornerRadius(radius * 0.35f, radius * 0.35f),
            style = outline,
        )
    }
}

private fun organicBlobPath(
    center: Offset,
    radius: Float,
    lobes: Int,
    wobbleAmp: Float,
    seed: Int,
): Path {
    val phase = (seed % 360) * (PI / 180.0)
    val steps = 28
    return Path().apply {
        for (i in 0..steps) {
            val angle = (2.0 * PI * i) / steps
            val wobble = 1f + wobbleAmp * sin(angle * lobes + phase).toFloat()
            val rad = radius * wobble
            val x = center.x + (cos(angle) * rad).toFloat()
            val y = center.y + (sin(angle) * rad).toFloat()
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }
}
