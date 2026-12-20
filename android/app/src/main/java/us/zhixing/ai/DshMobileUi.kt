package us.zhixing.ai

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import us.zhixing.ai.ui.components.DshSmallIconButton
import us.zhixing.ai.ui.theme.SimpleChatBubbleOut
import us.zhixing.ai.ui.theme.SimpleChatContainerShape
import us.zhixing.ai.ui.theme.SimpleChatMenuShape
import us.zhixing.ai.ui.theme.SimpleChatPillShape
import us.zhixing.ai.ui.theme.SimpleChatPalette
import us.zhixing.ai.ui.theme.SimpleChatSpace
import us.zhixing.ai.ui.markdown.MarkdownText
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.delay

/*
 * Hybrid chat UI adapters:
 * - The conversation drawer retains the DSH Mobile MIT implementation
 *   (adgry/dsh-mobile, 5a24137267d4d7b6d426f24f152baa2ef6ccf5b5).
 * - The welcome state, message bubble geometry, typography and composer follow
 *   Pokanshuu/Simple-Chat v1.1.3 (MIT), ce0e5f830794d1708ad38a6c5bb13d748ffa8ce5.
 *
 * All components map to Zhixing's server-owned DTOs. Pairing, ServerApi,
 * Keystore tokens, SSE and SQLite history remain in the existing architecture.
 */

@Composable
internal fun DshMobileConversationDrawer(
    conversations: List<Conversation>,
    selectedId: String?,
    loading: Boolean,
    creating: Boolean,
    sending: Boolean,
    searchResults: List<MessageSearchResult>,
    searchingMessages: Boolean,
    searchError: String?,
    onSearchMessages: (String) -> Unit,
    onOpenSearchResult: (MessageSearchResult) -> Unit,
    onCreate: () -> Unit,
    onRefresh: () -> Unit,
    onSelect: (Conversation) -> Unit,
    onDelete: (Conversation) -> Unit,
    onOpenSettings: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    var query by remember { mutableStateOf("") }
    var deleteMenuId by remember { mutableStateOf<String?>(null) }
    val cleanedQuery = query.trim()
    val visible = remember(conversations, query) {
        if (cleanedQuery.isBlank()) conversations
        else conversations.filter { it.title.contains(cleanedQuery, ignoreCase = true) }
    }
    LaunchedEffect(cleanedQuery) {
        if (cleanedQuery.length < 2) {
            onSearchMessages("")
        } else {
            delay(320)
            onSearchMessages(cleanedQuery)
        }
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

            if (conversations.isNotEmpty()) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("搜索会话标题和消息内容") },
                    leadingIcon = {
                        Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 8.dp),
                )
            }

            if (visible.isEmpty() && searchResults.isEmpty() && !searchingMessages && searchError.isNullOrBlank()) {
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
                    if (cleanedQuery.length >= 2) {
                        item(key = "message-search-heading") {
                            Text(
                                text = "消息匹配",
                                style = MaterialTheme.typography.labelMedium,
                                color = scheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 12.dp, top = 8.dp, bottom = 4.dp),
                            )
                        }
                        if (searchingMessages) {
                            item(key = "message-search-loading") {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                    Spacer(Modifier.width(8.dp))
                                    Text("正在搜索消息…", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                        if (!searchError.isNullOrBlank()) {
                            item(key = "message-search-error") {
                                Text(
                                    text = searchError,
                                    color = scheme.error,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                )
                            }
                        }
                        items(items = searchResults, key = { "hit:${it.messageId}" }) { hit ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = !sending) { onOpenSearchResult(hit) },
                                shape = RoundedCornerShape(12.dp),
                                color = scheme.surface,
                            ) {
                                Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = hit.conversationTitle,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = scheme.onSurface,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = if (hit.role.equals("user", true)) "你" else "知行 AI",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = scheme.primary,
                                        )
                                    }
                                    Text(
                                        text = hit.snippet,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = scheme.onSurfaceVariant,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(top = 4.dp),
                                    )
                                    Text(
                                        text = dshMobileRelativeTime(hit.createdAt),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = scheme.outline,
                                        modifier = Modifier.padding(top = 4.dp),
                                    )
                                }
                            }
                        }
                        if (visible.isNotEmpty()) {
                            item(key = "title-search-heading") {
                                Text(
                                    text = "会话标题",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = scheme.onSurfaceVariant,
                                    modifier = Modifier.padding(start = 12.dp, top = 10.dp, bottom = 4.dp),
                                )
                            }
                        } else if (searchResults.isEmpty() && !searchingMessages && searchError.isNullOrBlank()) {
                            item(key = "message-search-empty") {
                                Text(
                                    text = "没有找到匹配的消息或会话标题",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = scheme.onSurfaceVariant,
                                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                                )
                            }
                        }
                    }
                    items(items = visible, key = { "conversation:${it.id}" }) { conversation ->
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

/** SimpleChat-style composer with a measured, expandable settings panel below the input card. */
@Composable
internal fun DshMobileComposer(
    draft: String,
    onDraftChange: (String) -> Unit,
    useAgent: Boolean,
    thinkingEnabled: Boolean,
    onOpenSettings: () -> Unit,
    onSelectNormal: () -> Unit,
    onSelectAgent: () -> Unit,
    onSetThinking: (Boolean) -> Unit,
    models: List<ServerModel>,
    modelsLoading: Boolean,
    modelsError: String?,
    onRefreshModels: () -> Unit,
    sending: Boolean,
    onSend: () -> Unit,
    onStop: () -> Unit,
    onVoice: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val canSend = draft.isNotBlank() && !sending
    val modeActive = useAgent || thinkingEnabled
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    var settingsExpanded by remember { mutableStateOf(false) }

    BackHandler(enabled = settingsExpanded) {
        settingsExpanded = false
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = scheme.background,
    ) {
        Column(
            modifier = Modifier.padding(
                start = SimpleChatSpace.Screen,
                end = SimpleChatSpace.Screen,
                top = 8.dp,
                bottom = 10.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Keep the input card separate from the expandable settings card.
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(elevation = 4.dp, shape = SimpleChatContainerShape, clip = false)
                    .background(scheme.surface, SimpleChatContainerShape)
                    .border(1.dp, scheme.outline, SimpleChatContainerShape)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    if (draft.isEmpty()) {
                        Text(
                            text = if (useAgent) "描述你希望 Agent 完成的任务…" else "发消息…",
                            style = MaterialTheme.typography.bodyLarge,
                            color = scheme.onSurfaceVariant,
                        )
                    }
                    BasicTextField(
                        value = draft,
                        onValueChange = onDraftChange,
                        enabled = !sending,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            color = scheme.onSurface,
                            lineHeight = MaterialTheme.typography.bodyLarge.lineHeight,
                        ),
                        cursorBrush = SolidColor(scheme.primary),
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            imeAction = ImeAction.Send,
                        ),
                        keyboardActions = KeyboardActions(onSend = { if (canSend) onSend() }),
                        singleLine = false,
                        maxLines = 6,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 26.dp, max = 160.dp)
                            .onFocusChanged { focusState ->
                                if (focusState.isFocused) settingsExpanded = false
                            },
                    )
                }

                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SimpleChatRoundAction(
                        icon = Icons.Outlined.Settings,
                        description = "对话设置",
                        onClick = onOpenSettings,
                        tint = scheme.onSurface,
                        outline = scheme.outline,
                    )

                    Row(
                        modifier = Modifier
                            .height(32.dp)
                            .clip(SimpleChatPillShape)
                            .background(if (modeActive) scheme.secondaryContainer else Color.Transparent)
                            .border(
                                1.dp,
                                if (modeActive) scheme.primary else scheme.outline,
                                SimpleChatPillShape,
                            )
                            .clickable {
                                val opening = !settingsExpanded
                                if (opening) {
                                    keyboardController?.hide()
                                    focusManager.clearFocus()
                                }
                                settingsExpanded = opening
                            }
                            .padding(horizontal = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = "聊天设置",
                            tint = if (modeActive) scheme.primary else scheme.onSurface,
                            modifier = Modifier.size(17.dp),
                        )
                        Icon(
                            imageVector = Icons.Outlined.ExpandMore,
                            contentDescription = if (settingsExpanded) "收起设置" else "展开设置",
                            tint = if (modeActive) scheme.primary else scheme.onSurface,
                            modifier = Modifier.size(14.dp),
                        )
                    }

                    Spacer(Modifier.weight(1f))

                    if (draft.isBlank() && !sending) {
                        SimpleChatRoundAction(
                            icon = Icons.Outlined.Mic,
                            description = "语音输入",
                            onClick = onVoice,
                            tint = scheme.onSurface,
                            outline = scheme.outline,
                        )
                    }

                    val sendBackground = if (canSend || sending) scheme.primary else scheme.surfaceVariant
                    val sendTint = if (canSend || sending) scheme.onPrimary else scheme.onSurfaceVariant
                    Box(
                        modifier = Modifier
                            .size(32.dp)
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
                            modifier = Modifier.size(if (sending) 16.dp else 19.dp),
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = settingsExpanded,
                enter = expandVertically(animationSpec = tween(220)) + fadeIn(animationSpec = tween(160)),
                exit = shrinkVertically(animationSpec = tween(180)) + fadeOut(animationSpec = tween(120)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                ComposerSettingsPanel(
                    useAgent = useAgent,
                    thinkingEnabled = thinkingEnabled,
                    onSelectNormal = onSelectNormal,
                    onSelectAgent = onSelectAgent,
                    onSetThinking = onSetThinking,
                    models = models,
                    modelsLoading = modelsLoading,
                    modelsError = modelsError,
                    onRefreshModels = onRefreshModels,
                    sending = sending,
                )
            }
        }
    }
}

@Composable
internal fun DshUsageContextPanel(
    messages: List<ChatMessage>,
    draft: String,
    contextWindowTokens: Long?,
    onHide: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    // The server currently sends at most the latest 40 messages to the model.
    // Estimate the same visible history plus the unsent draft; tokenization and
    // hidden system/tool prompt overhead remain approximate and are labelled.
    val conversationText = remember(messages, draft) {
        messages.takeLast(40).joinToString("\n") { it.content } + "\n" + draft
    }
    val estimatedTokens = remember(conversationText) {
        if (conversationText.isBlank()) 0L else {
            val cjk = conversationText.count { ch ->
                ch.code in 0x3400..0x4DBF ||
                    ch.code in 0x4E00..0x9FFF ||
                    ch.code in 0xF900..0xFAFF
            }
            val other = conversationText.length - cjk
            (cjk + (other + 3) / 4 + 64).toLong()
        }
    }
    val inputTokens = remember(messages) {
        messages.mapNotNull { it.usage }.sumOf { it.inputTokens.toLong() }
    }
    val outputTokens = remember(messages) {
        messages.mapNotNull { it.usage }.sumOf { it.outputTokens.toLong() }
    }
    val totalTokens = inputTokens + outputTokens
    val usageRecords = remember(messages) { messages.count { it.usage != null } }
    val capacity = contextWindowTokens?.takeIf { it > 0L }
    val remainingTokens = capacity?.let { (it - estimatedTokens).coerceAtLeast(0L) }
    val cachedTokens = remember(messages) {
        messages.mapNotNull { it.usage }.sumOf { it.cachedInputTokens.toLong() }
    }
    val thinkingTokens = remember(messages) {
        messages.mapNotNull { it.usage }.sumOf { it.thinkingTokens.toLong() }
    }
    val ratio = if (capacity != null) {
        (estimatedTokens.toFloat() / capacity.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = SimpleChatSpace.Screen, vertical = 5.dp)
            .border(1.dp, scheme.outlineVariant.copy(alpha = 0.8f), RoundedCornerShape(20.dp))
            .background(scheme.surface, RoundedCornerShape(20.dp))
            .padding(horizontal = 15.dp, vertical = 13.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "上下文占用",
                color = scheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.weight(1f))
            TextButton(
                onClick = onHide,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
            ) {
                Text("隐藏", style = MaterialTheme.typography.labelMedium)
            }
            Text(
                if (capacity != null) "${(ratio * 100).toInt()}%" else "容量未知",
                color = scheme.primary,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(CircleShape)
                .background(scheme.surfaceContainerHighest),
        ) {
            if (capacity != null && ratio > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(ratio)
                        .height(8.dp)
                        .background(scheme.primary, CircleShape),
                )
            }
        }
        Text(
            if (capacity != null) {
                formatUsageNumber(estimatedTokens) + " / " + formatUsageNumber(capacity) + " tokens（估算）"
            } else {
                formatUsageNumber(estimatedTokens) + " tokens（估算）；当前模型未声明上下文容量"
            },
            color = scheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
        )
        if (remainingTokens != null) {
            UsageStatRow(
                label = "预计剩余容量",
                value = formatUsageNumber(remainingTokens) + " tokens",
                scheme = scheme,
            )
        }

        HorizontalDivider(color = SimpleChatPalette.Divider, thickness = 1.dp)

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "对话统计",
                color = scheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.weight(1f))
            Text(
                if (usageRecords > 0) "真实 usage" else "暂无计费数据",
                color = scheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelSmall,
            )
        }
        UsageStatRow("累计 Token 用量", formatUsageNumber(totalTokens) + " tokens", scheme)
        UsageStatRow("输入 / 输出", formatUsageNumber(inputTokens) + " / " + formatUsageNumber(outputTokens), scheme)
        UsageStatRow("缓存 / 思考", formatUsageNumber(cachedTokens) + " / " + formatUsageNumber(thinkingTokens), scheme)
        UsageStatRow("消息条数", messages.size.toString() + " 条", scheme)
        Text(
            "用量为已保存回复的真实 Provider usage；上下文按最近 40 条可见消息粗略估算，不含隐藏系统 / 工具提示词。",
            color = scheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Composable
private fun UsageStatRow(
    label: String,
    value: String,
    scheme: androidx.compose.material3.ColorScheme,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, color = scheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        Text(value, color = scheme.onSurface, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
    }
}

private fun formatUsageNumber(value: Long): String = "%,d".format(value)

@Composable
private fun ComposerSettingsPanel(
    useAgent: Boolean,
    thinkingEnabled: Boolean,
    onSelectNormal: () -> Unit,
    onSelectAgent: () -> Unit,
    onSetThinking: (Boolean) -> Unit,
    models: List<ServerModel>,
    modelsLoading: Boolean,
    modelsError: String?,
    onRefreshModels: () -> Unit,
    sending: Boolean,
) {
    val scheme = MaterialTheme.colorScheme
    var sliderPosition by remember(thinkingEnabled) {
        mutableStateOf(if (thinkingEnabled) 1f else 0f)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = SimpleChatContainerShape,
        color = scheme.surface,
        border = BorderStroke(1.dp, scheme.outline),
        shadowElevation = 2.dp,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    "对话模式",
                    color = scheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.weight(1f),
                )
                ComposerModeChoice(
                    label = "普通对话",
                    selected = !useAgent,
                    enabled = !sending,
                    onClick = onSelectNormal,
                )
                ComposerModeChoice(
                    label = "联网 Agent",
                    selected = useAgent,
                    enabled = !sending,
                    onClick = onSelectAgent,
                )
            }

            HorizontalDivider(color = SimpleChatPalette.Divider, thickness = 1.dp)

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "思考档位",
                        color = scheme.onSurfaceVariant,
                        style = MaterialTheme.typography.labelLarge,
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        if (thinkingEnabled) "开启" else "关闭",
                        color = if (thinkingEnabled) scheme.primary else scheme.onSurfaceVariant,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Medium,
                    )
                }
                Slider(
                    value = sliderPosition,
                    onValueChange = { sliderPosition = it },
                    onValueChangeFinished = {
                        val enabled = sliderPosition >= 0.5f
                        if (!useAgent && !sending) onSetThinking(enabled)
                        sliderPosition = if (enabled) 1f else 0f
                    },
                    enabled = !useAgent && !sending,
                    valueRange = 0f..1f,
                    steps = 0,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "关闭",
                        color = scheme.onSurfaceVariant,
                        style = MaterialTheme.typography.labelMedium,
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        "开启",
                        color = scheme.onSurfaceVariant,
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
                Text(
                    if (useAgent) {
                        "联网 Agent 使用服务端托管搜索，当前不单独调整思考模式。"
                    } else {
                        "当前服务端支持思考开关；开启后使用服务端默认思考强度。"
                    },
                    color = scheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                )
            }

            HorizontalDivider(color = SimpleChatPalette.Divider, thickness = 1.dp)

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "模型",
                    color = scheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelLarge,
                )
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onRefreshModels, enabled = !modelsLoading) {
                    if (modelsLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(15.dp),
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp),
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(if (modelsLoading) "正在刷新" else "刷新列表")
                }
            }

            when {
                models.isNotEmpty() -> models.forEach { model ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(
                                if (model.selected) scheme.primaryContainer
                                else scheme.surfaceContainerLow
                            )
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                model.name,
                                color = if (model.selected) scheme.primary else scheme.onSurface,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                model.id,
                                color = scheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        if (model.selected) {
                            Icon(
                                imageVector = Icons.Outlined.Check,
                                contentDescription = "当前使用",
                                tint = scheme.primary,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }
                modelsLoading -> {
                    Text(
                        "正在读取服务端模型配置…",
                        color = scheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                else -> {
                    Text(
                        modelsError ?: "暂时无法读取模型配置，请检查服务端连接。",
                        color = scheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            if (models.size == 1) {
                Text(
                    "当前服务端配置了一个可用模型；多模型切换尚未开放。",
                    color = scheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

@Composable
private fun ComposerModeChoice(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val foreground = if (selected) scheme.primary else scheme.onSurfaceVariant
    Row(
        modifier = Modifier
            .clip(SimpleChatPillShape)
            .background(if (selected) scheme.secondaryContainer else Color.Transparent)
            .border(
                1.dp,
                if (selected) scheme.primary else scheme.outline,
                SimpleChatPillShape,
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            color = if (enabled) foreground else foreground.copy(alpha = 0.4f),
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
        )
    }
}

/**
 * SimpleChat-style floating menu card used by the top-bar overflow menu.
 * Avoids Material3 DropdownMenu's default tonal grey panel and oversized item layout.
 */
@Composable
internal fun SimpleChatPopupCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier,
        shape = SimpleChatMenuShape,
        color = SimpleChatPalette.SettingsBackground,
        border = BorderStroke(1.dp, SimpleChatPalette.Outline),
        shadowElevation = 8.dp,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 6.dp),
            content = content,
        )
    }
}

@Composable
internal fun SimpleChatPopupItem(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    labelColor: Color = MaterialTheme.colorScheme.onSurface,
    trailingLabel: String? = null,
    height: androidx.compose.ui.unit.Dp = 52.dp,
) {
    val shownColor = if (enabled) labelColor else labelColor.copy(alpha = 0.38f)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = shownColor,
                modifier = Modifier.size(20.dp),
            )
        }
        Text(
            text = label,
            color = shownColor,
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (trailingLabel != null) {
            Text(
                text = trailingLabel,
                color = if (enabled) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
            )
        }
    }
}

/** DSH Mobile message-row layout mapped onto the server-owned message DTO. */
@Composable
internal fun DshMobileMessageItem(
    message: ChatMessage,
    onCopy: (String) -> Unit,
    onShare: (String) -> Unit,
    isSearchHighlight: Boolean = false,
) {
    val scheme = MaterialTheme.colorScheme
    if (message.role.equals("user", ignoreCase = true)) {
        var actionsVisible by remember(message.id) { mutableStateOf(false) }
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val bubbleMaxWidth = maxWidth * 0.82f
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.End,
            ) {
                if (message.content.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .widthIn(max = bubbleMaxWidth)
                            .background(
                                if (isSearchHighlight) scheme.secondaryContainer else SimpleChatPalette.UserBubble,
                                SimpleChatBubbleOut,
                            )
                            .border(
                                width = if (isSearchHighlight) 1.dp else 0.dp,
                                color = if (isSearchHighlight) scheme.primary.copy(alpha = 0.65f) else Color.Transparent,
                                shape = SimpleChatBubbleOut,
                            )
                            .clickable { actionsVisible = !actionsVisible }
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                    ) {
                        SelectionContainer {
                            Text(
                                text = message.content,
                                style = MaterialTheme.typography.bodyLarge,
                                color = SimpleChatPalette.TextPrimary,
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
                        DshSmallIconButton(
                            icon = Icons.Outlined.Share,
                            contentDescription = "分享消息",
                            onClick = {
                                onShare(message.content)
                                actionsVisible = false
                            },
                            size = 32.dp,
                            iconSize = 17.dp,
                        )
                    }
                }
            }
        }
    } else {
        Column(
            modifier = if (isSearchHighlight) {
                Modifier
                    .fillMaxWidth()
                    .background(scheme.secondaryContainer.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                    .border(1.dp, scheme.primary.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                    .padding(10.dp)
            } else {
                Modifier.fillMaxWidth()
            },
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
                        style = MaterialTheme.typography.bodyLarge.copy(
                            lineHeight = MaterialTheme.typography.bodyLarge.lineHeight,
                        ),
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
                    DshSmallIconButton(
                        icon = Icons.Outlined.Share,
                        contentDescription = "分享回复",
                        onClick = { onShare(message.content) },
                    )
                }
                message.usage?.let { usage ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "${usage.totalTokens} tokens",
                            color = scheme.primary,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "输入 ${usage.inputTokens} · 输出 ${usage.outputTokens}",
                            color = scheme.onSurfaceVariant,
                            style = MaterialTheme.typography.labelSmall,
                        )
                        if (usage.cachedInputTokens > 0) {
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "缓存 ${usage.cachedInputTokens}",
                                color = scheme.onSurfaceVariant,
                                style = MaterialTheme.typography.labelSmall,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun DshMobileWelcomePane(
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = Icons.Outlined.ChatBubbleOutline,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(44.dp),
        )
        Spacer(Modifier.height(18.dp))
        Text(
            text = "一起对话，开始创作吧",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
    }
}

@Composable
private fun SimpleChatRoundAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    onClick: () -> Unit,
    tint: Color,
    outline: Color,
) {
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .border(1.dp, outline, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = tint,
            modifier = Modifier.size(18.dp),
        )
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
