package org.verseplanner.app

import android.content.Context

class RecentLanguageStore(context: Context) {
    private val preferences = context.getSharedPreferences("verse-planner", Context.MODE_PRIVATE)

    fun load(): List<String> = preferences.getString(KEY_RECENT_LANGUAGES, "")
        .orEmpty()
        .split('\n')
        .filter(String::isNotBlank)
        .take(MAX_RECENT_LANGUAGES)

    fun record(websiteCode: String): List<String> {
        val updated = (listOf(websiteCode) + load().filterNot { it == websiteCode })
            .take(MAX_RECENT_LANGUAGES)
        preferences.edit()
            .putString(KEY_RECENT_LANGUAGES, updated.joinToString("\n"))
            .apply()
        return updated
    }

    private companion object {
        const val KEY_RECENT_LANGUAGES = "recent_languages"
        const val MAX_RECENT_LANGUAGES = 5
    }
}
