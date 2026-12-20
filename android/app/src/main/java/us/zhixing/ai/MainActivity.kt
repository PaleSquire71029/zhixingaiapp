package us.zhixing.ai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import us.zhixing.ai.ui.theme.ZhixingSimpleChatTheme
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.withContext
import okhttp3.Call
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val BrandBlue = Color(0xFF3964FE)
private val PageWhite = Color(0xFFFFFFFF)
private val SoftSurface = Color(0xFFF7F8FA)
private val SoftBlue = Color(0xFFEDF3FE)
private val MainText = Color(0xFF202938)
private val SecondaryText = Color(0xFF718096)
private val DividerColor = Color(0xFFE1E7F0)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ZhixingSimpleChatTheme {
                AppRoot()
            }
        }
    }
}

@Composable
private fun AppRoot() {
    val context = androidx.compose.ui.platform.LocalContext.current
    var token by remember { mutableStateOf(TokenStore.read(context)) }
    var serverUrl by remember { mutableStateOf(ConnectionStore.readBaseUrl(context)) }

    if (token.isNullOrBlank()) {
        PairingScreen(
            initialServerUrl = serverUrl,
            onPaired = { url, newToken ->
                ConnectionStore.saveBaseUrl(context, url)
                TokenStore.save(context, newToken)
                serverUrl = url.trim().trimEnd('/')
                token = newToken
            }
        )
    } else {
        DshWorkspaceScreen(
            baseUrl = serverUrl,
            token = token.orEmpty(),
            onRePair = {
                TokenStore.clear(context)
                token = null
            }
        )
    }
}

@Composable
private fun PairingScreen(
    initialServerUrl: String,
    onPaired: (String, String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var serverUrl by remember(initialServerUrl) { mutableStateOf(initialServerUrl) }
    var deviceName by remember { mutableStateOf("知行 AI Android") }
    var pairingCode by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("尚未连接服务端") }
    var working by remember { mutableStateOf(false) }

    Surface(color = PageWhite, modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 32.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text("知行 AI", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Text("连接你的 AI 服务", style = MaterialTheme.typography.titleMedium, color = SecondaryText)
            Spacer(Modifier.height(28.dp))
            Surface(
                modifier = Modifier.fillMaxWidth().widthIn(max = 520.dp),
                shape = RoundedCornerShape(24.dp),
                color = SoftSurface,
                border = BorderStroke(1.dp, DividerColor)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text("服务端连接", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(
                        value = serverUrl,
                        onValueChange = { serverUrl = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("服务地址") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = deviceName,
                        onValueChange = { deviceName = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("设备名称") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = pairingCode,
                        onValueChange = { pairingCode = it.filter(Char::isDigit).take(6) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("6 位一次性配对码") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            enabled = !working && serverUrl.isNotBlank(),
                            onClick = {
                                working = true
                                status = "正在检查服务端……"
                                scope.launch {
                                    status = runCatching {
                                        withContext(Dispatchers.IO) { ServerApi.checkHealth(serverUrl) }
                                        "服务端连接正常，可以输入配对码。"
                                    }.getOrElse { friendlyError(it) }
                                    working = false
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("测试连接") }
                        Button(
                            enabled = !working && serverUrl.isNotBlank() &&
                                pairingCode.length == 6 && deviceName.isNotBlank(),
                            onClick = {
                                working = true
                                status = "正在配对……"
                                scope.launch {
                                    val result = runCatching {
                                        withContext(Dispatchers.IO) {
                                            ServerApi.pair(serverUrl, pairingCode, deviceName)
                                        }
                                    }
                                    result.onSuccess {
                                        pairingCode = ""
                                        onPaired(serverUrl, it.accessToken)
                                    }.onFailure {
                                        status = "配对失败：${friendlyError(it)}"
                                    }
                                    working = false
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("配对设备") }
                    }
                    if (working) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(10.dp))
                            Text("正在处理请求……", color = SecondaryText)
                        }
                    }
                    Text(status, color = SecondaryText, style = MaterialTheme.typography.bodySmall)
                }
            }
            Spacer(Modifier.height(18.dp))
            Text(
                "可连接同一台手机上的“知行 AI 服务端”图形 App，也可使用备用 Termux 服务端。",
                color = SecondaryText,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
private fun ConversationHomeScreen(
    baseUrl: String,
    token: String,
    onRePair: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    var conversations by remember { mutableStateOf<List<Conversation>>(emptyList()) }
    var selectedConversation by remember { mutableStateOf<Conversation?>(null) }
    var loading by remember { mutableStateOf(true) }
    var creating by remember { mutableStateOf(false) }
    var deletingId by remember { mutableStateOf<String?>(null) }
    var pendingDelete by remember { mutableStateOf<Conversation?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    suspend fun reload() {
        loading = true
        error = null
        try {
            conversations = withContext(Dispatchers.IO) {
                ServerApi.listConversations(baseUrl, token)
            }
        } catch (exception: Exception) {
            error = friendlyError(exception)
        } finally {
            loading = false
        }
    }

    LaunchedEffect(baseUrl, token) { reload() }

    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(PageWhite)) {
        val wideLayout = maxWidth >= 760.dp

        val createConversation: () -> Unit = {
            if (!creating) {
                scope.launch {
                    creating = true
                    error = null
                    try {
                        val created = withContext(Dispatchers.IO) {
                            ServerApi.createConversation(baseUrl, token)
                        }
                        conversations = listOf(created) + conversations
                        selectedConversation = created
                        if (!wideLayout) drawerState.close()
                    } catch (exception: Exception) {
                        error = friendlyError(exception)
                    } finally {
                        creating = false
                    }
                }
            }
        }

        val chooseConversation: (Conversation) -> Unit = { conversation ->
            selectedConversation = conversation
            if (!wideLayout) scope.launch { drawerState.close() }
        }

        val sidebarContent: @Composable (Modifier) -> Unit = { modifier ->
            ConversationSidebar(
                modifier = modifier,
                conversations = conversations,
                selectedId = selectedConversation?.id,
                loading = loading,
                creating = creating,
                error = error,
                deletingId = deletingId,
                onCreate = createConversation,
                onRefresh = { scope.launch { reload() } },
                onSelect = chooseConversation,
                onDelete = { pendingDelete = it },
                onRePair = onRePair
            )
        }

        if (wideLayout) {
            Row(Modifier.fillMaxSize()) {
                sidebarContent(Modifier.width(292.dp).fillMaxHeight())
                Box(Modifier.width(1.dp).fillMaxHeight().background(DividerColor))
                ConversationMainPane(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    baseUrl = baseUrl,
                    token = token,
                    conversation = selectedConversation,
                    onOpenSidebar = {},
                    showSidebarButton = false,
                    onNewConversation = createConversation,
                    onRePair = onRePair
                )
            }
        } else {
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    ModalDrawerSheet(
                        modifier = Modifier.width(320.dp).fillMaxHeight(),
                        drawerContainerColor = PageWhite,
                        drawerContentColor = MainText
                    ) {
                        sidebarContent(Modifier.fillMaxSize())
                    }
                },
                gesturesEnabled = true,
                scrimColor = Color(0x660F172A)
            ) {
                ConversationMainPane(
                    modifier = Modifier.fillMaxSize(),
                    baseUrl = baseUrl,
                    token = token,
                    conversation = selectedConversation,
                    onOpenSidebar = { scope.launch { drawerState.open() } },
                    showSidebarButton = true,
                    onNewConversation = createConversation,
                    onRePair = onRePair
                )
            }
        }
    }

    pendingDelete?.let { conversation ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("删除会话？") },
            text = { Text("“${conversation.title}”及其本地消息将一并删除。") },
            confirmButton = {
                TextButton(
                    enabled = deletingId == null,
                    onClick = {
                        pendingDelete = null
                        scope.launch {
                            deletingId = conversation.id
                            error = null
                            try {
                                withContext(Dispatchers.IO) {
                                    ServerApi.deleteConversation(baseUrl, token, conversation.id)
                                }
                                conversations = conversations.filterNot { it.id == conversation.id }
                                if (selectedConversation?.id == conversation.id) {
                                    selectedConversation = null
                                }
                            } catch (exception: Exception) {
                                error = friendlyError(exception)
                            } finally {
                                deletingId = null
                            }
                        }
                    }
                ) { Text("删除", color = Color(0xFFC44747)) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("取消") }
            },
            containerColor = PageWhite
        )
    }
}

@Composable
private fun ConversationSidebar(
    modifier: Modifier,
    conversations: List<Conversation>,
    selectedId: String?,
    loading: Boolean,
    creating: Boolean,
    error: String?,
    deletingId: String?,
    onCreate: () -> Unit,
    onRefresh: () -> Unit,
    onSelect: (Conversation) -> Unit,
    onDelete: (Conversation) -> Unit,
    onRePair: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(conversations, query) {
        val normalized = query.trim()
        if (normalized.isBlank()) conversations
        else conversations.filter { it.title.contains(normalized, ignoreCase = true) }
    }

    Column(
        modifier = modifier
            .background(PageWhite)
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.size(38.dp),
                shape = RoundedCornerShape(13.dp),
                color = BrandBlue
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("知", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 19.sp)
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text("知行 AI", fontWeight = FontWeight.Bold, color = MainText)
                Text("你的 AI 工作空间", color = SecondaryText, style = MaterialTheme.typography.labelSmall)
            }
            TextButton(onClick = onRefresh, enabled = !loading) { Text("刷新") }
        }

        Spacer(Modifier.height(18.dp))
        Button(
            onClick = onCreate,
            enabled = !creating,
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = RoundedCornerShape(15.dp),
            contentPadding = PaddingValues(horizontal = 16.dp)
        ) {
            Text(if (creating) "正在创建…" else "＋  新建对话", fontWeight = FontWeight.SemiBold)
        }

        Spacer(Modifier.height(14.dp))
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = { Text("搜索对话") },
            leadingIcon = { Text("⌕", color = SecondaryText, fontSize = 20.sp) },
            shape = RoundedCornerShape(14.dp)
        )

        Spacer(Modifier.height(19.dp))
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("最近对话", color = SecondaryText, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.weight(1f))
            Text("${filtered.size}", color = SecondaryText, style = MaterialTheme.typography.labelSmall)
        }
        Spacer(Modifier.height(8.dp))

        when {
            loading && conversations.isEmpty() -> {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                }
            }
            filtered.isEmpty() -> {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text(
                        if (query.isBlank()) "还没有对话\n新建一个开始聊天" else "没有匹配的对话",
                        color = SecondaryText,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
            else -> {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                    contentPadding = PaddingValues(bottom = 12.dp)
                ) {
                    items(filtered, key = { it.id }) { conversation ->
                        ConversationSidebarItem(
                            conversation = conversation,
                            selected = conversation.id == selectedId,
                            deleting = deletingId == conversation.id,
                            onClick = { onSelect(conversation) },
                            onDelete = { onDelete(conversation) }
                        )
                    }
                }
            }
        }

        if (!error.isNullOrBlank()) {
            Surface(
                color = Color(0xFFFFF2F1),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
            ) {
                Text(
                    error,
                    color = Color(0xFFAA4545),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(DividerColor))
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onRePair) { Text("连接设置") }
            Spacer(Modifier.weight(1f))
            Text("0.3.0", color = SecondaryText, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun ConversationSidebarItem(
    conversation: Conversation,
    selected: Boolean,
    deleting: Boolean,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(13.dp),
        color = if (selected) SoftBlue else PageWhite
    ) {
        Row(
            modifier = Modifier.padding(start = 13.dp, end = 5.dp, top = 11.dp, bottom = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    conversation.title,
                    color = MainText,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    maxLines = 1
                )
                Text(
                    formatConversationTime(conversation.updatedAt),
                    color = SecondaryText,
                    style = MaterialTheme.typography.labelSmall
                )
            }
            TextButton(
                onClick = onDelete,
                enabled = !deleting,
                contentPadding = PaddingValues(horizontal = 7.dp, vertical = 4.dp)
            ) {
                Text(if (deleting) "…" else "删除", color = SecondaryText, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun ConversationMainPane(
    modifier: Modifier,
    baseUrl: String,
    token: String,
    conversation: Conversation?,
    onOpenSidebar: () -> Unit,
    showSidebarButton: Boolean,
    onNewConversation: () -> Unit,
    onRePair: () -> Unit
) {
    if (conversation == null) {
        WelcomeScreen(
            modifier = modifier,
            onOpenSidebar = onOpenSidebar,
            showSidebarButton = showSidebarButton,
            onNewConversation = onNewConversation,
            onRePair = onRePair
        )
    } else {
        ConversationDetailScreen(
            modifier = modifier,
            baseUrl = baseUrl,
            token = token,
            conversation = conversation,
            onOpenSidebar = onOpenSidebar,
            showSidebarButton = showSidebarButton,
            onRePair = onRePair
        )
    }
}

@Composable
private fun WelcomeScreen(
    modifier: Modifier,
    onOpenSidebar: () -> Unit,
    showSidebarButton: Boolean,
    onNewConversation: () -> Unit,
    onRePair: () -> Unit
) {
    Column(
        modifier = modifier.background(PageWhite).navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().height(60.dp).padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (showSidebarButton) {
                TextButton(onClick = onOpenSidebar) { Text("☰", fontSize = 22.sp, color = MainText) }
            }
            Text("知行 AI", fontWeight = FontWeight.SemiBold, color = MainText, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.weight(1f))
            TextButton(onClick = onRePair) { Text("连接", color = SecondaryText) }
        }
        Box(
            modifier = Modifier.weight(1f).fillMaxWidth().padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    modifier = Modifier.size(66.dp),
                    shape = RoundedCornerShape(23.dp),
                    color = SoftBlue
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("知", color = BrandBlue, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Text(
                    "今天有什么可以帮你？",
                    color = MainText,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    "从一个问题开始，搜索资料、分析内容或完成日常任务。",
                    color = SecondaryText,
                    style = MaterialTheme.typography.bodyMedium
                )
                Button(
                    onClick = onNewConversation,
                    shape = RoundedCornerShape(15.dp),
                    contentPadding = PaddingValues(horizontal = 22.dp, vertical = 12.dp)
                ) { Text("开始新对话") }
            }
        }
    }
}

@Composable
private fun ConversationDetailScreen(
    modifier: Modifier,
    baseUrl: String,
    token: String,
    conversation: Conversation,
    onOpenSidebar: () -> Unit,
    showSidebarButton: Boolean,
    onRePair: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val clipboardManager = androidx.compose.ui.platform.LocalClipboardManager.current
    var messages by remember(conversation.id) { mutableStateOf<List<ChatMessage>>(emptyList()) }
    var draft by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(true) }
    var sending by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var unauthorized by remember { mutableStateOf(false) }
    var streamCall by remember { mutableStateOf<Call?>(null) }
    var streamingContent by remember { mutableStateOf("") }
    var streamingReasoning by remember { mutableStateOf("") }
    var thinkingEnabled by remember { mutableStateOf(true) }
    var stopRequested by remember { mutableStateOf(false) }
    var userMessageAccepted by remember { mutableStateOf(false) }
    var agentSteps by remember { mutableStateOf<List<String>>(emptyList()) }
    var useAgent by remember { mutableStateOf(false) }
    var followOutput by remember { mutableStateOf(true) }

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

    LaunchedEffect(atBottom) {
        if (atBottom) followOutput = true
    }

    suspend fun reloadMessages() {
        loading = true
        error = null
        try {
            messages = withContext(Dispatchers.IO) {
                ServerApi.getMessages(baseUrl, token, conversation.id)
            }
        } catch (exception: Exception) {
            error = friendlyError(exception)
            unauthorized = exception is ApiException && exception.statusCode == 401
        } finally {
            loading = false
        }
    }

    LaunchedEffect(conversation.id, baseUrl, token) { reloadMessages() }
    DisposableEffect(conversation.id) {
        onDispose { streamCall?.cancel() }
    }
    LaunchedEffect(messages.size, streamingContent.length, streamingReasoning.length, sending, agentSteps.size) {
        if (followOutput) {
            val target = messages.size + (if (agentSteps.isNotEmpty()) 1 else 0) +
                (if (sending) 1 else 0)
            if (target > 0) listState.animateScrollToItem(target - 1)
        }
    }

    fun startStreaming() {
        val content = draft.trim()
        if (content.isBlank() || sending) return
        error = null
        unauthorized = false
        streamingContent = ""
        streamingReasoning = ""
        followOutput = true
        agentSteps = if (useAgent) listOf("正在准备联网 Agent…") else emptyList()
        sending = true
        stopRequested = false
        userMessageAccepted = false

        val listener = object : ChatStreamListener {
            override fun onUserMessage(message: ChatMessage) {
                scope.launch {
                    userMessageAccepted = true
                    draft = ""
                    if (messages.none { it.id == message.id }) {
                        messages = messages + message
                    }
                }
            }

            override fun onDelta(content: String) {
                scope.launch { streamingContent += content }
            }

            override fun onReasoning(content: String) {
                scope.launch { streamingReasoning += content }
            }

            override fun onStatus(status: String) {
                scope.launch {
                    if (agentSteps.lastOrNull() != status) {
                        agentSteps = (agentSteps + status).takeLast(8)
                    }
                }
            }

            override fun onCompleted(message: ChatMessage?) {
                scope.launch {
                    sending = false
                    streamCall = null
                    streamingContent = ""
                    streamingReasoning = ""
                    reloadMessages()
                }
            }

            override fun onFailure(errorCause: Throwable) {
                scope.launch {
                    sending = false
                    streamCall = null
                    streamingContent = ""
                    streamingReasoning = ""
                    if (stopRequested) {
                        error = null
                        delay(250)
                        runCatching {
                            messages = withContext(Dispatchers.IO) {
                                ServerApi.getMessages(baseUrl, token, conversation.id)
                            }
                        }.onFailure { refreshError ->
                            error = friendlyError(refreshError)
                        }
                    } else {
                        error = friendlyError(errorCause)
                        unauthorized = errorCause is ApiException && errorCause.statusCode == 401
                        if (userMessageAccepted) reloadMessages()
                    }
                }
            }
        }

        streamCall = if (useAgent) {
            ServerApi.streamAgentChat(baseUrl, token, conversation.id, content, listener)
        } else {
            ServerApi.streamChat(
                baseUrl, token, conversation.id, content, listener, thinkingEnabled
            )
        }
    }

    Column(
        modifier = modifier
            .background(PageWhite)
            .imePadding()
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().height(60.dp).padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (showSidebarButton) {
                TextButton(onClick = onOpenSidebar, contentPadding = PaddingValues(horizontal = 9.dp)) {
                    Text("☰", fontSize = 22.sp, color = MainText)
                }
            }
            Column(Modifier.weight(1f)) {
                Text("知行 AI", color = MainText, fontWeight = FontWeight.SemiBold)
                Text(conversation.title, color = SecondaryText, style = MaterialTheme.typography.labelSmall, maxLines = 1)
            }
            TextButton(onClick = { scope.launch { reloadMessages() } }, enabled = !loading) {
                Text("刷新", color = SecondaryText)
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(DividerColor))

        when {
            loading && messages.isEmpty() -> {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(modifier = Modifier.size(26.dp), strokeWidth = 2.dp)
                }
            }
            !loading && messages.isEmpty() && error == null && !sending -> {
                Box(Modifier.weight(1f).fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("今天有什么可以帮你？", color = MainText, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                        Text("输入问题即可开始，复杂任务可以切换到 Agent。", color = SecondaryText)
                    }
                }
            }
            else -> {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    state = listState,
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 22.dp)
                ) {
                    val latestAssistantId = messages.lastOrNull { it.role == "assistant" }?.id
                    messages.forEach { message ->
                        if (message.id == latestAssistantId && agentSteps.isNotEmpty()) {
                            item(key = "agent-activity") {
                                DshAgentActivityCard(
                                    steps = agentSteps.map { AgentActivityStep("info", it) },
                                    running = sending,
                                    elapsedSeconds = 0,
                                )
                            }
                        }
                        item(key = message.id) {
                            DshChatMessageRow(message) { copied ->
                                clipboardManager.setText(
                                    androidx.compose.ui.text.AnnotatedString(copied)
                                )
                            }
                        }
                    }
                    if (agentSteps.isNotEmpty() && latestAssistantId == null) {
                        item(key = "agent-activity") {
                            DshAgentActivityCard(
                            steps = agentSteps.map { AgentActivityStep("info", it) },
                            running = sending,
                            elapsedSeconds = 0,
                        )
                        }
                    }
                    if (sending) {
                        item(key = "streaming-assistant") {
                            DshStreamingAssistantRow(
                                content = streamingContent,
                                reasoning = streamingReasoning,
                            ) { copied ->
                                clipboardManager.setText(
                                    androidx.compose.ui.text.AnnotatedString(copied)
                                )
                            }
                        }
                    }
                }
            }
        }

        if (error != null) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 7.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(color = Color(0xFFFFF2F1), shape = RoundedCornerShape(12.dp)) {
                    Text(
                        error.orEmpty(),
                        color = Color(0xFFAA4545),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                    )
                }
                Row {
                    TextButton(onClick = { scope.launch { reloadMessages() } }) { Text("重试") }
                    if (unauthorized) TextButton(onClick = onRePair) { Text("重新配对") }
                }
            }
        }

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
}

@Composable
private fun ChatMessageRow(message: ChatMessage) {
    val isUser = message.role == "user"
    if (isUser) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Surface(
                modifier = Modifier.widthIn(max = 330.dp),
                color = SoftBlue,
                shape = RoundedCornerShape(
                    topStart = 22.dp,
                    topEnd = 22.dp,
                    bottomStart = 22.dp,
                    bottomEnd = 7.dp
                )
            ) {
                SelectionContainer {
                    Text(
                        message.content,
                        modifier = Modifier.padding(horizontal = 15.dp, vertical = 11.dp),
                        color = MainText,
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }
        }
    } else {
        Column(
            modifier = Modifier.fillMaxWidth().padding(end = 5.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Text(
                "知行 AI",
                color = BrandBlue,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold
            )
            SelectionContainer {
                Text(
                    message.content,
                    color = MainText,
                    style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 26.sp)
                )
            }
        }
    }
}

@Composable
private fun StreamingAssistantRow(status: String?, content: String) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(end = 5.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (!status.isNullOrBlank()) {
            Surface(color = SoftSurface, shape = RoundedCornerShape(10.dp)) {
                Row(
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(13.dp), strokeWidth = 2.dp)
                    Text(status, color = SecondaryText, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
        Text(
            if (content.isBlank()) "正在连接模型…" else content,
            color = MainText,
            style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 26.sp)
        )
    }
}

@Composable
private fun Composer(
    draft: String,
    onDraftChange: (String) -> Unit,
    useAgent: Boolean,
    onModeChange: (Boolean) -> Unit,
    sending: Boolean,
    stopRequested: Boolean,
    onSend: () -> Unit,
    onStop: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 7.dp, bottom = 10.dp),
        color = PageWhite,
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, DividerColor),
        shadowElevation = 3.dp
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BasicTextField(
                value = draft,
                onValueChange = onDraftChange,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp, max = 138.dp),
                textStyle = TextStyle(color = MainText, fontSize = 16.sp, lineHeight = 23.sp),
                enabled = !sending,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                decorationBox = { innerTextField ->
                    Box {
                        if (draft.isEmpty()) {
                            Text("向知行 AI 发送消息", color = SecondaryText, fontSize = 16.sp)
                        }
                        innerTextField()
                    }
                }
            )

            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                FilterChip(
                    selected = !useAgent,
                    onClick = { if (!sending) onModeChange(false) },
                    label = { Text("普通") },
                    enabled = !sending
                )
                Spacer(Modifier.width(7.dp))
                FilterChip(
                    selected = useAgent,
                    onClick = { if (!sending) onModeChange(true) },
                    label = { Text("Agent · 联网") },
                    enabled = !sending
                )
                Spacer(Modifier.weight(1f))
                if (sending) {
                    Button(
                        onClick = onStop,
                        enabled = !stopRequested,
                        shape = CircleShape,
                        modifier = Modifier.size(44.dp),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Text(if (stopRequested) "…" else "■", fontSize = 16.sp)
                    }
                } else {
                    Button(
                        onClick = onSend,
                        enabled = draft.isNotBlank(),
                        shape = CircleShape,
                        modifier = Modifier.size(44.dp),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Text("↑", fontSize = 23.sp)
                    }
                }
            }
        }
    }
}

private fun formatConversationTime(value: String): String {
    val instant = runCatching { Instant.parse(value) }.getOrNull() ?: return value.take(16)
    return runCatching {
        DateTimeFormatter.ofPattern("MM-dd HH:mm")
            .withZone(ZoneId.systemDefault())
            .format(instant)
    }.getOrDefault(value.take(16))
}

private fun friendlyError(exception: Throwable): String {
    return when (exception) {
        is ApiException -> when (exception.statusCode) {
            401 -> "设备令牌无效或已失效，请重新配对。"
            404 -> "会话不存在或已被删除，请返回列表刷新。"
            413 -> "消息太长，请缩短后重试。"
            422 -> exception.message.ifBlank { "请求内容不符合要求。" }
            503 -> exception.message.ifBlank { "模型服务尚未配置或暂不可用。" }
            502, 504 -> exception.message.ifBlank { "模型服务请求失败，请稍后重试。" }
            else -> exception.message.ifBlank { "服务端请求失败（HTTP ${exception.statusCode}）。" }
        }
        is SocketTimeoutException -> "连接超时，请确认知行 AI 服务端正在运行后重试。"
        is ConnectException, is UnknownHostException ->
            "无法连接知行 AI 服务端，请检查服务地址和服务状态。"
        else -> exception.message?.takeIf { it.isNotBlank() }
            ?: "发生未知错误，请重试。"
    }
}
