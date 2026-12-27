package com.example.gamelets.pegboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.SoundEffect
import com.example.gamelets.GameletAudioCallbacks
import com.example.ui.components.ToyPillButton
import com.example.ui.theme.InkNavy
import com.example.ui.theme.PaperWhite
import com.example.ui.theme.ToyBerry
import com.example.ui.theme.ToyBrown
import com.example.ui.theme.ToyBrownDeep
import com.example.ui.theme.ToyCoral
import com.example.ui.theme.ToyCoralDeep
import com.example.ui.theme.ToyMeadow
import com.example.ui.theme.ToyOrange
import com.example.ui.theme.ToyPink
import com.example.ui.theme.ToyPlum
import com.example.ui.theme.ToyPlumDeep
import com.example.ui.theme.ToyPlumSoft
import com.example.ui.theme.ToySky
import com.example.ui.theme.ToySkyDeep
import com.example.ui.theme.ToySun
import com.example.ui.theme.ToyTeal
import com.example.ui.theme.WarmSandSurface

private fun pegColorValue(color: PegColor): Color = when (color) {
    PegColor.RED -> ToyCoral
    PegColor.ORANGE -> ToyOrange
    PegColor.YELLOW -> ToySun
    PegColor.GREEN -> ToyMeadow
    PegColor.BLUE -> ToySky
    PegColor.PURPLE -> ToyBerry
    PegColor.PINK -> ToyPink
    PegColor.TEAL -> ToyTeal
}

private fun pegColorLabelRes(color: PegColor): Int = when (color) {
    PegColor.RED -> R.string.color_red
    PegColor.ORANGE -> R.string.color_orange
    PegColor.YELLOW -> R.string.color_yellow
    PegColor.GREEN -> R.string.color_green
    PegColor.BLUE -> R.string.color_blue
    PegColor.PURPLE -> R.string.color_purple
    PegColor.PINK -> R.string.color_pink
    PegColor.TEAL -> R.string.color_teal
}

private fun patternLabelRes(pattern: PegPattern): Int = when (pattern) {
    PegPattern.BLANK -> R.string.pegboard_pattern_blank
    PegPattern.HEART -> R.string.pegboard_pattern_heart
    PegPattern.SUN -> R.string.pegboard_pattern_sun
    PegPattern.BOAT -> R.string.pegboard_pattern_boat
    PegPattern.FLOWER -> R.string.pegboard_pattern_flower
}

/**
 * Calm Montessori wooden pegboard inspired by Sticker Scene.
 * Bare color names are spoken strictly on palette color pick only;
 * placing pegs, popping pegs out, undo, clear, and switching pattern cards
 * are SFX / musical note only (zero chatter).
 */
@Composable
fun RainbowPegboardGameletScreen(
    audio: GameletAudioCallbacks,
    modifier: Modifier = Modifier,
) {
    val resources = LocalResources.current
    val haptics = LocalHapticFeedback.current
    var state by remember { mutableStateOf(createInitialPegboardState()) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .background(Brush.verticalGradient(colors = listOf(ToyPlumSoft, WarmSandSurface)))
            .padding(start = 24.dp, end = 24.dp, top = 48.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Top bar: pattern cards + Undo / Clear (SFX-only)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PegPattern.entries.forEach { pattern ->
                    val isActive = state.activePattern == pattern
                    ToyPillButton(
                        text = stringResource(patternLabelRes(pattern)),
                        onClick = {
                            state = selectPegPattern(state, pattern)
                            audio.playNote(pattern.ordinal)
                        },
                        backgroundColor = if (isActive) ToyPlum else PaperWhite,
                        shadowColor = if (isActive) ToyPlumDeep else Color(0xFFD9C9AB),
                        contentColor = if (isActive) PaperWhite else InkNavy,
                        testTag = "pegboard_pattern_${pattern.id}",
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ToyPillButton(
                    text = stringResource(R.string.pegboard_undo),
                    onClick = {
                        if (state.canUndo) {
                            state = undoPegboard(state)
                            audio.playEffect(SoundEffect.UNDO)
                        }
                    },
                    backgroundColor = ToySky,
                    shadowColor = ToySkyDeep,
                    testTag = "pegboard_undo",
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
                )
                ToyPillButton(
                    text = stringResource(R.string.pegboard_clear),
                    onClick = {
                        if (state.filledCount > 0) {
                            state = clearPegboard(state)
                            audio.playEffect(SoundEffect.CLEAR_PAGE)
                        }
                    },
                    backgroundColor = ToyCoral,
                    shadowColor = ToyCoralDeep,
                    testTag = "pegboard_clear",
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
                )
            }
        }

        // Main wooden pegboard grid
        Surface(
            shape = RoundedCornerShape(30.dp),
            color = Color(0xFFE6C89F),
            border = BorderStroke(5.dp, ToyBrownDeep),
            shadowElevation = 4.dp,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .testTag("pegboard_grid"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.SpaceEvenly,
            ) {
                for (row in 0 until PEGBOARD_ROWS) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        for (col in 0 until PEGBOARD_COLS) {
                            val placedColor = state.cellAt(row, col)
                            val guideColor = patternGuideColor(state.activePattern, row, col)
                            val cellDesc = if (placedColor != null) {
                                stringResource(
                                    R.string.pegboard_cell_filled_description,
                                    row + 1,
                                    col + 1,
                                    stringResource(pegColorLabelRes(placedColor)),
                                )
                            } else {
                                stringResource(R.string.pegboard_cell_empty_description, row + 1, col + 1)
                            }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .padding(4.dp)
                                    .testTag("pegboard_cell_${row}_$col")
                                    .semantics {
                                        contentDescription = cellDesc
                                        role = Role.Button
                                    }
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        role = Role.Button,
                                        onClick = {
                                            val res = tapPegCell(state, row, col)
                                            state = res.nextState
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            if (res.placed) {
                                                audio.playEffect(SoundEffect.BLOCK_DROP)
                                                audio.playNote(state.activeColor.noteIndex)
                                            } else {
                                                audio.playEffect(SoundEffect.POP)
                                            }
                                        },
                                    ),
                            ) {
                                PegHoleArtwork(
                                    placedColor = placedColor?.let(::pegColorValue),
                                    guideColor = guideColor?.let(::pegColorValue),
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Bottom color peg tray — bare TTS spoken ONLY here on palette pick
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = PaperWhite,
            border = BorderStroke(3.dp, InkNavy),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PegColor.entries.forEach { color ->
                    val isSelected = state.activeColor == color
                    val colorName = stringResource(pegColorLabelRes(color))
                    val desc = stringResource(R.string.pegboard_color_description, colorName)
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(58.dp)
                            .clip(CircleShape)
                            .background(if (isSelected) InkNavy else Color.Transparent)
                            .padding(if (isSelected) 4.dp else 0.dp)
                            .testTag("pegboard_color_${color.id}")
                            .semantics {
                                contentDescription = desc
                                role = Role.RadioButton
                                selected = isSelected
                            }
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.RadioButton,
                                onClick = {
                                    state = selectPegColor(state, color)
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    audio.speakItem(resources.getString(pegColorLabelRes(color)), color.noteIndex)
                                },
                            ),
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val r = size.minDimension * 0.44f
                            drawCircle(pegColorValue(color), r, center)
                            drawCircle(
                                PaperWhite.copy(alpha = 0.55f),
                                r * 0.28f,
                                center + Offset(-r * 0.26f, -r * 0.26f),
                            )
                            drawCircle(InkNavy, r, center, style = Stroke(width = 4f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PegHoleArtwork(
    placedColor: Color?,
    guideColor: Color?,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val r = size.minDimension * 0.42f
        if (placedColor != null) {
            // Raised mushroom peg shadow + glossy dome
            drawCircle(InkNavy.copy(alpha = 0.28f), r, center + Offset(0f, r * 0.14f))
            drawCircle(placedColor, r, center)
            drawCircle(
                PaperWhite.copy(alpha = 0.50f),
                r * 0.28f,
                center + Offset(-r * 0.26f, -r * 0.26f),
            )
            drawCircle(InkNavy, r, center, style = Stroke(width = 4f))
        } else {
            // Recessed wooden socket
            drawCircle(ToyBrown.copy(alpha = 0.46f), r * 0.56f, center)
            drawCircle(InkNavy.copy(alpha = 0.38f), r * 0.56f, center, style = Stroke(width = 3f))
            // Optional gentle suggested color ring (every color works anywhere)
            if (guideColor != null) {
                drawCircle(
                    color = guideColor.copy(alpha = 0.72f),
                    radius = r * 0.80f,
                    center = center,
                    style = Stroke(width = 6f),
                )
            }
        }
    }
}

/**
 * Hub emblem showing a warm wooden pegboard square with bright mushroom pegs.
 */
@Composable
fun PegboardBadgeIllustration(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val u = size.minDimension * 0.42f
        val outline = Stroke(width = (u * 0.10f).coerceAtLeast(3f))
        drawRoundRect(
            color = Color(0xFFE6C89F),
            topLeft = Offset(cx - u * 0.86f, cy - u * 0.78f),
            size = Size(u * 1.72f, u * 1.56f),
            cornerRadius = CornerRadius(u * 0.24f, u * 0.24f),
        )
        drawRoundRect(
            color = InkNavy,
            topLeft = Offset(cx - u * 0.86f, cy - u * 0.78f),
            size = Size(u * 1.72f, u * 1.56f),
            cornerRadius = CornerRadius(u * 0.24f, u * 0.24f),
            style = outline,
        )
        val pegColors = listOf(
            ToyCoral, ToyOrange, ToySun,
            ToyMeadow, ToySky, ToyBerry,
        )
        val xs = listOf(-0.48f, 0f, 0.48f)
        val ys = listOf(-0.32f, 0.32f)
        var idx = 0
        for (y in ys) {
            for (x in xs) {
                val c = Offset(cx + u * x, cy + u * y)
                drawCircle(pegColors[idx++], u * 0.20f, c)
                drawCircle(InkNavy, u * 0.20f, c, style = Stroke(width = 3f))
            }
        }
    }
}
