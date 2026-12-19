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
import java.net.Socket
import java.nio.charset.StandardCharsets
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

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
}
