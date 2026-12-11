package com.anox.ai.feature.chat

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DrawerState
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.anox.ai.R
import com.anox.ai.core.designsystem.components.AnoxIcon
import com.anox.ai.core.designsystem.components.FloatingIconButton
import com.anox.ai.core.designsystem.components.InlineBanner
import com.anox.ai.core.designsystem.theme.AnoxTypography
import com.anox.ai.core.designsystem.theme.LocalAnoxPalette
import com.anox.ai.core.designsystem.tokens.AnoxMotion
import com.anox.ai.core.designsystem.tokens.AnoxShape
import com.anox.ai.core.designsystem.tokens.AnoxSpacing
import com.anox.ai.core.search.SearchSource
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
    onOpenAttachment: (EngineAttachment) -> Unit,
    ttsController: TtsController,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsState()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val speakingId by ttsController.speakingId.collectAsState()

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
            speakingId = speakingId,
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
    speakingId: String? = null,
) {
    val palette = LocalAnoxPalette.current
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var showAttachmentSheet by rememberSaveable { mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        com.anox.ai.core.debug.CrashReporter.note("chat.first_frame")
    }

    // Stop TTS when switching conversations or leaving the screen.
    androidx.compose.runtime.LaunchedEffect(state.activeId) {
        ttsController.stop()
    }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        com.anox.ai.core.debug.CrashReporter.note("chat.tts_wired")
    }

    // --- Auto-scroll (ChatGPT/Grok behaviour) ------------------------------
    // The list is reversed, so index 0 is the newest message at the bottom.
    // "At bottom" means the first visible item is index 0. We follow the
    // bottom while the user is there, and stop following the moment they
    // scroll up to read history (the scroll-to-bottom button appears).
    val isAtBottom by remember {
        derivedStateOf { listState.firstVisibleItemIndex == 0 }
    }

    // Opening / switching a conversation: jump straight to the newest
    // message (no animation — the user expects to land at the bottom).
    LaunchedEffect(state.activeId) {
        if (listState.layoutInfo.totalItemsCount > 0) {
            listState.scrollToItem(0)
        }
    }

    // A new message was added (user sent, or the assistant placeholder
    // appeared): glide to the bottom if we were already following it.
    LaunchedEffect(state.messages.size) {
        if (!state.isEmptyConversation &&
            listState.layoutInfo.totalItemsCount > 0 &&
            isAtBottom
        ) {
            listState.animateScrollToItem(0)
        }
    }

    // Streaming follow: as the assistant text grows token-by-token, keep
    // the newest line in view with an instant scroll (animating every
    // 40ms batch would stutter and cancel itself). Only while following.
    val lastMessageLength = state.messages.lastOrNull()?.content?.length ?: 0
    LaunchedEffect(lastMessageLength, state.generation) {
        if (state.generation != GenerationState.IDLE &&
            listState.layoutInfo.totalItemsCount > 0 &&
            isAtBottom
        ) {
            listState.scrollToItem(0)
        }
    }

    Column(Modifier.fillMaxSize().background(palette.background)) {
        ChatHeader(
            title = state.conversations.find { it.id == state.activeId }?.title,
            isEmpty = state.isEmptyConversation,
            onMenu = onOpenMenu,
            onNewChat = { viewModel.newChat() },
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
                EmptyChatState()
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

            // Scroll-to-bottom control (PRD 8.2): appears only when the
            // user has scrolled away from the newest message. The align
            // modifier lives on the outer Box (BoxScope) — putting it on
            // AnimatedVisibility itself fails to compile because the
            // AnimatedVisibilityScope lambda is a different receiver.
            val fabVisible = !state.isEmptyConversation && !isAtBottom
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = AnoxSpacing.md, bottom = AnoxSpacing.sm),
            ) {
                AnimatedVisibility(
                    visible = fabVisible,
                    enter = fadeIn(tween(AnoxMotion.iconTransition)),
                    exit = fadeOut(tween(AnoxMotion.iconTransition)),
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

        Composer(
            draft = state.draft,
            onDraftChange = viewModel::onDraftChange,
            attachments = state.pendingAttachments,
            onRemoveAttachment = viewModel::removeAttachment,
            onAttach = { showAttachmentSheet = true },
            generation = state.generation,
            onSend = viewModel::send,
            onStop = viewModel::stopGeneration,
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
        // Solid bar with a hairline divider — no translucency (scrolling
        // text never bleeds through) and no shadow (Anox Mono uses borders,
        // not elevation). Plain icon buttons like ChatGPT/Grok instead of
        // circled controls, for a cleaner top bar.
        Row(
            Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HeaderIconButton(
                onClick = onMenu,
                contentDescription = stringResourceMenu(),
                iconRes = R.drawable.ic_menu,
            )
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                if (!isEmpty && !title.isNullOrBlank()) {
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
            HeaderIconButton(
                onClick = onNewChat,
                contentDescription = stringResourceNewChat(),
                iconRes = R.drawable.ic_square_pen,
            )
        }
        Box(
            Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(palette.border),
        )
    }
}

/**
 * Plain header icon button: 44dp touch target, 22dp glyph, press scale —
 * no disc, no border. Keeps the top bar light like the apps Anox is
 * measured against.
 */
@Composable
private fun HeaderIconButton(
    onClick: () -> Unit,
    contentDescription: String,
    iconRes: Int,
) {
    val palette = LocalAnoxPalette.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = tween(AnoxMotion.buttonPress),
        label = "headerIconScale",
    )
    Box(
        Modifier
            .size(44.dp)
            .scale(scale)
            .clip(RoundedCornerShape(AnoxShape.radiusSm))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        AnoxIcon(
            iconRes,
            size = 22.dp,
            tint = palette.inkPrimary,
            contentDescription = contentDescription,
        )
    }
}

/**
 * Collapsed sources section (requirements §13): real retrieved links under
 * an assistant answer, collapsed by default so the chat stays clean like
 * ChatGPT/Grok. Tap the header to expand/collapse. Only links actually
 * retrieved are ever displayed — never fabricated. Duplicate URLs are
 * shown once.
 */
@Composable
fun SourcesSection(
    sources: List<SearchSource>,
    modifier: Modifier = Modifier,
) {
    if (sources.isEmpty()) return
    val palette = LocalAnoxPalette.current
    val uniqueSources = remember(sources) {
        sources.distinctBy { it.url }
    }
    var expanded by rememberSaveable { mutableStateOf(false) }
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(AnoxMotion.iconTransition),
        label = "sourcesChevron",
    )
    val headerLabel = stringResource(R.string.search_sources_header)
    val countLabel = stringResource(R.string.search_sources_count, uniqueSources.size)

    Column(modifier) {
        // Header row: always visible, compact. "Sources · 3" + chevron.
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(AnoxShape.radiusXs))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    role = Role.Button,
                    onClick = { expanded = !expanded },
                )
                .testTag("sources_header")
                .padding(vertical = 6.dp),
        ) {
            AnoxIcon(
                R.drawable.ic_globe,
                size = 14.dp,
                tint = palette.inkMuted,
            )
            Text(
                text = "$headerLabel · $countLabel",
                style = AnoxTypography.labelMedium,
                color = palette.inkMuted,
                modifier = Modifier.padding(start = 6.dp),
            )
            Box(Modifier.weight(1f))
            AnoxIcon(
                R.drawable.ic_chevron_down,
                size = 16.dp,
                tint = palette.inkMuted,
                modifier = Modifier.rotate(chevronRotation),
            )
        }

        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn(tween(AnoxMotion.iconTransition)) +
                expandVertically(tween(AnoxMotion.iconTransition)),
            exit = fadeOut(tween(AnoxMotion.iconTransition)) +
                shrinkVertically(tween(AnoxMotion.iconTransition)),
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp, bottom = 4.dp),
            ) {
                uniqueSources.forEachIndexed { index, source ->
                    SourceRow(
                        number = index + 1,
                        source = source,
                    )
                }
            }
        }
    }
}

@Composable
private fun SourceRow(
    number: Int,
    source: SearchSource,
) {
    val palette = LocalAnoxPalette.current
    val clickContext = androidx.compose.ui.platform.LocalContext.current
    val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
    val domain = remember(source.url) { domainOf(source.url) }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(AnoxShape.radiusXs))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = {
                    val opened = runCatching {
                        clickContext.startActivity(
                            android.content.Intent(
                                android.content.Intent.ACTION_VIEW,
                                android.net.Uri.parse(source.url),
                            ),
                        )
                    }.isSuccess
                    if (!opened) {
                        clipboard.setText(
                            androidx.compose.ui.text.AnnotatedString(source.url),
                        )
                    }
                },
            )
            .padding(vertical = 6.dp),
    ) {
        // Number chip matches the [n] citation numbering the model uses.
        Box(
            Modifier
                .size(22.dp)
                .clip(RoundedCornerShape(AnoxShape.radiusXs))
                .background(palette.surfaceContainerHighest),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = number.toString(),
                style = AnoxTypography.labelSmall,
                color = palette.inkSecondary,
            )
        }
        Column(
            Modifier
                .weight(1f)
                .padding(start = 10.dp),
        ) {
            Text(
                text = source.title.ifBlank { domain.ifBlank { source.url } },
                style = AnoxTypography.labelMedium,
                color = palette.inkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = domain.ifBlank { source.url },
                style = AnoxTypography.labelSmall,
                color = palette.inkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        AnoxIcon(
            R.drawable.ic_external_link,
            size = 14.dp,
            tint = palette.inkMuted,
            modifier = Modifier.padding(start = 8.dp),
        )
    }
}

/** Host part of a URL for the compact source row ("example.com"). */
private fun domainOf(url: String): String = runCatching {
    android.net.Uri.parse(url).host.orEmpty()
}.getOrDefault("")

// -----------------------------------------------------------------------------

@Composable
private fun EmptyChatState() {
    val palette = LocalAnoxPalette.current
    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = AnoxSpacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        androidx.compose.animation.AnimatedVisibility(
            visible = true,
            enter = androidx.compose.animation.fadeIn(
                androidx.compose.animation.core.tween(
                    com.anox.ai.core.designsystem.tokens.AnoxMotion.conversationChange,
                ),
            ) + androidx.compose.animation.scaleIn(
                initialScale = 0.92f,
                animationSpec = androidx.compose.animation.core.tween(
                    com.anox.ai.core.designsystem.tokens.AnoxMotion.conversationChange,
                ),
            ),
        ) {
            Text(
                text = stringResourceEmptyHeading(),
                style = AnoxTypography.headlineMedium,
                color = palette.inkPrimary,
                textAlign = TextAlign.Center,
            )
        }
    }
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
