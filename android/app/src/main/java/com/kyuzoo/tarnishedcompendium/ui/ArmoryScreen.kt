package com.kyuzoo.tarnishedcompendium.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyuzoo.tarnishedcompendium.CompendiumViewModel
import com.kyuzoo.tarnishedcompendium.R
import com.kyuzoo.tarnishedcompendium.UiState
import com.kyuzoo.tarnishedcompendium.data.Armory
import com.kyuzoo.tarnishedcompendium.data.CompendiumData
import com.kyuzoo.tarnishedcompendium.data.GearItem
import com.kyuzoo.tarnishedcompendium.domain.ArmorGroups
import com.kyuzoo.tarnishedcompendium.domain.ArmorSetGroup
import com.kyuzoo.tarnishedcompendium.domain.ArmoryFilters
import com.kyuzoo.tarnishedcompendium.domain.HuntRules
import com.kyuzoo.tarnishedcompendium.domain.Page
import com.kyuzoo.tarnishedcompendium.domain.formatStat

private val ATTACK_LABELS = listOf("Physical", "Magic", "Fire", "Lightning", "Holy", "Critical")
private val DEFENSE_LABELS = listOf("Physical", "Magic", "Fire", "Lightning", "Holy", "Guard Boost")
private val NEGATION_LABELS = listOf(
    "Physical", "VS Strike", "VS Slash", "VS Pierce", "Magic", "Fire", "Lightning", "Holy"
)
private val RESIST_LABELS = listOf("Immunity", "Robustness", "Focus", "Vitality", "Poise")

private fun kindLabel(kind: String): String = when (kind) {
    "shields" -> "Shields"
    "armors" -> "Armor"
    else -> "Weapons"
}

private fun itemKindLabel(item: GearItem): String = when (item.kind) {
    "shields" -> "Shield"
    "armors" -> "Armor"
    else -> "Weapon"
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
    val filtered = remember(items, state.armQuery, state.armCat, state.armDlc) {
        ArmoryFilters.apply(items, state.armQuery, state.armCat, state.armDlc)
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

    if (dualPane) {
        Row(modifier = modifier.fillMaxSize()) {
            ArmoryListPane(
                armory = armory,
                state = state,
                vm = vm,
                categories = categories,
                filteredCount = filtered.size,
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
            showingSets = showingSets,
            itemPage = itemPage,
            setPage = setPage,
            dualPane = false,
            modifier = modifier.fillMaxSize()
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
    showingSets: Boolean,
    itemPage: Page<GearItem>?,
    setPage: Page<ArmorSetGroup>?,
    dualPane: Boolean,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val motion = LocalMotionEnabled.current
    val hasFilters = state.armQuery.isNotBlank() || state.armCat != "all" || state.armDlc != "all"
    LaunchedEffect(
        state.armPage, state.armPageSize, state.armQuery, state.armCat, state.armDlc,
        state.armKind, state.armorView
    ) {
        if (listState.firstVisibleItemIndex > 0) listState.scrollToItem(0)
    }

    val catOptions = remember(categories) {
        listOf("all" to "All categories") + categories.map { it to it }
    }
    val originOptions = remember {
        listOf("all" to "All origins", "base" to "Base game", "dlc" to "Shadow of the Erdtree")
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
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (showingSets && setPage != null) {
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
                            modifier = Modifier.widthIn(max = 760.dp).then(enterModifier)
                        )
                    }
                } else if (itemPage != null) {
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
                            onClick = {
                                if (dualPane) vm.selectItem(item.id) else vm.openItemOverlay(item.id)
                            },
                            modifier = Modifier.widthIn(max = 760.dp).then(enterModifier)
                        )
                    }
                }
            }
            if (showingSets && setPage != null) {
                PaginationBar(
                    page = setPage,
                    onPage = vm::setArmPage,
                    onPageSize = vm::setArmPageSize
                )
            } else if (itemPage != null) {
                PaginationBar(
                    page = itemPage,
                    onPage = vm::setArmPage,
                    onPageSize = vm::setArmPageSize
                )
            }
        }
    }
}

@Composable
private fun ArmoryKindTabs(
    armory: Armory,
    kind: String,
    onSelect: (String) -> Unit
) {
    val shape = RoundedCornerShape(12.dp)
    val tabs = listOf(
        Triple("weapons", "Weapons" to armory.weapons.size, R.drawable.ic_sword),
        Triple("shields", "Shields" to armory.shields.size, R.drawable.ic_shield),
        Triple("armors", "Armor" to armory.armors.size, R.drawable.ic_helm)
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .panel(shape = shape)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        tabs.forEach { (value, labelCount, iconRes) ->
            val isSelected = value == kind
            val itemShape = RoundedCornerShape(9.dp)
            Row(
                modifier = Modifier
                    .weight(1f)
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
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    tint = if (isSelected) GoldHi else Ash,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(5.dp))
                Column {
                    Text(
                        text = labelCount.first,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            letterSpacing = 0.2.sp
                        ),
                        color = if (isSelected) GoldHi else BoneDim,
                        maxLines = 1
                    )
                    Text(
                        text = "${labelCount.second} entries",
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
    modifier: Modifier = Modifier
) {
    var expanded by rememberSaveable(group.name) { mutableStateOf(false) }
    val motion = LocalMotionEnabled.current
    val chevron by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(if (motion) 200 else 0),
        label = "setChevron"
    )
    val shape = RoundedCornerShape(10.dp)
    val dlc = group.pieces.any { it.dlc }
    val totalWeight = group.pieces.sumOf { it.weight }
    Column(modifier = modifier.fillMaxWidth().panel(shape = shape)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    onClickLabel = if (expanded) "Collapse ${group.name}" else "Expand ${group.name}"
                ) { expanded = !expanded }
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val tileShape = RoundedCornerShape(8.dp)
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(tileShape)
                    .background(GoldGradSoft, tileShape)
                    .border(1.dp, GoldLine, tileShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(if (group.isSet) R.drawable.ic_armory else R.drawable.ic_chest),
                    contentDescription = null,
                    tint = GoldHi,
                    modifier = Modifier.size(21.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = group.name,
                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp),
                        color = Bone,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (dlc) TagBadge("DLC")
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    text = if (group.isSet) {
                        "${group.pieces.size} pieces · ${formatStat(totalWeight)} total weight"
                    } else {
                        "${group.pieces.size} pieces outside a set"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Normal,
                        letterSpacing = 0.1.sp
                    ),
                    color = Ash,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(GoldSoft, CircleShape)
                    .border(1.dp, GoldLine, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_chev_down),
                    contentDescription = null,
                    tint = GoldHi,
                    modifier = Modifier
                        .size(15.dp)
                        .graphicsLayer { rotationZ = chevron }
                )
            }
        }
        if (expanded) {
            Box(Modifier.fillMaxWidth().height(1.dp).background(LineSoft))
            Column {
                group.pieces.forEachIndexed { index, piece ->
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
                        onClick = { onPieceClick(piece) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ArmorPieceRow(
    piece: GearItem,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .background(if (selected) GoldSoft.copy(alpha = 0.55f) else androidx.compose.ui.graphics.Color.Transparent)
            .clickable(onClickLabel = "View ${piece.name} details", onClick = onClick)
            .padding(start = 14.dp, end = 10.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        val tileShape = RoundedCornerShape(6.dp)
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(tileShape)
                .background(GoldSoft, tileShape)
                .border(1.dp, LineSoft, tileShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(gearGlyphRes(piece)),
                contentDescription = null,
                tint = GoldHi,
                modifier = Modifier.size(17.dp)
            )
        }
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
            val tileShape = RoundedCornerShape(9.dp)
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(tileShape)
                    .background(GoldGradSoft, tileShape)
                    .border(1.dp, if (selected) Gold else GoldLine, tileShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(gearGlyphRes(item)),
                    contentDescription = null,
                    tint = GoldHi,
                    modifier = Modifier.size(24.dp)
                )
            }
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
                    text = buildString {
                        append(item.category)
                        append(" · Weight ")
                        append(formatStat(item.weight))
                        if (item.kind == "armors" && item.armorSet.isNotBlank()) {
                            append(" · ")
                            append(item.armorSet)
                        }
                    },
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
            }
            Icon(
                painter = painterResource(R.drawable.ic_chev_right),
                contentDescription = null,
                tint = AshDim,
                modifier = Modifier.size(16.dp)
            )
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
        }.ifBlank { "Shield" }
    }
    "armors" -> {
        val physical = item.negation.getOrNull(0)
        val poise = item.resistances.getOrNull(4)
        buildString {
            if (physical != null) append("Physical negation ${formatStat(physical)}")
            if (poise != null) append(" · Poise ${formatStat(poise)}")
        }.ifBlank { "Armor" }
    }
    else -> {
        val phys = item.attack.getOrNull(0)
        buildString {
            if (phys != null) append("Attack ${formatStat(phys)}")
            if (item.scaling.isNotEmpty()) {
                append(" · ")
                append(item.scaling.joinToString(" ") { it.first + " " + it.second })
            }
        }.ifBlank { "Weapon" }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GearDetail(item: GearItem, modifier: Modifier = Modifier) {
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
                    val tileShape = RoundedCornerShape(10.dp)
                    Box(
                        modifier = Modifier
                            .size(68.dp)
                            .clip(tileShape)
                            .background(GoldGradSoft, tileShape)
                            .border(1.dp, Gold, tileShape)
                            .padding(4.dp)
                            .border(1.dp, GoldLine, RoundedCornerShape(7.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(gearGlyphRes(item)),
                            contentDescription = null,
                            tint = GoldHi,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        SectionLabel("${itemKindLabel(item)} · ${item.category}")
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = item.name,
                            style = MaterialTheme.typography.headlineSmall.copy(fontSize = 21.sp, lineHeight = 25.sp),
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
                    MetaPill("Weight", formatStat(item.weight))
                    if (item.requirements.isNotEmpty()) {
                        MetaPill("Highest req.", item.requirements.maxOf { it.second }.toString())
                    }
                    if (item.scaling.isNotEmpty()) {
                        MetaPill("Scaling", item.scaling.joinToString(" ") { it.first })
                    }
                    if (item.armorSet.isNotBlank()) {
                        MetaPill("Armor set", item.armorSet)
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
                    fontFamily = Cormorant,
                    fontSize = 19.sp,
                    lineHeight = 26.sp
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

        if (item.skill.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            GearInfoCard("Skill", item.skill, R.drawable.ic_sword)
        }
        if (item.passive.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            GearInfoCard("Passive effect", item.passive, R.drawable.ic_weak)
        }
        if (item.location.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            GearInfoCard("Where to find", item.location, R.drawable.ic_pin)
        }
    }
}

@Composable
private fun MetaPill(label: String, value: String) {
    val shape = RoundedCornerShape(7.dp)
    Column(
        modifier = Modifier
            .clip(shape)
            .background(Panel, shape)
            .border(1.dp, LineSoft, shape)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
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
                    verticalAlignment = Alignment.CenterVertically
                ) {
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
    onDismiss: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ScreenBrush)
            .pointerInput(Unit) { detectTapGestures { } }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Panel, CircleShape)
                        .border(1.dp, LineSoft, CircleShape)
                ) {
                    Icon(
                        painterResource(R.drawable.ic_chev_left),
                        contentDescription = "Close item details",
                        tint = Bone
                    )
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "Armory",
                    style = MaterialTheme.typography.titleMedium,
                    color = Bone,
                    modifier = Modifier.weight(1f)
                )
                if (item.dlc) {
                    TagBadge("DLC", modifier = Modifier.padding(end = 6.dp))
                }
            }
            GearDetail(
                item = item,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp)
            )
        }
    }
}
