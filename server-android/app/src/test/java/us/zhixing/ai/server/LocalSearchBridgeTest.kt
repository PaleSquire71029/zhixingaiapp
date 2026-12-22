package us.zhixing.ai.server

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalSearchBridgeTest {
    @Test
    fun runtimeStartsAndStopsWithTheOwningService() {
        LocalSearchBridge.stop()

        val started = Json.parseToJsonElement(LocalSearchBridge.start()).jsonObject
        assertTrue(started.getValue("available").jsonPrimitive.boolean)
        assertEquals("in_process_android_service", started.getValue("execution").jsonPrimitive.content)
        assertEquals(5, started.getValue("engines").jsonArray.size)

        LocalSearchBridge.stop()

        val stopped = Json.parseToJsonElement(LocalSearchBridge.healthJson()).jsonObject
        assertFalse(stopped.getValue("available").jsonPrimitive.boolean)
    }

    @Test
    fun searchRejectsBlankQueriesBeforeNetworkAccess() {
        LocalSearchBridge.stop()
        try {
            LocalSearchBridge.searchJson("   ")
            throw AssertionError("Expected blank query to be rejected")
        } catch (expected: IllegalArgumentException) {
            assertTrue(expected.message.orEmpty().contains("关键词"))
        }
    }
}
