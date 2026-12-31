package com.tarnished.compendium

import android.app.Application
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.tarnished.compendium.data.ArmoryLoadout
import com.tarnished.compendium.data.BackupProgress
import com.tarnished.compendium.data.CompendiumData
import com.tarnished.compendium.data.CompendiumRepository
import com.tarnished.compendium.data.HuntStore
import com.tarnished.compendium.data.ProgressBackup
import com.tarnished.compendium.data.WallpaperOptions
import com.tarnished.compendium.data.customWallpaperFile
import com.tarnished.compendium.domain.CustomTransition
import com.tarnished.compendium.domain.DisplayModeRules
import com.tarnished.compendium.domain.HuntEvent
import com.tarnished.compendium.domain.HuntHistory
import com.tarnished.compendium.domain.HuntRules
import com.tarnished.compendium.domain.TransitionPreset
import com.tarnished.compendium.domain.TransitionRules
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
    val armScaling: String = "all",
    val armReqAttr: String = "all",
    val armReqMin: Int = 0,
    val armStatus: String = "all",
    val armWeight: String = "all",
    val armFavouritesOnly: Boolean = false,
    val armLoadoutId: String = "all",
    val favourites: Set<String> = emptySet(),
    val loadouts: List<ArmoryLoadout> = emptyList(),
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
    val navStyle: NavStyle = NavStyle.CrownGlass,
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
    val layoutHunt: String = "auto",
    val transitionPreset: TransitionPreset = TransitionPreset.Match,
    val customTransition: CustomTransition = CustomTransition(),
    val frameRate: String = DisplayModeRules.AUTO,
    val displayHz: Int = 0,
    val displayMaxHz: Int = 0,
    val displaySupports120: Boolean = false,
    val huntEvents: List<HuntEvent> = emptyList(),
    val canUndo: Boolean = false,
    val undoLabel: String? = null
)

private data class HuntSnapshot(
    val killed: Set<String>,
    val deaths: Map<String, Int>,
    val announcedTitle: Int?,
    val huntEvents: List<HuntEvent>
)

private data class UndoEntry(val label: String, val snapshot: HuntSnapshot)

class CompendiumViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application
    private val repository = CompendiumRepository(application)
    private val store = HuntStore(application)
    private val _ui = mutableStateOf(UiState())
    val ui: State<UiState> = _ui
    private val undoStack = mutableListOf<UndoEntry>()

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
                    } ?: NavStyle.CrownGlass
                    val startTab = AppTab.entries.firstOrNull {
                        it.name.equals(store.loadStartTab(), ignoreCase = true)
                    } ?: AppTab.Foes
                    val storedWallpaper = store.loadWallpaper()
                    val wallpaper = when {
                        storedWallpaper == WallpaperOptions.LEGACY_DEFAULT -> WallpaperOptions.DEFAULT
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
                    val transitionPreset = TransitionRules.parsePreset(store.loadTransitionPreset())
                        ?: TransitionPreset.Match
                    val customTransition = CustomTransition(
                        durationMs = TransitionRules.sanitizeDuration(store.loadTransitionDuration()),
                        distanceDp = TransitionRules.sanitizeDistance(store.loadTransitionDistance()),
                        fade = store.loadTransitionFade()
                    )
                    val frameRate = store.loadFrameRate()
                        .takeIf { it in DisplayModeRules.MODES } ?: DisplayModeRules.AUTO
                    val favourites = store.loadFavourites().filter { data.gearById.containsKey(it) }.toSet()
                    val loadouts = store.loadLoadouts().map { loadout ->
                        loadout.copy(itemIds = loadout.itemIds.filter { data.gearById.containsKey(it) })
                    }
                    val huntEvents = store.loadHuntEvents().mapNotNull { event ->
                        val bossId = event.bossId
                        when {
                            event.kind == HuntHistory.KIND_DEATH && bossId == null -> event
                            event.kind == HuntHistory.KIND_DEATH && bossId == HuntRules.OTHER_DEATH_ID -> event
                            bossId != null && data.bossById.containsKey(bossId) && event.kind != HuntHistory.KIND_DEATH -> event
                            bossId != null && data.bossById.containsKey(bossId) && event.kind == HuntHistory.KIND_DEATH -> event
                            else -> null
                        }
                    }
                    val initialLoad = _ui.value.data == null
                    undoStack.clear()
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
                        layoutHunt = layout("hunt"),
                        transitionPreset = transitionPreset,
                        customTransition = customTransition,
                        frameRate = frameRate,
                        favourites = favourites,
                        loadouts = loadouts,
                        huntEvents = huntEvents,
                        canUndo = false,
                        undoLabel = null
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

    private fun pushUndo(st: UiState, label: String) {
        undoStack += UndoEntry(
            label = label,
            snapshot = HuntSnapshot(st.killed, st.deaths, st.announcedTitle, st.huntEvents)
        )
        while (undoStack.size > 20) undoStack.removeAt(0)
    }

    private fun withUndo(st: UiState): UiState = st.copy(
        canUndo = undoStack.isNotEmpty(),
        undoLabel = undoStack.lastOrNull()?.label
    )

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
    fun setArmScaling(value: String) = update { it.copy(armScaling = value, armPage = 1) }
    fun setArmReqAttr(value: String) = update { it.copy(armReqAttr = value, armPage = 1) }
    fun setArmReqMin(value: Int) = update { it.copy(armReqMin = value.coerceIn(0, 99), armPage = 1) }
    fun setArmStatus(value: String) = update { it.copy(armStatus = value, armPage = 1) }
    fun setArmWeight(value: String) = update { it.copy(armWeight = value, armPage = 1) }
    fun setArmFavouritesOnly(enabled: Boolean) = update {
        it.copy(armFavouritesOnly = enabled, armPage = 1)
    }
    fun setArmLoadoutFilter(value: String) = update {
        it.copy(armLoadoutId = value, armPage = 1)
    }
    fun setActiveLoadout(id: String) = update { it.copy(armLoadoutId = id) }
    fun setArmPage(page: Int) = update { it.copy(armPage = page.coerceAtLeast(1)) }
    fun setArmPageSize(size: Int) = update { it.copy(armPageSize = size, armPage = 1) }
    fun clearArmFilters() = update {
        it.copy(
            armQuery = "",
            armCat = "all",
            armDlc = "all",
            armScaling = "all",
            armReqAttr = "all",
            armReqMin = 0,
            armStatus = "all",
            armWeight = "all",
            armFavouritesOnly = false,
            armPage = 1
        )
    }
    fun setArmView(view: String) {
        if (view !in ProgressBackup.ARM_VIEWS) return
        store.saveArmView(view)
        update { it.copy(armView = view, armPage = 1) }
    }

    fun toggleFavourite(id: String) {
        val st = _ui.value
        if (st.data?.gearById?.containsKey(id) != true) return
        val favourites = if (id in st.favourites) st.favourites - id else st.favourites + id
        store.saveFavourites(favourites)
        update { it.copy(favourites = favourites) }
    }

    fun createLoadout(name: String, addItemId: String? = null): String? {
        val clean = name.trim().take(60)
        if (clean.isEmpty()) return null
        val st = _ui.value
        val id = "loadout_${System.currentTimeMillis()}_${st.loadouts.size + 1}"
        val items = addItemId?.takeIf { st.data?.gearById?.containsKey(it) == true }?.let { listOf(it) } ?: emptyList()
        val loadouts = (st.loadouts + ArmoryLoadout(id = id, name = clean, itemIds = items)).takeLast(40)
        store.saveLoadouts(loadouts)
        update { it.copy(loadouts = loadouts, armLoadoutId = id) }
        return id
    }

    fun deleteLoadout(id: String) {
        val st = _ui.value
        val loadouts = st.loadouts.filterNot { it.id == id }
        if (loadouts.size == st.loadouts.size) return
        store.saveLoadouts(loadouts)
        update {
            it.copy(
                loadouts = loadouts,
                armLoadoutId = if (it.armLoadoutId == id) "all" else it.armLoadoutId
            )
        }
    }

    fun toggleLoadoutItem(loadoutId: String, itemId: String) {
        val st = _ui.value
        if (st.data?.gearById?.containsKey(itemId) != true) return
        val loadouts = st.loadouts.map { loadout ->
            if (loadout.id != loadoutId) return@map loadout
            val items = if (itemId in loadout.itemIds) {
                loadout.itemIds - itemId
            } else {
                loadout.itemIds + itemId
            }
            loadout.copy(itemIds = items)
        }
        if (loadouts == st.loadouts) return
        store.saveLoadouts(loadouts)
        update { it.copy(loadouts = loadouts) }
    }

    // ---- Hunt state mutations ----
    fun toggleKilled(id: String) {
        val st = _ui.value
        val data = st.data ?: return
        val boss = data.bossById[id] ?: return
        val wasKilled = id in st.killed
        val newKilled = if (wasKilled) st.killed - id else st.killed + id
        val label = if (wasKilled) "Unmark ${boss.name}" else "Kill ${boss.name}"
        pushUndo(st, label)
        store.saveKilled(newKilled)
        val event = HuntEvent(
            at = System.currentTimeMillis(),
            kind = if (wasKilled) HuntHistory.KIND_UNKILL else HuntHistory.KIND_KILL,
            bossId = id
        )
        val events = HuntHistory.append(st.huntEvents, event)
        store.saveHuntEvents(events)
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
        _ui.value = withUndo(
            st.copy(
                killed = newKilled,
                announcedTitle = announcement.storedIndex,
                huntEvents = events,
                toastQueue = st.toastQueue + messages
            )
        )
    }

    fun bumpDeaths(id: String, delta: Int) {
        val st = _ui.value
        val data = st.data ?: return
        if (id != HuntRules.OTHER_DEATH_ID && !data.bossById.containsKey(id)) return
        val old = st.deaths[id] ?: 0
        val next = (old + delta).coerceAtLeast(0)
        val applied = next - old
        if (applied == 0) return
        val label = if (applied > 0) "Record death" else "Remove death"
        pushUndo(st, label)
        val deaths = st.deaths.toMutableMap()
        if (next == 0) deaths.remove(id) else deaths[id] = next
        val immutable = deaths.toMap()
        store.saveDeaths(immutable)
        val events = HuntHistory.append(
            st.huntEvents,
            HuntEvent(at = System.currentTimeMillis(), kind = HuntHistory.KIND_DEATH, bossId = id, delta = applied)
        )
        store.saveHuntEvents(events)
        _ui.value = withUndo(
            if (applied > 0) {
                st.copy(
                    deaths = immutable,
                    huntEvents = events,
                    deathSerial = st.deathSerial + 1,
                    deathBossId = id
                )
            } else {
                st.copy(deaths = immutable, huntEvents = events)
            }
        )
    }

    fun resetProgress() {
        val st = _ui.value
        val hadProgress = st.killed.isNotEmpty() || st.deaths.isNotEmpty() || st.huntEvents.isNotEmpty()
        if (hadProgress) pushUndo(st, "Reset progress")
        store.saveKilled(emptySet())
        store.saveDeaths(emptyMap())
        store.saveHuntEvents(emptyList())
        // The announced-title flag is a high-water mark, matching the web tracker: resetting
        // progress never lowers it, so titles must be earned and announced again only if raised.
        _ui.value = withUndo(
            st.copy(
                killed = emptySet(),
                deaths = emptyMap(),
                huntEvents = emptyList(),
                foesPage = 1,
                toastQueue = st.toastQueue + "Hunt progress reset"
            )
        )
    }

    fun clearHuntHistory() {
        val st = _ui.value
        if (st.huntEvents.isEmpty()) {
            update { it.copy(toastQueue = it.toastQueue + "No hunt history to clear") }
            return
        }
        pushUndo(st, "Clear hunt history")
        store.saveHuntEvents(emptyList())
        _ui.value = withUndo(
            st.copy(
                huntEvents = emptyList(),
                toastQueue = st.toastQueue + "Hunt history cleared"
            )
        )
    }

    fun undoLastHuntChange() {
        val entry = undoStack.removeLastOrNull() ?: return
        val st = _ui.value
        val snap = entry.snapshot
        store.saveKilled(snap.killed)
        store.saveDeaths(snap.deaths)
        snap.announcedTitle?.let { store.saveAnnouncedTitle(it) }
        store.saveHuntEvents(snap.huntEvents)
        _ui.value = withUndo(
            st.copy(
                killed = snap.killed,
                deaths = snap.deaths,
                announcedTitle = snap.announcedTitle ?: st.announcedTitle,
                huntEvents = snap.huntEvents,
                toastQueue = st.toastQueue + "Undid ${entry.label}"
            )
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

    fun setTransitionPreset(preset: TransitionPreset) {
        store.saveTransitionPreset(preset.name)
        update { it.copy(transitionPreset = preset) }
    }

    fun setCustomTransitionDuration(ms: Int) {
        val value = TransitionRules.sanitizeDuration(ms)
        store.saveTransitionDuration(value)
        update { it.copy(customTransition = it.customTransition.copy(durationMs = value)) }
    }

    fun setCustomTransitionDistance(dp: Int) {
        val value = TransitionRules.sanitizeDistance(dp)
        store.saveTransitionDistance(value)
        update { it.copy(customTransition = it.customTransition.copy(distanceDp = value)) }
    }

    fun setCustomTransitionFade(enabled: Boolean) {
        store.saveTransitionFade(enabled)
        update { it.copy(customTransition = it.customTransition.copy(fade = enabled)) }
    }

    fun setFrameRate(value: String) {
        if (value !in DisplayModeRules.MODES) return
        store.saveFrameRate(value)
        update { it.copy(frameRate = value) }
    }

    fun updateDisplayInfo(currentHz: Int, maxHz: Int, supports120: Boolean) {
        update { st ->
            if (st.displayHz == currentHz && st.displayMaxHz == maxHz && st.displaySupports120 == supports120) {
                st
            } else {
                st.copy(
                    displayHz = currentHz,
                    displayMaxHz = maxHz,
                    displaySupports120 = supports120
                )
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
            layoutHunt = st.layoutHunt,
            transitionPreset = st.transitionPreset.name,
            transitionDurationMs = st.customTransition.durationMs,
            transitionDistanceDp = st.customTransition.distanceDp,
            transitionFade = st.customTransition.fade,
            frameRate = st.frameRate,
            huntEvents = st.huntEvents,
            favourites = st.favourites,
            loadouts = st.loadouts
        )
    }

    fun importBackup(backup: BackupProgress) {
        val st = _ui.value
        val data = st.data ?: return
        pushUndo(st, "Backup import")
        val killed = backup.killed.filterTo(mutableSetOf()) { data.bossById.containsKey(it) }
        val deaths = backup.deaths
            .filter { (data.bossById.containsKey(it.key) || it.key == HuntRules.OTHER_DEATH_ID) && it.value > 0 }
            .mapValues { it.value.coerceAtLeast(0) }
        val events = backup.huntEvents.mapNotNull { event ->
            val bossId = event.bossId
            when {
                event.kind == HuntHistory.KIND_DEATH && bossId == null -> event
                event.kind == HuntHistory.KIND_DEATH && bossId == HuntRules.OTHER_DEATH_ID -> event
                bossId != null && data.bossById.containsKey(bossId) -> event
                else -> null
            }
        }.takeLast(HuntHistory.MAX_EVENTS)
        val heldTitle = st.announcedTitle ?: 0
        val storedTitle = maxOf(heldTitle, HuntRules.titleIndex(killed.size, data.bosses.size))
        store.saveKilled(killed)
        store.saveDeaths(deaths)
        store.saveAnnouncedTitle(storedTitle)
        store.saveHuntEvents(events)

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
        val wallpaper = settings.wallpaper
            ?.let { if (it == WallpaperOptions.LEGACY_DEFAULT) WallpaperOptions.DEFAULT else it }
            ?: st.wallpaper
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
        val transitionPreset = settings.transitionPreset
            ?.let { TransitionRules.parsePreset(it) } ?: st.transitionPreset
        val customTransition = CustomTransition(
            durationMs = settings.transitionDurationMs?.let(TransitionRules::sanitizeDuration)
                ?: st.customTransition.durationMs,
            distanceDp = settings.transitionDistanceDp?.let(TransitionRules::sanitizeDistance)
                ?: st.customTransition.distanceDp,
            fade = settings.transitionFade ?: st.customTransition.fade
        )
        val frameRate = settings.frameRate ?: st.frameRate
        val favourites = backup.favourites.filter { data.gearById.containsKey(it) }.toSet()
        val loadouts = backup.loadouts.map { loadout ->
            loadout.copy(itemIds = loadout.itemIds.filter { data.gearById.containsKey(it) })
        }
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
        if (transitionPreset != st.transitionPreset) store.saveTransitionPreset(transitionPreset.name)
        if (customTransition != st.customTransition) {
            store.saveTransitionDuration(customTransition.durationMs)
            store.saveTransitionDistance(customTransition.distanceDp)
            store.saveTransitionFade(customTransition.fade)
        }
        if (frameRate != st.frameRate) store.saveFrameRate(frameRate)
        if (favourites != st.favourites) store.saveFavourites(favourites)
        if (loadouts != st.loadouts) store.saveLoadouts(loadouts)

        _ui.value = withUndo(
            st.copy(
                killed = killed,
                deaths = deaths,
                announcedTitle = storedTitle,
                huntEvents = events,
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
                transitionPreset = transitionPreset,
                customTransition = customTransition,
                frameRate = frameRate,
                favourites = favourites,
                loadouts = loadouts,
                armLoadoutId = if (loadouts.any { it.id == st.armLoadoutId }) st.armLoadoutId else "all",
                foesPage = 1,
                armPage = 1,
                selectedBossId = st.selectedBossId ?: data.bosses.firstOrNull()?.id,
                overlayBossId = null,
                overlayItemId = null,
                toastQueue = st.toastQueue + "Backup imported · ${killed.size} slain · ${deaths.values.sum()} deaths"
            )
        )
    }

    fun showToast(message: String) = update { it.copy(toastQueue = it.toastQueue + message) }

    fun consumeToast() = update { it.copy(toastQueue = it.toastQueue.drop(1)) }
}
