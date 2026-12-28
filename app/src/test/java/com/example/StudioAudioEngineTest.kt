package com.example

import com.example.audio.DrumInstrument
import com.example.audio.ItemSound
import com.example.audio.SoundEffect
import com.example.audio.StudioAudioEngine
import com.example.audio.TtsBackend
import com.example.audio.VoiceMode
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

import java.util.Locale

@OptIn(ExperimentalCoroutinesApi::class)
class StudioAudioEngineTest {

    private class FakeTtsBackend(
        var locale: Locale = Locale.US,
    ) : TtsBackend {
        val events = mutableListOf<String>()
        var lastRate: Float? = null
        var lastPitch: Float? = null
        var stopCount = 0
        var shutdownCount = 0
        val spoken = mutableListOf<String>()
        val spokenIds = mutableListOf<String>()
        private var utteranceListener: ((String) -> Unit)? = null

        override fun configureDefaults() {
            events += "configure"
        }

        override fun activeLocale(): Locale = locale

        override fun setSpeechRate(speechRate: Float) {
            lastRate = speechRate
            events += "rate:$speechRate"
        }

        override fun setPitch(pitch: Float) {
            lastPitch = pitch
            events += "pitch:$pitch"
        }

        override fun speak(text: String, utteranceId: String) {
            spoken += text
            spokenIds += utteranceId
            events += "speak:$text"
        }

        override fun stop() {
            stopCount++
            events += "stop"
        }

        override fun shutdown() {
            shutdownCount++
            events += "shutdown"
        }

        override fun setOnUtteranceFinished(listener: (utteranceId: String) -> Unit) {
            utteranceListener = listener
        }

        fun finishUtterance(utteranceId: String) {
            utteranceListener?.invoke(utteranceId)
        }
    }

    private fun TestScope.createEngine(
        backend: FakeTtsBackend,
        playedNotes: MutableList<Int> = mutableListOf(),
        playedEffects: MutableList<SoundEffect> = mutableListOf(),
        playedAnimals: MutableList<String> = mutableListOf(),
        playedDrums: MutableList<DrumInstrument> = mutableListOf(),
        onStopAnimal: () -> Unit = {},
        ttsReady: Boolean = true,
    ): StudioAudioEngine {
        val dispatcher = StandardTestDispatcher(testScheduler)
        return StudioAudioEngine(
            onPlayMarimba = { playedNotes += it },
            onPlayEffect = { playedEffects += it },
            onReleaseSynth = {},
            ttsFactory = { onReady ->
                if (ttsReady) onReady()
                backend
            },
            dispatcher = dispatcher,
            onPlayAnimalSound = { playedAnimals += it },
            onStopAnimalSound = onStopAnimal,
            onReleaseAnimalSounds = {},
            onPlayDrum = { playedDrums += it },
        )
    }

    @Test
    fun speakPrompt_appliesNaturalDefaultRateAndPitchBeforeEverySpeak() = runTest {
        val backend = FakeTtsBackend()
        val engine = createEngine(backend)

        assertEquals(1.0f, StudioAudioEngine.DEFAULT_SPEECH_RATE, 0.0f)
        assertEquals(1.0f, StudioAudioEngine.DEFAULT_SPEECH_PITCH, 0.0f)

        backend.events.clear()
        engine.speakPrompt("Red")
        assertEquals(
            listOf(
                "rate:${StudioAudioEngine.DEFAULT_SPEECH_RATE}",
                "pitch:${StudioAudioEngine.DEFAULT_SPEECH_PITCH}",
                "speak:Red",
            ),
            backend.events,
        )

        backend.events.clear()
        engine.speakPrompt("Dog")
        assertEquals(
            listOf(
                "rate:${StudioAudioEngine.DEFAULT_SPEECH_RATE}",
                "pitch:${StudioAudioEngine.DEFAULT_SPEECH_PITCH}",
                "speak:Dog",
            ),
            backend.events,
        )
        engine.release()
    }

    @Test
    fun speakMethods_applyPronunciationOverridesOnlyForEnglishLocales() = runTest {
        val backend = FakeTtsBackend(locale = Locale.US)
        val engine = createEngine(backend)

        engine.speakPrompt("Dino")
        engine.speakItem("Dino", noteIndex = 0)
        advanceTimeBy(200L)
        runCurrent()
        engine.speakAnimal(animalId = "dino", text = "Dino")
        assertEquals(listOf("Dyno", "Dyno", "Dyno"), backend.spoken)

        backend.spoken.clear()
        backend.locale = Locale.FRENCH
        engine.speakPrompt("Dino")
        assertEquals(listOf("Dino"), backend.spoken)
        engine.release()
    }

    @Test
    fun voiceOff_stopsTtsImmediately_andSuppressesSpeechWhileKeepingChimes() = runTest {
        val backend = FakeTtsBackend()
        val notes = mutableListOf<Int>()
        val engine = createEngine(backend, playedNotes = notes)

        engine.speakItem("Dog", noteIndex = 2)
        engine.voiceMode = VoiceMode.OFF
        advanceTimeBy(200L)
        runCurrent()

        assertEquals(1, backend.stopCount)
        assertEquals(emptyList<String>(), backend.spoken)
        assertEquals(listOf(2), notes)

        // With voice off, speakPrompt is suppressed and speakItem still plays marimba note
        engine.speakPrompt("Game Locked")
        engine.speakItem("Cat", noteIndex = 5)
        advanceTimeBy(200L)
        runCurrent()

        assertEquals(emptyList<String>(), backend.spoken)
        assertEquals(listOf(2, 5), notes)

        // Turning voice back on resumes speech
        engine.voiceMode = VoiceMode.ON
        engine.speakPrompt("Voice On")
        assertEquals(listOf("Voice On"), backend.spoken)
        engine.release()
    }

    @Test
    fun soundEffectsOff_skipsChimeAndSpeaksImmediatelyWhenVoiceEnabled() = runTest {
        val backend = FakeTtsBackend()
        val notes = mutableListOf<Int>()
        val effects = mutableListOf<SoundEffect>()
        val engine = createEngine(backend, playedNotes = notes, playedEffects = effects)

        engine.soundEffectsEnabled = false
        engine.playEffect(SoundEffect.POP)
        engine.speakItem("Circle", noteIndex = 1)
        runCurrent()

        assertEquals(emptyList<SoundEffect>(), effects)
        assertEquals(emptyList<Int>(), notes)
        assertEquals(listOf("Circle"), backend.spoken)
        engine.release()
    }

    @Test
    fun playNote_playsMarimbaWithoutTts_andRespectsSoundEffectsOff() = runTest {
        val backend = FakeTtsBackend()
        val notes = mutableListOf<Int>()
        val engine = createEngine(backend, playedNotes = notes)

        engine.playNote(3)
        engine.playNote(7)
        assertEquals(listOf(3, 7), notes)
        assertEquals(emptyList<String>(), backend.spoken)

        engine.soundEffectsEnabled = false
        engine.playNote(1)
        assertEquals(listOf(3, 7), notes)
        engine.release()
    }

    @Test
    fun speakItemWithSound_playsEffectAfterSpeech_andRiffStopsOnNextTap() = runTest {
        val backend = FakeTtsBackend()
        val notes = mutableListOf<Int>()
        val effects = mutableListOf<SoundEffect>()
        val engine = createEngine(backend, playedNotes = notes, playedEffects = effects)

        engine.speakItemWithSound("A. Apple.", ItemSound.Effect(SoundEffect.CHOMP))
        assertEquals(emptyList<SoundEffect>(), effects)
        backend.finishUtterance(backend.spokenIds.single())
        assertEquals(listOf(SoundEffect.CHOMP), effects)

        engine.voiceMode = VoiceMode.OFF
        engine.speakItemWithSound("X. Xylophone.", ItemSound.MarimbaRiff)
        advanceTimeBy(150L)
        runCurrent()
        assertEquals(listOf(0, 1), notes)

        engine.speakItemWithSound("A. Apple.", ItemSound.Effect(SoundEffect.CHOMP))
        advanceTimeBy(2000L)
        runCurrent()
        assertEquals("A new tap cuts the riff short", listOf(0, 1), notes)
        assertEquals(2, effects.size)

        engine.soundEffectsEnabled = false
        engine.speakItemWithSound("X. Xylophone.", ItemSound.MarimbaRiff)
        advanceTimeBy(2000L)
        runCurrent()
        assertEquals(listOf(0, 1), notes)
        engine.release()
    }

    @Test
    fun speakAnimal_voiceAndSoundsOn_waitsForUtteranceDoneWithoutDoublePlay() = runTest {
        val backend = FakeTtsBackend()
        val animals = mutableListOf<String>()
        val engine = createEngine(backend, playedAnimals = animals)

        engine.speakAnimal(animalId = "cow", text = "Cow")
        assertEquals(listOf("Cow"), backend.spoken)
        assertEquals(emptyList<String>(), animals)

        backend.finishUtterance(backend.spokenIds.single())
        assertEquals(listOf("cow"), animals)

        // Fallback timer should already be cancelled (no duplicate moo)
        advanceTimeBy(StudioAudioEngine.ANIMAL_SOUND_FALLBACK_MS + 500L)
        runCurrent()
        assertEquals(listOf("cow"), animals)
        engine.release()
    }

    @Test
    fun speakAnimal_fallsBackAfterTimeout_whenUtteranceCallbackDoesNotFire() = runTest {
        val backend = FakeTtsBackend()
        val animals = mutableListOf<String>()
        val engine = createEngine(backend, playedAnimals = animals)

        engine.speakAnimal(animalId = "duck", text = "Duck")
        advanceTimeBy(StudioAudioEngine.ANIMAL_SOUND_FALLBACK_MS - 100L)
        runCurrent()
        assertEquals(emptyList<String>(), animals)

        advanceTimeBy(150L)
        runCurrent()
        assertEquals(listOf("duck"), animals)
        engine.release()
    }

    @Test
    fun speakAnimal_respectsVoiceOff_soundsOff_andTtsNotReady() = runTest {
        val backend = FakeTtsBackend()
        val animals = mutableListOf<String>()
        var stopCount = 0
        val engine = createEngine(
            backend = backend,
            playedAnimals = animals,
            onStopAnimal = { stopCount++ },
        )

        // Voice OFF + Sounds ON -> immediate animal sound, no speech, and toggling Voice OFF does not kill active animal sound
        engine.voiceMode = VoiceMode.OFF
        val stopsBeforeSpeak = stopCount
        engine.speakAnimal(animalId = "frog", text = "Frog")
        assertEquals(emptyList<String>(), backend.spoken)
        assertEquals(listOf("frog"), animals)
        val stopsAfterSpeak = stopCount
        assertTrue(stopsAfterSpeak > stopsBeforeSpeak)

        engine.voiceMode = VoiceMode.OFF
        assertEquals("Muting voice must not stop active animal sound while SFX are enabled", stopsAfterSpeak, stopCount)

        // Voice OFF + Sounds OFF -> silent
        engine.soundEffectsEnabled = false
        engine.speakAnimal(animalId = "lion", text = "Lion")
        assertEquals(emptyList<String>(), backend.spoken)
        assertEquals(listOf("frog"), animals)

        // Voice ON + Sounds OFF -> speech only
        engine.voiceMode = VoiceMode.ON
        engine.speakAnimal(animalId = "monkey", text = "Monkey")
        advanceTimeBy(StudioAudioEngine.ANIMAL_SOUND_FALLBACK_MS + 200L)
        runCurrent()
        assertEquals(listOf("Monkey"), backend.spoken)
        assertEquals(listOf("frog"), animals)
        engine.release()

        // TTS not ready + Sounds ON -> plays sound immediately
        val notReadyAnimals = mutableListOf<String>()
        val notReadyEngine = createEngine(FakeTtsBackend(), playedAnimals = notReadyAnimals, ttsReady = false)
        notReadyEngine.speakAnimal(animalId = "dog", text = "Dog")
        assertEquals(listOf("dog"), notReadyAnimals)
        notReadyEngine.release()
    }

    @Test
    fun speakAnimal_rapidTapCancelsPreviousAnimalAndIgnoresStaleCallback() = runTest {
        val backend = FakeTtsBackend()
        val animals = mutableListOf<String>()
        var stopCount = 0
        val engine = createEngine(
            backend = backend,
            playedAnimals = animals,
            onStopAnimal = { stopCount++ },
        )

        engine.speakAnimal(animalId = "dog", text = "Dog")
        val firstId = backend.spokenIds.last()
        engine.speakAnimal(animalId = "cat", text = "Cat")
        val secondId = backend.spokenIds.last()
        assertTrue(stopCount >= 2)

        // Stale completion for Dog must be ignored
        backend.finishUtterance(firstId)
        assertEquals(emptyList<String>(), animals)

        backend.finishUtterance(secondId)
        assertEquals(listOf("cat"), animals)

        // Mutating settings or calling speakPrompt cancels pending sound & stops playback
        val stopsBeforeMute = stopCount
        engine.speakAnimal(animalId = "lion", text = "Lion")
        engine.soundEffectsEnabled = false
        advanceTimeBy(StudioAudioEngine.ANIMAL_SOUND_FALLBACK_MS + 500L)
        runCurrent()
        assertTrue(stopCount > stopsBeforeMute)
        assertEquals(listOf("cat"), animals)

        engine.soundEffectsEnabled = true
        engine.speakAnimal(animalId = "elephant", text = "Elephant")
        engine.speakPrompt("Cow")
        advanceTimeBy(StudioAudioEngine.ANIMAL_SOUND_FALLBACK_MS + 500L)
        runCurrent()
        assertEquals(listOf("cat"), animals)
        engine.release()
    }

    @Test
    fun playDrum_routesWithoutTts_andRespectsSoundEffectsOff() = runTest {
        val backend = FakeTtsBackend()
        val drums = mutableListOf<DrumInstrument>()
        val engine = createEngine(backend, playedDrums = drums)

        engine.playDrum(DrumInstrument.BOOM_DRUM)
        engine.playDrum(DrumInstrument.CYMBAL)
        assertEquals(listOf(DrumInstrument.BOOM_DRUM, DrumInstrument.CYMBAL), drums)
        assertEquals(emptyList<String>(), backend.spoken)

        // Voice OFF does not silence percussion
        engine.voiceMode = VoiceMode.OFF
        engine.playDrum(DrumInstrument.SNARE)
        assertEquals(
            listOf(DrumInstrument.BOOM_DRUM, DrumInstrument.CYMBAL, DrumInstrument.SNARE),
            drums,
        )

        // Sound effects OFF silences percussion
        engine.soundEffectsEnabled = false
        engine.playDrum(DrumInstrument.TRIANGLE)
        assertEquals(
            listOf(DrumInstrument.BOOM_DRUM, DrumInstrument.CYMBAL, DrumInstrument.SNARE),
            drums,
        )
        engine.release()
    }
}
