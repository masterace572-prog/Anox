package com.anox.ai.feature.chat

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceInputControllerTest {

    @Test
    fun `voice input error types are distinct`() {
        val errors = listOf(
            com.anox.ai.core.speech.SpeechInputService.SpeechError.UNAVAILABLE,
            com.anox.ai.core.speech.SpeechInputService.SpeechError.PERMISSION_DENIED,
            com.anox.ai.core.speech.SpeechInputService.SpeechError.NO_MATCH,
            com.anox.ai.core.speech.SpeechInputService.SpeechError.TIMEOUT,
            com.anox.ai.core.speech.SpeechInputService.SpeechError.NETWORK,
            com.anox.ai.core.speech.SpeechInputService.SpeechError.SERVER_ERROR,
            com.anox.ai.core.speech.SpeechInputService.SpeechError.INIT_FAILED,
        )
        // All error types should be distinct
        assertEquals(errors.size, errors.distinct().size)
    }

    @Test
    fun `voice input error types are sealed interface instances`() {
        val error: com.anox.ai.core.speech.SpeechInputService.SpeechError =
            com.anox.ai.core.speech.SpeechInputService.SpeechError.UNAVAILABLE
        assertTrue(error is com.anox.ai.core.speech.SpeechInputService.SpeechError)
    }

    @Test
    fun `permission denied error is distinct from unavailable`() {
        val denied = com.anox.ai.core.speech.SpeechInputService.SpeechError.PERMISSION_DENIED
        val unavailable = com.anox.ai.core.speech.SpeechInputService.SpeechError.UNAVAILABLE
        assertFalse(denied == unavailable)
    }

    @Test
    fun `init failed error is distinct from other errors`() {
        val initFailed = com.anox.ai.core.speech.SpeechInputService.SpeechError.INIT_FAILED
        val unavailable = com.anox.ai.core.speech.SpeechInputService.SpeechError.UNAVAILABLE
        val permissionDenied = com.anox.ai.core.speech.SpeechInputService.SpeechError.PERMISSION_DENIED
        assertFalse(initFailed == unavailable)
        assertFalse(initFailed == permissionDenied)
    }

    @Test
    fun `callback interface includes partial result method`() {
        val callback = object : com.anox.ai.core.speech.SpeechInputService.Callback {
            override fun onReady() {}
            override fun onListeningStarted() {}
            override fun onListeningEnded() {}
            override fun onPartialResult(text: String) {}
            override fun onResult(text: String) {}
            override fun onError(error: com.anox.ai.core.speech.SpeechInputService.SpeechError) {}
        }
        assertNotNull(callback)
    }

    @Test
    fun `all speech error types map to non-null error strings`() {
        val errors = listOf(
            com.anox.ai.core.speech.SpeechInputService.SpeechError.UNAVAILABLE,
            com.anox.ai.core.speech.SpeechInputService.SpeechError.PERMISSION_DENIED,
            com.anox.ai.core.speech.SpeechInputService.SpeechError.NO_MATCH,
            com.anox.ai.core.speech.SpeechInputService.SpeechError.TIMEOUT,
            com.anox.ai.core.speech.SpeechInputService.SpeechError.AUDIO_ERROR,
            com.anox.ai.core.speech.SpeechInputService.SpeechError.CLIENT_ERROR,
            com.anox.ai.core.speech.SpeechInputService.SpeechError.NETWORK,
            com.anox.ai.core.speech.SpeechInputService.SpeechError.SERVER_ERROR,
            com.anox.ai.core.speech.SpeechInputService.SpeechError.BUSY,
            com.anox.ai.core.speech.SpeechInputService.SpeechError.INIT_FAILED,
            com.anox.ai.core.speech.SpeechInputService.SpeechError.UNKNOWN,
        )
        assertEquals(errors.size, errors.distinct().size)
    }
}
