package us.zhixing.ai.server

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.os.PowerManager
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import com.chaquo.python.Python
import com.chaquo.python.android.AndroidPlatform
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import android.app.Service
import java.util.concurrent.Executors

class ServerForegroundService : Service() {
    private val worker = Executors.newSingleThreadExecutor()
    private var wakeLock: PowerManager.WakeLock? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                ServerRuntime.update(
                    ServerRuntime.state.value.copy(
                        phase = ServerPhase.STOPPING,
                        message = "正在停止服务……"
                    )
                )
                worker.execute { stopServer() }
                return START_NOT_STICKY
            }

            ACTION_UPDATE_WAKE_LOCK -> {
                worker.execute { applyWakeLockPreference() }
                return START_STICKY
            }

            else -> startServer(intent?.getIntExtra(EXTRA_PORT, ServerPreferences.readPort(this))
                ?: ServerPreferences.readPort(this))
        }
        return START_STICKY
    }

    private fun startServer(port: Int) {
        val current = ServerRuntime.state.value.phase
        if (current == ServerPhase.RUNNING || current == ServerPhase.STARTING) return

        val initial = ServerUiState(
            phase = ServerPhase.STARTING,
            port = port,
            message = "正在启动 Python 服务端……"
        )
        ServerRuntime.update(initial)

        // Promote immediately, before loading Python or opening the listening socket.
        val notification = buildNotification("正在启动本地服务器", port)
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }
        ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, type)
        applyWakeLockPreference()

        worker.execute {
            runCatching {
                // SearchMob engine core is owned by this same foreground service and process.
                LocalSearchBridge.start()
                if (!Python.isStarted()) {
                    Python.start(AndroidPlatform(this))
                }
                val python = Python.getInstance().getModule("server_host")
                python.callAttr(
                    "start",
                    HOST,
                    port,
                    filesDir.resolve("zhixing-ai-server").absolutePath,
                    DeepSeekSecretStore.read(this).orEmpty(),
                    DEFAULT_DEEPSEEK_MODEL
                ).toString()
            }.onSuccess { pairingCode ->
                ServerRuntime.update(
                    ServerUiState(
                        phase = ServerPhase.RUNNING,
                        port = port,
                        pairingCode = pairingCode,
                        message = "服务器正在运行，可切换到后台。"
                    )
                )
                runCatching { updateNotification("服务器运行中", port) }
            }.onFailure { error ->
                LocalSearchBridge.stop()
                releaseWakeLock()
                ServerRuntime.update(
                    ServerUiState(
                        phase = ServerPhase.ERROR,
                        port = port,
                        message = error.message?.take(180)
                            ?: "服务器启动失败，请检查端口或安装包。"
                    )
                )
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
    }

    private fun stopServer() {
        runCatching {
            if (Python.isStarted()) {
                Python.getInstance().getModule("server_host").callAttr("stop")
            }
        }.onFailure { error ->
            ServerRuntime.update(
                ServerRuntime.state.value.copy(
                    phase = ServerPhase.ERROR,
                    message = "停止服务时发生错误：${error.message ?: "未知错误"}"
                )
            )
        }

        LocalSearchBridge.stop()
        releaseWakeLock()
        if (ServerRuntime.state.value.phase != ServerPhase.ERROR) {
            ServerRuntime.update(
                ServerUiState(
                    phase = ServerPhase.STOPPED,
                    port = ServerPreferences.readPort(this),
                    message = "服务已停止"
                )
            )
        }
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun applyWakeLockPreference() {
        if (ServerPreferences.keepCpuAwake(this)) {
            if (wakeLock?.isHeld != true) {
                val manager = getSystemService(POWER_SERVICE) as PowerManager
                wakeLock = manager.newWakeLock(
                    PowerManager.PARTIAL_WAKE_LOCK,
                    "ZhixingAIServer::CpuAwake"
                ).apply {
                    setReferenceCounted(false)
                    acquire()
                }
            }
        } else {
            releaseWakeLock()
        }
    }

    private fun releaseWakeLock() {
        runCatching {
            if (wakeLock?.isHeld == true) wakeLock?.release()
        }
        wakeLock = null
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "知行 AI 服务状态",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "显示本机 AI 服务端的运行状态"
                setShowBadge(false)
            }
            (getSystemService(NOTIFICATION_SERVICE) as NotificationManager)
                .createNotificationChannel(channel)
        }
    }

    private fun buildNotification(title: String, port: Int): Notification {
        val openIntent = Intent(this, MainActivity::class.java)
        val openPendingIntent = PendingIntent.getActivity(
            this,
            OPEN_REQUEST,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = Intent(this, ServerForegroundService::class.java)
            .setAction(ACTION_STOP)
        val stopPendingIntent = PendingIntent.getService(
            this,
            STOP_REQUEST,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_server_notification)
            .setContentTitle(title)
            .setContentText("http://$HOST:$port")
            .setContentIntent(openPendingIntent)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "停止服务", stopPendingIntent)
            .build()
    }

    private fun updateNotification(title: String, port: Int) {
        val manager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(NOTIFICATION_ID, buildNotification(title, port))
    }

    override fun onDestroy() {
        LocalSearchBridge.stop()
        releaseWakeLock()
        worker.shutdown()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_START = "us.zhixing.ai.server.action.START"
        const val ACTION_STOP = "us.zhixing.ai.server.action.STOP"
        const val ACTION_UPDATE_WAKE_LOCK = "us.zhixing.ai.server.action.UPDATE_WAKE_LOCK"
        const val EXTRA_PORT = "server_port"

        private const val HOST = "127.0.0.1"
        private const val DEFAULT_DEEPSEEK_MODEL = "deepseek-flash"
        private const val CHANNEL_ID = "zhixing_ai_server"
        private const val NOTIFICATION_ID = 8765
        private const val OPEN_REQUEST = 1
        private const val STOP_REQUEST = 2

        fun start(context: android.content.Context, port: Int) {
            val intent = Intent(context, ServerForegroundService::class.java)
                .setAction(ACTION_START)
                .putExtra(EXTRA_PORT, port)
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: android.content.Context) {
            context.startService(
                Intent(context, ServerForegroundService::class.java).setAction(ACTION_STOP)
            )
        }

        fun refreshWakeLock(context: android.content.Context) {
            context.startService(
                Intent(context, ServerForegroundService::class.java)
                    .setAction(ACTION_UPDATE_WAKE_LOCK)
            )
        }
    }
}
