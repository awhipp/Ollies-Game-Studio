package com.example.gamelets.learn

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.R
import com.example.gamelets.GameletAudioCallbacks
import com.example.gamelets.LearningCardItem
import com.example.ui.theme.InkNavy
import com.example.ui.theme.PaperWhite
import com.example.ui.theme.ToyBerry
import com.example.ui.theme.ToyBerryDeep
import com.example.ui.theme.ToyBerrySoft
import com.example.ui.theme.ToyCoral
import com.example.ui.theme.ToyCoralDeep
import com.example.ui.theme.ToyCoralSoft
import com.example.ui.theme.ToyMeadow
import com.example.ui.theme.ToyMeadowDeep
import com.example.ui.theme.ToyMeadowSoft
import com.example.ui.theme.ToyOrange
import com.example.ui.theme.ToyOrangeDeep
import com.example.ui.theme.ToyOrangeSoft
import com.example.ui.theme.ToyPink
import com.example.ui.theme.ToyPinkDeep
import com.example.ui.theme.ToyPinkSoft
import com.example.ui.theme.ToySky
import com.example.ui.theme.ToySkyDeep
import com.example.ui.theme.ToySkySoft
import com.example.ui.theme.ToySun
import com.example.ui.theme.ToySunDeep
import com.example.ui.theme.ToySunSoft
import com.example.ui.theme.ToyTeal
import com.example.ui.theme.ToyTealDeep
import com.example.ui.theme.ToyTealSoft
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val ShapeCards = listOf(
    LearningCardItem("circle", R.string.shape_circle, ToyCoral, ToyCoralDeep, ToyCoralSoft, 0),
    LearningCardItem("square", R.string.shape_square, ToySky, ToySkyDeep, ToySkySoft, 1),
    LearningCardItem("triangle", R.string.shape_triangle, ToyMeadow, ToyMeadowDeep, ToyMeadowSoft, 2),
    LearningCardItem("star", R.string.shape_star, ToySun, ToySunDeep, ToySunSoft, 3),
    LearningCardItem("heart", R.string.shape_heart, ToyPink, ToyPinkDeep, ToyPinkSoft, 4),
    LearningCardItem("rectangle", R.string.shape_rectangle, ToyOrange, ToyOrangeDeep, ToyOrangeSoft, 5),
    LearningCardItem("oval", R.string.shape_oval, ToyBerry, ToyBerryDeep, ToyBerrySoft, 6),
    LearningCardItem("diamond", R.string.shape_diamond, ToyTeal, ToyTealDeep, ToyTealSoft, 7),
)

@Composable
fun ShapesGameletScreen(
    audio: GameletAudioCallbacks,
    modifier: Modifier = Modifier,
) {
    TapToLearnGrid(
        gameletId = "shapes",
        items = ShapeCards,
        audio = audio,
        artwork = { item, tapCount, artModifier ->
            ShapeIllustration(
                shapeId = item.id,
                fillColor = item.cardColor,
                outlineColor = InkNavy,
                wiggleTrigger = tapCount,
                modifier = artModifier,
            )
        },
        modifier = modifier,
    )
}

@Composable
fun ShapeIllustration(
    shapeId: String,
    fillColor: Color,
    outlineColor: Color = InkNavy,
    wiggleTrigger: Int = 0,
    modifier: Modifier = Modifier,
) {
    val wiggle = remember { Animatable(0f) }
    LaunchedEffect(wiggleTrigger) {
        if (wiggleTrigger > 0) {
            wiggle.snapTo(14f)
            wiggle.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMedium,
                ),
            )
        }
    }

    Canvas(modifier = modifier.rotate(wiggle.value)) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = size.minDimension * 0.40f
        val stroke = Stroke(
            width = (r * 0.10f).coerceAtLeast(3.5f),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
        )

        when (shapeId) {
            "circle" -> {
                drawCircle(fillColor, r, Offset(cx, cy))
                drawCircle(outlineColor, r, Offset(cx, cy), style = stroke)
            }

            "square" -> {
                val side = r * 1.72f
                val topLeft = Offset(cx - side / 2f, cy - side / 2f)
                drawRoundRect(fillColor, topLeft, Size(side, side), CornerRadius(r * 0.16f, r * 0.16f))
                drawRoundRect(outlineColor, topLeft, Size(side, side), CornerRadius(r * 0.16f, r * 0.16f), style = stroke)
            }

            "triangle" -> {
                val path = Path().apply {
                    moveTo(cx, cy - r * 0.96f)
                    lineTo(cx + r * 1.00f, cy + r * 0.80f)
                    lineTo(cx - r * 1.00f, cy + r * 0.80f)
                    close()
                }
                drawPath(path, fillColor)
                drawPath(path, outlineColor, style = stroke)
            }

            "star" -> {
                val outer = r * 1.04f
                val inner = r * 0.48f
                val path = Path()
                for (i in 0 until 10) {
                    val angle = -PI / 2.0 + i * PI / 5.0
                    val rad = if (i % 2 == 0) outer else inner
                    val x = cx + (cos(angle) * rad).toFloat()
                    val y = cy + (sin(angle) * rad).toFloat()
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                path.close()
                drawPath(path, fillColor)
                drawPath(path, outlineColor, style = stroke)
            }

            "heart" -> {
                val path = Path().apply {
                    moveTo(cx, cy + r * 0.88f)
                    cubicTo(cx - r * 1.24f, cy + r * 0.16f, cx - r * 0.96f, cy - r * 1.06f, cx, cy - r * 0.34f)
                    cubicTo(cx + r * 0.96f, cy - r * 1.06f, cx + r * 1.24f, cy + r * 0.16f, cx, cy + r * 0.88f)
                    close()
                }
                drawPath(path, fillColor)
                drawPath(path, outlineColor, style = stroke)
            }

            "rectangle" -> {
                val w = r * 2.15f
                val h = r * 1.26f
                val topLeft = Offset(cx - w / 2f, cy - h / 2f)
                drawRoundRect(fillColor, topLeft, Size(w, h), CornerRadius(r * 0.14f, r * 0.14f))
                drawRoundRect(outlineColor, topLeft, Size(w, h), CornerRadius(r * 0.14f, r * 0.14f), style = stroke)
            }

            "oval" -> {
                val w = r * 2.10f
                val h = r * 1.38f
                val topLeft = Offset(cx - w / 2f, cy - h / 2f)
                drawOval(fillColor, topLeft, Size(w, h))
                drawOval(outlineColor, topLeft, Size(w, h), style = stroke)
            }

            "diamond" -> {
                val path = Path().apply {
                    moveTo(cx, cy - r * 1.02f)
                    lineTo(cx + r * 0.84f, cy)
                    lineTo(cx, cy + r * 1.02f)
                    lineTo(cx - r * 0.84f, cy)
                    close()
                }
                drawPath(path, fillColor)
                drawPath(path, outlineColor, style = stroke)
            }
        }

        // Cute tiny smile inside each shape (positioned cleanly so geometry stays unmistakable)
        val faceY = if (shapeId == "triangle") cy + r * 0.24f else cy + r * 0.04f
        drawShapeSmile(cx, faceY, r * 0.62f, fillColor == ToySun)
    }
}

private fun DrawScope.drawShapeSmile(
    cx: Float,
    cy: Float,
    scale: Float,
    darkFeatures: Boolean,
) {
    val smileColor = if (darkFeatures) InkNavy else PaperWhite
    listOf(-scale * 0.34f, scale * 0.34f).forEach { dx ->
        drawCircle(PaperWhite, scale * 0.18f, Offset(cx + dx, cy - scale * 0.14f))
        drawCircle(InkNavy, scale * 0.10f, Offset(cx + dx, cy - scale * 0.14f))
    }
    val smile = Path().apply {
        moveTo(cx - scale * 0.26f, cy + scale * 0.16f)
        quadraticTo(cx, cy + scale * 0.42f, cx + scale * 0.26f, cy + scale * 0.16f)
    }
    drawPath(
        path = smile,
        color = smileColor,
        style = Stroke(width = (scale * 0.11f).coerceAtLeast(2.8f), cap = StrokeCap.Round),
    )
}
