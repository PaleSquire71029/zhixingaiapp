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
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = lightColorScheme(
                    primary = Color(0xFF176D68),
                    secondary = Color(0xFF597D99),
                    background = Color(0xFFF2F6F7),
                    surface = Color.White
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
    var portText by remember { mutableStateOf(ServerPreferences.readPort(context).toString()) }
    var keepAwake by remember { mutableStateOf(ServerPreferences.keepCpuAwake(context)) }
    var feedback by remember { mutableStateOf<String?>(null) }
    var apiKeyDraft by remember { mutableStateOf("") }
    var keyConfigured by remember { mutableStateOf(DeepSeekSecretStore.isConfigured(context)) }
    var confirmClearKey by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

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
                    "导入失败：${error.message ?: "无法读取数据库文件"}"
                }
            }
        }
    }

    val notificationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            portText.toIntOrNull()?.let(startServer)
        } else {
            feedback = "通知权限未开启。请允许通知后启动，这样才能在通知栏看到服务状态和停止入口。"
        }
    }

    fun requestStart() {
        val port = portText.toIntOrNull()
        if (port == null || port !in 1024..65535) {
            feedback = "端口必须是 1024 至 65535 之间的整数。"
            return
        }
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            startServer(port)
        }
    }

    Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFFF2F6F7)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(
                    "知行 AI 服务端",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF142A35)
                )
                Text(
                    "本机 AI 服务控制台",
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color(0xFF647781)
                )
            }

            StatusCard(state.phase, state.message)

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(22.dp)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("服务配置", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(
                        value = portText,
                        onValueChange = { portText = it.filter(Char::isDigit).take(5) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("本地端口") },
                        supportingText = { Text("默认 8765，仅监听 127.0.0.1，不开放公网。") },
                        singleLine = true,
                        enabled = state.phase == ServerPhase.STOPPED || state.phase == ServerPhase.ERROR
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { requestStart() },
                            enabled = state.phase == ServerPhase.STOPPED ||
                                state.phase == ServerPhase.ERROR,
                            modifier = Modifier.weight(1f)
                        ) { Text(if (state.phase == ServerPhase.STARTING) "正在启动" else "启动服务") }
                        OutlinedButton(
                            onClick = { ServerForegroundService.stop(context) },
                            enabled = state.phase == ServerPhase.RUNNING ||
                                state.phase == ServerPhase.STARTING,
                            modifier = Modifier.weight(1f)
                        ) { Text("停止服务") }
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(22.dp)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("DeepSeek 模型配置", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                    Text(
                        if (keyConfigured) "API Key 已加密保存" else "尚未配置 API Key",
                        color = if (keyConfigured) Color(0xFF19856B) else Color(0xFFB7791F),
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        "默认模型：deepseek-flash。Key 使用 Android Keystore + AES-GCM 加密，仅在服务启动时交给本机 Python 进程内存使用，不会发送给聊天客户端。",
                        color = Color(0xFF647781),
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = apiKeyDraft,
                        onValueChange = { apiKeyDraft = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(if (keyConfigured) "输入新 Key 以替换" else "DeepSeek API Key") },
                        placeholder = { Text("粘贴 API Key") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        enabled = state.phase == ServerPhase.STOPPED || state.phase == ServerPhase.ERROR
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                runCatching {
                                    DeepSeekSecretStore.save(context, apiKeyDraft)
                                }.onSuccess {
                                    keyConfigured = true
                                    apiKeyDraft = ""
                                    feedback = "API Key 已加密保存。启动服务后生效。"
                                }.onFailure { error ->
                                    feedback = "保存失败：${error.message ?: "无法保存密钥"}"
                                }
                            },
                            enabled = apiKeyDraft.isNotBlank() &&
                                (state.phase == ServerPhase.STOPPED || state.phase == ServerPhase.ERROR),
                            modifier = Modifier.weight(1f)
                        ) { Text("安全保存") }
                        OutlinedButton(
                            onClick = { confirmClearKey = true },
                            enabled = keyConfigured &&
                                (state.phase == ServerPhase.STOPPED || state.phase == ServerPhase.ERROR),
                            modifier = Modifier.weight(1f)
                        ) { Text("清除密钥") }
                    }
                    Text(
                        if (state.phase == ServerPhase.RUNNING) {
                            "服务正在运行。请先停止服务，再修改或清除 Key；保存后重新启动服务即可生效。"
                        } else {
                            "修改 / 清除 Key 前请确保服务已停止。Key 不写入 SQLite、Git 或服务端日志。"
                        },
                        color = Color(0xFF71838B),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(22.dp)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("数据迁移", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                    Text(
                        "可以把 Termux 里的旧 SQLite 数据库导入这里，保留原会话、设备配对关系和聊天记录。导入前必须先停止 Termux 服务。",
                        color = Color(0xFF647781),
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedButton(
                        onClick = {
                            databasePicker.launch(arrayOf("*/*"))
                        },
                        enabled = state.phase == ServerPhase.STOPPED ||
                            state.phase == ServerPhase.ERROR,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("选择 Termux 数据库并导入") }
                    Text(
                        "在 Termux 中运行 termux-setup-storage，授权后执行：cp ~/.zhixingai-server/zhixingai.sqlite3 ~/storage/shared/Download/zhixingai.sqlite3。再从这里选择 Downloads 中的文件。导入成功后，原聊天客户端通常无需重新配对。",
                        color = Color(0xFF71838B),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(22.dp)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("连接信息", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                    Text(
                        state.baseUrl,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color(0xFF176D68),
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { copyText(context, "服务地址", state.baseUrl); feedback = "服务地址已复制。" },
                            modifier = Modifier.weight(1f)
                        ) { Text("复制服务地址") }
                        OutlinedButton(
                            onClick = {
                                val code = state.pairingCode
                                if (!code.isNullOrBlank()) {
                                    copyText(context, "配对码", code)
                                    feedback = "配对码已复制。"
                                }
                            },
                            enabled = state.phase == ServerPhase.RUNNING &&
                                !state.pairingCode.isNullOrBlank(),
                            modifier = Modifier.weight(1f)
                        ) { Text("复制配对码") }
                    }
                    if (state.phase == ServerPhase.RUNNING && !state.pairingCode.isNullOrBlank()) {
                        Surface(
                            color = Color(0xFFEAF5F2),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("一次性设备配对码", color = Color(0xFF41645F))
                                Text(
                                    state.pairingCode.orEmpty(),
                                    style = MaterialTheme.typography.headlineLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF176D68)
                                )
                                Text(
                                    "有效期 5 分钟，只能使用一次。新配对码会在服务重新启动时生成。",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF647781)
                                )
                            }
                        }
                    } else {
                        Text(
                            "服务成功启动后，这里会显示一次性配对码。",
                            color = Color(0xFF71838B)
                        )
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(22.dp)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("后台运行", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("锁屏时保持 CPU 唤醒", fontWeight = FontWeight.Medium)
                            Text(
                                "仅在锁屏后仍需持续响应时开启；会增加耗电。默认关闭。",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF71838B)
                            )
                        }
                        Switch(
                            checked = keepAwake,
                            onCheckedChange = {
                                keepAwake = it
                                ServerPreferences.setKeepCpuAwake(context, it)
                                if (state.phase == ServerPhase.RUNNING || state.phase == ServerPhase.STARTING) {
                                    ServerForegroundService.refreshWakeLock(context)
                                }
                            }
                        )
                    }
                    Text(
                        "启动后可以切换到其他应用。Android 前台服务通知会持续显示运行状态，并提供停止按钮。系统强制停止、重启或厂商电池管控仍可能中断服务。",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF647781)
                    )
                    OutlinedButton(
                        onClick = {
                            context.startActivity(
                                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                                    .setData(Uri.parse("package:${context.packageName}"))
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("打开应用设置（通知 / 电池）") }
                }
            }

            if (!feedback.isNullOrBlank()) {
                Text(feedback.orEmpty(), color = Color(0xFF176D68))
            }
            Spacer(Modifier.height(8.dp))
        }
    }

    if (confirmClearKey) {
        AlertDialog(
            onDismissRequest = { confirmClearKey = false },
            title = { Text("清除 DeepSeek API Key？") },
            text = { Text("清除后，普通 AI 聊天将无法生成回复，直到重新配置 Key。") },
            confirmButton = {
                androidx.compose.material3.TextButton(
                    onClick = {
                        DeepSeekSecretStore.clear(context)
                        keyConfigured = false
                        apiKeyDraft = ""
                        confirmClearKey = false
                        feedback = "API Key 已从本机密钥存储中清除。"
                    }
                ) { Text("清除") }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { confirmClearKey = false }) {
                    Text("取消")
                }
            }
        )
    }

    LaunchedEffect(state.phase, state.message) {
        if (state.phase == ServerPhase.ERROR) feedback = state.message
    }
}

@Composable
private fun StatusCard(phase: ServerPhase, message: String) {
    val (label, tint) = when (phase) {
        ServerPhase.STOPPED -> "已停止" to Color(0xFF71838B)
        ServerPhase.STARTING -> "启动中" to Color(0xFFB7791F)
        ServerPhase.RUNNING -> "运行中" to Color(0xFF19856B)
        ServerPhase.STOPPING -> "停止中" to Color(0xFFB7791F)
        ServerPhase.ERROR -> "启动失败" to Color(0xFFB44848)
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(22.dp)
    ) {
        Row(
            modifier = Modifier.padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .background(tint.copy(alpha = 0.14f), CircleShape)
                    .padding(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .background(tint, CircleShape)
                        .padding(5.dp)
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(label, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(message, color = Color(0xFF647781), style = MaterialTheme.typography.bodyMedium)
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
