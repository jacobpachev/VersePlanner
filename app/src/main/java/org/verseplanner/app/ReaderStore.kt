package org.verseplanner.app

import android.content.Context

class ReaderStore(context: Context) {
    private val preferences = context.getSharedPreferences("verse-planner", Context.MODE_PRIVATE)

    fun load(): List<String> = preferences.getString(KEY_READERS, "")
        .orEmpty()
        .split('\n')
        .map(String::trim)
        .filter(String::isNotEmpty)

    fun save(readersWeakestToStrongest: List<String>) {
        preferences.edit()
            .putString(KEY_READERS, readersWeakestToStrongest.joinToString("\n"))
            .apply()
    }

    companion object {
        private const val KEY_READERS = "common_readers"
    }
}

