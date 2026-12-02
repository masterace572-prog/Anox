package com.anox.ai.core.network

/**
 * Classified Arena API / transport failure (PRD 16, 16.5).
 *
 * Arena returns a documented error envelope:
 * `{ "error": { "code", "message", "type", "trace_id", ... } }`
 * (platform.arena.ai/docs/errors). Anox always parses `error.code` instead of
 * relying exclusively on HTTP status, and keeps only limited non-sensitive
 * diagnostics (status, code, trace id, timestamp) — never prompts, document
 * contents or credentials.
 */
data class ArenaApiError(
    val kind: Kind,
    val httpStatus: Int? = null,
    val code: String? = null,
    val message: String? = null,
    val type: String? = null,
    val traceId: String? = null,
    val retryAfterSeconds: Long? = null,
    val billingUrl: String? = null,
    val timestampMillis: Long = System.currentTimeMillis(),
) {

    enum class Kind {
        INVALID_REQUEST,
        UNAUTHORIZED,
        PAYMENT_REQUIRED,
        FORBIDDEN,
        NOT_FOUND,
        CONFLICT,
        PAYLOAD_TOO_LARGE,
        UNSUPPORTED_MEDIA_TYPE,
        UNPROCESSABLE,
        RATE_LIMITED,
        SERVER_ERROR,
        NETWORK,
        STREAM_INTERRUPTED,
        MALFORMED_STREAM,
        UNKNOWN,
    }

    /**
     * Retry guidance (PRD 16.3 / Arena docs): 429 and 5xx are retryable with
     * bounded backoff; 400/401/402/403/422 are not — fix the request or key.
     */
    val isRetryable: Boolean
        get() = kind == Kind.RATE_LIMITED || kind == Kind.SERVER_ERROR || kind == Kind.NETWORK

    /** Localized-ready user-facing copy derived from PRD 16.2. */
    fun userFacingMessage(): String = when (kind) {
        Kind.INVALID_REQUEST -> "Request could not be processed"
        Kind.UNAUTHORIZED -> "Update your Arena API key"
        Kind.PAYMENT_REQUIRED -> "Insufficient Arena credits"
        Kind.FORBIDDEN -> "Arena access restricted"
        Kind.NOT_FOUND -> "API endpoint unavailable"
        Kind.CONFLICT -> "Request already processing"
        Kind.PAYLOAD_TOO_LARGE -> "Document or request too large"
        Kind.UNSUPPORTED_MEDIA_TYPE -> "Unsupported request format"
        Kind.UNPROCESSABLE -> "Request or router configuration invalid"
        Kind.RATE_LIMITED -> "Rate limit reached"
        Kind.SERVER_ERROR -> "Arena temporarily unavailable"
        Kind.NETWORK -> "You're offline"
        Kind.STREAM_INTERRUPTED -> "Response interrupted"
        Kind.MALFORMED_STREAM -> "Arena temporarily unavailable"
        Kind.UNKNOWN -> "Something went wrong. Please try again."
    }

    /**
     * Non-sensitive diagnostics string for the "Copy error details" action
     * (PRD 16.5). Never includes API keys, prompts or attachment contents.
     */
    fun diagnostics(): String = buildString {
        append("timestamp=").append(timestampMillis)
        append(" status=").append(httpStatus ?: "-")
        append(" code=").append(code ?: "-")
        append(" kind=").append(kind.name)
        append(" trace=").append(traceId ?: "-")
        if (retryAfterSeconds != null) append(" retryAfter=").append(retryAfterSeconds)
    }

    companion object {

        /** Local condition: no configured API key (never sent to the network). */
        fun missingApiKey(timestampMillis: Long = System.currentTimeMillis()) = ArenaApiError(
            kind = Kind.UNAUTHORIZED,
            code = "missing_api_key",
            message = "No Arena API key is configured",
            timestampMillis = timestampMillis,
        )

        /** Transport-level failure before any response arrived. */
        fun network(causeMessage: String?, timestampMillis: Long = System.currentTimeMillis()) =
            ArenaApiError(
                kind = Kind.NETWORK,
                code = "network_error",
                message = causeMessage,
                timestampMillis = timestampMillis,
            )
    }
}

/**
 * Maps Arena HTTP responses and `error.code` values to [ArenaApiError].
 *
 * Status table verified against https://platform.arena.ai/docs/errors.
 */
object ArenaErrorParser {

    fun parse(
        httpStatus: Int,
        body: String?,
        retryAfterHeader: String?,
        traceIdHeader: String?,
        timestampMillis: Long = System.currentTimeMillis(),
    ): ArenaApiError {
        val envelope = decodeEnvelope(body)
        val error = envelope?.error
        val retryAfter = retryAfterHeader?.trim()?.toLongOrNull()
        val traceId = error?.traceId ?: traceIdHeader?.takeIf { it.isNotBlank() }
        return ArenaApiError(
            kind = kindFrom(httpStatus, error?.code),
            httpStatus = httpStatus,
            code = error?.code,
            message = error?.message,
            type = error?.type,
            traceId = traceId,
            retryAfterSeconds = retryAfter,
            billingUrl = error?.billingUrl,
            timestampMillis = timestampMillis,
        )
    }

    /** Builds an error from a mid-stream `{"error": ...}` payload (HTTP 200). */
    fun fromErrorBody(body: ArenaErrorBody, timestampMillis: Long = System.currentTimeMillis()) =
        ArenaApiError(
            kind = kindFrom(null, body.code),
            code = body.code,
            message = body.message,
            type = body.type,
            traceId = body.traceId,
            billingUrl = body.billingUrl,
            timestampMillis = timestampMillis,
        )

    /** HTTP status is primary; `error.code` refines ambiguous statuses. */
    fun kindFrom(httpStatus: Int?, code: String?): ArenaApiError.Kind {
        val byStatus = httpStatus?.let { status ->
            when (status) {
                400 -> ArenaApiError.Kind.INVALID_REQUEST
                401 -> ArenaApiError.Kind.UNAUTHORIZED
                402 -> ArenaApiError.Kind.PAYMENT_REQUIRED
                403 -> ArenaApiError.Kind.FORBIDDEN
                404, 410 -> ArenaApiError.Kind.NOT_FOUND
                409 -> ArenaApiError.Kind.CONFLICT
                413 -> ArenaApiError.Kind.PAYLOAD_TOO_LARGE
                415 -> ArenaApiError.Kind.UNSUPPORTED_MEDIA_TYPE
                422 -> ArenaApiError.Kind.UNPROCESSABLE
                429 -> ArenaApiError.Kind.RATE_LIMITED
                in 500..599 -> ArenaApiError.Kind.SERVER_ERROR
                else -> null
            }
        }
        if (byStatus != null) return byStatus

        val byCode = when (code) {
            "invalid_request", "invalid_json", "missing_model", "unsupported_model",
            "model_fallback_not_supported",
            -> ArenaApiError.Kind.INVALID_REQUEST

            "missing_or_invalid_bearer_token", "invalid_or_inactive_api_key" ->
                ArenaApiError.Kind.UNAUTHORIZED

            "paid_credits_required", "out_of_credits",
            "insufficient_credits_for_request", "insufficient_credits",
            -> ArenaApiError.Kind.PAYMENT_REQUIRED

            "organization_denied", "organization_model_restricted",
            "organization_client_restricted",
            -> ArenaApiError.Kind.FORBIDDEN

            "api_path_not_found", "api_route_retired" -> ArenaApiError.Kind.NOT_FOUND
            "duplicate_request_id" -> ArenaApiError.Kind.CONFLICT
            "request_body_too_large" -> ArenaApiError.Kind.PAYLOAD_TOO_LARGE
            "unsupported_content_type" -> ArenaApiError.Kind.UNSUPPORTED_MEDIA_TYPE
            "model_not_allowed", "billing_unbounded_request" -> ArenaApiError.Kind.UNPROCESSABLE
            "rate_limit_exceeded" -> ArenaApiError.Kind.RATE_LIMITED

            "upstream_error", "billing_unavailable_provider", "admission_check_failed",
            "auth_backend_unavailable",
            -> ArenaApiError.Kind.SERVER_ERROR

            "missing_api_key" -> ArenaApiError.Kind.UNAUTHORIZED
            "network_error" -> ArenaApiError.Kind.NETWORK
            else -> null
        }
        return byCode ?: ArenaApiError.Kind.UNKNOWN
    }

    private fun decodeEnvelope(body: String?): ErrorEnvelope? {
        if (body.isNullOrBlank()) return null
        return try {
            ArenaJson.default.decodeFromString(ErrorEnvelope.serializer(), body)
        } catch (_: Exception) {
            null
        }
    }
}
