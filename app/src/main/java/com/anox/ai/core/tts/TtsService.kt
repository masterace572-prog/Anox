package com.anox.ai.core.tts

import android.content.Context
import android.speech.tts.TextToSpeech
import com.anox.ai.core.debug.CrashReporter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

/** Playback speed options (requirements §14). */
enum class TtsSpeed(val label: String) {
    SLOW("Slow"),
    NORMAL("Normal"),
    FAST("Fast"),
}

/** Voice preference for pronunciation (requirements §14). */
enum class TtsVoice(val label: String) {
    AUTO("Automatic"),
    INDIA("India"),
    UK("United Kingdom"),
    US("United States"),
}

/**
 * TTS settings persisted to DataStore (requirements §14, §18).
 */
data class TtsSettings(
    val voice: TtsVoice = TtsVoice.AUTO,
    val speed: TtsSpeed = TtsSpeed.NORMAL,
)

/**
 * Text-to-speech service (requirements §14).
 *
 * Uses the platform [TextToSpeech] engine with offline-preferred voices.
 * Never claims pronunciation accuracy; only reads AI responses aloud.
 * No paid voice API is used.
 *
 * Lifecycle: initialised once, [shutdown] called from Application.onTerminate
 * or when the process is destroyed. Playback stops on [stopSpeak].
 */
class TtsService(context: Context) {

    private val appContext = context.applicationContext
    private var tts: TextToSpeech? = null
    private var initialised = false
    private var engineAvailable = false

    private val _status = MutableStateFlow<TtsStatus>(TtsStatus.UNAVAILABLE)
    val status: StateFlow<TtsStatus> = _status.asStateFlow()

    private val _speakingId = MutableStateFlow<String?>(null)
    val speakingId: StateFlow<String?> = _speakingId.asStateFlow()

    /**
     * Lazily initialise the TTS engine. Safe to call repeatedly; the second
     * call returns immediately once [initialised] is true.
     */
    @Synchronized
    fun ensureInitialized() {
        if (initialised) return
        initialised = true
        tts = TextToSpeech(appContext) { statusCode ->
            when (statusCode) {
                TextToSpeech.SUCCESS -> {
                    engineAvailable = tts?.setLanguage(Locale.ENGLISH) == TextToSpeech.LANG_AVAILABLE
                    if (!engineAvailable) {
                        _status.value = TtsStatus.VOICE_UNAVAILABLE
                    } else {
                        _status.value = TtsStatus.READY
                    }
                }
                TextToSpeech.ERROR -> {
                    engineAvailable = false
                    _status.value = TtsStatus.UNAVAILABLE
                }
            }
        }
    }

    /**
     * Speak [text] for the given [messageId]. Stops any current playback
     * first. Returns true if playback started.
     */
    fun speak(text: String, messageId: String, speed: TtsSpeed, voice: TtsVoice): Boolean {
        ensureInitialized()
        if (!engineAvailable) {
            _status.value = TtsStatus.VOICE_UNAVAILABLE
            return false
        }
        val t = tts ?: return false
        t.stop()
        _speakingId.value = messageId
        val queueMode = TextToSpeech.QUEUE_FLUSH
        val speedFactor = when (speed) {
            TtsSpeed.SLOW -> 0.6f
            TtsSpeed.NORMAL -> 1.0f
            TtsSpeed.FAST -> 1.5f
        }
        return runCatching {
            t.setLanguage(resolveLocale(voice))
            t.setSpeechRate(speedFactor)
            t.speak(text, queueMode, null, messageId)
        }.isSuccess
    }

    /** Stop current playback (requirements §14: stop when switching conversations). */
    fun stopSpeak() {
        ensureInitialized()
        tts?.stop()
        _speakingId.value = null
    }

    /** Release the engine (call from Application.onTerminate). */
    fun shutdown() {
        stopSpeak()
        runCatching { tts?.shutdown() }
        tts = null
        initialised = false
        engineAvailable = false
        _status.value = TtsStatus.UNAVAILABLE
        CrashReporter.note("tts.shutdown")
    }

    private fun resolveLocale(voice: TtsVoice): Locale = when (voice) {
        TtsVoice.INDIA -> Locale("en", "IN")
        TtsVoice.UK -> Locale("en", "GB")
        TtsVoice.US -> Locale("en", "US")
        TtsVoice.AUTO -> Locale.ENGLISH
    }

    /** TTS engine status. */
    sealed interface TtsStatus {
        /** Engine not yet initialised. */
        data object UNINITIALIZED : TtsStatus
        /** Engine initialised and English voice available. */
        data object READY : TtsStatus
        /** Engine installed but requested/English voice unavailable. */
        data object VOICE_UNAVAILABLE : TtsStatus
        /** No TTS engine on this device. */
        data object UNAVAILABLE : TtsStatus
    }
}
