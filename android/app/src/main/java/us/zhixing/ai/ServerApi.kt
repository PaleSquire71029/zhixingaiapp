package us.zhixing.ai

import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import java.util.concurrent.TimeUnit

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

data class MessageSearchResult(
    val messageId: String,
    val conversationId: String,
    val conversationTitle: String,
    val role: String,
    val snippet: String,
    val createdAt: String,
)

data class TokenUsage(
    val inputTokens: Int,
    val outputTokens: Int,
    val totalTokens: Int,
    val cachedInputTokens: Int = 0,
    val thinkingTokens: Int = 0,
    val searchRequests: Int = 0,
    val fetchRequests: Int = 0,
)

data class AgentActivityStep(
    val kind: String,
    val title: String,
    val detail: String = "",
    val status: String = "completed",
)

data class ChatMessage(
    val id: String,
    val role: String,
    val content: String,
    val createdAt: String,
    val reasoning: String = "",
    val usage: TokenUsage? = null,
)

data class ServerProviderInfo(
    val name: String,
    val model: String,
    val baseUrl: String,
    val apiKeyConfigured: Boolean,
)

data class ServerModel(
    val id: String,
    val name: String,
    val provider: String,
    val selected: Boolean,
    val contextWindowTokens: Long? = null,
)

interface ChatStreamListener {
    fun onUserMessage(message: ChatMessage)
    fun onDelta(content: String)
    fun onReasoning(content: String) {}
    fun onStatus(status: String) {}
    fun onActivity(activity: AgentActivityStep) {}
    fun onCompleted(message: ChatMessage?)
    fun onFailure(error: Throwable)
}

class ApiException(
    val statusCode: Int,
    override val message: String
) : IOException(message)

object ServerApi {
    private val streamClient = OkHttpClient.Builder()
        .connectTimeout(7, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    fun streamChat(
        baseUrl: String,
        token: String,
        conversationId: String,
        content: String,
        listener: ChatStreamListener,
        thinkingEnabled: Boolean = true
    ): Call {
        require(content.isNotBlank()) { "消息内容不能为空" }
        val normalizedUrl = baseUrl.trim().trimEnd('/')
        require(normalizedUrl.startsWith("http://") || normalizedUrl.startsWith("https://")) {
            "服务地址必须以 http:// 或 https:// 开头"
        }
        val payload = JSONObject()
            .put("content", content)
            .put("thinking", thinkingEnabled)
        val request = Request.Builder()
            .url("$normalizedUrl/api/v1/conversations/$conversationId/chat/stream")
            .header("Authorization", "Bearer $token")
            .header("Accept", "text/event-stream")
            .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()
        val call = streamClient.newCall(request)
        call.enqueue(object : Callback {
            override fun onFailure(call: Call, error: IOException) {
                listener.onFailure(error)
            }

            override fun onResponse(call: Call, response: Response) {
                response.use {
                    if (!response.isSuccessful) {
                        val raw = response.body?.string().orEmpty()
                        val detail = runCatching {
                            JSONObject(raw).optString("detail").takeIf(String::isNotBlank)
                        }.getOrNull()
                        listener.onFailure(
                            ApiException(response.code, detail ?: "HTTP ${response.code}")
                        )
                        return
                    }

                    val source = response.body?.source()
                    if (source == null) {
                        listener.onFailure(IOException("服务端未返回流式内容"))
                        return
                    }

                    var completed = false
                    try {
                        while (!source.exhausted()) {
                            val line = source.readUtf8Line() ?: break
                            if (!line.startsWith("data:")) continue
                            val data = line.substringAfter("data:").trim()
                            if (data.isEmpty()) continue
                            if (data == "[DONE]") {
                                completed = true
                                break
                            }

                            val event = JSONObject(data)
                            when (event.optString("type")) {
                                "user_message" -> {
                                    val message = event.optJSONObject("message")
                                    if (message != null) listener.onUserMessage(message.toChatMessage())
                                }
                                "reasoning_delta" -> {
                                    val reasoning = event.optString("content")
                                    if (reasoning.isNotEmpty()) listener.onReasoning(reasoning)
                                }
                                "delta" -> {
                                    val delta = event.optString("content")
                                    if (delta.isNotEmpty()) listener.onDelta(delta)
                                }
                                "completed" -> {
                                    val message = event.optJSONObject("message")
                                        ?.takeUnless { it == JSONObject.NULL }
                                        ?.toChatMessage()
                                    listener.onCompleted(message)
                                    completed = true
                                    return
                                }
                                "error" -> {
                                    listener.onFailure(
                                        IOException(event.optString("detail", "AI 回复失败"))
                                    )
                                    completed = true
                                    return
                                }
                            }
                        }
                        if (!completed) {
                            listener.onFailure(IOException("流式连接意外结束，请刷新历史后重试。"))
                        }
                    } catch (error: Exception) {
                        listener.onFailure(error)
                    }
                }
            }
        })
        return call
    }

    fun streamAgentChat(
        baseUrl: String,
        token: String,
        conversationId: String,
        content: String,
        listener: ChatStreamListener
    ): Call {
        require(content.isNotBlank()) { "消息内容不能为空" }
        val normalizedUrl = baseUrl.trim().trimEnd('/')
        require(normalizedUrl.startsWith("http://") || normalizedUrl.startsWith("https://")) {
            "服务地址必须以 http:// 或 https:// 开头"
        }
        val payload = JSONObject().put("content", content)
        val request = Request.Builder()
            .url("$normalizedUrl/api/v1/conversations/$conversationId/agent/stream")
            .header("Authorization", "Bearer $token")
            .header("Accept", "text/event-stream")
            .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()
        val call = streamClient.newCall(request)
        call.enqueue(object : Callback {
            override fun onFailure(call: Call, error: IOException) {
                listener.onFailure(error)
            }

            override fun onResponse(call: Call, response: Response) {
                response.use {
                    if (!response.isSuccessful) {
                        val raw = response.body?.string().orEmpty()
                        val detail = runCatching {
                            JSONObject(raw).optString("detail").takeIf(String::isNotBlank)
                        }.getOrNull()
                        listener.onFailure(
                            ApiException(response.code, detail ?: "HTTP ${response.code}")
                        )
                        return
                    }

                    val source = response.body?.source()
                    if (source == null) {
                        listener.onFailure(IOException("服务端未返回流式内容"))
                        return
                    }

                    var completed = false
                    try {
                        while (!source.exhausted()) {
                            val line = source.readUtf8Line() ?: break
                            if (!line.startsWith("data:")) continue
                            val data = line.substringAfter("data:").trim()
                            if (data.isEmpty()) continue
                            if (data == "[DONE]") {
                                completed = true
                                break
                            }

                            val event = JSONObject(data)
                            when (event.optString("type")) {
                                "stage" -> {
                                    val message = event.optString("message")
                                    listener.onStatus(message)
                                    listener.onActivity(
                                        AgentActivityStep(
                                            kind = event.optString("kind", "info"),
                                            title = event.optString("title").ifBlank { message },
                                            detail = event.optString("detail"),
                                            status = event.optString("status", "completed"),
                                        )
                                    )
                                }
                                "user_message" -> {
                                    val message = event.optJSONObject("message")
                                    if (message != null) listener.onUserMessage(message.toChatMessage())
                                }
                                "delta" -> {
                                    val delta = event.optString("content")
                                    if (delta.isNotEmpty()) listener.onDelta(delta)
                                }
                                "completed" -> {
                                    val message = event.optJSONObject("message")
                                        ?.takeUnless { it == JSONObject.NULL }
                                        ?.toChatMessage()
                                    listener.onCompleted(message)
                                    completed = true
                                    return
                                }
                                "error" -> {
                                    listener.onFailure(
                                        IOException(event.optString("detail", "AI 回复失败"))
                                    )
                                    completed = true
                                    return
                                }
                            }
                        }
                        if (!completed) {
                            listener.onFailure(IOException("流式连接意外结束，请刷新历史后重试。"))
                        }
                    } catch (error: Exception) {
                        listener.onFailure(error)
                    }
                }
            }
        })
        return call
    }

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

    fun searchMessages(
        baseUrl: String,
        token: String,
        query: String,
        limit: Int = 50,
    ): List<MessageSearchResult> {
        val cleaned = query.trim()
        require(cleaned.length >= 2) { "搜索词至少需要 2 个字符" }
        val encoded = URLEncoder.encode(cleaned, StandardCharsets.UTF_8.name())
        val items = JSONObject(
            request(
                baseUrl,
                "/api/v1/search/messages?q=$encoded&limit=${limit.coerceIn(1, 50)}",
                "GET",
                token,
            )
        ).optJSONArray("items") ?: JSONArray()
        return (0 until items.length()).mapNotNull { index ->
            val item = items.optJSONObject(index) ?: return@mapNotNull null
            val messageId = item.optString("message_id").trim()
            val conversationId = item.optString("conversation_id").trim()
            if (messageId.isBlank() || conversationId.isBlank()) return@mapNotNull null
            MessageSearchResult(
                messageId = messageId,
                conversationId = conversationId,
                conversationTitle = item.optString("conversation_title").ifBlank { "新对话" },
                role = item.optString("role"),
                snippet = item.optString("snippet"),
                createdAt = item.optString("created_at"),
            )
        }
    }

    fun listModels(baseUrl: String, token: String): List<ServerModel> {
        val items = JSONObject(
            request(baseUrl, "/api/v1/models", "GET", token)
        ).optJSONArray("items") ?: JSONArray()
        return (0 until items.length()).mapNotNull { index ->
            val item = items.optJSONObject(index) ?: return@mapNotNull null
            val id = item.optString("id").trim()
            if (id.isBlank()) return@mapNotNull null
            ServerModel(
                id = id,
                name = item.optString("name").ifBlank { id },
                provider = item.optString("provider"),
                selected = item.optBoolean("selected", false),
                contextWindowTokens = item.optLong("context_window_tokens", 0L)
                    .takeIf { it > 0L },
            )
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
        createdAt = optString("created_at"),
        reasoning = optString("reasoning_content"),
        usage = optJSONObject("usage")?.toTokenUsage(),
    )

    private fun JSONObject.toTokenUsage(): TokenUsage? {
        val input = optInt("input_tokens", -1)
        val output = optInt("output_tokens", -1)
        val total = optInt("total_tokens", -1)
        if (input < 0 || output < 0 || total < 0) return null
        return TokenUsage(
            inputTokens = input,
            outputTokens = output,
            totalTokens = total,
            cachedInputTokens = optInt("cached_input_tokens", 0).coerceAtLeast(0),
            thinkingTokens = optInt("thinking_tokens", 0).coerceAtLeast(0),
            searchRequests = optInt("search_requests", 0).coerceAtLeast(0),
            fetchRequests = optInt("fetch_requests", 0).coerceAtLeast(0),
        )
    }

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
