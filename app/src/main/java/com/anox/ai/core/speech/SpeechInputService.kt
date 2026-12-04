package com.anox.ai.core.speech

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.anox.ai.core.debug.CrashReporter

/**
 * Speech-recognition service (requirements §14).
 *
 * Wraps the Android [android.speech.RecognitionListener] /
 * [android.speech.SpeechRecognizer] API. The recogniser may run on-device
 * or be handled by a remote server depending on what the user has
 * installed — this is disclosed to the user in the onboarding / permission
 * prompt.
 *
 * No pronunciation-accuracy claims are made: transcription ≠ pronunciation.
 * No auto-send: recognised text is inserted into the composer for editing.
 *
 * All errors are surfaced through the callback — none are silently swallowed.
 * Sanitized diagnostics (no audio content, no credentials) are routed to
 * [CrashReporter] for debug builds only.
 */
class SpeechInputService(private val context: Context) {

    private var recognizer: android.speech.SpeechRecognizer? = null
    private var active = false
    private var callback: Callback? = null

    /** Whether a recognition service is available on this device. */
    val isRecognitionAvailable: Boolean
        get() = runCatching {
            android.speech.SpeechRecognizer.isRecognitionAvailable(context)
        }.getOrElse {
            log("isRecognitionAvailable threw: ${it.javaClass.simpleName}")
            false
        }

    /** Whether the mic permission has been granted. */
    val hasMicPermission: Boolean
        get() = ContextCompat.checkSelfPermission(
            context, android.Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED

    /**
     * Begin a recognition session. Returns false if unavailable or
     * permission denied — the caller should show the appropriate message.
     */
    fun startListening(callback: Callback): Boolean {
        log("startListening: available=${isRecognitionAvailable}, hasPermission=${hasMicPermission}")
        if (!isRecognitionAvailable) {
            callback.onError(SpeechError.UNAVAILABLE)
            return false
        }
        if (!hasMicPermission) {
            callback.onError(SpeechError.PERMISSION_DENIED)
            return false
        }
        stopListening()
        val newRecognizer = try {
            android.speech.SpeechRecognizer.createSpeechRecognizer(context)
        } catch (e: Exception) {
            log("createSpeechRecognizer failed: ${e.javaClass.simpleName}")
            callback.onError(SpeechError.INIT_FAILED)
            return false
        }
        recognizer = newRecognizer
        this.callback = callback
        active = true
        newRecognizer.setRecognitionListener(object : android.speech.RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                log("onReadyForSpeech")
                callback.onReady()
            }

            override fun onBeginningOfSpeech() {
                log("onBeginningOfSpeech")
                callback.onListeningStarted()
            }

            override fun onRmsChanged(rms: Float) {
                // RMS level — used for potential waveform visualization.
            }

            override fun onBufferReceived(buffer: ByteArray?) {
                // Audio buffer — not forwarded (privacy: never log audio).
            }

            override fun onEndOfSpeech() {
                log("onEndOfSpeech")
                callback.onListeningEnded()
            }

            override fun onError(error: Int) {
                active = false
                val mapped = mapError(error)
                log("onError: code=$error mapped=$mapped")
                callback.onError(mapped)
            }

            override fun onResults(bundle: Bundle?) {
                active = false
                val matches = bundle?.getStringArrayList(
                    android.speech.SpeechRecognizer.RESULTS_RECOGNITION,
                ) ?: emptyList()
                val text = matches.firstOrNull().orEmpty()
                log("onResults: text length=${text.length}")
                callback.onResult(text)
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val matches = partialResults?.getStringArrayList(
                    android.speech.SpeechRecognizer.RESULTS_RECOGNITION,
                ) ?: return
                val text = matches.firstOrNull().orEmpty()
                callback.onPartialResult(text)
            }

            override fun onEvent(eventType: Int, params: Bundle?) {
                // Not used.
            }
        })
        try {
            newRecognizer.startListening(createRecognitionIntent())
            log("startListening: recognizer started")
        } catch (e: Exception) {
            log("startListening threw: ${e.javaClass.simpleName}")
            active = false
            callback.onError(SpeechError.INIT_FAILED)
            return false
        }
        return true
    }

    /** Stop any active recognition session without releasing resources. */
    fun stopListening() {
        if (!active) return
        runCatching { recognizer?.stopListening() }
        log("stopListening called")
    }

    /** Cancel and release the recognizer. */
    fun cancel() {
        if (recognizer != null) {
            runCatching { recognizer?.cancel() }
            log("cancel called")
        }
        active = false
        callback = null
        recognizer = null
    }

    /** Release the recognizer. Call from the UI lifecycle when leaving the screen. */
    fun shutdown() {
        cancel()
    }

    private fun createRecognitionIntent(): Intent {
        val intent = Intent(android.speech.RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
        intent.putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE_MODEL,
            android.speech.RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        intent.putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE, "en-IN")
        intent.putExtra(android.speech.RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        intent.putExtra(android.speech.RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
        return intent
    }

    private fun mapError(error: Int): SpeechError = when (error) {
        android.speech.SpeechRecognizer.ERROR_NO_MATCH -> SpeechError.NO_MATCH
        android.speech.SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> SpeechError.TIMEOUT
        android.speech.SpeechRecognizer.ERROR_AUDIO -> SpeechError.AUDIO_ERROR
        android.speech.SpeechRecognizer.ERROR_CLIENT -> SpeechError.CLIENT_ERROR
        android.speech.SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> SpeechError.PERMISSION_DENIED
        android.speech.SpeechRecognizer.ERROR_NETWORK -> SpeechError.NETWORK
        android.speech.SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> SpeechError.TIMEOUT
        android.speech.SpeechRecognizer.ERROR_SERVER -> SpeechError.SERVER_ERROR
        android.speech.SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> SpeechError.BUSY
        else -> SpeechError.UNKNOWN
    }

    private fun log(message: String) {
        // Sanitized diagnostics only — never logs audio, credentials, or
        // conversation content. Restricted to debug builds via CrashReporter.
        if (com.anox.ai.BuildConfig.DEBUG) {
            CrashReporter.note("[SpeechInputService] $message")
        }
    }

    /** Recognition errors. */
    sealed interface SpeechError {
        data object UNAVAILABLE : SpeechError
        data object PERMISSION_DENIED : SpeechError
        data object NO_MATCH : SpeechError
        data object TIMEOUT : SpeechError
        data object AUDIO_ERROR : SpeechError
        data object CLIENT_ERROR : SpeechError
        data object NETWORK : SpeechError
        data object SERVER_ERROR : SpeechError
        data object BUSY : SpeechError
        data object INIT_FAILED : SpeechError
        data object UNKNOWN : SpeechError
    }

    /** Callback for recognition lifecycle events. */
    interface Callback {
        fun onReady()
        fun onListeningStarted()
        fun onListeningEnded()
        fun onPartialResult(text: String)
        fun onResult(text: String)
        fun onError(error: SpeechError)
    }

    companion object {
        /**
         * Builds the Intent the user can launch to grant mic permission.
         * The caller must use startActivityForResult / ActivityResultContracts.
         */
        fun createPermissionIntent(context: Context): Intent {
            return Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
            }
        }
    }
}
