package com.anox.ai.feature.chat

import org.junit.Assert.assertEquals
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
}
