package com.example.gamelets.learn

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.R
import com.example.gamelets.GameletAudioCallbacks
import com.example.gamelets.LearningCardItem
import com.example.ui.theme.InkNavy
import com.example.ui.theme.PaperWhite
import com.example.ui.theme.ToyBerry
import com.example.ui.theme.ToyBerryDeep
import com.example.ui.theme.ToyBerrySoft
import com.example.ui.theme.ToyBrown
import com.example.ui.theme.ToyBrownDeep
import com.example.ui.theme.ToyBrownSoft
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
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val ColorCards = listOf(
    LearningCardItem("red", R.string.color_red, ToyCoral, ToyCoralDeep, ToyCoralSoft, 0),
    LearningCardItem("orange", R.string.color_orange, ToyOrange, ToyOrangeDeep, ToyOrangeSoft, 1),
    LearningCardItem("yellow", R.string.color_yellow, ToySun, ToySunDeep, ToySunSoft, 2),
    LearningCardItem("green", R.string.color_green, ToyMeadow, ToyMeadowDeep, ToyMeadowSoft, 3),
    LearningCardItem("blue", R.string.color_blue, ToySky, ToySkyDeep, ToySkySoft, 4),
    LearningCardItem("purple", R.string.color_purple, ToyBerry, ToyBerryDeep, ToyBerrySoft, 5),
    LearningCardItem("pink", R.string.color_pink, ToyPink, ToyPinkDeep, ToyPinkSoft, 6),
    LearningCardItem("brown", R.string.color_brown, ToyBrown, ToyBrownDeep, ToyBrownSoft, 7),
)

@Composable
fun ColorsGameletScreen(
    audio: GameletAudioCallbacks,
    modifier: Modifier = Modifier,
) {
    TapToLearnGrid(
        gameletId = "colors",
        items = ColorCards,
        audio = audio,
        burstColorsForItem = { item ->
            listOf(item.cardColor, item.shadowColor, PaperWhite, ToySun)
        },
        artwork = { item, _, artModifier ->
            PaintSplashIllustration(
                fillColor = item.cardColor,
                rimColor = item.shadowColor,
                modifier = artModifier,
            )
        },
        modifier = modifier,
    )
}

/**
 * Playful glossy paint-splat character with friendly eyes and orbiting droplets.
 */
@Composable
fun PaintSplashIllustration(
    fillColor: Color,
    rimColor: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = size.minDimension * 0.38f

        // Soft orbiting paint droplets
        val droplets = listOf(
            Triple(-0.98f, -0.58f, 0.16f),
            Triple(1.02f, -0.45f, 0.18f),
            Triple(-0.88f, 0.72f, 0.14f),
            Triple(0.92f, 0.68f, 0.15f),
            Triple(0.08f, -1.04f, 0.14f),
        )
        droplets.forEach { (dx, dy, dr) ->
            drawCircle(
                color = fillColor,
                radius = r * dr,
                center = Offset(cx + r * dx, cy + r * dy),
            )
        }

        // Organic playful paint blob
        val lobes = 7
        val blob = Path()
        val steps = 56
        for (i in 0..steps) {
            val angle = (2.0 * PI * i) / steps
            val wobble = 1f + 0.14f * sin(angle * lobes + 0.4).toFloat()
            val rad = r * wobble
            val x = cx + (cos(angle) * rad).toFloat()
            val y = cy + (sin(angle) * rad).toFloat()
            if (i == 0) blob.moveTo(x, y) else blob.lineTo(x, y)
        }
        blob.close()

        drawPath(blob, color = fillColor)
        drawPath(blob, color = rimColor, style = Stroke(width = (r * 0.09f).coerceAtLeast(3f)))

        // Glossy top-left shine highlight
        drawOval(
            color = PaperWhite.copy(alpha = 0.35f),
            topLeft = Offset(cx - r * 0.54f, cy - r * 0.56f),
            size = Size(r * 0.46f, r * 0.24f),
        )

        // Friendly smiling face
        val eyeColor = if (fillColor == ToySun) InkNavy else PaperWhite
        val pupilColor = InkNavy
        listOf(-r * 0.26f, r * 0.26f).forEach { dx ->
            drawCircle(PaperWhite, r * 0.15f, Offset(cx + dx, cy - r * 0.08f))
            drawCircle(pupilColor, r * 0.085f, Offset(cx + dx, cy - r * 0.08f))
            drawCircle(PaperWhite, r * 0.03f, Offset(cx + dx - r * 0.03f, cy - r * 0.11f))
        }
        val smile = Path().apply {
            moveTo(cx - r * 0.22f, cy + r * 0.20f)
            quadraticTo(cx, cy + r * 0.42f, cx + r * 0.22f, cy + r * 0.20f)
        }
        drawPath(
            path = smile,
            color = eyeColor,
            style = Stroke(width = (r * 0.09f).coerceAtLeast(3f), cap = StrokeCap.Round),
        )
    }
}
