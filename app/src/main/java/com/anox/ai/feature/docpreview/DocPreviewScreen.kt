package com.anox.ai.feature.docpreview

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.anox.ai.R
import com.anox.ai.core.designsystem.components.ErrorStateFull
import com.anox.ai.core.designsystem.components.AnoxErrorKind
import com.anox.ai.core.designsystem.theme.AnoxTypography
import com.anox.ai.core.designsystem.theme.LocalAnoxPalette
import com.anox.ai.core.designsystem.tokens.AnoxSpacing
import com.anox.ai.core.markdown.MarkdownText
import com.anox.ai.feature.settings.SettingsHeader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val MAX_PREVIEW_CHARS = 120_000

private sealed interface PreviewState {
    data object Loading : PreviewState
    data class Content(val name: String, val text: String, val markdown: Boolean) : PreviewState
    data class Failed(val kind: AnoxErrorKind) : PreviewState
}

private val TEXT_LIKE = setOf(
    "txt", "md", "markdown", "json", "csv", "tsv", "log", "kt", "java", "py",
    "js", "ts", "tsx", "jsx", "xml", "yml", "yaml", "toml", "ini", "sql", "sh",
)

/**
 * Local document preview (PRD 10.4): reads the SAF URI on device, shows
 * text/markdown content, and degrades to the canonical unsupported /
 * too-large / extraction-failed states. Nothing is uploaded.
 */
@Composable
fun DocPreviewScreen(
    uriString: String,
    fallbackName: String,
    onBack: () -> Unit,
) {
    val palette = LocalAnoxPalette.current
    val context = LocalContext.current
    var state by remember { mutableStateOf<PreviewState>(PreviewState.Loading) }

    LaunchedEffect(uriString) {
        state = withContext(Dispatchers.IO) { loadPreview(context, uriString, fallbackName) }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding(),
    ) {
        when (val s = state) {
            PreviewState.Loading -> {
                SettingsHeader(title = fallbackName, onBack = onBack)
                Box(Modifier.fillMaxSize(), contentAlignment = androidx.compose.ui.Alignment.Center) {
                    Text(
                        "Opening…",
                        style = AnoxTypography.labelMedium,
                        color = palette.inkSecondary,
                    )
                }
            }

            is PreviewState.Failed -> {
                SettingsHeader(title = fallbackName, onBack = onBack)
                ErrorStateFull(
                    kind = s.kind,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = AnoxSpacing.xxxl),
                )
            }

            is PreviewState.Content -> {
                SettingsHeader(title = s.name, onBack = onBack)
                Box(
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(
                            horizontal = AnoxSpacing.messageGutter,
                            vertical = AnoxSpacing.sm,
                        ),
                ) {
                    if (s.markdown) {
                        MarkdownText(content = s.text)
                    } else {
                        Text(
                            text = s.text,
                            style = AnoxTypography.bodyLarge,
                            color = palette.inkPrimary,
                        )
                    }
                }
            }
        }
    }
}

private fun loadPreview(
    context: android.content.Context,
    uriString: String,
    fallbackName: String,
): PreviewState {
    val uri = runCatching { Uri.parse(uriString) }.getOrNull()
        ?: return PreviewState.Failed(AnoxErrorKind.DOC_EXTRACTION_FAILED)

    var name = fallbackName
    var size: Long? = null
    runCatching {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIndex = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                if (nameIndex >= 0) cursor.getString(nameIndex)?.let { name = it }
                val sizeIndex = cursor.getColumnIndex(android.provider.OpenableColumns.SIZE)
                if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) size = cursor.getLong(sizeIndex)
            }
        }
    }

    if (size != null && size!! > 30L * 1024 * 1024) {
        return PreviewState.Failed(AnoxErrorKind.DOC_TOO_LARGE)
    }

    val extension = name.substringAfterLast('.', "").lowercase()
    if (extension !in TEXT_LIKE) {
        return PreviewState.Failed(AnoxErrorKind.DOC_UNSUPPORTED)
    }

    val text = runCatching {
        context.contentResolver.openInputStream(uri)?.use { input ->
            input.readBytes().toString(Charsets.UTF_8)
        }
    }.getOrNull() ?: return PreviewState.Failed(AnoxErrorKind.DOC_EXTRACTION_FAILED)

    if (text.isEmpty()) {
        return PreviewState.Failed(AnoxErrorKind.DOC_EXTRACTION_FAILED)
    }

    return PreviewState.Content(
        name = name,
        text = if (text.length > MAX_PREVIEW_CHARS) text.take(MAX_PREVIEW_CHARS) else text,
        markdown = extension == "md" || extension == "markdown",
    )
}
