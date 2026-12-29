package com.kyuzoo.tarnishedcompendium

import android.app.Application
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.kyuzoo.tarnishedcompendium.data.BackupProgress
import com.kyuzoo.tarnishedcompendium.data.CompendiumData
import com.kyuzoo.tarnishedcompendium.data.CompendiumRepository
import com.kyuzoo.tarnishedcompendium.data.HuntStore
import com.kyuzoo.tarnishedcompendium.data.ProgressBackup
import com.kyuzoo.tarnishedcompendium.domain.HuntRules
import com.kyuzoo.tarnishedcompendium.domain.formatNumber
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
    Rail("Side rail", "Vertical tabs along the edge")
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
    val showSettings: Boolean = false
)

class CompendiumViewModel(application: Application) : AndroidViewModel(application) {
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
                    val deaths = store.loadDeaths().filterKeys { data.bossById.containsKey(it) }
                    val storedTitle = store.loadAnnouncedTitle()
                        ?: HuntRules.titleIndex(killed.size, data.bosses.size).also {
                            store.saveAnnouncedTitle(it)
                        }
                    val pageSize = store.loadPageSize()
                        .takeIf { it in HuntRules.PAGE_SIZE_OPTIONS } ?: HuntRules.DEFAULT_PAGE_SIZE
                    val navStyle = NavStyle.entries.firstOrNull {
                        it.name.equals(store.loadNavStyle(), ignoreCase = true)
                    } ?: NavStyle.Pill
                    _ui.value = _ui.value.copy(
                        loading = false,
                        error = null,
                        data = data,
                        killed = killed,
                        deaths = deaths,
                        announcedTitle = storedTitle,
                        selectedBossId = _ui.value.selectedBossId ?: data.bosses.firstOrNull()?.id,
                        foesPageSize = pageSize,
                        armPageSize = pageSize,
                        navStyle = navStyle,
                        animations = store.loadAnimations(),
                        haptics = store.loadHaptics(),
                        hideSlain = store.loadHideSlain()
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
        if (!data.bossById.containsKey(id)) return
        val next = ((st.deaths[id] ?: 0) + delta).coerceAtLeast(0)
        val deaths = st.deaths.toMutableMap()
        if (next == 0) deaths.remove(id) else deaths[id] = next
        val immutable = deaths.toMap()
        store.saveDeaths(immutable)
        _ui.value = st.copy(deaths = immutable)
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
            pageSize = st.foesPageSize
        )
    }

    fun importBackup(backup: BackupProgress) {
        val st = _ui.value
        val data = st.data ?: return
        val killed = backup.killed.filterTo(mutableSetOf()) { data.bossById.containsKey(it) }
        val deaths = backup.deaths
            .filter { data.bossById.containsKey(it.key) && it.value > 0 }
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
        if (navStyle != st.navStyle) store.saveNavStyle(navStyle.name)
        if (animations != st.animations) store.saveAnimations(animations)
        if (haptics != st.haptics) store.saveHaptics(haptics)
        if (hideSlain != st.hideSlain) store.saveHideSlain(hideSlain)
        if (pageSize != st.foesPageSize) store.savePageSize(pageSize)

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
