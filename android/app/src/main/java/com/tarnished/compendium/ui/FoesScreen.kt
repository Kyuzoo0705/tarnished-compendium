package com.tarnished.compendium.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tarnished.compendium.CompendiumViewModel
import com.tarnished.compendium.R
import com.tarnished.compendium.UiState
import com.tarnished.compendium.data.Boss
import com.tarnished.compendium.data.CompendiumData
import com.tarnished.compendium.domain.FoeFilters
import com.tarnished.compendium.domain.HuntRules
import com.tarnished.compendium.domain.Page
import com.tarnished.compendium.domain.formatNumber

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
    page: Page<Boss>,
    dualPane: Boolean,
    modifier: Modifier = Modifier
) {
    val motion = LocalMotionEnabled.current
    val compact = LocalCompactMode.current
    var filtersOpen by rememberSaveable { mutableStateOf(false) }
    val hasFilters = state.foesQuery.isNotBlank() || state.foesRank != "all" ||
        state.foesStatus != "all" || state.foesArea != 0 ||
        state.foesDiff != 0 || state.foesOrder != "progression"
    val activeFilterCount = listOf(
        state.foesQuery.isNotBlank(),
        state.foesRank != "all",
        state.foesStatus != "all",
        state.foesArea != 0,
        state.foesDiff != 0,
        state.foesOrder != "progression"
    ).count { it }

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterToggleButton(
                    open = filtersOpen,
                    activeCount = activeFilterCount,
                    onToggle = { filtersOpen = !filtersOpen }
                )
                Spacer(Modifier.weight(1f))
                ViewModeSwitch(
                    options = listOf(
                        Triple("cards", "Cards", R.drawable.ic_view_cards),
                        Triple("list", "List", R.drawable.ic_view_list),
                        Triple("gallery", "Gallery", R.drawable.ic_view_grid)
                    ),
                    selected = state.foesView,
                    onSelect = vm::setFoesView
                )
            }
            AnimatedVisibility(visible = filtersOpen) {
                Column(
                    modifier = Modifier.padding(top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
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
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 4.dp),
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
            // Fresh list state per page/filter swaps scroll reset before new items compose,
            // so animated items never inherit the old scroll offset or leave ghost layers.
            key(
                page.page, state.foesPageSize, state.foesQuery, state.foesRank, state.foesStatus,
                state.foesArea, state.foesDiff, state.foesOrder, state.hideSlain, state.foesView
            ) {
                when (state.foesView) {
                    "list" -> LazyColumn(
                        state = rememberLazyListState(),
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = if (compact) 3.dp else 6.dp, bottom = if (compact) 12.dp else 16.dp),
                        verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 5.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        items(page.items, key = { it.id }) { boss ->
                            BossListRow(
                                boss = boss,
                                regionName = regionNames[boss.region] ?: boss.region,
                                killed = boss.id in state.killed,
                                selected = dualPane && state.selectedBossId == boss.id,
                                deaths = state.deaths[boss.id] ?: 0,
                                onOpen = {
                                    if (dualPane) vm.selectBoss(boss.id) else vm.openBossOverlay(boss.id)
                                },
                                onToggleKilled = { vm.toggleKilled(boss.id) },
                                modifier = Modifier.widthIn(max = 760.dp)
                            )
                        }
                    }
                    "gallery" -> LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 150.dp),
                        state = rememberLazyGridState(),
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentPadding = PaddingValues(
                            start = 14.dp,
                            end = 14.dp,
                            top = if (compact) 3.dp else 6.dp,
                            bottom = if (compact) 12.dp else 16.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp)
                    ) {
                        gridItems(page.items, key = { it.id }) { boss ->
                            BossGalleryTile(
                                boss = boss,
                                regionName = regionNames[boss.region] ?: boss.region,
                                killed = boss.id in state.killed,
                                selected = dualPane && state.selectedBossId == boss.id,
                                deaths = state.deaths[boss.id] ?: 0,
                                onOpen = {
                                    if (dualPane) vm.selectBoss(boss.id) else vm.openBossOverlay(boss.id)
                                },
                                onToggleKilled = { vm.toggleKilled(boss.id) }
                            )
                        }
                    }
                    else -> LazyColumn(
                        state = rememberLazyListState(),
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = if (compact) 3.dp else 6.dp, bottom = if (compact) 12.dp else 16.dp),
                        verticalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 7.dp),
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

@Composable
private fun BossListRow(
    boss: Boss,
    regionName: String,
    killed: Boolean,
    selected: Boolean,
    deaths: Int,
    onOpen: () -> Unit,
    onToggleKilled: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(8.dp)
    val hapticsOn = LocalHapticsEnabled.current
    val haptic = LocalHapticFeedback.current
    val slash = rememberSlainSlash(killed, LocalMotionEnabled.current)
    val toggle: () -> Unit = {
        if (hapticsOn) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        onToggleKilled()
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .panel(
                shape = shape,
                selected = selected,
                borderColor = if (selected) Gold else if (killed) Crimson.copy(alpha = 0.42f) else LineSoft
            )
            .heightIn(min = 60.dp)
            .clickable(onClickLabel = "Open dossier", onClick = onOpen)
            .padding(start = 8.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Box(
            modifier = Modifier
                .size(width = 64.dp, height = 42.dp)
                .clip(RoundedCornerShape(5.dp))
                .border(1.dp, LineSoft, RoundedCornerShape(5.dp))
        ) {
            AssetImage(
                path = "bosses/${boss.id}.webp",
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                alpha = if (killed) 0.55f else 1f
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = boss.name,
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.5.sp, lineHeight = 17.sp),
                    color = if (killed) BoneDim else Bone,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .slainSlash(progress = slash, visible = killed)
                )
                if (killed) {
                    TagBadge(
                        text = "Slain",
                        contentColor = CrimsonInk,
                        background = CrimsonSoft,
                        borderColor = Crimson.copy(alpha = 0.55f)
                    )
                }
                if (boss.isDlc) TagBadge("DLC")
            }
            Spacer(Modifier.height(3.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                DifficultyPips(boss.diff, skullSize = 9.dp)
                Spacer(Modifier.width(5.dp))
                Text(
                    text = "${boss.location} · $regionName",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Normal,
                        letterSpacing = 0.1.sp
                    ),
                    color = Ash,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (deaths > 0) {
                    Spacer(Modifier.width(5.dp))
                    Icon(
                        painterResource(R.drawable.ic_tomb),
                        contentDescription = null,
                        tint = CrimsonInk,
                        modifier = Modifier.size(11.dp)
                    )
                    Spacer(Modifier.width(2.dp))
                    Text(
                        text = deaths.toString(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = CrimsonInk
                    )
                }
            }
        }
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .toggleable(
                    value = killed,
                    role = Role.Checkbox,
                    onValueChange = { toggle() }
                )
                .semantics {
                    contentDescription = if (killed) {
                        "Mark ${boss.name} as not slain"
                    } else {
                        "Mark ${boss.name} as slain"
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(if (killed) CrimsonGrad else CardBrush, CircleShape)
                    .border(1.dp, if (killed) CrimsonHi else GoldLine, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painterResource(if (killed) R.drawable.ic_dmg_slash else R.drawable.ic_sword),
                    contentDescription = null,
                    tint = if (killed) Color(0xFFFFE6E0) else Ash,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
private fun BossGalleryTile(
    boss: Boss,
    regionName: String,
    killed: Boolean,
    selected: Boolean,
    deaths: Int,
    onOpen: () -> Unit,
    onToggleKilled: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hapticsOn = LocalHapticsEnabled.current
    val haptic = LocalHapticFeedback.current
    val slash = rememberSlainSlash(killed, LocalMotionEnabled.current)
    val toggle: () -> Unit = {
        if (hapticsOn) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        onToggleKilled()
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .panel(
                shape = RoundedCornerShape(9.dp),
                selected = selected,
                borderColor = if (selected) Gold else if (killed) Crimson.copy(alpha = 0.42f) else LineSoft
            )
            .clickable(onClickLabel = "Open dossier", onClick = onOpen)
    ) {
        Box(Modifier.fillMaxWidth().aspectRatio(16f / 10f)) {
            AssetImage(
                path = "bosses/${boss.id}.webp",
                contentDescription = "Artwork of ${boss.name}",
                modifier = Modifier.fillMaxSize(),
                alpha = if (killed) 0.55f else 1f
            )
            Row(
                modifier = Modifier.align(Alignment.TopStart).padding(5.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (boss.isMain) {
                    TagBadge(
                        text = "Main",
                        contentColor = Ink,
                        background = Gold,
                        borderColor = GoldHi
                    )
                }
                if (boss.isDlc) TagBadge("DLC")
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(48.dp)
                    .clip(CircleShape)
                    .toggleable(
                        value = killed,
                        role = Role.Checkbox,
                        onValueChange = { toggle() }
                    )
                    .semantics {
                        contentDescription = if (killed) {
                            "Mark ${boss.name} as not slain"
                        } else {
                            "Mark ${boss.name} as slain"
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(
                            if (killed) CrimsonGrad
                            else Brush.verticalGradient(
                                listOf(Color(0xCC080605), Color(0xCC080605))
                            ),
                            CircleShape
                        )
                        .border(1.dp, if (killed) CrimsonHi else GoldLine, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painterResource(if (killed) R.drawable.ic_dmg_slash else R.drawable.ic_sword),
                        contentDescription = null,
                        tint = if (killed) Color(0xFFFFE6E0) else OnMedia,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
        Column(Modifier.padding(horizontal = 8.dp, vertical = 7.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = boss.name,
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 12.5.sp, lineHeight = 16.sp),
                    color = if (killed) BoneDim else Bone,
                    maxLines = 2,
                    minLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .slainSlash(progress = slash, visible = killed)
                )
                if (killed) {
                    TagBadge(
                        text = "Slain",
                        contentColor = CrimsonInk,
                        background = CrimsonSoft,
                        borderColor = Crimson.copy(alpha = 0.55f)
                    )
                }
            }
            Spacer(Modifier.height(3.dp))
            Text(
                text = "${boss.location} · $regionName",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Normal,
                    letterSpacing = 0.1.sp
                ),
                color = Ash,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(5.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                DifficultyPips(boss.diff, skullSize = 9.dp)
                Spacer(Modifier.weight(1f))
                if (deaths > 0) {
                    Icon(
                        painterResource(R.drawable.ic_tomb),
                        contentDescription = null,
                        tint = CrimsonInk,
                        modifier = Modifier.size(10.dp)
                    )
                    Spacer(Modifier.width(2.dp))
                    Text(
                        text = deaths.toString(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = CrimsonInk
                    )
                } else if (boss.runes != null && boss.runes > 0) {
                    Icon(
                        painterResource(R.drawable.ic_hunt),
                        contentDescription = null,
                        tint = Gold,
                        modifier = Modifier.size(10.dp)
                    )
                    Spacer(Modifier.width(2.dp))
                    Text(
                        text = formatNumber(boss.runes),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = GoldHi,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
