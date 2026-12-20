package us.zhixing.ai.server

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.content.Intent
import android.net.Uri
import android.database.sqlite.SQLiteDatabase
import java.io.File
import java.io.IOException
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

private val ConsoleBlue = Color(0xFF456EE8)
private val ConsoleInk = Color(0xFF202938)
private val ConsoleMuted = Color(0xFF718096)
private val ConsoleLine = Color(0xFFE1E7F0)
private val ConsoleCanvas = Color(0xFFF7F8FA)

private enum class ConsoleTab(val title: String, val iconText: String) {
    OVERVIEW("总览", "⌂"),
    MODEL("模型/API", "◇"),
    AGENT("提示词/Agent", "✎"),
    RECORDS("调用记录", "≋"),
    SECURITY("安全备份", "♧"),
}

private data class AdminRecentReply(
    val createdAt: String,
    val totalTokens: Long?,
)

private data class ServerAdminOverview(
    val activeDevices: Long,
    val conversations: Long,
    val messages: Long,
    val assistantReplies: Long,
    val inputTokens: Long,
    val outputTokens: Long,
    val totalTokens: Long,
    val databaseSizeBytes: Long,
    val recentReplies: List<AdminRecentReply>,
    val providerName: String,
    val providerModel: String,
    val providerBaseUrl: String,
    val providerApiKeyConfigured: Boolean,
)

private fun fetchServerAdminOverview(baseUrl: String): ServerAdminOverview {
    require(baseUrl.startsWith("http://127.0.0.1:")) {
        "管理概览只允许访问本机服务地址。"
    }
    val connection = URL(baseUrl.trimEnd('/') + "/api/v1/server/overview")
        .openConnection() as HttpURLConnection
    return try {
        connection.requestMethod = "GET"
        connection.connectTimeout = 4000
        connection.readTimeout = 4000
        if (connection.responseCode != HttpURLConnection.HTTP_OK) {
            throw IOException("读取服务统计失败（HTTP ${connection.responseCode}）")
        }
        val payload = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
        val usage = payload.optJSONObject("usage") ?: JSONObject()
        val provider = payload.optJSONObject("provider") ?: JSONObject()
        val recentArray = payload.optJSONArray("recent_replies")
        val recent = buildList {
            if (recentArray != null) {
                for (index in 0 until recentArray.length()) {
                    val item = recentArray.optJSONObject(index) ?: continue
                    val itemUsage = item.optJSONObject("usage")
                    add(
                        AdminRecentReply(
                            createdAt = item.optString("created_at"),
                            totalTokens = itemUsage?.optLong("total_tokens")?.takeIf { it > 0L },
                        )
                    )
                }
            }
        }
        ServerAdminOverview(
            activeDevices = payload.optLong("active_devices"),
            conversations = payload.optLong("conversations"),
            messages = payload.optLong("messages"),
            assistantReplies = payload.optLong("assistant_replies"),
            inputTokens = usage.optLong("input_tokens"),
            outputTokens = usage.optLong("output_tokens"),
            totalTokens = usage.optLong("total_tokens"),
            databaseSizeBytes = payload.optLong("database_size_bytes"),
            recentReplies = recent,
            providerName = provider.optString("name", "DeepSeek"),
            providerModel = provider.optString("model", "deepseek-flash"),
            providerBaseUrl = provider.optString("base_url"),
            providerApiKeyConfigured = provider.optBoolean("api_key_configured"),
        )
    } finally {
        connection.disconnect()
    }
}

private data class LocalToolsUiStatus(
    val searchMobAvailable: Boolean,
    val detail: String,
    val endpoint: String,
    val releaseUrl: String,
)

private fun fetchLocalToolsUiStatus(baseUrl: String): LocalToolsUiStatus {
    require(baseUrl.startsWith("http://127.0.0.1:")) { "工具状态只允许访问本机服务。" }
    val connection = URL(baseUrl.trimEnd('/') + "/api/v1/server/tools/status")
        .openConnection() as HttpURLConnection
    return try {
        connection.requestMethod = "GET"
        connection.connectTimeout = 3000
        connection.readTimeout = 4000
        if (connection.responseCode != HttpURLConnection.HTTP_OK) {
            throw IOException("读取本地工具状态失败（HTTP " + connection.responseCode + "）")
        }
        val payload = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
        val search = payload.optJSONObject("searchmob") ?: JSONObject()
        LocalToolsUiStatus(
            searchMobAvailable = search.optBoolean("available"),
            detail = search.optString("detail", "没有收到 SearchMob 状态。"),
            endpoint = search.optString("endpoint", "http://127.0.0.1:8787"),
            releaseUrl = search.optString("release_url", "https://github.com/FlintWave/SearchMob/releases/tag/v26.11.02"),
        )
    } finally {
        connection.disconnect()
    }
}

private data class AdminPromptSettings(
    val chatAdditionalPrompt: String = "",
    val agentAdditionalPrompt: String = "",
)

private fun fetchAdminPrompts(baseUrl: String): AdminPromptSettings {
    require(baseUrl.startsWith("http://127.0.0.1:")) { "提示词管理只允许访问本机服务地址。" }
    val connection = URL(baseUrl.trimEnd('/') + "/api/v1/server/prompts").openConnection() as HttpURLConnection
    return try {
        connection.requestMethod = "GET"
        connection.connectTimeout = 4000
        connection.readTimeout = 4000
        if (connection.responseCode != HttpURLConnection.HTTP_OK) {
            throw IOException("读取提示词失败（HTTP " + connection.responseCode + "）")
        }
        val payload = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
        AdminPromptSettings(
            chatAdditionalPrompt = payload.optString("chat_additional_prompt"),
            agentAdditionalPrompt = payload.optString("agent_additional_prompt"),
        )
    } finally {
        connection.disconnect()
    }
}

private fun saveAdminPrompts(baseUrl: String, value: AdminPromptSettings): AdminPromptSettings {
    require(baseUrl.startsWith("http://127.0.0.1:")) { "提示词管理只允许访问本机服务地址。" }
    val connection = URL(baseUrl.trimEnd('/') + "/api/v1/server/prompts").openConnection() as HttpURLConnection
    return try {
        connection.requestMethod = "PUT"
        connection.connectTimeout = 4000
        connection.readTimeout = 4000
        connection.doOutput = true
        connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
        val body = JSONObject()
            .put("chat_additional_prompt", value.chatAdditionalPrompt)
            .put("agent_additional_prompt", value.agentAdditionalPrompt)
        connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
        if (connection.responseCode != HttpURLConnection.HTTP_OK) {
            throw IOException("保存提示词失败（HTTP " + connection.responseCode + "）")
        }
        val payload = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
        AdminPromptSettings(
            chatAdditionalPrompt = payload.optString("chat_additional_prompt"),
            agentAdditionalPrompt = payload.optString("agent_additional_prompt"),
        )
    } finally {
        connection.disconnect()
    }
}

private fun formatAdminBytes(value: Long): String = when {
    value >= 1024L * 1024L -> String.format("%.1f MB", value / (1024.0 * 1024.0))
    value >= 1024L -> String.format("%.1f KB", value / 1024.0)
    else -> "${value} B"
}

private fun formatAdminCount(value: Long): String = "%,d".format(value)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = lightColorScheme(
                    primary = ConsoleBlue,
                    secondary = Color(0xFF6686C9),
                    background = ConsoleCanvas,
                    surface = Color.White,
                    onSurface = ConsoleInk,
                )
            ) {
                ServerConsole()
            }
        }
    }
}

@Composable
private fun ServerConsole() {
    val context = LocalContext.current
    val state by ServerRuntime.state.collectAsState()
    var selectedTab by remember { mutableStateOf(ConsoleTab.OVERVIEW) }
    var portText by remember { mutableStateOf(ServerPreferences.readPort(context).toString()) }
    var keepAwake by remember { mutableStateOf(ServerPreferences.keepCpuAwake(context)) }
    var feedback by remember { mutableStateOf<String?>(null) }
    var apiKeyDraft by remember { mutableStateOf("") }
    var keyConfigured by remember { mutableStateOf(DeepSeekSecretStore.isConfigured(context)) }
    var confirmClearKey by remember { mutableStateOf(false) }
    var chatAdditionalPrompt by remember { mutableStateOf("") }
    var agentAdditionalPrompt by remember { mutableStateOf("") }
    var promptsLoading by remember { mutableStateOf(false) }
    var promptsSaving by remember { mutableStateOf(false) }
    var promptsFeedback by remember { mutableStateOf<String?>(null) }
    var adminOverview by remember { mutableStateOf<ServerAdminOverview?>(null) }
    var overviewLoading by remember { mutableStateOf(false) }
    var overviewError by remember { mutableStateOf<String?>(null) }
    var searchMobStatus by remember {
        mutableStateOf(
            LocalToolsUiStatus(
                searchMobAvailable = false,
                detail = "尚未检测本机 SearchMob。",
                endpoint = "http://127.0.0.1:8787",
                releaseUrl = "https://github.com/FlintWave/SearchMob/releases/tag/v26.11.02",
            )
        )
    }
    var searchMobLoading by remember { mutableStateOf(false) }
    var searchMobError by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    fun refreshAdminOverview() {
        if (state.phase != ServerPhase.RUNNING) {
            overviewError = "服务运行后才能读取统计。"
            adminOverview = null
            return
        }
        scope.launch {
            overviewLoading = true
            overviewError = null
            try {
                adminOverview = withContext(Dispatchers.IO) {
                    fetchServerAdminOverview(state.baseUrl)
                }
            } catch (error: Exception) {
                overviewError = error.message ?: "读取服务统计失败。"
            } finally {
                overviewLoading = false
            }
        }
    }
    val editable = state.phase == ServerPhase.STOPPED || state.phase == ServerPhase.ERROR

    fun refreshSearchMobStatus() {
        if (state.phase != ServerPhase.RUNNING) {
            searchMobError = "请先启动知行服务端再检测本地搜索。"
            searchMobStatus = searchMobStatus.copy(searchMobAvailable = false)
            return
        }
        scope.launch {
            searchMobLoading = true
            searchMobError = null
            try {
                searchMobStatus = withContext(Dispatchers.IO) { fetchLocalToolsUiStatus(state.baseUrl) }
            } catch (error: Exception) {
                searchMobError = error.message ?: "本地搜索状态读取失败。"
                searchMobStatus = searchMobStatus.copy(searchMobAvailable = false, detail = searchMobError.orEmpty())
            } finally {
                searchMobLoading = false
            }
        }
    }

    fun openSearchMob() {
        val launchIntent = context.packageManager.getLaunchIntentForPackage("org.searchmob")
        if (launchIntent != null) context.startActivity(launchIntent)
        else context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(searchMobStatus.releaseUrl)))
    }

    fun refreshPrompts() {
        if (state.phase != ServerPhase.RUNNING) {
            promptsFeedback = "请先启动本机服务再读取提示词。"
            return
        }
        scope.launch {
            promptsLoading = true
            promptsFeedback = null
            try {
                val result = withContext(Dispatchers.IO) { fetchAdminPrompts(state.baseUrl) }
                chatAdditionalPrompt = result.chatAdditionalPrompt
                agentAdditionalPrompt = result.agentAdditionalPrompt
                promptsFeedback = "已读取服务端已保存的补充规则。"
            } catch (error: Exception) {
                promptsFeedback = error.message ?: "读取提示词失败。"
            } finally {
                promptsLoading = false
            }
        }
    }

    fun savePrompts() {
        if (state.phase != ServerPhase.RUNNING) {
            promptsFeedback = "请先启动本机服务再保存提示词。"
            return
        }
        scope.launch {
            promptsSaving = true
            promptsFeedback = null
            try {
                val result = withContext(Dispatchers.IO) {
                    saveAdminPrompts(state.baseUrl, AdminPromptSettings(chatAdditionalPrompt, agentAdditionalPrompt))
                }
                chatAdditionalPrompt = result.chatAdditionalPrompt
                agentAdditionalPrompt = result.agentAdditionalPrompt
                promptsFeedback = "保存成功；后续新请求将使用更新后的补充规则。"
            } catch (error: Exception) {
                promptsFeedback = error.message ?: "保存提示词失败。"
            } finally {
                promptsSaving = false
            }
        }
    }

    val startServer: (Int) -> Unit = { port ->
        ServerPreferences.savePort(context, port)
        ServerForegroundService.start(context, port)
        feedback = "启动请求已发送，正在等待服务监听成功……"
    }

    val databasePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                feedback = "正在验证并导入数据库……"
                val result = withContext(Dispatchers.IO) {
                    runCatching { importTermuxDatabase(context, uri) }
                }
                feedback = result.getOrElse { error ->
                    "导入失败：" + (error.message ?: "无法读取数据库文件")
                }
            }
        }
    }

    val notificationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) portText.toIntOrNull()?.let(startServer)
        else feedback = "通知权限未开启。请允许通知后启动服务。"
    }

    fun requestStart() {
        val port = portText.toIntOrNull()
        if (port == null || port !in 1024..65535) {
            feedback = "端口必须是 1024 至 65535 之间的整数。"
            return
        }
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        else startServer(port)
    }

    LaunchedEffect(state.phase, state.baseUrl) {
        if (state.phase == ServerPhase.RUNNING) {
            refreshAdminOverview()
        } else {
            adminOverview = null
        }
    }

    LaunchedEffect(state.phase, state.baseUrl, selectedTab) {
        if (state.phase == ServerPhase.RUNNING && selectedTab == ConsoleTab.AGENT) {
            refreshPrompts()
            refreshSearchMobStatus()
        }
    }

    Scaffold(containerColor = ConsoleCanvas) { innerPadding ->
        Column(Modifier.fillMaxSize().padding(innerPadding)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            "WORKSPACE / AI SERVICE",
                            color = ConsoleBlue,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Text("后端控制台", color = ConsoleInk, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        Text("管理模型、Agent 与服务运行状态", color = ConsoleMuted, style = MaterialTheme.typography.bodySmall)
                    }
                    StatePill(
                        when (state.phase) {
                            ServerPhase.RUNNING -> "服务运行中"
                            ServerPhase.STARTING -> "启动中"
                            ServerPhase.STOPPING -> "停止中"
                            ServerPhase.ERROR -> "服务异常"
                            ServerPhase.STOPPED -> "服务已停止"
                        },
                        when (state.phase) {
                            ServerPhase.RUNNING -> Color(0xFF19856B)
                            ServerPhase.ERROR -> Color(0xFFB44848)
                            else -> ConsoleMuted
                        },
                    )
                }
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = Color.White,
                    shape = RoundedCornerShape(19.dp),
                    border = BorderStroke(1.dp, ConsoleLine),
                    shadowElevation = 2.dp,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(5.dp),
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        ConsoleTab.values().forEach { tab ->
                            val selected = selectedTab == tab
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (selected) Color(0xFFEAF0FF) else Color.Transparent)
                                    .clickable { selectedTab = tab }
                                    .padding(horizontal = 2.dp, vertical = 9.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    tab.iconText,
                                    color = if (selected) ConsoleBlue else ConsoleMuted,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleSmall,
                                )
                                Text(
                                    tab.title,
                                    color = if (selected) ConsoleBlue else ConsoleMuted,
                                    fontSize = 9.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                when (selectedTab) {
                    ConsoleTab.OVERVIEW -> OverviewPage(
                        phase = state.phase,
                        message = state.message,
                        baseUrl = state.baseUrl,
                        portText = portText,
                        onPortChange = { portText = it.filter(Char::isDigit).take(5) },
                        editable = editable,
                        onStart = ::requestStart,
                        onStop = { ServerForegroundService.stop(context) },
                        pairingCode = state.pairingCode,
                        keyConfigured = keyConfigured,
                        overview = adminOverview,
                        overviewLoading = overviewLoading,
                        overviewError = overviewError,
                        onRefreshOverview = ::refreshAdminOverview,
                        onCopy = { label, value ->
                            copyText(context, label, value)
                            feedback = "$label 已复制。"
                        },
                    )
                    ConsoleTab.MODEL -> ModelPage(
                        providerName = adminOverview?.providerName ?: "DeepSeek",
                        providerModel = adminOverview?.providerModel ?: "deepseek-flash",
                        providerBaseUrl = adminOverview?.providerBaseUrl.orEmpty(),
                        keyConfigured = keyConfigured,
                        apiKeyDraft = apiKeyDraft,
                        onApiKeyChange = { apiKeyDraft = it },
                        editable = editable,
                        onSave = {
                            runCatching { DeepSeekSecretStore.save(context, apiKeyDraft) }
                                .onSuccess {
                                    keyConfigured = true
                                    apiKeyDraft = ""
                                    feedback = "API Key 已通过 Android Keystore 加密保存，重启服务后生效。"
                                }
                                .onFailure { error -> feedback = "保存失败：" + (error.message ?: "无法保存密钥") }
                        },
                        onClear = { confirmClearKey = true },
                    )
                    ConsoleTab.AGENT -> AgentPage(
                        serverRunning = state.phase == ServerPhase.RUNNING,
                        keyConfigured = keyConfigured,
                        chatAdditionalPrompt = chatAdditionalPrompt,
                        agentAdditionalPrompt = agentAdditionalPrompt,
                        promptsLoading = promptsLoading,
                        promptsSaving = promptsSaving,
                        promptsFeedback = promptsFeedback,
                        searchMobStatus = searchMobStatus,
                        searchMobLoading = searchMobLoading,
                        searchMobError = searchMobError,
                        onRefreshSearchMob = ::refreshSearchMobStatus,
                        onOpenSearchMob = ::openSearchMob,
                        onChatPromptChange = { chatAdditionalPrompt = it },
                        onAgentPromptChange = { agentAdditionalPrompt = it },
                        onRefreshPrompts = ::refreshPrompts,
                        onSavePrompts = ::savePrompts,
                    )
                    ConsoleTab.RECORDS -> RecordsPage(
                        overview = adminOverview,
                        loading = overviewLoading,
                        error = overviewError,
                        onRefresh = ::refreshAdminOverview,
                    )
                    ConsoleTab.SECURITY -> ManagePage(
                        keepAwake = keepAwake,
                        onKeepAwakeChange = {
                            keepAwake = it
                            ServerPreferences.setKeepCpuAwake(context, it)
                            if (state.phase == ServerPhase.RUNNING || state.phase == ServerPhase.STARTING) {
                                ServerForegroundService.refreshWakeLock(context)
                            }
                        },
                        onImportDatabase = { databasePicker.launch(arrayOf("*/*")) },
                        importEnabled = editable,
                        onOpenAppSettings = {
                            context.startActivity(
                                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                                    .setData(Uri.parse("package:" + context.packageName))
                            )
                        },
                    )
                }

                if (!feedback.isNullOrBlank()) {
                    Surface(shape = RoundedCornerShape(12.dp), color = Color(0xFFEAF0FF), modifier = Modifier.fillMaxWidth()) {
                        Text(feedback.orEmpty(), modifier = Modifier.padding(12.dp), color = ConsoleBlue, style = MaterialTheme.typography.bodySmall)
                    }
                }
                Spacer(Modifier.height(10.dp))
            }
        }
    }

    if (confirmClearKey) {
        AlertDialog(
            onDismissRequest = { confirmClearKey = false },
            title = { Text("清除 DeepSeek API Key？") },
            text = { Text("清除后，普通 AI 聊天将无法生成回复，直到重新配置 Key。") },
            confirmButton = {
                TextButton(onClick = {
                    DeepSeekSecretStore.clear(context)
                    keyConfigured = false
                    apiKeyDraft = ""
                    confirmClearKey = false
                    feedback = "API Key 已从本机密钥存储中清除。"
                }) { Text("清除") }
            },
            dismissButton = { TextButton(onClick = { confirmClearKey = false }) { Text("取消") } },
        )
    }

    LaunchedEffect(state.phase, state.message) {
        if (state.phase == ServerPhase.ERROR) feedback = state.message
    }
}

@Composable
private fun OverviewPage(
    phase: ServerPhase,
    message: String,
    baseUrl: String,
    portText: String,
    onPortChange: (String) -> Unit,
    editable: Boolean,
    onStart: () -> Unit,
    onStop: () -> Unit,
    pairingCode: String?,
    keyConfigured: Boolean,
    overview: ServerAdminOverview?,
    overviewLoading: Boolean,
    overviewError: String?,
    onRefreshOverview: () -> Unit,
    onCopy: (String, String) -> Unit,
) {
    StatusCard(phase, message)
    ConsoleCard("运行概况") {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("来自本机 SQLite 的真实聚合数据", color = ConsoleMuted, style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.weight(1f))
            TextButton(onClick = onRefreshOverview, enabled = phase == ServerPhase.RUNNING && !overviewLoading) {
                Text(if (overviewLoading) "读取中…" else "刷新")
            }
        }
        if (overview != null) {
            InfoRow("已配对设备", formatAdminCount(overview.activeDevices))
            InfoRow("会话数量", formatAdminCount(overview.conversations))
            InfoRow("消息数量", formatAdminCount(overview.messages))
            InfoRow("已保存回复", formatAdminCount(overview.assistantReplies))
            InfoRow("累计 Token", formatAdminCount(overview.totalTokens))
            InfoRow("数据库", formatAdminBytes(overview.databaseSizeBytes))
        } else {
            Text(overviewError ?: "服务运行后显示统计。", color = ConsoleMuted, style = MaterialTheme.typography.bodySmall)
        }
    }

    ConsoleCard("服务控制") {
        OutlinedTextField(
            value = portText,
            onValueChange = onPortChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("本地端口") },
            supportingText = { Text("默认 8765 · 仅监听 127.0.0.1 · 不开放公网") },
            singleLine = true,
            enabled = editable,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(onClick = onStart, enabled = editable, modifier = Modifier.weight(1f)) { Text("启动服务") }
            OutlinedButton(
                onClick = onStop,
                enabled = phase == ServerPhase.RUNNING || phase == ServerPhase.STARTING,
                modifier = Modifier.weight(1f),
            ) { Text("停止服务") }
        }
    }

    ConsoleCard("连接与配对") {
        Text("服务地址", color = ConsoleMuted, style = MaterialTheme.typography.labelMedium)
        Text(baseUrl, color = ConsoleBlue, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        OutlinedButton(onClick = { onCopy("服务地址", baseUrl) }, modifier = Modifier.fillMaxWidth()) { Text("复制服务地址") }
        ConsoleDivider()
        Text("一次性配对码", color = ConsoleMuted, style = MaterialTheme.typography.labelMedium)
        if (phase == ServerPhase.RUNNING && !pairingCode.isNullOrBlank()) {
            Text(pairingCode, color = ConsoleInk, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text("有效期 5 分钟，只能使用一次。服务重启后会生成新配对码。", color = ConsoleMuted, style = MaterialTheme.typography.bodySmall)
            OutlinedButton(onClick = { onCopy("配对码", pairingCode) }, modifier = Modifier.fillMaxWidth()) { Text("复制配对码") }
        } else {
            Text("服务成功启动后显示配对码。", color = ConsoleMuted)
        }
    }

    ConsoleCard("模型与连接状态") {
        InfoRow("当前模型", "DeepSeek Flash · deepseek-flash")
        InfoRow("API Key", if (keyConfigured) "已加密保存" else "未配置")
        InfoRow("监听范围", "127.0.0.1")
        Text("Token 统计只累计 Provider 实际返回的 usage；没有返回 usage 的请求不会估算。", color = ConsoleMuted, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun ModelPage(
    providerName: String,
    providerModel: String,
    providerBaseUrl: String,
    keyConfigured: Boolean,
    apiKeyDraft: String,
    onApiKeyChange: (String) -> Unit,
    editable: Boolean,
    onSave: () -> Unit,
    onClear: () -> Unit,
) {
    ConsoleCard("模型与 API") {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(providerName, color = ConsoleInk, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                Text(providerModel, color = ConsoleMuted, style = MaterialTheme.typography.bodySmall)
            }
            StatePill("当前模型", ConsoleBlue)
        }
        InfoRow("API Base URL", providerBaseUrl.ifBlank { "服务启动后读取" })
        ConsoleDivider()
        Text(
            if (keyConfigured) "API Key 已通过 Android Keystore + AES-GCM 加密保存" else "尚未配置 API Key",
            color = if (keyConfigured) Color(0xFF19856B) else Color(0xFFB7791F),
            fontWeight = FontWeight.Medium,
        )
        OutlinedTextField(
            value = apiKeyDraft,
            onValueChange = onApiKeyChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text(if (keyConfigured) "输入新 Key 以替换" else "DeepSeek API Key") },
            placeholder = { Text("粘贴 API Key") },
            visualTransformation = PasswordVisualTransformation(),
            singleLine = true,
            enabled = editable,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(onClick = onSave, enabled = editable && apiKeyDraft.isNotBlank(), modifier = Modifier.weight(1f)) { Text("安全保存") }
            OutlinedButton(onClick = onClear, enabled = editable && keyConfigured, modifier = Modifier.weight(1f)) { Text("清除密钥") }
        }
        Text("Key 只保存在服务端设备密钥库，服务启动时短暂进入本机 Python 进程内存，不会发送给聊天客户端。修改前请停止服务，保存后重新启动。", color = ConsoleMuted, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun AgentPage(
    serverRunning: Boolean,
    keyConfigured: Boolean,
    chatAdditionalPrompt: String,
    agentAdditionalPrompt: String,
    promptsLoading: Boolean,
    promptsSaving: Boolean,
    promptsFeedback: String?,
    searchMobStatus: LocalToolsUiStatus,
    searchMobLoading: Boolean,
    searchMobError: String?,
    onRefreshSearchMob: () -> Unit,
    onOpenSearchMob: () -> Unit,
    onChatPromptChange: (String) -> Unit,
    onAgentPromptChange: (String) -> Unit,
    onRefreshPrompts: () -> Unit,
    onSavePrompts: () -> Unit,
) {
    ConsoleCard("Agent 与工具状态") {
        Text(
            "工具执行位置在这里明确区分：本地工具由这台手机的服务端执行，云端托管工具仍由 DeepSeek 执行。",
            color = ConsoleMuted,
            style = MaterialTheme.typography.bodySmall,
        )
        ToolStatusRow(
            title = "日期 / 时间 · date_time",
            description = "本机 Android 系统时钟与时区 · R0 · 无需联网",
            available = serverRunning,
        )
        ConsoleDivider()
        ToolStatusRow(
            title = "网页搜索 · deepseek_web_search",
            description = "DeepSeek 云端托管搜索，不是手机本地搜索",
            available = serverRunning && keyConfigured,
        )
        ConsoleDivider()
        ToolStatusRow(
            title = "网页读取 · deepseek_read_url",
            description = "DeepSeek 云端托管网页读取，不是手机本地执行",
            available = serverRunning && keyConfigured,
        )
        ConsoleDivider()
        ToolStatusRow(
            title = "本机网页搜索 · SearchMob",
            description = if (searchMobStatus.searchMobAvailable) {
                "已连接 " + searchMobStatus.endpoint + " · 由本机 SearchMob 执行"
            } else {
                "尚未连接 · 需要在这台手机安装并启动 SearchMob"
            },
            available = searchMobStatus.searchMobAvailable,
        )
        Text(
            searchMobError ?: searchMobStatus.detail,
            color = if (searchMobStatus.searchMobAvailable) ConsoleMuted else Color(0xFFB7791F),
            style = MaterialTheme.typography.bodySmall,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(
                onClick = onRefreshSearchMob,
                enabled = serverRunning && !searchMobLoading,
                modifier = Modifier.weight(1f),
            ) {
                Text(if (searchMobLoading) "检测中…" else "检测本地搜索")
            }
            Button(onClick = onOpenSearchMob, modifier = Modifier.weight(1f)) {
                Text(if (searchMobStatus.searchMobAvailable) "打开 SearchMob" else "安装 / 查看")
            }
        }
        Text(
            "SearchMob 是独立开源伴侣应用，不包含在知行 APK 中。安装并启动它后，发送“本地搜索：关键词”即可在手机本地执行；未连接时会明确报错，不会自动回退云端。",
            color = ConsoleMuted,
            style = MaterialTheme.typography.bodySmall,
        )
    }

    ConsoleCard("提示词补充规则") {
        Text(
            "这里只编辑回答风格与偏好补充规则。系统身份、只读工具边界和权限检查仍由代码固定，不能被这里的文本关闭。",
            color = ConsoleMuted,
            style = MaterialTheme.typography.bodySmall,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("普通聊天补充规则", color = ConsoleInk, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.weight(1f))
            Text(chatAdditionalPrompt.length.toString() + "/12000", color = ConsoleMuted, style = MaterialTheme.typography.labelSmall)
        }
        OutlinedTextField(
            value = chatAdditionalPrompt,
            onValueChange = onChatPromptChange,
            modifier = Modifier.fillMaxWidth(),
            enabled = serverRunning && !promptsSaving,
            placeholder = { Text("例如：先给出结论，再列出必要步骤。") },
            minLines = 4,
            maxLines = 8,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Agent 补充规则", color = ConsoleInk, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.weight(1f))
            Text(agentAdditionalPrompt.length.toString() + "/12000", color = ConsoleMuted, style = MaterialTheme.typography.labelSmall)
        }
        OutlinedTextField(
            value = agentAdditionalPrompt,
            onValueChange = onAgentPromptChange,
            modifier = Modifier.fillMaxWidth(),
            enabled = serverRunning && !promptsSaving,
            placeholder = { Text("例如：优先使用中文来源，并简要说明检索日期。") },
            minLines = 4,
            maxLines = 8,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(
                onClick = onRefreshPrompts,
                enabled = serverRunning && !promptsLoading && !promptsSaving,
                modifier = Modifier.weight(1f),
            ) {
                Text(if (promptsLoading) "读取中…" else "重新读取")
            }
            Button(
                onClick = onSavePrompts,
                enabled = serverRunning && !promptsSaving && !promptsLoading,
                modifier = Modifier.weight(1f),
            ) {
                Text(if (promptsSaving) "保存中…" else "保存规则")
            }
        }
        if (!promptsFeedback.isNullOrBlank()) {
            Text(
                promptsFeedback,
                color = if (promptsFeedback.contains("失败")) Color(0xFFB44848) else ConsoleBlue,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }

    ConsoleCard("工具执行边界") {
        InfoRow("本机日期工具", "R0 · 只读系统时钟")
        InfoRow("本机网页搜索", if (searchMobStatus.searchMobAvailable) "SearchMob · 已连接" else "SearchMob · 未连接")
        InfoRow("云端网页搜索 / 读取", "DeepSeek 托管（显式选择）")
        InfoRow("任意 Shell / 文件写入", "未开放")
    }
}

@Composable
private fun RecordsPage(
    overview: ServerAdminOverview?,
    loading: Boolean,
    error: String?,
    onRefresh: () -> Unit,
) {
    ConsoleCard("真实调用与 Token 统计") {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("只读取 SQLite 中已保存的助手回复和 Provider usage", color = ConsoleMuted, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
            TextButton(onClick = onRefresh, enabled = !loading) {
                Text(if (loading) "读取中…" else "刷新")
            }
        }
        if (overview != null) {
            InfoRow("已保存回复", formatAdminCount(overview.assistantReplies))
            InfoRow("输入 Token", formatAdminCount(overview.inputTokens))
            InfoRow("输出 Token", formatAdminCount(overview.outputTokens))
            InfoRow("累计 Token", formatAdminCount(overview.totalTokens))
        } else {
            Text(error ?: "服务运行后显示真实统计。", color = ConsoleMuted, style = MaterialTheme.typography.bodySmall)
        }
    }
    ConsoleCard("最近保存的回复") {
        val recent = overview?.recentReplies.orEmpty()
        if (recent.isEmpty()) {
            Text("暂无已保存的助手回复记录。", color = ConsoleMuted, style = MaterialTheme.typography.bodySmall)
        } else {
            recent.forEachIndexed { index, reply ->
                if (index > 0) ConsoleDivider()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("助手回复", color = ConsoleInk, fontWeight = FontWeight.Medium)
                        Text(reply.createdAt.take(16).replace('T', ' '), color = ConsoleMuted, style = MaterialTheme.typography.bodySmall)
                    }
                    Text(
                        reply.totalTokens?.let { "$it tokens" } ?: "无 usage",
                        color = ConsoleBlue,
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
    ConsoleCard("统计范围") {
        Text(
            "当前持久化了真实回复数和 Provider 返回的 Token 用量。首字延迟、生成速度、失败 HTTP 请求和工具耗时尚未写入日志，因此不显示这些指标或趋势图。",
            color = ConsoleMuted,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Composable
private fun ManagePage(
    keepAwake: Boolean,
    onKeepAwakeChange: (Boolean) -> Unit,
    onImportDatabase: () -> Unit,
    importEnabled: Boolean,
    onOpenAppSettings: () -> Unit,
) {
    ConsoleCard("数据库迁移与备份") {
        Text("可以从 Termux 导入旧 SQLite 数据库，保留会话、设备配对关系和聊天记录。导入前必须停止 Termux 服务。", color = ConsoleMuted, style = MaterialTheme.typography.bodySmall)
        OutlinedButton(onClick = onImportDatabase, enabled = importEnabled, modifier = Modifier.fillMaxWidth()) { Text("选择 Termux 数据库并导入") }
        Text("Termux 导出示例：cp ~/.zhixingai-server/zhixingai.sqlite3 ~/storage/shared/Download/zhixingai.sqlite3", color = ConsoleMuted, style = MaterialTheme.typography.bodySmall)
    }
    ConsoleCard("后台运行") {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("锁屏时保持 CPU 唤醒", color = ConsoleInk, fontWeight = FontWeight.Medium)
                Text("仅在锁屏后仍需持续响应时开启；会增加耗电。默认关闭。", color = ConsoleMuted, style = MaterialTheme.typography.bodySmall)
            }
            Switch(checked = keepAwake, onCheckedChange = onKeepAwakeChange)
        }
        Text("Android 前台服务通知会持续显示运行状态，并提供停止入口。系统强制停止、重启或厂商电池管控仍可能中断服务。", color = ConsoleMuted, style = MaterialTheme.typography.bodySmall)
        OutlinedButton(onClick = onOpenAppSettings, modifier = Modifier.fillMaxWidth()) { Text("打开应用设置（通知 / 电池）") }
    }
    ConsoleCard("安全说明") {
        InfoRow("默认监听", "127.0.0.1")
        InfoRow("密钥存储", "Android Keystore · AES-GCM")
        InfoRow("默认外部访问", "关闭")
        Text("不将设备令牌或 API Key 放入备份、日志或客户端。", color = ConsoleMuted, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun ConsoleCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, ConsoleLine.copy(alpha = 0.8f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(title, color = ConsoleInk, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            content()
        }
    }
}

@Composable
private fun ConsoleDivider() {
    Box(Modifier.fillMaxWidth().height(1.dp).background(ConsoleLine))
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = ConsoleMuted, style = MaterialTheme.typography.bodySmall)
        Text(value, color = ConsoleInk, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun StatePill(label: String, color: Color) {
    Surface(color = color.copy(alpha = 0.1f), shape = RoundedCornerShape(50)) {
        Text(label, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), color = color, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun ToolStatusRow(title: String, description: String, available: Boolean) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.size(10.dp).background(if (available) Color(0xFF19856B) else Color(0xFFB7791F), CircleShape))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, color = ConsoleInk, fontWeight = FontWeight.Medium)
            Text(description, color = ConsoleMuted, style = MaterialTheme.typography.bodySmall)
        }
        StatePill(if (available) "可用" else "不可用", if (available) Color(0xFF19856B) else Color(0xFFB7791F))
    }
}

@Composable
private fun StatusCard(phase: ServerPhase, message: String) {
    val (label, tint) = when (phase) {
        ServerPhase.STOPPED -> "已停止" to Color(0xFF718096)
        ServerPhase.STARTING -> "启动中" to Color(0xFFB7791F)
        ServerPhase.RUNNING -> "运行中" to Color(0xFF19856B)
        ServerPhase.STOPPING -> "停止中" to Color(0xFFB7791F)
        ServerPhase.ERROR -> "启动失败" to Color(0xFFB44848)
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, ConsoleLine),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(38.dp).background(tint.copy(alpha = 0.12f), CircleShape), contentAlignment = Alignment.Center) {
                Box(Modifier.size(10.dp).background(tint, CircleShape))
            }
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(label, color = ConsoleInk, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(message, color = ConsoleMuted, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

private fun importTermuxDatabase(context: Context, source: Uri): String {
    val directory = File(context.filesDir, "zhixing-ai-server")
    if (!directory.exists() && !directory.mkdirs()) {
        throw IOException("无法创建服务端数据目录")
    }

    val staging = File(directory, "zhixingai.import.sqlite3")
    val destination = File(directory, "zhixingai.sqlite3")
    staging.delete()

    context.contentResolver.openInputStream(source)?.use { input ->
        staging.outputStream().buffered().use { output ->
            input.copyTo(output)
        }
    } ?: throw IOException("无法打开所选文件")

    if (staging.length() < 100L || staging.length() > 100L * 1024L * 1024L) {
        staging.delete()
        throw IOException("数据库文件大小异常")
    }

    try {
        val database = SQLiteDatabase.openDatabase(
            staging.absolutePath,
            null,
            SQLiteDatabase.OPEN_READONLY
        )
        database.use { db ->
            val tables = mutableSetOf<String>()
            db.rawQuery(
                "SELECT name FROM sqlite_master WHERE type='table'",
                null
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    tables += cursor.getString(0)
                }
            }

            val required = setOf("users", "paired_devices", "conversations", "messages")
            if (!tables.containsAll(required)) {
                throw IOException("所选文件不是知行 AI 服务端数据库，缺少必要数据表")
            }

            val integrityOk = db.rawQuery("PRAGMA integrity_check", null).use { cursor ->
                cursor.moveToFirst() && cursor.getString(0) == "ok"
            }
            if (!integrityOk) {
                throw IOException("SQLite 完整性检查未通过")
            }
        }
    } catch (error: Exception) {
        staging.delete()
        if (error is IOException) throw error
        throw IOException("数据库验证失败：${error.message ?: "未知错误"}", error)
    }

    var backup: File? = null
    if (destination.exists()) {
        backup = File(directory, "zhixingai.before-import.${System.currentTimeMillis()}.sqlite3")
        if (!destination.renameTo(backup)) {
            staging.delete()
            throw IOException("无法备份当前服务端数据库，已取消导入")
        }
    }

    if (!staging.renameTo(destination)) {
        backup?.renameTo(destination)
        staging.delete()
        throw IOException("数据库替换失败，已尝试恢复原数据库")
    }

    return if (backup != null) {
        "导入成功。旧服务端数据库备份为：${backup.name}。原聊天客户端可继续使用原配对令牌。"
    } else {
        "Termux 数据库导入成功。原聊天客户端可继续使用原配对令牌。"
    }
}

private fun copyText(context: Context, label: String, value: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText(label, value))
}
