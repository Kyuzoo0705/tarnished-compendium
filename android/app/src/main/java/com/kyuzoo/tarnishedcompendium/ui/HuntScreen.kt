package com.kyuzoo.tarnishedcompendium.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyuzoo.tarnishedcompendium.CompendiumViewModel
import com.kyuzoo.tarnishedcompendium.R
import com.kyuzoo.tarnishedcompendium.UiState
import com.kyuzoo.tarnishedcompendium.data.Boss
import com.kyuzoo.tarnishedcompendium.data.CompendiumData
import com.kyuzoo.tarnishedcompendium.data.Region
import com.kyuzoo.tarnishedcompendium.domain.HuntRules
import com.kyuzoo.tarnishedcompendium.domain.formatNumber

private data class RegionTally(val region: Region, val killed: Int, val total: Int)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HuntScreen(
    data: CompendiumData,
    state: UiState,
    vm: CompendiumViewModel,
    modifier: Modifier = Modifier
) {
    val total = data.bosses.size
    val killedCount = state.killed.size
    val titleProgress = remember(killedCount, total) { HuntRules.titleProgress(killedCount, total) }
    val runesById = remember(data) { data.bosses.associate { it.id to it.runes } }
    val runes = remember(state.killed, runesById) { HuntRules.runeSummary(state.killed, runesById) }
    val otherDeaths = state.deaths[HuntRules.OTHER_DEATH_ID] ?: 0
    val totalDeaths = state.deaths.values.sum()
    val regionNames = remember(data) { data.regions.associate { it.id to it.name } }
    val mainTotal = data.meta.mains
    val mainKilled = remember(data, state.killed) { data.bosses.count { it.isMain && it.id in state.killed } }
    val remaining = (total - killedCount).coerceAtLeast(0)
    val overall = if (total > 0) killedCount.toFloat() / total else 0f
    val overallPct = if (total > 0) killedCount * 100 / total else 0
    val baseTotal = remember(data) { data.bosses.count { !it.isDlc } }
    val baseKilled = remember(data, state.killed) { data.bosses.count { !it.isDlc && it.id in state.killed } }
    val dlcTotal = remember(data) { data.bosses.count { it.isDlc } }
    val dlcKilled = remember(data, state.killed) { data.bosses.count { it.isDlc && it.id in state.killed } }
    val regionTallies = remember(data, state.killed) {
        val byRegion = data.bosses.groupBy { it.region }
        data.regions.mapNotNull { region ->
            val list = byRegion[region.id] ?: return@mapNotNull null
            if (list.isEmpty()) null else RegionTally(region, list.count { it.id in state.killed }, list.size)
        }
    }
    val baseRegions = remember(regionTallies) { regionTallies.filter { it.region.tab <= 10 } }
    val dlcRegions = remember(regionTallies) { regionTallies.filter { it.region.tab >= 11 } }
    val topDeaths = remember(state.deaths, data) {
        state.deaths.entries
            .filter { it.key != HuntRules.OTHER_DEATH_ID && it.value > 0 }
            .sortedWith(
                compareByDescending<Map.Entry<String, Int>> { it.value }
                    .thenBy { data.bossById[it.key]?.order ?: Int.MAX_VALUE }
            )
            .take(5)
            .mapNotNull { entry -> data.bossById[entry.key]?.let { it to entry.value } }
    }
    var confirmReset by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val twoColumn = maxWidth >= 720.dp
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .widthIn(max = 1120.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp)
                    .padding(top = 12.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HuntHero(
                    progress = overall,
                    percent = overallPct,
                    currentTitle = titleProgress.current.name,
                    nextTitle = titleProgress.next?.name,
                    nextNeed = titleProgress.nextNeed,
                    titleFraction = titleProgress.fraction,
                    killed = killedCount,
                    remaining = remaining
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    HuntStatTile(
                        label = "Slain",
                        value = killedCount.toString(),
                        valueColor = GoldHi,
                        modifier = Modifier.weight(1f)
                    )
                    HuntStatTile(
                        label = "Remaining",
                        value = remaining.toString(),
                        valueColor = Bone,
                        modifier = Modifier.weight(1f)
                    )
                    HuntStatTile(
                        label = "Main bosses",
                        value = "$mainKilled/$mainTotal",
                        valueColor = Bone,
                        modifier = Modifier.weight(1f)
                    )
                    HuntStatTile(
                        label = "Deaths",
                        value = formatNumber(totalDeaths),
                        valueColor = if (totalDeaths > 0) CrimsonInk else BoneDim,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (twoColumn) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            RegionTallyCard(
                                base = baseRegions,
                                dlc = dlcRegions,
                                baseKilled = baseKilled,
                                baseTotal = baseTotal,
                                dlcKilled = dlcKilled,
                                dlcTotal = dlcTotal
                            )
                            TitleMilestonesCard(titleProgress.index)
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            RunesCard(
                                totalRunes = runes.total,
                                knownCount = runes.knownCount,
                                unknownCount = runes.unknownCount
                            )
                            DeathLogCard(
                                topDeaths = topDeaths,
                                regionNames = regionNames,
                                totalDeaths = totalDeaths,
                                otherDeaths = otherDeaths,
                                onOtherDelta = { delta -> vm.bumpDeaths(HuntRules.OTHER_DEATH_ID, delta) }
                            )
                            HuntActionsCard(
                                onViewSlain = vm::viewSlainFoes,
                                onReset = { confirmReset = true }
                            )
                        }
                    }
                } else {
                    RegionTallyCard(
                        base = baseRegions,
                        dlc = dlcRegions,
                        baseKilled = baseKilled,
                        baseTotal = baseTotal,
                        dlcKilled = dlcKilled,
                        dlcTotal = dlcTotal
                    )
                    RunesCard(
                        totalRunes = runes.total,
                        knownCount = runes.knownCount,
                        unknownCount = runes.unknownCount
                    )
                    DeathLogCard(
                        topDeaths = topDeaths,
                        regionNames = regionNames,
                        totalDeaths = totalDeaths,
                        otherDeaths = otherDeaths,
                        onOtherDelta = { delta -> vm.bumpDeaths(HuntRules.OTHER_DEATH_ID, delta) }
                    )
                    TitleMilestonesCard(titleProgress.index)
                    HuntActionsCard(
                        onViewSlain = vm::viewSlainFoes,
                        onReset = { confirmReset = true }
                    )
                }
                Text(
                    text = "Runes earned are the in-game bounties of the bosses marked slain. " +
                        "Unmarking a boss removes its bounty; marking it again pays once. " +
                        "Other cause deaths are included in the hunt total and backups.",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, lineHeight = 16.5.sp),
                    color = Ash
                )
            }
        }
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            containerColor = Umber,
            shape = RoundedCornerShape(12.dp),
            titleContentColor = Bone,
            textContentColor = BoneDim,
            title = { Text("Reset hunt progress?", style = MaterialTheme.typography.titleLarge) },
            text = {
                Text(
                    "This clears every slain mark and death tally on this device. Your earned runes return to zero.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmReset = false
                    vm.resetProgress()
                }) {
                    Text("Reset", color = CrimsonInk, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmReset = false }) {
                    Text("Cancel", color = GoldHi)
                }
            }
        )
    }
}

@Composable
private fun HuntHero(
    progress: Float,
    percent: Int,
    currentTitle: String,
    nextTitle: String?,
    nextNeed: Int,
    titleFraction: Float,
    killed: Int,
    remaining: Int
) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .panel(
                shape = shape,
                background = Brush.linearGradient(
                    listOf(Color(0xFF2A2014), Color(0xFF1A130D), Color(0xFF120E0A))
                ),
                borderColor = Gold.copy(alpha = 0.3f)
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            ProgressRing(
                progress = progress,
                size = 88.dp,
                strokeWidth = 5.dp,
                label = "$percent%",
                sublabel = "slain"
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        painterResource(R.drawable.ic_hunt),
                        contentDescription = null,
                        tint = Gold,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "THE HUNT SO FAR",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 8.5.sp,
                            lineHeight = 11.sp,
                            letterSpacing = 1.6.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = Gold,
                        maxLines = 1
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = currentTitle,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontSize = 20.sp,
                        lineHeight = 23.sp
                    ),
                    color = GoldHi,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = if (remaining > 0) {
                        "$remaining still stand between you and the Elden Ring."
                    } else {
                        "Every foe has fallen. The Elden Ring is yours."
                    },
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp, lineHeight = 15.sp),
                    color = BoneDim
                )
                if (nextTitle != null) {
                    Spacer(Modifier.height(7.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Next: $nextTitle",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.sp,
                                lineHeight = 12.sp,
                                letterSpacing = 0.4.sp
                            ),
                            color = BoneDim,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "$killed / $nextNeed",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.sp,
                                lineHeight = 12.sp,
                                letterSpacing = 0.2.sp
                            ),
                            color = Ash,
                            maxLines = 1
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    ProgressBar(progress = titleFraction, height = 4.dp)
                } else {
                    Spacer(Modifier.height(7.dp))
                    Text(
                        text = "All title milestones earned.",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.sp,
                            letterSpacing = 0.5.sp
                        ),
                        color = GoldHi
                    )
                }
            }
        }
    }
}

@Composable
private fun HuntStatTile(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .panel(shape = RoundedCornerShape(9.dp))
            .padding(horizontal = 4.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall.copy(
                fontFamily = Cinzel,
                fontWeight = FontWeight.SemiBold,
                fontSize = 18.sp,
                lineHeight = 21.sp
            ),
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 7.5.sp,
                lineHeight = 10.sp,
                letterSpacing = 1.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = Ash,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun HuntCard(
    title: String,
    modifier: Modifier = Modifier,
    trailing: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(10.dp)
    Column(modifier = modifier.fillMaxWidth().panel(shape = shape)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 13.dp, end = 13.dp, top = 11.dp, bottom = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SectionLabel(title, Modifier.weight(1f))
            if (trailing != null) {
                Text(
                    text = trailing,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 8.5.sp,
                        lineHeight = 11.sp,
                        letterSpacing = 0.8.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    color = Ash,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(LineSoft))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 13.dp, vertical = 10.dp),
            content = content
        )
    }
}

@Composable
private fun RegionTallyCard(
    base: List<RegionTally>,
    dlc: List<RegionTally>,
    baseKilled: Int,
    baseTotal: Int,
    dlcKilled: Int,
    dlcTotal: Int
) {
    HuntCard(
        title = "Tally by Region",
        trailing = "Base $baseKilled/$baseTotal · DLC $dlcKilled/$dlcTotal"
    ) {
        Column {
            base.forEach { RegionTallyRow(it, dlc = false) }
            if (dlc.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                Box(Modifier.fillMaxWidth().height(1.dp).background(LineSoft))
                Spacer(Modifier.height(7.dp))
                Text(
                    text = "SHADOW OF THE ERDTREE",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 8.sp,
                        lineHeight = 11.sp,
                        letterSpacing = 1.3.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = DlcInk
                )
                Spacer(Modifier.height(2.dp))
                dlc.forEach { RegionTallyRow(it, dlc = true) }
            }
        }
    }
}

@Composable
private fun RegionTallyRow(item: RegionTally, dlc: Boolean) {
    val fraction = if (item.total > 0) item.killed.toFloat() / item.total else 0f
    Column(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = item.region.name,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                color = if (item.killed > 0) Bone else BoneDim,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "${item.killed} / ${item.total}",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    letterSpacing = 0.2.sp
                ),
                color = if (item.killed > 0) (if (dlc) DlcInk else GoldHi) else Ash,
                maxLines = 1
            )
        }
        Spacer(Modifier.height(4.dp))
        ProgressBar(
            progress = fraction,
            height = 4.dp,
            color = if (dlc) CrimsonHi else GoldHi,
            trackColor = if (dlc) CrimsonSoft else GoldSoft
        )
    }
}

@Composable
private fun RunesCard(
    totalRunes: Long,
    knownCount: Int,
    unknownCount: Int
) {
    HuntCard(title = "Runes earned", trailing = "$knownCount bounties") {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = formatNumber(totalRunes),
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontSize = 26.sp,
                        lineHeight = 30.sp
                    ),
                    color = GoldHi,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = if (unknownCount > 0) {
                        "$knownCount known · $unknownCount unknown bounties"
                    } else {
                        "$knownCount bounties recorded"
                    },
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, lineHeight = 15.sp),
                    color = Ash
                )
            }
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(GoldSoft, CircleShape)
                    .border(1.dp, GoldLine, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painterResource(R.drawable.ic_hunt),
                    contentDescription = null,
                    tint = GoldHi,
                    modifier = Modifier.size(21.dp)
                )
            }
        }
    }
}

@Composable
private fun DeathLogCard(
    topDeaths: List<Pair<Boss, Int>>,
    regionNames: Map<String, String>,
    totalDeaths: Int,
    otherDeaths: Int,
    onOtherDelta: (Int) -> Unit
) {
    HuntCard(
        title = "Death Log",
        trailing = if (totalDeaths > 0) "${formatNumber(totalDeaths)} recorded" else "None yet"
    ) {
        Column {
            if (topDeaths.isEmpty()) {
                Text(
                    text = "No boss deaths recorded yet.",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                    color = Ash,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            } else {
                topDeaths.forEachIndexed { index, (boss, deaths) ->
                    if (index > 0) {
                        Box(Modifier.fillMaxWidth().height(1.dp).background(LineSoft))
                    }
                    BossDeathRow(
                        boss = boss,
                        regionName = regionNames[boss.region] ?: boss.region,
                        deaths = deaths
                    )
                }
                Spacer(Modifier.height(4.dp))
                Box(Modifier.fillMaxWidth().height(1.dp).background(LineSoft))
            }
            OtherCauseRow(
                deaths = otherDeaths,
                onDelta = onOtherDelta,
                modifier = Modifier.padding(top = if (topDeaths.isEmpty()) 4.dp else 8.dp)
            )
        }
    }
}

@Composable
private fun BossDeathRow(
    boss: Boss,
    regionName: String,
    deaths: Int
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        val thumbShape = RoundedCornerShape(4.dp)
        Box(
            modifier = Modifier
                .size(width = 56.dp, height = 36.dp)
                .clip(thumbShape)
                .border(1.dp, LineSoft, thumbShape)
        ) {
            AssetImage(
                path = "bosses/${boss.id}.webp",
                contentDescription = null,
                modifier = Modifier.fillMaxSize()
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = boss.name,
                style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.sp),
                color = Bone,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${boss.location} · $regionName",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Normal,
                    letterSpacing = 0.2.sp
                ),
                color = Ash,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                painterResource(R.drawable.ic_tomb),
                contentDescription = null,
                tint = CrimsonInk,
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = deaths.toString(),
                style = MaterialTheme.typography.titleSmall,
                color = CrimsonInk,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun OtherCauseRow(
    deaths: Int,
    onDelta: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val iconShape = RoundedCornerShape(7.dp)
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(iconShape)
                .background(CrimsonSoft, iconShape)
                .border(1.dp, Crimson.copy(alpha = 0.45f), iconShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painterResource(R.drawable.ic_tomb),
                contentDescription = null,
                tint = CrimsonInk,
                modifier = Modifier.size(16.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Other cause",
                style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.sp),
                color = Bone,
                maxLines = 1
            )
            Spacer(Modifier.height(1.dp))
            Text(
                text = "Not a boss — falls, traps, ambushes, anything else",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 9.5.sp,
                    lineHeight = 12.5.sp,
                    fontWeight = FontWeight.Normal,
                    letterSpacing = 0.2.sp
                ),
                color = Ash,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis
            )
        }
        DeathsStepper(
            deaths = deaths,
            onDelta = onDelta,
            compact = true,
            label = "other cause deaths"
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TitleMilestonesCard(currentIndex: Int) {
    HuntCard(
        title = "Title milestones",
        trailing = "${currentIndex + 1} / ${HuntRules.TITLES.size} reached"
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            HuntRules.TITLES.forEachIndexed { index, milestone ->
                val reached = index <= currentIndex
                val current = index == currentIndex
                val shape = RoundedCornerShape(6.dp)
                Row(
                    modifier = Modifier
                        .clip(shape)
                        .then(
                            when {
                                current -> Modifier.background(GoldSoft, shape)
                                reached -> Modifier.background(Panel, shape)
                                else -> Modifier.background(Color.Transparent, shape)
                            }
                        )
                        .border(
                            1.dp,
                            when {
                                current -> Gold
                                reached -> GoldLine
                                else -> LineSoft
                            },
                            shape
                        )
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (reached) {
                        Icon(
                            painterResource(R.drawable.ic_check),
                            contentDescription = null,
                            tint = if (current) GoldHi else Gold,
                            modifier = Modifier.size(10.dp)
                        )
                    }
                    Text(
                        text = "${milestone.percent}% ${milestone.name}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.5.sp,
                            lineHeight = 12.sp,
                            letterSpacing = 0.3.sp,
                            fontWeight = if (current) FontWeight.SemiBold else FontWeight.Medium
                        ),
                        color = when {
                            current -> GoldHi
                            reached -> BoneDim
                            else -> AshDim
                        },
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun HuntActionsCard(
    onViewSlain: () -> Unit,
    onReset: () -> Unit
) {
    HuntCard(title = "Hunt Ledger") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onViewSlain,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, GoldLine),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldHi),
                contentPadding = PaddingValues(horizontal = 10.dp),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
            ) {
                Icon(
                    painterResource(R.drawable.ic_skull),
                    contentDescription = null,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Slain foes",
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1
                )
            }
            OutlinedButton(
                onClick = onReset,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, Crimson.copy(alpha = 0.65f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonInk),
                contentPadding = PaddingValues(horizontal = 10.dp),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
            ) {
                Icon(
                    painterResource(R.drawable.ic_reset),
                    contentDescription = null,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Reset",
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1
                )
            }
        }
    }
}
