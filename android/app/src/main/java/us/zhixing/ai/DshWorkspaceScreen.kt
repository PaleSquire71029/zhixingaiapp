package us.zhixing.ai

import android.content.Intent
import android.os.SystemClock
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.DragInteraction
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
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
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.collect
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
    var showUsageContextPanel by remember(context) {
        mutableStateOf(ChatUiPreferences.readShowUsageContextPanel(context))
    }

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

    val voiceInputLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val recognized = result.data
            ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            ?.firstOrNull()
            ?.trim()
        if (!recognized.isNullOrBlank()) {
            draft = if (draft.isBlank()) recognized else draft.trimEnd() + " " + recognized
        }
    }
    var streamingContent by remember { mutableStateOf("") }
    var streamingReasoning by remember { mutableStateOf("") }
    val streamContentBuffer = remember { MutableStateFlow("") }
    val streamReasoningBuffer = remember { MutableStateFlow("") }
    var thinkingEnabled by remember { mutableStateOf(true) }
    var useAgent by remember { mutableStateOf(false) }
    var serverModels by remember { mutableStateOf<List<ServerModel>>(emptyList()) }
    var modelsLoading by remember { mutableStateOf(false) }
    var modelsError by remember { mutableStateOf<String?>(null) }
    var agentSteps by remember { mutableStateOf<List<AgentActivityStep>>(emptyList()) }
    var agentStartedAtMillis by remember { mutableStateOf(0L) }
    var agentElapsedSeconds by remember { mutableStateOf(0) }
    var followOutput by remember { mutableStateOf(true) }
    var pageError by remember { mutableStateOf<String?>(null) }
    var unauthorized by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<Conversation?>(null) }
    var messageSearchResults by remember { mutableStateOf<List<MessageSearchResult>>(emptyList()) }
    var messageSearchLoading by remember { mutableStateOf(false) }
    var messageSearchError by remember { mutableStateOf<String?>(null) }
    var messageSearchJob by remember { mutableStateOf<Job?>(null) }
    var activeMessageSearchQuery by remember { mutableStateOf("") }
    var pendingSearchMessageId by remember { mutableStateOf<String?>(null) }
    var searchNavigationPending by remember { mutableStateOf(false) }
    var highlightedSearchMessageId by remember { mutableStateOf<String?>(null) }
    var showOverflow by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }

    val selectedConversation = conversations.firstOrNull { it.id == selectedId }
    val finalAgentAnswer = remember(messages, sending, agentSteps) {
        if (
            !sending &&
            agentSteps.isNotEmpty() &&
            messages.lastOrNull()?.role == "assistant"
        ) messages.lastOrNull() else null
    }
    val visibleMessages = remember(messages, finalAgentAnswer?.id) {
        messages.filterNot { it.id == finalAgentAnswer?.id }
    }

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

    suspend fun refreshModels() {
        modelsLoading = true
        modelsError = null
        try {
            serverModels = withContext(Dispatchers.IO) {
                ServerApi.listModels(baseUrl, token)
            }
            if (serverModels.isEmpty()) modelsError = "服务端没有返回可用模型。"
        } catch (error: Exception) {
            modelsError = if (error is ApiException && error.statusCode == 404) {
                "当前服务端版本不支持模型列表，请更新服务端 App 至 0.4.1。"
            } else {
                dshFriendlyError(error)
            }
        } finally {
            modelsLoading = false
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
        refreshModels()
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

    val atBottom by remember {
        derivedStateOf {
            val info = listState.layoutInfo
            if (info.totalItemsCount == 0) return@derivedStateOf true
            val last = info.visibleItemsInfo.lastOrNull() ?: return@derivedStateOf true
            last.index >= info.totalItemsCount - 1 &&
                (last.offset + last.size) <= info.viewportEndOffset + 24
        }
    }

    LaunchedEffect(listState) {
        listState.interactionSource.interactions.collect { interaction ->
            if (interaction is DragInteraction.Start) followOutput = false
        }
    }

    LaunchedEffect(atBottom, searchNavigationPending) {
        if (atBottom && !searchNavigationPending) followOutput = true
    }

    LaunchedEffect(selectedId) {
        if (!searchNavigationPending) followOutput = true
        listState.scrollToItem(0)
    }

    LaunchedEffect(messagesLoading, selectedId, searchNavigationPending) {
        if (!searchNavigationPending && !messagesLoading && selectedId != null && messages.isNotEmpty() && followOutput) {
            // Wait for the newly selected conversation to be measured, then position once.
            withFrameNanos { }
            // Initial history positioning is immediate. Animated scrolling is reserved for
            // explicit user actions; it must not compete with a newly measured message list.
            val count = listState.layoutInfo.totalItemsCount
            if (count > 0) listState.scrollToItem(count - 1)
        }
    }

    // Batch deltas so the UI doesn't recompose for every tiny SSE chunk.
    LaunchedEffect(sending) {
        if (sending) {
            while (sending) {
                delay(80)
                val nextContent = streamContentBuffer.value
                val nextReasoning = streamReasoningBuffer.value
                if (nextContent != streamingContent) streamingContent = nextContent
                if (nextReasoning != streamingReasoning) streamingReasoning = nextReasoning
            }
        }
    }

    LaunchedEffect(sending, agentStartedAtMillis, useAgent) {
        if (sending && useAgent && agentStartedAtMillis > 0L) {
            while (sending) {
                agentElapsedSeconds = ((SystemClock.elapsedRealtime() - agentStartedAtMillis) / 1000L)
                    .toInt()
                    .coerceAtLeast(0)
                delay(1000)
            }
        }
    }

    LaunchedEffect(pendingSearchMessageId, messages, messagesLoading, visibleMessages, finalAgentAnswer, agentSteps) {
        val targetId = pendingSearchMessageId ?: return@LaunchedEffect
        if (messagesLoading) return@LaunchedEffect
        val storedIndex = messages.indexOfFirst { it.id == targetId }
        if (storedIndex < 0) {
            pendingSearchMessageId = null
            pageError = "搜索结果对应的消息已不存在。"
            return@LaunchedEffect
        }
        val visibleIndex = visibleMessages.indexOfFirst { it.id == targetId }
        val targetIndex = when {
            visibleIndex >= 0 -> visibleIndex
            finalAgentAnswer?.id == targetId -> visibleMessages.size + if (agentSteps.isNotEmpty()) 1 else 0
            else -> -1
        }
        if (targetIndex >= 0) {
            withFrameNanos { }
            listState.animateScrollToItem(targetIndex)
            highlightedSearchMessageId = targetId
            pendingSearchMessageId = null
            searchNavigationPending = false
            followOutput = false
        } else {
            pendingSearchMessageId = null
            searchNavigationPending = false
            pageError = "该搜索结果已不在当前会话中。"
        }
    }

    LaunchedEffect(highlightedSearchMessageId) {
        val id = highlightedSearchMessageId ?: return@LaunchedEffect
        delay(2200)
        if (highlightedSearchMessageId == id) highlightedSearchMessageId = null
    }

    LaunchedEffect(messages.size, agentSteps.size) {
        if (followOutput) {
            // Wait for the inserted message / activity item to enter LazyColumn before
            // positioning. Stream text growth does not change the anchor and never triggers
            // another scroll operation.
            withFrameNanos { }
            val count = listState.layoutInfo.totalItemsCount
            if (count > 0) listState.scrollToItem(count - 1)
        }
    }

    fun searchMessageHistory(query: String) {
        val cleaned = query.trim()
        activeMessageSearchQuery = cleaned
        messageSearchJob?.cancel()
        if (cleaned.length < 2) {
            messageSearchResults = emptyList()
            messageSearchLoading = false
            messageSearchError = null
            return
        }
        messageSearchResults = emptyList()
        messageSearchJob = scope.launch {
            messageSearchLoading = true
            messageSearchError = null
            try {
                val results = withContext(Dispatchers.IO) {
                    ServerApi.searchMessages(baseUrl, token, cleaned)
                }
                if (activeMessageSearchQuery == cleaned) messageSearchResults = results
            } catch (error: Exception) {
                if (activeMessageSearchQuery == cleaned) {
                    messageSearchResults = emptyList()
                    messageSearchError = dshFriendlyError(error)
                }
            } finally {
                if (activeMessageSearchQuery == cleaned) messageSearchLoading = false
            }
        }
    }

    fun openSearchResult(result: MessageSearchResult) {
        if (sending) return
        val conversation = conversations.firstOrNull { it.id == result.conversationId }
        if (conversation == null) {
            pageError = "搜索结果所属会话已不存在。"
            return
        }
        pendingSearchMessageId = result.messageId
        searchNavigationPending = true
        followOutput = false
        if (selectedId == conversation.id) {
            scope.launch { drawerState.close() }
        } else {
            messagesLoading = true
            messages = emptyList()
            selectedId = conversation.id
            draft = ""
            agentSteps = emptyList()
            agentElapsedSeconds = 0
            pageError = null
            scope.launch { drawerState.close() }
        }
    }

    fun shareMessage(content: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, content)
            putExtra(Intent.EXTRA_SUBJECT, selectedConversation?.title ?: "知行 AI 消息")
        }
        runCatching {
            context.startActivity(Intent.createChooser(intent, "分享消息"))
        }.onFailure {
            pageError = "无法打开系统分享面板。"
        }
    }

    fun chooseConversation(conversation: Conversation) {
        if (sending) return
        selectedId = conversation.id
        draft = ""
        agentSteps = emptyList()
        agentElapsedSeconds = 0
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
        streamContentBuffer.value = ""
        streamReasoningBuffer.value = ""
        followOutput = atBottom
        agentStartedAtMillis = if (useAgent) SystemClock.elapsedRealtime() else 0L
        agentElapsedSeconds = 0
        // A newly submitted prompt starts a new tail-follow session.
        followOutput = true
        agentSteps = if (useAgent) {
            listOf(AgentActivityStep("agent", "准备联网 Agent", status = "running"))
        } else {
            emptyList()
        }

        val listener = object : ChatStreamListener {
            override fun onUserMessage(message: ChatMessage) {
                scope.launch {
                    if (selectedId == conversationId && messages.none { it.id == message.id }) {
                        messages = messages + message
                    }
                }
            }

            override fun onDelta(content: String) {
                streamContentBuffer.update { it + content }
            }

            override fun onReasoning(content: String) {
                streamReasoningBuffer.update { it + content }
            }

            override fun onStatus(status: String) {
                // Legacy status event; structured activity is handled through onActivity.
            }

            override fun onActivity(activity: AgentActivityStep) {
                scope.launch {
                    if (selectedId == conversationId && agentSteps.lastOrNull() != activity) {
                        agentSteps = agentSteps.map { step ->
                            if (step.status == "running") step.copy(status = "completed") else step
                        } + activity
                    }
                }
            }

            override fun onCompleted(message: ChatMessage?) {
                scope.launch {
                    if (selectedId == conversationId) {
                        sending = false
                        streamCall = null
                        streamingContent = streamContentBuffer.value
                        streamingReasoning = streamReasoningBuffer.value
                        agentSteps = agentSteps.map { step ->
                            if (step.status == "running") step.copy(status = "completed") else step
                        }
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
                    streamingContent = streamContentBuffer.value
                    streamingReasoning = streamReasoningBuffer.value
                    agentSteps = agentSteps.map { step ->
                        if (step.status == "running") {
                            step.copy(status = if (stopRequested) "cancelled" else "failed")
                        } else step
                    }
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
                DshMobileConversationDrawer(
                    conversations = conversations,
                    selectedId = selectedId,
                    loading = conversationsLoading,
                    creating = creating,
                    sending = sending,
                    searchResults = messageSearchResults,
                    searchingMessages = messageSearchLoading,
                    searchError = messageSearchError,
                    onSearchMessages = ::searchMessageHistory,
                    onOpenSearchResult = ::openSearchResult,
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
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .height(56.dp)
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        DshSmallIconButton(
                            icon = Icons.Outlined.Menu,
                            contentDescription = "会话列表",
                            onClick = { scope.launch { drawerState.open() } },
                            enabled = !sending,
                            size = 48.dp,
                            iconSize = 24.dp,
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            selectedConversation?.title?.ifBlank { "新对话" } ?: "知行 AI",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).padding(start = 8.dp),
                        )
                        Box {
                            DshSmallIconButton(
                                icon = Icons.Outlined.MoreVert,
                                contentDescription = "更多操作",
                                onClick = { showOverflow = true },
                                size = 48.dp,
                                iconSize = 24.dp,
                                tint = MaterialTheme.colorScheme.onSurface,
                            )
                            if (showOverflow) {
                                Popup(
                                    alignment = Alignment.TopEnd,
                                    offset = IntOffset(0, with(LocalDensity.current) { 52.dp.roundToPx() }),
                                    onDismissRequest = { showOverflow = false },
                                    properties = PopupProperties(focusable = true),
                                ) {
                                    SimpleChatPopupCard(modifier = Modifier.width(216.dp)) {
                                        SimpleChatPopupItem(
                                            label = "导出为 Markdown",
                                            icon = Icons.Outlined.ContentCopy,
                                            enabled = messages.isNotEmpty() && !sending,
                                            labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            height = 56.dp,
                                            onClick = {
                                                showOverflow = false
                                                val markdown = buildString {
                                                    messages.forEach { message ->
                                                        append(if (message.role == "user") "## 你\\n\\n" else "## 知行 AI\\n\\n")
                                                        if (message.reasoning.isNotBlank()) {
                                                            append("<details><summary>思考过程</summary>\\n\\n")
                                                            append(message.reasoning)
                                                            append("\\n\\n</details>\\n\\n")
                                                        }
                                                        append(message.content)
                                                        append("\\n\\n")
                                                    }
                                                }
                                                val intent = Intent(Intent.ACTION_SEND).apply {
                                                    type = "text/markdown"
                                                    putExtra(Intent.EXTRA_TEXT, markdown)
                                                    putExtra(Intent.EXTRA_SUBJECT, selectedConversation?.title ?: "知行 AI 对话")
                                                }
                                                context.startActivity(Intent.createChooser(intent, "导出对话"))
                                            },
                                        )
                                        SimpleChatPopupItem(
                                            label = "用量与上下文面板",
                                            trailingLabel = if (showUsageContextPanel) "显示中" else "已关闭",
                                            height = 52.dp,
                                            onClick = {
                                                showUsageContextPanel = !showUsageContextPanel
                                                ChatUiPreferences.saveShowUsageContextPanel(context, showUsageContextPanel)
                                                showOverflow = false
                                            },
                                        )
                                        SimpleChatPopupItem(
                                            label = "删除当前对话",
                                            icon = Icons.Outlined.Delete,
                                            enabled = selectedConversation != null && !sending,
                                            labelColor = MaterialTheme.colorScheme.error,
                                            height = 56.dp,
                                            onClick = {
                                                showOverflow = false
                                                selectedConversation?.let { pendingDelete = it }
                                            },
                                        )
                                    }
                                }
                            }
                        }
                        DshSmallIconButton(
                            icon = Icons.Outlined.Add,
                            contentDescription = "新建对话",
                            onClick = ::createNewConversation,
                            enabled = !creating && !sending,
                            size = 48.dp,
                            iconSize = 24.dp,
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                },
                bottomBar = {
                    Column(
                        Modifier
                            .navigationBarsPadding()
                            .imePadding(),
                    ) {
                        DshMobileComposer(
                            draft = draft,
                            onDraftChange = { draft = it },
                            useAgent = useAgent,
                            thinkingEnabled = thinkingEnabled,
                            models = serverModels,
                            modelsLoading = modelsLoading,
                            modelsError = modelsError,
                            onRefreshModels = { scope.launch { refreshModels() } },
                            onOpenSettings = {
                                scope.launch { drawerState.close() }
                                showSettings = true
                            },
                            onSelectNormal = { useAgent = false },
                            onSelectAgent = { useAgent = true },
                            onSetThinking = { enabled ->
                                if (!useAgent && !sending) thinkingEnabled = enabled
                            },
                            sending = sending,
                            onSend = ::startStreaming,
                            onStop = {
                                stopRequested = true
                                streamCall?.cancel()
                            },
                            onVoice = {
                                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                    putExtra(RecognizerIntent.EXTRA_PROMPT, "说出要发送的内容")
                                }
                                runCatching { voiceInputLauncher.launch(intent) }
                                    .onFailure { pageError = "当前设备没有可用的语音输入服务。" }
                            },
                        )
                        if (showUsageContextPanel) {
                            DshUsageContextPanel(
                                messages = messages,
                                draft = draft,
                                contextWindowTokens = serverModels.firstOrNull { it.selected }?.contextWindowTokens,
                                onHide = {
                                    showUsageContextPanel = false
                                    ChatUiPreferences.saveShowUsageContextPanel(context, false)
                                },
                            )
                        }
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
                            DshMobileWelcomePane(
                                modifier = Modifier.align(Alignment.Center),
                            )
                        }
                        else -> {
                            LazyColumn(
                                state = listState,
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(18.dp),
                            ) {
                                // Keep stable message identities and content types so a
                                // streaming-row update does not invalidate unrelated message layouts.
                                items(
                                    items = visibleMessages,
                                    key = { it.id },
                                    contentType = { message -> message.role.lowercase() },
                                ) { message ->
                                    DshMobileMessageItem(
                                        message = message,
                                        onCopy = { copied -> clipboard.setText(AnnotatedString(copied)) },
                                        onShare = ::shareMessage,
                                        isSearchHighlight = highlightedSearchMessageId == message.id,
                                    )
                                }
                                if (agentSteps.isNotEmpty()) {
                                    item(key = "agent-activity", contentType = "agent-activity") {
                                        DshAgentActivityCard(
                                            steps = agentSteps,
                                            running = sending,
                                            elapsedSeconds = agentElapsedSeconds,
                                        )
                                    }
                                }
                                if (sending) {
                                    item(key = "streaming-assistant", contentType = "streaming-assistant") {
                                        DshStreamingAssistantRow(
                                            content = streamingContent,
                                            reasoning = streamingReasoning,
                                        ) { copied ->
                                            clipboard.setText(AnnotatedString(copied))
                                        }
                                    }
                                } else if (finalAgentAnswer != null) {
                                    item(key = "agent-final-answer", contentType = "assistant") {
                                        DshMobileMessageItem(
                                            message = finalAgentAnswer,
                                            onCopy = { copied -> clipboard.setText(AnnotatedString(copied)) },
                                            onShare = ::shareMessage,
                                            isSearchHighlight = highlightedSearchMessageId == finalAgentAnswer.id,
                                        )
                                    }
                                }
                                item(key = "tail", contentType = "spacer") { Spacer(Modifier.height(5.dp)) }
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = !atBottom && messages.isNotEmpty() && !(sending && followOutput),
                        enter = fadeIn() + scaleIn(initialScale = 0.85f),
                        exit = fadeOut() + scaleOut(targetScale = 0.85f),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 16.dp, bottom = 16.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .background(MaterialTheme.colorScheme.surfaceContainerHighest, androidx.compose.foundation.shape.CircleShape)
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, androidx.compose.foundation.shape.CircleShape)
                                .clickable {
                                    scope.launch {
                                        val count = listState.layoutInfo.totalItemsCount
                                        if (count > 0) {
                                            followOutput = true
                                            listState.animateScrollToItem(count - 1)
                                        }
                                    }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ArrowDownward,
                                contentDescription = "回到底部",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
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
