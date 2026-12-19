package us.zhixing.ai

import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

data class PairingResult(
    val deviceId: String,
    val accessToken: String
)

data class Conversation(
    val id: String,
    val title: String,
    val createdAt: String,
    val updatedAt: String
)

data class ChatMessage(
    val id: String,
    val role: String,
    val content: String,
    val createdAt: String
)

class ApiException(
    val statusCode: Int,
    override val message: String
) : IOException(message)

object ServerApi {
    fun checkHealth(baseUrl: String): String {
        val body = request(baseUrl, "/healthz", "GET")
        val json = JSONObject(body)
        if (json.optString("status") != "ok") {
            error("服务端返回了无法识别的状态")
        }
        return json.optString("service", "服务已连接")
    }

    fun pair(baseUrl: String, code: String, deviceName: String): PairingResult {
        val payload = JSONObject()
            .put("code", code)
            .put("device_name", deviceName)
        val json = JSONObject(
            request(
                baseUrl,
                "/api/v1/mobile/pair",
                "POST",
                body = payload.toString()
            )
        )
        val token = json.optString("access_token")
        if (token.isBlank()) error("服务端没有返回设备令牌")
        return PairingResult(
            deviceId = json.optString("device_id"),
            accessToken = token
        )
    }

    fun listConversations(baseUrl: String, token: String): List<Conversation> {
        val items = JSONObject(
            request(baseUrl, "/api/v1/conversations", "GET", token)
        ).optJSONArray("items") ?: JSONArray()
        return (0 until items.length()).map { index ->
            items.getJSONObject(index).toConversation()
        }
    }

    fun createConversation(
        baseUrl: String,
        token: String,
        title: String = "新对话"
    ): Conversation {
        val payload = JSONObject().put("title", title.trim().ifBlank { "新对话" })
        return JSONObject(
            request(
                baseUrl,
                "/api/v1/conversations",
                "POST",
                token,
                payload.toString()
            )
        ).toConversation()
    }

    fun getMessages(
        baseUrl: String,
        token: String,
        conversationId: String
    ): List<ChatMessage> {
        val items = JSONObject(
            request(
                baseUrl,
                "/api/v1/conversations/$conversationId/messages",
                "GET",
                token
            )
        ).optJSONArray("items") ?: JSONArray()
        return (0 until items.length()).map { index ->
            items.getJSONObject(index).toChatMessage()
        }
    }

    fun sendUserMessage(
        baseUrl: String,
        token: String,
        conversationId: String,
        content: String
    ): ChatMessage {
        require(content.isNotBlank()) { "消息内容不能为空" }
        val payload = JSONObject().put("content", content)
        return JSONObject(
            request(
                baseUrl,
                "/api/v1/conversations/$conversationId/messages",
                "POST",
                token,
                payload.toString()
            )
        ).toChatMessage()
    }

    fun deleteConversation(
        baseUrl: String,
        token: String,
        conversationId: String
    ) {
        request(
            baseUrl,
            "/api/v1/conversations/$conversationId",
            "DELETE",
            token
        )
    }

    private fun JSONObject.toConversation() = Conversation(
        id = getString("id"),
        title = optString("title", "新对话"),
        createdAt = optString("created_at"),
        updatedAt = optString("updated_at")
    )

    private fun JSONObject.toChatMessage() = ChatMessage(
        id = getString("id"),
        role = optString("role", "user"),
        content = getString("content"),
        createdAt = optString("created_at")
    )

    private fun request(
        baseUrl: String,
        path: String,
        method: String,
        token: String? = null,
        body: String? = null
    ): String {
        val normalizedUrl = baseUrl.trim().trimEnd('/')
        require(normalizedUrl.startsWith("http://") || normalizedUrl.startsWith("https://")) {
            "服务地址必须以 http:// 或 https:// 开头"
        }

        val connection = (URL("$normalizedUrl$path").openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 7000
            readTimeout = 12000
            setRequestProperty("Accept", "application/json")
            if (!token.isNullOrBlank()) {
                setRequestProperty("Authorization", "Bearer $token")
            }
            if (body != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
            }
        }

        try {
            if (body != null) {
                val bytes = body.toByteArray(Charsets.UTF_8)
                connection.setFixedLengthStreamingMode(bytes.size)
                connection.outputStream.use { output -> output.write(bytes) }
            }

            val code = connection.responseCode
            if (code == HttpURLConnection.HTTP_NO_CONTENT) return ""
            val stream = if (code in 200..299) {
                connection.inputStream
            } else {
                connection.errorStream
            }
            val response = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                val detail = runCatching {
                    JSONObject(response).optString("detail").takeIf { it.isNotBlank() }
                }.getOrNull()
                throw ApiException(code, detail ?: "HTTP $code")
            }
            return response
        } finally {
            connection.disconnect()
        }
    }
}
