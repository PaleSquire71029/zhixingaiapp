package us.zhixing.ai

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.net.InetAddress
import java.net.ServerSocket
import java.net.URLDecoder
import java.net.Socket
import java.nio.charset.StandardCharsets
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference

class ServerApiTest {
    @Test
    fun listConversationsAddsBearerHeaderAndParsesResponse() {
        var result: List<Conversation> = emptyList()
        val request = withServer(
            handler = {
                MockResponse(
                    200,
                    """{"items":[{"id":"conversation-1","title":"测试会话","created_at":"c","updated_at":"u"}]}"""
                )
            }
        ) { baseUrl ->
            result = ServerApi.listConversations(baseUrl, "device-secret")
        }

        assertEquals("GET", request.method)
        assertEquals("/api/v1/conversations", request.path)
        assertEquals("Bearer device-secret", request.headers["authorization"])
        assertEquals(1, result.size)
        assertEquals("conversation-1", result.first().id)
        assertEquals("测试会话", result.first().title)
    }

    @Test
    fun listModelsUsesBearerAndParsesServerConfiguredModel() {
        var result: List<ServerModel> = emptyList()
        val request = withServer(
            handler = {
                MockResponse(
                    200,
                    """{"items":[{"id":"deepseek-flash","name":"DeepSeek Flash","provider":"DeepSeek","selected":true,"context_window_tokens":1000000}],"selection_supported":false}"""
                )
            }
        ) { baseUrl ->
            result = ServerApi.listModels(baseUrl, "device-secret")
        }

        assertEquals("GET", request.method)
        assertEquals("/api/v1/models", request.path)
        assertEquals("Bearer device-secret", request.headers["authorization"])
        assertEquals(1, result.size)
        assertEquals("deepseek-flash", result.single().id)
        assertEquals("DeepSeek Flash", result.single().name)
        assertEquals("DeepSeek", result.single().provider)
        assertEquals(true, result.single().selected)
        assertEquals(1_000_000L, result.single().contextWindowTokens)
    }

    @Test
    fun sendMessagePostsOnlyContentAndParsesCreatedMessage() {
        var result: ChatMessage? = null
        val request = withServer(
            handler = {
                MockResponse(
                    201,
                    """{"id":"message-1","role":"user","content":"你好","created_at":"now"}"""
                )
            }
        ) { baseUrl ->
            result = ServerApi.sendUserMessage(
                baseUrl,
                "device-secret",
                "conversation-1",
                "你好"
            )
        }

        val payload = JSONObject(request.body)
        assertEquals("POST", request.method)
        assertEquals("Bearer device-secret", request.headers["authorization"])
        assertEquals(1, payload.length())
        assertEquals("你好", payload.getString("content"))
        assertEquals("message-1", result?.id)
        assertEquals("user", result?.role)
    }

    @Test
    fun searchMessagesEncodesQueryAddsBearerAndParsesHits() {
        var result: List<MessageSearchResult> = emptyList()
        val request = withServer(
            handler = {
                MockResponse(
                    200,
                    """{"query":"统计 面板","items":[{"message_id":"message-7","conversation_id":"conversation-2","conversation_title":"设置讨论","role":"assistant","snippet":"统计面板可以关闭","created_at":"2026-12-20T08:00:00+00:00"}]}"""
                )
            }
        ) { baseUrl ->
            result = ServerApi.searchMessages(baseUrl, "device-secret", "统计 面板")
        }

        assertEquals("GET", request.method)
        assertTrue(request.path.startsWith("/api/v1/search/messages?q="))
        val encodedQuery = request.path.substringAfter("q=").substringBefore("&")
        assertEquals("统计 面板", URLDecoder.decode(encodedQuery, StandardCharsets.UTF_8.name()))
        assertEquals("50", request.path.substringAfter("limit="))
        assertEquals("Bearer device-secret", request.headers["authorization"])
        assertEquals(1, result.size)
        assertEquals("message-7", result.single().messageId)
        assertEquals("conversation-2", result.single().conversationId)
        assertEquals("设置讨论", result.single().conversationTitle)
        assertEquals("统计面板可以关闭", result.single().snippet)
    }

    @Test
    fun unauthorizedResponseIsReturnedAsTypedApiException() {
        var capturedError: ApiException? = null
        withServer(
            handler = { MockResponse(401, """{"detail":"设备令牌无效"}""") }
        ) { baseUrl ->
            capturedError = assertThrows(ApiException::class.java) {
                ServerApi.listConversations(baseUrl, "invalid")
            }
        }
        val error = requireNotNull(capturedError)
        assertEquals(401, error.statusCode)
        assertTrue(error.message.contains("设备令牌无效"))
    }

    @Test
    fun deleteConversationAcceptsNoContentResponse() {
        val request = withServer(
            handler = { MockResponse(204, "") }
        ) { baseUrl ->
            ServerApi.deleteConversation(baseUrl, "device-secret", "conversation-1")
        }
        assertEquals("DELETE", request.method)
        assertEquals("Bearer device-secret", request.headers["authorization"])
        assertEquals("/api/v1/conversations/conversation-1", request.path)
    }

    private data class MockRequest(
        val method: String,
        val path: String,
        val headers: Map<String, String>,
        val body: String
    )

    private data class MockResponse(val status: Int, val body: String)

    private fun withServer(
        handler: (MockRequest) -> MockResponse,
        block: (String) -> Unit
    ): MockRequest {
        val server = ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"))
        val executor = Executors.newSingleThreadExecutor()
        val future = executor.submit<MockRequest> {
            server.accept().use { socket ->
                socket.soTimeout = 5000
                val request = readRequest(socket)
                val response = handler(request)
                writeResponse(socket, response)
                request
            }
        }

        try {
            block("http://127.0.0.1:${server.localPort}")
            return future.get(7, TimeUnit.SECONDS)
        } finally {
            server.close()
            executor.shutdownNow()
        }
    }

    private fun readRequest(socket: Socket): MockRequest {
        val input = socket.getInputStream()
        val requestLine = readLine(input)
        val requestParts = requestLine.split(" ")
        require(requestParts.size >= 2) { "Invalid HTTP request line" }

        val headers = mutableMapOf<String, String>()
        while (true) {
            val line = readLine(input)
            if (line.isEmpty()) break
            val separator = line.indexOf(':')
            if (separator > 0) {
                headers[line.substring(0, separator).trim().lowercase()] =
                    line.substring(separator + 1).trim()
            }
        }

        val contentLength = headers["content-length"]?.toIntOrNull() ?: 0
        val bodyBytes = ByteArray(contentLength)
        var offset = 0
        while (offset < contentLength) {
            val count = input.read(bodyBytes, offset, contentLength - offset)
            if (count < 0) error("Unexpected end of HTTP request body")
            offset += count
        }

        return MockRequest(
            method = requestParts[0],
            path = requestParts[1],
            headers = headers,
            body = String(bodyBytes, StandardCharsets.UTF_8)
        )
    }

    private fun readLine(input: InputStream): String {
        val bytes = ByteArrayOutputStream()
        while (true) {
            val value = input.read()
            if (value < 0) break
            if (value == 13) {
                val next = input.read()
                if (next == 10) break
                bytes.write(value)
                if (next >= 0) bytes.write(next)
            } else {
                bytes.write(value)
            }
        }
        return String(bytes.toByteArray(), StandardCharsets.ISO_8859_1)
    }

    private fun writeResponse(socket: Socket, response: MockResponse) {
        val body = response.body.toByteArray(StandardCharsets.UTF_8)
        val reason = when (response.status) {
            200 -> "OK"
            201 -> "Created"
            204 -> "No Content"
            401 -> "Unauthorized"
            else -> "Response"
        }
        val headers = buildString {
            append("HTTP/1.1 ${response.status} $reason\r\n")
            append("Content-Type: application/json; charset=utf-8\r\n")
            append("Content-Length: ${body.size}\r\n")
            append("Connection: close\r\n\r\n")
        }
        socket.getOutputStream().apply {
            write(headers.toByteArray(StandardCharsets.ISO_8859_1))
            write(body)
            flush()
        }
    }

    @Test
    fun streamChatParsesSseAndPostsOnlyUserContentWithBearerToken() {
        val receivedUser = AtomicReference<ChatMessage?>()
        val receivedAssistant = AtomicReference<ChatMessage?>()
        val receivedDelta = StringBuilder()
        val receivedReasoning = StringBuilder()
        val failure = AtomicReference<Throwable?>()
        val completed = CountDownLatch(1)

        val userMessage = JSONObject()
            .put("id", "user-1")
            .put("role", "user")
            .put("content", "你好")
            .put("created_at", "now")
        val assistantMessage = JSONObject()
            .put("id", "assistant-1")
            .put("role", "assistant")
            .put("content", "你好！")
            .put("reasoning_content", "先分析一下。")
            .put("usage", JSONObject()
                .put("input_tokens", 10)
                .put("output_tokens", 4)
                .put("total_tokens", 14)
                .put("cached_input_tokens", 2)
                .put("thinking_tokens", 1))
            .put("created_at", "later")
        val sse = buildString {
            append("data: ")
            append(JSONObject().put("type", "user_message").put("message", userMessage))
            append("\n\n")
            append("data: ")
            append(JSONObject().put("type", "reasoning_delta").put("content", "先分析一下。"))
            append("\n\n")
            append("data: ")
            append(JSONObject().put("type", "delta").put("content", "你好"))
            append("\n\n")
            append("data: ")
            append(JSONObject().put("type", "delta").put("content", "！"))
            append("\n\n")
            append("data: ")
            append(JSONObject().put("type", "completed").put("message", assistantMessage))
            append("\n\n")
        }

        val request = withServer(
            handler = { MockResponse(200, sse) }
        ) { baseUrl ->
            ServerApi.streamChat(
                baseUrl,
                "device-secret",
                "conversation-1",
                "你好",
                object : ChatStreamListener {
                    override fun onUserMessage(message: ChatMessage) {
                        receivedUser.set(message)
                    }

                    override fun onDelta(content: String) {
                        receivedDelta.append(content)
                    }

                    override fun onReasoning(content: String) {
                        receivedReasoning.append(content)
                    }

                    override fun onCompleted(message: ChatMessage?) {
                        receivedAssistant.set(message)
                        completed.countDown()
                    }

                    override fun onFailure(error: Throwable) {
                        failure.set(error)
                        completed.countDown()
                    }
                }
            )
            assertTrue("SSE callback timed out", completed.await(5, TimeUnit.SECONDS))
        }

        assertEquals("POST", request.method)
        assertEquals("/api/v1/conversations/conversation-1/chat/stream", request.path)
        assertEquals("Bearer device-secret", request.headers["authorization"])
        val payload = JSONObject(request.body)
        assertEquals(2, payload.length())
        assertEquals("你好", payload.getString("content"))
        assertEquals(true, payload.getBoolean("thinking"))
        assertEquals("你好", receivedUser.get()?.content)
        assertEquals("你好！", receivedDelta.toString())
        assertEquals("你好！", receivedAssistant.get()?.content)
        assertEquals("先分析一下。", receivedReasoning.toString())
        assertEquals("先分析一下。", receivedAssistant.get()?.reasoning)
        assertEquals(14, receivedAssistant.get()?.usage?.totalTokens)
        assertEquals(2, receivedAssistant.get()?.usage?.cachedInputTokens)
        assertEquals(null, failure.get())
    }

    @Test
    fun streamChatCanDisableThinking() {
        val failure = AtomicReference<Throwable?>()
        val completed = CountDownLatch(1)
        val request = withServer(
            handler = {
                MockResponse(
                    200,
                    "data: " + JSONObject()
                        .put("type", "completed")
                        .put("message", JSONObject.NULL)
                        .toString() + "\n\n"
                )
            }
        ) { baseUrl ->
            ServerApi.streamChat(
                baseUrl,
                "device-secret",
                "conversation-1",
                "简短回答",
                object : ChatStreamListener {
                    override fun onUserMessage(message: ChatMessage) {}
                    override fun onDelta(content: String) {}
                    override fun onCompleted(message: ChatMessage?) { completed.countDown() }
                    override fun onFailure(error: Throwable) {
                        failure.set(error)
                        completed.countDown()
                    }
                },
                thinkingEnabled = false,
            )
            assertTrue("SSE callback timed out", completed.await(5, TimeUnit.SECONDS))
        }
        assertEquals(false, JSONObject(request.body).getBoolean("thinking"))
        assertEquals(null, failure.get())
    }

    @Test
    fun streamAgentChatParsesProgressAndUsesAgentEndpoint() {
        val receivedUser = AtomicReference<ChatMessage?>()
        val receivedAssistant = AtomicReference<ChatMessage?>()
        val receivedStatus = AtomicReference<String?>()
        val receivedDelta = StringBuilder()
        val failure = AtomicReference<Throwable?>()
        val completed = CountDownLatch(1)

        val userMessage = JSONObject()
            .put("id", "agent-user-1")
            .put("role", "user")
            .put("content", "查资料")
            .put("created_at", "now")
        val assistantMessage = JSONObject()
            .put("id", "agent-assistant-1")
            .put("role", "assistant")
            .put("content", "检索完成")
            .put("created_at", "later")
        val sse = buildString {
            append("data: ")
            append(JSONObject().put("type", "user_message").put("message", userMessage))
            append("\n\n")
            append("data: ")
            append(JSONObject().put("type", "stage").put("message", "正在联网搜索"))
            append("\n\n")
            append("data: ")
            append(JSONObject().put("type", "delta").put("content", "检索"))
            append("\n\n")
            append("data: ")
            append(JSONObject().put("type", "delta").put("content", "完成"))
            append("\n\n")
            append("data: ")
            append(JSONObject().put("type", "completed").put("message", assistantMessage))
            append("\n\n")
        }

        val request = withServer(
            handler = { MockResponse(200, sse) }
        ) { baseUrl ->
            ServerApi.streamAgentChat(
                baseUrl,
                "device-secret",
                "conversation-2",
                "查资料",
                object : ChatStreamListener {
                    override fun onUserMessage(message: ChatMessage) {
                        receivedUser.set(message)
                    }

                    override fun onDelta(content: String) {
                        receivedDelta.append(content)
                    }

                    override fun onStatus(status: String) {
                        receivedStatus.set(status)
                    }

                    override fun onCompleted(message: ChatMessage?) {
                        receivedAssistant.set(message)
                        completed.countDown()
                    }

                    override fun onFailure(error: Throwable) {
                        failure.set(error)
                        completed.countDown()
                    }
                }
            )
            assertTrue("Agent SSE callback timed out", completed.await(5, TimeUnit.SECONDS))
        }

        assertEquals("POST", request.method)
        assertEquals("/api/v1/conversations/conversation-2/agent/stream", request.path)
        assertEquals("Bearer device-secret", request.headers["authorization"])
        assertEquals(1, JSONObject(request.body).length())
        assertEquals("查资料", JSONObject(request.body).getString("content"))
        assertEquals("查资料", receivedUser.get()?.content)
        assertEquals("正在联网搜索", receivedStatus.get())
        assertEquals("检索完成", receivedDelta.toString())
        assertEquals("检索完成", receivedAssistant.get()?.content)
        assertEquals(null, failure.get())
    }

}
