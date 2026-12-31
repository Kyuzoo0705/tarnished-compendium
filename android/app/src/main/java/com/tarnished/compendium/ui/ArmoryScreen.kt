package com.tarnished.compendium.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tarnished.compendium.CompendiumViewModel
import com.tarnished.compendium.R
import com.tarnished.compendium.UiState
import com.tarnished.compendium.data.Armory
import com.tarnished.compendium.data.CompendiumData
import com.tarnished.compendium.data.GearItem
import com.tarnished.compendium.domain.ArmorGroups
import com.tarnished.compendium.domain.ArmorSetGroup
import com.tarnished.compendium.domain.ArmoryFilters
import com.tarnished.compendium.domain.HuntRules
import com.tarnished.compendium.domain.Page
import com.tarnished.compendium.domain.formatStat
import kotlin.math.roundToInt

private val ATTACK_LABELS = listOf("Physical", "Magic", "Fire", "Lightning", "Holy", "Critical")
private val DEFENSE_LABELS = listOf("Physical", "Magic", "Fire", "Lightning", "Holy", "Guard Boost")
private val NEGATION_LABELS = listOf(
    "Physical", "VS Strike", "VS Slash", "VS Pierce", "Magic", "Fire", "Lightning", "Holy"
)
private val RESIST_LABELS = listOf("Immunity", "Robustness", "Focus", "Vitality", "Sleep", "Madness")

private val KIND_LABELS = mapOf(
    "weapons" to "Weapons",
    "shields" to "Shields",
    "armors" to "Armor",
    "talismans" to "Talismans",
    "ashes" to "Ashes",
    "spells" to "Spells",
    "goods" to "Goods",
    "spirits" to "Spirits",
    "runes" to "Great Runes",
    "classes" to "Classes"
)

private val KIND_ICONS = mapOf(
    "weapons" to R.drawable.ic_sword,
    "shields" to R.drawable.ic_shield,
    "armors" to R.drawable.ic_helm,
    "talismans" to R.drawable.ic_talisman,
    "ashes" to R.drawable.ic_armory,
    "spells" to R.drawable.ic_staff,
    "goods" to R.drawable.ic_flask,
    "spirits" to R.drawable.ic_hunt,
    "runes" to R.drawable.ic_hunt,
    "classes" to R.drawable.ic_chest
)

private fun kindLabel(kind: String): String = KIND_LABELS[kind] ?: "Weapons"

private fun itemKindLabel(item: GearItem): String = when (item.kind) {
    "weapons" -> "Weapon"
    "shields" -> "Shield"
    "armors" -> "Armor"
    "talismans" -> "Talisman"
    "ashes" -> "Ash of War"
    "spells" -> "Spell"
    "goods" -> "Item"
    "spirits" -> "Spirit Ash"
    "runes" -> "Great Rune"
    "classes" -> "Starting Class"
    else -> "Item"
}

private fun itemMeta(item: GearItem): String = buildString {
    append(item.category)
    if (item.weight > 0) {
        append(" · Weight ")
        append(formatStat(item.weight))
    }
    if (item.kind == "armors" && item.armorSet.isNotBlank()) {
        append(" · ")
        append(item.armorSet)
    }
}

@Composable
fun ArmoryScreen(
    data: CompendiumData,
    state: UiState,
    vm: CompendiumViewModel,
    dualPane: Boolean,
    modifier: Modifier = Modifier
) {
    val armory = data.armory
    val kind = state.armKind
    val categories = remember(armory, kind) { armory.categories(kind) }
    val items = remember(armory, kind) { armory.items(kind) }
    val filtered = remember(
        items, state.armQuery, state.armCat, state.armDlc, state.armScaling,
        state.armReqAttr, state.armReqMin, state.armStatus, state.armWeight,
        state.armFavouritesOnly, state.favourites, state.armLoadoutId, state.loadouts
    ) {
        val loadoutItems: Set<String>? = if (state.armLoadoutId == "all") {
            null
        } else {
            state.loadouts.firstOrNull { it.id == state.armLoadoutId }?.itemIds?.toSet() ?: emptySet()
        }
        ArmoryFilters.apply(
            items = items,
            query = state.armQuery,
            category = state.armCat,
            dlc = state.armDlc,
            scaling = state.armScaling,
            reqAttr = state.armReqAttr,
            reqMin = state.armReqMin,
            status = state.armStatus,
            weightBand = state.armWeight,
            favouritesOnly = state.armFavouritesOnly,
            favourites = state.favourites,
            loadoutItems = loadoutItems
        )
    }
    val showingSets = kind == "armors" && state.armorView != "pieces"
    val setGroups = remember(filtered, showingSets) {
        if (showingSets) ArmorGroups.group(filtered) else emptyList()
    }
    val itemPage = remember(filtered, state.armPage, state.armPageSize, showingSets) {
        if (showingSets) null else HuntRules.paginate(filtered, state.armPage, state.armPageSize)
    }
    val setPage = remember(setGroups, state.armPage, state.armPageSize, showingSets) {
        if (showingSets) HuntRules.paginate(setGroups, state.armPage, state.armPageSize) else null
    }
    val selected = state.selectedItemId?.let { data.gearById[it] }
    var pickerItemId by remember { mutableStateOf<String?>(null) }
    val surfaceModifier = modifier.fillMaxSize().armoryBackdrop()

    if (dualPane) {
        Row(modifier = surfaceModifier) {
            ArmoryListPane(
                armory = armory,
                state = state,
                vm = vm,
                categories = categories,
                filteredCount = filtered.size,
                kindTotal = items.size,
                showingSets = showingSets,
                itemPage = itemPage,
                setPage = setPage,
                dualPane = true,
                modifier = Modifier.weight(0.54f).fillMaxHeight()
            )
            Box(Modifier.width(1.dp).fillMaxHeight().background(LineSoft))
            if (selected != null) {
                GearDetail(
                    item = selected,
                    isFavourite = selected.id in state.favourites,
                    onToggleFavourite = { vm.toggleFavourite(selected.id) },
                    onAddToLoadout = { pickerItemId = selected.id },
                    modifier = Modifier
                        .weight(0.46f)
                        .fillMaxHeight()
                        .padding(horizontal = 16.dp)
                )
            } else {
                EmptyDetail(
                    title = "Choose equipment",
                    body = "Select an armament, shield or armor piece to inspect its lore, stats and acquisition.",
                    modifier = Modifier.weight(0.46f)
                )
            }
        }
    } else {
        ArmoryListPane(
            armory = armory,
            state = state,
            vm = vm,
            categories = categories,
            filteredCount = filtered.size,
            kindTotal = items.size,
            showingSets = showingSets,
            itemPage = itemPage,
            setPage = setPage,
            dualPane = false,
            modifier = surfaceModifier
        )
    }

    val pickerItem = pickerItemId?.let { data.gearById[it] }
    if (pickerItem != null) {
        LoadoutPickerDialog(
            item = pickerItem,
            state = state,
            vm = vm,
            onDismiss = { pickerItemId = null }
        )
    }
}

@Composable
private fun ArmoryListPane(
    armory: Armory,
    state: UiState,
    vm: CompendiumViewModel,
    categories: List<String>,
    filteredCount: Int,
    kindTotal: Int,
    showingSets: Boolean,
    itemPage: Page<GearItem>?,
    setPage: Page<ArmorSetGroup>?,
    dualPane: Boolean,
    modifier: Modifier = Modifier
) {
    val motion = LocalMotionEnabled.current
    val compact = LocalCompactMode.current
    var filtersOpen by rememberSaveable { mutableStateOf(false) }
    val hasFilters = state.armQuery.isNotBlank() || state.armCat != "all" ||
        state.armDlc != "all" || state.armScaling != "all" || state.armReqAttr != "all" ||
        state.armReqMin > 0 || state.armStatus != "all" || state.armWeight != "all" ||
        state.armFavouritesOnly || state.armLoadoutId != "all"
    val activeFilterCount = listOf(
        state.armQuery.isNotBlank(),
        state.armCat != "all",
        state.armDlc != "all",
        state.armScaling != "all",
        state.armReqAttr != "all" || state.armReqMin > 0,
        state.armStatus != "all",
        state.armWeight != "all",
        state.armFavouritesOnly,
        state.armLoadoutId != "all"
    ).count { it }
    val listResetKey = listOf<Any>(
        state.armPage, state.armPageSize, state.armQuery, state.armCat, state.armDlc,
        state.armScaling, state.armReqAttr, state.armReqMin, state.armStatus, state.armWeight,
        state.armFavouritesOnly, state.armLoadoutId, state.armKind, state.armorView, state.armView
    )

    val catOptions = remember(categories) {
        listOf("all" to "All categories") + categories.map { it to it }
    }
    val originOptions = remember {
        listOf("all" to "All origins", "base" to "Base game", "dlc" to "Shadow of the Erdtree")
    }
    val scalingOptions = remember {
        listOf("all" to "Any scaling") + ArmoryFilters.SCALING_ATTRS.map { it to it }
    }
    val statusFilterOptions = remember {
        listOf("all" to "Any effect") + ArmoryFilters.STATUS_OPTIONS.map { it to it }
    }
    val reqAttrOptions = remember {
        listOf("all" to "Any attribute") + ArmoryFilters.SCALING_ATTRS.map { it to it }
    }
    val weightOptions = remember { ArmoryFilters.WEIGHT_BANDS }
    val loadoutOptions = remember(state.loadouts) {
        listOf("all" to "All items") + state.loadouts.map { it.id to "${it.name} (${it.itemIds.size})" }
    }
    val allSetsCount = remember(armory) {
        ArmorGroups.group(armory.armors).count { it.isSet }
    }
    val totalItems = itemPage?.totalItems ?: setPage?.totalItems ?: 0
    val empty = totalItems == 0

    Column(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp)
        ) {
            Spacer(Modifier.height(8.dp))
            ArmoryHero(
                kindName = kindLabel(state.armKind),
                kindTotal = kindTotal,
                filteredCount = filteredCount,
                hasFilters = hasFilters,
                favourites = state.favourites.size,
                loadouts = state.loadouts.size,
                compact = compact
            )
            Spacer(Modifier.height(10.dp))
            SearchField(
                value = state.armQuery,
                onValueChange = vm::setArmQuery,
                placeholder = if (showingSets) {
                    "Search armor sets, pieces, locations…"
                } else {
                    "Search ${kindLabel(state.armKind).lowercase()}, lore, location…"
                }
            )
            Spacer(Modifier.height(8.dp))
            ArmoryKindTabs(
                armory = armory,
                kind = state.armKind,
                onSelect = vm::setArmKind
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
                        Triple("grid", "Grid", R.drawable.ic_view_grid)
                    ),
                    selected = state.armView,
                    onSelect = vm::setArmView
                )
            }
            AnimatedVisibility(visible = filtersOpen) {
                Column(
                    modifier = Modifier.padding(top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DropdownChoice(
                            label = "Category",
                            options = catOptions,
                            selected = state.armCat,
                            onSelect = vm::setArmCat,
                            iconRes = R.drawable.ic_filter,
                            modifier = Modifier.weight(1f)
                        )
                        DropdownChoice(
                            label = "Origin",
                            options = originOptions,
                            selected = state.armDlc,
                            onSelect = vm::setArmDlc,
                            iconRes = R.drawable.ic_map,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DropdownChoice(
                            label = "Scaling",
                            options = scalingOptions,
                            selected = state.armScaling,
                            onSelect = vm::setArmScaling,
                            iconRes = R.drawable.ic_staff,
                            modifier = Modifier.weight(1f)
                        )
                        DropdownChoice(
                            label = "Status buildup",
                            options = statusFilterOptions,
                            selected = state.armStatus,
                            onSelect = vm::setArmStatus,
                            iconRes = R.drawable.ic_weak,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DropdownChoice(
                            label = "Requirement",
                            options = reqAttrOptions,
                            selected = state.armReqAttr,
                            onSelect = vm::setArmReqAttr,
                            iconRes = R.drawable.ic_sword,
                            modifier = Modifier.weight(1f)
                        )
                        DropdownChoice(
                            label = "Weight",
                            options = weightOptions,
                            selected = state.armWeight,
                            onSelect = vm::setArmWeight,
                            iconRes = R.drawable.ic_armory,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    ReqMinRow(
                        value = state.armReqMin,
                        onChange = vm::setArmReqMin
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DropdownChoice(
                            label = "Loadout",
                            options = loadoutOptions,
                            selected = state.armLoadoutId,
                            onSelect = vm::setArmLoadoutFilter,
                            iconRes = R.drawable.ic_armory,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    ChoiceChip(
                        label = "Favourites only (${state.favourites.size})",
                        selected = state.armFavouritesOnly,
                        onClick = { vm.setArmFavouritesOnly(!state.armFavouritesOnly) },
                        leading = {
                            Icon(
                                painter = painterResource(
                                    if (state.armFavouritesOnly) R.drawable.ic_star_filled else R.drawable.ic_star
                                ),
                                contentDescription = null,
                                tint = if (state.armFavouritesOnly) GoldInk else Gold,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    )
                }
            }
            if (state.armKind == "armors") {
                Spacer(Modifier.height(2.dp))
                FilterChipRow {
                    ChoiceChip(
                        label = "Armor sets ($allSetsCount)",
                        selected = state.armorView != "pieces",
                        onClick = { vm.setArmorView("sets") }
                    )
                    ChoiceChip(
                        label = "Individual pieces (${armory.armors.size})",
                        selected = state.armorView == "pieces",
                        onClick = { vm.setArmorView("pieces") }
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = when {
                        empty -> "NOTHING IN THE ARMORY MATCHES"
                        showingSets && setPage != null ->
                            "${setPage.fromItem}–${setPage.toItem} OF ${setPage.totalItems} SETS · $filteredCount PIECES"
                        itemPage != null -> "${itemPage.fromItem}–${itemPage.toItem} OF ${itemPage.totalItems} SHOWN"
                        else -> ""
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
                        onClick = vm::clearArmFilters,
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
                }
            }
        }

        if (empty) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                EmptyDetail(
                    title = if (showingSets) "No armor sets match" else "Nothing in the armory matches",
                    body = "Try a different name, category or origin."
                )
            }
        } else if (showingSets && setPage != null) {
            // Fresh list state per page/filter swap resets scroll before new items compose,
            // so animated items never inherit the old scroll offset or leave ghost layers.
            key(listResetKey) {
                if (state.armView == "grid") {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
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
                        gridItems(setPage.items, key = { "set-${it.name}" }) { group ->
                            ArmorSetTile(
                                group = group,
                                selectedId = if (dualPane) state.selectedItemId else null,
                                onPieceClick = { item ->
                                    if (dualPane) vm.selectItem(item.id) else vm.openItemOverlay(item.id)
                                }
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        state = rememberLazyListState(),
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentPadding = PaddingValues(
                            start = 14.dp,
                            end = 14.dp,
                            top = if (compact) 3.dp else 6.dp,
                            bottom = if (compact) 12.dp else 16.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 7.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        items(setPage.items, key = { "set-${it.name}" }) { group ->
                            val enterModifier = if (motion) {
                                Modifier.animateItem(
                                    fadeInSpec = tween(220),
                                    placementSpec = spring(dampingRatio = 0.8f, stiffness = 380f),
                                    fadeOutSpec = tween(150)
                                )
                            } else {
                                Modifier
                            }
                            ArmorSetCard(
                                group = group,
                                selectedId = if (dualPane) state.selectedItemId else null,
                                onPieceClick = { item ->
                                    if (dualPane) vm.selectItem(item.id) else vm.openItemOverlay(item.id)
                                },
                                modifier = Modifier.widthIn(max = 760.dp).then(enterModifier),
                                compact = state.armView == "list"
                            )
                        }
                    }
                }
            }
            PaginationBar(
                page = setPage,
                onPage = vm::setArmPage,
                onPageSize = vm::setArmPageSize
            )
        } else if (itemPage != null) {
            key(listResetKey) {
                when (state.armView) {
                    "list" -> LazyColumn(
                        state = rememberLazyListState(),
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentPadding = PaddingValues(
                            start = 14.dp,
                            end = 14.dp,
                            top = if (compact) 3.dp else 6.dp,
                            bottom = if (compact) 12.dp else 16.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 5.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        items(itemPage.items, key = { it.id }) { item ->
                            GearListRow(
                                item = item,
                                selected = dualPane && state.selectedItemId == item.id,
                                isFavourite = item.id in state.favourites,
                                onToggleFavourite = { vm.toggleFavourite(item.id) },
                                onClick = {
                                    if (dualPane) vm.selectItem(item.id) else vm.openItemOverlay(item.id)
                                },
                                modifier = Modifier.widthIn(max = 760.dp)
                            )
                        }
                    }
                    "grid" -> LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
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
                        gridItems(itemPage.items, key = { it.id }) { item ->
                            GearGridTile(
                                item = item,
                                selected = dualPane && state.selectedItemId == item.id,
                                onClick = {
                                    if (dualPane) vm.selectItem(item.id) else vm.openItemOverlay(item.id)
                                }
                            )
                        }
                    }
                    else -> LazyColumn(
                        state = rememberLazyListState(),
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentPadding = PaddingValues(
                            start = 14.dp,
                            end = 14.dp,
                            top = if (compact) 3.dp else 6.dp,
                            bottom = if (compact) 12.dp else 16.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 7.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        items(itemPage.items, key = { it.id }) { item ->
                            val enterModifier = if (motion) {
                                Modifier.animateItem(
                                    fadeInSpec = tween(220),
                                    placementSpec = spring(dampingRatio = 0.8f, stiffness = 380f),
                                    fadeOutSpec = tween(150)
                                )
                            } else {
                                Modifier
                            }
                            GearCard(
                                item = item,
                                selected = dualPane && state.selectedItemId == item.id,
                                isFavourite = item.id in state.favourites,
                                onToggleFavourite = { vm.toggleFavourite(item.id) },
                                onClick = {
                                    if (dualPane) vm.selectItem(item.id) else vm.openItemOverlay(item.id)
                                },
                                modifier = Modifier.widthIn(max = 760.dp).then(enterModifier)
                            )
                        }
                    }
                }
            }
            PaginationBar(
                page = itemPage,
                onPage = vm::setArmPage,
                onPageSize = vm::setArmPageSize
            )
        }
    }
}

@Composable
private fun ArmoryHero(
    kindName: String,
    kindTotal: Int,
    filteredCount: Int,
    hasFilters: Boolean,
    favourites: Int,
    loadouts: Int,
    compact: Boolean
) {
    val shape = RoundedCornerShape(16.dp)
    val motion = LocalMotionEnabled.current
    val glint = if (motion) {
        val transition = rememberInfiniteTransition(label = "armoryHeroGlint")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(5600, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "armoryHeroGlintValue"
        )
        value
    } else {
        0.35f
    }
    val fraction = if (kindTotal > 0) filteredCount.toFloat() / kindTotal else 0f
    val percent = (fraction.coerceIn(0f, 1f) * 100f).roundToInt()
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .panel(
                shape = shape,
                background = Brush.linearGradient(listOf(PanelTop, Umber, Panel)),
                borderColor = Gold.copy(alpha = 0.34f)
            )
            .drawBehind {
                val w = size.width
                val h = size.height
                val hair = 1.dp.toPx()
                val center = Offset(w * 0.90f, h * 0.10f)
                drawCircle(
                    color = Gold.copy(alpha = 0.10f),
                    radius = h * 0.95f,
                    center = center,
                    style = Stroke(hair)
                )
                drawCircle(
                    color = Gold.copy(alpha = 0.07f),
                    radius = h * 0.66f,
                    center = center,
                    style = Stroke(hair)
                )
                drawCircle(
                    color = GoldHi.copy(alpha = 0.10f),
                    radius = h * 0.38f,
                    center = center,
                    style = Stroke(hair)
                )
                drawLine(
                    color = Gold.copy(alpha = 0.08f),
                    start = Offset(0f, h),
                    end = Offset(w * 0.58f, 0f),
                    strokeWidth = hair
                )
                drawLine(
                    color = Gold.copy(alpha = 0.06f),
                    start = Offset(w * 0.34f, 0f),
                    end = Offset(w * 0.92f, h),
                    strokeWidth = hair
                )
                drawLine(
                    brush = Brush.horizontalGradient(
                        listOf(Color.Transparent, GoldHi.copy(alpha = 0.72f), Color.Transparent)
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(w, 0f),
                    strokeWidth = hair
                )
                if (motion) {
                    val span = w * 0.34f
                    val x = -span + (w + span) * glint
                    drawLine(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                GoldHi.copy(alpha = 0.55f),
                                Color.Transparent
                            ),
                            startX = x,
                            endX = x + span
                        ),
                        start = Offset(x, 1.5.dp.toPx()),
                        end = Offset(x + span, 1.5.dp.toPx()),
                        strokeWidth = 2.dp.toPx()
                    )
                }
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(if (compact) 10.dp else 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 14.dp)
        ) {
            GraceRingGauge(
                progress = fraction,
                percent = percent,
                gaugeSize = if (compact) 76.dp else 92.dp,
                compact = compact,
                sublabel = "SHOWN"
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_armory),
                        contentDescription = null,
                        tint = Gold,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = "THE ARSENAL",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 8.sp,
                            lineHeight = 11.sp,
                            letterSpacing = 1.6.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = Gold,
                        maxLines = 1
                    )
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    text = kindName,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = Cinzel,
                        fontSize = if (compact) 18.sp else 22.sp,
                        lineHeight = if (compact) 21.sp else 25.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = GoldHi,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = when {
                        kindTotal == 0 -> "Nothing catalogued yet."
                        hasFilters -> "$filteredCount of $kindTotal ${kindName.lowercase()} match your filters."
                        else -> "$kindTotal ${kindName.lowercase()} catalogued in the vault, ready to compare."
                    },
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = if (compact) 10.5.sp else 11.5.sp,
                        lineHeight = if (compact) 14.sp else 15.5.sp
                    ),
                    color = BoneDim,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(if (compact) 4.dp else 6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    ArmoryHeroMeta(iconRes = R.drawable.ic_star, text = "$favourites favourites")
                    Box(
                        Modifier
                            .size(3.dp)
                            .clip(CircleShape)
                            .background(GoldLine)
                    )
                    ArmoryHeroMeta(iconRes = R.drawable.ic_armory, text = "$loadouts loadouts")
                }
            }
        }
    }
}

@Composable
private fun ArmoryHeroMeta(iconRes: Int, text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = Gold,
            modifier = Modifier.size(10.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 9.sp,
                letterSpacing = 0.4.sp
            ),
            color = Ash,
            maxLines = 1
        )
    }
}

@Composable
private fun ArmoryKindTabs(
    armory: Armory,
    kind: String,
    onSelect: (String) -> Unit
) {
    val shape = RoundedCornerShape(12.dp)
    val tabs = Armory.KINDS.map { value ->
        Triple(value, kindLabel(value) to armory.items(value).size, KIND_ICONS[value] ?: R.drawable.ic_armory)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .panel(shape = shape)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        tabs.forEach { (value, labelCount, iconRes) ->
            val isSelected = value == kind
            val itemShape = RoundedCornerShape(9.dp)
            Row(
                modifier = Modifier
                    .widthIn(min = 82.dp)
                    .height(48.dp)
                    .clip(itemShape)
                    .then(
                        if (isSelected) {
                            Modifier
                                .background(GoldGradSoft, itemShape)
                                .border(1.dp, GoldLine, itemShape)
                        } else {
                            Modifier
                        }
                    )
                    .semantics {
                        selected = isSelected
                        role = Role.Tab
                    }
                    .clickable(onClickLabel = "Show ${labelCount.first.lowercase()}") { onSelect(value) }
                    .padding(horizontal = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    tint = if (isSelected) GoldHi else Ash,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(Modifier.width(5.dp))
                Column {
                    Text(
                        text = labelCount.first,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 10.5.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            letterSpacing = 0.1.sp
                        ),
                        color = if (isSelected) GoldHi else BoneDim,
                        maxLines = 1
                    )
                    Text(
                        text = "${labelCount.second}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 8.sp,
                            letterSpacing = 0.2.sp,
                            fontWeight = FontWeight.Normal
                        ),
                        color = Ash,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun ArmorSetCard(
    group: ArmorSetGroup,
    selectedId: String?,
    onPieceClick: (GearItem) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    var expanded by rememberSaveable(group.name) { mutableStateOf(false) }
    val motion = LocalMotionEnabled.current
    val chevron by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(if (motion) 200 else 0),
        label = "setChevron"
    )
    val shape = RoundedCornerShape(12.dp)
    val tileShape = RoundedCornerShape(10.dp)
    val dlc = group.pieces.any { it.dlc }
    val totalWeight = group.pieces.sumOf { it.weight }
    val pieceSummary = group.pieces.joinToString(" · ") { it.category }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .panel(
                shape = shape,
                selected = expanded,
                background = if (expanded) {
                    Brush.verticalGradient(listOf(PanelTop, Panel))
                } else {
                    CardBrush
                }
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    onClickLabel = if (expanded) "Collapse ${group.name}" else "Expand ${group.name}"
                ) { expanded = !expanded }
                .padding(
                    start = 12.dp,
                    end = 10.dp,
                    top = if (compact) 8.dp else 12.dp,
                    bottom = if (compact) 8.dp else 12.dp
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            GearIcon(
                item = group.pieces.first(),
                size = if (compact) 40.dp else 48.dp,
                shape = tileShape,
                selected = expanded
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = group.name,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontSize = if (compact) 13.5.sp else 14.5.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = if (expanded) GoldHi else Bone,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (dlc) TagBadge("DLC")
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    text = if (group.isSet) {
                        if (compact) {
                            "${group.pieces.size} pieces · ${formatStat(totalWeight)} weight"
                        } else {
                            pieceSummary
                        }
                    } else {
                        "${group.pieces.size} pieces outside a set"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Normal,
                        letterSpacing = 0.1.sp
                    ),
                    color = BoneDim,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!compact) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "${group.pieces.size} pieces · ${formatStat(totalWeight)} total weight",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            letterSpacing = 0.3.sp
                        ),
                        color = if (expanded) Gold else Ash,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(if (expanded) GoldSoft else Panel, CircleShape)
                    .border(1.dp, if (expanded) Gold else GoldLine, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_chev_down),
                    contentDescription = null,
                    tint = if (expanded) GoldHi else BoneDim,
                    modifier = Modifier
                        .size(16.dp)
                        .graphicsLayer { rotationZ = chevron }
                )
            }
        }
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(tween(if (motion) 260 else 0)) +
                fadeIn(tween(if (motion) 180 else 0)),
            exit = shrinkVertically(tween(if (motion) 220 else 0)) +
                fadeOut(tween(if (motion) 140 else 0))
        ) {
            Column {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color.Transparent, GoldLine, Color.Transparent)
                            )
                        )
                )
                Column(Modifier.padding(vertical = 2.dp)) {
                    group.pieces.forEachIndexed { index, piece ->
                        val stagger by animateFloatAsState(
                            targetValue = if (expanded) 1f else 0f,
                            animationSpec = tween(
                                durationMillis = if (motion) 260 else 0,
                                delayMillis = if (motion && expanded) index * 40 else 0
                            ),
                            label = "setPieceStagger"
                        )
                        if (index > 0) {
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(start = 62.dp)
                                    .height(1.dp)
                                    .background(LineSoft.copy(alpha = 0.7f))
                            )
                        }
                        ArmorPieceRow(
                            piece = piece,
                            selected = piece.id == selectedId,
                            onClick = { onPieceClick(piece) },
                            modifier = Modifier.graphicsLayer {
                                alpha = stagger
                                translationY = (1f - stagger) * 8.dp.toPx()
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ArmorSetTile(
    group: ArmorSetGroup,
    selectedId: String?,
    onPieceClick: (GearItem) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by rememberSaveable(group.name) { mutableStateOf(false) }
    val motion = LocalMotionEnabled.current
    val chevron by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(if (motion) 200 else 0),
        label = "setTileChevron"
    )
    val shape = RoundedCornerShape(12.dp)
    val dlc = group.pieces.any { it.dlc }
    val totalWeight = group.pieces.sumOf { it.weight }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .panel(
                shape = shape,
                selected = expanded,
                background = if (expanded) {
                    Brush.verticalGradient(listOf(PanelTop, Panel))
                } else {
                    CardBrush
                }
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    onClickLabel = if (expanded) "Collapse ${group.name}" else "Expand ${group.name}"
                ) { expanded = !expanded }
                .padding(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GearIcon(
                    item = group.pieces.first(),
                    size = 40.dp,
                    shape = RoundedCornerShape(9.dp),
                    selected = expanded
                )
                Spacer(Modifier.weight(1f))
                Icon(
                    painter = painterResource(R.drawable.ic_chev_down),
                    contentDescription = null,
                    tint = if (expanded) GoldHi else Ash,
                    modifier = Modifier
                        .size(15.dp)
                        .graphicsLayer { rotationZ = chevron }
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = group.name,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = 13.sp,
                        lineHeight = 17.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = if (expanded) GoldHi else Bone,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (dlc) TagBadge("DLC")
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = if (group.isSet) {
                    "${group.pieces.size} pieces · ${formatStat(totalWeight)} weight"
                } else {
                    "${group.pieces.size} pieces outside a set"
                },
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Normal,
                    letterSpacing = 0.1.sp
                ),
                color = Ash,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(tween(if (motion) 260 else 0)) +
                fadeIn(tween(if (motion) 180 else 0)),
            exit = shrinkVertically(tween(if (motion) 220 else 0)) +
                fadeOut(tween(if (motion) 140 else 0))
        ) {
            Column {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color.Transparent, GoldLine, Color.Transparent)
                            )
                        )
                )
                group.pieces.forEachIndexed { index, piece ->
                    val stagger by animateFloatAsState(
                        targetValue = if (expanded) 1f else 0f,
                        animationSpec = tween(
                            durationMillis = if (motion) 260 else 0,
                            delayMillis = if (motion && expanded) index * 40 else 0
                        ),
                        label = "setTilePieceStagger"
                    )
                    if (index > 0) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp)
                                .height(1.dp)
                                .background(LineSoft.copy(alpha = 0.7f))
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                alpha = stagger
                                translationY = (1f - stagger) * 8.dp.toPx()
                            }
                            .heightIn(min = 48.dp)
                            .background(
                                if (piece.id == selectedId) GoldSoft.copy(alpha = 0.55f)
                                else androidx.compose.ui.graphics.Color.Transparent
                            )
                            .clickable(onClickLabel = "View ${piece.name} details") {
                                onPieceClick(piece)
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        GearIcon(
                            item = piece,
                            size = 26.dp,
                            shape = RoundedCornerShape(5.dp)
                        )
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = piece.name,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = Bone,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${piece.category} · ${formatStat(piece.weight)}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Normal
                                ),
                                color = Ash,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            painter = painterResource(R.drawable.ic_chev_right),
                            contentDescription = null,
                            tint = AshDim,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ArmorPieceRow(
    piece: GearItem,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .background(if (selected) GoldSoft.copy(alpha = 0.55f) else androidx.compose.ui.graphics.Color.Transparent)
            .clickable(onClickLabel = "View ${piece.name} details", onClick = onClick)
            .padding(start = 14.dp, end = 10.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        GearIcon(
            item = piece,
            size = 34.dp,
            shape = RoundedCornerShape(6.dp),
            selected = selected
        )
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = piece.name,
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.sp, lineHeight = 17.sp),
                    color = Bone,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (piece.dlc) TagBadge("DLC")
            }
            Spacer(Modifier.height(1.dp))
            Text(
                text = "${piece.category} · Weight ${formatStat(piece.weight)} · ${gearSummary(piece)}",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Normal,
                    letterSpacing = 0.1.sp
                ),
                color = Ash,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            painter = painterResource(R.drawable.ic_chev_right),
            contentDescription = null,
            tint = AshDim,
            modifier = Modifier.size(14.dp)
        )
    }
}

@Composable
private fun GearCard(
    item: GearItem,
    selected: Boolean,
    isFavourite: Boolean,
    onToggleFavourite: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .panel(shape = shape, selected = selected)
            .clickable(onClickLabel = "View details", onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 72.dp)
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            GearIcon(
                item = item,
                size = 48.dp,
                shape = RoundedCornerShape(9.dp),
                selected = selected
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.5.sp),
                        color = Bone,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (item.dlc) TagBadge("DLC")
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    text = itemMeta(item),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.5.sp,
                        letterSpacing = 0.2.sp,
                        fontWeight = FontWeight.Normal
                    ),
                    color = Ash,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = gearSummary(item),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                    color = GoldHi,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (item.passive.isNotBlank()) {
                    Spacer(Modifier.height(3.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_weak),
                            contentDescription = null,
                            tint = Gold,
                            modifier = Modifier.size(11.dp)
                        )
                        Text(
                            text = "Passive · ${item.passive}",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 11.sp,
                                lineHeight = 15.sp
                            ),
                            color = Parch,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                FavouriteIconButton(
                    isFavourite = isFavourite,
                    onToggle = onToggleFavourite
                )
                Icon(
                    painter = painterResource(R.drawable.ic_chev_right),
                    contentDescription = null,
                    tint = AshDim,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun GearListRow(
    item: GearItem,
    selected: Boolean,
    isFavourite: Boolean,
    onToggleFavourite: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(8.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .panel(shape = shape, selected = selected)
            .heightIn(min = 60.dp)
            .clickable(onClickLabel = "View details", onClick = onClick)
            .padding(start = 8.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        GearIcon(
            item = item,
            size = 42.dp,
            shape = RoundedCornerShape(7.dp),
            selected = selected
        )
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.5.sp, lineHeight = 17.sp),
                    color = Bone,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (item.dlc) TagBadge("DLC")
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = itemMeta(item) + " · " + gearSummary(item),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Normal,
                    letterSpacing = 0.1.sp
                ),
                color = Ash,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (item.passive.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_weak),
                        contentDescription = null,
                        tint = Gold,
                        modifier = Modifier.size(10.dp)
                    )
                    Text(
                        text = "Passive · ${item.passive}",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 10.5.sp,
                            lineHeight = 14.sp
                        ),
                        color = Parch,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        FavouriteIconButton(
            isFavourite = isFavourite,
            onToggle = onToggleFavourite
        )
        Icon(
            painter = painterResource(R.drawable.ic_chev_right),
            contentDescription = null,
            tint = AshDim,
            modifier = Modifier.size(15.dp)
        )
    }
}

@Composable
private fun FavouriteIconButton(
    isFavourite: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    IconButton(
        onClick = onToggle,
        modifier = modifier.size(40.dp)
    ) {
        Icon(
            painter = painterResource(if (isFavourite) R.drawable.ic_star_filled else R.drawable.ic_star),
            contentDescription = if (isFavourite) "Remove from favourites" else "Add to favourites",
            tint = if (isFavourite) Gold else Ash,
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun GearGridTile(
    item: GearItem,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .panel(shape = RoundedCornerShape(9.dp), selected = selected)
            .clickable(onClickLabel = "View details", onClick = onClick)
            .padding(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GearIcon(
                item = item,
                size = 44.dp,
                shape = RoundedCornerShape(8.dp),
                selected = selected
            )
            Column(Modifier.weight(1f)) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.sp, lineHeight = 17.sp),
                    color = Bone,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = if (item.kind == "armors" && item.armorSet.isNotBlank()) {
                        item.armorSet
                    } else if (item.weight > 0) {
                        "${item.category} · ${formatStat(item.weight)}"
                    } else {
                        item.category
                    },
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Normal,
                        letterSpacing = 0.1.sp
                    ),
                    color = Ash,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (item.dlc) TagBadge("DLC")
        }
        Spacer(Modifier.height(7.dp))
        Text(
            text = gearSummary(item),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = GoldHi,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        if (item.passive.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_weak),
                    contentDescription = null,
                    tint = Gold,
                    modifier = Modifier.padding(top = 1.dp).size(10.dp)
                )
                Text(
                    text = item.passive,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 10.sp,
                        lineHeight = 14.sp
                    ),
                    color = Parch,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private fun gearSummary(item: GearItem): String = when (item.kind) {
    "shields" -> {
        val phys = item.defense.getOrNull(0)
        val boost = item.defense.getOrNull(5)
        buildString {
            if (phys != null) append("Guard ${formatStat(phys)}")
            if (boost != null) append(" · Boost ${formatStat(boost)}")
            if (item.scaling.isNotEmpty()) {
                append(" · ")
                append(item.scaling.joinToString(" ") { it.first + " " + it.second })
            }
        }.ifBlank { item.facts.take(2).joinToString(" · ") { "${it.first} ${it.second}" } }
    }
    "armors" -> {
        val physical = item.negation.getOrNull(0)
        buildString {
            if (item.armorSet.isNotBlank()) append(item.armorSet)
            if (physical != null) {
                if (isNotEmpty()) append(" · ")
                append("Negation ${formatStat(physical)}")
            }
        }.ifBlank { "Armor" }
    }
    "talismans" -> item.passive.ifBlank { "Talisman" }
    "weapons" -> {
        val phys = item.attack.getOrNull(0)
        buildString {
            if (phys != null) append("Attack ${formatStat(phys)}")
            if (item.scaling.isNotEmpty()) {
                append(" · ")
                append(item.scaling.joinToString(" ") { it.first + " " + it.second })
            }
        }.ifBlank { item.facts.take(2).joinToString(" · ") { "${it.first} ${it.second}" } }
    }
    else -> item.passive.ifBlank {
        item.facts.take(2).joinToString(" · ") { "${it.first} ${it.second}" }
    }.ifBlank {
        item.description.lineSequence().firstOrNull()?.take(80) ?: item.category
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GearDetail(
    item: GearItem,
    modifier: Modifier = Modifier,
    isFavourite: Boolean = false,
    onToggleFavourite: (() -> Unit)? = null,
    onAddToLoadout: (() -> Unit)? = null
) {
    val scroll = rememberScrollState()
    LaunchedEffect(item.id) { scroll.scrollTo(0) }
    Column(
        modifier = modifier
            .verticalScroll(scroll)
            .padding(bottom = 32.dp)
    ) {
        Spacer(Modifier.height(14.dp))
        Box(Modifier.fillMaxWidth().panel(shape = RoundedCornerShape(12.dp))) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    GearIcon(
                        item = item,
                        size = 72.dp,
                        shape = RoundedCornerShape(10.dp),
                        selected = true
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        SectionLabel("${itemKindLabel(item)} · ${item.category}")
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = item.name,
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = Fell,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 24.sp,
                                lineHeight = 28.sp
                            ),
                            color = Bone
                        )
                        if (item.armorSet.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Part of ${item.armorSet}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = Gold
                            )
                        }
                    }
                    if (item.dlc) TagBadge("DLC")
                }
                Spacer(Modifier.height(12.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (item.weight > 0) {
                        MetaPill("Weight", formatStat(item.weight), R.drawable.ic_armory)
                    }
                    if (item.requirements.isNotEmpty()) {
                        MetaPill("Highest req.", item.requirements.maxOf { it.second }.toString(), R.drawable.ic_sword)
                    }
                    if (item.scaling.isNotEmpty()) {
                        MetaPill("Scaling", item.scaling.joinToString(" ") { it.first }, R.drawable.ic_staff)
                    }
                    if (item.armorSet.isNotBlank()) {
                        MetaPill("Armor set", item.armorSet, R.drawable.ic_chest)
                    }
                }
                if (onToggleFavourite != null || onAddToLoadout != null) {
                    Spacer(Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (onToggleFavourite != null) {
                            ChoiceChip(
                                label = if (isFavourite) "Favourited" else "Favourite",
                                selected = isFavourite,
                                onClick = onToggleFavourite,
                                leading = {
                                    Icon(
                                        painter = painterResource(
                                            if (isFavourite) R.drawable.ic_star_filled else R.drawable.ic_star
                                        ),
                                        contentDescription = null,
                                        tint = if (isFavourite) GoldInk else Gold,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            )
                        }
                        if (onAddToLoadout != null) {
                            ChoiceChip(
                                label = "Add to loadout",
                                selected = false,
                                onClick = onAddToLoadout,
                                leading = {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_plus),
                                        contentDescription = null,
                                        tint = Gold,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }

        if (item.description.isNotBlank()) {
            Spacer(Modifier.height(14.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(Modifier.width(18.dp).height(1.dp).background(Gold))
                SectionLabel("Description")
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = item.description,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontFamily = Fell,
                    fontSize = 15.sp,
                    lineHeight = 22.sp
                ),
                color = Parch
            )
        }

        if (item.lore.isNotBlank() && item.lore != item.description) {
            Spacer(Modifier.height(14.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(Modifier.width(18.dp).height(1.dp).background(Gold))
                SectionLabel("Lore")
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = item.lore,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontFamily = FellItalic,
                    fontSize = 15.sp,
                    lineHeight = 22.sp
                ),
                color = Parch
            )
        }

        Spacer(Modifier.height(14.dp))
        when (item.kind) {
            "shields" -> {
                if (item.attack.isNotEmpty()) {
                    StatCard("Attack power", item.attack, ATTACK_LABELS)
                    Spacer(Modifier.height(10.dp))
                }
                if (item.defense.isNotEmpty()) {
                    StatCard("Guard defense", item.defense, DEFENSE_LABELS)
                }
            }
            "armors" -> {
                if (item.negation.isNotEmpty()) {
                    StatCard("Damage negation", item.negation, NEGATION_LABELS)
                    Spacer(Modifier.height(10.dp))
                }
                if (item.resistances.isNotEmpty()) {
                    StatCard("Resistance", item.resistances, RESIST_LABELS)
                }
            }
            "talismans" -> {
                val effect = item.passive.ifBlank { item.description }
                if (effect.isNotBlank()) {
                    GearInfoCard("Talisman effect", effect, R.drawable.ic_talisman)
                }
                if (item.location.isNotBlank()) {
                    Spacer(Modifier.height(10.dp))
                    GearInfoCard("Where to find", item.location, R.drawable.ic_pin)
                }
            }
            else -> {
                if (item.attack.isNotEmpty()) {
                    StatCard("Attack power", item.attack, ATTACK_LABELS)
                }
            }
        }

        if (item.scaling.isNotEmpty() || item.requirements.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Box(Modifier.fillMaxWidth().panel(shape = RoundedCornerShape(10.dp))) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (item.scaling.isNotEmpty()) {
                        Column {
                            SectionLabel("Attribute scaling")
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = item.scaling.joinToString("   ") { "${it.first}  ${it.second}" },
                                style = MaterialTheme.typography.bodyLarge,
                                color = GoldHi
                            )
                        }
                    }
                    if (item.requirements.isNotEmpty()) {
                        if (item.scaling.isNotEmpty()) {
                            Box(Modifier.fillMaxWidth().height(1.dp).background(LineSoft))
                        }
                        Column {
                            SectionLabel("Requirements", color = Ash)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = item.requirements.joinToString("   ") { "${it.first}  ${it.second}" },
                                style = MaterialTheme.typography.bodyLarge,
                                color = Bone
                            )
                        }
                    }
                }
            }
        }

        val detailFacts = item.facts.filterNot { (label, _) ->
            label == "Weight" || label == "Category" ||
                ((item.kind == "talismans" || item.kind == "runes") && label == "Effect")
        }
        if (detailFacts.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Box(Modifier.fillMaxWidth().panel(shape = RoundedCornerShape(10.dp))) {
                Column(modifier = Modifier.padding(12.dp)) {
                    SectionLabel("Details")
                    Spacer(Modifier.height(6.dp))
                    detailFacts.forEachIndexed { index, (label, value) ->
                        if (index > 0) Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    letterSpacing = 0.4.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = Ash,
                                modifier = Modifier.width(104.dp)
                            )
                            Text(
                                text = value,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = Fell,
                                    fontSize = 16.sp,
                                    lineHeight = 21.sp
                                ),
                                color = Bone,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        if (item.kind != "talismans") {
            if (item.skill.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                GearInfoCard("Skill", item.skill, R.drawable.ic_sword)
            }
            val showPassive = item.passive.isNotBlank() &&
                item.kind in setOf("ashes", "spells", "goods", "spirits", "runes", "weapons", "shields")
            if (showPassive) {
                Spacer(Modifier.height(10.dp))
                GearInfoCard("Effect", item.passive, R.drawable.ic_weak)
            }
            if (item.location.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                GearInfoCard("Where to find", item.location, R.drawable.ic_pin)
            }
        }
    }
}

@Composable
private fun MetaPill(label: String, value: String, iconRes: Int) {
    val shape = RoundedCornerShape(7.dp)
    Row(
        modifier = Modifier
            .clip(shape)
            .background(Panel, shape)
            .border(1.dp, LineSoft, shape)
            .padding(horizontal = 9.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = label,
            tint = Gold,
            modifier = Modifier.size(13.dp)
        )
        Column {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 8.5.sp,
                    letterSpacing = 1.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = Ash
            )
            Spacer(Modifier.height(1.dp))
            Text(value, style = MaterialTheme.typography.labelLarge, color = Bone)
        }
    }
}

@Composable
private fun StatCard(title: String, values: List<Double>, labels: List<String>) {
    Box(Modifier.fillMaxWidth().panel(shape = RoundedCornerShape(10.dp))) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(Modifier.size(5.dp).clip(CircleShape).background(Gold))
                SectionLabel(title)
            }
            Spacer(Modifier.height(6.dp))
            values.forEachIndexed { index, value ->
                val label = labels.getOrElse(index) { "Stat ${index + 1}" }
                if (index > 0) {
                    Box(Modifier.fillMaxWidth().height(1.dp).background(LineSoft.copy(alpha = 0.6f)))
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Icon(
                        painter = painterResource(statIconRes(label)),
                        contentDescription = null,
                        tint = if (value != 0.0) GoldHi else AshDim,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                        color = BoneDim,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = formatStat(value),
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                        fontWeight = FontWeight.SemiBold,
                        color = if (value != 0.0) GoldHi else AshDim
                    )
                }
            }
        }
    }
}

private fun statIconRes(label: String): Int = when (label) {
    "Guard Boost" -> R.drawable.ic_shield
    "Critical" -> R.drawable.ic_sword
    "Immunity", "Robustness", "Focus", "Vitality", "Poise" -> R.drawable.ic_talisman
    else -> damageIconRes(label)
}

@Composable
private fun GearInfoCard(title: String, text: String, iconRes: Int) {
    Box(Modifier.fillMaxWidth().panel(shape = RoundedCornerShape(10.dp))) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    tint = Gold,
                    modifier = Modifier.size(14.dp)
                )
                SectionLabel(title)
            }
            Spacer(Modifier.height(5.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp),
                color = BoneDim
            )
        }
    }
}

@Composable
fun ItemOverlay(
    item: GearItem,
    state: UiState,
    vm: CompendiumViewModel,
    onDismiss: () -> Unit
) {
    var pickerOpen by remember { mutableStateOf(false) }
    OverlayWindow(
        title = "Armory",
        onDismiss = onDismiss,
        closeDescription = "Close item details",
        backdrop = Modifier.armoryBackdrop(),
        trailing = {
            if (item.dlc) {
                TagBadge("DLC", modifier = Modifier.padding(end = 6.dp))
            }
        }
    ) {
        GearDetail(
            item = item,
            modifier = Modifier.fillMaxSize(),
            isFavourite = item.id in state.favourites,
            onToggleFavourite = { vm.toggleFavourite(item.id) },
            onAddToLoadout = { pickerOpen = true }
        )
    }
    if (pickerOpen) {
        LoadoutPickerDialog(
            item = item,
            state = state,
            vm = vm,
            onDismiss = { pickerOpen = false }
        )
    }
}

@Composable
private fun GearIcon(
    item: GearItem,
    size: Dp,
    shape: Shape,
    selected: Boolean = false,
    modifier: Modifier = Modifier
) {
    AssetImage(
        path = item.icon.ifBlank { "items/fallback_${item.kind}.webp" },
        contentDescription = null,
        modifier = modifier
            .size(size)
            .clip(shape)
            .border(1.dp, if (selected) Gold else GoldLine, shape),
        contentScale = ContentScale.Fit,
        fallbackIconRes = gearGlyphRes(item)
    )
}

@Composable
private fun ReqMinRow(
    value: Int,
    onChange: (Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "MINIMUM REQUIREMENT",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 9.sp,
                    lineHeight = 11.sp,
                    letterSpacing = 1.4.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = Ash
            )
            Text(
                text = if (value > 0) "$value or higher" else "Any requirement",
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.5.sp),
                color = Bone
            )
        }
        IconButton(
            onClick = { onChange((value - 5).coerceAtLeast(0)) },
            enabled = value > 0,
            modifier = Modifier.size(48.dp)
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_minus),
                contentDescription = "Lower minimum requirement",
                tint = if (value > 0) GoldHi else AshDim,
                modifier = Modifier.size(16.dp)
            )
        }
        Text(
            text = value.toString(),
            style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp),
            color = Bone,
            maxLines = 1,
            modifier = Modifier.widthIn(min = 26.dp)
        )
        IconButton(
            onClick = { onChange((value + 5).coerceAtMost(99)) },
            modifier = Modifier.size(48.dp)
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_plus),
                contentDescription = "Raise minimum requirement",
                tint = GoldHi,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun LoadoutPickerDialog(
    item: GearItem,
    state: UiState,
    vm: CompendiumViewModel,
    onDismiss: () -> Unit
) {
    var newName by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Umber,
        shape = RoundedCornerShape(12.dp),
        titleContentColor = Bone,
        textContentColor = BoneDim,
        title = { Text("Add to loadout", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Choose a saved loadout for ${item.name}.",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 17.sp),
                    color = BoneDim
                )
                if (state.loadouts.isEmpty()) {
                    Text(
                        text = "No saved loadouts yet. Name one below to start.",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 17.sp),
                        color = Ash
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 220.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        state.loadouts.forEach { loadout ->
                            val contains = item.id in loadout.itemIds
                            val rowShape = RoundedCornerShape(8.dp)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clip(rowShape)
                                    .background(if (contains) GoldSoft else Panel, rowShape)
                                    .border(1.dp, if (contains) Gold else LineSoft, rowShape)
                                    .clickable(
                                        onClickLabel = if (contains) {
                                            "Remove from ${loadout.name}"
                                        } else {
                                            "Add to ${loadout.name}"
                                        }
                                    ) { vm.toggleLoadoutItem(loadout.id, item.id) }
                                    .padding(start = 10.dp, end = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    painter = painterResource(
                                        if (contains) R.drawable.ic_star_filled else R.drawable.ic_star
                                    ),
                                    contentDescription = null,
                                    tint = if (contains) GoldHi else Ash,
                                    modifier = Modifier.size(16.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = loadout.name,
                                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.sp),
                                        color = Bone,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${loadout.itemIds.size} items" +
                                            if (contains) " · includes this item" else "",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Normal
                                        ),
                                        color = Ash,
                                        maxLines = 1
                                    )
                                }
                                IconButton(
                                    onClick = { vm.deleteLoadout(loadout.id) },
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_trash),
                                        contentDescription = "Delete ${loadout.name}",
                                        tint = CrimsonInk,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                SearchField(
                    value = newName,
                    onValueChange = { newName = it },
                    placeholder = "New loadout name"
                )
                TextButton(
                    onClick = {
                        vm.createLoadout(newName, addItemId = item.id)
                        newName = ""
                    },
                    enabled = newName.isNotBlank()
                ) {
                    Text(
                        text = if (newName.isNotBlank()) "Create and add item" else "Name a loadout to create",
                        color = if (newName.isNotBlank()) GoldHi else AshDim,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done", color = GoldHi, fontWeight = FontWeight.SemiBold)
            }
        }
    )
}
