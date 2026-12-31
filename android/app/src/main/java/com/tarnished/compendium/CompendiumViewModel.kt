package com.tarnished.compendium

import android.app.Application
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.tarnished.compendium.data.BackupProgress
import com.tarnished.compendium.data.CompendiumData
import com.tarnished.compendium.data.CompendiumRepository
import com.tarnished.compendium.data.HuntStore
import com.tarnished.compendium.data.ProgressBackup
import com.tarnished.compendium.data.WallpaperOptions
import com.tarnished.compendium.data.customWallpaperFile
import com.tarnished.compendium.domain.HuntRules
import com.tarnished.compendium.domain.formatNumber
import kotlinx.coroutines.launch

enum class AppTab(val label: String) {
    Foes("Foes"),
    Atlas("Atlas"),
    Armory("Armory"),
    Hunt("Hunt")
}

enum class NavStyle(val label: String, val blurb: String) {
    Pill("Glass pill", "Floating translucent bar"),
    Dock("Docked bar", "Full-width bottom footer"),
    Rail("Side rail", "Vertical tabs along the edge"),
    Crown("Rune crown", "Raised gold medallion over a low bar"),
    Arc("Gilded arc", "Swept gold arc under the active tab"),
    CrownGlass("Crown glass", "Floating glass pill with a raised rune crown")
}

enum class ThemeMode(val label: String) {
    Dark("Dark"),
    Light("Light"),
    Adaptive("Adaptive")
}

data class UiState(
    val loading: Boolean = true,
    val error: String? = null,
    val data: CompendiumData? = null,
    val tab: AppTab = AppTab.Foes,
    val killed: Set<String> = emptySet(),
    val deaths: Map<String, Int> = emptyMap(),
    val announcedTitle: Int? = null,
    val toastQueue: List<String> = emptyList(),
    val foesQuery: String = "",
    val foesRank: String = "all",
    val foesStatus: String = "all",
    val foesArea: Int = 0,
    val foesDiff: Int = 0,
    val foesOrder: String = "progression",
    val foesPage: Int = 1,
    val foesPageSize: Int = HuntRules.DEFAULT_PAGE_SIZE,
    val armKind: String = "weapons",
    val armorView: String = "sets",
    val armQuery: String = "",
    val armCat: String = "all",
    val armDlc: String = "all",
    val armPage: Int = 1,
    val armPageSize: Int = HuntRules.DEFAULT_PAGE_SIZE,
    val selectedBossId: String? = null,
    val overlayBossId: String? = null,
    val selectedItemId: String? = null,
    val overlayItemId: String? = null,
    val atlasTab: Int = 1,
    val atlasWholeMap: Boolean = false,
    val atlasMaster: String = "M00",
    val atlasPinId: String? = null,
    val navStyle: NavStyle = NavStyle.Pill,
    val animations: Boolean = true,
    val haptics: Boolean = true,
    val hideSlain: Boolean = false,
    val foesView: String = "cards",
    val armView: String = "cards",
    val wallpaper: String = WallpaperOptions.DEFAULT,
    val customWallpaperRevision: Int = 0,
    val startTab: AppTab = AppTab.Foes,
    val keepAwake: Boolean = false,
    val deathAlerts: Boolean = true,
    val deathSerial: Int = 0,
    val deathBossId: String? = null,
    val showSettings: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.Dark,
    val uiScale: Int = 100,
    val density: String = "comfortable",
    val layoutFoes: String = "auto",
    val layoutAtlas: String = "auto",
    val layoutArmory: String = "auto",
    val layoutHunt: String = "auto"
)

class CompendiumViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application
    private val repository = CompendiumRepository(application)
    private val store = HuntStore(application)
    private val _ui = mutableStateOf(UiState())
    val ui: State<UiState> = _ui

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _ui.value = _ui.value.copy(loading = true, error = null)
            runCatching { repository.load() }
                .onSuccess { data ->
                    val killed = store.loadKilled().filter { data.bossById.containsKey(it) }.toSet()
                    val deaths = store.loadDeaths().filterKeys { data.bossById.containsKey(it) || it == HuntRules.OTHER_DEATH_ID }
                    val storedTitle = store.loadAnnouncedTitle()
                        ?: HuntRules.titleIndex(killed.size, data.bosses.size).also {
                            store.saveAnnouncedTitle(it)
                        }
                    val pageSize = store.loadPageSize()
                        .takeIf { it in HuntRules.PAGE_SIZE_OPTIONS } ?: HuntRules.DEFAULT_PAGE_SIZE
                    val navStyle = NavStyle.entries.firstOrNull {
                        it.name.equals(store.loadNavStyle(), ignoreCase = true)
                    } ?: NavStyle.Pill
                    val startTab = AppTab.entries.firstOrNull {
                        it.name.equals(store.loadStartTab(), ignoreCase = true)
                    } ?: AppTab.Foes
                    val storedWallpaper = store.loadWallpaper()
                    val wallpaper = when {
                        storedWallpaper in WallpaperOptions.BACKUP_IDS -> storedWallpaper
                        storedWallpaper == WallpaperOptions.CUSTOM &&
                            customWallpaperFile(app).exists() -> WallpaperOptions.CUSTOM
                        else -> WallpaperOptions.DEFAULT
                    }
                    val foesView = store.loadFoesView().takeIf { it in ProgressBackup.FOES_VIEWS } ?: "cards"
                    val armView = store.loadArmView().takeIf { it in ProgressBackup.ARM_VIEWS } ?: "cards"
                    val themeMode = ThemeMode.entries.firstOrNull {
                        it.name.equals(store.loadThemeMode(), ignoreCase = true)
                    } ?: ThemeMode.Dark
                    val uiScale = store.loadUiScale().takeIf { it in ProgressBackup.UI_SCALES } ?: 100
                    val density = store.loadDensity().takeIf { it in ProgressBackup.DENSITIES } ?: "comfortable"
                    fun layout(screen: String) = store.loadScreenLayout(screen)
                        .takeIf { it in ProgressBackup.SCREEN_LAYOUTS } ?: "auto"
                    val initialLoad = _ui.value.data == null
                    _ui.value = _ui.value.copy(
                        loading = false,
                        error = null,
                        data = data,
                        tab = if (initialLoad) startTab else _ui.value.tab,
                        killed = killed,
                        deaths = deaths,
                        announcedTitle = storedTitle,
                        selectedBossId = _ui.value.selectedBossId ?: data.bosses.firstOrNull()?.id,
                        foesPageSize = pageSize,
                        armPageSize = pageSize,
                        navStyle = navStyle,
                        animations = store.loadAnimations(),
                        haptics = store.loadHaptics(),
                        hideSlain = store.loadHideSlain(),
                        foesView = foesView,
                        armView = armView,
                        wallpaper = wallpaper,
                        startTab = startTab,
                        keepAwake = store.loadKeepAwake(),
                        deathAlerts = store.loadDeathAlerts(),
                        themeMode = themeMode,
                        uiScale = uiScale,
                        density = density,
                        layoutFoes = layout("foes"),
                        layoutAtlas = layout("atlas"),
                        layoutArmory = layout("armory"),
                        layoutHunt = layout("hunt")
                    )
                }
                .onFailure { e ->
                    _ui.value = _ui.value.copy(
                        loading = false,
                        error = e.message ?: "Could not load the compendium data."
                    )
                }
        }
    }

    private fun update(block: (UiState) -> UiState) {
        _ui.value = block(_ui.value)
    }

    fun setTab(tab: AppTab) = update {
        it.copy(tab = tab, overlayBossId = null, overlayItemId = null)
    }

    // ---- Foes ----
    fun setFoesQuery(value: String) = update { it.copy(foesQuery = value, foesPage = 1) }
    fun setFoesRank(value: String) = update { it.copy(foesRank = value, foesPage = 1) }
    fun setFoesStatus(value: String) = update { it.copy(foesStatus = value, foesPage = 1) }
    fun setFoesArea(value: Int) = update { it.copy(foesArea = value, foesPage = 1) }
    fun setFoesDiff(value: Int) = update { it.copy(foesDiff = value, foesPage = 1) }
    fun setFoesOrder(value: String) = update { it.copy(foesOrder = value, foesPage = 1) }
    fun setFoesPage(page: Int) = update { it.copy(foesPage = page.coerceAtLeast(1)) }
    fun setFoesPageSize(size: Int) = update { it.copy(foesPageSize = size, foesPage = 1) }
    fun setFoesView(view: String) {
        if (view !in ProgressBackup.FOES_VIEWS) return
        store.saveFoesView(view)
        update { it.copy(foesView = view, foesPage = 1) }
    }
    fun clearFoeFilters() = update {
        it.copy(
            foesQuery = "",
            foesRank = "all",
            foesStatus = "all",
            foesArea = 0,
            foesDiff = 0,
            foesOrder = "progression",
            foesPage = 1
        )
    }

    fun viewSlainFoes() = update {
        it.copy(
            tab = AppTab.Foes,
            foesQuery = "",
            foesRank = "all",
            foesStatus = "slain",
            foesArea = 0,
            foesDiff = 0,
            foesOrder = "progression",
            foesPage = 1,
            overlayBossId = null,
            overlayItemId = null
        )
    }

    // ---- Armory ----
    fun setArmKind(kind: String) = update {
        it.copy(armKind = kind, armCat = "all", armPage = 1, selectedItemId = null)
    }
    fun setArmorView(view: String) = update { it.copy(armorView = view, armPage = 1) }
    fun setArmQuery(value: String) = update { it.copy(armQuery = value, armPage = 1) }
    fun setArmCat(value: String) = update { it.copy(armCat = value, armPage = 1) }
    fun setArmDlc(value: String) = update { it.copy(armDlc = value, armPage = 1) }
    fun setArmPage(page: Int) = update { it.copy(armPage = page.coerceAtLeast(1)) }
    fun setArmPageSize(size: Int) = update { it.copy(armPageSize = size, armPage = 1) }
    fun clearArmFilters() = update { it.copy(armQuery = "", armCat = "all", armDlc = "all", armPage = 1) }
    fun setArmView(view: String) {
        if (view !in ProgressBackup.ARM_VIEWS) return
        store.saveArmView(view)
        update { it.copy(armView = view, armPage = 1) }
    }

    // ---- Hunt state mutations ----
    fun toggleKilled(id: String) {
        val st = _ui.value
        val data = st.data ?: return
        val boss = data.bossById[id] ?: return
        val wasKilled = id in st.killed
        val newKilled = if (wasKilled) st.killed - id else st.killed + id
        store.saveKilled(newKilled)
        val announcement = HuntRules.announceTitle(st.announcedTitle, newKilled.size, data.bosses.size)
        if (announcement.storedIndex != st.announcedTitle) {
            store.saveAnnouncedTitle(announcement.storedIndex)
        }
        val messages = mutableListOf<String>()
        if (!wasKilled) {
            val runes = boss.runes
            messages += if (runes != null && runes > 0) {
                "${boss.name} slain · +${formatNumber(runes)} runes"
            } else {
                "${boss.name} slain"
            }
        }
        announcement.unlockedIndex?.let { idx ->
            messages += "Title unlocked — ${HuntRules.TITLES[idx].name}"
        }
        _ui.value = st.copy(
            killed = newKilled,
            announcedTitle = announcement.storedIndex,
            toastQueue = st.toastQueue + messages
        )
    }

    fun bumpDeaths(id: String, delta: Int) {
        val st = _ui.value
        val data = st.data ?: return
        if (id != HuntRules.OTHER_DEATH_ID && !data.bossById.containsKey(id)) return
        val next = ((st.deaths[id] ?: 0) + delta).coerceAtLeast(0)
        val deaths = st.deaths.toMutableMap()
        if (next == 0) deaths.remove(id) else deaths[id] = next
        val immutable = deaths.toMap()
        store.saveDeaths(immutable)
        _ui.value = if (delta > 0) {
            st.copy(deaths = immutable, deathSerial = st.deathSerial + 1, deathBossId = id)
        } else {
            st.copy(deaths = immutable)
        }
    }

    fun resetProgress() {
        val st = _ui.value
        store.saveKilled(emptySet())
        store.saveDeaths(emptyMap())
        // The announced-title flag is a high-water mark, matching the web tracker: resetting
        // progress never lowers it, so titles must be earned and announced again only if raised.
        _ui.value = st.copy(
            killed = emptySet(),
            deaths = emptyMap(),
            foesPage = 1,
            toastQueue = st.toastQueue + "Hunt progress reset"
        )
    }

    // ---- Selection overlays ----
    fun selectBoss(id: String?) = update { it.copy(selectedBossId = id) }
    fun openBossOverlay(id: String) = update { it.copy(overlayBossId = id) }
    fun closeBossOverlay() = update { it.copy(overlayBossId = null) }
    fun selectItem(id: String?) = update { it.copy(selectedItemId = id) }
    fun openItemOverlay(id: String) = update { it.copy(overlayItemId = id) }
    fun closeItemOverlay() = update { it.copy(overlayItemId = null) }

    fun showOnMap(id: String) {
        val st = _ui.value
        val boss = st.data?.bossById?.get(id) ?: return
        update {
            it.copy(
                tab = AppTab.Atlas,
                atlasTab = boss.tab,
                atlasWholeMap = false,
                atlasMaster = boss.master,
                atlasPinId = id,
                overlayBossId = null,
                selectedBossId = id
            )
        }
    }

    fun openAtlasTab(tabId: Int) = update { st ->
        val master = st.data?.tabById?.get(tabId)?.master ?: st.atlasMaster
        st.copy(
            tab = AppTab.Atlas,
            atlasTab = tabId,
            atlasWholeMap = false,
            atlasMaster = master,
            atlasPinId = null,
            overlayBossId = null
        )
    }

    fun setAtlasTab(tabId: Int) = update { st ->
        val pin = st.atlasPinId?.takeIf { id -> st.data?.bossById?.get(id)?.tab == tabId }
        val master = st.data?.tabById?.get(tabId)?.master ?: st.atlasMaster
        st.copy(atlasTab = tabId, atlasWholeMap = false, atlasMaster = master, atlasPinId = pin)
    }

    fun setAtlasWholeMap(enabled: Boolean) = update { st ->
        val master = if (enabled) {
            st.data?.tabById?.get(st.atlasTab)?.master ?: st.atlasMaster
        } else {
            st.atlasMaster
        }
        st.copy(atlasWholeMap = enabled, atlasMaster = master, atlasPinId = null)
    }

    fun setAtlasMaster(master: String) = update {
        it.copy(atlasMaster = master, atlasPinId = null)
    }

    fun setAtlasPin(id: String?) = update { st ->
        st.copy(atlasPinId = if (id != null && st.atlasPinId == id) null else id)
    }

    fun focusAtlasBoss(id: String) = update { it.copy(atlasPinId = id, selectedBossId = id) }

    // ---- Settings ----
    fun openSettings() = update { it.copy(showSettings = true) }
    fun closeSettings() = update { it.copy(showSettings = false) }

    fun setNavStyle(style: NavStyle) {
        store.saveNavStyle(style.name)
        update { it.copy(navStyle = style) }
    }

    fun setAnimations(enabled: Boolean) {
        store.saveAnimations(enabled)
        update { it.copy(animations = enabled) }
    }

    fun setHaptics(enabled: Boolean) {
        store.saveHaptics(enabled)
        update { it.copy(haptics = enabled) }
    }

    fun setHideSlain(enabled: Boolean) {
        store.saveHideSlain(enabled)
        update { it.copy(hideSlain = enabled, foesPage = 1) }
    }

    fun setDefaultPageSize(size: Int) {
        if (size !in HuntRules.PAGE_SIZE_OPTIONS) return
        store.savePageSize(size)
        update { it.copy(foesPageSize = size, armPageSize = size, foesPage = 1, armPage = 1) }
    }

    fun setWallpaper(id: String) {
        if (id !in WallpaperOptions.STORED_IDS) return
        if (id == WallpaperOptions.CUSTOM && !customWallpaperFile(getApplication()).exists()) return
        store.saveWallpaper(id)
        update { it.copy(wallpaper = id) }
    }

    fun refreshCustomWallpaper() {
        store.saveWallpaper(WallpaperOptions.CUSTOM)
        update {
            it.copy(
                wallpaper = WallpaperOptions.CUSTOM,
                customWallpaperRevision = it.customWallpaperRevision + 1
            )
        }
    }

    fun removeCustomWallpaper() {
        runCatching { customWallpaperFile(getApplication()).delete() }
        val current = _ui.value.wallpaper
        val next = if (current == WallpaperOptions.CUSTOM) WallpaperOptions.DEFAULT else current
        if (next != current) store.saveWallpaper(next)
        update {
            it.copy(
                wallpaper = next,
                customWallpaperRevision = it.customWallpaperRevision + 1
            )
        }
    }

    fun setStartTab(tab: AppTab) {
        store.saveStartTab(tab.name)
        update { it.copy(startTab = tab) }
    }

    fun setKeepAwake(enabled: Boolean) {
        store.saveKeepAwake(enabled)
        update { it.copy(keepAwake = enabled) }
    }

    fun setDeathAlerts(enabled: Boolean) {
        store.saveDeathAlerts(enabled)
        update { it.copy(deathAlerts = enabled) }
    }

    fun setThemeMode(mode: ThemeMode) {
        store.saveThemeMode(mode.name.lowercase())
        update { it.copy(themeMode = mode) }
    }

    fun setUiScale(scale: Int) {
        if (scale !in ProgressBackup.UI_SCALES) return
        store.saveUiScale(scale)
        update { it.copy(uiScale = scale) }
    }

    fun setDensity(value: String) {
        if (value !in ProgressBackup.DENSITIES) return
        store.saveDensity(value)
        update { it.copy(density = value) }
    }

    fun setScreenLayout(screen: String, value: String) {
        if (value !in ProgressBackup.SCREEN_LAYOUTS) return
        store.saveScreenLayout(screen, value)
        update {
            when (screen) {
                "foes" -> it.copy(layoutFoes = value)
                "atlas" -> it.copy(layoutAtlas = value)
                "armory" -> it.copy(layoutArmory = value)
                else -> it.copy(layoutHunt = value)
            }
        }
    }

    // ---- Backup & restore ----
    fun exportBackup(): String {
        val st = _ui.value
        return ProgressBackup.encode(
            killed = st.killed,
            deaths = st.deaths,
            navStyle = st.navStyle.name,
            animations = st.animations,
            haptics = st.haptics,
            hideSlain = st.hideSlain,
            pageSize = st.foesPageSize,
            foesView = st.foesView,
            armView = st.armView,
            wallpaper = if (st.wallpaper == WallpaperOptions.CUSTOM) WallpaperOptions.DEFAULT else st.wallpaper,
            startTab = st.startTab.name,
            keepAwake = st.keepAwake,
            deathAlerts = st.deathAlerts,
            themeMode = st.themeMode.name.lowercase(),
            uiScale = st.uiScale,
            density = st.density,
            layoutFoes = st.layoutFoes,
            layoutAtlas = st.layoutAtlas,
            layoutArmory = st.layoutArmory,
            layoutHunt = st.layoutHunt
        )
    }

    fun importBackup(backup: BackupProgress) {
        val st = _ui.value
        val data = st.data ?: return
        val killed = backup.killed.filterTo(mutableSetOf()) { data.bossById.containsKey(it) }
        val deaths = backup.deaths
            .filter { (data.bossById.containsKey(it.key) || it.key == HuntRules.OTHER_DEATH_ID) && it.value > 0 }
            .mapValues { it.value.coerceAtLeast(0) }
        val heldTitle = st.announcedTitle ?: 0
        val storedTitle = maxOf(heldTitle, HuntRules.titleIndex(killed.size, data.bosses.size))
        store.saveKilled(killed)
        store.saveDeaths(deaths)
        store.saveAnnouncedTitle(storedTitle)

        val settings = backup.settings
        val navStyle = settings.navStyle
            ?.let { raw -> NavStyle.entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } }
            ?: st.navStyle
        val animations = settings.animations ?: st.animations
        val haptics = settings.haptics ?: st.haptics
        val hideSlain = settings.hideSlain ?: st.hideSlain
        val pageSize = settings.pageSize ?: st.foesPageSize
        val foesView = settings.foesView ?: st.foesView
        val armView = settings.armView ?: st.armView
        val wallpaper = settings.wallpaper ?: st.wallpaper
        val startTab = settings.startTab?.let { raw ->
            AppTab.entries.firstOrNull { it.name.equals(raw, ignoreCase = true) }
        } ?: st.startTab
        val keepAwake = settings.keepAwake ?: st.keepAwake
        val deathAlerts = settings.deathAlerts ?: st.deathAlerts
        val themeMode = settings.themeMode
            ?.let { raw -> ThemeMode.entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } }
            ?: st.themeMode
        val uiScale = settings.uiScale ?: st.uiScale
        val density = settings.density ?: st.density
        val layoutFoes = settings.layoutFoes ?: st.layoutFoes
        val layoutAtlas = settings.layoutAtlas ?: st.layoutAtlas
        val layoutArmory = settings.layoutArmory ?: st.layoutArmory
        val layoutHunt = settings.layoutHunt ?: st.layoutHunt
        if (navStyle != st.navStyle) store.saveNavStyle(navStyle.name)
        if (animations != st.animations) store.saveAnimations(animations)
        if (haptics != st.haptics) store.saveHaptics(haptics)
        if (hideSlain != st.hideSlain) store.saveHideSlain(hideSlain)
        if (pageSize != st.foesPageSize) store.savePageSize(pageSize)
        if (foesView != st.foesView) store.saveFoesView(foesView)
        if (armView != st.armView) store.saveArmView(armView)
        if (wallpaper != st.wallpaper) store.saveWallpaper(wallpaper)
        if (startTab != st.startTab) store.saveStartTab(startTab.name)
        if (keepAwake != st.keepAwake) store.saveKeepAwake(keepAwake)
        if (deathAlerts != st.deathAlerts) store.saveDeathAlerts(deathAlerts)
        if (themeMode != st.themeMode) store.saveThemeMode(themeMode.name.lowercase())
        if (uiScale != st.uiScale) store.saveUiScale(uiScale)
        if (density != st.density) store.saveDensity(density)
        if (layoutFoes != st.layoutFoes) store.saveScreenLayout("foes", layoutFoes)
        if (layoutAtlas != st.layoutAtlas) store.saveScreenLayout("atlas", layoutAtlas)
        if (layoutArmory != st.layoutArmory) store.saveScreenLayout("armory", layoutArmory)
        if (layoutHunt != st.layoutHunt) store.saveScreenLayout("hunt", layoutHunt)

        _ui.value = st.copy(
            killed = killed,
            deaths = deaths,
            announcedTitle = storedTitle,
            navStyle = navStyle,
            animations = animations,
            haptics = haptics,
            hideSlain = hideSlain,
            foesPageSize = pageSize,
            armPageSize = pageSize,
            foesView = foesView,
            armView = armView,
            wallpaper = wallpaper,
            startTab = startTab,
            keepAwake = keepAwake,
            deathAlerts = deathAlerts,
            themeMode = themeMode,
            uiScale = uiScale,
            density = density,
            layoutFoes = layoutFoes,
            layoutAtlas = layoutAtlas,
            layoutArmory = layoutArmory,
            layoutHunt = layoutHunt,
            foesPage = 1,
            armPage = 1,
            selectedBossId = st.selectedBossId ?: data.bosses.firstOrNull()?.id,
            overlayBossId = null,
            overlayItemId = null,
            toastQueue = st.toastQueue + "Backup imported · ${killed.size} slain · ${deaths.values.sum()} deaths"
        )
    }

    fun showToast(message: String) = update { it.copy(toastQueue = it.toastQueue + message) }

    fun consumeToast() = update { it.copy(toastQueue = it.toastQueue.drop(1)) }
}
