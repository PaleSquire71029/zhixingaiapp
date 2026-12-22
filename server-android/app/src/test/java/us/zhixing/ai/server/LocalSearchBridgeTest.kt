package us.zhixing.ai.server

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalSearchBridgeTest {
    @Test
    fun runtimeStartsAndStopsWithTheOwningService() {
        LocalSearchBridge.stop()

        val started = JSONObject(LocalSearchBridge.start())
        assertTrue(started.getBoolean("available"))
        assertEquals("in_process_android_service", started.getString("execution"))
        assertEquals(5, started.getJSONArray("engines").length())

        LocalSearchBridge.stop()

        val stopped = JSONObject(LocalSearchBridge.healthJson())
        assertFalse(stopped.getBoolean("available"))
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
