package com.example.gamelets.peekaboo

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.SoundEffect
import com.example.gamelets.GameletAudioCallbacks
import com.example.gamelets.LearningCardItem
import com.example.gamelets.learn.AllAnimalIds
import com.example.gamelets.learn.AnimalCards
import com.example.gamelets.learn.AnimalIllustration
import com.example.ui.components.SparkleBurstOverlay
import com.example.ui.components.ToyBlockCard
import com.example.ui.components.ToyPillButton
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
import com.example.ui.theme.ToySky
import com.example.ui.theme.ToySkyDeep
import com.example.ui.theme.ToySkySoft
import com.example.ui.theme.ToySun
import com.example.ui.theme.ToySunDeep
import com.example.ui.theme.ToySunSoft

private data class SpotThemeColors(
    val border: Color,
    val shadow: Color,
    val tint: Color,
)

private fun spotColors(style: HidingSpotStyle): SpotThemeColors = when (style) {
    HidingSpotStyle.BARN -> SpotThemeColors(ToyCoral, ToyCoralDeep, ToyCoralSoft)
    HidingSpotStyle.BUSH -> SpotThemeColors(ToyMeadow, ToyMeadowDeep, ToyMeadowSoft)
    HidingSpotStyle.CLOUD -> SpotThemeColors(ToySky, ToySkyDeep, ToySkySoft)
    HidingSpotStyle.GIFT -> SpotThemeColors(ToySun, ToySunDeep, ToySunSoft)
    HidingSpotStyle.COTTAGE -> SpotThemeColors(ToyBerry, ToyBerryDeep, ToyBerrySoft)
    HidingSpotStyle.TENT -> SpotThemeColors(ToyOrange, ToyOrangeDeep, ToyOrangeSoft)
}

/**
 * Offline hide-and-seek gamelet: 6 chunky storybook hiding spots arranged in
 * a 3x2 landscape grid. Tapping reveals a shuffled animal friend reusing
 * [AnimalIllustration], speaks "Peek-a-boo! <Animal>!", and plays its sound.
 */
@Composable
fun PeekabooGameletScreen(
    audio: GameletAudioCallbacks,
    modifier: Modifier = Modifier,
) {
    val resources = LocalResources.current
    val animalsById = remember { AnimalCards.associateBy { it.id } }
    var boardState by remember {
        mutableStateOf(createInitialPeekabooState(animalPool = AllAnimalIds))
    }

    val hideButtonScale = remember { Animatable(1f) }
    LaunchedEffect(boardState.allRevealed) {
        if (boardState.allRevealed) {
            hideButtonScale.snapTo(1.14f)
            hideButtonScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMedium,
                ),
            )
        }
    }

    val rows = remember(boardState.doors) { boardState.doors.chunked(3) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // 3x2 grid of huge toddler-friendly hiding spots
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            rows.forEach { rowDoors ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    rowDoors.forEach { door ->
                        val animal = animalsById[door.animalId]
                        if (animal != null) {
                            PeekabooDoorCard(
                                door = door,
                                animal = animal,
                                onTap = {
                                    val result = tapDoor(boardState, door.slotIndex)
                                    boardState = result.nextState
                                    val animalName = resources.getString(animal.labelRes)
                                    val speech = if (result.wasNewlyRevealed) {
                                        resources.getString(R.string.peekaboo_reveal_announcement, animalName)
                                    } else {
                                        animalName
                                    }
                                    audio.speakAnimal(
                                        animalId = animal.id,
                                        text = speech,
                                        noteIndex = animal.noteIndex,
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                            )
                        }
                    }
                }
            }
        }

        // One-tap endless replay button (always available, softly highlighted once all open)
        ToyPillButton(
            text = stringResource(R.string.peekaboo_hide_again),
            onClick = {
                boardState = hideAgain(boardState, animalPool = AllAnimalIds)
                audio.playEffect(SoundEffect.POP)
                audio.speakPrompt(resources.getString(R.string.peekaboo_hide_again_announcement))
            },
            backgroundColor = if (boardState.allRevealed) ToyMeadow else ToyOrange,
            shadowColor = if (boardState.allRevealed) ToyMeadowDeep else ToyOrangeDeep,
            icon = Icons.Rounded.Refresh,
            testTag = "peekaboo_hide_again_button",
            contentPadding = PaddingValues(horizontal = 28.dp, vertical = 12.dp),
            modifier = Modifier.scale(hideButtonScale.value),
        )
    }
}

@Composable
private fun PeekabooDoorCard(
    door: PeekabooDoorState,
    animal: LearningCardItem,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val animalLabel = stringResource(animal.labelRes)
    val themeColors = if (door.isRevealed) {
        SpotThemeColors(animal.cardColor, animal.shadowColor, animal.surfaceTint)
    } else {
        spotColors(door.style)
    }
    val accessibilityText = if (door.isRevealed) {
        stringResource(R.string.peekaboo_door_open_description, animalLabel)
    } else {
        stringResource(R.string.peekaboo_door_closed_description, door.slotIndex + 1)
    }

    val wiggle = remember(door.slotIndex) { Animatable(0f) }
    LaunchedEffect(door.bounceTrigger) {
        if (door.bounceTrigger > 0) {
            wiggle.snapTo(if (door.bounceTrigger % 2 == 0) 7f else -7f)
            wiggle.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMedium,
                ),
            )
        }
    }

    ToyBlockCard(
        backgroundColor = themeColors.tint,
        shadowColor = themeColors.shadow,
        borderColor = themeColors.border,
        cornerRadius = 28.dp,
        depth = 8.dp,
        bounceTrigger = door.bounceTrigger,
        testTag = "peekaboo_door_${door.slotIndex}",
        onClick = onTap,
        modifier = modifier
            .rotate(wiggle.value)
            .semantics { contentDescription = accessibilityText },
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AnimatedContent(
                targetState = door.isRevealed,
                transitionSpec = {
                    (fadeIn() + scaleIn(initialScale = 0.45f)) togetherWith fadeOut()
                },
                label = "peekabooReveal_${door.slotIndex}",
                modifier = Modifier.fillMaxSize(),
            ) { revealed ->
                if (!revealed) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        HidingSpotIllustration(
                            style = door.style,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .padding(4.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            AnimalIllustration(
                                animalId = animal.id,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = PaperWhite,
                            shadowElevation = 2.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                        ) {
                            Text(
                                text = animalLabel,
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = InkNavy,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }

            SparkleBurstOverlay(
                trigger = door.bounceTrigger,
                burstColors = listOf(themeColors.border, ToySun, PaperWhite, ToySky),
            )
        }
    }
}
