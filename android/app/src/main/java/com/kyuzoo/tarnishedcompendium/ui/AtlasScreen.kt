package com.kyuzoo.tarnishedcompendium.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.kyuzoo.tarnishedcompendium.CompendiumViewModel
import com.kyuzoo.tarnishedcompendium.R
import com.kyuzoo.tarnishedcompendium.UiState
import com.kyuzoo.tarnishedcompendium.data.Boss
import com.kyuzoo.tarnishedcompendium.data.CompendiumData
import com.kyuzoo.tarnishedcompendium.data.MapTab
import com.kyuzoo.tarnishedcompendium.domain.AtlasLayout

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
    val slainHere = bosses.count { it.id in state.killed }

    val atlasPane: @Composable (Modifier) -> Unit = { paneModifier ->
        Column(
            modifier = paneModifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp)
        ) {
            Spacer(Modifier.height(8.dp))
            FilterChipRow {
                data.tabs.forEach { t ->
                    ChoiceChip(
                        label = "${romanTab(t.id)} · ${shortTabName(t.id, t.name)}",
                        selected = t.id == tab.id,
                        onClick = { vm.setAtlasTab(t.id) }
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            MapPlate(
                tab = tab,
                bosses = bosses,
                positions = positions,
                killed = state.killed,
                selectedId = state.atlasPinId ?: selected?.id,
                onPinClick = { boss -> vm.focusAtlasBoss(boss.id) }
            )
            Spacer(Modifier.height(10.dp))
            Box(Modifier.fillMaxWidth().panel(shape = RoundedCornerShape(10.dp))) {
                Column(Modifier.padding(12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "${romanTab(tab.id)} · ${tab.name}",
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp),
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
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 17.sp),
                        color = Ash
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "${tab.main} main bosses · ${tab.count - tab.main} mini-bosses · $slainHere slain here",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            letterSpacing = 0.4.sp,
                            fontWeight = FontWeight.Normal
                        ),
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
                    text = "Tap a pin to inspect a boss. Filled gold pins are slain; hollow pins are still standing.",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp, lineHeight = 17.sp),
                    color = Ash
                )
            }
            Spacer(Modifier.height(6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.padding(vertical = 6.dp)
            ) {
                LegendMarker(filled = false, label = "Still standing")
                LegendMarker(filled = true, label = "Slain")
                LegendMarker(filled = false, label = "Main boss", large = true)
            }
            Spacer(Modifier.height(10.dp))
        }
    }

    if (dualPane) {
        Row(modifier = modifier.fillMaxSize()) {
            atlasPane(Modifier.weight(0.54f).fillMaxHeight())
            Box(Modifier.width(1.dp).fillMaxHeight().background(LineSoft))
            if (selected != null) {
                val regionName = regionNames[selected.region] ?: selected.region
                BossDossier(
                    boss = selected,
                    regionName = regionName,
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
                        .padding(horizontal = 16.dp)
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
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(4f / 3f)
            .clip(shape)
            .background(Ink, shape)
            .border(1.dp, GoldLine, shape)
    ) {
        AssetImage(
            path = "maps/tab-${tab.id.toString().padStart(2, '0')}.webp",
            contentDescription = "Map of ${tab.name}",
            modifier = Modifier.fillMaxSize(),
            alpha = 0.95f
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color.Transparent, Ink.copy(alpha = 0.22f))))
        )
        val slainHere = bosses.count { it.id in killed }
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Ink.copy(alpha = 0.76f))
                .border(1.dp, LineSoft, RoundedCornerShape(4.dp))
                .padding(horizontal = 7.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_hunt),
                contentDescription = null,
                tint = Gold,
                modifier = Modifier.size(10.dp)
            )
            Text(
                text = "$slainHere / ${bosses.size} SLAIN",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 8.5.sp,
                    letterSpacing = 1.1.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = GoldHi
            )
        }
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
                        .zIndex(if (isSelected) 2f else 1f)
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
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Ink.copy(alpha = 0.55f))
                                .border(1.5.dp, GoldHi, CircleShape)
                        )
                    }
                    val diamondShape = RoundedCornerShape(1.dp)
                    Box(
                        modifier = Modifier
                            .size(if (boss.isMain) 13.dp else 9.dp)
                            .rotate(45f)
                            .clip(diamondShape)
                            .then(
                                if (isKilled) Modifier.background(GoldHi, diamondShape)
                                else Modifier.background(Ink.copy(alpha = 0.78f), diamondShape)
                            )
                            .border(1.5.dp, if (isKilled) GoldHi else Gold, diamondShape)
                    )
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
    Box(Modifier.fillMaxWidth().panel(shape = RoundedCornerShape(10.dp))) {
        Column(Modifier.padding(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(78.dp)
                        .height(48.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .border(1.dp, LineSoft, RoundedCornerShape(5.dp))
                ) {
                    AssetImage(
                        path = "bosses/${boss.id}.webp",
                        contentDescription = "Artwork of ${boss.name}",
                        modifier = Modifier.fillMaxSize(),
                        alpha = if (killed) 0.55f else 1f
                    )
                }
                Column(Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = boss.name,
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp, lineHeight = 19.sp),
                            color = if (killed) BoneDim else Bone,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (boss.isDlc) TagBadge("DLC")
                    }
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = "${boss.location} · $regionName",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Normal
                        ),
                        color = Ash,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = "${boss.type} · ${if (boss.isMain) "Main boss" else "Mini-boss"} · " + runesLabel(boss.runes),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = GoldHi,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onToggleKilled,
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (killed) Umber2 else Gold,
                        contentColor = if (killed) Bone else Ink
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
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
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, GoldLine),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldHi),
                    contentPadding = PaddingValues(horizontal = 14.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("Dossier", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun LegendMarker(filled: Boolean, label: String, large: Boolean = false) {
    val shape = RoundedCornerShape(1.dp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(Modifier.size(14.dp), contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier
                    .size(if (large) 10.dp else 8.dp)
                    .rotate(45f)
                    .clip(shape)
                    .then(
                        if (filled) Modifier.background(GoldHi, shape)
                        else Modifier.background(Ink, shape)
                    )
                    .border(1.2.dp, if (filled) GoldHi else Gold, shape)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.5.sp,
                letterSpacing = 0.3.sp,
                fontWeight = FontWeight.Normal
            ),
            color = Ash
        )
    }
}
