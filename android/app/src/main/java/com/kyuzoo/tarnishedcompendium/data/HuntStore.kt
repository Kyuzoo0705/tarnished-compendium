package com.kyuzoo.tarnishedcompendium.data

import android.content.Context
import org.json.JSONObject

/** Local-only persistence for slain marks, death tallies and the one-time title notice. */
class HuntStore(context: Context) {
    private val prefs = context.getSharedPreferences("tarnished_compendium", Context.MODE_PRIVATE)

    fun loadKilled(): Set<String> {
        val values = prefs.getStringSet(KEY_KILLED, emptySet()) ?: emptySet()
        return values.toSet()
    }

    fun saveKilled(ids: Set<String>) {
        prefs.edit().putStringSet(KEY_KILLED, ids.toSet()).apply()
    }

    fun loadDeaths(): Map<String, Int> {
        val raw = prefs.getString(KEY_DEATHS, null) ?: return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            val out = mutableMapOf<String, Int>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val n = obj.optInt(key, 0)
                if (n > 0) out[key] = n
            }
            out
        }.getOrDefault(emptyMap())
    }

    fun saveDeaths(deaths: Map<String, Int>) {
        val obj = JSONObject()
        deaths.forEach { (id, n) -> if (n > 0) obj.put(id, n) }
        prefs.edit().putString(KEY_DEATHS, obj.toString()).apply()
    }

    fun loadAnnouncedTitle(): Int? =
        if (prefs.contains(KEY_TITLE)) prefs.getInt(KEY_TITLE, 0) else null

    fun saveAnnouncedTitle(index: Int) {
        prefs.edit().putInt(KEY_TITLE, index).apply()
    }

    private companion object {
        const val KEY_KILLED = "killed_v1"
        const val KEY_DEATHS = "deaths_v1"
        const val KEY_TITLE = "announced_title_v1"
    }
}
