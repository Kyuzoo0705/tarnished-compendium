package com.tarnished.compendium.data

import android.content.Context
import com.tarnished.compendium.domain.HuntEvent
import org.json.JSONArray
import org.json.JSONObject

/** Local-only persistence for slain marks, death tallies and the one-time title notice. */
class HuntStore(context: Context) {
    private val prefs = context.getSharedPreferences("tarnished_compendium", Context.MODE_PRIVATE)


    fun loadTransitionPreset(): String = prefs.getString(KEY_TRANSITION_PRESET, "Match") ?: "Match"
    fun saveTransitionPreset(value: String) {
        prefs.edit().putString(KEY_TRANSITION_PRESET, value).apply()
    }

    fun loadTransitionDuration(): Int = prefs.getInt(KEY_TRANSITION_DURATION, 260)
    fun saveTransitionDuration(value: Int) {
        prefs.edit().putInt(KEY_TRANSITION_DURATION, value).apply()
    }

    fun loadTransitionDistance(): Int = prefs.getInt(KEY_TRANSITION_DISTANCE, 28)
    fun saveTransitionDistance(value: Int) {
        prefs.edit().putInt(KEY_TRANSITION_DISTANCE, value).apply()
    }

    fun loadTransitionFade(): Boolean = prefs.getBoolean(KEY_TRANSITION_FADE, true)
    fun saveTransitionFade(value: Boolean) {
        prefs.edit().putBoolean(KEY_TRANSITION_FADE, value).apply()
    }

    fun loadFrameRate(): String = prefs.getString(KEY_FRAME_RATE, "auto") ?: "auto"
    fun saveFrameRate(value: String) {
        prefs.edit().putString(KEY_FRAME_RATE, value).apply()
    }

    fun loadFavourites(): Set<String> =
        prefs.getStringSet(KEY_FAVOURITES, emptySet())?.toSet() ?: emptySet()
    fun saveFavourites(ids: Set<String>) {
        prefs.edit().putStringSet(KEY_FAVOURITES, ids.toSet()).apply()
    }

    fun loadLoadouts(): List<ArmoryLoadout> {
        val raw = prefs.getString(KEY_LOADOUTS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                val id = obj.optString("id", "").takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val name = obj.optString("name", "").takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val items = obj.optJSONArray("items") ?: JSONArray()
                val ids = (0 until items.length()).mapNotNull { j ->
                    items.optString(j, "").takeIf { it.isNotBlank() }
                }.distinct()
                ArmoryLoadout(id, name.take(60), ids.take(120))
            }
        }.getOrDefault(emptyList())
    }

    fun saveLoadouts(loadouts: List<ArmoryLoadout>) {
        val arr = JSONArray()
        loadouts.forEach { loadout ->
            arr.put(JSONObject().apply {
                put("id", loadout.id)
                put("name", loadout.name.take(60))
                put("items", JSONArray(loadout.itemIds.take(120)))
            })
        }
        prefs.edit().putString(KEY_LOADOUTS, arr.toString()).apply()
    }

    fun loadHuntEvents(): List<HuntEvent> {
        val raw = prefs.getString(KEY_HUNT_EVENTS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                val kind = obj.optString("kind", "")
                if (kind !in setOf("kill", "unkill", "death")) return@mapNotNull null
                HuntEvent(
                    at = obj.optLong("at", 0L).takeIf { it > 0L } ?: return@mapNotNull null,
                    kind = kind,
                    bossId = obj.optString("bossId", "").takeIf { it.isNotBlank() },
                    delta = obj.optInt("delta", 1)
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveHuntEvents(events: List<HuntEvent>) {
        val arr = JSONArray()
        events.forEach { event ->
            arr.put(JSONObject().apply {
                put("at", event.at)
                put("kind", event.kind)
                event.bossId?.let { put("bossId", it) }
                put("delta", event.delta)
            })
        }
        prefs.edit().putString(KEY_HUNT_EVENTS, arr.toString()).apply()
    }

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

    fun loadNavStyle(): String = prefs.getString(KEY_NAV_STYLE, "CrownGlass") ?: "CrownGlass"
    fun saveNavStyle(value: String) {
        prefs.edit().putString(KEY_NAV_STYLE, value).apply()
    }

    fun loadAnimations(): Boolean = prefs.getBoolean(KEY_ANIMATIONS, true)
    fun saveAnimations(value: Boolean) {
        prefs.edit().putBoolean(KEY_ANIMATIONS, value).apply()
    }

    fun loadHaptics(): Boolean = prefs.getBoolean(KEY_HAPTICS, true)
    fun saveHaptics(value: Boolean) {
        prefs.edit().putBoolean(KEY_HAPTICS, value).apply()
    }

    fun loadHideSlain(): Boolean = prefs.getBoolean(KEY_HIDE_SLAIN, false)
    fun saveHideSlain(value: Boolean) {
        prefs.edit().putBoolean(KEY_HIDE_SLAIN, value).apply()
    }

    fun loadPageSize(): Int = prefs.getInt(KEY_PAGE_SIZE, 24)
    fun savePageSize(value: Int) {
        prefs.edit().putInt(KEY_PAGE_SIZE, value).apply()
    }

    fun loadFoesView(): String = prefs.getString(KEY_FOES_VIEW, "cards") ?: "cards"
    fun saveFoesView(value: String) {
        prefs.edit().putString(KEY_FOES_VIEW, value).apply()
    }

    fun loadArmView(): String = prefs.getString(KEY_ARM_VIEW, "cards") ?: "cards"
    fun saveArmView(value: String) {
        prefs.edit().putString(KEY_ARM_VIEW, value).apply()
    }

    fun loadWallpaper(): String = prefs.getString(KEY_WALLPAPER, WallpaperOptions.DEFAULT) ?: WallpaperOptions.DEFAULT
    fun saveWallpaper(value: String) {
        prefs.edit().putString(KEY_WALLPAPER, value).apply()
    }

    fun loadStartTab(): String = prefs.getString(KEY_START_TAB, "Foes") ?: "Foes"
    fun saveStartTab(value: String) {
        prefs.edit().putString(KEY_START_TAB, value).apply()
    }

    fun loadKeepAwake(): Boolean = prefs.getBoolean(KEY_KEEP_AWAKE, false)
    fun saveKeepAwake(value: Boolean) {
        prefs.edit().putBoolean(KEY_KEEP_AWAKE, value).apply()
    }

    fun loadDeathAlerts(): Boolean = prefs.getBoolean(KEY_DEATH_ALERTS, true)
    fun saveDeathAlerts(value: Boolean) {
        prefs.edit().putBoolean(KEY_DEATH_ALERTS, value).apply()
    }


    fun loadThemeMode(): String = prefs.getString(KEY_THEME_MODE, "dark") ?: "dark"
    fun saveThemeMode(value: String) {
        prefs.edit().putString(KEY_THEME_MODE, value).apply()
    }

    fun loadUiScale(): Int = prefs.getInt(KEY_UI_SCALE, 100)
    fun saveUiScale(value: Int) {
        prefs.edit().putInt(KEY_UI_SCALE, value).apply()
    }

    fun loadDensity(): String = prefs.getString(KEY_DENSITY, "comfortable") ?: "comfortable"
    fun saveDensity(value: String) {
        prefs.edit().putString(KEY_DENSITY, value).apply()
    }

    fun loadScreenLayout(screen: String): String = prefs.getString("layout_${screen}_v1", "auto") ?: "auto"
    fun saveScreenLayout(screen: String, value: String) {
        prefs.edit().putString("layout_${screen}_v1", value).apply()
    }

    private companion object {
        const val KEY_KILLED = "killed_v1"
        const val KEY_DEATHS = "deaths_v1"
        const val KEY_TITLE = "announced_title_v1"
        const val KEY_NAV_STYLE = "nav_style_v1"
        const val KEY_ANIMATIONS = "animations_v1"
        const val KEY_HAPTICS = "haptics_v1"
        const val KEY_HIDE_SLAIN = "hide_slain_v1"
        const val KEY_PAGE_SIZE = "page_size_v1"
        const val KEY_FOES_VIEW = "foes_view_v1"
        const val KEY_ARM_VIEW = "arm_view_v1"
        const val KEY_WALLPAPER = "wallpaper_v1"
        const val KEY_START_TAB = "start_tab_v1"
        const val KEY_KEEP_AWAKE = "keep_awake_v1"
        const val KEY_DEATH_ALERTS = "death_alerts_v1"
        const val KEY_THEME_MODE = "theme_mode_v1"
        const val KEY_UI_SCALE = "ui_scale_v1"
        const val KEY_DENSITY = "density_v1"
        const val KEY_TRANSITION_PRESET = "transition_preset_v1"
        const val KEY_TRANSITION_DURATION = "transition_duration_v1"
        const val KEY_TRANSITION_DISTANCE = "transition_distance_v1"
        const val KEY_TRANSITION_FADE = "transition_fade_v1"
        const val KEY_FRAME_RATE = "frame_rate_v1"
        const val KEY_FAVOURITES = "favourites_v1"
        const val KEY_LOADOUTS = "loadouts_v1"
        const val KEY_HUNT_EVENTS = "hunt_events_v1"
    }
}
