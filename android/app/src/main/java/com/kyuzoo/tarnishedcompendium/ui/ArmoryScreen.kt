package com.kyuzoo.tarnishedcompendium.ui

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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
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
import com.kyuzoo.tarnishedcompendium.domain.ArmoryFilters
import com.kyuzoo.tarnishedcompendium.domain.HuntRules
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
    val page = remember(filtered, state.armPage, state.armPageSize) {
        HuntRules.paginate(filtered, state.armPage, state.armPageSize)
    }
    val selected = state.selectedItemId?.let { data.gearById[it] }

    if (dualPane) {
        Row(modifier = modifier.fillMaxSize()) {
            ArmoryListPane(
                armory = armory,
                state = state,
                vm = vm,
                items = items,
                categories = categories,
                filteredCount = filtered.size,
                page = page,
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
                    body = "Select an armament, shield or armor piece to inspect its stats.",
                    modifier = Modifier.weight(0.46f)
                )
            }
        }
    } else {
        ArmoryListPane(
            armory = armory,
            state = state,
            vm = vm,
            items = items,
            categories = categories,
            filteredCount = filtered.size,
            page = page,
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
    items: List<GearItem>,
    categories: List<String>,
    filteredCount: Int,
    page: com.kyuzoo.tarnishedcompendium.domain.Page<GearItem>,
    dualPane: Boolean,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val motion = LocalMotionEnabled.current
    val hasFilters = state.armQuery.isNotBlank() || state.armCat != "all" || state.armDlc != "all"
    LaunchedEffect(page.page, state.armPageSize, state.armQuery, state.armCat, state.armDlc, state.armKind) {
        if (listState.firstVisibleItemIndex > 0) listState.scrollToItem(0)
    }

    val catOptions = remember(categories) {
        listOf("all" to "All categories") + categories.map { it to it }
    }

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
                placeholder = "Search ${kindLabel(state.armKind).lowercase()}…"
            )
            FilterChipRow {
                ChoiceChip("Weapons (${armory.weapons.size})", state.armKind == "weapons", { vm.setArmKind("weapons") })
                ChoiceChip("Shields (${armory.shields.size})", state.armKind == "shields", { vm.setArmKind("shields") })
                ChoiceChip("Armor (${armory.armors.size})", state.armKind == "armors", { vm.setArmKind("armors") })
            }
            FilterChipRow {
                DropdownChoice(
                    label = if (state.armCat == "all") "All categories" else state.armCat,
                    options = catOptions,
                    onSelect = vm::setArmCat
                )
                ChoiceChip("All", state.armDlc == "all", { vm.setArmDlc("all") })
                ChoiceChip("Base game", state.armDlc == "base", { vm.setArmDlc("base") })
                ChoiceChip("DLC", state.armDlc == "dlc", { vm.setArmDlc("dlc") })
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (page.totalItems == 0) {
                        "NOTHING IN THE ARMORY MATCHES"
                    } else {
                        "${page.fromItem}–${page.toItem} OF ${page.totalItems} SHOWN"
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

        if (page.totalItems == 0) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                EmptyDetail(
                    title = "Nothing in the armory matches",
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
                items(page.items, key = { it.id }) { item ->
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
            PaginationBar(
                page = page,
                onPage = vm::setArmPage,
                onPageSize = vm::setArmPageSize
            )
        }
    }
}

@Composable
private fun GearCard(
    item: GearItem,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(8.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .panel(shape = shape, selected = selected)
            .clickable(onClickLabel = "View details", onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 68.dp)
                .padding(9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            val tileShape = RoundedCornerShape(6.dp)
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(tileShape)
                    .background(GoldSoft, tileShape)
                    .border(1.dp, LineSoft, tileShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(gearGlyphRes(item)),
                    contentDescription = null,
                    tint = GoldHi,
                    modifier = Modifier.size(23.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp),
                        color = Bone,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (item.dlc) TagBadge("DLC")
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    text = "${item.category} · Weight ${formatStat(item.weight)}",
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
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(bottom = 28.dp)
    ) {
        Spacer(Modifier.height(14.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val tileShape = RoundedCornerShape(8.dp)
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(tileShape)
                    .background(GoldSoft, tileShape)
                    .border(1.dp, GoldLine, tileShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(gearGlyphRes(item)),
                    contentDescription = null,
                    tint = GoldHi,
                    modifier = Modifier.size(31.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                SectionLabel("${itemKindLabel(item)} · ${item.category}")
                Spacer(Modifier.height(3.dp))
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.headlineSmall.copy(fontSize = 20.sp, lineHeight = 25.sp),
                    color = Bone
                )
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
                MetaPill("Req. highest", item.requirements.maxOf { it.second }.toString())
            }
            if (item.scaling.isNotEmpty()) {
                MetaPill("Scaling", item.scaling.joinToString(" ") { it.first })
            }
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
            GearInfoCard("Skill", item.skill)
        }
        if (item.passive.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            GearInfoCard("Passive effect", item.passive)
        }
        if (item.location.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            GearInfoCard("Where to find", item.location)
        }
    }
}

@Composable
private fun MetaPill(label: String, value: String) {
    val shape = RoundedCornerShape(6.dp)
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
            SectionLabel(title)
            Spacer(Modifier.height(6.dp))
            values.forEachIndexed { index, value ->
                val label = labels.getOrElse(index) { "Stat ${index + 1}" }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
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
private fun GearInfoCard(title: String, text: String) {
    Box(Modifier.fillMaxWidth().panel(shape = RoundedCornerShape(10.dp))) {
        Column(modifier = Modifier.padding(12.dp)) {
            SectionLabel(title)
            Spacer(Modifier.height(4.dp))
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
