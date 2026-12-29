package com.kyuzoo.tarnishedcompendium.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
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
    val topDeaths = remember(state.deaths, data) {
        state.deaths.entries
            .sortedByDescending { it.value }
            .take(5)
            .mapNotNull { entry -> data.bossById[entry.key]?.let { it to entry.value } }
    }
    var confirmReset by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        ScreenHeading(
            title = "Hunt",
            subtitle = "Your Tarnished journey, measured in fallen foes"
        )
        Spacer(Modifier.height(12.dp))

        Surface(
            color = Umber,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, Gold),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        painterResource(R.drawable.ic_hunt),
                        contentDescription = null,
                        tint = GoldHi,
                        modifier = Modifier.size(18.dp)
                    )
                    SectionLabel("Current title", Modifier.weight(1f))
                    Text(
                        text = "${titleProgress.current.percent}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = Gold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(GoldSoft)
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = titleProgress.current.name,
                    style = MaterialTheme.typography.headlineMedium.copy(fontSize = 26.sp),
                    color = GoldHi
                )
                Spacer(Modifier.height(12.dp))
                if (titleProgress.next != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Next: ${titleProgress.next.name}",
                            style = MaterialTheme.typography.titleSmall,
                            color = Bone,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "$killedCount / ${titleProgress.nextNeed} bosses",
                            style = MaterialTheme.typography.labelMedium,
                            color = Ash
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { titleProgress.fraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = Gold,
                        trackColor = GoldSoft
                    )
                    Spacer(Modifier.height(6.dp))
                    val remaining = (titleProgress.nextNeed - killedCount).coerceAtLeast(0)
                    Text(
                        text = "$remaining more ${if (remaining == 1) "boss" else "bosses"} to reach ${titleProgress.next.name}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Ash
                    )
                } else {
                    Text(
                        text = "Every foe has fallen. The Elden Throne is yours.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Parch
                    )
                }
                Spacer(Modifier.height(14.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    HuntRules.TITLES.forEachIndexed { index, milestone ->
                        val reached = index <= titleProgress.index
                        val current = index == titleProgress.index
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    when {
                                        current -> GoldSoft
                                        reached -> Umber2
                                        else -> Charcoal
                                    }
                                )
                                .border(
                                    1.dp,
                                    when {
                                        current -> Gold
                                        reached -> GoldLine
                                        else -> GoldLine.copy(alpha = 0.45f)
                                    },
                                    RoundedCornerShape(16.dp)
                                )
                                .padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (reached) {
                                Icon(
                                    painterResource(R.drawable.ic_check),
                                    contentDescription = null,
                                    tint = if (current) GoldHi else Gold,
                                    modifier = Modifier.size(11.dp)
                                )
                            }
                            Text(
                                text = "${milestone.percent}% ${milestone.name}",
                                style = MaterialTheme.typography.labelSmall,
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
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            HuntStatCard(
                label = "Foes slain",
                value = "$killedCount / $total",
                caption = "${if (total > 0) killedCount * 100 / total else 0}% of the compendium",
                iconRes = R.drawable.ic_skull,
                modifier = Modifier.weight(1f)
            )
            HuntStatCard(
                label = "Runes earned",
                value = formatNumber(runes.total),
                caption = buildString {
                    append("${runes.knownCount} slain ").append(if (runes.knownCount == 1) "foe" else "foes")
                    if (runes.unknownCount > 0) append(" · ${runes.unknownCount} unknown")
                },
                iconRes = R.drawable.ic_hunt,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(10.dp))
        HuntStatCard(
            label = "Deaths recorded",
            value = formatNumber(totalDeaths),
            caption = if (topDeaths.isEmpty()) "No deaths marked yet" else "${topDeaths.size} bosses with deaths recorded",
            iconRes = R.drawable.ic_tomb,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(10.dp))
        Surface(
            color = Charcoal,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, GoldLine.copy(alpha = 0.7f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                SectionLabel("Compendium completion")
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "$killedCount of $total bosses slain",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Bone,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = if (total > 0) "${killedCount * 100 / total}%" else "0%",
                        style = MaterialTheme.typography.labelLarge,
                        color = GoldHi
                    )
                }
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { if (total > 0) killedCount.toFloat() / total else 0f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = CrimsonHi,
                    trackColor = CrimsonSoft
                )
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = vm::viewSlainFoes,
                        shape = RoundedCornerShape(24.dp),
                        border = BorderStroke(1.dp, GoldLine),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldHi),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(
                            painterResource(R.drawable.ic_skull),
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Slain foes", style = MaterialTheme.typography.labelLarge)
                    }
                    OutlinedButton(
                        onClick = { confirmReset = true },
                        shape = RoundedCornerShape(24.dp),
                        border = BorderStroke(1.dp, Crimson.copy(alpha = 0.7f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonInk),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(
                            painterResource(R.drawable.ic_reset),
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Reset progress", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        if (topDeaths.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            Surface(
                color = Charcoal,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, GoldLine.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    SectionLabel("Deadliest walls")
                    Spacer(Modifier.height(6.dp))
                    topDeaths.forEachIndexed { index, (boss, deaths) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${index + 1}.",
                                style = MaterialTheme.typography.labelMedium,
                                color = Ash,
                                modifier = Modifier.width(24.dp)
                            )
                            Text(
                                text = boss.name,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Bone,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "$deaths ${if (deaths == 1) "death" else "deaths"}",
                                style = MaterialTheme.typography.labelMedium,
                                color = CrimsonInk
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        Text(
            text = "Runes earned are the in-game bounties of the bosses marked slain. " +
                "Unmarking a boss removes its bounty; marking it again pays once.",
            style = MaterialTheme.typography.bodySmall,
            color = Ash
        )
        Spacer(Modifier.height(20.dp))
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            containerColor = Umber,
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
    Surface(
        color = Charcoal,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, GoldLine.copy(alpha = 0.7f)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    painterResource(iconRes),
                    contentDescription = null,
                    tint = Gold,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = label.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.3.sp),
                    color = Ash
                )
            }
            Spacer(Modifier.height(5.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                color = GoldHi
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = caption,
                style = MaterialTheme.typography.bodySmall,
                color = BoneDim
            )
        }
    }
}
