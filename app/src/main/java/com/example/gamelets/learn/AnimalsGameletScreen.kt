package com.example.gamelets.learn

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.R
import com.example.gamelets.GameletAudioCallbacks
import com.example.gamelets.LearningCardItem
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

val AnimalCards = listOf(
    LearningCardItem("dog", R.string.animal_dog, ToyOrange, ToyOrangeDeep, ToyOrangeSoft, 0),
    LearningCardItem("cat", R.string.animal_cat, ToyCoral, ToyCoralDeep, ToyCoralSoft, 1),
    LearningCardItem("cow", R.string.animal_cow, ToyBerry, ToyBerryDeep, ToyBerrySoft, 2),
    LearningCardItem("duck", R.string.animal_duck, ToySky, ToySkyDeep, ToySkySoft, 3),
    LearningCardItem("lion", R.string.animal_lion, ToySun, ToySunDeep, ToySunSoft, 4),
    LearningCardItem("elephant", R.string.animal_elephant, ToyTeal, ToyTealDeep, ToyTealSoft, 5),
    LearningCardItem("frog", R.string.animal_frog, ToyMeadow, ToyMeadowDeep, ToyMeadowSoft, 6),
    LearningCardItem("monkey", R.string.animal_monkey, ToyPink, ToyPinkDeep, ToyPinkSoft, 7),
)

@Composable
fun AnimalsGameletScreen(
    audio: GameletAudioCallbacks,
    modifier: Modifier = Modifier,
) {
    TapToLearnGrid(
        gameletId = "animals",
        items = AnimalCards,
        audio = audio,
        onItemTap = { item, label ->
            audio.speakAnimal(
                animalId = item.id,
                text = label,
                noteIndex = item.noteIndex,
            )
        },
        artwork = { item, _, artModifier ->
            AnimalIllustration(
                animalId = item.id,
                modifier = artModifier,
            )
        },
        modifier = modifier,
    )
}
