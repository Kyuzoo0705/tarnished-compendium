package com.kyuzoo.tarnishedcompendium.data

import com.kyuzoo.tarnishedcompendium.domain.HuntRules
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant

data class BackupSettings(
    val navStyle: String? = null,
    val animations: Boolean? = null,
    val haptics: Boolean? = null,
    val hideSlain: Boolean? = null,
    val pageSize: Int? = null
)

data class BackupProgress(
    val killed: Set<String>,
    val deaths: Map<String, Int>,
    val settings: BackupSettings = BackupSettings()
)

/** Portable JSON backup of hunt progress and settings. Validation is strict enough to reject pasted junk. */
object ProgressBackup {
    const val APP_ID = "tarnished-compendium"
    const val VERSION = 1

    fun encode(
        killed: Set<String>,
        deaths: Map<String, Int>,
        navStyle: String? = null,
        animations: Boolean? = null,
        haptics: Boolean? = null,
        hideSlain: Boolean? = null,
        pageSize: Int? = null
    ): String {
        val root = JSONObject()
        root.put("app", APP_ID)
        root.put("version", VERSION)
        root.put("exportedAt", Instant.now().toString())
        root.put("killed", JSONArray(killed.sorted()))
        val deathsObj = JSONObject()
        deaths.toSortedMap().forEach { (id, n) -> if (n > 0) deathsObj.put(id, n) }
        root.put("deaths", deathsObj)
        val settings = JSONObject()
        navStyle?.let { settings.put("navStyle", it) }
        animations?.let { settings.put("animations", it) }
        haptics?.let { settings.put("haptics", it) }
        hideSlain?.let { settings.put("hideSlain", it) }
        pageSize?.let { settings.put("pageSize", it) }
        root.put("settings", settings)
        return root.toString(2)
    }

    fun decode(raw: String, validIds: Set<String>): Result<BackupProgress> = runCatching {
        val text = raw.trim()
        if (text.isEmpty()) throw IllegalArgumentException("Paste a backup to import.")
        val root = try {
            JSONObject(text)
        } catch (_: Exception) {
            throw IllegalArgumentException("That doesn't look like valid JSON.")
        }
        if (root.optString("app") != APP_ID) {
            throw IllegalArgumentException("This is not a Tarnished Compendium backup.")
        }
        val version = root.optInt("version", VERSION)
        if (version > VERSION) {
            throw IllegalArgumentException("This backup was made by a newer version of the app.")
        }
        val hasKilled = root.has("killed")
        val hasDeaths = root.has("deaths")
        if (!hasKilled && !hasDeaths) {
            throw IllegalArgumentException("Backup contains no hunt progress.")
        }
        val killed = mutableSetOf<String>()
        if (hasKilled) {
            val arr = root.optJSONArray("killed")
                ?: throw IllegalArgumentException("Backup is missing a valid killed list.")
            for (i in 0 until arr.length()) {
                val value = arr.opt(i)
                if (value is String && value in validIds) killed += value
            }
        }
        val deaths = mutableMapOf<String, Int>()
        if (hasDeaths) {
            val obj = root.optJSONObject("deaths")
                ?: throw IllegalArgumentException("Backup is missing a valid deaths tally.")
            val keys = obj.keys()
            while (keys.hasNext()) {
                val id = keys.next()
                val value = obj.opt(id)
                if (id in validIds && value is Number) {
                    val count = value.toInt()
                    if (count > 0) deaths[id] = count
                }
            }
        }
        val settingsObj = root.optJSONObject("settings")
        val settings = if (settingsObj == null) {
            BackupSettings()
        } else {
            val pageRaw = settingsObj.opt("pageSize")
            BackupSettings(
                navStyle = settingsObj.optString("navStyle").takeIf { it.isNotBlank() },
                animations = (settingsObj.opt("animations") as? Boolean),
                haptics = (settingsObj.opt("haptics") as? Boolean),
                hideSlain = (settingsObj.opt("hideSlain") as? Boolean),
                pageSize = (pageRaw as? Number)?.toInt()?.takeIf { it in HuntRules.PAGE_SIZE_OPTIONS }
            )
        }
        BackupProgress(killed = killed, deaths = deaths, settings = settings)
    }
}
