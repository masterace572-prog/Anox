package com.anox.ai.feature.chat

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.anox.ai.R
import com.anox.ai.core.designsystem.components.AnoxIcon
import com.anox.ai.core.designsystem.components.AnoxTextField
import com.anox.ai.core.designsystem.components.AnoxErrorKind
import com.anox.ai.core.designsystem.components.ErrorStateCompact
import com.anox.ai.core.designsystem.components.rememberTickHaptic
import com.anox.ai.core.designsystem.theme.AnoxTypography
import com.anox.ai.core.designsystem.theme.LocalAnoxPalette
import com.anox.ai.core.designsystem.tokens.AnoxShape
import com.anox.ai.core.designsystem.tokens.AnoxSpacing

private const val MAX_ATTACHMENT_BYTES = 20L * 1024 * 1024 // requirements §16 (20 MB)
private val TEXT_EXTENSIONS = setOf(
    "txt", "md", "markdown", "prd", "json", "csv", "tsv", "log", "kt", "java", "py",
    "js", "ts", "tsx", "jsx", "xml", "yml", "yaml", "toml", "ini", "sql", "sh",
)

/**
 * Attachment selection (PRD 10): bottom sheet with "Choose a file" (SAF
 * picker) and "Paste text", plus size validation against the 30 MB cap.
 * File reads stay local; nothing is uploaded.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AttachmentSheet(
    onDismiss: () -> Unit,
    onAttach: (EngineAttachment) -> Unit,
) {
    val palette = LocalAnoxPalette.current
    val context = LocalContext.current
    val tick = rememberTickHaptic()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var errorKind by remember { mutableStateOf<AnoxErrorKind?>(null) }
    var showPasteDialog by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val (name, size) = context.queryAttachment(uri)
        when {
            size != null && size > MAX_ATTACHMENT_BYTES -> errorKind = AnoxErrorKind.DOC_TOO_LARGE
            name.isBlank() -> errorKind = AnoxErrorKind.DOC_EXTRACTION_FAILED
            else -> {
                val kind = if (name.substringAfterLast('.', "").lowercase() in TEXT_EXTENSIONS) {
                    AttachmentKind.TEXT
                } else {
                    AttachmentKind.DOCUMENT
                }
                onAttach(
                    EngineAttachment(
                        name = name,
                        sizeLabel = size?.let(::formatSize).orEmpty(),
                        kind = kind,
                        uri = uri.toString(),
                    ),
                )
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.surface,
        shape = RoundedCornerShape(topStart = AnoxShape.radiusXl, topEnd = AnoxShape.radiusXl),
        dragHandle = {
            Box(
                Modifier
                    .padding(vertical = 10.dp)
                    .size(width = 36.dp, height = 4.dp)
                    .clip(RoundedCornerShape(AnoxShape.radiusFull))
                    .background(palette.border),
            )
        },
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = AnoxSpacing.lg)
                .padding(bottom = AnoxSpacing.md)
                .navigationBarsPadding(),
        ) {
            Text(
                text = "Add an attachment",
                style = AnoxTypography.titleMedium,
                color = palette.inkPrimary,
            )
            Spacer(Modifier.height(AnoxSpacing.md))

            SheetAction(
                icon = R.drawable.ic_file,
                title = "Choose a file",
                subtitle = "PDF, DOCX, TXT, MD — up to 20 MB",
                onClick = {
                    tick()
                    picker.launch(arrayOf("*/*"))
                },
            )
            SheetAction(
                icon = R.drawable.ic_pen_line,
                title = "Paste text",
                subtitle = "Attach text from the clipboard",
                onClick = {
                    tick()
                    showPasteDialog = true
                },
            )

            errorKind?.let { kind ->
                Spacer(Modifier.height(AnoxSpacing.sm))
                ErrorStateCompact(
                    kind = kind,
                    onDismiss = { errorKind = null },
                )
            }
        }
    }

    if (showPasteDialog) {
        PasteTextDialog(
            onDismiss = { showPasteDialog = false },
            onAdd = { text ->
                onAttach(
                    EngineAttachment(
                        name = "pasted_text.txt",
                        sizeLabel = "${text.length} chars",
                        kind = AttachmentKind.TEXT,
                    ),
                )
                showPasteDialog = false
                onDismiss()
            },
        )
    }
}

@Composable
private fun SheetAction(
    icon: Int,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    val palette = LocalAnoxPalette.current
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(AnoxShape.radiusSm))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(AnoxShape.radiusSm))
                .background(palette.surfaceContainer),
            contentAlignment = Alignment.Center,
        ) {
            AnoxIcon(icon, size = 20.dp, tint = palette.inkSecondary)
        }
        Column(
            Modifier
                .weight(1f)
                .padding(start = 14.dp),
        ) {
            Text(title, style = AnoxTypography.titleSmall, color = palette.inkPrimary)
            Text(
                subtitle,
                style = AnoxTypography.labelMedium,
                color = palette.inkSecondary,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
        AnoxIcon(
            R.drawable.ic_chevron_right,
            size = 18.dp,
            tint = palette.inkTertiary,
        )
    }
}

// -----------------------------------------------------------------------------

@Composable
private fun PasteTextDialog(
    onDismiss: () -> Unit,
    onAdd: (String) -> Unit,
) {
    val palette = LocalAnoxPalette.current
    var text by remember { mutableStateOf("") }

    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .clip(RoundedCornerShape(AnoxShape.radiusLg))
                .background(palette.surface)
                .padding(AnoxSpacing.lg),
        ) {
            Text("Paste text", style = AnoxTypography.titleMedium, color = palette.inkPrimary)
            Spacer(Modifier.height(AnoxSpacing.md))
            AnoxTextField(
                value = text,
                onValueChange = { text = it },
                placeholder = "Paste or type text to attach",
                minLines = 4,
                maxLines = 8,
                singleLine = false,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(AnoxSpacing.md))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(AnoxSpacing.xs, Alignment.End),
            ) {
                com.anox.ai.core.designsystem.components.AnoxTextButton("Cancel", onDismiss)
                com.anox.ai.core.designsystem.components.AnoxButton(
                    text = "Add",
                    onClick = { if (text.isNotBlank()) onAdd(text.trim()) },
                    enabled = text.isNotBlank(),
                )
            }
        }
    }
}

// -----------------------------------------------------------------------------

private fun android.content.Context.queryAttachment(uri: Uri): Pair<String, Long?> {
    var name = ""
    var size: Long? = null
    runCatching {
        contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (nameIndex >= 0) name = cursor.getString(nameIndex) ?: ""
                val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) {
                    size = cursor.getLong(sizeIndex)
                }
            }
        }
    }
    if (name.isBlank()) name = uri.lastPathSegment ?: "attachment"
    return name to size
}

internal fun formatSize(bytes: Long): String = when {
    bytes >= 1024 * 1024 -> "%.1f MB".format(bytes / (1024.0 * 1024.0))
    bytes >= 1024 -> "%.1f KB".format(bytes / 1024.0)
    else -> "$bytes B"
}
