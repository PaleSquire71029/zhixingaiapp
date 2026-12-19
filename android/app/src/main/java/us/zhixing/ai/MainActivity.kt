package us.zhixing.ai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import okhttp3.Call
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Color(0xFF67D9E8),
                    secondary = Color(0xFF9C9AFB),
                    background = Color(0xFF071326),
                    surface = Color(0xFF10223B)
                )
            ) {
                AppRoot()
            }
        }
    }
}

@Composable
private fun AppRoot() {
    val context = LocalContext.current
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
        ConversationHomeScreen(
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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF08172C), Color(0xFF102A4A), Color(0xFF080F20))
                )
            )
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "知行 AI",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFF2F7FF)
            )
            Text(
                text = "连接你的本地 AI 服务",
                style = MaterialTheme.typography.titleMedium,
                color = Color(0xFFB8CBE2)
            )
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("服务端连接", style = MaterialTheme.typography.titleLarge)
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
                        singleLine = true
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            enabled = !working && serverUrl.isNotBlank(),
                            onClick = {
                                working = true
                                status = "正在检查服务端……"
                                scope.launch {
                                    status = runCatching {
                                        withContext(Dispatchers.IO) {
                                            ServerApi.checkHealth(serverUrl)
                                        }
                                        "服务端连接正常，可以输入配对码。"
                                    }.getOrElse { friendlyError(it) }
                                    working = false
                                }
                            }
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
                            }
                        ) { Text("配对设备") }
                    }
                    if (working) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator()
                            Spacer(Modifier.width(12.dp))
                            Text("正在处理请求……")
                        }
                    }
                    Text(status, color = Color(0xFFB9D6EC))
                }
            }
            Text(
                text = "当前为本地开发测试版本。可连接同一台手机上的“知行 AI 服务端”图形 App，也可使用备用 Termux 服务端。",
                color = Color(0xFF91A8C4),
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

    selectedConversation?.let { conversation ->
        ConversationDetailScreen(
            baseUrl = baseUrl,
            token = token,
            conversation = conversation,
            onBack = {
                selectedConversation = null
                scope.launch { reload() }
            },
            onRePair = onRePair
        )
        return
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF08172C), Color(0xFF102A4A), Color(0xFF080F20))
                )
            )
            .padding(16.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        "知行 AI",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFF2F7FF)
                    )
                    Text("本地会话", color = Color(0xFFB8CBE2))
                }
                Row {
                    TextButton(onClick = { scope.launch { reload() } }) { Text("刷新") }
                    TextButton(onClick = onRePair) { Text("重新配对") }
                }
            }

            Button(
                modifier = Modifier.fillMaxWidth(),
                enabled = !creating,
                onClick = {
                    scope.launch {
                        creating = true
                        error = null
                        try {
                            val created = withContext(Dispatchers.IO) {
                                ServerApi.createConversation(baseUrl, token)
                            }
                            conversations = listOf(created) + conversations
                            selectedConversation = created
                        } catch (exception: Exception) {
                            error = friendlyError(exception)
                        } finally {
                            creating = false
                        }
                    }
                }
            ) {
                Text(if (creating) "正在创建……" else "新建会话")
            }

            if (loading && conversations.isEmpty()) {
                Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else if (error != null && conversations.isEmpty()) {
                Column(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(error.orEmpty(), color = Color(0xFFFFB4AB))
                    Row {
                        TextButton(onClick = { scope.launch { reload() } }) { Text("重试") }
                        if (error?.contains("令牌") == true) {
                            TextButton(onClick = onRePair) { Text("重新配对") }
                        }
                    }
                }
            } else if (conversations.isEmpty()) {
                Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    Text("还没有会话，点击上方按钮创建。", color = Color(0xFFB8CBE2))
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(9.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    items(conversations, key = { it.id }) { conversation ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { selectedConversation = conversation }
                                        .padding(vertical = 4.dp)
                                ) {
                                    Text(
                                        conversation.title,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFFF2F7FF)
                                    )
                                    Text(
                                        "更新于 ${conversation.updatedAt}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFFB8CBE2)
                                    )
                                }
                                TextButton(onClick = { pendingDelete = conversation }) {
                                    Text("删除")
                                }
                            }
                        }
                    }
                }
            }

            if (error != null && conversations.isNotEmpty()) {
                Text(error.orEmpty(), color = Color(0xFFFFB4AB))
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
                            } catch (exception: Exception) {
                                error = friendlyError(exception)
                            } finally {
                                deletingId = null
                            }
                        }
                    }
                ) { Text("删除") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("取消") }
            }
        )
    }
}

@Composable
private fun ConversationDetailScreen(
    baseUrl: String,
    token: String,
    conversation: Conversation,
    onBack: () -> Unit,
    onRePair: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    var messages by remember(conversation.id) { mutableStateOf<List<ChatMessage>>(emptyList()) }
    var draft by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(true) }
    var sending by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var unauthorized by remember { mutableStateOf(false) }
    var streamCall by remember { mutableStateOf<Call?>(null) }
    var streamingContent by remember { mutableStateOf("") }
    var stopRequested by remember { mutableStateOf(false) }
    var userMessageAccepted by remember { mutableStateOf(false) }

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
    LaunchedEffect(messages.size, streamingContent.length, sending) {
        val target = messages.size + if (sending) 1 else 0
        if (target > 0) listState.animateScrollToItem(target - 1)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF08172C), Color(0xFF102A4A), Color(0xFF080F20))
                )
            )
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            TextButton(onClick = onBack) { Text("返回") }
            Text(
                conversation.title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFFF2F7FF)
            )
            TextButton(
                onClick = { scope.launch { reloadMessages() } },
                enabled = !loading
            ) { Text("刷新") }
        }

        if (loading && messages.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else if (!loading && messages.isEmpty() && error == null && !sending) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(
                    "还没有消息，输入内容即可开始与知行 AI 对话。",
                    color = Color(0xFFB8CBE2)
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                state = listState,
                verticalArrangement = Arrangement.spacedBy(9.dp),
                contentPadding = PaddingValues(vertical = 8.dp)
            ) {
                items(messages, key = { it.id }) { message ->
                    val isUser = message.role == "user"
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
                    ) {
                        Surface(
                            modifier = Modifier.widthIn(max = 320.dp),
                            shape = RoundedCornerShape(18.dp),
                            color = if (isUser) Color(0xFF245A78) else Color(0xCC24354D)
                        ) {
                            Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                Text(
                                    if (isUser) "我" else "知行 AI",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFB8DDEC)
                                )
                                Text(message.content, color = Color(0xFFF2F7FF))
                            }
                        }
                    }
                }
                if (sending) {
                    item(key = "streaming-assistant") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Start
                        ) {
                            Surface(
                                modifier = Modifier.widthIn(max = 320.dp),
                                shape = RoundedCornerShape(18.dp),
                                color = Color(0xCC24354D)
                            ) {
                                Column(
                                    Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text(
                                        "知行 AI · 正在生成",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFFB8DDEC)
                                    )
                                    Text(
                                        streamingContent.ifBlank { "正在连接 DeepSeek……" },
                                        color = Color(0xFFF2F7FF)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (error != null) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(error.orEmpty(), color = Color(0xFFFFB4AB))
                Row {
                    TextButton(onClick = { scope.launch { reloadMessages() } }) { Text("重试") }
                    if (unauthorized) {
                        TextButton(onClick = onRePair) { Text("重新配对") }
                    }
                    if (error?.contains("会话不存在") == true) {
                        TextButton(onClick = onBack) { Text("返回列表") }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("向知行 AI 发送消息") },
                enabled = !sending,
                maxLines = 4
            )
            if (sending) {
                Button(
                    enabled = !stopRequested,
                    onClick = {
                        stopRequested = true
                        streamCall?.cancel()
                    }
                ) {
                    Text(if (stopRequested) "停止中" else "停止")
                }
            } else {
                Button(
                    enabled = draft.isNotBlank(),
                    onClick = {
                        val content = draft.trim()
                        error = null
                        unauthorized = false
                        streamingContent = ""
                        sending = true
                        stopRequested = false
                        userMessageAccepted = false

                        streamCall = ServerApi.streamChat(
                            baseUrl,
                            token,
                            conversation.id,
                            content,
                            object : ChatStreamListener {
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
                                    scope.launch {
                                        streamingContent += content
                                    }
                                }

                                override fun onCompleted(message: ChatMessage?) {
                                    scope.launch {
                                        sending = false
                                        streamCall = null
                                        streamingContent = ""
                                        reloadMessages()
                                    }
                                }

                                override fun onFailure(errorCause: Throwable) {
                                    scope.launch {
                                        sending = false
                                        streamCall = null
                                        streamingContent = ""
                                        if (stopRequested) {
                                            error = null
                                            delay(250)
                                            runCatching {
                                                messages = withContext(Dispatchers.IO) {
                                                    ServerApi.getMessages(
                                                        baseUrl,
                                                        token,
                                                        conversation.id
                                                    )
                                                }
                                            }.onFailure { refreshError ->
                                                error = friendlyError(refreshError)
                                            }
                                        } else {
                                            error = friendlyError(errorCause)
                                            unauthorized = errorCause is ApiException &&
                                                errorCause.statusCode == 401
                                            if (userMessageAccepted) reloadMessages()
                                        }
                                    }
                                }
                            }
                        )
                    }
                ) { Text("发送") }
            }
        }
    }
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
        is SocketTimeoutException -> "连接超时，请确认 Termux 服务正在运行后重试。"
        is ConnectException, is UnknownHostException ->
            "无法连接服务端，请检查服务地址和 Termux 服务状态。"
        else -> exception.message?.takeIf { it.isNotBlank() }
            ?: "发生未知错误，请重试。"
    }
}
