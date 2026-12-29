package com.kyuzoo.tarnishedcompendium.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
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
        modifier = Modifier.fillMaxSize().background(Coal),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(color = Gold, trackColor = GoldSoft)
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
            .background(Coal)
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_skull),
            contentDescription = null,
            tint = CrimsonHi,
            modifier = Modifier.size(52.dp)
        )
        Spacer(Modifier.height(14.dp))
        Text("The Grace went dark", style = MaterialTheme.typography.headlineSmall, color = Bone)
        Spacer(Modifier.height(8.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = Ash,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(18.dp))
        Button(
            onClick = onRetry,
            shape = RoundedCornerShape(24.dp),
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

    Box(modifier = Modifier.fillMaxSize().background(Coal)) {
        if (rail) {
            Row(modifier = Modifier.fillMaxSize()) {
                Rail(
                    current = state.tab,
                    onSelect = vm::setTab
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                ) {
                    TabContent(data, state, vm, dualPane)
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
            ) {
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
        )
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
private fun Rail(current: AppTab, onSelect: (AppTab) -> Unit) {
    Column(
        modifier = Modifier
            .width(88.dp)
            .fillMaxHeight()
            .background(Charcoal)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_hunt),
            contentDescription = null,
            tint = GoldHi,
            modifier = Modifier.size(28.dp)
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "COMPENDIUM",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, letterSpacing = 1.1.sp),
            color = Gold,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(16.dp))
        AppTab.entries.forEach { tab ->
            val isSelected = tab == current
            Column(
                modifier = Modifier
                    .padding(vertical = 4.dp)
                    .width(72.dp)
                    .height(64.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (isSelected) GoldSoft else androidx.compose.ui.graphics.Color.Transparent)
                    .semantics {
                        selected = isSelected
                        role = Role.Tab
                    }
                    .clickable(onClickLabel = "Open ${tab.label}") { onSelect(tab) },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    painter = painterResource(tabIcon(tab)),
                    contentDescription = null,
                    tint = if (isSelected) GoldHi else Ash,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = tab.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isSelected) GoldHi else Ash
                )
            }
        }
    }
}

@Composable
private fun BottomBar(current: AppTab, onSelect: (AppTab) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Charcoal)
            .navigationBarsPadding()
            .height(64.dp),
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
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .width(32.dp)
                            .height(2.dp)
                            .background(Gold)
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        painter = painterResource(tabIcon(tab)),
                        contentDescription = null,
                        tint = if (isSelected) GoldHi else Ash,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSelected) GoldHi else Ash
                    )
                }
            }
        }
    }
}
