package com.anox.ai.core.network

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ArenaErrorParserTest {

    @Test
    fun `401 maps to unauthorized with verified code`() {
        val error = ArenaErrorParser.parse(
            httpStatus = 401,
            body = Fixtures.ERROR_401,
            retryAfterHeader = null,
            traceIdHeader = null,
        )
        assertEquals(ArenaApiError.Kind.UNAUTHORIZED, error.kind)
        assertEquals("missing_or_invalid_bearer_token", error.code)
        assertEquals("req_401", error.traceId)
        assertEquals("Update your Arena API key", error.userFacingMessage())
        assertFalse(error.isRetryable)
    }

    @Test
    fun `402 billing refusal keeps billing url`() {
        val error = ArenaErrorParser.parse(402, Fixtures.ERROR_402, null, null)
        assertEquals(ArenaApiError.Kind.PAYMENT_REQUIRED, error.kind)
        assertEquals("paid_credits_required", error.code)
        assertEquals("https://platform.arena.ai/dashboard/billing", error.billingUrl)
        assertEquals("Insufficient Arena credits", error.userFacingMessage())
    }

    @Test
    fun `403 maps to forbidden`() {
        val error = ArenaErrorParser.parse(403, Fixtures.ERROR_403, null, null)
        assertEquals(ArenaApiError.Kind.FORBIDDEN, error.kind)
        assertEquals("Arena access restricted", error.userFacingMessage())
    }

    @Test
    fun `429 reads retry-after header and trace fallback`() {
        val error = ArenaErrorParser.parse(
            httpStatus = 429,
            body = Fixtures.ERROR_429,
            retryAfterHeader = "7",
            traceIdHeader = "req_header_trace",
        )
        assertEquals(ArenaApiError.Kind.RATE_LIMITED, error.kind)
        assertEquals(7L, error.retryAfterSeconds)
        assertEquals("req_429", error.traceId) // body trace_id wins over header
        assertEquals("Rate limit reached", error.userFacingMessage())
        assertTrue(error.isRetryable)
    }

    @Test
    fun `429 without body uses header trace`() {
        val error = ArenaErrorParser.parse(429, null, "2", "req_hdr")
        assertEquals(ArenaApiError.Kind.RATE_LIMITED, error.kind)
        assertEquals(2L, error.retryAfterSeconds)
        assertEquals("req_hdr", error.traceId)
    }

    @Test
    fun `5xx maps to server error and is retryable`() {
        val error = ArenaErrorParser.parse(503, Fixtures.ERROR_500, null, null)
        assertEquals(ArenaApiError.Kind.SERVER_ERROR, error.kind)
        assertEquals("upstream_error", error.code)
        assertEquals("Arena temporarily unavailable", error.userFacingMessage())
        assertTrue(error.isRetryable)
    }

    @Test
    fun `422 unprocessable keeps code`() {
        val error = ArenaErrorParser.parse(422, Fixtures.ERROR_422, null, null)
        assertEquals(ArenaApiError.Kind.UNPROCESSABLE, error.kind)
        assertEquals("billing_unbounded_request", error.code)
        assertEquals("Request or router configuration invalid", error.userFacingMessage())
    }

    @Test
    fun `full prd status table maps as specified`() {
        val cases = mapOf(
            400 to ArenaApiError.Kind.INVALID_REQUEST,
            401 to ArenaApiError.Kind.UNAUTHORIZED,
            402 to ArenaApiError.Kind.PAYMENT_REQUIRED,
            403 to ArenaApiError.Kind.FORBIDDEN,
            404 to ArenaApiError.Kind.NOT_FOUND,
            409 to ArenaApiError.Kind.CONFLICT,
            410 to ArenaApiError.Kind.NOT_FOUND,
            413 to ArenaApiError.Kind.PAYLOAD_TOO_LARGE,
            415 to ArenaApiError.Kind.UNSUPPORTED_MEDIA_TYPE,
            422 to ArenaApiError.Kind.UNPROCESSABLE,
            429 to ArenaApiError.Kind.RATE_LIMITED,
            500 to ArenaApiError.Kind.SERVER_ERROR,
            502 to ArenaApiError.Kind.SERVER_ERROR,
            504 to ArenaApiError.Kind.SERVER_ERROR,
        )
        for ((status, kind) in cases) {
            val error = ArenaErrorParser.parse(status, null, null, null)
            assertEquals("status $status", kind, error.kind)
        }
    }

    @Test
    fun `non-json error body still maps by status`() {
        val error = ArenaErrorParser.parse(502, "<html>bad gateway</html>", null, null)
        assertEquals(ArenaApiError.Kind.SERVER_ERROR, error.kind)
        assertNull(error.code)
        assertEquals("Arena temporarily unavailable", error.userFacingMessage())
    }

    @Test
    fun `code-only classification works for mid-stream errors`() {
        assertEquals(
            ArenaApiError.Kind.RATE_LIMITED,
            ArenaErrorParser.kindFrom(null, "rate_limit_exceeded"),
        )
        assertEquals(
            ArenaApiError.Kind.PAYMENT_REQUIRED,
            ArenaErrorParser.kindFrom(null, "insufficient_credits"),
        )
        assertEquals(
            ArenaApiError.Kind.UNAUTHORIZED,
            ArenaErrorParser.kindFrom(null, "invalid_or_inactive_api_key"),
        )
        assertEquals(ArenaApiError.Kind.UNKNOWN, ArenaErrorParser.kindFrom(null, "mystery"))
    }

    @Test
    fun `diagnostics exclude message and body content`() {
        val error = ArenaErrorParser.parse(401, Fixtures.ERROR_401, null, null)
        val diagnostics = error.diagnostics()
        assertTrue(diagnostics.contains("status=401"))
        assertTrue(diagnostics.contains("code=missing_or_invalid_bearer_token"))
        assertTrue(diagnostics.contains("trace=req_401"))
        assertFalse(diagnostics.contains("missing or invalid bearer token"))
        assertFalse(diagnostics.contains("Bearer"))
    }

    @Test
    fun `fromErrorBody builds mid-stream failure`() {
        val body = ArenaErrorBody(code = "upstream_error", message = "boom", traceId = "t1")
        val error = ArenaErrorParser.fromErrorBody(body)
        assertEquals(ArenaApiError.Kind.SERVER_ERROR, error.kind)
        assertEquals("t1", error.traceId)
    }
}
