package com.kyuzoo.tarnishedcompendium.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kyuzoo.tarnishedcompendium.CompendiumViewModel
import com.kyuzoo.tarnishedcompendium.UiState
import com.kyuzoo.tarnishedcompendium.data.CompendiumData
import com.kyuzoo.tarnishedcompendium.domain.FoeFilters
import com.kyuzoo.tarnishedcompendium.domain.HuntRules
import com.kyuzoo.tarnishedcompendium.domain.Page

@Composable
fun FoesScreen(
    data: CompendiumData,
    state: UiState,
    vm: CompendiumViewModel,
    dualPane: Boolean,
    modifier: Modifier = Modifier
) {
    val regionNames = remember(data) { data.regions.associate { it.id to it.name } }
    val filtered = remember(
        data, state.killed, state.foesQuery, state.foesRank, state.foesStatus, state.foesArea
    ) {
        FoeFilters.apply(
            bosses = data.bosses,
            killed = state.killed,
            regionNames = regionNames,
            query = state.foesQuery,
            rank = state.foesRank,
            status = state.foesStatus,
            areaTab = state.foesArea
        )
    }
    val page = remember(filtered, state.foesPage, state.foesPageSize) {
        HuntRules.paginate(filtered, state.foesPage, state.foesPageSize)
    }

    if (dualPane) {
        Row(modifier = modifier.fillMaxSize()) {
            FoesListPane(
                data = data,
                state = state,
                vm = vm,
                regionNames = regionNames,
                filteredCount = filtered.size,
                page = page,
                dualPane = true,
                modifier = Modifier.weight(0.44f).fillMaxHeight()
            )
            Box(Modifier.width(1.dp).fillMaxHeight().background(GoldLine))
            val selected = state.selectedBossId?.let { data.bossById[it] }
            if (selected != null) {
                val regionName = regionNames[selected.region] ?: selected.region
                val tabName = shortTabName(selected.tab, data.tabById[selected.tab]?.name ?: "")
                BossDossier(
                    boss = selected,
                    regionName = regionName,
                    tabName = tabName,
                    totalBosses = data.bosses.size,
                    killed = selected.id in state.killed,
                    deaths = state.deaths[selected.id] ?: 0,
                    onToggleKilled = { vm.toggleKilled(selected.id) },
                    onDeathDelta = { delta -> vm.bumpDeaths(selected.id, delta) },
                    onShowOnMap = { vm.showOnMap(selected.id) },
                    modifier = Modifier
                        .weight(0.56f)
                        .fillMaxHeight()
                        .padding(horizontal = 18.dp)
                )
            } else {
                EmptyDetail(
                    title = "Choose a foe",
                    body = "Select a boss from the list to read its dossier.",
                    modifier = Modifier.weight(0.56f)
                )
            }
        }
    } else {
        FoesListPane(
            data = data,
            state = state,
            vm = vm,
            regionNames = regionNames,
            filteredCount = filtered.size,
            page = page,
            dualPane = false,
            modifier = modifier.fillMaxSize()
        )
    }
}

@Composable
private fun FoesListPane(
    data: CompendiumData,
    state: UiState,
    vm: CompendiumViewModel,
    regionNames: Map<String, String>,
    filteredCount: Int,
    page: Page<com.kyuzoo.tarnishedcompendium.data.Boss>,
    dualPane: Boolean,
    modifier: Modifier = Modifier
) {
    val gridState = rememberLazyGridState()
    val hasFilters = state.foesQuery.isNotBlank() || state.foesRank != "all" ||
        state.foesStatus != "all" || state.foesArea != 0
    LaunchedEffect(
        page.page, state.foesPageSize, state.foesQuery, state.foesRank, state.foesStatus, state.foesArea
    ) {
        if (gridState.firstVisibleItemIndex > 0) gridState.scrollToItem(0)
    }

    val areaLabel = if (state.foesArea == 0) {
        "All areas"
    } else {
        val tab = data.tabById[state.foesArea]
        "Area ${romanTab(state.foesArea)} · ${shortTabName(state.foesArea, tab?.name ?: "")}"
    }
    val areaOptions = remember(data) {
        listOf(0 to "All areas") + data.tabs.map { tab ->
            tab.id to "${romanTab(tab.id)} · ${shortTabName(tab.id, tab.name)}"
        }
    }

    Column(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            ScreenHeading(
                title = "Foes",
                subtitle = "${data.bosses.size} bosses of the Lands Between · ${state.killed.size} slain"
            )
            Spacer(Modifier.height(10.dp))
            SearchField(
                value = state.foesQuery,
                onValueChange = vm::setFoesQuery,
                placeholder = "Search bosses, locations, types…"
            )
            Spacer(Modifier.height(8.dp))
            FilterChipRow {
                ChoiceChip("All (${data.bosses.size})", state.foesRank == "all", { vm.setFoesRank("all") })
                ChoiceChip("Main (${data.meta.mains})", state.foesRank == "main", { vm.setFoesRank("main") })
                ChoiceChip("Mini (${data.meta.minis})", state.foesRank == "mini", { vm.setFoesRank("mini") })
                ChoiceChip("DLC (${data.meta.dlc})", state.foesRank == "dlc", { vm.setFoesRank("dlc") })
            }
            Spacer(Modifier.height(6.dp))
            FilterChipRow {
                ChoiceChip("Any status", state.foesStatus == "all", { vm.setFoesStatus("all") })
                ChoiceChip("Still standing", state.foesStatus == "left", { vm.setFoesStatus("left") })
                ChoiceChip("Slain", state.foesStatus == "slain", { vm.setFoesStatus("slain") })
                DropdownChoice(
                    label = areaLabel,
                    options = areaOptions,
                    onSelect = vm::setFoesArea
                )
            }
            if (hasFilters) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "$filteredCount matching",
                        style = MaterialTheme.typography.labelMedium,
                        color = Ash,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = vm::clearFoeFilters) {
                        Text("Clear filters", style = MaterialTheme.typography.labelLarge, color = GoldHi)
                    }
                }
            } else {
                Spacer(Modifier.height(4.dp))
            }
        }

        if (page.totalItems == 0) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                EmptyDetail(
                    title = "No foes found",
                    body = "Try a different name, area or status filter."
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 248.dp),
                state = gridState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(page.items, key = { it.id }) { boss ->
                    BossCard(
                        boss = boss,
                        regionName = regionNames[boss.region] ?: boss.region,
                        killed = boss.id in state.killed,
                        selected = dualPane && state.selectedBossId == boss.id,
                        onOpen = {
                            if (dualPane) vm.selectBoss(boss.id) else vm.openBossOverlay(boss.id)
                        },
                        onToggleKilled = { vm.toggleKilled(boss.id) }
                    )
                }
            }
            PaginationBar(
                page = page,
                onPage = vm::setFoesPage,
                onPageSize = vm::setFoesPageSize
            )
        }
    }
}
