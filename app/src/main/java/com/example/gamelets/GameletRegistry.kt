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
import com.example.gamelets.abcsoundboard.AbcSoundboardBadgeIllustration
import com.example.gamelets.abcsoundboard.AbcSoundboardGameletScreen
import com.example.gamelets.abcsoup.AbcSoupBadgeIllustration
import com.example.gamelets.abcsoup.AbcSoupGameletScreen
import com.example.gamelets.blocks.BlockTowerBadgeIllustration
import com.example.gamelets.blocks.BlockTowerGameletScreen
import com.example.gamelets.bubbles.BubblePopBadgeIllustration
import com.example.gamelets.bubbles.BubblePopGameletScreen
import com.example.gamelets.busyboard.BusyBoardBadgeIllustration
import com.example.gamelets.busyboard.BusyBoardGameletScreen
import com.example.gamelets.coloring.ColoringGameletScreen
import com.example.gamelets.countingjar.CountingJarBadgeIllustration
import com.example.gamelets.countingjar.CountingJarGameletScreen
import com.example.gamelets.drums.DrumBandBadgeIllustration
import com.example.gamelets.drums.DrumBandGameletScreen
import com.example.gamelets.feedfriend.FeedFriendBadgeIllustration
import com.example.gamelets.feedfriend.FeedFriendGameletScreen
import com.example.gamelets.fireflies.FireflyLanternBadgeIllustration
import com.example.gamelets.fireflies.FireflyLanternGameletScreen
import com.example.gamelets.garden.GardenBadgeIllustration
import com.example.gamelets.garden.GardenGameletScreen
import com.example.gamelets.learn.AnimalIllustration
import com.example.gamelets.lettertrace.LetterTraceBadgeIllustration
import com.example.gamelets.lettertrace.LetterTraceGameletScreen
import com.example.gamelets.learn.AnimalsGameletScreen
import com.example.gamelets.learn.ColorsGameletScreen
import com.example.gamelets.learn.PaintSplashIllustration
import com.example.gamelets.learn.ShapeIllustration
import com.example.gamelets.learn.ShapesGameletScreen
import com.example.gamelets.lilypadhop.LilypadHopBadgeIllustration
import com.example.gamelets.lilypadhop.LilypadHopGameletScreen
import com.example.gamelets.marblerun.MarbleRunBadgeIllustration
import com.example.gamelets.marblerun.WoodenMarbleRunGameletScreen
import com.example.gamelets.minitown.MiniTownBadgeIllustration
import com.example.gamelets.minitown.MiniTownGameletScreen
import com.example.gamelets.paintbycolor.PaintByColorBadgeIllustration
import com.example.gamelets.paintbycolor.PaintByColorGameletScreen
import com.example.gamelets.pegboard.PegboardBadgeIllustration
import com.example.gamelets.pegboard.RainbowPegboardGameletScreen
import com.example.gamelets.peekaboo.PeekabooBadgeIllustration
import com.example.gamelets.peekaboo.PeekabooGameletScreen
import com.example.gamelets.popup.PopupToyBadgeIllustration
import com.example.gamelets.popup.PopupToyGameletScreen
import com.example.gamelets.shapetrain.ShapeSorterTrainGameletScreen
import com.example.gamelets.shapetrain.ShapeTrainBadgeIllustration
import com.example.gamelets.sillyface.SillyFaceBadgeIllustration
import com.example.gamelets.sillyface.SillyFaceGameletScreen
import com.example.gamelets.stickers.StickerBadgeIllustration
import com.example.gamelets.stickers.StickerSceneGameletScreen
import com.example.gamelets.wash.WashAndShineGameletScreen
import com.example.gamelets.wash.WashBadgeIllustration
import com.example.gamelets.xylophone.XylophoneBadgeIllustration
import com.example.gamelets.xylophone.XylophoneGameletScreen
import com.example.ui.theme.InkNavy
import com.example.ui.theme.ToyAqua
import com.example.ui.theme.ToyAquaDeep
import com.example.ui.theme.ToyAquaSoft
import com.example.ui.theme.ToyBerry
import com.example.ui.theme.ToyBerryDeep
import com.example.ui.theme.ToyBerrySoft
import com.example.ui.theme.ToyBrown
import com.example.ui.theme.ToyBrownDeep
import com.example.ui.theme.ToyBrownSoft
import com.example.ui.theme.ToyCedar
import com.example.ui.theme.ToyCedarDeep
import com.example.ui.theme.ToyCedarSoft
import com.example.ui.theme.ToyCobalt
import com.example.ui.theme.ToyCobaltDeep
import com.example.ui.theme.ToyCobaltSoft
import com.example.ui.theme.ToyCoral
import com.example.ui.theme.ToyCoralDeep
import com.example.ui.theme.ToyCoralSoft
import com.example.ui.theme.ToyCrimson
import com.example.ui.theme.ToyCrimsonDeep
import com.example.ui.theme.ToyCrimsonSoft
import com.example.ui.theme.ToyEmerald
import com.example.ui.theme.ToyEmeraldDeep
import com.example.ui.theme.ToyEmeraldSoft
import com.example.ui.theme.ToyHoney
import com.example.ui.theme.ToyHoneyDeep
import com.example.ui.theme.ToyHoneySoft
import com.example.ui.theme.ToyIndigo
import com.example.ui.theme.ToyIndigoDeep
import com.example.ui.theme.ToyIndigoSoft
import com.example.ui.theme.ToyLilypad
import com.example.ui.theme.ToyLilypadDeep
import com.example.ui.theme.ToyLilypadSoft
import com.example.ui.theme.ToyLime
import com.example.ui.theme.ToyLimeDeep
import com.example.ui.theme.ToyLimeSoft
import com.example.ui.theme.ToyMagenta
import com.example.ui.theme.ToyMagentaDeep
import com.example.ui.theme.ToyMagentaSoft
import com.example.ui.theme.ToyMarigold
import com.example.ui.theme.ToyMarigoldDeep
import com.example.ui.theme.ToyMarigoldSoft
import com.example.ui.theme.ToyMeadow
import com.example.ui.theme.ToyMeadowDeep
import com.example.ui.theme.ToyMeadowSoft
import com.example.ui.theme.ToyOlive
import com.example.ui.theme.ToyOliveDeep
import com.example.ui.theme.ToyOliveSoft
import com.example.ui.theme.ToyOrange
import com.example.ui.theme.ToyOrangeDeep
import com.example.ui.theme.ToyOrangeSoft
import com.example.ui.theme.ToyPink
import com.example.ui.theme.ToyPinkDeep
import com.example.ui.theme.ToyPinkSoft
import com.example.ui.theme.ToyPlum
import com.example.ui.theme.ToyPlumDeep
import com.example.ui.theme.ToyPlumSoft
import com.example.ui.theme.ToyRaspberry
import com.example.ui.theme.ToyRaspberryDeep
import com.example.ui.theme.ToyRaspberrySoft
import com.example.ui.theme.ToySky
import com.example.ui.theme.ToySkyDeep
import com.example.ui.theme.ToySkySoft
import com.example.ui.theme.ToySlate
import com.example.ui.theme.ToySlateDeep
import com.example.ui.theme.ToySlateSoft
import com.example.ui.theme.ToySun
import com.example.ui.theme.ToySunDeep
import com.example.ui.theme.ToySunSoft
import com.example.ui.theme.ToyTangerine
import com.example.ui.theme.ToyTangerineDeep
import com.example.ui.theme.ToyTangerineSoft
import com.example.ui.theme.ToyTeal
import com.example.ui.theme.ToyTealDeep
import com.example.ui.theme.ToyTealSoft
import com.example.ui.theme.ToyTwilight
import com.example.ui.theme.ToyTwilightDeep
import com.example.ui.theme.ToyTwilightSoft
import com.example.ui.theme.ToyViolet
import com.example.ui.theme.ToyVioletDeep
import com.example.ui.theme.ToyVioletSoft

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
            category = GameletCategory.ART,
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
            category = GameletCategory.LEARN,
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
            category = GameletCategory.LEARN,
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
            category = GameletCategory.LEARN,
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
        GameletDefinition(
            id = "xylophone",
            category = GameletCategory.MUSIC_SENSORY,
            titleRes = R.string.gamelet_xylophone_title,
            subtitleRes = R.string.gamelet_xylophone_subtitle,
            primaryColor = ToyTeal,
            shadowColor = ToyTealDeep,
            softBgColor = ToyTealSoft,
            badgeContent = { mod -> XylophoneBadgeIllustration(mod) },
            content = { audio -> XylophoneGameletScreen(audio = audio) },
        ),
        GameletDefinition(
            id = "peekaboo",
            category = GameletCategory.PLAY_SURPRISE,
            titleRes = R.string.gamelet_peekaboo_title,
            subtitleRes = R.string.gamelet_peekaboo_subtitle,
            primaryColor = ToyOrange,
            shadowColor = ToyOrangeDeep,
            softBgColor = ToyOrangeSoft,
            badgeContent = { mod -> PeekabooBadgeIllustration(mod) },
            content = { audio -> PeekabooGameletScreen(audio = audio) },
        ),
        GameletDefinition(
            id = "bubbles",
            category = GameletCategory.MUSIC_SENSORY,
            titleRes = R.string.gamelet_bubbles_title,
            subtitleRes = R.string.gamelet_bubbles_subtitle,
            primaryColor = ToyPink,
            shadowColor = ToyPinkDeep,
            softBgColor = ToyPinkSoft,
            badgeContent = { mod -> BubblePopBadgeIllustration(mod) },
            content = { audio -> BubblePopGameletScreen(audio = audio) },
        ),
        GameletDefinition(
            id = "blocks",
            category = GameletCategory.PLAY_SURPRISE,
            titleRes = R.string.gamelet_blocks_title,
            subtitleRes = R.string.gamelet_blocks_subtitle,
            primaryColor = ToyBrown,
            shadowColor = ToyBrownDeep,
            softBgColor = ToyBrownSoft,
            badgeContent = { mod -> BlockTowerBadgeIllustration(mod) },
            content = { audio -> BlockTowerGameletScreen(audio = audio) },
        ),
        GameletDefinition(
            id = "countingjar",
            category = GameletCategory.LEARN,
            titleRes = R.string.gamelet_countingjar_title,
            subtitleRes = R.string.gamelet_countingjar_subtitle,
            primaryColor = ToySun,
            shadowColor = ToySunDeep,
            softBgColor = ToySunSoft,
            contentColor = InkNavy,
            badgeContent = { mod -> CountingJarBadgeIllustration(mod) },
            content = { audio -> CountingJarGameletScreen(audio = audio) },
        ),
        GameletDefinition(
            id = "popup",
            category = GameletCategory.PLAY_SURPRISE,
            titleRes = R.string.gamelet_popup_title,
            subtitleRes = R.string.gamelet_popup_subtitle,
            primaryColor = ToyIndigo,
            shadowColor = ToyIndigoDeep,
            softBgColor = ToyIndigoSoft,
            badgeContent = { mod -> PopupToyBadgeIllustration(mod) },
            content = { audio -> PopupToyGameletScreen(audio = audio) },
        ),
        GameletDefinition(
            id = "garden",
            category = GameletCategory.LEARN,
            titleRes = R.string.gamelet_garden_title,
            subtitleRes = R.string.gamelet_garden_subtitle,
            primaryColor = ToyLime,
            shadowColor = ToyLimeDeep,
            softBgColor = ToyLimeSoft,
            contentColor = InkNavy,
            badgeContent = { mod -> GardenBadgeIllustration(mod) },
            content = { audio -> GardenGameletScreen(audio = audio) },
        ),
        GameletDefinition(
            id = "stickers",
            category = GameletCategory.ART,
            titleRes = R.string.gamelet_stickers_title,
            subtitleRes = R.string.gamelet_stickers_subtitle,
            primaryColor = ToyRaspberry,
            shadowColor = ToyRaspberryDeep,
            softBgColor = ToyRaspberrySoft,
            badgeContent = { mod -> StickerBadgeIllustration(mod) },
            content = { audio -> StickerSceneGameletScreen(audio = audio) },
        ),
        GameletDefinition(
            id = "minitown",
            category = GameletCategory.PLAY_SURPRISE,
            titleRes = R.string.gamelet_minitown_title,
            subtitleRes = R.string.gamelet_minitown_subtitle,
            primaryColor = ToyCobalt,
            shadowColor = ToyCobaltDeep,
            softBgColor = ToyCobaltSoft,
            badgeContent = { mod -> MiniTownBadgeIllustration(mod) },
            content = { audio -> MiniTownGameletScreen(audio = audio) },
        ),
        GameletDefinition(
            id = "paintbycolor",
            category = GameletCategory.ART,
            titleRes = R.string.gamelet_paintbycolor_title,
            subtitleRes = R.string.gamelet_paintbycolor_subtitle,
            primaryColor = ToyViolet,
            shadowColor = ToyVioletDeep,
            softBgColor = ToyVioletSoft,
            badgeContent = { mod -> PaintByColorBadgeIllustration(mod) },
            content = { audio -> PaintByColorGameletScreen(audio = audio) },
        ),
        GameletDefinition(
            id = "wash",
            category = GameletCategory.ART,
            titleRes = R.string.gamelet_wash_title,
            subtitleRes = R.string.gamelet_wash_subtitle,
            primaryColor = ToyAqua,
            shadowColor = ToyAquaDeep,
            softBgColor = ToyAquaSoft,
            badgeContent = { mod -> WashBadgeIllustration(mod) },
            content = { audio -> WashAndShineGameletScreen(audio = audio) },
        ),
        GameletDefinition(
            id = "sillyface",
            category = GameletCategory.ART,
            titleRes = R.string.gamelet_sillyface_title,
            subtitleRes = R.string.gamelet_sillyface_subtitle,
            primaryColor = ToyTangerine,
            shadowColor = ToyTangerineDeep,
            softBgColor = ToyTangerineSoft,
            badgeContent = { mod -> SillyFaceBadgeIllustration(mod) },
            content = { audio -> SillyFaceGameletScreen(audio = audio) },
        ),
        GameletDefinition(
            id = "feedfriend",
            category = GameletCategory.PLAY_SURPRISE,
            titleRes = R.string.gamelet_feedfriend_title,
            subtitleRes = R.string.gamelet_feedfriend_subtitle,
            primaryColor = ToyEmerald,
            shadowColor = ToyEmeraldDeep,
            softBgColor = ToyEmeraldSoft,
            badgeContent = { mod -> FeedFriendBadgeIllustration(mod) },
            content = { audio -> FeedFriendGameletScreen(audio = audio) },
        ),
        GameletDefinition(
            id = "drums",
            category = GameletCategory.MUSIC_SENSORY,
            titleRes = R.string.gamelet_drums_title,
            subtitleRes = R.string.gamelet_drums_subtitle,
            primaryColor = ToyCrimson,
            shadowColor = ToyCrimsonDeep,
            softBgColor = ToyCrimsonSoft,
            badgeContent = { mod -> DrumBandBadgeIllustration(mod) },
            content = { audio -> DrumBandGameletScreen(audio = audio) },
        ),
        GameletDefinition(
            id = "busyboard",
            category = GameletCategory.MUSIC_SENSORY,
            titleRes = R.string.gamelet_busyboard_title,
            subtitleRes = R.string.gamelet_busyboard_subtitle,
            primaryColor = ToyHoney,
            shadowColor = ToyHoneyDeep,
            softBgColor = ToyHoneySoft,
            contentColor = InkNavy,
            badgeContent = { mod -> BusyBoardBadgeIllustration(mod) },
            content = { audio -> BusyBoardGameletScreen(audio = audio) },
        ),
        GameletDefinition(
            id = "fireflies",
            category = GameletCategory.MUSIC_SENSORY,
            titleRes = R.string.gamelet_fireflies_title,
            subtitleRes = R.string.gamelet_fireflies_subtitle,
            primaryColor = ToyTwilight,
            shadowColor = ToyTwilightDeep,
            softBgColor = ToyTwilightSoft,
            badgeContent = { mod -> FireflyLanternBadgeIllustration(mod) },
            content = { audio -> FireflyLanternGameletScreen(audio = audio) },
        ),
        GameletDefinition(
            id = "lilypadhop",
            category = GameletCategory.MUSIC_SENSORY,
            titleRes = R.string.gamelet_lilypadhop_title,
            subtitleRes = R.string.gamelet_lilypadhop_subtitle,
            primaryColor = ToyLilypad,
            shadowColor = ToyLilypadDeep,
            softBgColor = ToyLilypadSoft,
            badgeContent = { mod -> LilypadHopBadgeIllustration(mod) },
            content = { audio -> LilypadHopGameletScreen(audio = audio) },
        ),
        GameletDefinition(
            id = "shapetrain",
            category = GameletCategory.LEARN,
            titleRes = R.string.gamelet_shapetrain_title,
            subtitleRes = R.string.gamelet_shapetrain_subtitle,
            primaryColor = ToyMarigold,
            shadowColor = ToyMarigoldDeep,
            softBgColor = ToyMarigoldSoft,
            contentColor = InkNavy,
            badgeContent = { mod -> ShapeTrainBadgeIllustration(mod) },
            content = { audio -> ShapeSorterTrainGameletScreen(audio = audio) },
        ),
        GameletDefinition(
            id = "pegboard",
            category = GameletCategory.ART,
            titleRes = R.string.gamelet_pegboard_title,
            subtitleRes = R.string.gamelet_pegboard_subtitle,
            primaryColor = ToyPlum,
            shadowColor = ToyPlumDeep,
            softBgColor = ToyPlumSoft,
            badgeContent = { mod -> PegboardBadgeIllustration(mod) },
            content = { audio -> RainbowPegboardGameletScreen(audio = audio) },
        ),
        GameletDefinition(
            id = "marblerun",
            category = GameletCategory.PLAY_SURPRISE,
            titleRes = R.string.gamelet_marblerun_title,
            subtitleRes = R.string.gamelet_marblerun_subtitle,
            primaryColor = ToyCedar,
            shadowColor = ToyCedarDeep,
            softBgColor = ToyCedarSoft,
            badgeContent = { mod -> MarbleRunBadgeIllustration(mod) },
            content = { audio -> WoodenMarbleRunGameletScreen(audio = audio) },
        ),
        GameletDefinition(
            id = "abcsoundboard",
            category = GameletCategory.LEARN,
            titleRes = R.string.gamelet_abcsoundboard_title,
            subtitleRes = R.string.gamelet_abcsoundboard_subtitle,
            primaryColor = ToyOlive,
            shadowColor = ToyOliveDeep,
            softBgColor = ToyOliveSoft,
            badgeContent = { mod -> AbcSoundboardBadgeIllustration(mod) },
            content = { audio -> AbcSoundboardGameletScreen(audio = audio) },
        ),
        GameletDefinition(
            id = "lettertrace",
            category = GameletCategory.ART,
            titleRes = R.string.gamelet_lettertrace_title,
            subtitleRes = R.string.gamelet_lettertrace_subtitle,
            primaryColor = ToyMagenta,
            shadowColor = ToyMagentaDeep,
            softBgColor = ToyMagentaSoft,
            badgeContent = { mod -> LetterTraceBadgeIllustration(mod) },
            content = { audio -> LetterTraceGameletScreen(audio = audio) },
        ),
        GameletDefinition(
            id = "abcsoup",
            category = GameletCategory.PLAY_SURPRISE,
            titleRes = R.string.gamelet_abcsoup_title,
            subtitleRes = R.string.gamelet_abcsoup_subtitle,
            primaryColor = ToySlate,
            shadowColor = ToySlateDeep,
            softBgColor = ToySlateSoft,
            badgeContent = { mod -> AbcSoupBadgeIllustration(mod) },
            content = { audio -> AbcSoupGameletScreen(audio = audio) },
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
