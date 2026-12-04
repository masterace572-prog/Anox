package com.anox.ai.feature.chat

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DrawerState
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import kotlinx.coroutines.delay
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.anox.ai.R
import com.anox.ai.core.designsystem.components.AnoxIcon
import com.anox.ai.core.designsystem.components.AnoxWordmark
import com.anox.ai.core.designsystem.components.FloatingIconButton
import com.anox.ai.core.designsystem.components.InlineBanner
import com.anox.ai.core.designsystem.components.SuggestionChip
import com.anox.ai.core.designsystem.theme.AnoxTypography
import com.anox.ai.core.designsystem.theme.LocalAnoxPalette
import com.anox.ai.core.designsystem.tokens.AnoxShape
import com.anox.ai.core.designsystem.tokens.AnoxSpacing
import com.anox.ai.core.search.SearchSource
import com.anox.ai.feature.chat.mock.MockContent
import com.anox.ai.core.tts.TtsService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Chat screen (PRD 8/9): floating circular header controls over a solid
 * mask, empty state, conversation with markdown AI responses, offline
 * banner and the floating composer. The drawer wraps the screen so the
 * menu button owns it.
 */
@Composable
fun ChatScreen(
    viewModel: ChatViewModel,
    onOpenSettings: () -> Unit,
    onOpenPreview: (() -> Unit)?,
    onOpenAttachment: (EngineAttachment) -> Unit,
    ttsController: TtsController,
    voiceInputController: VoiceInputController,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsState()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val speakingId by ttsController.speakingId.collectAsState()
    val isListening by voiceInputController.listening.collectAsState()

    BackHandler(enabled = drawerState.isOpen) {
        scope.launchClose(drawerState)
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ChatDrawer(
                state = state,
                onNewChat = {
                    viewModel.newChat()
                    scope.launchClose(drawerState)
                },
                onOpenConversation = { id ->
                    viewModel.openConversation(id)
                    scope.launchClose(drawerState)
                },
                onDeleteConversation = viewModel::deleteConversation,
                onRenameConversation = viewModel::renameConversation,
                onOpenSettings = {
                    scope.launchClose(drawerState)
                    onOpenSettings()
                },
                onOpenPreview = onOpenPreview?.let { open ->
                    {
                        scope.launchClose(drawerState)
                        open()
                    }
                },
            )
        },
        modifier = modifier,
    ) {
        ChatBody(
            state = state,
            viewModel = viewModel,
            onOpenMenu = { scope.launchOpen(drawerState) },
            onOpenAttachment = onOpenAttachment,
            ttsController = ttsController,
            onStopSpeak = { ttsController.stop() },
            voiceInputController = voiceInputController,
            speakingId = speakingId,
            isListening = isListening,
        )
    }
}

private fun CoroutineScope.launchClose(drawerState: DrawerState) {
    launch { drawerState.close() }
}

private fun CoroutineScope.launchOpen(drawerState: DrawerState) {
    launch { drawerState.open() }
}

// -----------------------------------------------------------------------------

@Composable
private fun ChatBody(
    state: ChatUiState,
    viewModel: ChatViewModel,
    onOpenMenu: () -> Unit,
    onOpenAttachment: (EngineAttachment) -> Unit,
    ttsController: TtsController,
    onStopSpeak: () -> Unit,
    voiceInputController: VoiceInputController,
    speakingId: String? = null,
    isListening: Boolean = false,
) {
    val palette = LocalAnoxPalette.current
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var showAttachmentSheet by rememberSaveable { mutableStateOf(false) }
    val voiceError by voiceInputController.error.collectAsState()
    val voicePartial by voiceInputController.partial.collectAsState()

    // Runtime RECORD_AUDIO permission launcher (requirements §14).
    val context = androidx.compose.ui.platform.LocalContext.current
    val permissionLauncher = rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission(),
    ) { _ -> }
    val hasMicPermission = androidx.core.content.ContextCompat.checkSelfPermission(
        context, android.Manifest.permission.RECORD_AUDIO,
    ) == android.content.pm.PackageManager.PERMISSION_GRANTED

    androidx.compose.runtime.LaunchedEffect(Unit) {
        com.anox.ai.core.debug.CrashReporter.note("chat.first_frame")
    }

    // Stop TTS when switching conversations or leaving the screen.
    androidx.compose.runtime.LaunchedEffect(state.activeId) {
        ttsController.stop()
    }
    // Stop voice input when switching conversations.
    androidx.compose.runtime.LaunchedEffect(state.activeId) {
        voiceInputController.stopListening()
    }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        com.anox.ai.core.debug.CrashReporter.note("chat.tts_wired")
    }

    Column(Modifier.fillMaxSize().background(palette.background)) {
        ChatHeader(
            title = state.conversations.find { it.id == state.activeId }?.title,
            isEmpty = state.isEmptyConversation,
            onMenu = onOpenMenu,
            onNewChat = { viewModel.newChat() },
        )

        PresetChips(
            current = state.preset,
            onSelect = viewModel::setPreset,
        )

        // Web search progress (requirements §10): genuine progress states
        // shown while search/reading is in progress.
        if (state.searchPhase != null) {
            InlineBanner(
                title = stringResource(
                    if (state.searchPhase == "searching") R.string.search_phase_searching
                    else R.string.search_phase_reading,
                ),
                description = "",
                iconRes = R.drawable.ic_search,
                modifier = Modifier.padding(
                    horizontal = AnoxSpacing.md,
                    vertical = AnoxSpacing.xs,
                ),
            )
        }

        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (state.isEmptyConversation && state.generation == GenerationState.IDLE) {
                EmptyChatState(onSuggestion = viewModel::sendSuggestion)
            } else {
                MessageList(
                    state = state,
                    listState = listState,
                    onRegenerate = viewModel::regenerate,
                    onRetry = viewModel::regenerate,
                    onOpenAttachment = onOpenAttachment,
                    onSpeak = { text, _ -> scope.launch { ttsController.speak(state.activeId ?: "", text) } },
                    onStopSpeak = onStopSpeak,
                    speakingId = speakingId,
                )
            }

            // Scroll-to-bottom control (PRD 8.2)
            val fabVisible =
                !state.isEmptyConversation && listState.firstVisibleItemIndex > 0
            if (fabVisible) {
                Box(
                    Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = AnoxSpacing.md, bottom = AnoxSpacing.sm),
                ) {
                    FloatingIconButton(
                        onClick = { scope.launch { listState.animateScrollToItem(0) } },
                        contentDescription = "Scroll to latest",
                        icon = {
                            AnoxIcon(
                                R.drawable.ic_arrow_down,
                                size = 20.dp,
                                tint = palette.inkPrimary,
                            )
                        },
                    )
                }
            }
        }

        if (!state.online) {
            InlineBanner(
                title = stringResourceOfflineTitle(),
                description = stringResourceOfflineDescription(),
                iconRes = R.drawable.ic_wifi_off,
                actionLabel = stringResourceTryAgain(),
                onAction = { /* connectivity returns automatically; kept for parity */ },
                modifier = Modifier.padding(
                    horizontal = AnoxSpacing.md,
                    vertical = AnoxSpacing.xs,
                ),
            )
        }

        // Voice input error feedback (requirements §14: every interaction
        // must produce visible feedback).
        if (voiceError != null) {
            val errorTitle = when (voiceError) {
                "permission_required" -> stringResource(R.string.tts_permission_required)
                "permission_denied" -> stringResource(R.string.tts_permission_denied)
                "not_available" -> stringResource(R.string.tts_not_available)
                "no_match" -> stringResource(R.string.voice_error_no_match)
                "timeout" -> stringResource(R.string.voice_error_timeout)
                "audio_error" -> stringResource(R.string.voice_error_audio)
                "busy" -> stringResource(R.string.voice_error_busy)
                else -> stringResource(R.string.voice_error_unknown)
            }
            InlineBanner(
                title = errorTitle,
                description = "",
                iconRes = R.drawable.ic_mic,
                modifier = Modifier.padding(
                    horizontal = AnoxSpacing.md,
                    vertical = AnoxSpacing.xs,
                ),
            )
            androidx.compose.runtime.LaunchedEffect(voiceError) {
                delay(4000)
                voiceInputController.clearError()
            }
        }

        Composer(
            draft = state.draft,
            onDraftChange = viewModel::onDraftChange,
            attachments = state.pendingAttachments,
            onRemoveAttachment = viewModel::removeAttachment,
            onAttach = { showAttachmentSheet = true },
            generation = state.generation,
            onSend = viewModel::send,
            onStop = viewModel::stopGeneration,
            onVoiceInput = {
                if (isListening) {
                    voiceInputController.stopListening()
                } else {
                    if (!hasMicPermission) {
                        permissionLauncher.launch(
                            android.Manifest.permission.RECORD_AUDIO,
                        )
                    } else {
                        voiceInputController.startListening { text ->
                            val current = state.draft
                            val newDraft = if (current.isBlank()) text
                            else "$current $text"
                            viewModel.onDraftChange(newDraft)
                        }
                    }
                }
            },
            isListening = isListening,
            voicePartial = voicePartial,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = AnoxSpacing.md)
                .padding(bottom = AnoxSpacing.xs),
        )
    }

    if (showAttachmentSheet) {
        AttachmentSheet(
            onDismiss = { showAttachmentSheet = false },
            onAttach = { attachment ->
                viewModel.addAttachment(attachment)
                showAttachmentSheet = false
            },
        )
    }
}

// -----------------------------------------------------------------------------

@Composable
private fun ChatHeader(
    title: String?,
    isEmpty: Boolean,
    onMenu: () -> Unit,
    onNewChat: () -> Unit,
) {
    val palette = LocalAnoxPalette.current
    Column(
        Modifier
            .fillMaxWidth()
            .background(palette.background)
            .statusBarsPadding(),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(horizontal = AnoxSpacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FloatingIconButton(
                onClick = onMenu,
                contentDescription = stringResourceMenu(),
                icon = { AnoxIcon(R.drawable.ic_menu, size = 20.dp, tint = palette.inkPrimary) },
            )
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                if (isEmpty || title.isNullOrBlank()) {
                    AnoxWordmark(
                        color = palette.inkPrimary,
                        fontSize = AnoxTypography.titleMedium.fontSize,
                    )
                } else {
                    Text(
                        text = title,
                        style = AnoxTypography.titleMedium,
                        color = palette.inkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = AnoxSpacing.sm),
                    )
                }
            }
            FloatingIconButton(
                onClick = onNewChat,
                contentDescription = stringResourceNewChat(),
                icon = { AnoxIcon(R.drawable.ic_square_pen, size = 20.dp, tint = palette.inkPrimary) },
            )
        }
    }
}

// ----------------------------------------------------------------------------

/**
 * Conversation preset chips (requirements §15): General / English Tutor /
 * Cabin Crew / Study. These are prompt presets over the same router — no
 * model selector. A subtle indicator shows the active preset.
 */
@Composable
private fun PresetChips(
    current: ConversationPreset,
    onSelect: (ConversationPreset) -> Unit,
) {
    val palette = LocalAnoxPalette.current
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = AnoxSpacing.md, vertical = AnoxSpacing.xs),
        horizontalArrangement = Arrangement.spacedBy(AnoxSpacing.xs),
    ) {
        ConversationPreset.entries.forEach { preset ->
            val selected = preset == current
            Box(
                Modifier
                    .clip(RoundedCornerShape(AnoxShape.radiusXs))
                    .background(
                        if (selected) palette.surfaceContainerHighest
                        else palette.surfaceContainer,
                    )
                    .clickable(
                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                        indication = null,
                        onClick = { onSelect(preset) },
                    )
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(preset.shortLabelRes),
                    style = AnoxTypography.labelMedium,
                    color = if (selected) palette.inkPrimary else palette.inkSecondary,
                )
            }
        }
    }
}

/**
 * Compact collapsed sources section (requirements §13): real retrieved
 * links shown under an assistant answer. Only links actually retrieved are
 * ever displayed — never fabricated.
 */
@Composable
fun SourcesSection(
    sources: List<SearchSource>,
    modifier: Modifier = Modifier,
) {
    if (sources.isEmpty()) return
    val palette = LocalAnoxPalette.current
    Column(modifier) {
        Text(
            text = stringResource(R.string.search_sources_header),
            style = AnoxTypography.labelSmall,
            color = palette.inkMuted,
            modifier = Modifier.padding(top = AnoxSpacing.sm, bottom = AnoxSpacing.xs),
        )
        sources.forEach { source ->
            val clickContext = androidx.compose.ui.platform.LocalContext.current
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                        indication = null,
                        onClick = {
                            runCatching {
                                clickContext.startActivity(
                                    android.content.Intent(
                                        android.content.Intent.ACTION_VIEW,
                                        android.net.Uri.parse(source.url),
                                    ),
                                )
                            }
                        },
                    )
                    .padding(vertical = AnoxSpacing.xxs),
            ) {
                AnoxIcon(
                    R.drawable.ic_external_link,
                    size = 14.dp,
                    tint = palette.inkMuted,
                )
                Column(Modifier.padding(start = 6.dp)) {
                    Text(
                        text = source.title.ifBlank { source.url },
                        style = AnoxTypography.labelSmall,
                        color = palette.inkSecondary,
                        maxLines = 1,
                    )
                    Text(
                        text = source.url,
                        style = AnoxTypography.labelSmall,
                        color = palette.inkMuted,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

// -----------------------------------------------------------------------------

@Composable
private fun EmptyChatState(onSuggestion: (String) -> Unit) {
    val palette = LocalAnoxPalette.current
    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = AnoxSpacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        com.anox.ai.core.designsystem.components.AnoxMark(
            size = 44.dp,
            color = palette.inkPrimary,
            contentDescription = "Anox",
        )
        Spacer(Modifier.height(AnoxSpacing.lg))
        Text(
            text = stringResourceEmptyHeading(),
            style = AnoxTypography.headlineMedium,
            color = palette.inkPrimary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(AnoxSpacing.xl))
        val suggestions = MockContent.suggestions
        for (rowChunk in suggestions.chunked(2)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(AnoxSpacing.xs),
                modifier = Modifier.padding(vertical = AnoxSpacing.xxs),
            ) {
                rowChunk.forEach { suggestion ->
                    SuggestionChip(
                        text = stringResource(suggestion.labelRes),
                        iconRes = suggestionIcon(suggestion.icon),
                        onClick = { onSuggestion(suggestion.prompt) },
                    )
                }
            }
        }
    }
}

private fun suggestionIcon(name: String): Int = when (name) {
    "ic_lightbulb" -> R.drawable.ic_lightbulb
    "ic_pen_line" -> R.drawable.ic_pen_line
    "ic_code" -> R.drawable.ic_code
    else -> R.drawable.ic_file_text
}

// Small string helpers keep the file readable; they resolve via strings.xml.
@Composable private fun stringResourceMenu() =
    androidx.compose.ui.res.stringResource(R.string.nav_open_menu)
@Composable private fun stringResourceNewChat() =
    androidx.compose.ui.res.stringResource(R.string.nav_new_chat)
@Composable private fun stringResourceEmptyHeading() =
    androidx.compose.ui.res.stringResource(R.string.empty_heading)
@Composable private fun stringResourceOfflineTitle() =
    androidx.compose.ui.res.stringResource(R.string.state_offline_title)
@Composable private fun stringResourceOfflineDescription() =
    androidx.compose.ui.res.stringResource(R.string.state_offline_description)
@Composable private fun stringResourceTryAgain() =
    androidx.compose.ui.res.stringResource(R.string.state_action_try_again)
