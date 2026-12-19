package us.zhixing.ai

import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.InetSocketAddress

class ServerApiTest {
    @Test
    fun listConversationsAddsBearerHeaderAndParsesResponse() {
        var authorization: String? = null
        withServer({ exchange ->
            authorization = exchange.requestHeaders.getFirst("Authorization")
            assertEquals("GET", exchange.requestMethod)
            assertEquals("/api/v1/conversations", exchange.requestURI.path)
            respond(
                exchange,
                200,
                """{"items":[{"id":"conversation-1","title":"测试会话","created_at":"c","updated_at":"u"}]}"""
            )
        }) { baseUrl ->
            val result = ServerApi.listConversations(baseUrl, "device-secret")
            assertEquals("Bearer device-secret", authorization)
            assertEquals(1, result.size)
            assertEquals("conversation-1", result.first().id)
            assertEquals("测试会话", result.first().title)
        }
    }

    @Test
    fun sendMessagePostsOnlyContentAndParsesCreatedMessage() {
        var authorization: String? = null
        var receivedBody = ""
        withServer({ exchange ->
            authorization = exchange.requestHeaders.getFirst("Authorization")
            receivedBody = exchange.requestBody.bufferedReader(Charsets.UTF_8).use { it.readText() }
            respond(
                exchange,
                201,
                """{"id":"message-1","role":"user","content":"你好","created_at":"now"}"""
            )
        }) { baseUrl ->
            val result = ServerApi.sendUserMessage(
                baseUrl,
                "device-secret",
                "conversation-1",
                "你好"
            )
            val payload = org.json.JSONObject(receivedBody)
            assertEquals("Bearer device-secret", authorization)
            assertEquals(1, payload.length())
            assertEquals("你好", payload.getString("content"))
            assertEquals("message-1", result.id)
            assertEquals("user", result.role)
        }
    }

    @Test
    fun unauthorizedResponseIsReturnedAsTypedApiException() {
        withServer({ exchange ->
            respond(exchange, 401, """{"detail":"设备令牌无效"}""")
        }) { baseUrl ->
            val error = assertThrows(ApiException::class.java) {
                ServerApi.listConversations(baseUrl, "invalid")
            }
            assertEquals(401, error.statusCode)
            assertTrue(error.message.contains("设备令牌无效"))
        }
    }

    @Test
    fun deleteConversationAcceptsNoContentResponse() {
        var authorization: String? = null
        withServer({ exchange ->
            authorization = exchange.requestHeaders.getFirst("Authorization")
            assertEquals("DELETE", exchange.requestMethod)
            respond(exchange, 204, "")
        }) { baseUrl ->
            ServerApi.deleteConversation(baseUrl, "device-secret", "conversation-1")
            assertEquals("Bearer device-secret", authorization)
        }
    }

    private fun withServer(
        handler: (HttpExchange) -> Unit,
        block: (String) -> Unit
    ) {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/") { exchange -> handler(exchange) }
        server.start()
        try {
            block("http://127.0.0.1:${server.address.port}")
        } finally {
            server.stop(0)
        }
    }

    private fun respond(exchange: HttpExchange, status: Int, body: String) {
        val bytes = body.toByteArray(Charsets.UTF_8)
        exchange.responseHeaders.add("Content-Type", "application/json; charset=utf-8")
        if (status == 204) {
            exchange.sendResponseHeaders(status, -1)
        } else {
            exchange.sendResponseHeaders(status, bytes.size.toLong())
            exchange.responseBody.use { it.write(bytes) }
        }
        exchange.close()
    }
}
