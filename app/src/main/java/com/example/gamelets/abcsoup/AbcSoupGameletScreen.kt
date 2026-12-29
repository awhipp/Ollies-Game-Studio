package com.example.gamelets.abcsoup

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import com.example.R
import com.example.audio.SoundEffect
import com.example.gamelets.GameletAudioCallbacks
import com.example.gamelets.LaunchFrameTicker
import com.example.ui.components.SparkleBurstOverlay
import com.example.ui.components.ToyPillButton
import com.example.ui.theme.InkNavy
import com.example.ui.theme.PaperWhite
import com.example.ui.theme.ToyCoral
import com.example.ui.theme.ToyCoralDeep
import com.example.ui.theme.ToySlate
import com.example.ui.theme.ToySlateSoft
import com.example.ui.theme.WarmSandSurface
import kotlin.math.PI
import kotlin.math.sin

private const val SPLASH_COOLDOWN_SEC = 0.35f

/**
 * Stir a pot of floating letters and scoop all 26 onto the A–Z strip.
 * Speech is the bare letter name; stirring and buttons are SFX-only.
 */
@Composable
fun AbcSoupGameletScreen(
    audio: GameletAudioCallbacks,
    modifier: Modifier = Modifier,
) {
    var state by remember { mutableStateOf(createAbcSoupState()) }
    var lastSplashSec by remember { mutableFloatStateOf(-1f) }
    var sparkle by remember { mutableIntStateOf(0) }

    LaunchFrameTicker { dtSec -> state = stepAbcSoup(state, dtSec) }

    fun scoop(letter: Char) {
        val result = scoopAbcSoup(state, letter)
        if (!result.scooped) return
        state = result.state
        audio.playEffect(SoundEffect.POP)
        audio.speakItem(letter.toString(), letter - 'A')
        if (result.state.complete) {
            sparkle++
            audio.playEffect(SoundEffect.SPARKLE)
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .background(Brush.verticalGradient(colors = listOf(ToySlateSoft, WarmSandSurface))),
    ) {
        // Explicit geometry, so a scooped letter can fly from the pot to its slot.
        val gap = 6.dp
        val slot = min((maxWidth - 32.dp - gap * 12) / 13, 62.dp)
        val stripLeft = (maxWidth - slot * 13 - gap * 12) / 2
        val stripTop = 52.dp
        fun slotX(index: Int) = stripLeft + (slot + gap) * (index % 13)
        fun slotY(index: Int) = stripTop + (slot + gap) * (index / 13)

        val potTop = stripTop + slot * 2 + gap + 18.dp
        val potSpace = maxHeight - potTop - 30.dp
        val unit = min((maxWidth - 48.dp) / (SOUP_POT_HALF_WIDTH * 2f), potSpace / (SOUP_POT_HALF_HEIGHT * 2f))
        val potWidth = unit * (SOUP_POT_HALF_WIDTH * 2f)
        val potHeight = unit * (SOUP_POT_HALF_HEIGHT * 2f)
        val potLeft = (maxWidth - potWidth) / 2
        val potY = potTop + (potSpace - potHeight) / 2
        val tileSize = unit * (SOUP_TILE_RADIUS * 2f)

        ('A'..'Z').forEachIndexed { index, letter ->
            StripSlot(
                letter = letter,
                // The slot fills once the flying letter lands.
                found = letter in state.discovered && state.scoops.none { it.letter == letter },
                size = slot,
                onSpeak = { audio.speakItem(letter.toString(), index) },
                modifier = Modifier.offset(slotX(index), slotY(index)),
            )
        }

        val latestUnit by rememberUpdatedState(unit)
        val potDescription = stringResource(R.string.abcsoup_pot_description)
        Box(
            modifier = Modifier
                .offset(potLeft, potY)
                .size(potWidth, potHeight)
                .testTag("abcsoup_pot")
                .semantics { contentDescription = potDescription }
                // Dragging past touch slop consumes the gesture, so a stir never scoops.
                .pointerInput(Unit) {
                    detectDragGestures { change, drag ->
                        change.consume()
                        val px = latestUnit.toPx()
                        state = stirAbcSoup(
                            state,
                            x = (change.position.x - size.width / 2f) / px,
                            y = (change.position.y - size.height / 2f) / px,
                            dx = drag.x / px,
                            dy = drag.y / px,
                        )
                        if (state.elapsedSec - lastSplashSec > SPLASH_COOLDOWN_SEC) {
                            lastSplashSec = state.elapsedSec
                            audio.playEffect(SoundEffect.WATER_SPRINKLE)
                        }
                    }
                },
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val px = size.width / (SOUP_POT_HALF_WIDTH * 2f)
                drawSoupPot(state.elapsedSec)
                state.ripples.forEach { drawSoupRipple(center + Offset(it.x, it.y) * px, px * 0.3f, it.progress) }
                if (state.ladleSec > 0f) drawLadle(center + Offset(state.ladleX, state.ladleY) * px, px * 0.2f)
            }

            state.tiles.forEach { tile ->
                key(tile.letter) {
                    LetterTile(
                        letter = tile.letter,
                        size = tileSize,
                        modifier = Modifier
                            .offset(
                                potWidth / 2 + unit * tile.x - tileSize / 2,
                                potHeight / 2 + unit * tile.y - tileSize / 2,
                            )
                            .testTag("abcsoup_tile_${tile.letter.lowercaseChar()}")
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Button,
                            ) { scoop(tile.letter) },
                    )
                }
            }
        }

        val countDescription = stringResource(R.string.abcsoup_count_description, state.discovered.size)
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = PaperWhite,
            border = BorderStroke(3.dp, InkNavy),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(12.dp)
                .testTag("abcsoup_count_badge")
                .semantics { contentDescription = countDescription },
        ) {
            Text(
                text = "${state.discovered.size}/26",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = InkNavy,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
            )
        }

        // Ladle arc: straight line to the slot with a lift in the middle.
        state.scoops.forEach { flight ->
            val index = flight.letter - 'A'
            val t = flight.progress
            val startX = potLeft + potWidth / 2 + unit * flight.fromX - tileSize / 2
            val startY = potY + potHeight / 2 + unit * flight.fromY - tileSize / 2
            val endX = slotX(index) + (slot - tileSize) / 2
            val endY = slotY(index) + (slot - tileSize) / 2
            val lift = sin(t * PI.toFloat())
            LetterTile(
                letter = flight.letter,
                size = tileSize,
                modifier = Modifier
                    .offset(startX + (endX - startX) * t, startY + (endY - startY) * t - 90.dp * lift)
                    .scale(1f + 0.6f * lift),
            )
        }

        if (sparkle > 0 && state.complete) {
            Box(
                modifier = Modifier
                    .offset(stripLeft, stripTop - 40.dp)
                    .size(slot * 13 + gap * 12, slot * 2 + 90.dp),
            ) {
                SparkleBurstOverlay(trigger = sparkle)
            }
            ToyPillButton(
                text = stringResource(R.string.abcsoup_stir_again),
                onClick = {
                    state = resetAbcSoup(state)
                    lastSplashSec = -1f
                    audio.playEffect(SoundEffect.CLEAR_PAGE)
                },
                backgroundColor = ToyCoral,
                shadowColor = ToyCoralDeep,
                testTag = "abcsoup_reset",
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 56.dp, vertical = 28.dp),
                modifier = Modifier.offset(y = potTop / 2).align(Alignment.Center),
            )
        }
    }
}

@Composable
private fun LetterTile(letter: Char, size: Dp, modifier: Modifier = Modifier) {
    Box(contentAlignment = Alignment.Center, modifier = modifier.size(size)) {
        Canvas(modifier = Modifier.fillMaxSize()) { drawLetterTile(letter - 'A') }
        Text(
            text = "$letter${letter.lowercaseChar()}",
            style = MaterialTheme.typography.headlineMedium,
            fontSize = with(LocalDensity.current) { (size * 0.42f).toSp() },
            fontWeight = FontWeight.ExtraBold,
            color = InkNavy,
        )
    }
}

@Composable
private fun StripSlot(
    letter: Char,
    found: Boolean,
    size: Dp,
    onSpeak: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var taps by remember { mutableIntStateOf(0) }
    val bounce = remember { Animatable(1f) }
    LaunchedEffect(taps) {
        if (taps > 0) {
            bounce.snapTo(1.25f)
            bounce.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
        }
    }
    Surface(
        shape = CircleShape,
        color = if (found) ToySlate else PaperWhite.copy(alpha = 0.7f),
        border = BorderStroke(2.5.dp, if (found) InkNavy else ToySlate),
        modifier = modifier
            .size(size)
            .scale(bounce.value)
            .testTag("abcsoup_strip_${letter.lowercaseChar()}")
            .clip(CircleShape)
            .clickable(enabled = found, role = Role.Button) {
                taps++
                onSpeak()
            },
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = letter.toString(),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = if (found) PaperWhite else ToySlate.copy(alpha = 0.45f),
            )
        }
    }
}
