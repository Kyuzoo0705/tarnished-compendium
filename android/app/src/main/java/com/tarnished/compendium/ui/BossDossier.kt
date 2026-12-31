package com.tarnished.compendium.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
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
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tarnished.compendium.R
import com.tarnished.compendium.data.Boss

private val HeroScrim = MediaScrim
private val RouteBrush = Brush.horizontalGradient(
    listOf(Gold.copy(alpha = 0.10f), Gold.copy(alpha = 0.02f))
)

private fun guideSteps(text: String): List<String> {
    val trimmed = text.trim()
    if (trimmed.isEmpty()) return emptyList()
    val lines = trimmed.split(Regex("\\n+")).map { it.trim() }.filter { it.isNotEmpty() }
    if (lines.size > 1) return lines
    val sentences = Regex("[^.!?]+[.!?]+(?:\\s|$)|[^.!?]+$")
        .findAll(trimmed)
        .map { it.value.trim() }
        .filter { it.isNotEmpty() }
        .toList()
    if (sentences.size <= 2) return listOf(trimmed)
    return sentences.chunked(2).map { it.joinToString(" ") }
}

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
    val motion = LocalMotionEnabled.current
    val hapticsOn = LocalHapticsEnabled.current
    val haptic = LocalHapticFeedback.current
    val tick: () -> Unit = {
        if (hapticsOn) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    }
    val heroDrift = if (motion) {
        val transition = rememberInfiniteTransition(label = "heroDrift")
        val drift by transition.animateFloat(
            initialValue = 1f,
            targetValue = 1.06f,
            animationSpec = infiniteRepeatable(
                animation = tween(14000, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "heroScale"
        )
        drift
    } else {
        1f
    }
    val bounce = remember { Animatable(1f) }
    val slash = rememberSlainSlash(killed, motion)
    var lastKilled by remember(boss.id) { mutableStateOf(killed) }
    LaunchedEffect(boss.id, killed) {
        if (lastKilled != killed) {
            lastKilled = killed
            if (motion && killed) {
                bounce.snapTo(1f)
                bounce.animateTo(1.08f, tween(120))
                bounce.animateTo(1f, spring(dampingRatio = 0.42f, stiffness = 320f))
            }
        }
    }

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(bottom = 28.dp)
    ) {
        // Hero banner: artwork, scrim, identity.
        val heroShape = RoundedCornerShape(10.dp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 10f)
                .clip(heroShape)
                .border(1.dp, GoldLine, heroShape)
        ) {
            AssetImage(
                path = "bosses/${boss.id}.webp",
                contentDescription = "Artwork of ${boss.name}",
                modifier = Modifier.fillMaxSize().graphicsLayer {
                    scaleX = heroDrift
                    scaleY = heroDrift
                },
                contentScale = ContentScale.Crop
            )
            Box(Modifier.fillMaxSize().background(HeroScrim))
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(58.dp)
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Panel)))
            )
            if (killed) {
                Box(Modifier.fillMaxSize().background(Color(0x33080605)))
                SlainSeal(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .graphicsLayer {
                            scaleX = bounce.value
                            scaleY = bounce.value
                            translationY = -18.dp.toPx()
                        }
                )
            }
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .fillMaxWidth()
                    .padding(start = 8.dp, end = 12.dp, top = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onClose != null) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable(role = Role.Button, onClickLabel = "Close dossier", onClick = onClose),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Color(0x9E080605), CircleShape)
                                .border(1.dp, Gold.copy(alpha = 0.34f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painterResource(R.drawable.ic_chev_left),
                                contentDescription = null,
                                tint = OnMedia,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                } else {
                    SectionLabel("Dossier", Modifier.padding(start = 4.dp), color = MediaGold)
                }
                Spacer(Modifier.weight(1f))
                StatusStamp(killed)
            }
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 14.dp, bottom = 38.dp, top = 52.dp)
            ) {
                Text(
                    text = "${regionName.uppercase()} · ${boss.type.uppercase()}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.sp,
                        letterSpacing = 1.5.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = MediaGold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = boss.name,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontSize = 23.sp,
                        lineHeight = 27.sp
                    ),
                    color = if (killed) OnMediaDim else OnMedia,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.slainSlash(progress = slash, visible = killed)
                )
                Spacer(Modifier.height(7.dp))
                FlowRow(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TagBadge(
                        text = if (boss.isMain) "Main boss" else "Field boss",
                        contentColor = if (boss.isMain) GoldInk else OnMedia,
                        background = if (boss.isMain) Gold else Color(0xB3080605),
                        borderColor = if (boss.isMain) GoldHi else Color(0x66D9CCBB)
                    )
                    if (boss.isDlc) {
                        TagBadge(
                            text = "DLC",
                            contentColor = DlcInk,
                            background = DlcSoft,
                            borderColor = Crimson.copy(alpha = 0.55f)
                        )
                    }
                    if (boss.tags.any { it == "evergaol" }) {
                        TagBadge(
                            text = "Evergaol",
                            contentColor = OnMedia,
                            background = Color(0xB3080605),
                            borderColor = Color(0x66D9CCBB)
                        )
                    }
                    DifficultyPips(
                        boss.diff,
                        activeColor = MediaGold,
                        inactiveColor = Color(0x55D9CCBB)
                    )
                    Text(
                        text = "${boss.diff} / 5",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = OnMediaDim,
                        maxLines = 1
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // Actions: primary kill toggle + deaths stepper.
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val actionShape = RoundedCornerShape(8.dp)
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
                    .graphicsLayer {
                        scaleX = bounce.value
                        scaleY = bounce.value
                    }
                    .clip(actionShape)
                    .then(
                        if (killed) Modifier.background(CrimsonSoft, actionShape)
                        else Modifier.background(GoldGrad, actionShape)
                    )
                    .border(
                        1.dp,
                        if (killed) CrimsonHi.copy(alpha = 0.8f) else GoldHi,
                        actionShape
                    )
                    .clickable(
                        role = Role.Button,
                        onClickLabel = if (killed) "Mark as not slain" else "Mark as slain",
                        onClick = {
                            tick()
                            onToggleKilled()
                        }
                    ),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    painterResource(if (killed) R.drawable.ic_dmg_slash else R.drawable.ic_sword),
                    contentDescription = null,
                    tint = if (killed) CrimsonInk else GoldInk,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(Modifier.width(7.dp))
                Text(
                    text = if (killed) "Slain" else "Mark slain",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = 11.5.sp,
                        letterSpacing = 1.2.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = if (killed) CrimsonInk else GoldInk,
                    maxLines = 1
                )
            }
            DeathsStepper(deaths = deaths, onDelta = onDeathDelta)
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = onShowOnMap,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, Gold.copy(alpha = 0.3f)),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = BoneDim)
        ) {
            Icon(
                painterResource(R.drawable.ic_pin),
                contentDescription = null,
                tint = Gold,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(7.dp))
            Text(
                text = "Show on map",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 11.5.sp,
                    letterSpacing = 1.2.sp,
                    fontWeight = FontWeight.SemiBold
                )
            )
        }

        Spacer(Modifier.height(12.dp))

        // Fact grid.
        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            StatCell(
                label = "Location",
                value = "${boss.location}  ·  $regionName",
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                StatCell(
                    label = "Runes",
                    value = runesLabel(boss.runes),
                    valueColor = if (boss.runes != null && boss.runes > 0) GoldHi else Bone,
                    modifier = Modifier.weight(1f)
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(5.dp))
                        .background(Panel.copy(alpha = 0.72f), RoundedCornerShape(5.dp))
                        .border(1.dp, LineSoft, RoundedCornerShape(5.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    SectionLabel("Difficulty", color = Ash)
                    Spacer(Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        DifficultyPips(boss.diff)
                        Text(
                            text = "${boss.diff} / 5",
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                            color = Bone
                        )
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                StatCell(label = "Type", value = boss.type, modifier = Modifier.weight(1f))
                StatCell(
                    label = "Status",
                    value = if (killed) "Slain" else "Still standing",
                    valueColor = if (killed) CrimsonInk else Bone,
                    valueIcon = if (killed) R.drawable.ic_dmg_slash else R.drawable.ic_sword,
                    valueIconTint = if (killed) CrimsonInk else Ash,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                StatCell(
                    label = "Area map",
                    value = "${romanTab(boss.tab)} · $tabName",
                    modifier = Modifier.weight(1f)
                )
                StatCell(
                    label = "Progression",
                    value = "#${boss.order} of $totalBosses in story order",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        if (boss.route.isNotBlank()) {
            RouteCard(boss.route)
        }

        if (boss.guide.prep.isNotBlank()) {
            Spacer(Modifier.height(12.dp))
            InfoCard("Preparation", R.drawable.ic_shield, boss.guide.prep)
        }

        val steps = guideSteps(boss.guide.kill)
        if (steps.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Icon(
                    painterResource(R.drawable.ic_sword),
                    contentDescription = null,
                    tint = Gold,
                    modifier = Modifier.size(14.dp)
                )
                SectionLabel("The fight")
            }
            Spacer(Modifier.height(7.dp))
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                steps.forEachIndexed { index, step ->
                    val shape = RoundedCornerShape(6.dp)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(shape)
                            .background(Panel.copy(alpha = 0.66f), shape)
                            .border(1.dp, LineSoft, shape)
                            .padding(horizontal = 11.dp, vertical = 10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(19.dp)
                                    .rotate(45f)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(GoldGrad, RoundedCornerShape(2.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = (index + 1).toString(),
                                    modifier = Modifier.rotate(-45f),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 8.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        letterSpacing = 0.sp
                                    ),
                                    color = GoldInk
                                )
                            }
                            SectionLabel(if (steps.size > 1) "Step ${index + 1}" else "The gameplan")
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = step,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 13.sp,
                                lineHeight = 20.5.sp
                            ),
                            color = BoneDim
                        )
                    }
                }
            }
        }

        if (boss.tip.note.isNotBlank()) {
            Spacer(Modifier.height(12.dp))
            InfoCard("Tarnished note", R.drawable.ic_weak, boss.tip.note)
        }

        val hasCombos = boss.tip.deals.isNotEmpty() || boss.tip.weak.isNotEmpty() || boss.tip.resist.isNotEmpty()
        if (hasCombos) {
            Spacer(Modifier.height(12.dp))
            SectionLabel("Damage profile")
            Spacer(Modifier.height(7.dp))
            val shape = RoundedCornerShape(6.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(Panel.copy(alpha = 0.66f), shape)
                    .border(1.dp, LineSoft, shape)
                    .padding(horizontal = 11.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DamageRow("Deals", boss.tip.deals, CrimsonSoft, CrimsonInk)
                DamageRow("Weak to", boss.tip.weak, SageSoft, SageInk)
                DamageRow("Resists", boss.tip.resist, GoldSoft, GoldHi)
            }
        }

        if (boss.loreDesc.isNotBlank()) {
            Spacer(Modifier.height(14.dp))
            Text(
                text = boss.loreDesc,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontFamily = Jost,
                    fontSize = 14.5.sp,
                    lineHeight = 22.sp
                ),
                color = BoneDim
            )
        }

        if (boss.lore.isNotBlank()) {
            Spacer(Modifier.height(14.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Icon(
                    painterResource(R.drawable.ic_tomb),
                    contentDescription = null,
                    tint = Gold,
                    modifier = Modifier.size(14.dp)
                )
                SectionLabel("Lore")
            }
            Spacer(Modifier.height(6.dp))
            boss.lore.split(Regex("\\n\\s*\\n")).filter { it.isNotBlank() }.forEach { paragraph ->
                Text(
                    text = paragraph.trim(),
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontFamily = FellItalic,
                        fontSize = 19.sp,
                        lineHeight = 27.sp
                    ),
                    color = Parch,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }
        }

        val tags = boss.tags.filter { it != "dlc" }
        if (tags.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            SectionLabel("Tags")
            Spacer(Modifier.height(7.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                tags.forEach { tag ->
                    val shape = RoundedCornerShape(4.dp)
                    Text(
                        text = tag,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                        color = BoneDim,
                        modifier = Modifier
                            .clip(shape)
                            .background(Panel, shape)
                            .border(1.dp, LineSoft, shape)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SlainSeal(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(78.dp)
            .graphicsLayer { rotationZ = -8f }
            .clip(CircleShape)
            .background(Color(0xD90B0606), CircleShape)
            .border(2.dp, CrimsonHi.copy(alpha = 0.92f), CircleShape)
            .padding(5.dp)
            .border(1.dp, Crimson.copy(alpha = 0.55f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                painterResource(R.drawable.ic_dmg_slash),
                contentDescription = null,
                tint = CrimsonHi,
                modifier = Modifier.size(24.dp)
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "SLAIN",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    letterSpacing = 2.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = Color(0xFFFFD9D3),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun StatusStamp(slain: Boolean) {
    val shape = RoundedCornerShape(3.dp)
    Row(
        modifier = Modifier
            .clip(shape)
            .then(
                if (slain) Modifier.background(CrimsonGrad, shape)
                else Modifier.background(Color(0x94080605), shape)
            )
            .border(1.dp, if (slain) MediaCrimson.copy(alpha = 0.8f) else OnMediaDim.copy(alpha = 0.45f), shape)
            .padding(horizontal = 9.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (slain) {
            Icon(
                painterResource(R.drawable.ic_dmg_slash),
                contentDescription = null,
                tint = Color(0xFFFFE6E0),
                modifier = Modifier.size(11.dp)
            )
        } else {
            Box(
                Modifier
                    .size(5.dp)
                    .graphicsLayer { rotationZ = 45f }
                    .background(OnMediaDim)
            )
        }
        Text(
            text = if (slain) "SLAIN" else "UNSLAIN",
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 8.5.sp,
                letterSpacing = 1.5.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = if (slain) Color(0xFFFFE6E0) else OnMediaDim,
            maxLines = 1
        )
    }
}

@Composable
private fun StatCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = Bone,
    valueIcon: Int? = null,
    valueIconTint: Color = GoldHi
) {
    val shape = RoundedCornerShape(5.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(Panel.copy(alpha = 0.72f), shape)
            .border(1.dp, LineSoft, shape)
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        SectionLabel(label, color = Ash)
        Spacer(Modifier.height(3.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (valueIcon != null) {
                Icon(
                    painterResource(valueIcon),
                    contentDescription = null,
                    tint = valueIconTint,
                    modifier = Modifier.size(13.dp)
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp, lineHeight = 18.sp),
                color = valueColor
            )
        }
    }
}

@Composable
private fun RouteCard(text: String) {
    val shape = RoundedCornerShape(5.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(RouteBrush, shape)
            .border(1.dp, LineSoft, shape)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)
        ) {
            Box(Modifier.width(2.dp).fillMaxHeight().background(Gold))
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 11.dp, end = 12.dp, top = 10.dp, bottom = 11.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        painterResource(R.drawable.ic_pin),
                        contentDescription = null,
                        tint = Gold,
                        modifier = Modifier.size(13.dp)
                    )
                    SectionLabel("How to reach")
                }
                Spacer(Modifier.height(5.dp))
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 13.sp,
                        lineHeight = 20.sp
                    ),
                    color = BoneDim
                )
            }
        }
    }
}

@Composable
private fun InfoCard(title: String, iconRes: Int, text: String) {
    val shape = RoundedCornerShape(6.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Panel.copy(alpha = 0.66f), shape)
            .border(1.dp, LineSoft, shape)
            .padding(horizontal = 11.dp, vertical = 10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Icon(
                painterResource(iconRes),
                contentDescription = null,
                tint = Gold,
                modifier = Modifier.size(14.dp)
            )
            SectionLabel(title)
        }
        Spacer(Modifier.height(5.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontSize = 13.sp,
                lineHeight = 20.sp
            ),
            color = BoneDim
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DamageRow(
    title: String,
    items: List<String>,
    container: Color,
    content: Color
) {
    if (items.isEmpty()) return
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 8.5.sp,
                letterSpacing = 1.2.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = Ash,
            maxLines = 1,
            modifier = Modifier.width(62.dp).padding(top = 4.dp)
        )
        FlowRow(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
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
    OverlayWindow(
        title = boss.name,
        onDismiss = onDismiss,
        closeDescription = "Close dossier",
        backdrop = Modifier.dossierBackdrop(),
        trailing = {
            if (boss.isDlc) {
                TagBadge("DLC", modifier = Modifier.padding(end = 6.dp))
            }
        }
    ) {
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
            onClose = null,
            modifier = Modifier.fillMaxSize()
        )
    }
}
