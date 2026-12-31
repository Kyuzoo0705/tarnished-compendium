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
    val pageSize: Int? = null,
    val foesView: String? = null,
    val armView: String? = null,
    val wallpaper: String? = null,
    val startTab: String? = null,
    val keepAwake: Boolean? = null,
    val deathAlerts: Boolean? = null,
    val themeMode: String? = null,
    val uiScale: Int? = null,
    val density: String? = null,
    val layoutFoes: String? = null,
    val layoutAtlas: String? = null,
    val layoutArmory: String? = null,
    val layoutHunt: String? = null
)

data class BackupProgress(
    val killed: Set<String>,
    val deaths: Map<String, Int>,
    val settings: BackupSettings = BackupSettings()
)

/** Portable JSON backup of hunt progress and settings. Validation is strict enough to reject junk files. */
object ProgressBackup {
    const val APP_ID = "tarnished-compendium"
    const val VERSION = 2

    val FOES_VIEWS: List<String> = listOf("cards", "list", "gallery")
    val ARM_VIEWS: List<String> = listOf("cards", "list", "grid")
    val START_TABS: List<String> = listOf("Foes", "Atlas", "Armory", "Hunt")
    val THEME_MODES: List<String> = listOf("dark", "light", "adaptive")
    val UI_SCALES: List<Int> = listOf(85, 100, 115, 130)
    val DENSITIES: List<String> = listOf("comfortable", "compact")
    val SCREEN_LAYOUTS: List<String> = listOf("auto", "tablet", "small")

    fun encode(
        killed: Set<String>,
        deaths: Map<String, Int>,
        navStyle: String? = null,
        animations: Boolean? = null,
        haptics: Boolean? = null,
        hideSlain: Boolean? = null,
        pageSize: Int? = null,
        foesView: String? = null,
        armView: String? = null,
        wallpaper: String? = null,
        startTab: String? = null,
        keepAwake: Boolean? = null,
        deathAlerts: Boolean? = null,
        themeMode: String? = null,
        uiScale: Int? = null,
        density: String? = null,
        layoutFoes: String? = null,
        layoutAtlas: String? = null,
        layoutArmory: String? = null,
        layoutHunt: String? = null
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
        foesView?.let { settings.put("foesView", it) }
        armView?.let { settings.put("armView", it) }
        wallpaper?.let { settings.put("wallpaper", it) }
        startTab?.let { settings.put("startTab", it) }
        keepAwake?.let { settings.put("keepAwake", it) }
        deathAlerts?.let { settings.put("deathAlerts", it) }
        themeMode?.let { settings.put("themeMode", it) }
        uiScale?.let { settings.put("uiScale", it) }
        density?.let { settings.put("density", it) }
        layoutFoes?.let { settings.put("layoutFoes", it) }
        layoutAtlas?.let { settings.put("layoutAtlas", it) }
        layoutArmory?.let { settings.put("layoutArmory", it) }
        layoutHunt?.let { settings.put("layoutHunt", it) }
        root.put("settings", settings)
        return root.toString(2)
    }

    fun decode(raw: String, validIds: Set<String>): Result<BackupProgress> = runCatching {
        val text = raw.trim()
        if (text.isEmpty()) throw IllegalArgumentException("That backup file is empty.")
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
                if ((id in validIds || id == HuntRules.OTHER_DEATH_ID) && value is Number) {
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
                pageSize = (pageRaw as? Number)?.toInt()?.takeIf { it in HuntRules.PAGE_SIZE_OPTIONS },
                foesView = settingsObj.optString("foesView").takeIf { it in FOES_VIEWS },
                armView = settingsObj.optString("armView").takeIf { it in ARM_VIEWS },
                wallpaper = settingsObj.optString("wallpaper").takeIf { it in WallpaperOptions.BACKUP_IDS },
                startTab = settingsObj.optString("startTab").takeIf { rawTab ->
                    START_TABS.any { it.equals(rawTab, ignoreCase = true) }
                }?.let { rawTab -> START_TABS.first { it.equals(rawTab, ignoreCase = true) } },
                keepAwake = (settingsObj.opt("keepAwake") as? Boolean),
                deathAlerts = (settingsObj.opt("deathAlerts") as? Boolean),
                themeMode = settingsObj.optString("themeMode").takeIf { it in THEME_MODES },
                uiScale = (settingsObj.opt("uiScale") as? Number)?.toInt()?.takeIf { it in UI_SCALES },
                density = settingsObj.optString("density").takeIf { it in DENSITIES },
                layoutFoes = settingsObj.optString("layoutFoes").takeIf { it in SCREEN_LAYOUTS },
                layoutAtlas = settingsObj.optString("layoutAtlas").takeIf { it in SCREEN_LAYOUTS },
                layoutArmory = settingsObj.optString("layoutArmory").takeIf { it in SCREEN_LAYOUTS },
                layoutHunt = settingsObj.optString("layoutHunt").takeIf { it in SCREEN_LAYOUTS }
            )
        }
        BackupProgress(killed = killed, deaths = deaths, settings = settings)
    }
}
