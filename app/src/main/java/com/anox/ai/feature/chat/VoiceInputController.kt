package com.anox.ai.feature.chat

import com.anox.ai.core.speech.SpeechInputService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Voice-to-text controller (requirements §14).
 *
 * Wraps [SpeechInputService] and exposes listening state to the Composer.
 * Recognised text is inserted into the draft for editing — never auto-sent.
 * The mic permission is requested only when the user invokes voice input.
 *
 * Partial results are exposed through [partial] so the UI can show
 * live transcription feedback. Final results are delivered via the
 * [onResult] callback passed to [startListening].
 */
@Singleton
class VoiceInputController @Inject constructor(
    private val speechService: SpeechInputService,
) {
    private val _listening = MutableStateFlow(false)
    val listening: StateFlow<Boolean> = _listening.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private val _partial = MutableStateFlow("")
    val partial: StateFlow<String> = _partial.asStateFlow()

    private var callback: ((String) -> Unit)? = null

    /** Whether voice input is available on this device. */
    val isAvailable: Boolean
        get() = speechService.isRecognitionAvailable

    /** Whether the mic permission has been granted. */
    val hasPermission: Boolean
        get() = speechService.hasMicPermission

    /**
     * Start listening. [onResult] receives the final recognised text.
     * Returns false if the service is unavailable or permission is denied.
     */
    fun startListening(onResult: (String) -> Unit): Boolean {
        log("startListening: available=$isAvailable, hasPermission=$hasPermission")
        if (!isAvailable) {
            _error.value = "not_available"
            return false
        }
        if (!hasPermission) {
            _error.value = "permission_required"
            return false
        }
        callback = onResult
        _error.value = null
        _partial.value = ""
        _listening.value = true
        val started = speechService.startListening(object : SpeechInputService.Callback {
            override fun onReady() {
                log("onReady")
            }

            override fun onListeningStarted() {
                log("onListeningStarted")
                _listening.value = true
            }

            override fun onListeningEnded() {
                log("onListeningEnded")
                // Stay in listening state until final result or error arrives.
            }

            override fun onPartialResult(text: String) {
                log("onPartialResult: length=${text.length}")
                _partial.value = text
            }

            override fun onResult(text: String) {
                log("onResult: length=${text.length}")
                _listening.value = false
                _partial.value = ""
                callback?.invoke(text)
                callback = null
            }

            override fun onError(error: SpeechInputService.SpeechError) {
                log("onError: $error")
                _listening.value = false
                _partial.value = ""
                callback = null
                _error.value = when (error) {
                    SpeechInputService.SpeechError.PERMISSION_DENIED -> "permission_denied"
                    SpeechInputService.SpeechError.UNAVAILABLE -> "not_available"
                    SpeechInputService.SpeechError.NO_MATCH -> "no_match"
                    SpeechInputService.SpeechError.TIMEOUT -> "timeout"
                    SpeechInputService.SpeechError.AUDIO_ERROR -> "audio_error"
                    SpeechInputService.SpeechError.CLIENT_ERROR -> "client_error"
                    SpeechInputService.SpeechError.NETWORK -> "network_error"
                    SpeechInputService.SpeechError.SERVER_ERROR -> "server_error"
                    SpeechInputService.SpeechError.BUSY -> "busy"
                    SpeechInputService.SpeechError.INIT_FAILED -> "init_failed"
                    SpeechInputService.SpeechError.UNKNOWN -> "error"
                }
            }
        })
        if (!started) {
            _listening.value = false
        }
        return started
    }

    /** Stop listening without cancelling the recognizer. */
    fun stopListening() {
        if (_listening.value) {
            speechService.stopListening()
        }
    }

    /** Cancel and release the recognizer. */
    fun cancel() {
        speechService.cancel()
        _listening.value = false
        _partial.value = ""
        callback = null
    }

    /** Release resources. Call when leaving the chat screen. */
    fun shutdown() {
        speechService.shutdown()
        _listening.value = false
        _partial.value = ""
        callback = null
    }

    /** Clear the current error state (e.g. after displaying it). */
    fun clearError() {
        _error.value = null
    }

    private fun log(message: String) {
        if (com.anox.ai.BuildConfig.DEBUG) {
            com.anox.ai.core.debug.CrashReporter.note("[VoiceInputController] $message")
        }
    }
}
