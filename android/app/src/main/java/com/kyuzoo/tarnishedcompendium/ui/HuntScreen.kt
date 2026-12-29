package com.kyuzoo.tarnishedcompendium.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyuzoo.tarnishedcompendium.CompendiumViewModel
import com.kyuzoo.tarnishedcompendium.R
import com.kyuzoo.tarnishedcompendium.UiState
import com.kyuzoo.tarnishedcompendium.data.CompendiumData
import com.kyuzoo.tarnishedcompendium.domain.HuntRules
import com.kyuzoo.tarnishedcompendium.domain.formatNumber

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
    val totalDeaths = state.deaths.values.sum()
    val regionNames = remember(data) { data.regions.associate { it.id to it.name } }
    val mainKilled = remember(data, state.killed) {
        data.bosses.count { it.isMain && it.id in state.killed }
    }
    val miniKilled = killedCount - mainKilled
    val dlcKilled = remember(data, state.killed) {
        data.bosses.count { it.isDlc && it.id in state.killed }
    }
    val left = (total - killedCount).coerceAtLeast(0)
    val tabTallies = remember(data, state.killed) {
        data.tabs.map { tab ->
            val bosses = data.bosses.filter { it.tab == tab.id }
            Triple(tab, bosses.count { it.id in state.killed }, bosses.size)
        }
    }
    val topDeaths = remember(state.deaths, data) {
        state.deaths.entries
            .sortedByDescending { it.value }
            .take(5)
            .mapNotNull { entry -> data.bossById[entry.key]?.let { it to entry.value } }
    }
    val overall = if (total > 0) killedCount.toFloat() / total else 0f
    val overallPct = if (total > 0) killedCount * 100 / total else 0
    var confirmReset by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 900.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp)
                .padding(top = 12.dp, bottom = 24.dp)
        ) {
            // Overview panel, mirroring the web stats panel.
            Box(Modifier.fillMaxWidth().panel(shape = RoundedCornerShape(10.dp))) {
                Column(Modifier.padding(14.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        ProgressRing(
                            progress = overall,
                            size = 96.dp,
                            strokeWidth = 5.dp,
                            label = "$overallPct%",
                            sublabel = "of the hunt"
                        )
                        Column(Modifier.weight(1f)) {
                            SectionLabel("Current title")
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = titleProgress.current.name,
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontSize = 23.sp,
                                    lineHeight = 27.sp
                                ),
                                color = GoldHi
                            )
                            Spacer(Modifier.height(7.dp))
                            val next = titleProgress.next
                            if (next != null) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "Next: ${next.name}",
                                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 12.5.sp),
                                        color = Bone,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "$killedCount / ${titleProgress.nextNeed}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = Ash
                                    )
                                }
                                Spacer(Modifier.height(5.dp))
                                ProgressBar(progress = titleProgress.fraction, height = 5.dp)
                                Spacer(Modifier.height(5.dp))
                                val remaining = (titleProgress.nextNeed - killedCount).coerceAtLeast(0)
                                Text(
                                    text = "$remaining more ${if (remaining == 1) "boss" else "bosses"} to reach ${next.name}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, lineHeight = 15.sp),
                                    color = Ash
                                )
                            } else {
                                Text(
                                    text = "Every foe has fallen. The Elden Throne is yours.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Parch
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Box(Modifier.fillMaxWidth().height(1.dp).background(LineSoft))
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            SectionLabel("Runes earned")
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = formatNumber(runes.total),
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontSize = 21.sp,
                                    lineHeight = 25.sp
                                ),
                                color = GoldHi
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = if (runes.unknownCount > 0) {
                                    "${runes.knownCount} known · ${runes.unknownCount} unknown bounties"
                                } else {
                                    "${runes.knownCount} bounties recorded"
                                },
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                color = Ash
                            )
                        }
                        Icon(
                            painter = painterResource(R.drawable.ic_hunt),
                            contentDescription = null,
                            tint = Gold,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HuntStatCell(
                            label = "Total bosses",
                            value = total.toString(),
                            sub = "${data.meta.base} base · ${data.meta.dlc} Shadow of the Erdtree",
                            modifier = Modifier.weight(1f)
                        )
                        HuntStatCell(
                            label = "Main bosses",
                            value = data.meta.mains.toString(),
                            sub = "Legends, Gods & Great Enemies",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HuntStatCell(
                            label = "Mini-bosses",
                            value = data.meta.minis.toString(),
                            sub = "Field foes, invaders, contracts & NPCs",
                            modifier = Modifier.weight(1f)
                        )
                        HuntStatCell(
                            label = "Slain",
                            value = killedCount.toString(),
                            sub = "$mainKilled main · $miniKilled mini",
                            valueColor = CrimsonInk,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HuntStatCell(
                            label = "Not killed",
                            value = left.toString(),
                            sub = when {
                                killedCount == 0 -> "The hunt has not yet begun"
                                left == 0 -> "Every foe has fallen"
                                else -> "Still standing between you and the throne"
                            },
                            modifier = Modifier.weight(1f)
                        )
                        HuntStatCell(
                            label = "Shadow of the Erdtree",
                            value = data.meta.dlc.toString(),
                            sub = "$dlcKilled DLC bosses slain",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HuntStatCell(
                            label = "Deaths",
                            value = formatNumber(totalDeaths),
                            sub = if (totalDeaths == 0) {
                                "No deaths recorded yet"
                            } else {
                                "${state.deaths.size} foes with tallies"
                            },
                            valueColor = if (totalDeaths > 0) CrimsonInk else Bone,
                            modifier = Modifier.weight(1f)
                        )
                        HuntStatCell(
                            label = "Maps charted",
                            value = data.tabs.size.toString(),
                            sub = "${data.tabs.count { tab -> tabTallies.any { it.first.id == tab.id && it.second > 0 } }} with slain foes",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(Modifier.height(12.dp))
                    Box(Modifier.fillMaxWidth().height(1.dp).background(LineSoft))
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SectionLabel("Bosses per map", Modifier.weight(1f))
                        Text(
                            text = "$killedCount / $total",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = Ash
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    tabTallies.forEachIndexed { index, (tab, k, c) ->
                        if (index > 0) Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = shortTabName(tab.id, tab.name),
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp),
                                color = if (k > 0) Bone else BoneDim,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "$k / $c",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                color = if (k > 0) GoldHi else Ash
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        ProgressBar(
                            progress = if (c > 0) k.toFloat() / c else 0f,
                            height = 4.dp,
                            color = if (k > 0) GoldHi else GoldLine
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Title ladder
            Box(Modifier.fillMaxWidth().panel(shape = RoundedCornerShape(10.dp))) {
                Column(Modifier.padding(14.dp)) {
                    SectionLabel("Title milestones")
                    Spacer(Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        HuntRules.TITLES.forEachIndexed { index, milestone ->
                            val reached = index <= titleProgress.index
                            val current = index == titleProgress.index
                            val shape = RoundedCornerShape(4.dp)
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
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (reached) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_check),
                                        contentDescription = null,
                                        tint = if (current) GoldHi else Gold,
                                        modifier = Modifier.size(10.dp)
                                    )
                                }
                                Text(
                                    text = "${milestone.percent}% ${milestone.name}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        letterSpacing = 0.4.sp
                                    ),
                                    color = when {
                                        current -> GoldHi
                                        reached -> BoneDim
                                        else -> AshDim
                                    }
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Completion and actions
            Box(Modifier.fillMaxWidth().panel(shape = RoundedCornerShape(10.dp))) {
                Column(Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SectionLabel("Compendium completion", Modifier.weight(1f))
                        Text(
                            text = "$overallPct%",
                            style = MaterialTheme.typography.labelLarge,
                            color = GoldHi
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "$killedCount of $total bosses slain",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Bone
                    )
                    Spacer(Modifier.height(8.dp))
                    ProgressBar(
                        progress = overall,
                        height = 5.dp
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = vm::viewSlainFoes,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, GoldLine),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldHi),
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(
                                painterResource(R.drawable.ic_skull),
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Slain foes", style = MaterialTheme.typography.labelLarge)
                        }
                        OutlinedButton(
                            onClick = { confirmReset = true },
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, Crimson.copy(alpha = 0.65f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonInk),
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(
                                painterResource(R.drawable.ic_reset),
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Reset", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            if (topDeaths.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                Box(Modifier.fillMaxWidth().panel(shape = RoundedCornerShape(10.dp))) {
                    Column(Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            SectionLabel("Death log · Where you fell most", Modifier.weight(1f))
                            Text(
                                text = formatNumber(totalDeaths),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = CrimsonInk
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        topDeaths.forEachIndexed { index, (boss, deaths) ->
                            if (index > 0) {
                                Box(Modifier.fillMaxWidth().height(1.dp).background(LineSoft))
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(64.dp)
                                        .height(40.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .border(1.dp, LineSoft, RoundedCornerShape(4.dp))
                                ) {
                                    AssetImage(
                                        path = "bosses/${boss.id}.webp",
                                        contentDescription = null,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = boss.name,
                                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.5.sp),
                                        color = Bone,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${boss.location} · ${regionNames[boss.region] ?: boss.region}",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Normal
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
                                        color = CrimsonInk
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Text(
                text = "Runes earned are the in-game bounties of the bosses marked slain. " +
                    "Unmarking a boss removes its bounty; marking it again pays once.",
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp, lineHeight = 17.sp),
                color = Ash
            )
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
private fun HuntStatCell(
    label: String,
    value: String,
    sub: String,
    modifier: Modifier = Modifier,
    valueColor: Color = Bone
) {
    Column(
        modifier = modifier
            .panel(shape = RoundedCornerShape(9.dp))
            .padding(horizontal = 11.dp, vertical = 9.dp)
    ) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 8.5.sp,
                letterSpacing = 1.2.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = Ash,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall.copy(
                fontFamily = Cinzel,
                fontWeight = FontWeight.SemiBold,
                fontSize = 20.sp,
                lineHeight = 23.sp
            ),
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = sub,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.5.sp, lineHeight = 14.sp),
            color = Ash,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}
