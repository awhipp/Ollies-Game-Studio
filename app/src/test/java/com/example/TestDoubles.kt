package com.example

import androidx.compose.ui.unit.DpRect
import com.example.audio.DrumInstrument
import com.example.audio.ItemSound
import com.example.audio.SoundEffect
import com.example.audio.StudioAudioEngine
import com.example.audio.TtsBackend
import com.example.gamelets.GameletAudioCallbacks

internal class NoOpTtsBackend : TtsBackend {
    val spoken = mutableListOf<String>()

    override fun configureDefaults() = Unit
    override fun setSpeechRate(speechRate: Float) = Unit
    override fun setPitch(pitch: Float) = Unit
    override fun speak(text: String, utteranceId: String) {
        spoken += text
    }
    override fun stop() = Unit
    override fun shutdown() = Unit
}

internal class RecordingAudioCallbacks : GameletAudioCallbacks {
    val spokenItems = mutableListOf<Pair<String, Int>>()
    val spokenPrompts = mutableListOf<String>()
    val effects = mutableListOf<SoundEffect>()
    val notes = mutableListOf<Int>()
    val spokenAnimals = mutableListOf<Pair<String, String>>()
    val drums = mutableListOf<DrumInstrument>()
    val itemSounds = mutableListOf<Pair<String, ItemSound>>()

    override fun speakItem(text: String, noteIndex: Int) {
        spokenItems += text to noteIndex
    }

    override fun speakPrompt(text: String) {
        spokenPrompts += text
    }

    override fun playEffect(effect: SoundEffect) {
        effects += effect
    }

    override fun playNote(noteIndex: Int) {
        notes += noteIndex
    }

    override fun speakAnimal(animalId: String, text: String) {
        spokenAnimals += animalId to text
    }

    override fun playDrum(instrument: DrumInstrument) {
        drums += instrument
    }

    override fun speakItemWithSound(text: String, sound: ItemSound) {
        itemSounds += text to sound
    }
}

internal fun createTestAudioEngine(
    backend: NoOpTtsBackend = NoOpTtsBackend(),
    effects: MutableList<SoundEffect> = mutableListOf(),
    notes: MutableList<Int> = mutableListOf(),
    drums: MutableList<DrumInstrument> = mutableListOf(),
): StudioAudioEngine = StudioAudioEngine(
    onPlayMarimba = { notes += it },
    onPlayEffect = { effects += it },
    onReleaseSynth = {},
    ttsFactory = { onReady ->
        onReady()
        backend
    },
    onPlayDrum = { drums += it },
)

internal fun DpRect.overlaps(other: DpRect): Boolean =
    left < other.right && right > other.left && top < other.bottom && bottom > other.top
