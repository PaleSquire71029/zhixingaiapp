package us.zhixing.ai.server

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ServerPhase {
    STOPPED,
    STARTING,
    RUNNING,
    STOPPING,
    ERROR
}

data class ServerUiState(
    val phase: ServerPhase = ServerPhase.STOPPED,
    val host: String = "127.0.0.1",
    val port: Int = 8765,
    val pairingCode: String? = null,
    val message: String = "服务尚未启动"
) {
    val baseUrl: String get() = "http://$host:$port"
}

object ServerRuntime {
    private val mutableState = MutableStateFlow(ServerUiState())
    val state = mutableState.asStateFlow()

    fun update(value: ServerUiState) {
        mutableState.value = value
    }
}

object ServerPreferences {
    private const val PREFS = "zhixing_server_settings"
    private const val PORT_KEY = "server_port"
    private const val WAKE_LOCK_KEY = "keep_cpu_awake"

    fun readPort(context: Context): Int =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getInt(PORT_KEY, 8765)
            .coerceIn(1024, 65535)

    fun savePort(context: Context, port: Int) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putInt(PORT_KEY, port)
            .apply()
    }

    fun keepCpuAwake(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(WAKE_LOCK_KEY, false)

    fun setKeepCpuAwake(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(WAKE_LOCK_KEY, enabled)
            .apply()
    }
}
