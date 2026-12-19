package us.zhixing.ai

import android.content.Context

object ConnectionStore {
    private const val PREFS = "zhixing_ai_connection"
    private const val BASE_URL_KEY = "server_base_url"
    const val DEFAULT_BASE_URL = "http://127.0.0.1:8765"

    fun readBaseUrl(context: Context): String {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(BASE_URL_KEY, DEFAULT_BASE_URL)
            ?.takeIf { it.isNotBlank() }
            ?: DEFAULT_BASE_URL
    }

    fun saveBaseUrl(context: Context, baseUrl: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(BASE_URL_KEY, baseUrl.trim().trimEnd('/'))
            .apply()
    }
}
