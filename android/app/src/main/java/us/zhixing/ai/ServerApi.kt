package us.zhixing.ai

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class PairingResult(
    val deviceId: String,
    val accessToken: String
)

object ServerApi {
    fun checkHealth(baseUrl: String): String {
        val body = request("${baseUrl.trimEnd('/')}/healthz", "GET")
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
        val body = request(
            "${baseUrl.trimEnd('/')}/api/v1/mobile/pair",
            "POST",
            payload.toString()
        )
        val json = JSONObject(body)
        val token = json.optString("access_token")
        if (token.isBlank()) error("服务端没有返回设备令牌")
        return PairingResult(
            deviceId = json.optString("device_id"),
            accessToken = token
        )
    }

    private fun request(url: String, method: String, body: String? = null): String {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 7000
            readTimeout = 12000
            setRequestProperty("Accept", "application/json")
            if (body != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
            }
        }

        try {
            if (body != null) {
                connection.outputStream.use { output ->
                    output.write(body.toByteArray(Charsets.UTF_8))
                }
            }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val response = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                val message = runCatching {
                    JSONObject(response).optString("detail").takeIf { it.isNotBlank() }
                }.getOrNull() ?: "HTTP $code"
                error(message)
            }
            return response
        } finally {
            connection.disconnect()
        }
    }
}
