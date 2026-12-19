package us.zhixing.ai

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Call
import us.zhixing.ai.ui.components.DshSmallIconButton
import us.zhixing.ai.ui.theme.DshMonoFamily
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val DshBlue = Color(0xFF4D6BFE)
private val DshInk = Color(0xFF1A1B21)
private val DshLine = Color(0xFFE6E8F0)
private val DshBlueWash = Color(0xFFEAF0FF)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DshWorkspaceScreen(
    baseUrl: String,
    token: String,
    onRePair: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val listState = rememberLazyListState()
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    var conversations by remember { mutableStateOf<List<Conversation>>(emptyList()) }
    var selectedId by remember { mutableStateOf<String?>(null) }
    var messages by remember { mutableStateOf<List<ChatMessage>>(emptyList()) }
    var conversationsLoading by remember { mutableStateOf(true) }
    var messagesLoading by remember { mutableStateOf(false) }
    var creating by remember { mutableStateOf(false) }
    var sending by remember { mutableStateOf(false) }
    var stopRequested by remember { mutableStateOf(false) }
    var streamCall by remember { mutableStateOf<Call?>(null) }
    var draft by remember { mutableStateOf("") }
    var streamingContent by remember { mutableStateOf("") }
    var streamingReasoning by remember { mutableStateOf("") }
    var thinkingEnabled by remember { mutableStateOf(true) }
    var useAgent by remember { mutableStateOf(false) }
    var agentSteps by remember { mutableStateOf<List<String>>(emptyList()) }
    var pageError by remember { mutableStateOf<String?>(null) }
    var unauthorized by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<Conversation?>(null) }
    var showOverflow by remember { mutableStateOf(false) }
    var showModeMenu by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }

    val selectedConversation = conversations.firstOrNull { it.id == selectedId }
    val streamingLength = streamingContent.length + streamingReasoning.length

    suspend fun refreshList() {
        try {
            conversations = withContext(Dispatchers.IO) {
                ServerApi.listConversations(baseUrl, token)
            }
            if (selectedId != null && conversations.none { it.id == selectedId }) {
                selectedId = conversations.firstOrNull()?.id
            }
        } catch (error: Exception) {
            pageError = dshFriendlyError(error)
            unauthorized = error is ApiException && error.statusCode == 401
        } finally {
            conversationsLoading = false
        }
    }

    suspend fun refreshMessages(conversationId: String) {
        try {
            val latest = withContext(Dispatchers.IO) {
                ServerApi.getMessages(baseUrl, token, conversationId)
            }
            if (selectedId == conversationId) messages = latest
        } catch (error: Exception) {
            if (selectedId == conversationId) {
                pageError = dshFriendlyError(error)
                unauthorized = error is ApiException && error.statusCode == 401
            }
        } finally {
            if (selectedId == conversationId) messagesLoading = false
        }
    }

    LaunchedEffect(baseUrl, token) {
        conversationsLoading = true
        pageError = null
        refreshList()
        if (selectedId == null && pageError == null) {
            if (conversations.isNotEmpty()) {
                selectedId = conversations.first().id
            } else {
                // DSH opens a ready-to-use empty conversation on first launch.
                runCatching {
                    withContext(Dispatchers.IO) { ServerApi.createConversation(baseUrl, token) }
                }.onSuccess {
                    conversations = listOf(it)
                    selectedId = it.id
                }.onFailure {
                    pageError = dshFriendlyError(it)
                    unauthorized = it is ApiException && it.statusCode == 401
                }
            }
        }
    }

    LaunchedEffect(selectedId, baseUrl, token) {
        val id = selectedId
        if (id == null) {
            messages = emptyList()
            messagesLoading = false
        } else {
            messagesLoading = true
            messages = emptyList()
            pageError = null
            refreshMessages(id)
        }
    }

    DisposableEffect(selectedId) {
        onDispose {
            streamCall?.cancel()
            streamCall = null
        }
    }

    LaunchedEffect(messages.size, streamingLength, sending) {
        val count = listState.layoutInfo.totalItemsCount
        if (count > 0 && (sending || messages.isNotEmpty())) {
            listState.animateScrollToItem(count - 1)
        }
    }

    fun chooseConversation(conversation: Conversation) {
        if (sending) return
        selectedId = conversation.id
        draft = ""
        pageError = null
        scope.launch { drawerState.close() }
    }

    fun createNewConversation() {
        if (creating || sending) return
        scope.launch {
            creating = true
            pageError = null
            try {
                val created = withContext(Dispatchers.IO) {
                    ServerApi.createConversation(baseUrl, token)
                }
                conversations = listOf(created) + conversations
                selectedId = created.id
                messages = emptyList()
                draft = ""
                agentSteps = emptyList()
                drawerState.close()
            } catch (error: Exception) {
                pageError = dshFriendlyError(error)
                unauthorized = error is ApiException && error.statusCode == 401
            } finally {
                creating = false
            }
        }
    }

    fun deleteConversation(target: Conversation) {
        scope.launch {
            pageError = null
            try {
                withContext(Dispatchers.IO) {
                    ServerApi.deleteConversation(baseUrl, token, target.id)
                }
                conversations = conversations.filterNot { it.id == target.id }
                if (selectedId == target.id) {
                    selectedId = conversations.firstOrNull()?.id
                    messages = emptyList()
                }
            } catch (error: Exception) {
                pageError = dshFriendlyError(error)
                unauthorized = error is ApiException && error.statusCode == 401
            }
        }
    }

    fun startStreaming() {
        val conversationId = selectedId ?: return
        val prompt = draft.trim()
        if (prompt.isBlank() || sending) return

        pageError = null
        unauthorized = false
        sending = true
        stopRequested = false
        draft = ""
        streamingContent = ""
        streamingReasoning = ""
        agentSteps = if (useAgent) listOf("正在准备联网 Agent…") else emptyList()

        val listener = object : ChatStreamListener {
            override fun onUserMessage(message: ChatMessage) {
                scope.launch {
                    if (selectedId == conversationId && messages.none { it.id == message.id }) {
                        messages = messages + message
                    }
                }
            }

            override fun onDelta(content: String) {
                scope.launch {
                    if (selectedId == conversationId) streamingContent += content
                }
            }

            override fun onReasoning(content: String) {
                scope.launch {
                    if (selectedId == conversationId) streamingReasoning += content
                }
            }

            override fun onStatus(status: String) {
                scope.launch {
                    if (selectedId == conversationId && agentSteps.lastOrNull() != status) {
                        agentSteps = (agentSteps + status).takeLast(8)
                    }
                }
            }

            override fun onCompleted(message: ChatMessage?) {
                scope.launch {
                    if (selectedId == conversationId) {
                        sending = false
                        streamCall = null
                        streamingContent = ""
                        streamingReasoning = ""
                        stopRequested = false
                        refreshMessages(conversationId)
                        refreshList()
                    }
                }
            }

            override fun onFailure(error: Throwable) {
                scope.launch {
                    if (selectedId != conversationId) return@launch
                    sending = false
                    streamCall = null
                    streamingContent = ""
                    streamingReasoning = ""
                    if (stopRequested) {
                        pageError = null
                        stopRequested = false
                        delay(180)
                    } else {
                        pageError = dshFriendlyError(error)
                        unauthorized = error is ApiException && error.statusCode == 401
                    }
                    refreshMessages(conversationId)
                    refreshList()
                }
            }
        }

        streamCall = if (useAgent) {
            ServerApi.streamAgentChat(baseUrl, token, conversationId, prompt, listener)
        } else {
            ServerApi.streamChat(baseUrl, token, conversationId, prompt, listener, thinkingEnabled)
        }
    }

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        ModalNavigationDrawer(
            drawerState = drawerState,
            gesturesEnabled = !sending,
            scrimColor = Color(0x660F172A),
            drawerContent = {
                DshConversationDrawer(
                    conversations = conversations,
                    selectedId = selectedId,
                    loading = conversationsLoading,
                    creating = creating,
                    sending = sending,
                    onCreate = ::createNewConversation,
                    onRefresh = { scope.launch { conversationsLoading = true; refreshList() } },
                    onSelect = ::chooseConversation,
                    onDelete = { pendingDelete = it },
                    onOpenSettings = {
                        scope.launch { drawerState.close() }
                        showSettings = true
                    },
                )
            },
        ) {
            Scaffold(
                topBar = {
                    TopAppBar(
                        title = {
                            Box {
                                Column(
                                    modifier = Modifier
                                        .widthIn(max = 250.dp)
                                        .clickable { showModeMenu = true },
                                    verticalArrangement = Arrangement.spacedBy(1.dp),
                                ) {
                                    Text(
                                        selectedConversation?.title?.ifBlank { "新对话" } ?: "知行 AI",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            if (useAgent) "联网 Agent" else "DeepSeek · 普通对话",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            maxLines = 1,
                                        )
                                        Icon(
                                            imageVector = Icons.Outlined.ExpandMore,
                                            contentDescription = "切换模式",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(15.dp),
                                        )
                                    }
                                }
                                DropdownMenu(expanded = showModeMenu, onDismissRequest = { showModeMenu = false }) {
                                    DropdownMenuItem(
                                        text = { Text("普通对话") },
                                        onClick = { useAgent = false; showModeMenu = false },
                                    )
                                    DropdownMenuItem(
                                        text = { Text("联网 Agent") },
                                        onClick = { useAgent = true; showModeMenu = false },
                                    )
                                    HorizontalDivider()
                                    DropdownMenuItem(
                                        text = {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    Icons.Outlined.Psychology,
                                                    contentDescription = null,
                                                    tint = if (thinkingEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                                Spacer(Modifier.width(9.dp))
                                                Text("深度思考")
                                                Spacer(Modifier.width(16.dp))
                                                Text(
                                                    if (thinkingEnabled) "开启" else "关闭",
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    style = MaterialTheme.typography.labelSmall,
                                                )
                                            }
                                        },
                                        enabled = !useAgent && !sending,
                                        onClick = { thinkingEnabled = !thinkingEnabled; showModeMenu = false },
                                    )
                                }
                            }
                        },
                        navigationIcon = {
                            DshSmallIconButton(
                                icon = Icons.Outlined.Menu,
                                contentDescription = "会话列表",
                                onClick = { scope.launch { drawerState.open() } },
                                enabled = !sending,
                                size = 44.dp,
                                iconSize = 22.dp,
                                tint = MaterialTheme.colorScheme.onSurface,
                            )
                        },
                        actions = {
                            Box {
                                DshSmallIconButton(
                                    icon = Icons.Outlined.MoreVert,
                                    contentDescription = "更多操作",
                                    onClick = { showOverflow = true },
                                    size = 44.dp,
                                    iconSize = 22.dp,
                                    tint = MaterialTheme.colorScheme.onSurface,
                                )
                                DropdownMenu(expanded = showOverflow, onDismissRequest = { showOverflow = false }) {
                                    DropdownMenuItem(
                                        text = { Text("导出为 Markdown") },
                                        leadingIcon = { Icon(Icons.Outlined.ContentCopy, contentDescription = null) },
                                        enabled = messages.isNotEmpty() && !sending,
                                        onClick = {
                                            showOverflow = false
                                            val markdown = buildString {
                                                messages.forEach { message ->
                                                    append(if (message.role == "user") "## 你\n\n" else "## 知行 AI\n\n")
                                                    if (message.reasoning.isNotBlank()) {
                                                        append("<details><summary>思考过程</summary>\n\n")
                                                        append(message.reasoning)
                                                        append("\n\n</details>\n\n")
                                                    }
                                                    append(message.content)
                                                    append("\n\n")
                                                }
                                            }
                                            val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                                type = "text/markdown"
                                                putExtra(android.content.Intent.EXTRA_TEXT, markdown)
                                                putExtra(android.content.Intent.EXTRA_SUBJECT, selectedConversation?.title ?: "知行 AI 对话")
                                            }
                                            context.startActivity(android.content.Intent.createChooser(intent, "导出对话"))
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text("删除当前对话", color = MaterialTheme.colorScheme.error) },
                                        leadingIcon = { Icon(Icons.Outlined.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                                        enabled = selectedConversation != null && !sending,
                                        onClick = {
                                            showOverflow = false
                                            selectedConversation?.let { pendingDelete = it }
                                        },
                                    )
                                }
                            }
                            DshSmallIconButton(
                                icon = Icons.Outlined.Add,
                                contentDescription = "新建对话",
                                onClick = ::createNewConversation,
                                enabled = !creating && !sending,
                                size = 44.dp,
                                iconSize = 23.dp,
                                tint = MaterialTheme.colorScheme.onSurface,
                            )
                        },
                        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
                    )
                },
                bottomBar = {
                    Column(Modifier.navigationBarsPadding()) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                        DshComposer(
                            draft = draft,
                            onDraftChange = { draft = it },
                            useAgent = useAgent,
                            sending = sending,
                            stopRequested = stopRequested,
                            onSend = ::startStreaming,
                            onStop = {
                                stopRequested = true
                                streamCall?.cancel()
                            },
                        )
                    }
                },
                containerColor = MaterialTheme.colorScheme.surface,
            ) { padding ->
                Box(Modifier.fillMaxSize().padding(padding)) {
                    when {
                        messagesLoading && messages.isEmpty() -> {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(modifier = Modifier.size(25.dp), strokeWidth = 2.dp)
                            }
                        }
                        messages.isEmpty() && !sending && pageError == null -> {
                            DshWelcomePane(onSuggestion = { draft = it })
                        }
                        else -> {
                            LazyColumn(
                                state = listState,
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 20.dp),
                                verticalArrangement = Arrangement.spacedBy(18.dp),
                            ) {
                                items(messages, key = { it.id }) { message ->
                                    DshChatMessageRow(message = message) { copied ->
                                        clipboard.setText(AnnotatedString(copied))
                                    }
                                }
                                if (agentSteps.isNotEmpty()) {
                                    item(key = "agent-activity") {
                                        DshAgentActivityCard(steps = agentSteps, running = sending)
                                    }
                                }
                                if (sending) {
                                    item(key = "streaming-assistant") {
                                        DshStreamingAssistantRow(
                                            content = streamingContent,
                                            reasoning = streamingReasoning,
                                        ) { copied ->
                                            clipboard.setText(AnnotatedString(copied))
                                        }
                                    }
                                }
                                item(key = "tail") { Spacer(Modifier.height(5.dp)) }
                            }
                        }
                    }

                    if (!pageError.isNullOrBlank()) {
                        Surface(
                            modifier = Modifier.align(Alignment.TopCenter).padding(12.dp).widthIn(max = 520.dp),
                            color = Color(0xFFFFF0EF),
                            shape = RoundedCornerShape(14.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFF3D3D0)),
                        ) {
                            Column(Modifier.padding(12.dp)) {
                                Text(pageError.orEmpty(), color = Color(0xFF9E3D38), style = MaterialTheme.typography.bodySmall)
                                if (unauthorized) {
                                    TextButton(onClick = onRePair) { Text("重新配对") }
                                } else {
                                    TextButton(onClick = {
                                        scope.launch {
                                            selectedId?.let { refreshMessages(it) }
                                            refreshList()
                                        }
                                    }) { Text("重试") }
                                }
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = showSettings,
            enter = slideInHorizontally(tween(220)) { it / 3 } + fadeIn(tween(220)),
            exit = slideOutHorizontally(tween(180)) { it / 4 } + fadeOut(tween(150)),
            modifier = Modifier.fillMaxSize(),
        ) {
            DshConnectionSettings(
                baseUrl = baseUrl,
                onBack = { showSettings = false },
                onRePair = {
                    showSettings = false
                    onRePair()
                },
            )
        }
    }

    BackHandler(enabled = showSettings) { showSettings = false }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("删除对话") },
            text = { Text("“${target.title.ifBlank { "新对话" }}”及其所有消息将从服务端永久删除。") },
            confirmButton = {
                TextButton(onClick = {
                    pendingDelete = null
                    deleteConversation(target)
                }) { Text("删除", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("取消") } },
        )
    }
}

@Composable
private fun DshConversationDrawer(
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
    val filtered = remember(conversations, query) {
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
                    .padding(start = 24.dp, end = 10.dp, top = 20.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "知行 AI",
                        style = MaterialTheme.typography.titleLarge,
                        color = scheme.onSurface,
                    )
                    Text(
                        text = if (query.isBlank()) "${conversations.size} 个对话"
                        else "${filtered.size} / ${conversations.size} 个对话",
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
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 8.dp),
                )
            }

            if (filtered.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 32.dp),
                    ) {
                        Icon(
                            imageVector = if (query.isBlank()) Icons.Outlined.ChatBubbleOutline else Icons.Outlined.Search,
                            contentDescription = null,
                            tint = scheme.primary.copy(alpha = 0.75f),
                            modifier = Modifier.size(42.dp),
                        )
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = if (query.isBlank()) "还没有对话" else "没有匹配的对话",
                            style = MaterialTheme.typography.titleMedium,
                            color = scheme.onSurface,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = if (query.isBlank()) "新建一条消息即可开始。" else "换个关键词试试。",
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
                    items(items = filtered, key = { it.id }) { conversation ->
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
                                            text = formatDshTime(conversation.updatedAt),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (conversation.id == selectedId) scheme.onPrimaryContainer.copy(alpha = 0.75f) else scheme.onSurfaceVariant,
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
                                                leadingIcon = { Icon(Icons.Outlined.Delete, contentDescription = null, tint = scheme.error) },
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

@Composable
private fun DshWelcomePane(
    onSuggestion: (String) -> Unit,
) {
    val suggestions = listOf(
        "帮我解释一个复杂概念",
        "整理一份清晰的行动计划",
        "分析并总结一段资料",
    )
    Column(
        modifier = Modifier.padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(58.dp)
                .background(MaterialTheme.colorScheme.primaryContainer, androidx.compose.foundation.shape.CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.AutoAwesome,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(28.dp),
            )
        }
        Spacer(Modifier.height(18.dp))
        Text("开始新的对话", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurface)
        Spacer(Modifier.height(6.dp))
        Text(
            "DeepSeek",
            style = MaterialTheme.typography.labelMedium.copy(fontFamily = DshMonoFamily),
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
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                    .clickable { onSuggestion(suggestion) }
                    .padding(horizontal = 14.dp, vertical = 11.dp),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DshConnectionSettings(
    baseUrl: String,
    onBack: () -> Unit,
    onRePair: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var testing by remember { mutableStateOf(false) }
    var health by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("设置", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    DshSmallIconButton(
                        icon = Icons.Outlined.ArrowBack,
                        contentDescription = "返回",
                        onClick = onBack,
                        size = 44.dp,
                        iconSize = 22.dp,
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
            )
        },
        containerColor = MaterialTheme.colorScheme.surface,
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            item {
                DshSettingsSection(title = "连接") {
                    Text("知行 AI 服务端", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                    Spacer(Modifier.height(5.dp))
                    Text(baseUrl, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "模型密钥保存在服务端，不会写入本客户端。聊天记录由服务端 SQLite 管理。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(
                            onClick = {
                                if (!testing) scope.launch {
                                    testing = true
                                    health = null
                                    error = null
                                    runCatching { withContext(Dispatchers.IO) { ServerApi.checkHealth(baseUrl) } }
                                        .onSuccess { health = it }
                                        .onFailure { error = dshFriendlyError(it) }
                                    testing = false
                                }
                            },
                            enabled = !testing,
                        ) {
                            if (testing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(15.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Spacer(Modifier.width(8.dp))
                            }
                            Text(if (testing) "正在测试…" else "测试连接")
                        }
                        Spacer(Modifier.width(12.dp))
                        Text(health ?: error.orEmpty(), color = if (error != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            item {
                DshSettingsSection(title = "账户与安全") {
                    Text("当前设备已配对", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.height(5.dp))
                    Text(
                        "配对令牌由 Android Keystore 加密保存。重新配对会替换本机保存的令牌，不会删除服务端历史记录。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(10.dp))
                    TextButton(onClick = onRePair) { Text("重新配对", color = MaterialTheme.colorScheme.error) }
                }
            }
            item {
                DshSettingsSection(title = "关于") {
                    Text("知行 AI · DSH Mobile UI", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(5.dp))
                    Text(
                        "原生 Kotlin + Jetpack Compose。界面移植自 adgry/dsh-mobile（MIT），网络认证、模型密钥与会话数据继续由知行服务端负责。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun DshSettingsSection(
    title: String,
    content: @Composable () -> Unit,
) {
    Column {
        Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(start = 3.dp, bottom = 9.dp))
        Column(
            modifier = Modifier.fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceContainerLow, RoundedCornerShape(16.dp))
                .padding(14.dp),
        ) { content() }
    }
}

private fun formatDshTime(value: String): String {
    val instant = runCatching { Instant.parse(value) }.getOrNull()
        ?: return value.take(16).replace('T', ' ')
    return runCatching {
        DateTimeFormatter.ofPattern("MM-dd HH:mm")
            .withZone(ZoneId.systemDefault())
            .format(instant)
    }.getOrDefault(value.take(16))
}

private fun dshFriendlyError(error: Throwable): String = when (error) {
    is ApiException -> when (error.statusCode) {
        401 -> "设备令牌无效，请重新配对。"
        404 -> "会话不存在或已删除，请刷新列表。"
        413 -> "消息过长，请缩短后重试。"
        503 -> error.message.ifBlank { "模型服务尚未配置或暂不可用。" }
        502, 504 -> error.message.ifBlank { "模型服务请求失败，请稍后重试。" }
        else -> error.message.ifBlank { "请求失败（HTTP ${error.statusCode}）。" }
    }
    else -> error.message?.takeIf { it.isNotBlank() } ?: "连接失败，请检查服务端状态。"
}
