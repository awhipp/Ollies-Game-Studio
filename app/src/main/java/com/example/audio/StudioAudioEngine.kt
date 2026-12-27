package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.os.Bundle
import android.speech.tts.TextToSpeech
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.concurrent.atomic.AtomicInteger

enum class VoiceMode {
    GENTLE,
    NORMAL,
    OFF,
    ;

    fun next(): VoiceMode = when (this) {
        GENTLE -> NORMAL
        NORMAL -> OFF
        OFF -> GENTLE
    }
}

internal interface TtsBackend {
    fun configureDefaults()
    fun setSpeechRate(speechRate: Float)
    fun setPitch(pitch: Float)
    fun speak(text: String, utteranceId: String)
    fun stop()
    fun shutdown()
}

private class AndroidTtsBackend(
    context: Context,
    onReady: () -> Unit,
) : TtsBackend {

    private val engine: TextToSpeech = TextToSpeech(context.applicationContext) { status ->
        if (status == TextToSpeech.SUCCESS) {
            onReady()
        }
    }

    override fun configureDefaults() {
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
    }

    override fun setSpeechRate(speechRate: Float) {
        engine.setSpeechRate(speechRate)
    }

    override fun setPitch(pitch: Float) {
        engine.setPitch(pitch)
    }

    override fun speak(text: String, utteranceId: String) {
        val params = Bundle().apply {
            putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f)
        }
        engine.speak(text, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
    }

    override fun stop() {
        engine.stop()
    }

    override fun shutdown() {
        engine.stop()
        engine.shutdown()
    }
}

/**
 * Shared studio audio controller combining clear toddler-paced Text-to-Speech
 * with instant playful sound effects. Supports rapid toddler tapping via QUEUE_FLUSH.
 */
class StudioAudioEngine internal constructor(
    private val onPlayMarimba: (noteIndex: Int) -> Unit,
    private val onPlayEffect: (SoundEffect) -> Unit,
    private val onReleaseSynth: () -> Unit,
    ttsFactory: (onReady: () -> Unit) -> TtsBackend?,
    dispatcher: CoroutineDispatcher = Dispatchers.Main.immediate,
) {
    constructor(context: Context) : this(
        synth = PlayfulSoundSynth(),
        appContext = context.applicationContext,
    )

    private constructor(
        synth: PlayfulSoundSynth,
        appContext: Context,
    ) : this(
        onPlayMarimba = { noteIndex -> synth.playMarimbaNote(noteIndex) },
        onPlayEffect = { effect -> synth.playEffect(effect) },
        onReleaseSynth = { synth.release() },
        ttsFactory = { onReady -> AndroidTtsBackend(appContext, onReady) },
    )

    private val scope = CoroutineScope(SupervisorJob() + dispatcher)
    private val utteranceCounter = AtomicInteger(0)

    @Volatile
    private var isTtsReady = false

    @Volatile
    private var readyBeforeInitFinished = false

    @Volatile
    var soundEffectsEnabled: Boolean = true

    @Volatile
    var voiceMode: VoiceMode = VoiceMode.GENTLE
        set(value) {
            field = value
            if (value == VoiceMode.OFF) {
                pendingSpeechJob?.cancel()
                pendingSpeechJob = null
                tts?.stop()
            } else {
                applySpeechTuning()
            }
        }

    private var pendingSpeechJob: Job? = null

    private var tts: TtsBackend? = null

    init {
        val created = ttsFactory {
            if (tts == null) {
                readyBeforeInitFinished = true
            } else {
                handleTtsReady()
            }
        }
        tts = created
        if (readyBeforeInitFinished && created != null) {
            handleTtsReady()
        }
    }

    private fun handleTtsReady() {
        val engine = tts ?: return
        engine.configureDefaults()
        applySpeechTuning()
        isTtsReady = true
    }

    private fun applySpeechTuning() {
        val engine = tts ?: return
        when (voiceMode) {
            VoiceMode.GENTLE -> {
                engine.setSpeechRate(GENTLE_SPEECH_RATE)
                engine.setPitch(GENTLE_SPEECH_PITCH)
            }
            VoiceMode.NORMAL -> {
                engine.setSpeechRate(NORMAL_SPEECH_RATE)
                engine.setPitch(NORMAL_SPEECH_PITCH)
            }
            VoiceMode.OFF -> Unit
        }
    }

    /**
     * Plays a brief cheerful marimba chime (if enabled) followed immediately by
     * crisp spoken pronunciation of [text] (unless voice is off). Interrupts any
     * previous queued word so rapid toddler tapping always stays responsive and clear.
     */
    fun speakItem(text: String, noteIndex: Int = 0) {
        pendingSpeechJob?.cancel()
        if (soundEffectsEnabled) {
            onPlayMarimba(noteIndex)
        }
        if (voiceMode == VoiceMode.OFF) return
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
        if (voiceMode == VoiceMode.OFF) return
        speakNow(text)
    }

    fun playEffect(effect: SoundEffect) {
        if (soundEffectsEnabled) {
            onPlayEffect(effect)
        }
    }

    private fun speakNow(text: String) {
        val engine = tts ?: return
        if (!isTtsReady || voiceMode == VoiceMode.OFF) return
        applySpeechTuning()
        val id = "ollie_utt_${utteranceCounter.incrementAndGet()}"
        engine.speak(text, id)
    }

    fun release() {
        pendingSpeechJob?.cancel()
        scope.cancel()
        onReleaseSynth()
        tts?.shutdown()
        tts = null
    }

    companion object {
        const val GENTLE_SPEECH_RATE = 0.72f
        const val GENTLE_SPEECH_PITCH = 1.15f
        const val NORMAL_SPEECH_RATE = 1.05f
        const val NORMAL_SPEECH_PITCH = 0.96f
    }
}
