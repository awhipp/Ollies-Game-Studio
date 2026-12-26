package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.os.Bundle
import android.speech.tts.TextToSpeech
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.concurrent.atomic.AtomicInteger

/**
 * Shared studio audio controller combining clear toddler-paced Text-to-Speech
 * with instant playful sound effects. Supports rapid toddler tapping via QUEUE_FLUSH.
 */
class StudioAudioEngine(context: Context) {

    private val appContext = context.applicationContext
    private val synth = PlayfulSoundSynth()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val utteranceCounter = AtomicInteger(0)

    @Volatile
    private var isTtsReady = false

    @Volatile
    var soundEffectsEnabled: Boolean = true

    @Volatile
    var gentleSpeechPace: Boolean = true
        set(value) {
            field = value
            applySpeechTuning()
        }

    private var pendingSpeechJob: Job? = null

    private var tts: TextToSpeech? = null

    init {
        tts = TextToSpeech(appContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                configureTts()
                isTtsReady = true
            }
        }
    }

    private fun configureTts() {
        val engine = tts ?: return
        val result = engine.setLanguage(Locale.US)
        if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
            engine.setLanguage(Locale.getDefault())
        }
        engine.setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build(),
        )
        applySpeechTuning()
    }

    private fun applySpeechTuning() {
        val engine = tts ?: return
        if (gentleSpeechPace) {
            engine.setSpeechRate(0.86f)
            engine.setPitch(1.08f)
        } else {
            engine.setSpeechRate(0.98f)
            engine.setPitch(1.04f)
        }
    }

    /**
     * Plays a brief cheerful marimba chime (if enabled) followed immediately by
     * crisp spoken pronunciation of [text]. Interrupts any previous queued word
     * so rapid toddler tapping always stays responsive and clear.
     */
    fun speakItem(text: String, noteIndex: Int = 0) {
        pendingSpeechJob?.cancel()
        if (soundEffectsEnabled) {
            synth.playMarimbaNote(noteIndex)
        }
        pendingSpeechJob = scope.launch {
            if (soundEffectsEnabled) {
                delay(75L)
            }
            speakNow(text)
        }
    }

    /**
     * Speaks a short announcement cleanly without a marimba chime.
     */
    fun speakPrompt(text: String) {
        pendingSpeechJob?.cancel()
        speakNow(text)
    }

    fun playEffect(effect: SoundEffect) {
        if (soundEffectsEnabled) {
            synth.playEffect(effect)
        }
    }

    private fun speakNow(text: String) {
        val engine = tts ?: return
        if (!isTtsReady) return
        val params = Bundle().apply {
            putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f)
        }
        val id = "ollie_utt_${utteranceCounter.incrementAndGet()}"
        engine.speak(text, TextToSpeech.QUEUE_FLUSH, params, id)
    }

    fun release() {
        pendingSpeechJob?.cancel()
        scope.cancel()
        synth.release()
        tts?.stop()
        tts?.shutdown()
        tts = null
    }
}
