package com.example.gamelets.sillyface

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.SoundEffect
import com.example.gamelets.GameletAudioCallbacks
import com.example.ui.components.SparkleBurstOverlay
import com.example.ui.components.ToyBlockCard
import com.example.ui.theme.InkNavy
import com.example.ui.theme.PaperWhite
import com.example.ui.theme.ToyBerry
import com.example.ui.theme.ToyBerryDeep
import com.example.ui.theme.ToyCoral
import com.example.ui.theme.ToyCoralDeep
import com.example.ui.theme.ToyMeadow
import com.example.ui.theme.ToyMeadowDeep
import com.example.ui.theme.ToyPink
import com.example.ui.theme.ToyPinkDeep
import com.example.ui.theme.ToySky
import com.example.ui.theme.ToySkyDeep
import com.example.ui.theme.ToySun
import com.example.ui.theme.ToySunDeep
import com.example.ui.theme.ToyTangerine
import com.example.ui.theme.ToyTangerineDeep
import com.example.ui.theme.ToyTangerineSoft
import kotlinx.coroutines.launch

/**
 * Offline, tap-only mix-and-match dress-up gamelet. Cycling categories swaps
 * hats, eyes/glasses, noses, expressions, and accessories with a bouncy giggle,
 * playful POP effect, and bare spoken label (silent on NONE, Surprise!, Reset,
 * and tickles).
 */
@Composable
fun SillyFaceGameletScreen(
    audio: GameletAudioCallbacks,
    modifier: Modifier = Modifier,
) {
    val resources = LocalResources.current
    val haptics = LocalHapticFeedback.current
    var state by remember { mutableStateOf(createInitialSillyFaceState()) }

    val giggleScaleX = remember { Animatable(1f) }
    val giggleScaleY = remember { Animatable(1f) }
    LaunchedEffect(state.giggleTrigger) {
        if (state.giggleTrigger > 0) {
            giggleScaleX.snapTo(1.07f)
            giggleScaleY.snapTo(0.93f)
            launch {
                giggleScaleX.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium,
                    ),
                )
            }
            launch {
                giggleScaleY.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium,
                    ),
                )
            }
        }
    }

    fun hatLabelRes(hat: FaceHat): Int = when (hat) {
        FaceHat.PARTY_HAT -> R.string.sillyface_hat_party
        FaceHat.CROWN -> R.string.sillyface_hat_crown
        FaceHat.SUN_HAT -> R.string.sillyface_hat_sun
        FaceHat.BEANIE -> R.string.sillyface_hat_beanie
        FaceHat.NONE -> R.string.sillyface_none
    }

    fun eyesLabelRes(eyes: FaceEyes): Int = when (eyes) {
        FaceEyes.HAPPY -> R.string.sillyface_eyes_happy
        FaceEyes.STAR_SHADES -> R.string.sillyface_eyes_star_shades
        FaceEyes.ROUND_GLASSES -> R.string.sillyface_eyes_round_glasses
        FaceEyes.SLEEPY -> R.string.sillyface_eyes_sleepy
    }

    fun noseLabelRes(nose: FaceNose): Int = when (nose) {
        FaceNose.BUTTON -> R.string.sillyface_nose_button
        FaceNose.CLOWN_RED -> R.string.sillyface_nose_clown_red
        FaceNose.HEART -> R.string.sillyface_nose_heart
        FaceNose.TRIANGLE -> R.string.sillyface_nose_triangle
    }

    fun mouthLabelRes(mouth: FaceMouth): Int = when (mouth) {
        FaceMouth.BIG_GRIN -> R.string.sillyface_mouth_big_grin
        FaceMouth.SURPRISED_O -> R.string.sillyface_mouth_surprised_o
        FaceMouth.GOOFY_TONGUE -> R.string.sillyface_mouth_goofy_tongue
        FaceMouth.GIGGLE -> R.string.sillyface_mouth_giggle
        FaceMouth.SLEEPY_YAWN -> R.string.sillyface_mouth_sleepy_yawn
    }

    fun accessoryLabelRes(accessory: FaceAccessory): Int = when (accessory) {
        FaceAccessory.NONE -> R.string.sillyface_none
        FaceAccessory.BOWTIE -> R.string.sillyface_accessory_bowtie
        FaceAccessory.FLOWER -> R.string.sillyface_accessory_flower
        FaceAccessory.CURLY_TUFT -> R.string.sillyface_accessory_curly_tuft
    }

    fun handleCategoryTap(category: SillyFaceCategory) {
        val next = cycleCategory(state, category)
        state = next
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        audio.playEffect(SoundEffect.POP)

        val spokenRes: Int? = when (category) {
            SillyFaceCategory.HAT -> if (next.hat == FaceHat.NONE) null else hatLabelRes(next.hat)
            SillyFaceCategory.EYES -> eyesLabelRes(next.eyes)
            SillyFaceCategory.NOSE -> noseLabelRes(next.nose)
            SillyFaceCategory.MOUTH -> mouthLabelRes(next.mouth)
            SillyFaceCategory.ACCESSORY -> {
                if (next.accessory == FaceAccessory.NONE) null else accessoryLabelRes(next.accessory)
            }
        }
        spokenRes?.let { resId ->
            audio.speakPrompt(resources.getString(resId))
        }
    }

    val characterDescription = stringResource(R.string.sillyface_character_description)

    Row(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Left column: Hats, Eyes/Glasses, Noses
        Column(
            modifier = Modifier
                .width(260.dp)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            SillyFaceCategoryCard(
                category = SillyFaceCategory.HAT,
                title = stringResource(R.string.sillyface_category_hat),
                activeLabel = stringResource(hatLabelRes(state.hat)),
                state = state,
                backgroundColor = ToyBerry,
                shadowColor = ToyBerryDeep,
                contentColor = PaperWhite,
                onClick = { handleCategoryTap(SillyFaceCategory.HAT) },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            )
            SillyFaceCategoryCard(
                category = SillyFaceCategory.EYES,
                title = stringResource(R.string.sillyface_category_eyes),
                activeLabel = stringResource(eyesLabelRes(state.eyes)),
                state = state,
                backgroundColor = ToySky,
                shadowColor = ToySkyDeep,
                contentColor = InkNavy,
                onClick = { handleCategoryTap(SillyFaceCategory.EYES) },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            )
            SillyFaceCategoryCard(
                category = SillyFaceCategory.NOSE,
                title = stringResource(R.string.sillyface_category_nose),
                activeLabel = stringResource(noseLabelRes(state.nose)),
                state = state,
                backgroundColor = ToyCoral,
                shadowColor = ToyCoralDeep,
                contentColor = InkNavy,
                onClick = { handleCategoryTap(SillyFaceCategory.NOSE) },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            )
        }

        // Center stage: Giant bouncy expressive character
        Surface(
            shape = RoundedCornerShape(36.dp),
            color = PaperWhite,
            border = BorderStroke(4.dp, InkNavy),
            shadowElevation = 6.dp,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(PaperWhite, ToyTangerineSoft),
                        ),
                    )
                    .testTag("sillyface_character")
                    .semantics {
                        contentDescription = characterDescription
                        role = Role.Button
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {
                            state = tickleFace(state)
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            audio.playEffect(SoundEffect.BOING)
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                SillyFaceCanvas(
                    state = state,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                        .graphicsLayer {
                            scaleX = giggleScaleX.value
                            scaleY = giggleScaleY.value
                        },
                )

                SparkleBurstOverlay(
                    trigger = state.sparkleTrigger,
                    burstColors = listOf(ToySun, ToyTangerine, ToySky, ToyBerry, ToyMeadow),
                )
            }
        }

        // Right column: Mouths, Accessories, Surprise! shuffle & Reset
        Column(
            modifier = Modifier
                .width(260.dp)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            SillyFaceCategoryCard(
                category = SillyFaceCategory.MOUTH,
                title = stringResource(R.string.sillyface_category_mouth),
                activeLabel = stringResource(mouthLabelRes(state.mouth)),
                state = state,
                backgroundColor = ToyPink,
                shadowColor = ToyPinkDeep,
                contentColor = InkNavy,
                onClick = { handleCategoryTap(SillyFaceCategory.MOUTH) },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            )
            SillyFaceCategoryCard(
                category = SillyFaceCategory.ACCESSORY,
                title = stringResource(R.string.sillyface_category_accessory),
                activeLabel = stringResource(accessoryLabelRes(state.accessory)),
                state = state,
                backgroundColor = ToyMeadow,
                shadowColor = ToyMeadowDeep,
                contentColor = InkNavy,
                onClick = { handleCategoryTap(SillyFaceCategory.ACCESSORY) },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            )

            // Action buttons: Surprise! (SFX sparkle) & Reset (SFX undo)
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ToyBlockCard(
                    backgroundColor = ToySun,
                    shadowColor = ToySunDeep,
                    onClick = {
                        state = shuffleSillyFace(state)
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        audio.playEffect(SoundEffect.SPARKLE)
                    },
                    cornerRadius = 24.dp,
                    depth = 6.dp,
                    testTag = "sillyface_surprise_button",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(82.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = InkNavy,
                            modifier = Modifier.size(30.dp),
                        )
                        Text(
                            text = stringResource(R.string.sillyface_surprise_button),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = InkNavy,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(start = 10.dp),
                        )
                    }
                }

                ToyBlockCard(
                    backgroundColor = ToyTangerine,
                    shadowColor = ToyTangerineDeep,
                    onClick = {
                        state = resetSillyFace(state)
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        audio.playEffect(SoundEffect.UNDO)
                    },
                    cornerRadius = 20.dp,
                    depth = 5.dp,
                    testTag = "sillyface_reset_button",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(62.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            tint = PaperWhite,
                            modifier = Modifier.size(24.dp),
                        )
                        Text(
                            text = stringResource(R.string.sillyface_reset_button),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = PaperWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(start = 8.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SillyFaceCategoryCard(
    category: SillyFaceCategory,
    title: String,
    activeLabel: String,
    state: SillyFaceState,
    backgroundColor: Color,
    shadowColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cardDescription = stringResource(R.string.sillyface_category_description, title, activeLabel)
    ToyBlockCard(
        backgroundColor = backgroundColor,
        shadowColor = shadowColor,
        onClick = onClick,
        cornerRadius = 26.dp,
        depth = 7.dp,
        testTag = "sillyface_category_${category.id}",
        contentDescription = cardDescription,
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = PaperWhite.copy(alpha = 0.96f),
                border = BorderStroke(2.5.dp, Color.White),
                modifier = Modifier.size(72.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(6.dp)
                        .clip(RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    SillyFaceCategoryIcon(
                        category = category,
                        state = state,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = activeLabel,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = contentColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
