package us.zhixing.ai

import android.content.Context

/**
 * Small client-only presentation preferences.
 *
 * These values affect only this device's UI; conversation data and provider settings
 * remain owned by the server.
 */
internal object ChatUiPreferences {
    private const val PREFS = "zhixing_ai_chat_ui"
    private const val SHOW_USAGE_CONTEXT_PANEL = "show_usage_context_panel"

    fun readShowUsageContextPanel(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(SHOW_USAGE_CONTEXT_PANEL, false)

    fun saveShowUsageContextPanel(context: Context, visible: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(SHOW_USAGE_CONTEXT_PANEL, visible)
            .apply()
    }
}
