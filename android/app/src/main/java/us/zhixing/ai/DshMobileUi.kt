package us.zhixing.ai

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import us.zhixing.ai.ui.components.DshSmallIconButton
import us.zhixing.ai.ui.components.DshTypingDots
import us.zhixing.ai.ui.markdown.MarkdownText
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/*
 * DSH Mobile UI port (MIT): adapted from adgry/dsh-mobile at
 * 5a24137267d4d7b6d426f24f152baa2ef6ccf5b5.
 *
 * The view layer is kept separate from the existing ServerApi / Keystore / SQLite
 * architecture. Unsupported DSH actions (pin, rename, attachments, message mutation)
 * are intentionally not shown until the backend has matching endpoints.
 */

@Composable
internal fun DshMobileConversationDrawer(
    conversations: List<Conversation>,
    selectedId: String?,
    loading: Boolean,
    creating: Boolean,
    sending: Boolean,
    onCreate: () -> Unit,
    onRefresh: () -> Unit,
    onSelect: (Conversation) -> Unit,
    onDelete: (Conversation) -> Unit,
    onOpenSettings: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    var query by remember { mutableStateOf("") }
    var deleteMenuId by remember { mutableStateOf<String?>(null) }
    val visible = remember(conversations, query) {
        val needle = query.trim()
        if (needle.isBlank()) conversations
        else conversations.filter { it.title.contains(needle, ignoreCase = true) }
    }

    ModalDrawerSheet(
        modifier = Modifier.width(320.dp).fillMaxHeight(),
        drawerContainerColor = scheme.surfaceContainerLow,
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 24.dp, end = 12.dp, top = 20.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "知行 AI",
                        style = MaterialTheme.typography.titleLarge,
                        color = scheme.onSurface,
                    )
                    Text(
                        text = if (query.isBlank()) {
                            conversations.size.toString() + " 个对话"
                        } else {
                            visible.size.toString() + " / " + conversations.size + " 个对话"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = scheme.onSurfaceVariant,
                    )
                }
                DshSmallIconButton(
                    icon = Icons.Outlined.Refresh,
                    contentDescription = "刷新会话",
                    onClick = onRefresh,
                    enabled = !loading,
                    size = 42.dp,
                    iconSize = 20.dp,
                )
                DshSmallIconButton(
                    icon = Icons.Outlined.Settings,
                    contentDescription = "设置",
                    onClick = onOpenSettings,
                    size = 42.dp,
                    iconSize = 21.dp,
                )
            }

            TextButton(
                onClick = onCreate,
                enabled = !creating && !sending,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 4.dp),
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (creating) "正在新建…" else "新建对话", style = MaterialTheme.typography.labelLarge)
            }

            if (conversations.size > 3) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("搜索对话") },
                    leadingIcon = {
                        Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 8.dp),
                )
            }

            if (visible.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 36.dp),
                    ) {
                        Icon(
                            imageVector = if (query.isBlank()) Icons.Outlined.ChatBubbleOutline else Icons.Outlined.Search,
                            contentDescription = null,
                            tint = scheme.primary.copy(alpha = 0.75f),
                            modifier = Modifier.size(46.dp),
                        )
                        Spacer(Modifier.height(16.dp))
                        Text(
                            text = if (query.isBlank()) "还没有对话" else "没有匹配的对话",
                            style = MaterialTheme.typography.titleMedium,
                            color = scheme.onSurface,
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = if (query.isBlank()) "发一条消息就会自动创建。" else "换个关键词试试。",
                            style = MaterialTheme.typography.bodyMedium,
                            color = scheme.onSurfaceVariant,
                        )
                        if (loading) {
                            Spacer(Modifier.height(12.dp))
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    items(items = visible, key = { it.id }) { conversation ->
                        NavigationDrawerItem(
                            selected = conversation.id == selectedId,
                            onClick = { if (!sending) onSelect(conversation) },
                            shape = RoundedCornerShape(12.dp),
                            colors = NavigationDrawerItemDefaults.colors(
                                selectedContainerColor = scheme.primaryContainer.copy(alpha = 0.75f),
                            ),
                            label = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = conversation.title.ifBlank { "新对话" },
                                            style = MaterialTheme.typography.bodyLarge.copy(
                                                fontWeight = if (conversation.id == selectedId) FontWeight.SemiBold else FontWeight.Normal,
                                            ),
                                            color = if (conversation.id == selectedId) scheme.onPrimaryContainer else scheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = dshMobileRelativeTime(conversation.updatedAt),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (conversation.id == selectedId) {
                                                scheme.onPrimaryContainer.copy(alpha = 0.75f)
                                            } else {
                                                scheme.onSurfaceVariant
                                            },
                                            maxLines = 1,
                                        )
                                    }
                                    Box {
                                        DshSmallIconButton(
                                            icon = Icons.Outlined.MoreVert,
                                            contentDescription = "对话操作",
                                            onClick = { deleteMenuId = conversation.id },
                                            enabled = !sending,
                                            size = 30.dp,
                                            iconSize = 17.dp,
                                        )
                                        DropdownMenu(
                                            expanded = deleteMenuId == conversation.id,
                                            onDismissRequest = { deleteMenuId = null },
                                        ) {
                                            DropdownMenuItem(
                                                text = { Text("删除对话", color = scheme.error) },
                                                leadingIcon = {
                                                    Icon(Icons.Outlined.Delete, contentDescription = null, tint = scheme.error)
                                                },
                                                onClick = {
                                                    deleteMenuId = null
                                                    onDelete(conversation)
                                                },
                                            )
                                        }
                                    }
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}

/** DSH Mobile's compact composer, with voice input kept and unavailable upload actions omitted. */
@Composable
internal fun DshMobileComposer(
    draft: String,
    onDraftChange: (String) -> Unit,
    useAgent: Boolean,
    sending: Boolean,
    onSend: () -> Unit,
    onStop: () -> Unit,
    onVoice: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val canSend = draft.isNotBlank() && !sending

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = scheme.surface,
    ) {
        Column(
            modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 6.dp, bottom = 8.dp),
        ) {
            Row(verticalAlignment = Alignment.Bottom) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .background(scheme.surfaceContainerHigh, RoundedCornerShape(22.dp))
                        .border(1.dp, scheme.outlineVariant.copy(alpha = 0.5f), RoundedCornerShape(22.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    if (draft.isEmpty()) {
                        Text(
                            text = if (useAgent) "描述你希望 Agent 完成的任务…" else "发消息…",
                            style = MaterialTheme.typography.bodyLarge,
                            color = scheme.onSurfaceVariant.copy(alpha = 0.65f),
                        )
                    }
                    BasicTextField(
                        value = draft,
                        onValueChange = onDraftChange,
                        enabled = !sending,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            color = scheme.onSurface,
                            lineHeight = 25.sp,
                        ),
                        cursorBrush = SolidColor(scheme.primary),
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            imeAction = ImeAction.Send,
                        ),
                        keyboardActions = KeyboardActions(onSend = { if (canSend) onSend() }),
                        singleLine = false,
                        maxLines = 6,
                        modifier = Modifier.fillMaxWidth().height(24.dp).then(
                            Modifier,
                        ),
                    )
                }

                if (draft.isBlank() && !sending) {
                    DshSmallIconButton(
                        icon = Icons.Outlined.Mic,
                        contentDescription = "语音输入",
                        onClick = onVoice,
                        size = 40.dp,
                        iconSize = 21.dp,
                        tint = scheme.onSurfaceVariant,
                    )
                }

                Spacer(Modifier.width(4.dp))
                val sendBackground = when {
                    sending -> scheme.errorContainer
                    canSend -> scheme.primary
                    else -> scheme.surfaceContainerHighest
                }
                val sendTint = when {
                    sending -> scheme.error
                    canSend -> scheme.onPrimary
                    else -> scheme.onSurfaceVariant.copy(alpha = 0.5f)
                }
                Box(
                    modifier = Modifier
                        .padding(bottom = 1.dp)
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(sendBackground)
                        .clickable(enabled = canSend || sending) {
                            if (sending) onStop() else if (canSend) onSend()
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (sending) Icons.Rounded.Stop else Icons.Filled.ArrowUpward,
                        contentDescription = if (sending) "停止生成" else "发送",
                        tint = sendTint,
                        modifier = Modifier.size(21.dp),
                    )
                }
            }
        }
    }
}

/** DSH Mobile message-row layout mapped onto the server-owned message DTO. */
@Composable
internal fun DshMobileMessageItem(
    message: ChatMessage,
    onCopy: (String) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    if (message.role.equals("user", ignoreCase = true)) {
        var actionsVisible by remember(message.id) { mutableStateOf(false) }
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.End,
        ) {
            if (message.content.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .widthIn(max = 320.dp)
                        .background(
                            scheme.primaryContainer,
                            RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 6.dp),
                        )
                        .clickable { actionsVisible = !actionsVisible }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    SelectionContainer {
                        Text(
                            text = message.content,
                            style = MaterialTheme.typography.bodyLarge,
                            color = scheme.onPrimaryContainer,
                        )
                    }
                }
            }
            AnimatedVisibility(visible = actionsVisible) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 2.dp),
                ) {
                    Text(
                        text = dshMobileMessageTime(message.createdAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant,
                    )
                    DshSmallIconButton(
                        icon = Icons.Outlined.ContentCopy,
                        contentDescription = "复制消息",
                        onClick = {
                            onCopy(message.content)
                            actionsVisible = false
                        },
                        size = 32.dp,
                        iconSize = 17.dp,
                    )
                }
            }
        }
    } else {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (message.reasoning.isNotBlank()) {
                DshReasoningBlock(
                    reasoning = message.reasoning,
                    streaming = false,
                    hasAnswer = message.content.isNotBlank(),
                )
            }
            if (message.content.isNotBlank()) {
                SelectionContainer {
                    MarkdownText(
                        markdown = message.content,
                        color = scheme.onSurface,
                        style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 25.sp),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 1.dp),
                    horizontalArrangement = androidx.compose.foundation.layout.Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    DshSmallIconButton(
                        icon = Icons.Outlined.ContentCopy,
                        contentDescription = "复制回复",
                        onClick = { onCopy(message.content) },
                    )
                }
            }
        }
    }
}

@Composable
internal fun DshMobileWelcomePane(
    onSuggestion: (String) -> Unit,
) {
    val suggestions = listOf(
        "用一段话解释一下 Transformer 的注意力机制",
        "帮我写一个 Kotlin 的防抖函数，带单元测试",
        "把这段需求整理成任务清单：",
    )
    Column(
        modifier = Modifier.padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(58.dp)
                .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = androidx.compose.material.icons.Icons.Outlined.AutoAwesome,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(28.dp),
            )
        }
        Spacer(Modifier.height(18.dp))
        Text(
            text = "开始新的对话",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "DeepSeek",
            style = MaterialTheme.typography.labelMedium.copy(fontFamily = us.zhixing.ai.ui.theme.DshMonoFamily),
            color = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.height(26.dp))
        suggestions.forEach { suggestion ->
            Text(
                text = suggestion,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
                    .background(MaterialTheme.colorScheme.surfaceContainer, RoundedCornerShape(12.dp))
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                        RoundedCornerShape(12.dp),
                    )
                    .clickable { onSuggestion(suggestion) }
                    .padding(horizontal = 14.dp, vertical = 11.dp),
            )
        }
    }
}

private fun dshMobileRelativeTime(value: String): String {
    val instant = runCatching { Instant.parse(value) }.getOrNull()
        ?: return value.take(16).replace('T', ' ')
    return runCatching {
        val now = Instant.now()
        val minutes = java.time.Duration.between(instant, now).toMinutes()
        when {
            minutes < 1 -> "刚刚"
            minutes < 60 -> minutes.toString() + " 分钟前"
            minutes < 24 * 60 -> (minutes / 60).toString() + " 小时前"
            else -> DateTimeFormatter.ofPattern("MM-dd")
                .withZone(ZoneId.systemDefault())
                .format(instant)
        }
    }.getOrDefault(value.take(16))
}

private fun dshMobileMessageTime(value: String): String {
    val instant = runCatching { Instant.parse(value) }.getOrNull() ?: return value.take(16)
    return DateTimeFormatter.ofPattern("HH:mm")
        .withZone(ZoneId.systemDefault())
        .format(instant)
}
