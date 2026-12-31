package com.tarnished.compendium.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tarnished.compendium.R
import com.tarnished.compendium.data.Boss
import com.tarnished.compendium.domain.formatNumber
import kotlinx.coroutines.launch

@Composable
fun BossCard(
    boss: Boss,
    regionName: String,
    killed: Boolean,
    selected: Boolean,
    deaths: Int,
    onOpen: () -> Unit,
    onToggleKilled: () -> Unit,
    onDeathDelta: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(8.dp)
    val motion = LocalMotionEnabled.current
    val hapticsOn = LocalHapticsEnabled.current
    val haptic = LocalHapticFeedback.current
    val killMix by animateFloatAsState(
        targetValue = if (killed) 1f else 0f,
        animationSpec = if (motion) spring(dampingRatio = 0.72f, stiffness = 320f) else tween(0),
        label = "cardKillMix"
    )
    val thumbAlpha by animateFloatAsState(
        targetValue = if (killed) 0.55f else 1f,
        animationSpec = tween(if (motion) 240 else 0),
        label = "cardThumb"
    )
    val titleColor by animateColorAsState(
        targetValue = if (killed) BoneDim else Bone,
        animationSpec = tween(if (motion) 220 else 0),
        label = "cardTitle"
    )
    val borderTint by animateColorAsState(
        targetValue = if (killed) Crimson.copy(alpha = 0.42f) else LineSoft,
        animationSpec = tween(if (motion) 240 else 0),
        label = "cardBorder"
    )
    val bounce = remember { Animatable(1f) }
    val stamp = remember { Animatable(if (killed) 1f else 0f) }
    val fx = remember { Animatable(1f) }
    val slash = rememberSlainSlash(killed, motion)
    val compact = LocalCompactMode.current
    var lastKilled by remember { mutableStateOf(killed) }
    LaunchedEffect(killed) {
        if (lastKilled != killed) {
            lastKilled = killed
            if (killed) {
                if (motion) {
                    launch {
                        bounce.snapTo(1f)
                        bounce.animateTo(1.28f, tween(110))
                        bounce.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = 320f))
                    }
                    launch {
                        stamp.snapTo(0f)
                        stamp.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 520f))
                    }
                    launch {
                        fx.snapTo(0f)
                        fx.animateTo(1f, tween(950, easing = LinearEasing))
                    }
                } else {
                    bounce.snapTo(1f)
                    stamp.snapTo(1f)
                    fx.snapTo(1f)
                }
            } else {
                stamp.snapTo(0f)
                fx.snapTo(1f)
            }
        }
    }
    val killTone = killMix.coerceIn(0f, 1f)
    val cardBrush = Brush.verticalGradient(
        listOf(
            lerp(PanelTop, CrimsonSoft, killTone * 0.9f),
            lerp(Panel, CrimsonSoft, killTone * 0.7f)
        )
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                translationX = slainShake(fx.value) * 1.dp.toPx()
            }
            .panel(
                shape = shape,
                selected = selected,
                background = cardBrush,
                borderColor = if (selected) Gold else borderTint
            )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClickLabel = "Open dossier", onClick = onOpen)
                .padding(if (compact) 6.dp else 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp)
        ) {
            val thumbShape = RoundedCornerShape(5.dp)
            Box(
                modifier = Modifier
                    .width(88.dp)
                    .height(56.dp)
                    .clip(thumbShape)
                    .border(1.dp, if (selected) Gold else LineSoft, thumbShape)
            ) {
                AssetImage(
                    path = "bosses/${boss.id}.webp",
                    contentDescription = "Artwork of ${boss.name}",
                    modifier = Modifier.fillMaxSize(),
                    alpha = thumbAlpha
                )
                Row(
                    modifier = Modifier.align(Alignment.TopStart).padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (boss.isMain) {
                        TagBadge(
                            text = "Main",
                            contentColor = Ink,
                            background = Gold,
                            borderColor = GoldHi
                        )
                    }
                    if (boss.isDlc) TagBadge("DLC")
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Text(
                        text = boss.name,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 14.5.sp,
                            lineHeight = 18.sp,
                            letterSpacing = 0.1.sp
                        ),
                        color = titleColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .slainSlash(progress = slash, visible = killed)
                    )
                    if (killed) {
                        SlainStamp(progress = { stamp.value })
                    }
                }
                Spacer(Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        painterResource(R.drawable.ic_pin),
                        contentDescription = null,
                        tint = Ash,
                        modifier = Modifier.size(11.dp)
                    )
                    Text(
                        text = "${boss.location} · $regionName",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            letterSpacing = 0.1.sp,
                            fontWeight = androidx.compose.ui.text.font.FontWeight.Normal
                        ),
                        color = Ash,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(5.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    DifficultyPips(boss.diff)
                    Spacer(Modifier.width(1.dp))
                    Text(
                        text = boss.type,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.5.sp,
                            letterSpacing = 0.2.sp,
                            fontWeight = androidx.compose.ui.text.font.FontWeight.Normal
                        ),
                        color = BoneDim,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    val hasRunes = boss.runes != null && boss.runes > 0
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        if (hasRunes) {
                            Icon(
                                painterResource(R.drawable.ic_hunt),
                                contentDescription = null,
                                tint = Gold,
                                modifier = Modifier.size(10.dp)
                            )
                            Text(
                                text = formatNumber(boss.runes ?: 0),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold
                                ),
                                color = GoldHi,
                                maxLines = 1
                            )
                        } else {
                            Text(
                                text = "Runes vary",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = androidx.compose.ui.text.font.FontWeight.Normal
                                ),
                                color = Ash,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
            Box(
                modifier = Modifier.size(48.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .toggleable(
                            value = killed,
                            role = Role.Checkbox,
                            onValueChange = {
                                if (hapticsOn) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onToggleKilled()
                            }
                        )
                        .semantics {
                            contentDescription = if (killed) {
                                "Mark ${boss.name} as not slain"
                            } else {
                                "Mark ${boss.name} as slain"
                            }
                            stateDescription = if (killed) "Slain" else "Still standing"
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .graphicsLayer {
                                scaleX = bounce.value
                                scaleY = bounce.value
                            }
                            .clip(CircleShape)
                            .background(if (killed) CrimsonGrad else CardBrush, CircleShape)
                            .border(1.dp, lerp(GoldLine, CrimsonHi, killMix), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painterResource(if (killed) R.drawable.ic_dmg_slash else R.drawable.ic_sword),
                            contentDescription = null,
                            tint = lerp(Ash, Color(0xFFFFE6E0), killMix),
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .graphicsLayer {
                            val t = fx.value
                            val ringT = ((t - 0.06f) / 0.78f).coerceIn(0f, 1f)
                            val active = t > 0.06f && t < 0.84f
                            alpha = if (active) (1f - ringT) * 0.95f else 0f
                            scaleX = 0.45f + ringT * 1.8f
                            scaleY = 0.45f + ringT * 1.8f
                        }
                        .border(1.5.dp, CrimsonHi, CircleShape)
                )
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(LineSoft))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 8.dp, top = 5.dp, bottom = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val markShape = RoundedCornerShape(7.dp)
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(markShape)
                    .background(if (deaths > 0) CrimsonSoft else Panel, markShape)
                    .border(
                        1.dp,
                        if (deaths > 0) Crimson.copy(alpha = 0.55f) else LineSoft,
                        markShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painterResource(R.drawable.ic_tomb),
                    contentDescription = null,
                    tint = if (deaths > 0) CrimsonInk else Ash,
                    modifier = Modifier.size(15.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "DEATHS TO THIS FOE",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 8.sp,
                        lineHeight = 10.sp,
                        letterSpacing = 1.1.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = Ash,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = when (deaths) {
                        0 -> "None recorded yet"
                        1 -> "1 death recorded"
                        else -> "$deaths deaths recorded"
                    },
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 11.5.sp,
                        lineHeight = 14.sp
                    ),
                    color = if (deaths > 0) Bone else BoneDim,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            DeathsStepper(deaths = deaths, onDelta = onDeathDelta, compact = true)
        }
        }
        Box(
            modifier = Modifier
                .matchParentSize()
                .drawBehind {
                    val t = fx.value
                    if (t < 1f) {
                        val flash = slainFlash(t)
                        if (flash > 0f) {
                            drawRect(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        Crimson.copy(alpha = 0.30f * flash),
                                        Color.Transparent
                                    ),
                                    center = Offset(size.width / 2f, size.height / 2f),
                                    radius = maxOf(size.width, size.height) * 0.62f
                                )
                            )
                            drawRoundRect(
                                color = Color(0xFFF0A39A).copy(alpha = 0.9f * flash),
                                size = size,
                                cornerRadius = CornerRadius(8.dp.toPx()),
                                style = Stroke(width = 1.5.dp.toPx())
                            )
                        }
                        val sweepAlpha = when {
                            t < 0.18f -> t / 0.18f
                            else -> ((1f - t) / 0.82f).coerceIn(0f, 1f)
                        }
                        if (sweepAlpha > 0f) {
                            val posT = 1f - (1f - t) * (1f - t)
                            val x = (1.2f - 1.6f * posT) * size.width
                            val half = size.width * 0.28f
                            drawRect(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color(0xFFFFE7B0).copy(alpha = 0.26f * sweepAlpha),
                                        Color(0xFFEB7A6C).copy(alpha = 0.38f * sweepAlpha),
                                        Color.Transparent
                                    ),
                                    start = Offset(x - half, 0f),
                                    end = Offset(x + half, size.height)
                                )
                            )
                        }
                    }
                    if (killTone > 0f) {
                        val inset = 10.dp.toPx()
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(Color.Transparent, CrimsonHi, Color.Transparent),
                                startY = inset,
                                endY = size.height - inset
                            ),
                            topLeft = Offset(0f, inset),
                            size = Size(2.dp.toPx(), (size.height - inset * 2f).coerceAtLeast(0f)),
                            alpha = killTone * 0.9f
                        )
                    }
                }
        )
    }
}

@Composable
private fun SlainStamp(
    progress: () -> Float,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(3.dp)
    Row(
        modifier = modifier
            .graphicsLayer {
                val t = progress()
                val scale = 1f + 0.12f * (1f - t)
                scaleX = scale
                scaleY = scale
                alpha = t.coerceIn(0f, 1f)
                rotationZ = -3f
            }
            .clip(shape)
            .background(
                Brush.verticalGradient(listOf(Color(0xE61A0B0A), Color(0xD90B0606))),
                shape
            )
            .border(1.dp, MediaCrimson.copy(alpha = 0.72f), shape)
            .padding(horizontal = 6.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_dmg_slash),
            contentDescription = null,
            tint = MediaCrimson,
            modifier = Modifier.size(10.dp)
        )
        Text(
            text = "SLAIN",
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 8.5.sp,
                lineHeight = 10.sp,
                letterSpacing = 1.6.sp,
                fontWeight = FontWeight.Bold
            ),
            color = OnMedia,
            maxLines = 1
        )
    }
}

private fun slainShake(t: Float): Float = when {
    t >= 0.48f -> 0f
    t < 0.10f -> -3f * (t / 0.10f)
    t < 0.22f -> -3f + 5f * ((t - 0.10f) / 0.12f)
    t < 0.34f -> 2f - 3f * ((t - 0.22f) / 0.12f)
    else -> -1f + ((t - 0.34f) / 0.14f)
}

private fun slainFlash(t: Float): Float = when {
    t >= 1f -> 0f
    t < 0.18f -> t / 0.18f
    else -> (1f - t) / 0.82f
}.coerceIn(0f, 1f)
