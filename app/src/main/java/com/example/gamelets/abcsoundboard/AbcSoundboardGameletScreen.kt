package com.example.gamelets.abcsoundboard

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.gamelets.GameletAudioCallbacks
import com.example.ui.components.SparkleBurstOverlay
import com.example.ui.components.ToyBlockCard
import com.example.ui.theme.InkNavy
import com.example.ui.theme.PaperWhite
import com.example.ui.theme.ToyOlive
import com.example.ui.theme.ToyOliveDeep
import com.example.ui.theme.ToyOliveSoft
import com.example.ui.theme.WarmSandSurface

private fun letterPair(letter: Char) = buildAnnotatedString {
    append(letter)
    withStyle(SpanStyle(fontSize = 0.75.em)) {
        append(letter.lowercaseChar())
    }
}

/**
 * Alphabetical A–Z soundboard. Each tap speaks the bare "letter. word." pair and
 * then plays that letter's own sound; the banner enlarges the last pick.
 */
@Composable
fun AbcSoundboardGameletScreen(
    audio: GameletAudioCallbacks,
    modifier: Modifier = Modifier,
) {
    val resources = LocalResources.current
    var state by remember { mutableStateOf(AbcSoundboardState()) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .testTag("abcsoundboard_playfield")
            .background(Brush.verticalGradient(colors = listOf(ToyOliveSoft, WarmSandSurface)))
            .padding(start = 16.dp, end = 16.dp, top = 36.dp, bottom = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        SpotlightBanner(state)

        BoxWithConstraints(modifier = Modifier.fillMaxWidth().weight(1f)) {
            val gap = 8.dp
            val tileWidth = (maxWidth - gap * 8) / 9
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(gap),
            ) {
                AbcRows.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(gap, Alignment.CenterHorizontally),
                    ) {
                        row.forEach { entry ->
                            val word = stringResource(entry.wordRes)
                            ToyBlockCard(
                                backgroundColor = PaperWhite,
                                shadowColor = ToyOliveDeep,
                                borderColor = ToyOlive,
                                cornerRadius = 20.dp,
                                depth = 6.dp,
                                testTag = "abcsoundboard_key_${entry.letter.lowercaseChar()}",
                                contentDescription = stringResource(
                                    R.string.abcsoundboard_key_description,
                                    entry.letter.toString(),
                                    word,
                                ),
                                bounceTrigger = if (state.selected == entry.letter) state.tapCount else 0,
                                onClick = {
                                    state = tapAbcLetter(state, entry.letter)
                                    audio.speakItemWithSound(
                                        "${entry.letter}. ${resources.getString(entry.wordRes)}.",
                                        entry.sound,
                                    )
                                },
                                modifier = Modifier.width(tileWidth).fillMaxHeight(),
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize().padding(6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Text(
                                        text = letterPair(entry.letter),
                                        style = MaterialTheme.typography.headlineLarge,
                                        fontSize = 34.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = InkNavy,
                                    )
                                    AbcArtwork(entry.letter, Modifier.fillMaxWidth().weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SpotlightBanner(state: AbcSoundboardState) {
    val entry = AbcCatalog.firstOrNull { it.letter == state.selected }
    val pop = remember { Animatable(1f) }
    LaunchedEffect(state.tapCount) {
        if (state.tapCount > 0) {
            pop.snapTo(1.18f)
            pop.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
        }
    }
    Surface(
        shape = RoundedCornerShape(26.dp),
        color = PaperWhite,
        border = BorderStroke(3.dp, InkNavy),
        modifier = Modifier
            .width(420.dp)
            .height(104.dp)
            .testTag("abcsoundboard_preview"),
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (entry == null) {
                Text(
                    text = stringResource(R.string.abcsoundboard_banner_idle),
                    fontSize = 48.sp,
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                    color = ToyOlive,
                )
            } else {
                Row(
                    modifier = Modifier.scale(pop.value).padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = letterPair(entry.letter),
                        style = MaterialTheme.typography.headlineLarge,
                        fontSize = 56.sp,
                        fontWeight = FontWeight.Bold,
                        color = ToyOlive,
                    )
                    AbcArtwork(entry.letter, Modifier.size(84.dp))
                    Text(
                        text = stringResource(entry.wordRes),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = InkNavy,
                        maxLines = 1,
                    )
                }
            }
            SparkleBurstOverlay(trigger = state.tapCount)
        }
    }
}
