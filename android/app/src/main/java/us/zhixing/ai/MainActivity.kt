package us.zhixing.ai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
                PairingScreen()
            }
        }
    }
}

@Composable
private fun PairingScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var serverUrl by remember { mutableStateOf("http://127.0.0.1:8765") }
    var deviceName by remember { mutableStateOf("知行 AI Android") }
    var pairingCode by remember { mutableStateOf("") }
    var status by remember {
        mutableStateOf(
            if (TokenStore.read(context) != null) "本机已保存配对令牌" else "尚未连接服务端"
        )
    }
    var working by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF08172C),
                        Color(0xFF102A4A),
                        Color(0xFF080F20)
                    )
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

            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = Color(0xCC10233D),
                shape = RoundedCornerShape(28.dp)
            ) {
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
                        onValueChange = { pairingCode = it.filter(Char::isDigit).take(12) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("一次性配对码") },
                        singleLine = true
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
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
                                    }.getOrElse { "连接失败：${it.message ?: "未知错误"}" }
                                    working = false
                                }
                            }
                        ) {
                            Text("测试连接")
                        }
                        Button(
                            enabled = !working &&
                                serverUrl.isNotBlank() &&
                                pairingCode.length >= 4 &&
                                deviceName.isNotBlank(),
                            onClick = {
                                working = true
                                status = "正在配对……"
                                scope.launch {
                                    val result = runCatching {
                                        withContext(Dispatchers.IO) {
                                            ServerApi.pair(
                                                serverUrl,
                                                pairingCode,
                                                deviceName
                                            )
                                        }
                                    }
                                    result.onSuccess {
                                        TokenStore.save(context, it.accessToken)
                                        pairingCode = ""
                                        status = "配对成功。设备令牌已加密保存在本机。"
                                    }.onFailure {
                                        status = "配对失败：${it.message ?: "未知错误"}"
                                    }
                                    working = false
                                }
                            }
                        ) {
                            Text("配对设备")
                        }
                    }

                    if (working) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator()
                            Spacer(Modifier.width(12.dp))
                            Text("正在处理请求……")
                        }
                    }
                    Text(
                        text = status,
                        color = Color(0xFFB9D6EC),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            Text(
                text = "当前为开发测试版本。默认连接本机 Termux 服务端；普通聊天、Agent 和语音功能将在基础连接验收后逐步接入。",
                color = Color(0xFF91A8C4),
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}
