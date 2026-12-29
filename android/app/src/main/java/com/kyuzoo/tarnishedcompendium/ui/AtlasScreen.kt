package com.kyuzoo.tarnishedcompendium.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyuzoo.tarnishedcompendium.CompendiumViewModel
import com.kyuzoo.tarnishedcompendium.R
import com.kyuzoo.tarnishedcompendium.UiState
import com.kyuzoo.tarnishedcompendium.data.Boss
import com.kyuzoo.tarnishedcompendium.data.CompendiumData
import com.kyuzoo.tarnishedcompendium.data.MapTab
import com.kyuzoo.tarnishedcompendium.domain.AtlasLayout
import com.kyuzoo.tarnishedcompendium.domain.formatNumber

@Composable
fun AtlasScreen(
    data: CompendiumData,
    state: UiState,
    vm: CompendiumViewModel,
    dualPane: Boolean,
    modifier: Modifier = Modifier
) {
    val tab = data.tabById[state.atlasTab] ?: data.tabs.first()
    val regionNames = remember(data) { data.regions.associate { it.id to it.name } }
    val bosses = remember(data, tab.id) { data.bosses.filter { it.tab == tab.id } }
    val positions = remember(tab.id, tab.crop) {
        AtlasLayout.pinPositions(bosses.associate { it.id to (it.x to it.y) }, tab.crop)
    }
    val selected = state.selectedBossId
        ?.let { data.bossById[it] }
        ?.takeIf { it.tab == tab.id }

    val atlasPane: @Composable (Modifier) -> Unit = { paneModifier ->
        Column(
            modifier = paneModifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            ScreenHeading(
                title = "Atlas",
                subtitle = "${data.tabs.size} illustrated area maps · ${state.killed.size} of ${data.bosses.size} slain"
            )
            Spacer(Modifier.height(10.dp))
            FilterChipRow {
                data.tabs.forEach { t ->
                    ChoiceChip(
                        label = "${romanTab(t.id)} · ${shortTabName(t.id, t.name)}",
                        selected = t.id == tab.id,
                        onClick = { vm.setAtlasTab(t.id) }
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            MapPlate(
                tab = tab,
                bosses = bosses,
                positions = positions,
                killed = state.killed,
                selectedId = state.atlasPinId ?: selected?.id,
                onPinClick = { boss -> vm.focusAtlasBoss(boss.id) }
            )
            Spacer(Modifier.height(10.dp))
            Surface(
                color = Umber,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, GoldLine.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "${romanTab(tab.id)} · ${tab.name}",
                            style = MaterialTheme.typography.titleMedium,
                            color = Bone,
                            modifier = Modifier.weight(1f)
                        )
                        TagBadge(
                            text = "${tab.count} foes",
                            contentColor = GoldHi,
                            background = GoldSoft,
                            borderColor = GoldLine
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = tab.blurb,
                        style = MaterialTheme.typography.bodySmall,
                        color = Ash
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "${tab.main} main bosses · ${tab.count - tab.main} mini-bosses · " +
                            "${bosses.count { it.id in state.killed }} slain here",
                        style = MaterialTheme.typography.labelMedium,
                        color = BoneDim
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            if (selected != null) {
                SelectedPinCard(
                    boss = selected,
                    regionName = regionNames[selected.region] ?: selected.region,
                    killed = selected.id in state.killed,
                    onOpen = { vm.openBossOverlay(selected.id) },
                    onToggleKilled = { vm.toggleKilled(selected.id) }
                )
            } else {
                Text(
                    text = "Tap a pin to inspect a boss. Gold pins are still standing; dim pins are slain.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Ash
                )
            }
            Spacer(Modifier.height(6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.padding(vertical = 6.dp)
            ) {
                LegendDot(Gold, "Still standing")
                LegendDot(AshDim, "Slain")
                LegendDot(GoldHi, "Main boss", ring = true)
            }
            Spacer(Modifier.height(10.dp))
        }
    }

    if (dualPane) {
        Row(modifier = modifier.fillMaxSize()) {
            atlasPane(Modifier.weight(0.54f).fillMaxHeight())
            Box(Modifier.width(1.dp).fillMaxHeight().background(GoldLine))
            if (selected != null) {
                BossDossier(
                    boss = selected,
                    regionName = regionNames[selected.region] ?: selected.region,
                    tabName = shortTabName(tab.id, tab.name),
                    totalBosses = data.bosses.size,
                    killed = selected.id in state.killed,
                    deaths = state.deaths[selected.id] ?: 0,
                    onToggleKilled = { vm.toggleKilled(selected.id) },
                    onDeathDelta = { delta -> vm.bumpDeaths(selected.id, delta) },
                    onShowOnMap = { vm.showOnMap(selected.id) },
                    modifier = Modifier
                        .weight(0.46f)
                        .fillMaxHeight()
                        .padding(horizontal = 18.dp)
                )
            } else {
                EmptyDetail(
                    title = "Pick a pin",
                    body = "Tap a boss marker on the map to read its dossier.",
                    modifier = Modifier.weight(0.46f)
                )
            }
        }
    } else {
        atlasPane(modifier.fillMaxSize())
    }
}

@Composable
private fun MapPlate(
    tab: MapTab,
    bosses: List<Boss>,
    positions: Map<String, Pair<Float, Float>>,
    killed: Set<String>,
    selectedId: String?,
    onPinClick: (Boss) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(4f / 3f)
            .background(Charcoal, RoundedCornerShape(14.dp))
    ) {
        AssetImage(
            path = "maps/tab-${tab.id.toString().padStart(2, '0')}.webp",
            contentDescription = "Map of ${tab.name}",
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(14.dp))
                .border(1.dp, GoldLine, RoundedCornerShape(14.dp))
        )
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val w = maxWidth
            val h = maxHeight
            bosses.forEach { boss ->
                val pos = positions[boss.id] ?: return@forEach
                val isSelected = boss.id == selectedId
                val isKilled = boss.id in killed
                val centerX = w * (pos.first / 100f)
                val centerY = h * (pos.second / 100f)
                Box(
                    modifier = Modifier
                        .offset(x = centerX - 24.dp, y = centerY - 24.dp)
                        .size(48.dp)
                        .clip(CircleShape)
                        .semantics {
                            contentDescription = "${boss.name}, ${if (isKilled) "slain" else "still standing"}" +
                                if (boss.isMain) ", main boss" else ""
                            role = Role.Button
                        }
                        .clickable { onPinClick(boss) },
                    contentAlignment = Alignment.Center
                ) {
                    if (isSelected) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Ink.copy(alpha = 0.6f))
                                .border(1.5.dp, GoldHi, CircleShape)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(if (boss.isMain) 16.dp else 12.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    isKilled -> AshDim
                                    isSelected -> GoldHi
                                    else -> Gold
                                }
                            )
                            .border(1.5.dp, Ink, CircleShape)
                    )
                    if (isKilled) {
                        Icon(
                            painter = painterResource(R.drawable.ic_check),
                            contentDescription = null,
                            tint = Ink,
                            modifier = Modifier.size(8.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectedPinCard(
    boss: Boss,
    regionName: String,
    killed: Boolean,
    onOpen: () -> Unit,
    onToggleKilled: () -> Unit
) {
    Surface(
        color = Charcoal,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, GoldLine.copy(alpha = 0.8f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = boss.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = Bone,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (killed) {
                    TagBadge(
                        text = "Slain",
                        contentColor = CrimsonInk,
                        background = CrimsonSoft,
                        borderColor = Crimson.copy(alpha = 0.6f)
                    )
                }
            }
            Spacer(Modifier.height(3.dp))
            Text(
                text = "${boss.location} · $regionName",
                style = MaterialTheme.typography.bodySmall,
                color = Ash
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "${boss.type} · ${if (boss.isMain) "Main boss" else "Mini-boss"} · " + runesLabel(boss.runes),
                style = MaterialTheme.typography.labelMedium,
                color = GoldHi
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onToggleKilled,
                    shape = RoundedCornerShape(24.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (killed) Umber2 else Gold,
                        contentColor = if (killed) Bone else Ink
                    ),
                    modifier = Modifier.height(48.dp).weight(1f)
                ) {
                    Icon(
                        painterResource(if (killed) R.drawable.ic_check else R.drawable.ic_sword),
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (killed) "Slain" else "Mark slain",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
                OutlinedButton(
                    onClick = onOpen,
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, GoldLine),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldHi),
                    modifier = Modifier.height(48.dp).weight(1f)
                ) {
                    Text("Dossier", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String, ring: Boolean = false) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (ring) {
                Box(
                    Modifier
                        .size(15.dp)
                        .clip(CircleShape)
                        .border(1.dp, color, CircleShape)
                )
            }
            Box(
                Modifier
                    .size(if (ring) 9.dp else 10.dp)
                    .clip(CircleShape)
                    .background(color)
            )
        }
        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp), color = Ash)
    }
}
