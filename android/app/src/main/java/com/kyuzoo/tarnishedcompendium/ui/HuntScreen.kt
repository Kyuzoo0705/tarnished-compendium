package com.kyuzoo.tarnishedcompendium.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material3.LinearProgressIndicator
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
            // Title hero
            Box(Modifier.fillMaxWidth().panel(shape = RoundedCornerShape(10.dp))) {
                Column(Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        ProgressRing(
                            progress = overall,
                            size = 82.dp,
                            strokeWidth = 5.dp,
                            label = "$overallPct%",
                            sublabel = "Slain"
                        )
                        Column(Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_hunt),
                                    contentDescription = null,
                                    tint = Gold,
                                    modifier = Modifier.size(13.dp)
                                )
                                SectionLabel("The hunt so far")
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = titleProgress.current.name,
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontSize = 24.sp,
                                    lineHeight = 28.sp
                                ),
                                color = GoldHi
                            )
                            Spacer(Modifier.height(6.dp))
                            val next = titleProgress.next
                            if (next != null) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "Next: ${next.name}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Bone,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "$killedCount / ${titleProgress.nextNeed}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = Ash
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                LinearProgressIndicator(
                                    progress = { titleProgress.fraction },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(5.dp)
                                        .clip(RoundedCornerShape(3.dp)),
                                    color = GoldHi,
                                    trackColor = GoldSoft
                                )
                                Spacer(Modifier.height(5.dp))
                                val remaining = (titleProgress.nextNeed - killedCount).coerceAtLeast(0)
                                Text(
                                    text = "$remaining more ${if (remaining == 1) "boss" else "bosses"} to reach ${next.name}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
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
                    Spacer(Modifier.height(14.dp))
                    Box(Modifier.fillMaxWidth().height(1.dp).background(LineSoft))
                    Spacer(Modifier.height(12.dp))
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

            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val wide = maxWidth >= 620.dp
                if (wide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HuntStatCard(
                            label = "Foes slain",
                            value = "$killedCount / $total",
                            caption = "$overallPct% of the compendium",
                            iconRes = R.drawable.ic_skull,
                            modifier = Modifier.weight(1f)
                        )
                        HuntStatCard(
                            label = "Runes earned",
                            value = formatNumber(runes.total),
                            caption = if (runes.unknownCount > 0) {
                                "${runes.knownCount} known · ${runes.unknownCount} unknown"
                            } else {
                                "${runes.knownCount} known bounties"
                            },
                            iconRes = R.drawable.ic_hunt,
                            modifier = Modifier.weight(1f)
                        )
                        HuntStatCard(
                            label = "Deaths recorded",
                            value = formatNumber(totalDeaths),
                            caption = if (topDeaths.isEmpty()) "No deaths marked yet" else "${topDeaths.size} foes with tallies",
                            iconRes = R.drawable.ic_tomb,
                            modifier = Modifier.weight(1f)
                        )
                        HuntStatCard(
                            label = "Main bosses",
                            value = "$mainKilled / ${data.meta.mains}",
                            caption = "Main-line foes fallen",
                            iconRes = R.drawable.ic_sword,
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            HuntStatCard(
                                label = "Foes slain",
                                value = "$killedCount / $total",
                                caption = "$overallPct% of the compendium",
                                iconRes = R.drawable.ic_skull,
                                modifier = Modifier.weight(1f)
                            )
                            HuntStatCard(
                                label = "Runes earned",
                                value = formatNumber(runes.total),
                                caption = if (runes.unknownCount > 0) {
                                    "${runes.knownCount} known · ${runes.unknownCount} unknown"
                                } else {
                                    "${runes.knownCount} known bounties"
                                },
                                iconRes = R.drawable.ic_hunt,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            HuntStatCard(
                                label = "Deaths recorded",
                                value = formatNumber(totalDeaths),
                                caption = if (topDeaths.isEmpty()) "No deaths marked yet" else "${topDeaths.size} foes with tallies",
                                iconRes = R.drawable.ic_tomb,
                                modifier = Modifier.weight(1f)
                            )
                            HuntStatCard(
                                label = "Main bosses",
                                value = "$mainKilled / ${data.meta.mains}",
                                caption = "Main-line foes fallen",
                                iconRes = R.drawable.ic_sword,
                                modifier = Modifier.weight(1f)
                            )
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
                    LinearProgressIndicator(
                        progress = { overall },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = GoldHi,
                        trackColor = GoldSoft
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

            Spacer(Modifier.height(12.dp))

            // Tally by region
            Box(Modifier.fillMaxWidth().panel(shape = RoundedCornerShape(10.dp))) {
                Column(Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SectionLabel("Tally by region", Modifier.weight(1f))
                        Text(
                            text = "$killedCount / $total",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = Ash
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    tabTallies.forEachIndexed { index, (tab, k, c) ->
                        if (index > 0) Spacer(Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = shortTabName(tab.id, tab.name),
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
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
                        Spacer(Modifier.height(5.dp))
                        LinearProgressIndicator(
                            progress = { if (c > 0) k.toFloat() / c else 0f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp)),
                            color = if (k > 0) GoldHi else GoldLine,
                            trackColor = GoldSoft
                        )
                    }
                }
            }

            if (topDeaths.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                Box(Modifier.fillMaxWidth().panel(shape = RoundedCornerShape(10.dp))) {
                    Column(Modifier.padding(14.dp)) {
                        SectionLabel("Where you fell most")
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
private fun HuntStatCard(
    label: String,
    value: String,
    caption: String,
    iconRes: Int,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .panel(shape = RoundedCornerShape(10.dp))
            .padding(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                painterResource(iconRes),
                contentDescription = null,
                tint = Gold,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 9.5.sp,
                    letterSpacing = 1.3.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = Ash,
                maxLines = 1
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall.copy(
                fontFamily = Cinzel,
                fontWeight = FontWeight.SemiBold,
                fontSize = 19.sp,
                lineHeight = 23.sp
            ),
            color = Bone,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = caption,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, lineHeight = 15.sp),
            color = Ash,
            maxLines = 2
        )
    }
}
