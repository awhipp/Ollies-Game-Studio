package com.example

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

@OptIn(ExperimentalCoroutinesApi::class)
class StudioAudioEngineTest {

    private class FakeTtsBackend : TtsBackend {
        val events = mutableListOf<String>()
        var lastRate: Float? = null
        var lastPitch: Float? = null
        var stopCount = 0
        var shutdownCount = 0
        val spoken = mutableListOf<String>()

        override fun configureDefaults() {
            events += "configure"
        }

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
    }

    private fun TestScope.createEngine(
        backend: FakeTtsBackend,
        playedNotes: MutableList<Int> = mutableListOf(),
        playedEffects: MutableList<SoundEffect> = mutableListOf(),
    ): StudioAudioEngine {
        val dispatcher = StandardTestDispatcher(testScheduler)
        return StudioAudioEngine(
            onPlayMarimba = { playedNotes += it },
            onPlayEffect = { playedEffects += it },
            onReleaseSynth = {},
            ttsFactory = { onReady ->
                onReady()
                backend
            },
            dispatcher = dispatcher,
        )
    }

    @Test
    fun speakPrompt_appliesDistinctGentleAndNormalTuningBeforeEverySpeak() = runTest {
        val backend = FakeTtsBackend()
        val engine = createEngine(backend)

        assertTrue(StudioAudioEngine.NORMAL_SPEECH_RATE - StudioAudioEngine.GENTLE_SPEECH_RATE >= 0.25f)
        assertTrue(StudioAudioEngine.GENTLE_SPEECH_PITCH - StudioAudioEngine.NORMAL_SPEECH_PITCH >= 0.15f)

        backend.events.clear()
        engine.speakPrompt("Red")
        assertEquals(
            listOf(
                "rate:${StudioAudioEngine.GENTLE_SPEECH_RATE}",
                "pitch:${StudioAudioEngine.GENTLE_SPEECH_PITCH}",
                "speak:Red",
            ),
            backend.events,
        )

        backend.events.clear()
        engine.voiceMode = VoiceMode.NORMAL
        backend.events.clear()
        engine.speakPrompt("Dog")
        assertEquals(
            listOf(
                "rate:${StudioAudioEngine.NORMAL_SPEECH_RATE}",
                "pitch:${StudioAudioEngine.NORMAL_SPEECH_PITCH}",
                "speak:Dog",
            ),
            backend.events,
        )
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
        engine.voiceMode = VoiceMode.GENTLE
        engine.speakPrompt("Gentle Voice")
        assertEquals(listOf("Gentle Voice"), backend.spoken)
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
}
