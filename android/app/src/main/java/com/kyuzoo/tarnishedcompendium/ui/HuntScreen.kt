package com.kyuzoo.tarnishedcompendium.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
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
    val compact = LocalCompactMode.current

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val twoColumn = when (state.layoutHunt) {
                "tablet" -> true
                "small" -> false
                else -> maxWidth >= 720.dp
            }
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .widthIn(max = 1120.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = if (compact) 10.dp else 14.dp)
                    .padding(top = if (compact) 8.dp else 12.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(if (compact) 7.dp else 10.dp)
            ) {
                HuntHero(
                    progress = overall,
                    percent = overallPct,
                    currentTitle = titleProgress.current.name,
                    nextTitle = titleProgress.next?.name,
                    nextNeed = titleProgress.nextNeed,
                    titleFraction = titleProgress.fraction,
                    killed = killedCount,
                    remaining = remaining,
                    compact = compact
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp)
                ) {
                    HuntStatTile(
                        iconRes = R.drawable.ic_skull,
                        label = "Slain",
                        value = killedCount.toString(),
                        valueColor = GoldHi,
                        modifier = Modifier.weight(1f)
                    )
                    HuntStatTile(
                        iconRes = R.drawable.ic_map,
                        label = "Remaining",
                        value = remaining.toString(),
                        valueColor = Bone,
                        modifier = Modifier.weight(1f)
                    )
                    HuntStatTile(
                        iconRes = R.drawable.ic_sword,
                        label = "Main bosses",
                        value = "$mainKilled/$mainTotal",
                        valueColor = Bone,
                        modifier = Modifier.weight(1f)
                    )
                    HuntStatTile(
                        iconRes = R.drawable.ic_tomb,
                        label = "Deaths",
                        value = formatNumber(totalDeaths),
                        valueColor = if (totalDeaths > 0) CrimsonInk else BoneDim,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (twoColumn) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(if (compact) 7.dp else 10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(if (compact) 7.dp else 10.dp)
                        ) {
                            RegionTallyCard(
                                base = baseRegions,
                                dlc = dlcRegions,
                                baseKilled = baseKilled,
                                baseTotal = baseTotal,
                                dlcKilled = dlcKilled,
                                dlcTotal = dlcTotal,
                                compact = compact
                            )
                            TitleMilestonesCard(titleProgress.index, compact = compact)
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(if (compact) 7.dp else 10.dp)
                        ) {
                            RunesCard(
                                totalRunes = runes.total,
                                knownCount = runes.knownCount,
                                unknownCount = runes.unknownCount,
                                compact = compact
                            )
                            DeathLogCard(
                                topDeaths = topDeaths,
                                regionNames = regionNames,
                                totalDeaths = totalDeaths,
                                otherDeaths = otherDeaths,
                                onOtherDelta = { delta -> vm.bumpDeaths(HuntRules.OTHER_DEATH_ID, delta) },
                                compact = compact
                            )
                            HuntActionsCard(
                                onViewSlain = vm::viewSlainFoes,
                                onReset = { confirmReset = true },
                                compact = compact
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
                        dlcTotal = dlcTotal,
                        compact = compact
                    )
                    RunesCard(
                        totalRunes = runes.total,
                        knownCount = runes.knownCount,
                        unknownCount = runes.unknownCount,
                        compact = compact
                    )
                    DeathLogCard(
                        topDeaths = topDeaths,
                        regionNames = regionNames,
                        totalDeaths = totalDeaths,
                        otherDeaths = otherDeaths,
                        onOtherDelta = { delta -> vm.bumpDeaths(HuntRules.OTHER_DEATH_ID, delta) },
                        compact = compact
                    )
                    TitleMilestonesCard(titleProgress.index, compact = compact)
                    HuntActionsCard(
                        onViewSlain = vm::viewSlainFoes,
                        onReset = { confirmReset = true },
                        compact = compact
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
    remaining: Int,
    compact: Boolean
) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .panel(
                shape = shape,
                background = Brush.linearGradient(
                    listOf(PanelTop, Umber, Panel)
                ),
                borderColor = Gold.copy(alpha = 0.34f)
            )
            .drawBehind {
                val hair = 1.dp.toPx()
                val center = Offset(size.width * 0.88f, size.height * 0.08f)
                drawCircle(
                    color = Gold.copy(alpha = 0.09f),
                    radius = size.height * 0.92f,
                    center = center,
                    style = Stroke(hair)
                )
                drawCircle(
                    color = Gold.copy(alpha = 0.06f),
                    radius = size.height * 0.66f,
                    center = center,
                    style = Stroke(hair)
                )
                drawCircle(
                    color = GoldHi.copy(alpha = 0.10f),
                    radius = size.height * 0.40f,
                    center = center,
                    style = Stroke(hair)
                )
                drawLine(
                    brush = Brush.horizontalGradient(
                        listOf(Color.Transparent, GoldHi.copy(alpha = 0.72f), Color.Transparent)
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(size.width, 0f),
                    strokeWidth = hair
                )
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(if (compact) 10.dp else 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(if (compact) 92.dp else 104.dp)
                    .clip(CircleShape)
                    .background(GoldSoft.copy(alpha = 0.45f), CircleShape)
                    .border(1.dp, GoldLine, CircleShape)
                    .padding(if (compact) 6.dp else 8.dp),
                contentAlignment = Alignment.Center
            ) {
                ProgressRing(
                    progress = progress,
                    size = if (compact) 76.dp else 86.dp,
                    strokeWidth = 5.dp,
                    label = "$percent%",
                    sublabel = "slain"
                )
            }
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
    iconRes: Int,
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .panel(shape = RoundedCornerShape(10.dp))
            .padding(horizontal = 4.dp, vertical = 9.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(GoldSoft.copy(alpha = 0.55f), CircleShape)
                .border(1.dp, GoldLine, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = if (valueColor == BoneDim) Ash else Gold,
                modifier = Modifier.size(12.dp)
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall.copy(
                fontFamily = Cinzel,
                fontWeight = FontWeight.SemiBold,
                fontSize = 17.sp,
                lineHeight = 20.sp
            ),
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(1.dp))
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 7.sp,
                lineHeight = 10.sp,
                letterSpacing = 0.9.sp,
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
    iconRes: Int? = null,
    trailing: String? = null,
    compact: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(12.dp)
    Column(modifier = modifier.fillMaxWidth().panel(shape = shape)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = if (compact) 10.dp else 13.dp,
                    end = if (compact) 10.dp else 13.dp,
                    top = if (compact) 8.dp else 11.dp,
                    bottom = if (compact) 7.dp else 9.dp
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            if (iconRes != null) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    tint = Gold,
                    modifier = Modifier.size(13.dp)
                )
            }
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
                .padding(
                    horizontal = if (compact) 10.dp else 13.dp,
                    vertical = if (compact) 8.dp else 10.dp
                ),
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
    dlcTotal: Int,
    compact: Boolean
) {
    HuntCard(
        title = "Tally by Region",
        iconRes = R.drawable.ic_map,
        trailing = "Base $baseKilled/$baseTotal · DLC $dlcKilled/$dlcTotal",
        compact = compact
    ) {
        Column {
            base.forEach { RegionTallyRow(it, dlc = false) }
            if (dlc.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                Box(Modifier.fillMaxWidth().height(1.dp).background(LineSoft))
                Spacer(Modifier.height(7.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        Modifier
                            .size(4.dp)
                            .graphicsLayer { rotationZ = 45f }
                            .background(CrimsonHi)
                    )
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
                }
                Spacer(Modifier.height(2.dp))
                dlc.forEach { RegionTallyRow(it, dlc = true) }
            }
        }
    }
}

@Composable
private fun RegionTallyRow(item: RegionTally, dlc: Boolean) {
    val fraction = if (item.total > 0) item.killed.toFloat() / item.total else 0f
    val done = item.killed >= item.total
    val accent = if (dlc) CrimsonHi else GoldHi
    Column(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Box(
                Modifier
                    .size(5.dp)
                    .graphicsLayer { rotationZ = 45f }
                    .background(if (done) accent else if (item.killed > 0) Gold else LineSoft)
            )
            Text(
                text = item.region.name,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                color = if (item.killed > 0) Bone else BoneDim,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (done) {
                Icon(
                    painterResource(R.drawable.ic_check),
                    contentDescription = "Region cleared",
                    tint = accent,
                    modifier = Modifier.size(11.dp)
                )
            }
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
    unknownCount: Int,
    compact: Boolean
) {
    HuntCard(
        title = "Runes earned",
        iconRes = R.drawable.ic_hunt,
        trailing = "$knownCount bounties",
        compact = compact
    ) {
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
            Box(contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape)
                        .background(GoldSoft.copy(alpha = 0.55f), CircleShape)
                        .border(1.dp, Gold, CircleShape)
                        .padding(4.dp)
                        .border(1.dp, GoldLine, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painterResource(R.drawable.ic_hunt),
                        contentDescription = null,
                        tint = GoldHi,
                        modifier = Modifier.size(22.dp)
                    )
                }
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
    onOtherDelta: (Int) -> Unit,
    compact: Boolean
) {
    HuntCard(
        title = "Death Log",
        iconRes = R.drawable.ic_tomb,
        trailing = if (totalDeaths > 0) "${formatNumber(totalDeaths)} recorded" else "None yet",
        compact = compact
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

@Composable
private fun TitleMilestonesCard(currentIndex: Int, compact: Boolean) {
    HuntCard(
        title = "Title milestones",
        iconRes = R.drawable.ic_check,
        trailing = "${currentIndex + 1} / ${HuntRules.TITLES.size} reached",
        compact = compact
    ) {
        Column {
            HuntRules.TITLES.forEachIndexed { index, milestone ->
                val reached = index <= currentIndex
                val current = index == currentIndex
                val accent = when {
                    current -> GoldHi
                    reached -> Gold
                    else -> AshDim
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(if (current) 14.dp else 12.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        current -> GoldSoft
                                        reached -> Panel
                                        else -> Color.Transparent
                                    },
                                    CircleShape
                                )
                                .border(
                                    1.dp,
                                    when {
                                        current -> GoldHi
                                        reached -> Gold
                                        else -> LineSoft
                                    },
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (reached) {
                                Icon(
                                    painterResource(R.drawable.ic_check),
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(if (current) 8.dp else 7.dp)
                                )
                            } else {
                                Box(
                                    Modifier
                                        .size(3.dp)
                                        .clip(CircleShape)
                                        .background(AshDim)
                                )
                            }
                        }
                        if (index < HuntRules.TITLES.lastIndex) {
                            Box(
                                Modifier
                                    .padding(vertical = 2.dp)
                                    .width(1.dp)
                                    .height(15.dp)
                                    .background(if (index + 1 <= currentIndex) Gold.copy(alpha = 0.6f) else LineSoft)
                            )
                        }
                    }
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .padding(bottom = if (index == HuntRules.TITLES.lastIndex) 0.dp else 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = milestone.name,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 12.sp,
                                lineHeight = 16.sp,
                                fontWeight = if (current) FontWeight.SemiBold else FontWeight.Normal
                            ),
                            color = when {
                                current -> GoldHi
                                reached -> Bone
                                else -> Ash
                            },
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "${milestone.percent}%",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.5.sp,
                                letterSpacing = 0.3.sp,
                                fontWeight = if (current) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = if (reached) accent else AshDim,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HuntActionsCard(
    onViewSlain: () -> Unit,
    onReset: () -> Unit,
    compact: Boolean
) {
    HuntCard(title = "Hunt Ledger", iconRes = R.drawable.ic_armory, compact = compact) {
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
