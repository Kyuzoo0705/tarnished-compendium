package com.tarnished.compendium.ui

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.delay
import com.tarnished.compendium.AppTab
import com.tarnished.compendium.CompendiumViewModel
import com.tarnished.compendium.NavStyle
import com.tarnished.compendium.R
import com.tarnished.compendium.UiState
import com.tarnished.compendium.data.Boss
import com.tarnished.compendium.data.CompendiumData
import com.tarnished.compendium.domain.HuntRules
import com.tarnished.compendium.domain.TransitionRules
import com.tarnished.compendium.domain.formatNumber

private fun tabIcon(tab: AppTab): Int = when (tab) {
    AppTab.Foes -> R.drawable.ic_skull
    AppTab.Atlas -> R.drawable.ic_map
    AppTab.Armory -> R.drawable.ic_armory
    AppTab.Hunt -> R.drawable.ic_hunt
}

private fun tabSubtitle(tab: AppTab): String = when (tab) {
    AppTab.Foes -> "The ledger"
    AppTab.Atlas -> "Charted lands"
    AppTab.Armory -> "The arsenal"
    AppTab.Hunt -> "Your tally"
}

@Composable
fun AppRoot(vm: CompendiumViewModel) {
    val state = vm.ui.value
    val data = state.data
    var splashDone by remember { mutableStateOf(false) }
    var slainNoticeId by remember { mutableStateOf<String?>(null) }
    var seenKilled by remember { mutableStateOf<Set<String>?>(null) }
    var deathFlourish by remember { mutableStateOf<Pair<Int, String?>?>(null) }
    val haptic = LocalHapticFeedback.current

    LaunchedEffect(Unit) {
        delay(1750)
        splashDone = true
    }
    LaunchedEffect(state.killed, data != null) {
        if (data == null) return@LaunchedEffect
        val previous = seenKilled
        seenKilled = state.killed
        if (previous == null || !state.animations) return@LaunchedEffect
        val added = state.killed - previous
        if (added.size == 1) slainNoticeId = added.first()
    }
    LaunchedEffect(state.deathSerial) {
        if (state.deathSerial <= 0 || !state.deathAlerts) return@LaunchedEffect
        if (state.haptics) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        if (state.animations) {
            deathFlourish = state.deathSerial to state.deathBossId
                ?.takeIf { it != HuntRules.OTHER_DEATH_ID }
                ?.let { data?.bossById?.get(it)?.name }
        }
    }

    val overlayOpen = data != null && (
        state.overlayBossId != null || state.overlayItemId != null || state.showSettings
    )
    val canBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    when {
        data == null && state.error != null -> ErrorScreen(
            message = state.error,
            onRetry = vm::load
        )
        else -> Box(modifier = Modifier.fillMaxSize()) {
            CompendiumBackground(
                wallpaper = state.wallpaper,
                revision = state.customWallpaperRevision,
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (overlayOpen && canBlur) Modifier.blur(16.dp) else Modifier)
            )
            if (data != null) {
                LoadedApp(data = data, state = state, vm = vm)
            }
            if (state.animations) {
                AnimatedVisibility(
                    visible = !splashDone || data == null,
                    enter = EnterTransition.None,
                    exit = fadeOut(tween(420))
                ) {
                    SplashScreen(onSkip = { splashDone = true })
                }
            }
            val noticeBoss = slainNoticeId?.let { data?.bossById?.get(it) }
            if (noticeBoss != null && state.animations) {
                SlainBanner(
                    boss = noticeBoss,
                    onFinished = {
                        if (slainNoticeId == noticeBoss.id) slainNoticeId = null
                    },
                    modifier = Modifier.fillMaxSize().zIndex(20f)
                )
            }
            val flourish = deathFlourish
            if (flourish != null && state.animations) {
                DeathFlourish(
                    serial = flourish.first,
                    bossName = flourish.second,
                    onFinished = {
                        if (deathFlourish?.first == flourish.first) deathFlourish = null
                    },
                    modifier = Modifier.fillMaxSize().zIndex(21f)
                )
            }
        }
    }
}

@Composable
private fun SplashScreen(onSkip: () -> Unit) {
    val reveal = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        reveal.animateTo(1f, tween(1000, easing = FastOutSlowInEasing))
    }
    val barFraction by animateFloatAsState(
        targetValue = reveal.value.coerceIn(0.25f, 1f),
        animationSpec = tween(500),
        label = "splashBar"
    )
    val ringFraction = reveal.value
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ScreenBrush)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onSkip
            )
            .semantics {
                contentDescription = "Tarnished Compendium. Tap to skip intro."
                role = Role.Button
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(360.dp)
                .background(
                    Brush.radialGradient(
                        listOf(Gold.copy(alpha = 0.16f), Gold.copy(alpha = 0.04f), Color.Transparent)
                    )
                )
        )
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier.size(170.dp),
                contentAlignment = Alignment.Center
            ) {
                // Expanding hairline rings as the crest arrives.
                repeat(2) { ring ->
                    val offset = ring * 0.18f
                    val t = ((ringFraction - offset) / (1f - offset)).coerceIn(0f, 1f)
                    Box(
                        modifier = Modifier
                            .size(112.dp)
                            .graphicsLayer {
                                scaleX = 0.72f + t * 0.95f
                                scaleY = 0.72f + t * 0.95f
                                alpha = (1f - t) * 0.55f
                            }
                            .border(1.dp, Gold.copy(alpha = 0.85f), CircleShape)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(124.dp)
                        .clip(CircleShape)
                        .background(GoldSoft.copy(alpha = 0.55f), CircleShape)
                        .border(1.dp, GoldLine, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    BrandMark(96.dp)
                }
            }
            Spacer(Modifier.height(26.dp))
            Text(
                text = "TARNISHED",
                style = MaterialTheme.typography.displaySmall.copy(
                    fontFamily = Cinzel,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 30.sp,
                    letterSpacing = 4.5.sp
                ),
                color = Bone,
                modifier = Modifier.graphicsLayer {
                    val t = ((ringFraction - 0.15f) / 0.45f).coerceIn(0f, 1f)
                    alpha = t
                    translationY = (1f - t) * 10.dp.toPx()
                }
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "COMPENDIUM",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    letterSpacing = 5.5.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = Gold,
                modifier = Modifier.graphicsLayer {
                    val t = ((ringFraction - 0.3f) / 0.45f).coerceIn(0f, 1f)
                    alpha = t
                }
            )
            Spacer(Modifier.height(18.dp))
            Box(
                modifier = Modifier
                    .width(132.dp * barFraction)
                    .height(1.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color.Transparent, GoldHi, Gold, Color.Transparent)
                        )
                    )
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = "Rise, Tarnished. The Lands Between await.",
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontFamily = FellItalic,
                    fontSize = 18.sp,
                    lineHeight = 24.sp
                ),
                color = BoneDim,
                textAlign = TextAlign.Center,
                modifier = Modifier.graphicsLayer {
                    val t = ((ringFraction - 0.45f) / 0.45f).coerceIn(0f, 1f)
                    alpha = t
                    translationY = (1f - t) * 8.dp.toPx()
                }
            )
        }
        Text(
            text = "TAP TO ENTER",
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 8.sp,
                letterSpacing = 1.8.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = Ash,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 36.dp)
                .graphicsLayer {
                    val t = ((ringFraction - 0.6f) / 0.4f).coerceIn(0f, 1f)
                    alpha = t * 0.8f
                }
        )
    }
}

@Composable
private fun SlainBanner(
    boss: Boss,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val progress = remember(boss.id) { Animatable(0f) }
    LaunchedEffect(boss.id) {
        progress.animateTo(1f, tween(2100, easing = LinearEasing))
        onFinished()
    }
    val kicker = if (boss.isMain) "Great Enemy Felled" else "Enemy Felled"
    val runes = boss.runes?.takeIf { it > 0 }

    Box(
        modifier = modifier
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = 390.dp)
                .fillMaxWidth()
                .graphicsLayer {
                    val t = progress.value
                    alpha = bannerAlpha(t)
                    val enter = FastOutSlowInEasing.transform((t / 0.12f).coerceIn(0f, 1f))
                    val exit = ((t - 0.82f) / 0.18f).coerceIn(0f, 1f)
                    translationY = (1f - enter) * -14.dp.toPx() + exit * -10.dp.toPx()
                }
                .shadow(
                    elevation = 14.dp,
                    shape = RoundedCornerShape(12.dp),
                    clip = false,
                    ambientColor = Color.Black,
                    spotColor = Color.Black
                )
                .panel(
                    shape = RoundedCornerShape(12.dp),
                    background = Brush.verticalGradient(listOf(Color(0xF7250F0D), Color(0xF5130807))),
                    borderColor = Color(0xFFE5796E).copy(alpha = 0.6f)
                )
                .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.verticalGradient(listOf(Color(0xFF4A1714), Color(0xFF1C0A09))),
                        CircleShape
                    )
                    .border(1.dp, Color(0xFFD2564A).copy(alpha = 0.7f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painterResource(R.drawable.ic_dmg_slash),
                    contentDescription = null,
                    tint = Color(0xFFFFE2DC),
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = kicker.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.5.sp,
                        letterSpacing = 1.7.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = Color(0xFFE5796E),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = boss.name,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = Cinzel,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.5.sp,
                        lineHeight = 18.sp
                    ),
                    color = OnMedia,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.slainSlash(
                        progress = bannerSlash(progress.value),
                        visible = true
                    )
                )
            }
            if (runes != null) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "+${formatNumber(runes)}",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            lineHeight = 16.sp
                        ),
                        color = Color(0xFFF3DC9B),
                        maxLines = 1
                    )
                    Text(
                        text = "RUNES",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 8.5.sp,
                            letterSpacing = 1.5.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = OnMediaDim.copy(alpha = 0.75f),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

private fun bannerAlpha(t: Float): Float = when {
    t < 0.10f -> (t / 0.10f).coerceIn(0f, 1f)
    t <= 0.78f -> 1f
    else -> (1f - (t - 0.78f) / 0.22f).coerceIn(0f, 1f)
}

private fun bannerSlash(t: Float): Float = ((t - 0.18f) / 0.54f).coerceIn(0f, 1f)

@Composable
private fun DeathFlourish(
    serial: Int,
    bossName: String?,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(serial) {
        progress.snapTo(0f)
        progress.animateTo(1f, tween(1550, easing = LinearEasing))
        onFinished()
    }
    val widthDp = LocalConfiguration.current.screenWidthDp
    val titleSize = (widthDp * 0.082f).coerceIn(30f, 56f).sp
    val nameSize = (widthDp * 0.021f).coerceIn(14f, 20f).sp
    Box(
        modifier = modifier
            .graphicsLayer { alpha = deathAlpha(progress.value) }
            .drawBehind {
                drawRect(color = Color(0x66000000))
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color(0x805A0E0A),
                            Color(0xD90D0403)
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.5f),
                        radius = maxOf(size.width, size.height) * 0.78f
                    )
                )
            }
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Assertive },
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .widthIn(max = 360.dp)
                    .fillMaxWidth(0.78f)
                    .height(1.dp)
                    .graphicsLayer {
                        val t = progress.value
                        scaleX = FastOutSlowInEasing.transform((t / 0.18f).coerceIn(0f, 1f))
                    }
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color.Transparent, MediaCrimson.copy(alpha = 0.7f), Color.Transparent)
                        )
                    )
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = "YOU DIED",
                style = MaterialTheme.typography.displaySmall.copy(
                    fontFamily = Cinzel,
                    fontWeight = FontWeight.Bold,
                    fontSize = titleSize,
                    lineHeight = (titleSize.value * 1.1f).sp,
                    letterSpacing = 5.sp
                ),
                color = Color(0xFFE0695C),
                textAlign = TextAlign.Center,
                modifier = Modifier.graphicsLayer {
                    val t = progress.value
                    val k = FastOutSlowInEasing.transform((t / 0.22f).coerceIn(0f, 1f))
                    alpha = k
                    scaleX = 0.94f + 0.06f * k
                    scaleY = 0.94f + 0.06f * k
                }
            )
            if (bossName != null) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Felled by $bossName",
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontFamily = FellItalic,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = nameSize,
                        lineHeight = (nameSize.value * 1.3f).sp
                    ),
                    color = OnMediaDim,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.graphicsLayer {
                        val t = progress.value
                        val k = FastOutSlowInEasing.transform(((t - 0.12f) / 0.2f).coerceIn(0f, 1f))
                        alpha = k
                    }
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = "DEATH RECORDED",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = Jost,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 10.sp,
                    letterSpacing = 2.4.sp
                ),
                color = Color(0xFFF0A79E),
                modifier = Modifier.graphicsLayer {
                    val t = progress.value
                    val k = FastOutSlowInEasing.transform(((t - 0.18f) / 0.2f).coerceIn(0f, 1f))
                    alpha = k
                }
            )
        }
    }
}

private fun deathAlpha(t: Float): Float = when {
    t < 0.12f -> (t / 0.12f).coerceIn(0f, 1f)
    t <= 0.74f -> 1f
    else -> (1f - (t - 0.74f) / 0.26f).coerceIn(0f, 1f)
}

@Composable
private fun ErrorScreen(message: String, onRetry: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ScreenBrush)
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(68.dp)
                .clip(CircleShape)
                .background(Panel, CircleShape)
                .border(1.dp, LineSoft, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_skull),
                contentDescription = null,
                tint = CrimsonHi,
                modifier = Modifier.size(32.dp)
            )
        }
        Spacer(Modifier.height(16.dp))
        Text("The Grace went dark", style = MaterialTheme.typography.headlineSmall, color = Bone)
        Spacer(Modifier.height(8.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = Ash,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(20.dp))
        Button(
            onClick = onRetry,
            shape = RoundedCornerShape(8.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Ink),
            modifier = Modifier.height(48.dp)
        ) {
            Text("Try again", style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun LoadedApp(
    data: CompendiumData,
    state: UiState,
    vm: CompendiumViewModel
) {
    val widthDp = LocalConfiguration.current.screenWidthDp
    val wide = widthDp >= 600
    val dualPane = widthDp >= 840
    val snackbarHostState = remember { SnackbarHostState() }
    val regionNames = remember(data) { data.regions.associate { it.id to it.name } }
    val haptic = LocalHapticFeedback.current
    val onSelectTab: (AppTab) -> Unit = { tab ->
        if (state.haptics) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        vm.setTab(tab)
    }
    val motion = state.animations
    val view = LocalView.current
    DisposableEffect(state.keepAwake) {
        view.keepScreenOn = state.keepAwake
        onDispose { view.keepScreenOn = false }
    }
    val overlayOpen = state.showSettings || state.overlayBossId != null || state.overlayItemId != null
    val canBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    val nextToast = state.toastQueue.firstOrNull()
    LaunchedEffect(nextToast) {
        if (nextToast != null) {
            snackbarHostState.showSnackbar(message = nextToast, duration = SnackbarDuration.Short)
            vm.consumeToast()
        }
    }

    BackHandler(
        enabled = state.showSettings || state.overlayBossId != null ||
            state.overlayItemId != null || state.tab != AppTab.Foes
    ) {
        when {
            state.showSettings -> vm.closeSettings()
            state.overlayItemId != null -> vm.closeItemOverlay()
            state.overlayBossId != null -> vm.closeBossOverlay()
            else -> vm.setTab(AppTab.Foes)
        }
    }

    CompositionLocalProvider(
        LocalMotionEnabled provides state.animations,
        LocalHapticsEnabled provides state.haptics,
        LocalCompactMode provides (state.density == "compact")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (overlayOpen && canBlur) Modifier.blur(16.dp) else Modifier)
            ) {
                when (state.navStyle) {
                    NavStyle.Rail -> {
                        Row(modifier = Modifier.fillMaxSize()) {
                            Rail(
                                current = state.tab,
                                onSelect = onSelectTab,
                                killed = state.killed.size,
                                total = data.bosses.size,
                                wide = wide
                            )
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .statusBarsPadding()
                                    .navigationBarsPadding()
                            ) {
                                AppTopBar(
                                    tab = state.tab,
                                    killed = state.killed.size,
                                    total = data.bosses.size,
                                    onSettings = vm::openSettings
                                )
                                TabContent(
                                    data = data,
                                    state = state,
                                    vm = vm,
                                    dualPane = dualPane,
                                    modifier = Modifier.weight(1f).fillMaxWidth()
                                )
                            }
                        }
                    }
                    NavStyle.Pill, NavStyle.Dock, NavStyle.Crown, NavStyle.Arc, NavStyle.CrownGlass -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .statusBarsPadding()
                        ) {
                            AppTopBar(
                                tab = state.tab,
                                killed = state.killed.size,
                                total = data.bosses.size,
                                onSettings = vm::openSettings
                            )
                            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                val bottomInset = when (state.navStyle) {
                                    NavStyle.Pill -> 92.dp
                                    NavStyle.Crown -> 96.dp
                                    NavStyle.Arc -> 96.dp
                                    NavStyle.CrownGlass -> 112.dp
                                    else -> 0.dp
                                }
                                val contentModifier = if (bottomInset > 0.dp) {
                                    Modifier.fillMaxSize().padding(bottom = bottomInset).navigationBarsPadding()
                                } else {
                                    Modifier.fillMaxSize()
                                }
                                TabContent(
                                    data = data,
                                    state = state,
                                    vm = vm,
                                    dualPane = dualPane,
                                    modifier = contentModifier
                                )
                                when (state.navStyle) {
                                    NavStyle.Pill -> {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomCenter)
                                                .fillMaxWidth()
                                                .background(FadeBottom)
                                                .navigationBarsPadding()
                                                .height(92.dp)
                                        )
                                        GlassPill(
                                            current = state.tab,
                                            onSelect = onSelectTab,
                                            modifier = Modifier.align(Alignment.BottomCenter)
                                        )
                                    }
                                    NavStyle.Crown -> CrownBar(
                                        current = state.tab,
                                        onSelect = onSelectTab,
                                        modifier = Modifier.align(Alignment.BottomCenter)
                                    )
                                    NavStyle.Arc -> ArcBar(
                                        current = state.tab,
                                        onSelect = onSelectTab,
                                        modifier = Modifier.align(Alignment.BottomCenter)
                                    )
                                    NavStyle.CrownGlass -> CrownGlassBar(
                                        current = state.tab,
                                        onSelect = onSelectTab,
                                        modifier = Modifier.align(Alignment.BottomCenter)
                                    )
                                    else -> Unit
                                }
                            }
                            if (state.navStyle == NavStyle.Dock) {
                                DockBar(current = state.tab, onSelect = onSelectTab)
                            }
                        }
                    }
                }
            }

            val snackBottom = when (state.navStyle) {
                NavStyle.Pill -> 92.dp
                NavStyle.Dock -> 82.dp
                NavStyle.Rail -> 16.dp
                NavStyle.Crown -> 102.dp
                NavStyle.Arc -> 102.dp
                NavStyle.CrownGlass -> 116.dp
            }
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(start = 16.dp, end = 16.dp, bottom = snackBottom)
                    .navigationBarsPadding()
                    .widthIn(max = 560.dp)
            ) { snackbarData ->
                Snackbar(
                    snackbarData = snackbarData,
                    modifier = Modifier.border(1.dp, GoldLine, RoundedCornerShape(8.dp)),
                    shape = RoundedCornerShape(8.dp),
                    containerColor = Umber,
                    contentColor = Bone
                )
            }

            AnimatedVisibility(
                visible = overlayOpen,
                enter = if (motion) fadeIn(tween(180)) else EnterTransition.None,
                exit = if (motion) fadeOut(tween(160)) else ExitTransition.None,
                modifier = Modifier.fillMaxSize().zIndex(9f)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0x99000000))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClickLabel = "Close overlay",
                            role = Role.Button
                        ) {
                            when {
                                state.showSettings -> vm.closeSettings()
                                state.overlayItemId != null -> vm.closeItemOverlay()
                                else -> vm.closeBossOverlay()
                            }
                        }
                )
            }

            AnimatedContent(
                targetState = state.overlayBossId,
                modifier = Modifier.fillMaxSize().zIndex(10f),
                transitionSpec = {
                    if (!motion) {
                        EnterTransition.None togetherWith ExitTransition.None
                    } else {
                        (fadeIn(tween(220)) + scaleIn(
                            initialScale = 0.93f,
                            animationSpec = spring(dampingRatio = 0.82f, stiffness = 420f)
                        )) togetherWith
                            (fadeOut(tween(140)) + scaleOut(targetScale = 0.97f, animationSpec = tween(150)))
                    }
                },
                label = "bossOverlay"
            ) { id ->
                val overlayBoss = id?.let { data.bossById[it] }
                if (overlayBoss != null) {
                    BossOverlay(
                        boss = overlayBoss,
                        regionName = regionNames[overlayBoss.region] ?: overlayBoss.region,
                        tabName = shortTabName(overlayBoss.tab, data.tabById[overlayBoss.tab]?.name ?: ""),
                        totalBosses = data.bosses.size,
                        killed = overlayBoss.id in state.killed,
                        deaths = state.deaths[overlayBoss.id] ?: 0,
                        onToggleKilled = { vm.toggleKilled(overlayBoss.id) },
                        onDeathDelta = { delta -> vm.bumpDeaths(overlayBoss.id, delta) },
                        onShowOnMap = { vm.showOnMap(overlayBoss.id) },
                        onDismiss = vm::closeBossOverlay
                    )
                }
            }

            AnimatedContent(
                targetState = state.overlayItemId,
                modifier = Modifier.fillMaxSize().zIndex(10f),
                transitionSpec = {
                    if (!motion) {
                        EnterTransition.None togetherWith ExitTransition.None
                    } else {
                        (fadeIn(tween(220)) + scaleIn(
                            initialScale = 0.95f,
                            animationSpec = spring(dampingRatio = 0.82f, stiffness = 420f)
                        )) togetherWith
                            (fadeOut(tween(140)) + scaleOut(targetScale = 0.97f, animationSpec = tween(150)))
                    }
                },
                label = "itemOverlay"
            ) { id ->
                val overlayItem = id?.let { data.gearById[it] }
                if (overlayItem != null) {
                    ItemOverlay(item = overlayItem, state = state, vm = vm, onDismiss = vm::closeItemOverlay)
                }
            }

            AnimatedContent(
                targetState = state.showSettings,
                modifier = Modifier.fillMaxSize().zIndex(11f),
                transitionSpec = {
                    if (!motion) {
                        EnterTransition.None togetherWith ExitTransition.None
                    } else {
                        (fadeIn(tween(200)) + scaleIn(
                            initialScale = 0.96f,
                            animationSpec = spring(dampingRatio = 0.85f, stiffness = 420f)
                        )) togetherWith
                            (fadeOut(tween(140)) + scaleOut(targetScale = 0.98f, animationSpec = tween(150)))
                    }
                },
                label = "settingsOverlay"
            ) { shown ->
                if (shown) SettingsOverlay(data = data, state = state, vm = vm)
            }
        }
    }
}

@Composable
private fun AppTopBar(tab: AppTab, killed: Int, total: Int, onSettings: () -> Unit) {
    val progress = if (total > 0) killed.toFloat() / total else 0f
    Column(modifier = Modifier.fillMaxWidth().background(Ink.copy(alpha = 0.96f))) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                BrandMark(34.dp)
                Column {
                    Text(
                        text = "TARNISHED",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = Cinzel,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.5.sp,
                            letterSpacing = 0.4.sp
                        ),
                        color = Bone,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "COMPENDIUM",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 7.5.sp,
                            letterSpacing = 2.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = Gold,
                        maxLines = 1
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = tab.label.uppercase(),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 14.sp,
                        letterSpacing = 1.4.sp
                    ),
                    color = Bone,
                    maxLines = 1
                )
                Text(
                    text = tabSubtitle(tab).uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 7.5.sp,
                        letterSpacing = 1.4.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = Gold,
                    maxLines = 1
                )
            }
            Spacer(Modifier.width(8.dp))
            ProgressRing(
                progress = progress,
                size = 36.dp,
                strokeWidth = 2.5.dp
            )
            IconButton(
                onClick = onSettings,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_settings),
                    contentDescription = "Open settings",
                    tint = BoneDim,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(LineSoft))
    }
}

@Composable
private fun TabContent(
    data: CompendiumData,
    state: UiState,
    vm: CompendiumViewModel,
    dualPane: Boolean,
    modifier: Modifier = Modifier
) {
    val motion = LocalMotionEnabled.current
    if (!motion) {
        TabBody(data, state, vm, dualPane, state.tab, modifier)
        return
    }
    val density = LocalDensity.current
    AnimatedContent(
        targetState = state.tab,
        modifier = modifier,
        transitionSpec = {
            val forward = targetState.ordinal >= initialState.ordinal
            val plan = TransitionRules.plan(
                preset = state.transitionPreset,
                navStyle = state.navStyle,
                forward = forward,
                custom = state.customTransition
            )
            val duration = plan.durationMs
            var enter: EnterTransition = if (plan.fade) {
                fadeIn(tween(duration, easing = FastOutSlowInEasing))
            } else {
                EnterTransition.None
            }
            var exit: ExitTransition = if (plan.fade) {
                fadeOut(tween((duration * 2) / 3, easing = FastOutSlowInEasing))
            } else {
                ExitTransition.None
            }
            if (plan.travelDp > 0) {
                val travelPx = with(density) { plan.travelDp.dp.roundToPx() }
                val exitPx = (travelPx * 0.55f).toInt()
                if (plan.axis == "vertical") {
                    enter += slideInVertically(tween(duration, easing = FastOutSlowInEasing)) {
                        plan.direction * travelPx
                    }
                    exit += slideOutVertically(tween((duration * 0.8).toInt())) {
                        -plan.direction * exitPx
                    }
                } else {
                    enter += slideInHorizontally(tween(duration, easing = FastOutSlowInEasing)) {
                        plan.direction * travelPx
                    }
                    exit += slideOutHorizontally(tween((duration * 0.8).toInt())) {
                        -plan.direction * exitPx
                    }
                }
            }
            enter togetherWith exit
        },
        label = "tabContent"
    ) { tab ->
        TabBody(data, state, vm, dualPane, tab, Modifier.fillMaxSize())
    }
}

private fun resolveDualPane(override: String, auto: Boolean): Boolean = when (override) {
    "tablet" -> true
    "small" -> false
    else -> auto
}

@Composable
private fun TabBody(
    data: CompendiumData,
    state: UiState,
    vm: CompendiumViewModel,
    dualPane: Boolean,
    tab: AppTab,
    modifier: Modifier
) {
    when (tab) {
        AppTab.Foes -> FoesScreen(
            data, state, vm, resolveDualPane(state.layoutFoes, dualPane), modifier
        )
        AppTab.Atlas -> AtlasScreen(
            data, state, vm, resolveDualPane(state.layoutAtlas, dualPane), modifier
        )
        AppTab.Armory -> ArmoryScreen(
            data, state, vm, resolveDualPane(state.layoutArmory, dualPane), modifier
        )
        AppTab.Hunt -> HuntScreen(data, state, vm, modifier)
    }
}

@Composable
private fun GlassPill(
    current: AppTab,
    onSelect: (AppTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(32.dp)
    val motion = LocalMotionEnabled.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 18.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .height(64.dp)
                .shadow(20.dp, shape, clip = false, ambientColor = Color.Black, spotColor = Color.Black)
                .clip(shape)
                .background(GlassFill, shape)
                .border(1.dp, GlassEdge, shape)
                .padding(5.dp)
        ) {
            val itemShape = RoundedCornerShape(27.dp)
            val itemWidth = maxWidth / AppTab.entries.size
            val indicatorX by animateDpAsState(
                targetValue = itemWidth * current.ordinal,
                animationSpec = if (motion) {
                    spring(dampingRatio = 0.76f, stiffness = 360f)
                } else {
                    tween(0)
                },
                label = "pillIndicator"
            )
            Box(
                modifier = Modifier
                    .offset(x = indicatorX)
                    .width(itemWidth)
                    .fillMaxHeight()
                    .clip(itemShape)
                    .background(Gold.copy(alpha = 0.16f), itemShape)
                    .border(1.dp, Gold.copy(alpha = 0.34f), itemShape)
            )
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppTab.entries.forEach { tab ->
                    val isSelected = tab == current
                    val tint by animateColorAsState(
                        targetValue = if (isSelected) GoldHi else Ash,
                        animationSpec = tween(if (motion) 220 else 0),
                        label = "pillTint"
                    )
                    val scale by animateFloatAsState(
                        targetValue = if (isSelected) 1.14f else 1f,
                        animationSpec = if (motion) {
                            spring(dampingRatio = 0.55f, stiffness = 380f)
                        } else {
                            tween(0)
                        },
                        label = "pillScale"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .semantics {
                                selected = isSelected
                                role = Role.Tab
                            }
                            .clickable(onClickLabel = "Open ${tab.label}") { onSelect(tab) },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                painter = painterResource(tabIcon(tab)),
                                contentDescription = null,
                                tint = tint,
                                modifier = Modifier
                                    .size(21.dp)
                                    .graphicsLayer {
                                        scaleX = scale
                                        scaleY = scale
                                    }
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = tab.label.uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 8.sp,
                                    letterSpacing = 1.1.sp,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                                ),
                                color = tint,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Rail(
    current: AppTab,
    onSelect: (AppTab) -> Unit,
    killed: Int,
    total: Int,
    wide: Boolean
) {
    val railWidth = if (wide) 92.dp else 72.dp
    val itemWidth = if (wide) 76.dp else 58.dp
    val motion = LocalMotionEnabled.current
    Row(Modifier.fillMaxHeight()) {
        Column(
            modifier = Modifier
                .width(railWidth)
                .fillMaxHeight()
                .background(Ink)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(vertical = 14.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            BrandMark(if (wide) 42.dp else 32.dp)
            Spacer(Modifier.height(6.dp))
            Text(
                text = "COMPENDIUM",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = if (wide) 7.sp else 6.sp,
                    letterSpacing = if (wide) 1.4.sp else 0.8.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = Gold,
                maxLines = 1
            )
            Spacer(Modifier.height(14.dp))
            AppTab.entries.forEach { tab ->
                val isSelected = tab == current
                val tint by animateColorAsState(
                    targetValue = if (isSelected) GoldHi else Ash,
                    animationSpec = tween(if (motion) 200 else 0),
                    label = "railTint"
                )
                val shape = RoundedCornerShape(8.dp)
                Box(
                    modifier = Modifier
                        .padding(vertical = 3.dp)
                        .width(itemWidth)
                        .height(64.dp)
                        .clip(shape)
                        .then(
                            if (isSelected) {
                                Modifier.background(GoldGradSoft, shape).border(1.dp, GoldLine, shape)
                            } else {
                                Modifier
                            }
                        )
                        .semantics {
                            selected = isSelected
                            role = Role.Tab
                        }
                        .clickable(onClickLabel = "Open ${tab.label}") { onSelect(tab) }
                ) {
                    if (isSelected) {
                        Box(
                            Modifier
                                .align(Alignment.CenterStart)
                                .width(2.dp)
                                .height(22.dp)
                                .background(GoldHi)
                        )
                    }
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            painter = painterResource(tabIcon(tab)),
                            contentDescription = null,
                            tint = tint,
                            modifier = Modifier.size(21.dp)
                        )
                        Spacer(Modifier.height(5.dp))
                        Text(
                            text = tab.label.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = if (wide) 8.5.sp else 7.sp,
                                letterSpacing = if (wide) 1.2.sp else 0.7.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = tint,
                            maxLines = 1
                        )
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            Text(
                text = if (total > 0) "$killed / $total" else "$killed",
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.sp),
                color = GoldHi
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "SLAIN",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 7.5.sp,
                    letterSpacing = 1.6.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = Ash
            )
        }
        Box(Modifier.width(1.dp).fillMaxHeight().background(LineSoft))
    }
}

@Composable
private fun CrownBar(
    current: AppTab,
    onSelect: (AppTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val motion = LocalMotionEnabled.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(FadeBottom)
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Box(
            modifier = Modifier.fillMaxWidth().height(96.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(64.dp)
                    .background(Ink.copy(alpha = 0.97f))
                    .drawBehind {
                        drawLine(
                            brush = Brush.horizontalGradient(
                                listOf(Color.Transparent, Gold.copy(alpha = 0.55f), Color.Transparent)
                            ),
                            start = Offset(0f, 0f),
                            end = Offset(size.width, 0f),
                            strokeWidth = 1.dp.toPx()
                        )
                    },
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppTab.entries.forEachIndexed { index, tab ->
                    if (index == 2) Spacer(Modifier.width(66.dp))
                    val isSelected = tab == current
                    val tint by animateColorAsState(
                        targetValue = if (isSelected) GoldHi else Ash,
                        animationSpec = tween(if (motion) 200 else 0),
                        label = "crownTint"
                    )
                    val scale by animateFloatAsState(
                        targetValue = if (isSelected) 1.12f else 1f,
                        animationSpec = if (motion) spring(dampingRatio = 0.55f, stiffness = 380f) else tween(0),
                        label = "crownScale"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .semantics {
                                selected = isSelected
                                role = Role.Tab
                            }
                            .clickable(onClickLabel = "Open ${tab.label}") { onSelect(tab) },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                painter = painterResource(tabIcon(tab)),
                                contentDescription = null,
                                tint = tint,
                                modifier = Modifier
                                    .size(21.dp)
                                    .graphicsLayer {
                                        scaleX = scale
                                        scaleY = scale
                                    }
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = tab.label.uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 8.sp,
                                    letterSpacing = 1.1.sp,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                                ),
                                color = tint,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 4.dp)
                    .size(56.dp)
                    .shadow(12.dp, CircleShape, clip = false, ambientColor = Color.Black, spotColor = Color.Black)
                    .clip(CircleShape)
                    .background(GoldGrad, CircleShape)
                    .border(2.dp, GoldHi.copy(alpha = 0.85f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_brand),
                    contentDescription = "Rune crown crest",
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(34.dp)
                )
            }
        }
    }
}

@Composable
private fun CrownGlassBar(
    current: AppTab,
    onSelect: (AppTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val motion = LocalMotionEnabled.current
    val shape = RoundedCornerShape(32.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(FadeBottom)
            .navigationBarsPadding()
            .padding(top = 18.dp, bottom = 8.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .height(92.dp)
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(64.dp)
                    .shadow(20.dp, shape, clip = false, ambientColor = Color.Black, spotColor = Color.Black)
                    .clip(shape)
                    .background(GlassFill, shape)
                    .border(1.dp, GlassEdge, shape)
                    .padding(5.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AppTab.entries.forEachIndexed { index, tab ->
                        if (index == 2) Spacer(Modifier.width(44.dp))
                        val isSelected = tab == current
                        val tint by animateColorAsState(
                            targetValue = if (isSelected) GoldHi else Ash,
                            animationSpec = tween(if (motion) 220 else 0),
                            label = "crownGlassTint"
                        )
                        val scale by animateFloatAsState(
                            targetValue = if (isSelected) 1.12f else 1f,
                            animationSpec = if (motion) {
                                spring(dampingRatio = 0.55f, stiffness = 380f)
                            } else {
                                tween(0)
                            },
                            label = "crownGlassScale"
                        )
                        val itemShape = RoundedCornerShape(22.dp)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(itemShape)
                                .then(
                                    if (isSelected) {
                                        Modifier
                                            .background(Gold.copy(alpha = 0.18f), itemShape)
                                            .border(1.dp, Gold.copy(alpha = 0.34f), itemShape)
                                    } else {
                                        Modifier
                                    }
                                )
                                .semantics {
                                    selected = isSelected
                                    role = Role.Tab
                                }
                                .clickable(onClickLabel = "Open ${tab.label}") { onSelect(tab) },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    painter = painterResource(tabIcon(tab)),
                                    contentDescription = null,
                                    tint = tint,
                                    modifier = Modifier
                                        .size(21.dp)
                                        .graphicsLayer {
                                            scaleX = scale
                                            scaleY = scale
                                        }
                                )
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    text = tab.label.uppercase(),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 8.sp,
                                        letterSpacing = 1.1.sp,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                                    ),
                                    color = tint,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .size(48.dp)
                    .shadow(14.dp, CircleShape, clip = false, ambientColor = Color.Black, spotColor = Color.Black)
                    .clip(CircleShape)
                    .background(GoldGrad, CircleShape)
                    .border(2.dp, GoldHi.copy(alpha = 0.85f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_brand),
                    contentDescription = "Rune crown crest",
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    }
}

@Composable
private fun ArcBar(
    current: AppTab,
    onSelect: (AppTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val motion = LocalMotionEnabled.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(FadeBottom)
            .navigationBarsPadding(),
        contentAlignment = Alignment.BottomCenter
    ) {
        Box(modifier = Modifier.fillMaxWidth().height(96.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawBehind {
                        val stroke = 1.5.dp.toPx()
                        drawArc(
                            brush = Brush.horizontalGradient(
                                listOf(
                                    Color.Transparent,
                                    Gold.copy(alpha = 0.65f),
                                    GoldHi.copy(alpha = 0.7f),
                                    Gold.copy(alpha = 0.65f),
                                    Color.Transparent
                                )
                            ),
                            startAngle = 200f,
                            sweepAngle = 140f,
                            useCenter = false,
                            topLeft = Offset(-size.width * 0.06f, size.height * 0.38f),
                            size = Size(size.width * 1.12f, size.height * 1.55f),
                            style = Stroke(width = stroke)
                        )
                        drawArc(
                            color = GoldHi.copy(alpha = 0.3f),
                            startAngle = 214f,
                            sweepAngle = 112f,
                            useCenter = false,
                            topLeft = Offset(-size.width * 0.06f, size.height * 0.46f),
                            size = Size(size.width * 1.12f, size.height * 1.5f),
                            style = Stroke(width = stroke * 0.6f)
                        )
                    }
            )
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                AppTab.entries.forEach { tab ->
                    val isSelected = tab == current
                    val lift by animateDpAsState(
                        targetValue = if (isSelected) (-14).dp else 0.dp,
                        animationSpec = if (motion) spring(dampingRatio = 0.62f, stiffness = 380f) else tween(0),
                        label = "arcLift"
                    )
                    val tint by animateColorAsState(
                        targetValue = if (isSelected) GoldHi else Ash,
                        animationSpec = tween(if (motion) 220 else 0),
                        label = "arcTint"
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .offset(y = lift)
                            .semantics {
                                selected = isSelected
                                role = Role.Tab
                            }
                            .clickable(onClickLabel = "Open ${tab.label}") { onSelect(tab) }
                            .padding(bottom = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .then(
                                    if (isSelected) {
                                        Modifier
                                            .background(GoldGradSoft, CircleShape)
                                            .border(1.dp, Gold, CircleShape)
                                    } else {
                                        Modifier
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(tabIcon(tab)),
                                contentDescription = null,
                                tint = tint,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = tab.label.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 8.sp,
                                letterSpacing = 1.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = tint,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DockBar(current: AppTab, onSelect: (AppTab) -> Unit) {
    val motion = LocalMotionEnabled.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Ink)
            .navigationBarsPadding()
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(Color.Transparent, Gold.copy(alpha = 0.45f), Color.Transparent)
                    )
                )
        )
        Row(
            modifier = Modifier.fillMaxWidth().height(64.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppTab.entries.forEach { tab ->
                val isSelected = tab == current
                val tint by animateColorAsState(
                    targetValue = if (isSelected) GoldHi else Ash,
                    animationSpec = tween(if (motion) 200 else 0),
                    label = "dockTint"
                )
                val scale by animateFloatAsState(
                    targetValue = if (isSelected) 1.12f else 1f,
                    animationSpec = if (motion) {
                        spring(dampingRatio = 0.55f, stiffness = 380f)
                    } else {
                        tween(0)
                    },
                    label = "dockScale"
                )
                val markerAlpha by animateFloatAsState(
                    targetValue = if (isSelected) 1f else 0f,
                    animationSpec = tween(if (motion) 200 else 0),
                    label = "dockMarker"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .semantics {
                            selected = isSelected
                            role = Role.Tab
                        }
                        .clickable(onClickLabel = "Open ${tab.label}") { onSelect(tab) },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        Modifier
                            .align(Alignment.TopCenter)
                            .width(26.dp)
                            .height(2.dp)
                            .graphicsLayer {
                                alpha = markerAlpha
                                scaleX = 0.5f + markerAlpha * 0.5f
                            }
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color.Transparent, GoldHi, Color.Transparent)
                                )
                            )
                    )
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            painter = painterResource(tabIcon(tab)),
                            contentDescription = null,
                            tint = tint,
                            modifier = Modifier
                                .size(22.dp)
                                .graphicsLayer {
                                    scaleX = scale
                                    scaleY = scale
                                }
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = tab.label.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.sp,
                                letterSpacing = 1.3.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = tint
                        )
                    }
                }
            }
        }
    }
}
