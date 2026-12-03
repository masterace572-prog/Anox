package com.anox.ai.core.speech

import android.app.Activity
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
 */
class SpeechInputService(private val context: Context) {

    private var recognizer: android.speech.SpeechRecognizer? = null
    private var active = false
    private var callback: Callback? = null

    /** Whether a recognition service is available on this device. */
    val isRecognitionAvailable: Boolean
        get() = android.speech.SpeechRecognizer.isRecognitionAvailable(context)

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
        if (!isRecognitionAvailable) {
            callback.onError(SpeechError.UNAVAILABLE)
            return false
        }
        if (!hasMicPermission) {
            callback.onError(SpeechError.PERMISSION_DENIED)
            return false
        }
        stopListening()
        recognizer = android.speech.SpeechRecognizer.createSpeechRecognizer(context)
        this.callback = callback
        active = true
        recognizer?.setRecognitionListener(object : android.speech.RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                callback.onReady()
            }

            override fun onBeginningOfSpeech() {
                callback.onListeningStarted()
            }

            override fun onRmsChanged(rms: Float) {}

            override fun onBufferReceived(buffer: ByteArray?) {}

            override fun onEndOfSpeech() {
                callback.onListeningEnded()
            }

            override fun onError(error: Int) {
                active = false
                callback.onError(mapError(error))
            }

            override fun onResults(bundle: Bundle?) {
                active = false
                val matches = bundle?.getStringArrayList(
                    android.speech.SpeechRecognizer.RESULTS_RECOGNITION,
                ) ?: emptyList()
                val text = matches.firstOrNull().orEmpty()
                callback.onResult(text)
            }

            override fun onPartialResults(partialResults: Bundle?) {}

            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        recognizer?.startListening(createRecognitionIntent())
        return true
    }

    /** Stop any active recognition session. */
    fun stopListening() {
        if (!active) return
        runCatching { recognizer?.stopListening() }
        active = false
        callback = null
    }

    /** Cancel and release the recognizer. */
    fun cancel() {
        runCatching { recognizer?.cancel() }
        active = false
        callback = null
        recognizer = null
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
        android.speech.SpeechRecognizer.ERROR_NOT_READY -> SpeechError.UNAVAILABLE
        android.speech.SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> SpeechError.BUSY
        else -> SpeechError.UNKNOWN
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
        data object UNKNOWN : SpeechError
    }

    /** Callback for recognition lifecycle events. */
    interface Callback {
        fun onReady()
        fun onListeningStarted()
        fun onListeningEnded()
        fun onResult(text: String)
        fun onError(error: SpeechError)
    }

    companion object {
        /**
         * Builds the Intent the user can launch to grant mic permission.
         * The caller must use startActivityForResult / ActivityResultContracts.
         */
        fun createPermissionIntent(context: Context): Intent {
            val activity = context as? Activity
            if (activity != null) {
                return Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.fromParts("package", context.packageName, null)
                }
            }
            return Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
            }
        }
    }
}
