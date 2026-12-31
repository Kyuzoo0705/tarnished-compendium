package com.tarnished.compendium.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tarnished.compendium.CompendiumViewModel
import com.tarnished.compendium.R
import com.tarnished.compendium.UiState
import com.tarnished.compendium.data.Boss
import com.tarnished.compendium.data.CompendiumData
import com.tarnished.compendium.data.Region
import com.tarnished.compendium.domain.BossHuntStats
import com.tarnished.compendium.domain.HuntHistory
import com.tarnished.compendium.domain.HuntHistorySummary
import com.tarnished.compendium.domain.HuntRules
import com.tarnished.compendium.domain.HuntSessionSummary
import com.tarnished.compendium.domain.formatNumber
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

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
    val historySummary = remember(state.huntEvents) { HuntHistory.summarize(state.huntEvents) }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val shortLandscape = maxHeight < 480.dp && maxWidth > maxHeight * 1.1f
        val tight = shortLandscape && maxHeight < 390.dp
        val dense = compact || shortLandscape
        val gap = when {
            tight -> 6.dp
            dense -> 7.dp
            else -> 10.dp
        }
        val padH = when {
            tight -> 10.dp
            dense -> 12.dp
            else -> 14.dp
        }
        val padTop = when {
            tight -> 5.dp
            dense -> 8.dp
            else -> 12.dp
        }
        val wide = when (state.layoutHunt) {
            "tablet" -> true
            "small" -> false
            else -> maxWidth >= 720.dp
        }
        val warTable: @Composable () -> Unit = {
            HuntWarTable(
                progress = overall,
                percent = overallPct,
                currentTitle = titleProgress.current.name,
                nextTitle = titleProgress.next?.name,
                nextNeed = titleProgress.nextNeed,
                titleFraction = titleProgress.fraction,
                killed = killedCount,
                remaining = remaining,
                compact = dense
            )
        }
        val ribbon: @Composable () -> Unit = {
            HuntStatRibbon(
                killed = killedCount,
                remaining = remaining,
                mainKilled = mainKilled,
                mainTotal = mainTotal,
                deaths = totalDeaths,
                compact = dense
            )
        }
        val journey: @Composable () -> Unit = {
            RegionJourneyCard(
                base = baseRegions,
                dlc = dlcRegions,
                baseKilled = baseKilled,
                baseTotal = baseTotal,
                dlcKilled = dlcKilled,
                dlcTotal = dlcTotal,
                compact = dense
            )
        }
        val runesCard: @Composable () -> Unit = {
            RunesCard(
                totalRunes = runes.total,
                knownCount = runes.knownCount,
                unknownCount = runes.unknownCount,
                compact = dense
            )
        }
        val deathLog: @Composable () -> Unit = {
            DeathLogCard(
                topDeaths = topDeaths,
                regionNames = regionNames,
                totalDeaths = totalDeaths,
                otherDeaths = otherDeaths,
                onOtherDelta = { delta -> vm.bumpDeaths(HuntRules.OTHER_DEATH_ID, delta) },
                compact = dense
            )
        }
        val milestones: @Composable () -> Unit = {
            TitleMilestonesCard(titleProgress.index, compact = dense)
        }
        val history: @Composable () -> Unit = {
            HuntHistoryCard(
                summary = historySummary,
                data = data,
                canUndo = state.canUndo,
                undoLabel = state.undoLabel,
                onUndo = vm::undoLastHuntChange,
                onClearHistory = vm::clearHuntHistory,
                compact = dense
            )
        }
        val actions: @Composable () -> Unit = {
            HuntActions(
                onViewSlain = vm::viewSlainFoes,
                onReset = { confirmReset = true }
            )
        }

        if (shortLandscape) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = padH, vertical = padTop),
                horizontalArrangement = Arrangement.spacedBy(gap)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1.05f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(gap)
                ) {
                    warTable()
                    ribbon()
                    journey()
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(gap)
                ) {
                    runesCard()
                    deathLog()
                    history()
                    milestones()
                    actions()
                    HuntFootnote()
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = padH)
                    .padding(top = padTop, bottom = 24.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier.widthIn(max = 1120.dp).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(gap)
                ) {
                    warTable()
                    ribbon()
                    if (wide) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(gap),
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(gap)
                            ) {
                                journey()
                                milestones()
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(gap)
                            ) {
                                runesCard()
                                deathLog()
                                history()
                                actions()
                                HuntFootnote()
                            }
                        }
                    } else {
                        journey()
                        runesCard()
                        deathLog()
                        history()
                        milestones()
                        actions()
                        HuntFootnote()
                    }
                }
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
private fun HuntWarTable(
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
    val shape = RoundedCornerShape(16.dp)
    val motion = LocalMotionEnabled.current
    val glint = if (motion) {
        val transition = rememberInfiniteTransition(label = "warTableGlint")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(5200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "warTableGlintValue"
        )
        value
    } else {
        0.35f
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .panel(
                shape = shape,
                background = Brush.linearGradient(listOf(PanelTop, Umber, Panel)),
                borderColor = Gold.copy(alpha = 0.34f)
            )
            .drawBehind {
                val w = size.width
                val h = size.height
                val hair = 1.dp.toPx()
                val center = Offset(w * 0.88f, h * 0.08f)
                drawCircle(
                    color = Gold.copy(alpha = 0.10f),
                    radius = h * 0.95f,
                    center = center,
                    style = Stroke(hair)
                )
                drawCircle(
                    color = Gold.copy(alpha = 0.07f),
                    radius = h * 0.66f,
                    center = center,
                    style = Stroke(hair)
                )
                drawCircle(
                    color = GoldHi.copy(alpha = 0.10f),
                    radius = h * 0.38f,
                    center = center,
                    style = Stroke(hair)
                )
                drawLine(
                    color = Gold.copy(alpha = 0.09f),
                    start = Offset(0f, h),
                    end = Offset(w * 0.58f, 0f),
                    strokeWidth = hair
                )
                drawLine(
                    color = Gold.copy(alpha = 0.06f),
                    start = Offset(w * 0.34f, 0f),
                    end = Offset(w * 0.92f, h),
                    strokeWidth = hair
                )
                drawLine(
                    brush = Brush.horizontalGradient(
                        listOf(Color.Transparent, GoldHi.copy(alpha = 0.72f), Color.Transparent)
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(w, 0f),
                    strokeWidth = hair
                )
                if (motion) {
                    val span = w * 0.34f
                    val x = -span + (w + span) * glint
                    drawLine(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                GoldHi.copy(alpha = 0.55f),
                                Color.Transparent
                            ),
                            startX = x,
                            endX = x + span
                        ),
                        start = Offset(x, 1.5.dp.toPx()),
                        end = Offset(x + span, 1.5.dp.toPx()),
                        strokeWidth = 2.dp.toPx()
                    )
                }
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(if (compact) 10.dp else 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 16.dp)
        ) {
            GraceRingGauge(
                progress = progress,
                percent = percent,
                gaugeSize = if (compact) 84.dp else 106.dp,
                compact = compact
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
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = "THE WAR TABLE",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 8.sp,
                            lineHeight = 11.sp,
                            letterSpacing = 1.6.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = Gold,
                        maxLines = 1
                    )
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    text = currentTitle,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = Cinzel,
                        fontSize = if (compact) 18.sp else 22.sp,
                        lineHeight = if (compact) 21.sp else 25.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = GoldHi,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = if (remaining > 0) {
                        if (compact) "$remaining foes still stand before the Elden Ring."
                        else "$remaining still stand between you and the Elden Ring."
                    } else {
                        "Every foe has fallen. The Elden Ring is yours."
                    },
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = if (compact) 10.5.sp else 11.5.sp,
                        lineHeight = if (compact) 14.sp else 15.5.sp
                    ),
                    color = BoneDim,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (nextTitle != null) {
                    Spacer(Modifier.height(if (compact) 5.dp else 7.dp))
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
                    Spacer(Modifier.height(if (compact) 5.dp else 7.dp))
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
private fun GraceRingGauge(
    progress: Float,
    percent: Int,
    gaugeSize: androidx.compose.ui.unit.Dp,
    compact: Boolean
) {
    val clamped = progress.coerceIn(0f, 1f)
    val motion = LocalMotionEnabled.current
    val animated by animateFloatAsState(
        targetValue = clamped,
        animationSpec = tween(
            durationMillis = if (motion) 900 else 0,
            easing = FastOutSlowInEasing
        ),
        label = "graceRingGauge"
    )
    val shown = if (motion) animated else clamped
    val rotation = if (motion) {
        val transition = rememberInfiniteTransition(label = "graceRingRotation")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(9000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "graceRingRotationValue"
        )
        value
    } else {
        0f
    }
    val pulse = if (motion) {
        val transition = rememberInfiniteTransition(label = "graceRingPulse")
        val value by transition.animateFloat(
            initialValue = 0.35f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(1700, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "graceRingPulseValue"
        )
        value
    } else {
        0.55f
    }
    Box(modifier = Modifier.size(gaugeSize), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = if (compact) 4.dp.toPx() else 5.dp.toPx()
            val inset = stroke / 2f + 1.dp.toPx()
            val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
            val topLeft = Offset(inset, inset)
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = size.minDimension / 2f
            drawCircle(
                color = GoldHi.copy(alpha = 0.05f + 0.07f * pulse),
                radius = radius * (0.86f + 0.04f * pulse),
                center = center
            )
            drawCircle(
                color = Gold.copy(alpha = 0.10f),
                radius = radius * 0.86f,
                center = center
            )
            drawCircle(
                color = GoldLine.copy(alpha = 0.8f),
                radius = radius * 0.72f,
                center = center,
                style = Stroke(1.dp.toPx())
            )
            repeat(12) { i ->
                val angle = Math.toRadians((i * 30f - 90f).toDouble())
                val dirX = cos(angle).toFloat()
                val dirY = sin(angle).toFloat()
                val inner = radius * 0.82f
                val outer = radius * 0.89f
                drawLine(
                    color = if (i == 0 && shown > 0f) GoldHi else GoldLine.copy(alpha = 0.85f),
                    start = Offset(center.x + dirX * inner, center.y + dirY * inner),
                    end = Offset(center.x + dirX * outer, center.y + dirY * outer),
                    strokeWidth = 1.2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
            drawArc(
                color = GoldLine.copy(alpha = 0.55f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(stroke, cap = StrokeCap.Round)
            )
            if (motion) {
                drawArc(
                    color = GoldHi.copy(alpha = 0.18f + 0.32f * pulse),
                    startAngle = -90f + rotation,
                    sweepAngle = 68f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(stroke, cap = StrokeCap.Round)
                )
            }
            if (shown > 0f) {
                val brush = Brush.sweepGradient(
                    colors = listOf(Gold, GoldHi, Gold, GoldHi),
                    center = center
                )
                drawArc(
                    brush = brush,
                    startAngle = -90f,
                    sweepAngle = 360f * shown,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(stroke, cap = StrokeCap.Round)
                )
                val tipAngle = Math.toRadians((-90f + 360f * shown).toDouble())
                val tipRadius = arcSize.width / 2f
                val tip = Offset(
                    center.x + cos(tipAngle).toFloat() * tipRadius,
                    center.y + sin(tipAngle).toFloat() * tipRadius
                )
                drawCircle(GoldHi.copy(alpha = 0.26f), radius = stroke * 1.7f, center = tip)
                drawCircle(GoldHi, radius = stroke * 0.55f, center = tip)
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$percent%",
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = Cinzel,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = if (compact) 19.sp else 24.sp,
                    lineHeight = if (compact) 21.sp else 26.sp
                ),
                color = GoldHi,
                maxLines = 1
            )
            Text(
                text = "SLAIN",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 6.5.sp,
                    letterSpacing = 1.2.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = Ash,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun HuntStatRibbon(
    killed: Int,
    remaining: Int,
    mainKilled: Int,
    mainTotal: Int,
    deaths: Int,
    compact: Boolean
) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .panel(shape = shape)
            .padding(vertical = if (compact) 7.dp else 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RibbonStat(
            iconRes = R.drawable.ic_skull,
            value = killed.toString(),
            label = "Slain",
            valueColor = GoldHi,
            iconTint = Gold,
            modifier = Modifier.weight(1f)
        )
        RibbonDivider()
        RibbonStat(
            iconRes = R.drawable.ic_map,
            value = remaining.toString(),
            label = "Remaining",
            valueColor = Bone,
            iconTint = Gold,
            modifier = Modifier.weight(1f)
        )
        RibbonDivider()
        RibbonStat(
            iconRes = R.drawable.ic_sword,
            value = "$mainKilled/$mainTotal",
            label = "Main bosses",
            valueColor = Bone,
            iconTint = Gold,
            modifier = Modifier.weight(1f)
        )
        RibbonDivider()
        RibbonStat(
            iconRes = R.drawable.ic_tomb,
            value = formatNumber(deaths),
            label = "Deaths",
            valueColor = if (deaths > 0) CrimsonInk else BoneDim,
            iconTint = if (deaths > 0) CrimsonInk else Gold,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun RibbonDivider() {
    Box(Modifier.width(1.dp).height(26.dp).background(LineSoft))
}

@Composable
private fun RibbonStat(
    iconRes: Int,
    value: String,
    label: String,
    valueColor: Color,
    iconTint: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                painterResource(iconRes),
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(11.dp)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = Cinzel,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp,
                    lineHeight = 19.sp
                ),
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.height(1.dp))
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 7.sp,
                lineHeight = 10.sp,
                letterSpacing = 0.8.sp,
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
                    painterResource(iconRes),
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
private fun RegionJourneyCard(
    base: List<RegionTally>,
    dlc: List<RegionTally>,
    baseKilled: Int,
    baseTotal: Int,
    dlcKilled: Int,
    dlcTotal: Int,
    compact: Boolean
) {
    HuntCard(
        title = "Region Journey",
        iconRes = R.drawable.ic_map,
        compact = compact
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp)) {
            JourneySection(
                label = "The Lands Between",
                killed = baseKilled,
                total = baseTotal,
                regions = base,
                dlc = false,
                compact = compact
            )
            if (dlc.isNotEmpty()) {
                Box(Modifier.fillMaxWidth().height(1.dp).background(LineSoft))
                JourneySection(
                    label = "Shadow of the Erdtree",
                    killed = dlcKilled,
                    total = dlcTotal,
                    regions = dlc,
                    dlc = true,
                    compact = compact
                )
            }
        }
    }
}

@Composable
private fun JourneySection(
    label: String,
    killed: Int,
    total: Int,
    regions: List<RegionTally>,
    dlc: Boolean,
    compact: Boolean
) {
    val accent = if (dlc) CrimsonHi else GoldHi
    val accentSoft = if (dlc) DlcInk else GoldHi
    val fraction = if (total > 0) killed.toFloat() / total else 0f
    Column {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                Modifier
                    .size(5.dp)
                    .graphicsLayer { rotationZ = 45f }
                    .background(if (dlc) CrimsonHi else Gold)
            )
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 8.5.sp,
                    lineHeight = 11.sp,
                    letterSpacing = 1.1.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = accentSoft,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "$killed / $total",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    letterSpacing = 0.3.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = if (killed > 0) accent else Ash,
                maxLines = 1
            )
        }
        Spacer(Modifier.height(5.dp))
        ProgressBar(
            progress = fraction,
            height = 4.dp,
            color = accent,
            trackColor = if (dlc) CrimsonSoft else GoldSoft
        )
        Spacer(Modifier.height(if (compact) 4.dp else 6.dp))
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            if (maxWidth >= 380.dp && regions.size > 3) {
                val half = (regions.size + 1) / 2
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(Modifier.weight(1f)) {
                        regions.take(half).forEach { RegionJourneyRow(it, dlc, compact) }
                    }
                    Column(Modifier.weight(1f)) {
                        regions.drop(half).forEach { RegionJourneyRow(it, dlc, compact) }
                    }
                }
            } else {
                Column {
                    regions.forEach { RegionJourneyRow(it, dlc, compact) }
                }
            }
        }
    }
}

@Composable
private fun RegionJourneyRow(item: RegionTally, dlc: Boolean, compact: Boolean) {
    val fraction = if (item.total > 0) item.killed.toFloat() / item.total else 0f
    val done = item.total > 0 && item.killed >= item.total
    val started = item.killed > 0
    val accent = if (dlc) CrimsonHi else GoldHi
    val accentInk = if (dlc) DlcInk else GoldHi
    Column(Modifier.fillMaxWidth().padding(vertical = if (compact) 2.5.dp else 4.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                Modifier
                    .size(5.dp)
                    .graphicsLayer { rotationZ = 45f }
                    .background(
                        when {
                            done -> accent
                            started -> Gold
                            else -> LineSoft
                        }
                    )
            )
            Text(
                text = item.region.name,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                color = if (started) Bone else BoneDim,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (done) {
                Icon(
                    painterResource(R.drawable.ic_check),
                    contentDescription = "Region cleared",
                    tint = accent,
                    modifier = Modifier.size(10.dp)
                )
            }
            Text(
                text = "${item.killed}/${item.total}",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 9.5.sp,
                    letterSpacing = 0.2.sp
                ),
                color = if (started) accentInk else Ash,
                maxLines = 1
            )
        }
        Spacer(Modifier.height(3.dp))
        ProgressBar(
            progress = fraction,
            height = 3.dp,
            color = accent,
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
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .panel(shape = shape, borderColor = GoldLine)
            .padding(if (compact) 10.dp else 13.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        painterResource(R.drawable.ic_hunt),
                        contentDescription = null,
                        tint = Gold,
                        modifier = Modifier.size(12.dp)
                    )
                    SectionLabel("Runes earned")
                }
                Spacer(Modifier.height(5.dp))
                Text(
                    text = formatNumber(totalRunes),
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = Cinzel,
                        fontSize = if (compact) 23.sp else 27.sp,
                        lineHeight = if (compact) 26.sp else 31.sp,
                        fontWeight = FontWeight.SemiBold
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
            RuneSigil(compact)
        }
        if (knownCount + unknownCount > 0) {
            Spacer(Modifier.height(if (compact) 6.dp else 8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                InfoPill(label = "Known", value = knownCount.toString(), accent = Gold)
                if (unknownCount > 0) {
                    InfoPill(label = "Unknown", value = unknownCount.toString(), accent = AshDim)
                }
            }
        }
    }
}

@Composable
private fun RuneSigil(compact: Boolean) {
    val diameter = if (compact) 46.dp else 54.dp
    Box(modifier = Modifier.size(diameter), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val radius = size.minDimension / 2f
            val center = Offset(size.width / 2f, size.height / 2f)
            drawCircle(GoldSoft.copy(alpha = 0.55f), radius = radius, center = center)
            drawCircle(
                color = GoldLine,
                radius = radius - 0.5.dp.toPx(),
                center = center,
                style = Stroke(1.dp.toPx())
            )
            drawCircle(
                color = Gold.copy(alpha = 0.55f),
                radius = radius * 0.72f,
                center = center,
                style = Stroke(1.dp.toPx())
            )
        }
        Icon(
            painterResource(R.drawable.ic_hunt),
            contentDescription = null,
            tint = GoldHi,
            modifier = Modifier.size(if (compact) 20.dp else 23.dp)
        )
    }
}

@Composable
private fun InfoPill(label: String, value: String, accent: Color) {
    val shape = RoundedCornerShape(4.dp)
    Row(
        modifier = Modifier
            .clip(shape)
            .background(GoldSoft.copy(alpha = 0.55f), shape)
            .border(1.dp, GoldLine, shape)
            .padding(horizontal = 7.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 7.5.sp,
                letterSpacing = 0.8.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = Ash,
            maxLines = 1
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 9.5.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.2.sp
            ),
            color = accent,
            maxLines = 1
        )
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
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        painterResource(R.drawable.ic_tomb),
                        contentDescription = null,
                        tint = AshDim,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "No boss deaths recorded. May it stay that way.",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp, lineHeight = 15.sp),
                        color = Ash
                    )
                }
            } else {
                topDeaths.forEachIndexed { index, (boss, deaths) ->
                    if (index > 0) {
                        Box(Modifier.fillMaxWidth().height(1.dp).background(LineSoft))
                    }
                    BossDeathRow(
                        rank = index,
                        boss = boss,
                        regionName = regionNames[boss.region] ?: boss.region,
                        deaths = deaths,
                        compact = compact
                    )
                }
                Spacer(Modifier.height(4.dp))
                Box(Modifier.fillMaxWidth().height(1.dp).background(LineSoft))
            }
            OtherCauseRow(
                deaths = otherDeaths,
                onDelta = onOtherDelta,
                compact = compact,
                modifier = Modifier.padding(top = if (topDeaths.isEmpty()) 4.dp else 8.dp)
            )
        }
    }
}

@Composable
private fun BossDeathRow(
    rank: Int,
    boss: Boss,
    regionName: String,
    deaths: Int,
    compact: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = if (compact) 5.dp else 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp)
    ) {
        Text(
            text = (rank + 1).toString().padStart(2, '0'),
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = Cinzel,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.5.sp
            ),
            color = AshDim,
            maxLines = 1
        )
        val thumbShape = RoundedCornerShape(5.dp)
        Box(
            modifier = Modifier
                .size(width = if (compact) 50.dp else 56.dp, height = 34.dp)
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
                style = MaterialTheme.typography.titleSmall.copy(fontSize = 12.5.sp),
                color = Bone,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${boss.location} · $regionName",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 9.sp,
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
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = Cinzel,
                    fontWeight = FontWeight.SemiBold
                ),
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
    compact: Boolean,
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
                maxLines = if (compact) 2 else 4,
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
    val safeIndex = currentIndex.coerceIn(0, HuntRules.TITLES.lastIndex)
    val current = HuntRules.TITLES[safeIndex]
    val next = HuntRules.TITLES.getOrNull(safeIndex + 1)
    val motion = LocalMotionEnabled.current
    val railGlint = if (motion) {
        val transition = rememberInfiniteTransition(label = "milestoneRailGlint")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(3200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "milestoneRailGlintValue"
        )
        value
    } else {
        0f
    }
    val currentPulse = if (motion) {
        val transition = rememberInfiniteTransition(label = "milestonePulse")
        val value by transition.animateFloat(
            initialValue = 0.9f,
            targetValue = 1.14f,
            animationSpec = infiniteRepeatable(
                animation = tween(1500, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "milestonePulseValue"
        )
        value
    } else {
        1f
    }
    HuntCard(
        title = "Path to Elden Lord",
        iconRes = R.drawable.ic_check,
        trailing = "${safeIndex + 1} / ${HuntRules.TITLES.size}",
        compact = compact
    ) {
        Column {
            Box(modifier = Modifier.fillMaxWidth().height(22.dp)) {
                Canvas(Modifier.fillMaxSize()) {
                    val count = HuntRules.TITLES.size
                    if (count > 1) {
                        val step = size.width / count
                        val startX = step / 2f
                        val y = size.height / 2f
                        for (i in 0 until count - 1) {
                            val x1 = startX + step * i
                            val x2 = startX + step * (i + 1)
                            drawLine(
                                color = if (i < safeIndex) Gold else GoldLine,
                                start = Offset(x1, y),
                                end = Offset(x2, y),
                                strokeWidth = 1.5.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }
                        if (motion) {
                            val railStart = startX
                            val railEnd = startX + step * (count - 1)
                            val glintX = railStart + (railEnd - railStart) * railGlint
                            drawCircle(
                                color = GoldHi.copy(alpha = 0.22f),
                                radius = 5.dp.toPx(),
                                center = Offset(glintX, y)
                            )
                            drawCircle(
                                color = GoldHi.copy(alpha = 0.85f),
                                radius = 2.dp.toPx(),
                                center = Offset(glintX, y)
                            )
                        }
                    }
                }
                Row(Modifier.fillMaxSize()) {
                    HuntRules.TITLES.forEachIndexed { index, _ ->
                        val reached = index <= safeIndex
                        val isCurrent = index == safeIndex
                        Box(
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(if (isCurrent) 18.dp else 14.dp)
                                    .graphicsLayer {
                                        val scale = if (isCurrent) currentPulse else 1f
                                        scaleX = scale
                                        scaleY = scale
                                    }
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            isCurrent -> GoldSoft
                                            reached -> Gold
                                            else -> Panel
                                        },
                                        CircleShape
                                    )
                                    .border(
                                        1.dp,
                                        when {
                                            isCurrent -> GoldHi
                                            reached -> Gold
                                            else -> LineSoft
                                        },
                                        CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                when {
                                    isCurrent -> Box(
                                        Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(GoldHi)
                                    )
                                    reached -> Icon(
                                        painterResource(R.drawable.ic_check),
                                        contentDescription = null,
                                        tint = GoldInk,
                                        modifier = Modifier.size(8.dp)
                                    )
                                    else -> Box(
                                        Modifier
                                            .size(3.dp)
                                            .clip(CircleShape)
                                            .background(AshDim)
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth()) {
                HuntRules.TITLES.forEachIndexed { index, milestone ->
                    Text(
                        text = "${milestone.percent}%",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 8.5.sp,
                            letterSpacing = 0.2.sp,
                            fontWeight = if (index == safeIndex) FontWeight.SemiBold else FontWeight.Normal
                        ),
                        color = when {
                            index == safeIndex -> GoldHi
                            index < safeIndex -> Gold
                            else -> Ash
                        },
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Spacer(Modifier.height(if (compact) 6.dp else 9.dp))
            Text(
                text = current.name,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = Cinzel,
                    fontSize = 15.sp,
                    lineHeight = 18.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = GoldHi,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = if (next != null) {
                    "Next: ${next.name} at ${next.percent}% of all foes"
                } else {
                    "All title milestones earned. The Elden Throne is yours."
                },
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, lineHeight = 15.sp),
                color = BoneDim,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private val HISTORY_TIME_FORMAT: DateTimeFormatter =
    DateTimeFormatter.ofPattern("MMM d, HH:mm")

private fun formatHuntTime(millis: Long): String =
    Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).format(HISTORY_TIME_FORMAT)

@Composable
private fun HuntHistoryCard(
    summary: HuntHistorySummary,
    data: CompendiumData,
    canUndo: Boolean,
    undoLabel: String?,
    onUndo: () -> Unit,
    onClearHistory: () -> Unit,
    compact: Boolean
) {
    var confirmClear by remember { mutableStateOf(false) }
    val sessions = summary.sessions.filter { it.kills > 0 || it.deaths > 0 }
    val trackedBosses = summary.bossStats
        .filter { it.kills > 0 || it.deaths > 0 }
        .take(5)
    HuntCard(
        title = "Hunt history",
        iconRes = R.drawable.ic_history,
        trailing = when {
            sessions.isNotEmpty() -> "${sessions.size} SESSIONS"
            else -> "No sessions yet"
        },
        compact = compact
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp)) {
            if (canUndo) {
                OutlinedButton(
                    onClick = onUndo,
                    shape = RoundedCornerShape(9.dp),
                    border = BorderStroke(1.dp, GoldLine),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldHi),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Icon(
                        painterResource(R.drawable.ic_undo),
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Undo · ${undoLabel ?: "last change"}",
                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (summary.totalKills == 0 && summary.totalDeaths == 0) {
                Text(
                    text = "Slay a foe or record a death to begin your hunt history. " +
                        "Records split into a new session after 45 minutes of quiet.",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp, lineHeight = 16.sp),
                    color = Ash
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    HistoryMetric(
                        label = "Best streak",
                        value = summary.bestStreak.toString(),
                        modifier = Modifier.weight(1f)
                    )
                    HistoryMetric(
                        label = "Tracked kills",
                        value = summary.totalKills.toString(),
                        modifier = Modifier.weight(1f)
                    )
                    HistoryMetric(
                        label = "Recorded deaths",
                        value = formatNumber(summary.totalDeaths),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            if (sessions.isNotEmpty()) {
                Text(
                    text = "RECENT SESSIONS",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 8.5.sp,
                        letterSpacing = 1.2.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = Ash
                )
                sessions.takeLast(4).reversed().forEachIndexed { index, session ->
                    if (index > 0) {
                        Box(Modifier.fillMaxWidth().height(1.dp).background(LineSoft))
                    }
                    HuntSessionRow(session = session, compact = compact)
                }
            }
            if (trackedBosses.isNotEmpty()) {
                Text(
                    text = "PER-BOSS RECORD",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 8.5.sp,
                        letterSpacing = 1.2.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = Ash
                )
                trackedBosses.forEachIndexed { index, stat ->
                    if (index > 0) {
                        Box(Modifier.fillMaxWidth().height(1.dp).background(LineSoft))
                    }
                    BossHistoryRow(
                        stat = stat,
                        bossName = data.bossById[stat.bossId]?.name ?: stat.bossId,
                        compact = compact
                    )
                }
            }
            if (summary.sessions.isNotEmpty() || summary.bossStats.isNotEmpty()) {
                OutlinedButton(
                    onClick = { confirmClear = true },
                    shape = RoundedCornerShape(9.dp),
                    border = BorderStroke(1.dp, Crimson.copy(alpha = 0.55f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonInk),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Icon(
                        painterResource(R.drawable.ic_trash),
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Clear hunt history",
                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp)
                    )
                }
            }
        }
    }
    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            containerColor = Umber,
            shape = RoundedCornerShape(12.dp),
            titleContentColor = Bone,
            textContentColor = BoneDim,
            title = { Text("Clear hunt history?", style = MaterialTheme.typography.titleLarge) },
            text = {
                Text(
                    "This clears session summaries, streaks, averages and clear times. " +
                        "Your slain marks and death tallies are kept.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmClear = false
                    onClearHistory()
                }) {
                    Text("Clear", color = CrimsonInk, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) {
                    Text("Cancel", color = GoldHi)
                }
            }
        )
    }
}

@Composable
private fun HistoryMetric(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(8.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(Panel, shape)
            .border(1.dp, LineSoft, shape)
            .padding(horizontal = 8.dp, vertical = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = Cinzel,
                fontSize = 15.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = GoldHi,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(1.dp))
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 7.sp,
                lineHeight = 9.sp,
                letterSpacing = 0.6.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = Ash,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun HuntSessionRow(
    session: HuntSessionSummary,
    compact: Boolean
) {
    val range = buildString {
        append(formatHuntTime(session.startedAt))
        if (session.endedAt - session.startedAt >= 60_000L) {
            append(" – ")
            append(formatHuntTime(session.endedAt))
        }
    }
    Column(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
        Text(
            text = range,
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = if (compact) 10.5.sp else 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.1.sp
            ),
            color = Bone,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(1.dp))
        Text(
            text = "${session.kills} kills · ${session.deaths} deaths · " +
                "streak ${session.bestStreak} · fastest clear " +
                HuntHistory.formatClearTime(session.fastestClearSeconds),
            style = MaterialTheme.typography.bodySmall.copy(
                fontSize = if (compact) 10.5.sp else 11.5.sp,
                lineHeight = 15.sp
            ),
            color = BoneDim,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun BossHistoryRow(
    stat: BossHuntStats,
    bossName: String,
    compact: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = bossName,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = if (compact) 11.sp else 12.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = Bone,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${stat.kills} kills · ${stat.deaths} deaths · " +
                    "${String.format(Locale.US, "%.1f", stat.averageDeaths)} avg deaths",
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = if (compact) 10.sp else 11.sp,
                    lineHeight = 14.sp
                ),
                color = Ash,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = HuntHistory.formatClearTime(stat.clearSeconds),
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.5.sp),
                color = if (stat.clearSeconds != null) GoldHi else AshDim,
                maxLines = 1
            )
            Text(
                text = "clear time",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 8.sp,
                    letterSpacing = 0.3.sp,
                    fontWeight = FontWeight.Normal
                ),
                color = Ash,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun HuntActions(
    onViewSlain: () -> Unit,
    onReset: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedButton(
            onClick = onViewSlain,
            shape = RoundedCornerShape(9.dp),
            border = BorderStroke(1.dp, GoldLine),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldHi),
            contentPadding = PaddingValues(horizontal = 8.dp),
            modifier = Modifier.weight(1f).heightIn(min = 44.dp)
        ) {
            Icon(
                painterResource(R.drawable.ic_skull),
                contentDescription = null,
                modifier = Modifier.size(14.dp)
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
            shape = RoundedCornerShape(9.dp),
            border = BorderStroke(1.dp, Crimson.copy(alpha = 0.6f)),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonInk),
            contentPadding = PaddingValues(horizontal = 8.dp),
            modifier = Modifier.weight(1f).heightIn(min = 44.dp)
        ) {
            Icon(
                painterResource(R.drawable.ic_reset),
                contentDescription = null,
                modifier = Modifier.size(14.dp)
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

@Composable
private fun HuntFootnote() {
    Text(
        text = "Runes earned are the in-game bounties of the bosses marked slain. " +
            "Unmarking a boss removes its bounty; marking it again pays once. " +
            "Other cause deaths are included in the hunt total and backups.",
        style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.5.sp, lineHeight = 15.sp),
        color = Ash
    )
}
