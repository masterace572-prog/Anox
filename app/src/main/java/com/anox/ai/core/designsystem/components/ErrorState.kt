package com.anox.ai.core.designsystem.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.anox.ai.R
import com.anox.ai.core.designsystem.theme.AnoxTypography
import com.anox.ai.core.designsystem.theme.LocalAnoxPalette

/**
 * Canonical error taxonomy (PRD 11). Every failure in the app maps to one
 * of these kinds so copy, icon and recovery action stay consistent.
 */
enum class AnoxErrorKind {
    NO_INTERNET,
    INTERRUPTED,
    INVALID_API_KEY,
    INSUFFICIENT_CREDITS,
    RATE_LIMITED,
    SERVER_UNAVAILABLE,
    DOC_UNSUPPORTED,
    DOC_TOO_LARGE,
    DOC_EXTRACTION_FAILED,
    GENERIC,
}

/** Resolved copy + icon for an [AnoxErrorKind] (strings.xml is source of truth). */
data class AnoxErrorSpec(
    val title: String,
    val description: String,
    val iconRes: Int,
    val lottieRes: Int? = null,
    val primaryAction: String? = null,
)

@Composable
fun rememberErrorSpec(kind: AnoxErrorKind, rateLimitSeconds: Int = 0): AnoxErrorSpec {
    return when (kind) {
        AnoxErrorKind.NO_INTERNET -> AnoxErrorSpec(
            title = stringResource(R.string.error_no_internet_title),
            description = stringResource(R.string.error_no_internet_desc),
            iconRes = R.drawable.ic_wifi_off,
            primaryAction = stringResource(R.string.state_action_try_again),
        )
        AnoxErrorKind.INTERRUPTED -> AnoxErrorSpec(
            title = stringResource(R.string.error_interrupted_title),
            description = stringResource(R.string.error_interrupted_desc),
            iconRes = R.drawable.ic_refresh,
            lottieRes = R.raw.anox_connection_lost,
            primaryAction = stringResource(R.string.action_retry),
        )
        AnoxErrorKind.INVALID_API_KEY -> AnoxErrorSpec(
            title = stringResource(R.string.error_invalid_key_title),
            description = stringResource(R.string.error_invalid_key_desc),
            iconRes = R.drawable.ic_key,
            primaryAction = stringResource(R.string.error_update_key),
        )
        AnoxErrorKind.INSUFFICIENT_CREDITS -> AnoxErrorSpec(
            title = stringResource(R.string.error_credits_title),
            description = stringResource(R.string.error_credits_desc),
            iconRes = R.drawable.ic_dollar,
        )
        AnoxErrorKind.RATE_LIMITED -> AnoxErrorSpec(
            title = stringResource(R.string.error_rate_title),
            description = stringResource(R.string.error_rate_desc, rateLimitSeconds),
            iconRes = R.drawable.ic_clock,
            primaryAction = if (rateLimitSeconds <= 0) {
                stringResource(R.string.error_rate_now)
            } else {
                null
            },
        )
        AnoxErrorKind.SERVER_UNAVAILABLE -> AnoxErrorSpec(
            title = stringResource(R.string.error_server_title),
            description = stringResource(R.string.error_server_desc),
            iconRes = R.drawable.ic_server,
            lottieRes = R.raw.anox_server_error,
            primaryAction = stringResource(R.string.state_action_try_again),
        )
        AnoxErrorKind.DOC_UNSUPPORTED -> AnoxErrorSpec(
            title = stringResource(R.string.error_doc_unsupported_title),
            description = stringResource(R.string.error_doc_unsupported_desc),
            iconRes = R.drawable.ic_file_x,
        )
        AnoxErrorKind.DOC_TOO_LARGE -> AnoxErrorSpec(
            title = stringResource(R.string.error_doc_too_large_title),
            description = stringResource(R.string.error_doc_too_large_desc),
            iconRes = R.drawable.ic_file,
        )
        AnoxErrorKind.DOC_EXTRACTION_FAILED -> AnoxErrorSpec(
            title = stringResource(R.string.error_doc_extract_title),
            description = stringResource(R.string.error_doc_extract_desc),
            iconRes = R.drawable.ic_file_x,
        )
        AnoxErrorKind.GENERIC -> AnoxErrorSpec(
            title = stringResource(R.string.error_generic_title),
            description = stringResource(R.string.error_generic_desc),
            iconRes = R.drawable.ic_triangle_alert,
            lottieRes = R.raw.anox_server_error,
            primaryAction = stringResource(R.string.state_action_try_again),
        )
    }
}

/**
 * Full-screen error state (DESIGN_SYSTEM §5): used only when no
 * conversation is recoverable (onboarding, empty library). Lottie message
 * when available, monochrome icon fallback, one primary action.
 */
@Composable
fun ErrorStateFull(
    kind: AnoxErrorKind,
    onPrimaryAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    rateLimitSeconds: Int = 0,
    secondaryAction: (@Composable () -> Unit)? = null,
) {
    val palette = LocalAnoxPalette.current
    val spec = rememberErrorSpec(kind, rateLimitSeconds)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier.size(80.dp),
            contentAlignment = Alignment.Center,
        ) {
            val lottie = spec.lottieRes
            if (lottie != null) {
                AnoxLottie(
                    resId = lottie,
                    modifier = Modifier.size(64.dp),
                    tint = palette.inkPrimary,
                    fallback = {
                        AnoxIcon(spec.iconRes, Modifier.size(40.dp), tint = palette.inkMuted)
                    },
                )
            } else {
                AnoxIcon(spec.iconRes, Modifier.size(38.dp), tint = palette.inkMuted)
            }
        }
        Text(
            text = spec.title,
            style = AnoxTypography.headlineSmall,
            color = palette.inkPrimary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 20.dp),
        )
        Text(
            text = spec.description,
            style = AnoxTypography.labelMedium,
            color = palette.inkSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp),
        )
        if (spec.primaryAction != null && onPrimaryAction != null) {
            AnoxButton(
                text = spec.primaryAction,
                onClick = onPrimaryAction,
                modifier = Modifier.padding(top = 24.dp),
            )
        }
        secondaryAction?.invoke()
    }
}

/**
 * Compact inline error (row) — used inside conversation content and sheets.
 */
@Composable
fun ErrorStateCompact(
    kind: AnoxErrorKind,
    modifier: Modifier = Modifier,
    rateLimitSeconds: Int = 0,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    secondaryActionLabel: String? = null,
    onSecondaryAction: (() -> Unit)? = null,
    onDismiss: (() -> Unit)? = null,
) {
    val spec = rememberErrorSpec(kind, rateLimitSeconds)
    InlineBanner(
        title = spec.title,
        modifier = modifier.fillMaxWidth(),
        description = spec.description,
        iconRes = spec.iconRes,
        actionLabel = actionLabel ?: spec.primaryAction,
        onAction = onAction,
        onDismiss = onDismiss,
        secondaryActionLabel = secondaryActionLabel,
        onSecondaryAction = onSecondaryAction,
    )
}

/** 24dp vertical gap helper used between error blocks. */
@Composable
fun ErrorSpacer(modifier: Modifier = Modifier) {
    Box(modifier.height(24.dp).width(1.dp))
}
