package com.kyuzoo.tarnishedcompendium.ui

import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyuzoo.tarnishedcompendium.CompendiumViewModel
import com.kyuzoo.tarnishedcompendium.R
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
        data,
        state.killed,
        state.foesQuery,
        state.foesRank,
        state.foesStatus,
        state.foesArea,
        state.foesDiff,
        state.foesOrder,
        state.hideSlain
    ) {
        val base = FoeFilters.apply(
            bosses = data.bosses,
            killed = state.killed,
            regionNames = regionNames,
            query = state.foesQuery,
            rank = state.foesRank,
            status = state.foesStatus,
            areaTab = state.foesArea,
            difficulty = state.foesDiff,
            order = state.foesOrder
        )
        // The explicit "Slain" status wins so links such as Hunt > Slain foes still work.
        if (state.hideSlain && state.foesStatus != "slain") {
            base.filter { it.id !in state.killed }
        } else {
            base
        }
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
            Box(Modifier.width(1.dp).fillMaxHeight().background(LineSoft))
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
                        .padding(horizontal = 16.dp)
                )
            } else {
                EmptyDetail(
                    title = "Choose a foe",
                    body = "Select a boss from the ledger to read its dossier.",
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
    val listState = rememberLazyListState()
    val motion = LocalMotionEnabled.current
    val hasFilters = state.foesQuery.isNotBlank() || state.foesRank != "all" ||
        state.foesStatus != "all" || state.foesArea != 0 ||
        state.foesDiff != 0 || state.foesOrder != "progression"
    LaunchedEffect(
        page.page, state.foesPageSize, state.foesQuery, state.foesRank, state.foesStatus,
        state.foesArea, state.foesDiff, state.foesOrder, state.hideSlain
    ) {
        if (listState.firstVisibleItemIndex > 0) listState.scrollToItem(0)
    }

    val areaOptions = remember(data) {
        listOf(0 to "All areas") + data.tabs.map { tab ->
            tab.id to "${romanTab(tab.id)} · ${shortTabName(tab.id, tab.name)}"
        }
    }
    val typeOptions = remember(data) {
        listOf(
            "all" to "All foes (${data.bosses.size})",
            "main" to "Main bosses (${data.meta.mains})",
            "mini" to "Mini-bosses (${data.meta.minis})",
            "dlc" to "DLC bosses (${data.meta.dlc})"
        )
    }
    val statusOptions = listOf(
        "all" to "Any status",
        "left" to "Still standing",
        "slain" to "Slain"
    )
    val difficultyOptions = listOf(
        0 to "Any difficulty",
        1 to "I · First steps",
        2 to "II · Seasoned",
        3 to "III · Formidable",
        4 to "IV · Brutal",
        5 to "V · Legendary"
    )
    val orderOptions = listOf(
        "progression" to "Story order",
        "diff-desc" to "Hardest first",
        "diff-asc" to "Gentlest first",
        "region" to "Region order",
        "name" to "Name A–Z"
    )
    val remain = (data.bosses.size - state.killed.size).coerceAtLeast(0)

    Column(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp)
        ) {
            Spacer(Modifier.height(8.dp))
            SearchField(
                value = state.foesQuery,
                onValueChange = vm::setFoesQuery,
                placeholder = "Search bosses, locations, types…"
            )
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DropdownChoice(
                    label = "Area",
                    options = areaOptions,
                    selected = state.foesArea,
                    onSelect = vm::setFoesArea,
                    iconRes = R.drawable.ic_filter,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DropdownChoice(
                        label = "Difficulty",
                        options = difficultyOptions,
                        selected = state.foesDiff,
                        onSelect = vm::setFoesDiff,
                        iconRes = R.drawable.ic_skull,
                        modifier = Modifier.weight(1f)
                    )
                    DropdownChoice(
                        label = "Order",
                        options = orderOptions,
                        selected = state.foesOrder,
                        onSelect = vm::setFoesOrder,
                        iconRes = R.drawable.ic_sort,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DropdownChoice(
                        label = "Type",
                        options = typeOptions,
                        selected = state.foesRank,
                        onSelect = vm::setFoesRank,
                        iconRes = R.drawable.ic_armory,
                        modifier = Modifier.weight(1f)
                    )
                    DropdownChoice(
                        label = "Status",
                        options = statusOptions,
                        selected = state.foesStatus,
                        onSelect = vm::setFoesStatus,
                        iconRes = R.drawable.ic_tomb,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (page.totalItems == 0) {
                        "NO FOES MATCH"
                    } else {
                        "${page.fromItem}–${page.toItem} OF ${page.totalItems} SHOWN · ${state.killed.size} SLAIN"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.5.sp,
                        letterSpacing = 1.1.sp
                    ),
                    color = Ash,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (hasFilters) {
                    TextButton(
                        onClick = vm::clearFoeFilters,
                        modifier = Modifier.heightIn(min = 48.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                    ) {
                        Text(
                            text = "$filteredCount MATCHING · CLEAR",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.5.sp,
                                letterSpacing = 1.1.sp
                            ),
                            color = GoldHi
                        )
                    }
                } else {
                    Text(
                        text = "$remain REMAIN",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.5.sp,
                            letterSpacing = 1.1.sp
                        ),
                        color = Ash
                    )
                }
            }
        }

        if (page.totalItems == 0) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                EmptyDetail(
                    title = "No foes found",
                    body = when {
                        state.hideSlain && state.killed.size >= data.bosses.size ->
                            "Every foe is slain. Turn off Hide slain in Settings to review the ledger."
                        state.hideSlain ->
                            "No standing foes match these filters. Slain foes are hidden in Settings."
                        else -> "Try a different name, area or status filter."
                    }
                )
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                items(page.items, key = { it.id }) { boss ->
                    val enterModifier = if (motion) {
                        Modifier.animateItem(
                            fadeInSpec = tween(220),
                            placementSpec = spring(dampingRatio = 0.8f, stiffness = 380f),
                            fadeOutSpec = tween(150)
                        )
                    } else {
                        Modifier
                    }
                    BossCard(
                        boss = boss,
                        regionName = regionNames[boss.region] ?: boss.region,
                        killed = boss.id in state.killed,
                        selected = dualPane && state.selectedBossId == boss.id,
                        deaths = state.deaths[boss.id] ?: 0,
                        onOpen = {
                            if (dualPane) vm.selectBoss(boss.id) else vm.openBossOverlay(boss.id)
                        },
                        onToggleKilled = { vm.toggleKilled(boss.id) },
                        onDeathDelta = { delta -> vm.bumpDeaths(boss.id, delta) },
                        modifier = Modifier.widthIn(max = 760.dp).then(enterModifier)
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
