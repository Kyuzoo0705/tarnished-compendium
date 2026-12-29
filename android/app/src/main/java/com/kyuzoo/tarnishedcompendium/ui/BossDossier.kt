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
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kyuzoo.tarnishedcompendium.R
import com.kyuzoo.tarnishedcompendium.data.Boss

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BossDossier(
    boss: Boss,
    regionName: String,
    tabName: String,
    totalBosses: Int,
    killed: Boolean,
    deaths: Int,
    onToggleKilled: () -> Unit,
    onDeathDelta: (Int) -> Unit,
    onShowOnMap: () -> Unit,
    modifier: Modifier = Modifier,
    onClose: (() -> Unit)? = null
) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(bottom = 28.dp)
    ) {
        if (onClose != null) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SectionLabel("Dossier", Modifier.weight(1f))
                IconButton(onClick = onClose, modifier = Modifier.size(48.dp)) {
                    Icon(
                        painterResource(R.drawable.ic_x),
                        contentDescription = "Close dossier",
                        tint = BoneDim
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
        } else {
            Spacer(Modifier.height(14.dp))
        }

        AssetImage(
            path = "bosses/${boss.id}.webp",
            contentDescription = "Artwork of ${boss.name}",
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(14.dp))
                .border(1.dp, GoldLine, RoundedCornerShape(14.dp))
        )
        Spacer(Modifier.height(12.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val kicker = buildString {
                append("№ ")
                append(boss.n.toString().padStart(3, '0'))
                append(" · ")
                append(boss.type)
                if (boss.isMain) {
                    append(" · Main boss")
                } else if (boss.type != "Miniboss") {
                    append(" · Mini-boss")
                }
            }
            Text(
                text = kicker,
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.1.sp),
                color = Ash,
                modifier = Modifier.weight(1f, fill = false)
            )
            if (boss.isDlc) TagBadge("DLC")
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = boss.name,
            style = MaterialTheme.typography.headlineMedium,
            color = Bone
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = "${boss.location} — $regionName",
            style = MaterialTheme.typography.bodyMedium,
            color = Ash
        )
        Spacer(Modifier.height(14.dp))

        Button(
            onClick = onToggleKilled,
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (killed) Umber2 else Gold,
                contentColor = if (killed) Bone else Ink
            )
        ) {
            Icon(
                painterResource(R.drawable.ic_check),
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (killed) "Mark as not slain" else "Mark as slain",
                style = MaterialTheme.typography.titleSmall
            )
        }
        Spacer(Modifier.height(10.dp))
        DeathsControl(
            deaths = deaths,
            onDelta = onDeathDelta,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(10.dp))
        OutlinedButton(
            onClick = onShowOnMap,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, GoldLine),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldHi)
        ) {
            Icon(
                painterResource(R.drawable.ic_pin),
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text("Show on map", style = MaterialTheme.typography.labelLarge)
        }
        Spacer(Modifier.height(16.dp))

        Surface(
            color = Umber,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, GoldLine.copy(alpha = 0.65f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    FactCell("Location", boss.location, Modifier.weight(1f))
                    FactCell("Region", regionName, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    FactCell("Area map", "${romanTab(boss.tab)} · $tabName", Modifier.weight(1f))
                    FactCell("Type", boss.type, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(Modifier.weight(1f)) {
                        SectionLabel("Difficulty")
                        Spacer(Modifier.height(5.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            DifficultyPips(boss.diff)
                            Text(
                                "${boss.diff} of 5",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Bone
                            )
                        }
                    }
                    FactCell(
                        label = "Runes",
                        value = runesLabel(boss.runes),
                        modifier = Modifier.weight(1f),
                        valueColor = if (boss.runes != null && boss.runes > 0) GoldHi else Ash
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    FactCell("Progression", "#${boss.order} of $totalBosses in story order", Modifier.weight(1f))
                    FactCell(
                        label = "Status",
                        value = if (killed) "Slain" else "Still standing",
                        modifier = Modifier.weight(1f),
                        valueColor = if (killed) CrimsonHi else Bone
                    )
                }
            }
        }

        if (boss.loreDesc.isNotBlank()) {
            Spacer(Modifier.height(16.dp))
            Text(
                text = boss.loreDesc,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontFamily = Cormorant,
                    fontSize = 20.sp,
                    lineHeight = 28.sp
                ),
                color = BoneDim
            )
        }

        if (boss.lore.isNotBlank()) {
            Spacer(Modifier.height(16.dp))
            Text("Lore", style = MaterialTheme.typography.titleLarge, color = GoldHi)
            Spacer(Modifier.height(6.dp))
            boss.lore.split(Regex("\\n\\s*\\n")).filter { it.isNotBlank() }.forEach { paragraph ->
                Text(
                    text = paragraph.trim(),
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontFamily = CormorantItalic,
                        fontSize = 20.sp,
                        lineHeight = 28.sp
                    ),
                    color = Parch,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }
        }

        val hasCombos = boss.tip.deals.isNotEmpty() || boss.tip.weak.isNotEmpty() || boss.tip.resist.isNotEmpty()
        if (hasCombos) {
            Spacer(Modifier.height(8.dp))
            SectionLabel("Combat profile")
            Spacer(Modifier.height(8.dp))
            Surface(
                color = Umber,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, GoldLine.copy(alpha = 0.65f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ComboGroup("Deals", boss.tip.deals, CrimsonSoft, CrimsonInk, R.drawable.ic_sword)
                    ComboGroup("Weak to", boss.tip.weak, GoldSoft, GoldHi, R.drawable.ic_weak)
                    ComboGroup("Resists", boss.tip.resist, Umber2, BoneDim, R.drawable.ic_shield)
                }
            }
        }

        if (boss.route.isNotBlank()) {
            Spacer(Modifier.height(14.dp))
            InfoCard("How to get there", R.drawable.ic_pin, boss.route)
        }
        if (boss.tip.note.isNotBlank()) {
            Spacer(Modifier.height(12.dp))
            InfoCard("Tactics", R.drawable.ic_sword, boss.tip.note)
        }
        if (boss.guide.prep.isNotBlank()) {
            Spacer(Modifier.height(12.dp))
            InfoCard("Preparation", R.drawable.ic_shield, boss.guide.prep)
        }
        if (boss.guide.kill.isNotBlank()) {
            Spacer(Modifier.height(12.dp))
            InfoCard("How to kill", R.drawable.ic_skull, boss.guide.kill)
        }

        val tags = boss.tags.filter { it != "dlc" }
        if (tags.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            SectionLabel("Tags")
            Spacer(Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                tags.forEach { tag ->
                    Text(
                        text = tag,
                        style = MaterialTheme.typography.labelMedium,
                        color = BoneDim,
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(Umber)
                            .border(1.dp, GoldLine, RoundedCornerShape(16.dp))
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun FactCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = Bone
) {
    Column(modifier) {
        SectionLabel(label)
        Spacer(Modifier.height(3.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = valueColor
        )
    }
}

@Composable
private fun DeathsControl(
    deaths: Int,
    onDelta: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(Umber)
            .border(1.dp, GoldLine, RoundedCornerShape(24.dp))
            .padding(start = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painterResource(R.drawable.ic_tomb),
            contentDescription = null,
            tint = Ash,
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text("Deaths", style = MaterialTheme.typography.labelMedium, color = Ash)
        Spacer(Modifier.weight(1f))
        IconButton(
            onClick = { onDelta(-1) },
            enabled = deaths > 0,
            modifier = Modifier.size(48.dp)
        ) {
            Icon(
                painterResource(R.drawable.ic_minus),
                contentDescription = "Remove one death",
                tint = if (deaths > 0) BoneDim else GoldLine
            )
        }
        Text(
            text = deaths.toString(),
            style = MaterialTheme.typography.titleMedium,
            color = Bone,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(min = 24.dp)
        )
        IconButton(
            onClick = { onDelta(1) },
            modifier = Modifier.size(48.dp)
        ) {
            Icon(
                painterResource(R.drawable.ic_plus),
                contentDescription = "Add one death",
                tint = GoldHi
            )
        }
        Spacer(Modifier.width(4.dp))
    }
}

@Composable
private fun InfoCard(title: String, iconRes: Int, text: String) {
    Surface(
        color = Umber,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, GoldLine.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    painterResource(iconRes),
                    contentDescription = null,
                    tint = Gold,
                    modifier = Modifier.size(16.dp)
                )
                Text(title, style = MaterialTheme.typography.titleMedium, color = GoldHi)
            }
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = BoneDim,
                lineHeight = 21.sp
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ComboGroup(
    title: String,
    items: List<String>,
    container: Color,
    content: Color,
    iconRes: Int
) {
    if (items.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                painterResource(iconRes),
                contentDescription = null,
                tint = content,
                modifier = Modifier.size(14.dp)
            )
            Text(title, style = MaterialTheme.typography.labelMedium, color = Ash)
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items.forEach { item ->
                DamageChip(label = item, container = container, content = content)
            }
        }
    }
}

@Composable
fun BossOverlay(
    boss: Boss,
    regionName: String,
    tabName: String,
    totalBosses: Int,
    killed: Boolean,
    deaths: Int,
    onToggleKilled: () -> Unit,
    onDeathDelta: (Int) -> Unit,
    onShowOnMap: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Surface(modifier = Modifier.fillMaxSize(), color = Coal) {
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
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(
                            painterResource(R.drawable.ic_chev_left),
                            contentDescription = "Close dossier",
                            tint = Bone
                        )
                    }
                    Text(
                        text = "Dossier",
                        style = MaterialTheme.typography.titleMedium,
                        color = Bone,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.weight(1f))
                    if (killed) {
                        TagBadge(
                            text = "Slain",
                            contentColor = CrimsonInk,
                            background = CrimsonSoft,
                            borderColor = Crimson.copy(alpha = 0.6f),
                            modifier = Modifier.padding(end = 12.dp)
                        )
                    }
                }
                BossDossier(
                    boss = boss,
                    regionName = regionName,
                    tabName = tabName,
                    totalBosses = totalBosses,
                    killed = killed,
                    deaths = deaths,
                    onToggleKilled = onToggleKilled,
                    onDeathDelta = onDeathDelta,
                    onShowOnMap = onShowOnMap,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                )
            }
        }
    }
}
