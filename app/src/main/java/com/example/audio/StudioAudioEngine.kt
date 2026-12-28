package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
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
    ON,
    OFF,
    ;

    fun next(): VoiceMode = when (this) {
        ON -> OFF
        OFF -> ON
    }
}

/** The sound that follows a spoken item. */
sealed interface ItemSound {
    /** An id known to the single-slot animal sound player, animals and object sounds alike. */
    data class Animal(val id: String) : ItemSound
    data class Effect(val effect: SoundEffect) : ItemSound
    data object MarimbaRiff : ItemSound
}

internal interface TtsBackend {
    fun configureDefaults()
    fun activeLocale(): Locale = Locale.US
    fun setSpeechRate(speechRate: Float)
    fun setPitch(pitch: Float)
    fun speak(text: String, utteranceId: String)
    fun stop()
    fun shutdown()
    fun setOnUtteranceFinished(listener: (utteranceId: String) -> Unit) = Unit
}

private class AndroidTtsBackend(
    context: Context,
    onReady: () -> Unit,
) : TtsBackend {

    @Volatile
    private var onUtteranceFinished: ((String) -> Unit)? = null

    @Volatile
    private var selectedLocale: Locale = Locale.US

    private val engine: TextToSpeech = TextToSpeech(context.applicationContext) { status ->
        if (status == TextToSpeech.SUCCESS) {
            onReady()
        }
    }

    init {
        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) = Unit

            override fun onDone(utteranceId: String?) {
                if (utteranceId != null) {
                    onUtteranceFinished?.invoke(utteranceId)
                }
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                if (utteranceId != null) {
                    onUtteranceFinished?.invoke(utteranceId)
                }
            }

            override fun onError(utteranceId: String?, errorCode: Int) {
                if (utteranceId != null) {
                    onUtteranceFinished?.invoke(utteranceId)
                }
            }
        })
    }

    override fun activeLocale(): Locale = selectedLocale

    override fun configureDefaults() {
        val defaultLocale = Locale.getDefault()
        val voices = try {
            engine.voices
        } catch (_: RuntimeException) {
            null
        }
        val candidates = voices
            ?.mapNotNull { voice ->
                if (voice == null || voice.name == null || voice.locale == null) {
                    null
                } else {
                    TtsVoiceCandidate(
                        name = voice.name,
                        locale = voice.locale,
                        quality = voice.quality,
                        latency = voice.latency,
                        isNetworkConnectionRequired = voice.isNetworkConnectionRequired,
                        features = voice.features.orEmpty(),
                    )
                }
            }
            .orEmpty()

        val bestCandidate = selectBestOfflineVoice(
            candidates = candidates,
            preferredLocale = Locale.US,
            fallbackLocale = defaultLocale,
            notInstalledFeatureKey = TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED,
        )
        var voiceApplied = false
        if (bestCandidate != null) {
            val matchingVoice = voices?.firstOrNull { it != null && it.name == bestCandidate.name }
            if (matchingVoice != null) {
                val voiceResult = try {
                    engine.setVoice(matchingVoice)
                } catch (_: RuntimeException) {
                    TextToSpeech.ERROR
                }
                if (voiceResult == TextToSpeech.SUCCESS) {
                    selectedLocale = bestCandidate.locale
                    voiceApplied = true
                }
            }
        }
        if (!voiceApplied) {
            val usResult = engine.setLanguage(Locale.US)
            selectedLocale = if (
                usResult == TextToSpeech.LANG_MISSING_DATA ||
                usResult == TextToSpeech.LANG_NOT_SUPPORTED
            ) {
                engine.setLanguage(defaultLocale)
                defaultLocale
            } else {
                Locale.US
            }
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

    override fun setOnUtteranceFinished(listener: (utteranceId: String) -> Unit) {
        onUtteranceFinished = listener
    }
}

/**
 * Shared studio audio controller combining clear toddler-paced Text-to-Speech
 * with instant playful sound effects and offline animal sounds. Supports rapid
 * toddler tapping via QUEUE_FLUSH and cancels pending delayed audio on re-tap.
 */
class StudioAudioEngine internal constructor(
    private val onPlayMarimba: (noteIndex: Int) -> Unit,
    private val onPlayEffect: (SoundEffect) -> Unit,
    private val onReleaseSynth: () -> Unit,
    ttsFactory: (onReady: () -> Unit) -> TtsBackend?,
    dispatcher: CoroutineDispatcher = Dispatchers.Main.immediate,
    private val onPlayAnimalSound: (animalId: String) -> Unit = {},
    private val onStopAnimalSound: () -> Unit = {},
    private val onReleaseAnimalSounds: () -> Unit = {},
    private val onPlayDrum: (DrumInstrument) -> Unit = {},
) {
    constructor(context: Context) : this(
        synth = PlayfulSoundSynth(),
        animalSounds = AnimalSoundSynth(),
        appContext = context.applicationContext,
    )

    private constructor(
        synth: PlayfulSoundSynth,
        animalSounds: AnimalSoundBackend,
        appContext: Context,
    ) : this(
        onPlayMarimba = { noteIndex -> synth.playMarimbaNote(noteIndex) },
        onPlayEffect = { effect -> synth.playEffect(effect) },
        onReleaseSynth = { synth.release() },
        ttsFactory = { onReady -> AndroidTtsBackend(appContext, onReady) },
        onPlayAnimalSound = { animalId -> animalSounds.play(animalId) },
        onStopAnimalSound = { animalSounds.stop() },
        onReleaseAnimalSounds = { animalSounds.release() },
        onPlayDrum = { instrument -> synth.playDrum(instrument) },
    )

    private val scope = CoroutineScope(SupervisorJob() + dispatcher)
    private val utteranceCounter = AtomicInteger(0)
    private val animalLock = Any()

    @Volatile
    private var isTtsReady = false

    @Volatile
    private var readyBeforeInitFinished = false

    @Volatile
    var soundEffectsEnabled: Boolean = true
        set(value) {
            field = value
            if (!value) {
                cancelPendingAnimalSound()
                riffJob?.cancel()
            }
        }

    @Volatile
    var voiceMode: VoiceMode = VoiceMode.ON
        set(value) {
            field = value
            if (value == VoiceMode.OFF) {
                cancelPendingSpeech()
                tts?.stop()
            } else {
                applySpeechTuning()
            }
        }

    private var pendingSpeechJob: Job? = null
    private var pendingAnimalSoundJob: Job? = null
    private var pendingAnimalUtterance: Pair<String, ItemSound>? = null
    private var riffJob: Job? = null

    private var tts: TtsBackend? = null

    init {
        val created = ttsFactory {
            if (tts == null) {
                readyBeforeInitFinished = true
            } else {
                handleTtsReady()
            }
        }
        created?.setOnUtteranceFinished { utteranceId ->
            triggerPendingAnimalSound(utteranceId)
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
        if (voiceMode == VoiceMode.ON) {
            engine.setSpeechRate(DEFAULT_SPEECH_RATE)
            engine.setPitch(DEFAULT_SPEECH_PITCH)
        }
    }

    /**
     * Plays a brief cheerful marimba chime (if enabled) followed immediately by
     * crisp spoken pronunciation of [text] (unless voice is off). Interrupts any
     * previous queued word or animal sound so rapid toddler tapping stays clear.
     */
    fun speakItem(text: String, noteIndex: Int = 0) {
        cancelPendingAudio()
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
        cancelPendingAudio()
        if (voiceMode == VoiceMode.OFF) return
        speakNow(text)
    }

    /**
     * Plays a pure C-major pentatonic marimba note with zero TTS chatter.
     */
    fun playNote(noteIndex: Int) {
        if (soundEffectsEnabled) {
            onPlayMarimba(noteIndex)
        }
    }

    /**
     * Speaks [text] (when voice is enabled) and plays the matching animal sound
     * (when sound effects are enabled). Cancels any queued speech or delayed/active
     * animal sound from earlier taps so rapid toddler tapping never piles up.
     */
    fun speakAnimal(animalId: String, text: String) {
        speakItemWithSound(text, ItemSound.Animal(animalId))
    }

    /** [speakAnimal] generalized to any [ItemSound]: speech first, then the sound. */
    fun speakItemWithSound(text: String, sound: ItemSound) {
        cancelPendingAudio()
        when {
            voiceMode == VoiceMode.OFF -> {
                if (soundEffectsEnabled) {
                    playItemSound(sound)
                }
            }
            !soundEffectsEnabled -> {
                speakNow(text)
            }
            !isTtsReady -> {
                playItemSound(sound)
            }
            else -> {
                val utteranceId = speakNow(text)
                if (utteranceId == null) {
                    playItemSound(sound)
                    return
                }
                synchronized(animalLock) {
                    pendingAnimalUtterance = utteranceId to sound
                    pendingAnimalSoundJob = scope.launch {
                        delay(ANIMAL_SOUND_FALLBACK_MS)
                        triggerPendingAnimalSound(utteranceId)
                    }
                }
            }
        }
    }

    private fun playItemSound(sound: ItemSound) {
        when (sound) {
            is ItemSound.Animal -> onPlayAnimalSound(sound.id)
            is ItemSound.Effect -> onPlayEffect(sound.effect)
            ItemSound.MarimbaRiff -> {
                riffJob?.cancel()
                riffJob = scope.launch {
                    for (note in 0..4) {
                        if (!soundEffectsEnabled) break
                        onPlayMarimba(note)
                        delay(RIFF_NOTE_GAP_MS)
                    }
                }
            }
        }
    }

    fun playEffect(effect: SoundEffect) {
        if (soundEffectsEnabled) {
            onPlayEffect(effect)
        }
    }

    /**
     * Plays a warm offline percussion instrument with zero TTS chatter.
     */
    fun playDrum(instrument: DrumInstrument) {
        if (soundEffectsEnabled) {
            onPlayDrum(instrument)
        }
    }

    private fun cancelPendingSpeech() {
        pendingSpeechJob?.cancel()
        pendingSpeechJob = null
        synchronized(animalLock) {
            pendingAnimalSoundJob?.cancel()
            pendingAnimalSoundJob = null
            pendingAnimalUtterance = null
        }
    }

    private fun cancelPendingAnimalSound() {
        synchronized(animalLock) {
            pendingAnimalSoundJob?.cancel()
            pendingAnimalSoundJob = null
            pendingAnimalUtterance = null
        }
        onStopAnimalSound()
    }

    private fun cancelPendingAudio() {
        cancelPendingSpeech()
        riffJob?.cancel()
        onStopAnimalSound()
    }

    private fun triggerPendingAnimalSound(utteranceId: String) {
        val soundToPlay = synchronized(animalLock) {
            val pending = pendingAnimalUtterance ?: return
            if (pending.first != utteranceId) return
            pendingAnimalUtterance = null
            pendingAnimalSoundJob?.cancel()
            pendingAnimalSoundJob = null
            pending.second
        }
        if (soundEffectsEnabled) {
            playItemSound(soundToPlay)
        }
    }

    private fun speakNow(text: String): String? {
        val engine = tts ?: return null
        if (!isTtsReady || voiceMode == VoiceMode.OFF) return null
        applySpeechTuning()
        val spokenText = SpeechPronunciation.resolve(text, engine.activeLocale())
        val id = "ollie_utt_${utteranceCounter.incrementAndGet()}"
        engine.speak(spokenText, id)
        return id
    }

    fun release() {
        cancelPendingAudio()
        scope.cancel()
        onReleaseSynth()
        onReleaseAnimalSounds()
        tts?.shutdown()
        tts = null
    }

    companion object {
        const val DEFAULT_SPEECH_RATE = 1.0f
        const val DEFAULT_SPEECH_PITCH = 1.0f
        const val ANIMAL_SOUND_FALLBACK_MS = 2000L
        private const val RIFF_NOTE_GAP_MS = 110L
    }
}
