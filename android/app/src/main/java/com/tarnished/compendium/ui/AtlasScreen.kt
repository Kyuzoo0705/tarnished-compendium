package com.tarnished.compendium.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.tarnished.compendium.CompendiumViewModel
import com.tarnished.compendium.R
import com.tarnished.compendium.UiState
import com.tarnished.compendium.data.Boss
import com.tarnished.compendium.data.CompendiumData
import com.tarnished.compendium.data.MapTab
import com.tarnished.compendium.domain.AtlasLayout
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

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
    val wholeMap = state.atlasWholeMap
    val master = data.masters.firstOrNull { it.id == state.atlasMaster }
        ?: data.masters.firstOrNull { it.id == tab.master }
        ?: data.masters.first()
    val bosses = remember(data, tab.id, master.id, wholeMap) {
        if (wholeMap) data.bosses.filter { it.master == master.id }
        else data.bosses.filter { it.tab == tab.id }
    }
    val positions = remember(data, tab.id, tab.crop, master.id, master.width, master.height, wholeMap) {
        val points = bosses.associate { it.id to (it.x to it.y) }
        if (wholeMap) {
            AtlasLayout.wholeMapPositions(points, master.width, master.height)
        } else {
            AtlasLayout.pinPositions(points, tab.crop)
        }
    }
    val selected = state.selectedBossId
        ?.let { data.bossById[it] }
        ?.takeIf { if (wholeMap) it.master == master.id else it.tab == tab.id }
    val slainHere = bosses.count { it.id in state.killed }
    val motion = LocalMotionEnabled.current

    val atlasPane: @Composable (Modifier) -> Unit = { paneModifier ->
        Column(
            modifier = paneModifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp)
        ) {
            Spacer(Modifier.height(8.dp))
            FilterChipRow {
                ChoiceChip(
                    label = "Area maps",
                    selected = !wholeMap,
                    onClick = { vm.setAtlasWholeMap(false) }
                )
                ChoiceChip(
                    label = "Whole map",
                    selected = wholeMap,
                    onClick = { vm.setAtlasWholeMap(true) }
                )
            }
            if (wholeMap) {
                FilterChipRow {
                    data.masters.forEach { m ->
                        ChoiceChip(
                            label = "${m.name} (${m.bossCount})",
                            selected = m.id == master.id,
                            onClick = { vm.setAtlasMaster(m.id) }
                        )
                    }
                }
            } else {
                FilterChipRow {
                    data.tabs.forEach { t ->
                        ChoiceChip(
                            label = "${romanTab(t.id)} · ${shortTabName(t.id, t.name)}",
                            selected = t.id == tab.id,
                            onClick = { vm.setAtlasTab(t.id) }
                        )
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            MapPlate(
                mapKey = if (wholeMap) "master-${master.id}" else "tab-${tab.id}",
                imagePath = if (wholeMap) {
                    "maps/master-${master.id}.webp"
                } else {
                    "maps/tab-${tab.id.toString().padStart(2, '0')}.webp"
                },
                imageDescription = if (wholeMap) "Map of ${master.name}" else "Map of ${tab.name}",
                aspect = if (wholeMap) master.width.toFloat() / master.height.toFloat() else 4f / 3f,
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
                            text = if (wholeMap) master.name else "${romanTab(tab.id)} · ${tab.name}",
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp),
                            color = Bone,
                            modifier = Modifier.weight(1f)
                        )
                        TagBadge(
                            text = if (wholeMap) "${master.bossCount} foes" else "${tab.count} foes",
                            contentColor = GoldHi,
                            background = GoldSoft,
                            borderColor = GoldLine
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (wholeMap) {
                            "Every boss charted on ${master.name}, placed at their true position on the full map."
                        } else {
                            tab.blurb
                        },
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 17.sp),
                        color = Ash
                    )
                    Spacer(Modifier.height(6.dp))
                    val mainCount = bosses.count { it.isMain }
                    Text(
                        text = "$mainCount main bosses · ${bosses.size - mainCount} mini-bosses · $slainHere slain here",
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
            AnimatedContent(
                targetState = selected,
                transitionSpec = {
                    if (!motion) {
                        EnterTransition.None togetherWith ExitTransition.None
                    } else {
                        (fadeIn(tween(200)) + slideInVertically(tween(260)) { it / 3 } +
                            scaleIn(initialScale = 0.96f)) togetherWith fadeOut(tween(140))
                    }
                },
                contentKey = { it?.id ?: "none" },
                label = "pinCard"
            ) { boss ->
                if (boss != null) {
                    SelectedPinCard(
                        boss = boss,
                        regionName = regionNames[boss.region] ?: boss.region,
                        killed = boss.id in state.killed,
                        deaths = state.deaths[boss.id] ?: 0,
                        onDeathDelta = { delta -> vm.bumpDeaths(boss.id, delta) },
                        onOpen = { vm.openBossOverlay(boss.id) },
                        onToggleKilled = { vm.toggleKilled(boss.id) }
                    )
                } else {
                    Text(
                        text = "Tap a pin to inspect a boss. Gold pins are still standing; crimson pins are slain. " +
                            "Main bosses are rotated squares, mini-bosses are dots.",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp, lineHeight = 17.sp),
                        color = Ash
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.padding(vertical = 6.dp)
            ) {
                LegendMarker(label = "Main boss", main = true)
                LegendMarker(label = "Mini-boss")
                LegendMarker(label = "Slain", slain = true)
            }
            Spacer(Modifier.height(4.dp))
            AtlasBossList(
                bosses = bosses,
                killed = state.killed,
                selectedId = state.atlasPinId ?: selected?.id,
                deaths = state.deaths,
                listKey = if (wholeMap) "master-${master.id}" else "tab-${tab.id}",
                onOpenBoss = { boss ->
                    vm.focusAtlasBoss(boss.id)
                    if (!dualPane) vm.openBossOverlay(boss.id)
                },
                onDeathDelta = { boss, delta -> vm.bumpDeaths(boss.id, delta) }
            )
            Spacer(Modifier.height(12.dp))
        }
    }

    if (dualPane) {
        Row(modifier = modifier.fillMaxSize()) {
            atlasPane(Modifier.weight(0.54f).fillMaxHeight())
            Box(Modifier.width(1.dp).fillMaxHeight().background(LineSoft))
            if (selected != null) {
                val regionName = regionNames[selected.region] ?: selected.region
                val selectedTab = data.tabById[selected.tab]
                BossDossier(
                    boss = selected,
                    regionName = regionName,
                    tabName = shortTabName(selected.tab, selectedTab?.name ?: ""),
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
                        .dossierBackdrop()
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
    mapKey: String,
    imagePath: String,
    imageDescription: String,
    aspect: Float,
    bosses: List<Boss>,
    positions: Map<String, Pair<Float, Float>>,
    killed: Set<String>,
    selectedId: String?,
    onPinClick: (Boss) -> Unit
) {
    val shape = RoundedCornerShape(10.dp)
    val density = LocalDensity.current
    val motion = LocalMotionEnabled.current
    val hapticsOn = LocalHapticsEnabled.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    var viewport by remember { mutableStateOf(IntSize.Zero) }
    var scale by remember(mapKey) { mutableFloatStateOf(1f) }
    var offset by remember(mapKey) { mutableStateOf(Offset.Zero) }
    var animJob by remember(mapKey) { mutableStateOf<Job?>(null) }

    fun clampOffset(next: Offset, s: Float, w: Int = viewport.width, h: Int = viewport.height): Offset {
        if (w <= 0 || h <= 0) return Offset.Zero
        val minX = w - w * s
        val minY = h - h * s
        return Offset(next.x.coerceIn(minX, 0f), next.y.coerceIn(minY, 0f))
    }

    fun animateToView(targetScale: Float, targetOffset: Offset, duration: Int = 300) {
        animJob?.cancel()
        val ts = targetScale.coerceIn(1f, 6f)
        val toff = clampOffset(targetOffset, ts)
        if (!motion) {
            scale = ts
            offset = toff
            return
        }
        val s0 = scale
        val o0 = offset
        animJob = scope.launch {
            androidx.compose.animation.core.animate(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = tween(duration, easing = FastOutSlowInEasing)
            ) { t, _ ->
                scale = s0 + (ts - s0) * t
                offset = Offset(o0.x + (toff.x - o0.x) * t, o0.y + (toff.y - o0.y) * t)
            }
        }
    }

    fun zoomAround(center: Offset, targetScale: Float) {
        val ts = targetScale.coerceIn(1f, 6f)
        val s0 = scale
        val px = (center.x - offset.x) / s0
        val py = (center.y - offset.y) / s0
        animateToView(ts, Offset(center.x - px * ts, center.y - py * ts))
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(aspect)
            .clip(shape)
            .background(Ink, shape)
            .border(1.dp, GoldLine, shape)
            .onSizeChanged { viewport = it }
    ) {
        // Gesture surface sits behind the markers so pin taps win over map drags.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(mapKey) {
                    // One gesture loop: pinch/zoomed pan claims the pointer stream from the page
                    // scroll, while single-finger drags at 1x stay with the page. Double-tap is
                    // tracked here too so a second tap detector cannot steal the down events.
                    var lastTapTime = 0L
                    var lastTapPos = Offset.Zero
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        var zooming = false
                        var moved = false
                        var maxPointers = 1
                        var pointerTravel = 0f
                        var lastSinglePos = down.position
                        while (true) {
                            val event = awaitPointerEvent()
                            val pressed = event.changes.count { it.pressed }
                            if (pressed == 0) break
                            maxPointers = maxOf(maxPointers, pressed)
                            if (pressed >= 2) zooming = true
                            if (zooming || scale > 1.01f) {
                                animJob?.cancel()
                                val zoom = event.calculateZoom()
                                val pan = event.calculatePan()
                                val centroid = event.calculateCentroid(useCurrent = false)
                                val oldScale = scale
                                val newScale = (oldScale * zoom).coerceIn(1f, 6f)
                                if (zoom != 1f || pan != Offset.Zero) {
                                    moved = true
                                    val px = (centroid.x - offset.x) / oldScale
                                    val py = (centroid.y - offset.y) / oldScale
                                    val next = Offset(
                                        centroid.x + pan.x - px * newScale,
                                        centroid.y + pan.y - py * newScale
                                    )
                                    scale = newScale
                                    offset = clampOffset(next, newScale)
                                }
                                // Consume every change while pinching or panning zoomed so the
                                // surrounding vertical scroll cannot steal the gesture.
                                event.changes.forEach { it.consume() }
                            } else if (pressed == 1) {
                                val change = event.changes.firstOrNull { it.pressed }
                                if (change != null) {
                                    pointerTravel += (change.position - lastSinglePos).getDistance()
                                    lastSinglePos = change.position
                                    if (pointerTravel > viewConfiguration.touchSlop) moved = true
                                }
                            }
                        }
                        if (maxPointers == 1 && !zooming && !moved) {
                            val now = System.currentTimeMillis()
                            val isDouble = now - lastTapTime in 0..320 &&
                                (down.position - lastTapPos).getDistance() <= 64f
                            if (isDouble) {
                                lastTapTime = 0L
                                if (viewport.width > 0 && viewport.height > 0) {
                                    val center = Offset(
                                        down.position.x.coerceIn(0f, viewport.width.toFloat()),
                                        down.position.y.coerceIn(0f, viewport.height.toFloat())
                                    )
                                    val target = if (scale >= 2.6f) 1f else (scale * 1.7f).coerceAtMost(6f)
                                    zoomAround(center, target)
                                    if (hapticsOn) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                            } else {
                                lastTapTime = now
                                lastTapPos = down.position
                            }
                        }
                    }
                }
        )

        // World layer: map plate plus pins, transformed in the draw phase.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = offset.x
                    translationY = offset.y
                    transformOrigin = TransformOrigin(0f, 0f)
                }
        ) {
            AssetImage(
                path = imagePath,
                contentDescription = imageDescription,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Fit,
                alpha = 0.95f
            )
            if (viewport.width > 0 && viewport.height > 0) {
                bosses.forEachIndexed { index, boss ->
                    val pos = positions[boss.id] ?: return@forEachIndexed
                    val baseX = with(density) { (viewport.width * (pos.first / 100f)).toDp() }
                    val baseY = with(density) { (viewport.height * (pos.second / 100f)).toDp() }
                    MapPin(
                        boss = boss,
                        selected = boss.id == selectedId,
                        killed = boss.id in killed,
                        index = index,
                        u = pos.first,
                        v = pos.second,
                        // Read transform state only inside the selected pin so panning does not
                        // recompose the whole map; tooltips flip against the visible viewport.
                        screenUV = {
                            val w = viewport.width.toFloat()
                            val h = viewport.height.toFloat()
                            if (w > 0f && h > 0f) {
                                Offset(
                                    ((pos.first / 100f * w * scale + offset.x) / w) * 100f,
                                    ((pos.second / 100f * h * scale + offset.y) / h) * 100f
                                )
                            } else {
                                Offset(pos.first, pos.second)
                            }
                        },
                        modifier = Modifier
                            .offset(x = baseX - 24.dp, y = baseY - 24.dp)
                            .graphicsLayer {
                                scaleX = 1f / scale
                                scaleY = 1f / scale
                                transformOrigin = TransformOrigin(0.5f, 0.5f)
                            },
                        onClick = {
                            if (hapticsOn) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onPinClick(boss)
                        }
                    )
                }
            }
        }

        // Vignette over the plate, below pins' tooltips? Subtle, non-interactive.
        Box(
            Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color.Transparent, Ink.copy(alpha = 0.20f))))
        )

        // Slain counter.
        val slainHere = bosses.count { it.id in killed }
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Ink.copy(alpha = 0.78f))
                .border(1.dp, LineSoft, RoundedCornerShape(4.dp))
                .padding(horizontal = 7.dp, vertical = 4.dp)
                .zIndex(5f),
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

        // Zoom controls.
        val zoomed = scale > 1.01f
        Column(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 42.dp, end = 8.dp)
                .zIndex(6f),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            MapControlButton(
                iconRes = R.drawable.ic_plus,
                description = "Zoom in",
                enabled = scale < 5.99f,
                onClick = {
                    zoomAround(Offset(viewport.width / 2f, viewport.height / 2f), scale * 1.45f)
                }
            )
            MapControlButton(
                iconRes = R.drawable.ic_minus,
                description = "Zoom out",
                enabled = zoomed,
                onClick = {
                    zoomAround(Offset(viewport.width / 2f, viewport.height / 2f), scale / 1.45f)
                }
            )
            MapControlButton(
                iconRes = R.drawable.ic_fit,
                description = "Reset map zoom",
                enabled = zoomed || offset != Offset.Zero,
                onClick = { animateToView(1f, Offset.Zero) }
            )
        }

        // Zoom state chip / gesture hint.
        val zoomText = if (zoomed) {
            val tenths = (scale * 10f).roundToInt()
            "ZOOM ${tenths / 10}.${tenths % 10}×"
        } else {
            "PINCH OR DOUBLE-TAP TO ZOOM"
        }
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(8.dp)
                .zIndex(4f)
                .clip(RoundedCornerShape(4.dp))
                .background(Ink.copy(alpha = 0.72f))
                .padding(horizontal = 7.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = zoomText,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 8.sp,
                    letterSpacing = 1.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = if (zoomed) GoldHi else BoneDim
            )
        }
    }
}

@Composable
private fun MapControlButton(
    iconRes: Int,
    description: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .then(
                if (enabled) Modifier.clickable(role = Role.Button, onClick = onClick)
                else Modifier
            )
            .semantics {
                contentDescription = description
                role = Role.Button
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Ink.copy(alpha = 0.84f), RoundedCornerShape(4.dp))
                .border(1.dp, if (enabled) GoldLine else LineSoft, RoundedCornerShape(4.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = if (enabled) Parch else AshDim.copy(alpha = 0.5f),
                modifier = Modifier.size(17.dp)
            )
        }
    }
}

@Composable
private fun MapPin(
    boss: Boss,
    selected: Boolean,
    killed: Boolean,
    index: Int,
    u: Float,
    v: Float,
    screenUV: () -> Offset,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val motion = LocalMotionEnabled.current
    var appeared by remember(boss.id) { mutableStateOf(!motion) }
    LaunchedEffect(boss.id, motion) {
        if (!motion) {
            appeared = true
        } else if (!appeared) {
            delay(index.coerceAtMost(20) * 16L)
            appeared = true
        }
    }
    val enter by animateFloatAsState(
        targetValue = if (appeared) 1f else 0f,
        animationSpec = tween(360, easing = FastOutSlowInEasing),
        label = "pinEnter"
    )
    val selectedScale by animateFloatAsState(
        targetValue = if (selected) 1.45f else 1f,
        animationSpec = if (motion) spring(dampingRatio = 0.5f, stiffness = 420f) else tween(0),
        label = "pinSelectScale"
    )
    val burst = remember { Animatable(0f) }
    LaunchedEffect(selected, motion) {
        if (selected && motion) {
            burst.snapTo(0f)
            burst.animateTo(1f, tween(650, easing = FastOutSlowInEasing))
        } else if (!selected) {
            burst.snapTo(0f)
        }
    }
    val pulse: Float = if (selected && motion) {
        val transition = rememberInfiniteTransition(label = "pinPulse")
        val p by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(1800, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "pulse"
        )
        p
    } else {
        0f
    }

    val ringColor = when {
        selected && killed -> Color(0xFFFFC9C0)
        selected -> Color(0xFFFFF1CF)
        killed -> CrimsonHi
        else -> GoldHi.copy(alpha = 0.9f)
    }
    val glowColor = if (killed) CrimsonHi else GoldHi
    val pinShape = if (boss.isMain) RoundedCornerShape(2.dp) else CircleShape
    val dotSize = if (boss.isMain) 15.dp else 11.dp
    // Gold ring + dark keyline wrap the gradient core, matching the web pin's
    // 1.5px border and 1.5px outer box-shadow ring.
    val pinTotal = dotSize + 6.dp
    val fill: Brush = if (boss.isMain) {
        if (killed) {
            Brush.linearGradient(listOf(Color(0xFFF0A39A), Color(0xFFB84036), Color(0xFF6B1F19)))
        } else {
            Brush.linearGradient(listOf(Color(0xFFFBE9B4), Color(0xFFD3AD63), Color(0xFF8F6C30)))
        }
    } else {
        if (killed) {
            Brush.radialGradient(listOf(Color(0xFFEE9A90), Color(0xFFB23A31), Color(0xFF671C16)))
        } else {
            Brush.radialGradient(listOf(Color(0xFFF8ECC6), Color(0xFFD3AD63), Color(0xFF8A6A33)))
        }
    }
    val glowAlpha = when {
        selected -> 0.7f
        boss.isMain -> 0.42f
        else -> 0.24f
    }
    val tipUV = if (selected) screenUV() else Offset(u, v)
    val tipBelow = tipUV.y < 12f
    val tipAlign = when {
        tipUV.x < 32f -> Alignment.TopStart
        tipUV.x > 68f -> Alignment.TopEnd
        else -> Alignment.TopCenter
    }
    val tipWrapAlign = when {
        tipUV.x < 32f -> Alignment.Start
        tipUV.x > 68f -> Alignment.End
        else -> Alignment.CenterHorizontally
    }

    Box(
        modifier = modifier
            .zIndex(if (selected) 30f else if (boss.isMain) 2f else 1f)
            .size(48.dp)
            .semantics {
                contentDescription = "${boss.name}, ${if (killed) "slain" else "still standing"}" +
                    if (boss.isMain) ", main boss" else ""
                role = Role.Button
            }
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        // Soft halo; main bosses and the selected pin glow brighter.
        Box(
            modifier = Modifier
                .size(pinTotal + 12.dp)
                .graphicsLayer {
                    scaleX = selectedScale * enter
                    scaleY = selectedScale * enter
                    alpha = enter * glowAlpha
                }
                .background(
                    Brush.radialGradient(listOf(glowColor, Color.Transparent)),
                    CircleShape
                )
        )
        if (selected && motion && burst.value < 1f) {
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .graphicsLayer {
                        val t = burst.value
                        scaleX = 0.5f + t * 3.4f
                        scaleY = 0.5f + t * 3.4f
                        alpha = 1f - t
                    }
                    .border(2.dp, if (killed) CrimsonHi else Color(0xFFFFF1CF), CircleShape)
            )
        }
        if (selected) {
            if (motion) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .graphicsLayer {
                            val t = pulse
                            scaleX = 0.7f + t * 1.2f
                            scaleY = 0.7f + t * 1.2f
                            alpha = (1f - t) * 0.9f
                        }
                        .border(1.5.dp, if (killed) Color(0xFFF0A39A) else GoldHi, CircleShape)
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .border(1.5.dp, if (killed) Color(0xFFF0A39A) else GoldHi, CircleShape)
                )
            }
        }
        Box(
            modifier = Modifier
                .size(pinTotal)
                .graphicsLayer {
                    rotationZ = if (boss.isMain) 45f else 0f
                    scaleX = selectedScale * enter
                    scaleY = selectedScale * enter
                    alpha = enter
                    translationY = (1f - enter) * -6.dp.toPx()
                }
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(pinShape)
                    .background(ringColor, pinShape)
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(1.5.dp)
                    .clip(pinShape)
                    .background(Color(0xFF120E0B), pinShape)
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(3.dp)
                    .clip(pinShape)
                    .background(fill, pinShape)
            )
        }
        if (selected) {
            Box(
                modifier = Modifier
                    .align(tipAlign)
                    .wrapContentWidth(align = tipWrapAlign, unbounded = true)
                    .offset(y = if (tipBelow) 42.dp else (-15).dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color(0xF50A0806), RoundedCornerShape(2.dp))
                    .border(
                        1.dp,
                        if (killed) CrimsonHi.copy(alpha = 0.65f) else GoldLine,
                        RoundedCornerShape(2.dp)
                    )
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = boss.name,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            letterSpacing = 0.4.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = OnMedia,
                        maxLines = 1
                    )
                    DifficultyPips(
                        boss.diff,
                        skullSize = 9.dp,
                        activeColor = MediaGold,
                        inactiveColor = OnMediaDim.copy(alpha = 0.35f)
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
    deaths: Int,
    onDeathDelta: (Int) -> Unit,
    onOpen: () -> Unit,
    onToggleKilled: () -> Unit
) {
    val motion = LocalMotionEnabled.current
    val hapticsOn = LocalHapticsEnabled.current
    val haptic = LocalHapticFeedback.current
    val bounce = remember { Animatable(1f) }
    val slash = rememberSlainSlash(killed, motion)
    var lastKilled by remember(boss.id) { mutableStateOf(killed) }
    LaunchedEffect(boss.id, killed) {
        if (lastKilled != killed) {
            lastKilled = killed
            if (motion && killed) {
                bounce.snapTo(1f)
                bounce.animateTo(1.16f, tween(110))
                bounce.animateTo(1f, spring(dampingRatio = 0.42f, stiffness = 340f))
            }
        }
    }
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
                            modifier = Modifier
                                .weight(1f)
                                .slainSlash(progress = slash, visible = killed)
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        DifficultyPips(boss.diff, skullSize = 10.dp)
                        Text(
                            text = "${boss.type} · ${if (boss.isMain) "Main boss" else "Mini-boss"}",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = GoldHi,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = runesLabel(boss.runes),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = Ash,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    SectionLabel("Deaths recorded", color = Ash)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = if (deaths == 0) "No deaths yet" else "$deaths against ${boss.name}",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                        color = BoneDim,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                DeathsStepper(deaths = deaths, onDelta = onDeathDelta, compact = true)
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val killShape = RoundedCornerShape(8.dp)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .graphicsLayer {
                            scaleX = bounce.value
                            scaleY = bounce.value
                        }
                        .clip(killShape)
                        .then(
                            if (killed) Modifier.background(CrimsonGrad, killShape)
                            else Modifier.background(GoldGrad, killShape)
                        )
                        .border(
                            1.dp,
                            if (killed) CrimsonInk.copy(alpha = 0.75f) else GoldHi,
                            killShape
                        )
                        .clickable(
                            role = Role.Button,
                            onClickLabel = if (killed) "Mark as not slain" else "Mark as slain"
                        ) {
                            if (hapticsOn) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onToggleKilled()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            painterResource(if (killed) R.drawable.ic_dmg_slash else R.drawable.ic_sword),
                            contentDescription = null,
                            tint = if (killed) Color(0xFFFFF3EA) else GoldInk,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (killed) "Slain" else "Mark slain",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = 11.5.sp,
                                letterSpacing = 1.1.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = if (killed) Color(0xFFFFF3EA) else GoldInk
                        )
                    }
                }
                OutlinedButton(
                    onClick = onOpen,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, GoldLine),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldHi),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("Dossier", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun AtlasBossList(
    bosses: List<Boss>,
    killed: Set<String>,
    selectedId: String?,
    deaths: Map<String, Int>,
    listKey: String,
    onOpenBoss: (Boss) -> Unit,
    onDeathDelta: (Boss, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (bosses.isEmpty()) return
    val ordered = remember(bosses) { bosses.sortedBy { it.order } }
    var shown by remember(listKey) { mutableStateOf(12) }
    val visible = ordered.take(shown)
    val remaining = ordered.size - visible.size
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(bottom = 6.dp)
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_skull),
                contentDescription = null,
                tint = Gold,
                modifier = Modifier.size(12.dp)
            )
            SectionLabel("Foes charted here")
            Spacer(Modifier.weight(1f))
            Text(
                text = "${ordered.count { it.id in killed }} / ${ordered.size} SLAIN",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 9.sp,
                    letterSpacing = 1.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = Ash
            )
        }
        Box(Modifier.fillMaxWidth().panel(shape = RoundedCornerShape(10.dp))) {
            Column {
                visible.forEachIndexed { index, boss ->
                    if (index > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(LineSoft))
                    AtlasBossRow(
                        boss = boss,
                        killed = boss.id in killed,
                        selected = boss.id == selectedId,
                        deaths = deaths[boss.id] ?: 0,
                        onOpen = { onOpenBoss(boss) },
                        onDeathDelta = { delta -> onDeathDelta(boss, delta) }
                    )
                }
            }
        }
        if (remaining > 0) {
            Spacer(Modifier.height(6.dp))
            OutlinedButton(
                onClick = { shown += 24 },
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, GoldLine),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldHi),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Text(
                    text = "Show ${remaining.coerceAtMost(24)} more · $remaining remaining",
                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.5.sp)
                )
            }
        }
    }
}

@Composable
private fun AtlasBossRow(
    boss: Boss,
    killed: Boolean,
    selected: Boolean,
    deaths: Int,
    onOpen: () -> Unit,
    onDeathDelta: (Int) -> Unit
) {
    val rowBg = if (selected) GoldSoft.copy(alpha = 0.55f) else Color.Transparent
    val slash = rememberSlainSlash(killed, LocalMotionEnabled.current)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(rowBg)
            .clickable(onClickLabel = "Open ${boss.name} dossier", onClick = onOpen)
            .padding(start = 10.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(if (killed) CrimsonHi else Gold)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = boss.name,
                style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.sp, lineHeight = 17.sp),
                color = if (killed) BoneDim else Bone,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.slainSlash(progress = slash, visible = killed)
            )
            Spacer(Modifier.height(2.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                DifficultyPips(boss.diff, skullSize = 9.5.dp)
                Text(
                    text = boss.location,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        letterSpacing = 0.1.sp,
                        fontWeight = FontWeight.Normal
                    ),
                    color = Ash,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        DeathsStepper(deaths = deaths, onDelta = onDeathDelta, compact = true)
    }
}

@Composable
private fun LegendMarker(label: String, main: Boolean = false, slain: Boolean = false) {
    val shape = if (main) RoundedCornerShape(1.5.dp) else CircleShape
    val fill: Brush = if (slain) {
        Brush.linearGradient(listOf(Color(0xFFEE9A90), Color(0xFFB23A31)))
    } else if (main) {
        Brush.linearGradient(listOf(Color(0xFFFBE9B4), Color(0xFFD3AD63)))
    } else {
        Brush.radialGradient(listOf(Color(0xFFF8ECC6), Color(0xFFC9A45C)))
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(14.dp)
                .graphicsLayer { rotationZ = if (main) 45f else 0f },
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(if (main) 9.dp else 8.dp)
                    .clip(shape)
                    .background(fill, shape)
                    .border(1.dp, if (slain) CrimsonHi else GoldHi.copy(alpha = 0.7f), shape)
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
