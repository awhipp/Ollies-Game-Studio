package com.example.gamelets

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.example.audio.DrumInstrument
import com.example.audio.SoundEffect
import com.example.ui.theme.PaperWhite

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
}

/**
 * Plugin contract for a self-contained gamelet inside Ollie's Game Studio.
 * To add a new gamelet, implement a composable screen and register one
 * [GameletDefinition] entry in [GameletRegistry].
 */
data class GameletDefinition(
    val id: String,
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
