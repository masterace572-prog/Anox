package com.anox.ai.feature.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.anox.ai.R
import com.anox.ai.core.designsystem.components.AnoxIcon
import com.anox.ai.core.designsystem.components.AnoxTextField
import com.anox.ai.core.designsystem.components.AnoxWordmark
import com.anox.ai.core.designsystem.components.SectionHeader
import com.anox.ai.core.designsystem.components.rememberTickHaptic
import com.anox.ai.core.designsystem.theme.AnoxTypography
import com.anox.ai.core.designsystem.theme.LocalAnoxPalette
import com.anox.ai.core.designsystem.tokens.AnoxShape
import com.anox.ai.core.designsystem.tokens.AnoxSpacing

/**
 * Navigation drawer (PRD 8.3): wordmark, new chat, search, grouped
 * history with selected state and contextual rename/delete, settings at
 * the bottom — lightweight, not a dashboard.
 */
@Composable
fun ChatDrawer(
    state: ChatUiState,
    onNewChat: () -> Unit,
    onOpenConversation: (String) -> Unit,
    onDeleteConversation: (String) -> Unit,
    onRenameConversation: (String, String) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenPreview: (() -> Unit)?,
) {
    val palette = LocalAnoxPalette.current
    val tick = rememberTickHaptic()
    var query by remember { mutableStateOf("") }
    var menuFor by remember { mutableStateOf<String?>(null) }
    var renameFor by remember { mutableStateOf<String?>(null) }

    ModalDrawerSheet(
        drawerContainerColor = palette.background,
        modifier = Modifier.width(312.dp),
    ) {
        Column(Modifier.fillMaxHeight()) {
            // Wordmark
            Row(
                Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = AnoxSpacing.lg, vertical = AnoxSpacing.md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AnoxWordmark(color = palette.inkPrimary, fontSize = AnoxTypography.titleMedium.fontSize)
            }

            // New chat
            DrawerActionRow(
                icon = R.drawable.ic_square_pen,
                label = "New chat",
                onClick = {
                    tick()
                    onNewChat()
                },
                testTag = "drawer_new_chat",
            )

            // UI Preview (debug showcase; kept at the top so it is always
            // reachable without scrolling the conversation list).
            if (onOpenPreview != null) {
                DrawerActionRow(
                    icon = R.drawable.ic_monitor,
                    label = "UI Preview",
                    onClick = onOpenPreview,
                    tint = palette.inkMuted,
                )
            }

            // Search
            AnoxTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = "Search",
                contentDescription = "Search conversations",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = AnoxSpacing.md, vertical = AnoxSpacing.xs),
                leadingIcon = {
                    AnoxIcon(
                        R.drawable.ic_search,
                        size = 18.dp,
                        tint = palette.inkMuted,
                        contentDescription = null,
                    )
                },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(AnoxShape.radiusXs))
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = { query = "" },
                                )
                                .padding(6.dp),
                        ) {
                            AnoxIcon(
                                R.drawable.ic_x,
                                size = 16.dp,
                                tint = palette.inkMuted,
                                contentDescription = "Clear search",
                            )
                        }
                    }
                },
            )

            val filtered = state.conversations.filter {
                query.isBlank() || it.title.contains(query.trim(), ignoreCase = true)
            }
            val groups = ConversationGrouper.group(filtered)

            LazyColumn(
                Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                if (filtered.isEmpty()) {
                    item {
                        Text(
                            text = if (query.isBlank()) "No conversations yet" else "No matches",
                            style = AnoxTypography.labelMedium,
                            color = palette.inkSecondary,
                            modifier = Modifier.padding(
                                horizontal = AnoxSpacing.lg,
                                vertical = AnoxSpacing.md,
                            ),
                        )
                    }
                }
                groups.forEach { (group, conversations) ->
                    item(key = "header-${group.name}") {
                        SectionHeader(group.label)
                    }
                    items(conversations, key = { it.id }) { conversation ->
                        ConversationRow(
                            title = conversation.title,
                            selected = conversation.id == state.activeId,
                            onClick = { onOpenConversation(conversation.id) },
                            onRename = { renameFor = conversation.id },
                            onDelete = {
                                onDeleteConversation(conversation.id)
                            },
                            menuOpen = menuFor == conversation.id,
                            onOpenMenu = { menuFor = conversation.id },
                            onCloseMenu = { menuFor = null },
                            testTag = "drawer_conv_${conversation.id}",
                        )
                    }
                }
            }

            DrawerActionRow(
                icon = R.drawable.ic_settings,
                label = "Settings",
                onClick = {
                    tick()
                    onOpenSettings()
                },
            )
            Spacer(Modifier.navigationBarsPadding())
        }
    }

    renameFor?.let { id ->
        RenameDialog(
            initial = state.conversations.find { it.id == id }?.title.orEmpty(),
            onDismiss = { renameFor = null },
            onConfirm = { title ->
                onRenameConversation(id, title)
                renameFor = null
            },
        )
    }
}

// -----------------------------------------------------------------------------

@Composable
private fun DrawerActionRow(
    icon: Int,
    label: String,
    onClick: () -> Unit,
    tint: androidx.compose.ui.graphics.Color? = null,
    testTag: String? = null,
) {
    val palette = LocalAnoxPalette.current
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(AnoxShape.radiusSm))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .padding(horizontal = AnoxSpacing.lg, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AnoxIcon(icon, size = 20.dp, tint = tint ?: palette.inkPrimary)
        Text(
            text = label,
            style = AnoxTypography.titleSmall,
            color = palette.inkPrimary,
            modifier = Modifier.padding(start = 14.dp),
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ConversationRow(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    menuOpen: Boolean,
    onOpenMenu: () -> Unit,
    onCloseMenu: () -> Unit,
    testTag: String? = null,
) {
    val palette = LocalAnoxPalette.current
    val shape = RoundedCornerShape(AnoxShape.radiusSm)

    Box {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = AnoxSpacing.sm, vertical = 1.dp)
                .clip(shape)
                .background(
                    if (selected) palette.surfaceContainerHighest
                    else palette.background,
                )
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = onOpenMenu,
                )
                .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
                .padding(horizontal = AnoxSpacing.md, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = AnoxTypography.titleSmall,
                color = if (selected) palette.inkPrimary else palette.inkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (selected) {
                Box(
                    Modifier
                        .size(5.dp)
                        .clip(RoundedCornerShape(AnoxShape.radiusFull))
                        .background(palette.inkPrimary),
                )
            }
        }

        DropdownMenu(
            expanded = menuOpen,
            onDismissRequest = onCloseMenu,
        ) {
            DropdownMenuItem(
                text = { Text("Rename") },
                leadingIcon = {
                    AnoxIcon(R.drawable.ic_pen_line, size = 18.dp, tint = palette.inkSecondary)
                },
                onClick = {
                    onCloseMenu()
                    onRename()
                },
            )
            DropdownMenuItem(
                text = { Text("Delete") },
                leadingIcon = {
                    AnoxIcon(R.drawable.ic_trash, size = 18.dp, tint = palette.inkSecondary)
                },
                onClick = {
                    onCloseMenu()
                    onDelete()
                },
            )
        }
    }
}

@Composable
private fun RenameDialog(
    initial: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    val palette = LocalAnoxPalette.current
    var title by remember { mutableStateOf(initial) }

    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .clip(RoundedCornerShape(AnoxShape.radiusLg))
                .background(palette.surface)
                .padding(AnoxSpacing.lg),
        ) {
            Text("Rename chat", style = AnoxTypography.titleMedium, color = palette.inkPrimary)
            Spacer(Modifier.height(AnoxSpacing.md))
            AnoxTextField(
                value = title,
                onValueChange = { title = it },
                placeholder = "Conversation title",
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(AnoxSpacing.md))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(AnoxSpacing.xs, Alignment.End),
            ) {
                com.anox.ai.core.designsystem.components.AnoxTextButton("Cancel", onDismiss)
                com.anox.ai.core.designsystem.components.AnoxButton(
                    text = "Rename",
                    onClick = { if (title.isNotBlank()) onConfirm(title.trim()) },
                    enabled = title.isNotBlank(),
                )
            }
        }
    }
}
