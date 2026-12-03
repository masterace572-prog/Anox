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
        return speechService.startListening(object : SpeechInputService.Callback {
            override fun onReady() {
                _listening.value = true
            }

            override fun onListeningStarted() {
                _listening.value = true
            }

            override fun onListeningEnded() {
                _listening.value = false
            }

            override fun onResult(text: String) {
                _listening.value = false
                callback?.invoke(text)
                callback = null
            }

            override fun onError(error: SpeechInputService.SpeechError) {
                _listening.value = false
                callback = null
                _error.value = when (error) {
                    SpeechInputService.SpeechError.PERMISSION_DENIED -> "permission_denied"
                    SpeechInputService.SpeechError.UNAVAILABLE -> "not_available"
                    else -> "error"
                }
            }
        })
    }

    /** Stop listening. */
    fun stopListening() {
        if (_listening.value) {
            speechService.stopListening()
        }
        _listening.value = false
        callback = null
    }

    /** Cancel and release. */
    fun cancel() {
        speechService.cancel()
        _listening.value = false
        callback = null
        _partial.value = ""
    }

    /** Clear the current error state (e.g. after displaying it). */
    fun clearError() {
        _error.value = null
    }
}
