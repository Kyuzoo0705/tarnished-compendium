package com.kyuzoo.tarnishedcompendium.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyuzoo.tarnishedcompendium.AppTab
import com.kyuzoo.tarnishedcompendium.CompendiumViewModel
import com.kyuzoo.tarnishedcompendium.R
import com.kyuzoo.tarnishedcompendium.UiState
import com.kyuzoo.tarnishedcompendium.data.CompendiumData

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
    when {
        state.loading && data == null -> LoadingScreen()
        data == null -> ErrorScreen(
            message = state.error ?: "Could not load the compendium data.",
            onRetry = vm::load
        )
        else -> LoadedApp(data = data, state = state, vm = vm)
    }
}

@Composable
private fun LoadingScreen() {
    Box(
        modifier = Modifier.fillMaxSize().background(ScreenBrush),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            BrandMark(48.dp)
            Spacer(Modifier.height(16.dp))
            CircularProgressIndicator(
                color = GoldHi,
                trackColor = GoldSoft,
                strokeWidth = 3.dp,
                modifier = Modifier.size(34.dp)
            )
            Spacer(Modifier.height(14.dp))
            Text(
                text = "Opening the compendium…",
                style = MaterialTheme.typography.bodyMedium,
                color = BoneDim
            )
        }
    }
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
    val rail = widthDp >= 600
    val dualPane = widthDp >= 840
    val snackbarHostState = remember { SnackbarHostState() }
    val regionNames = remember(data) { data.regions.associate { it.id to it.name } }

    val nextToast = state.toastQueue.firstOrNull()
    LaunchedEffect(nextToast) {
        if (nextToast != null) {
            snackbarHostState.showSnackbar(message = nextToast, duration = SnackbarDuration.Short)
            vm.consumeToast()
        }
    }

    BackHandler(
        enabled = state.overlayBossId != null || state.overlayItemId != null || state.tab != AppTab.Foes
    ) {
        when {
            state.overlayBossId != null -> vm.closeBossOverlay()
            state.overlayItemId != null -> vm.closeItemOverlay()
            else -> vm.setTab(AppTab.Foes)
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(ScreenBrush)) {
        if (rail) {
            Row(modifier = Modifier.fillMaxSize()) {
                Rail(
                    current = state.tab,
                    onSelect = vm::setTab,
                    killed = state.killed.size,
                    total = data.bosses.size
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
                        total = data.bosses.size
                    )
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        TabContent(data, state, vm, dualPane)
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
            ) {
                AppTopBar(
                    tab = state.tab,
                    killed = state.killed.size,
                    total = data.bosses.size
                )
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    TabContent(data, state, vm, dualPane = false)
                }
                BottomBar(current = state.tab, onSelect = vm::setTab)
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(start = 16.dp, end = 16.dp, bottom = if (rail) 16.dp else 84.dp)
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
    }

    val overlayBoss = state.overlayBossId?.let { data.bossById[it] }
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

    val overlayItem = state.overlayItemId?.let { data.gearById[it] }
    if (overlayItem != null) {
        ItemOverlay(item = overlayItem, onDismiss = vm::closeItemOverlay)
    }
}

@Composable
private fun AppTopBar(tab: AppTab, killed: Int, total: Int) {
    val progress = if (total > 0) killed.toFloat() / total else 0f
    Column(modifier = Modifier.fillMaxWidth().background(Color(0xF50C0907))) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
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
                        maxLines = 1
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
            Spacer(Modifier.width(10.dp))
            ProgressRing(
                progress = progress,
                size = 36.dp,
                strokeWidth = 2.5.dp
            )
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(LineSoft))
    }
}

@Composable
private fun TabContent(
    data: CompendiumData,
    state: UiState,
    vm: CompendiumViewModel,
    dualPane: Boolean
) {
    when (state.tab) {
        AppTab.Foes -> FoesScreen(data, state, vm, dualPane, Modifier.fillMaxSize())
        AppTab.Atlas -> AtlasScreen(data, state, vm, dualPane, Modifier.fillMaxSize())
        AppTab.Armory -> ArmoryScreen(data, state, vm, dualPane, Modifier.fillMaxSize())
        AppTab.Hunt -> HuntScreen(data, state, vm, Modifier.fillMaxSize())
    }
}

@Composable
private fun Rail(
    current: AppTab,
    onSelect: (AppTab) -> Unit,
    killed: Int,
    total: Int
) {
    Row(Modifier.fillMaxHeight()) {
        Column(
            modifier = Modifier
                .width(92.dp)
                .fillMaxHeight()
                .background(Color(0xFF0C0907))
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(vertical = 14.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            BrandMark(42.dp)
            Spacer(Modifier.height(6.dp))
            Text(
                text = "COMPENDIUM",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 7.sp,
                    letterSpacing = 1.4.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = Gold,
                maxLines = 1
            )
            Spacer(Modifier.height(16.dp))
            AppTab.entries.forEach { tab ->
                val isSelected = tab == current
                val shape = RoundedCornerShape(8.dp)
                Box(
                    modifier = Modifier
                        .padding(vertical = 3.dp)
                        .width(76.dp)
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
                            tint = if (isSelected) GoldHi else Ash,
                            modifier = Modifier.size(21.dp)
                        )
                        Spacer(Modifier.height(5.dp))
                        Text(
                            text = tab.label.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 8.5.sp,
                                letterSpacing = 1.2.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = if (isSelected) GoldHi else Ash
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
private fun BottomBar(current: AppTab, onSelect: (AppTab) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF0C0907))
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
                    if (isSelected) {
                        Box(
                            Modifier
                                .align(Alignment.TopCenter)
                                .width(26.dp)
                                .height(2.dp)
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(Color.Transparent, GoldHi, Color.Transparent)
                                    )
                                )
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            painter = painterResource(tabIcon(tab)),
                            contentDescription = null,
                            tint = if (isSelected) GoldHi else Ash,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = tab.label.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.sp,
                                letterSpacing = 1.3.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = if (isSelected) GoldHi else Ash
                        )
                    }
                }
            }
        }
    }
}
