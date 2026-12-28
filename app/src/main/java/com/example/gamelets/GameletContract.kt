package com.example.gamelets

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.example.R
import com.example.audio.DrumInstrument
import com.example.audio.ItemSound
import com.example.audio.SoundEffect
import com.example.ui.theme.PaperWhite
import com.example.ui.theme.ToyCobalt
import com.example.ui.theme.ToyCobaltDeep
import com.example.ui.theme.ToyCobaltSoft
import com.example.ui.theme.ToyEmerald
import com.example.ui.theme.ToyEmeraldDeep
import com.example.ui.theme.ToyEmeraldSoft
import com.example.ui.theme.ToyRaspberry
import com.example.ui.theme.ToyRaspberryDeep
import com.example.ui.theme.ToyRaspberrySoft
import com.example.ui.theme.ToyViolet
import com.example.ui.theme.ToyVioletDeep
import com.example.ui.theme.ToyVioletSoft

/**
 * Balanced Studio Hub categories used for grouped section headers and filter chips.
 * Every accent pair maintains WCAG AA (>= 4.5:1) contrast with [contentColor].
 */
enum class GameletCategory(
    val id: String,
    @StringRes val labelRes: Int,
    val accentColor: Color,
    val accentShadowColor: Color,
    val softTintColor: Color,
    val contentColor: Color = PaperWhite,
) {
    ART(
        id = "art",
        labelRes = R.string.hub_category_art,
        accentColor = ToyRaspberry,
        accentShadowColor = ToyRaspberryDeep,
        softTintColor = ToyRaspberrySoft,
    ),
    LEARN(
        id = "learn",
        labelRes = R.string.hub_category_learn,
        accentColor = ToyEmerald,
        accentShadowColor = ToyEmeraldDeep,
        softTintColor = ToyEmeraldSoft,
    ),
    MUSIC_SENSORY(
        id = "music_sensory",
        labelRes = R.string.hub_category_music_sensory,
        accentColor = ToyCobalt,
        accentShadowColor = ToyCobaltDeep,
        softTintColor = ToyCobaltSoft,
    ),
    PLAY_SURPRISE(
        id = "play_surprise",
        labelRes = R.string.hub_category_play_surprise,
        accentColor = ToyViolet,
        accentShadowColor = ToyVioletDeep,
        softTintColor = ToyVioletSoft,
    ),
}

/**
 * Audio interface injected into every gamelet so future gamelets inherit
 * clear TTS voice + playful sound effects without direct engine coupling.
 */
interface GameletAudioCallbacks {
    fun speakItem(text: String, noteIndex: Int = 0)
    fun speakPrompt(text: String)
    fun playEffect(effect: SoundEffect)
    fun playNote(noteIndex: Int)
    fun speakAnimal(animalId: String, text: String)
    fun playDrum(instrument: DrumInstrument)
    fun speakItemWithSound(text: String, sound: ItemSound)
}

/**
 * Plugin contract for a self-contained gamelet inside Ollie's Game Studio.
 * To add a new gamelet, implement a composable screen and register one
 * [GameletDefinition] entry in [GameletRegistry].
 */
data class GameletDefinition(
    val id: String,
    val category: GameletCategory,
    @StringRes val titleRes: Int,
    @StringRes val subtitleRes: Int,
    val primaryColor: Color,
    val shadowColor: Color,
    val softBgColor: Color,
    val contentColor: Color = PaperWhite,
    val badgeContent: @Composable (Modifier) -> Unit,
    val content: @Composable (audio: GameletAudioCallbacks) -> Unit,
)

/**
 * Reusable model for tap-to-hear learning cards (Animals, Colors, Shapes,
 * and future packs like Numbers, Vehicles, or ABCs).
 */
data class LearningCardItem(
    val id: String,
    @StringRes val labelRes: Int,
    val cardColor: Color,
    val shadowColor: Color,
    val surfaceTint: Color,
    val noteIndex: Int,
)
