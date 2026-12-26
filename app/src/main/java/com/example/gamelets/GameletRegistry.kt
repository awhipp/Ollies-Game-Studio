package com.example.gamelets

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.example.R
import com.example.gamelets.coloring.ColoringGameletScreen
import com.example.gamelets.learn.AnimalIllustration
import com.example.gamelets.learn.AnimalsGameletScreen
import com.example.gamelets.learn.ColorsGameletScreen
import com.example.gamelets.learn.PaintSplashIllustration
import com.example.gamelets.learn.ShapeIllustration
import com.example.gamelets.learn.ShapesGameletScreen
import com.example.ui.theme.InkNavy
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
import com.example.ui.theme.ToySky
import com.example.ui.theme.ToySkyDeep
import com.example.ui.theme.ToySkySoft
import com.example.ui.theme.ToySun

/**
 * Central plugin-style registry of all gamelets in Ollie's Game Studio.
 *
 * Adding a new gamelet (e.g., Numbers, Vehicles, ABCs, Musical Piano) only
 * requires adding a new [GameletDefinition] entry to [allGamelets]. The Studio
 * Hub grid, Parent Lock stage frame, immersive mode, and shared audio engine
 * automatically pick it up.
 */
object GameletRegistry {

    val allGamelets: List<GameletDefinition> = listOf(
        GameletDefinition(
            id = "coloring",
            titleRes = R.string.gamelet_coloring_title,
            subtitleRes = R.string.gamelet_coloring_subtitle,
            primaryColor = ToyCoral,
            shadowColor = ToyCoralDeep,
            softBgColor = ToyCoralSoft,
            badgeContent = { mod -> ColoringBadgeIllustration(mod) },
            content = { audio -> ColoringGameletScreen(audio = audio) },
        ),
        GameletDefinition(
            id = "animals",
            titleRes = R.string.gamelet_animals_title,
            subtitleRes = R.string.gamelet_animals_subtitle,
            primaryColor = ToyMeadow,
            shadowColor = ToyMeadowDeep,
            softBgColor = ToyMeadowSoft,
            badgeContent = { mod -> AnimalIllustration(animalId = "lion", modifier = mod) },
            content = { audio -> AnimalsGameletScreen(audio = audio) },
        ),
        GameletDefinition(
            id = "colors",
            titleRes = R.string.gamelet_colors_title,
            subtitleRes = R.string.gamelet_colors_subtitle,
            primaryColor = ToySky,
            shadowColor = ToySkyDeep,
            softBgColor = ToySkySoft,
            badgeContent = { mod ->
                PaintSplashIllustration(
                    fillColor = ToyBerry,
                    rimColor = ToyBerryDeep,
                    modifier = mod,
                )
            },
            content = { audio -> ColorsGameletScreen(audio = audio) },
        ),
        GameletDefinition(
            id = "shapes",
            titleRes = R.string.gamelet_shapes_title,
            subtitleRes = R.string.gamelet_shapes_subtitle,
            primaryColor = ToyBerry,
            shadowColor = ToyBerryDeep,
            softBgColor = ToyBerrySoft,
            badgeContent = { mod ->
                ShapeIllustration(
                    shapeId = "star",
                    fillColor = ToySun,
                    modifier = mod,
                )
            },
            content = { audio -> ShapesGameletScreen(audio = audio) },
        ),
    )

    fun findById(id: String?): GameletDefinition? =
        if (id == null) null else allGamelets.firstOrNull { it.id == id }
}

@Composable
private fun ColoringBadgeIllustration(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val u = size.minDimension * 0.42f
        val outline = Stroke(
            width = (u * 0.11f).coerceAtLeast(3f),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
        )

        // Bright paint dots behind crayon
        drawCircle(ToySun, u * 0.28f, Offset(cx - u * 0.56f, cy - u * 0.44f))
        drawCircle(ToySky, u * 0.24f, Offset(cx + u * 0.60f, cy - u * 0.36f))
        drawCircle(ToyMeadow, u * 0.26f, Offset(cx + u * 0.54f, cy + u * 0.48f))
        drawCircle(ToyOrange, u * 0.22f, Offset(cx - u * 0.54f, cy + u * 0.52f))

        // Chunky tilted red crayon
        rotate(degrees = -34f, pivot = Offset(cx, cy)) {
            val w = u * 0.54f
            val bodyH = u * 1.18f
            val top = cy - u * 0.42f

            // Crayon tip
            val tip = Path().apply {
                moveTo(cx - w * 0.46f, top)
                lineTo(cx - w * 0.16f, top - u * 0.44f)
                lineTo(cx + w * 0.16f, top - u * 0.44f)
                lineTo(cx + w * 0.46f, top)
                close()
            }
            drawPath(tip, ToyCoral)
            drawPath(tip, InkNavy, style = outline)

            // Crayon body
            drawRoundRect(
                color = ToyCoral,
                topLeft = Offset(cx - w / 2f, top),
                size = Size(w, bodyH),
                cornerRadius = CornerRadius(u * 0.12f, u * 0.12f),
            )
            // Wrapper stripes
            drawRect(
                color = ToySun,
                topLeft = Offset(cx - w / 2f, top + bodyH * 0.22f),
                size = Size(w, bodyH * 0.54f),
            )
            drawRoundRect(
                color = InkNavy,
                topLeft = Offset(cx - w / 2f, top),
                size = Size(w, bodyH),
                cornerRadius = CornerRadius(u * 0.12f, u * 0.12f),
                style = outline,
            )
        }
    }
}
