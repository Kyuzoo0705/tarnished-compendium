package com.tarnished.compendium.ui

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tarnished.compendium.AppTab
import com.tarnished.compendium.CompendiumViewModel
import com.tarnished.compendium.NavStyle
import com.tarnished.compendium.R
import com.tarnished.compendium.ThemeMode
import com.tarnished.compendium.UiState
import com.tarnished.compendium.data.CompendiumData
import com.tarnished.compendium.data.ProgressBackup
import com.tarnished.compendium.data.WallpaperOptions
import com.tarnished.compendium.data.customWallpaperFile
import com.tarnished.compendium.domain.CustomTransition
import com.tarnished.compendium.domain.DisplayModeRules
import com.tarnished.compendium.domain.HuntRules
import com.tarnished.compendium.domain.TransitionPreset
import com.tarnished.compendium.domain.TransitionRules
import com.tarnished.compendium.domain.formatNumber
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val GITHUB_URL = "https://github.com/kyuzoo0705/tarnished-compendium"
private const val WEBSITE_URL = "https://kyuzoo0705.github.io/tarnished-compendium/"

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsOverlay(
    data: CompendiumData,
    state: UiState,
    vm: CompendiumViewModel
) {
    var confirmReset by remember { mutableStateOf(false) }
    var confirmClearHistory by remember { mutableStateOf(false) }
    var backupStatus by remember { mutableStateOf<String?>(null) }
    var backupOk by remember { mutableStateOf(true) }
    var shareStatus by remember { mutableStateOf<String?>(null) }
    var wallpaperStatus by remember { mutableStateOf<String?>(null) }
    val hapticsOn = LocalHapticsEnabled.current
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val tick: () -> Unit = {
        if (hapticsOn) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    val customExists = remember(state.customWallpaperRevision) {
        customWallpaperFile(context).exists()
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            val saved = runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(vm.exportBackup().toByteArray(Charsets.UTF_8))
                } ?: error("Could not open the chosen file.")
            }.isSuccess
            backupOk = saved
            backupStatus = if (saved) {
                "Backup saved to the chosen file."
            } else {
                "Could not write the backup file."
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val parsed = runCatching {
                val raw = context.contentResolver.openInputStream(uri)
                    ?.bufferedReader(Charsets.UTF_8)
                    ?.use { it.readText() }
                    ?: error("Could not read the selected file.")
                ProgressBackup.decode(raw, data.bossById.keys).getOrThrow()
            }
            parsed.onSuccess { backup ->
                tick()
                vm.importBackup(backup)
                backupOk = true
                backupStatus = "Backup imported · ${backup.killed.size} slain · " +
                    "${backup.deaths.values.sum()} deaths"
            }.onFailure { error ->
                backupOk = false
                backupStatus = error.message ?: "Could not read that backup file."
            }
        }
    }

    val imageLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) { importCustomWallpaper(context, uri) }
                if (ok) {
                    tick()
                    vm.refreshCustomWallpaper()
                    wallpaperStatus = "Custom wallpaper applied."
                } else {
                    wallpaperStatus = "Could not use that image. Try another one."
                }
            }
        }
    }

    OverlayWindow(
        title = "Settings",
        onDismiss = vm::closeSettings,
        closeDescription = "Close settings",
        backdrop = Modifier.settingsBackdrop(),
        trailing = {
            TagBadge(
                text = "On this device",
                contentColor = GoldHi,
                background = GoldSoft,
                borderColor = GoldLine,
                modifier = Modifier.padding(end = 6.dp)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 20.dp)
        ) {
            // ---- Navigation ----
            SectionLabel("Navigation")
            Spacer(Modifier.height(8.dp))
            NavStyle.entries.toList().chunked(3).forEachIndexed { rowIndex, row ->
                if (rowIndex > 0) Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    row.forEach { style ->
                        NavStyleCard(
                            style = style,
                            selected = state.navStyle == style,
                            onClick = {
                                tick()
                                vm.setNavStyle(style)
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = state.navStyle.blurb,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                color = Ash
            )
            Spacer(Modifier.height(12.dp))
            SectionLabel("Preferred start tab", color = Ash)
            Spacer(Modifier.height(2.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                AppTab.entries.forEach { tab ->
                    ChoiceChip(
                        label = tab.label,
                        selected = state.startTab == tab,
                        onClick = {
                            tick()
                            vm.setStartTab(tab)
                        }
                    )
                }
            }

            // ---- Tab transitions ----
            Spacer(Modifier.height(16.dp))
            SectionLabel("Tab transitions")
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Choose how content moves when you switch tabs. Match nav follows the active navigation style; Custom lets you set the timing yourself.",
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 17.sp),
                color = Ash
            )
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TransitionPreset.entries.forEach { preset ->
                    ChoiceChip(
                        label = preset.label,
                        selected = state.transitionPreset == preset,
                        onClick = {
                            tick()
                            vm.setTransitionPreset(preset)
                        }
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            TransitionPreview(
                preset = state.transitionPreset,
                navStyle = state.navStyle,
                custom = state.customTransition,
                modifier = Modifier.fillMaxWidth()
            )
            if (state.transitionPreset == TransitionPreset.Custom) {
                Spacer(Modifier.height(8.dp))
                Box(Modifier.fillMaxWidth().panel(shape = RoundedCornerShape(10.dp))) {
                    Column(Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                        StepSetting(
                            title = "Duration",
                            value = "${state.customTransition.durationMs} ms",
                            onDecrease = {
                                vm.setCustomTransitionDuration(state.customTransition.durationMs - 20)
                            },
                            onIncrease = {
                                vm.setCustomTransitionDuration(state.customTransition.durationMs + 20)
                            },
                            decreaseEnabled = state.customTransition.durationMs > TransitionRules.MIN_DURATION,
                            increaseEnabled = state.customTransition.durationMs < TransitionRules.MAX_DURATION
                        )
                        Box(Modifier.fillMaxWidth().height(1.dp).background(LineSoft))
                        StepSetting(
                            title = "Travel distance",
                            value = "${state.customTransition.distanceDp} dp",
                            onDecrease = {
                                vm.setCustomTransitionDistance(state.customTransition.distanceDp - 4)
                            },
                            onIncrease = {
                                vm.setCustomTransitionDistance(state.customTransition.distanceDp + 4)
                            },
                            decreaseEnabled = state.customTransition.distanceDp > TransitionRules.MIN_DISTANCE,
                            increaseEnabled = state.customTransition.distanceDp < TransitionRules.MAX_DISTANCE
                        )
                        Box(Modifier.fillMaxWidth().height(1.dp).background(LineSoft))
                        ToggleRow(
                            title = "Fade",
                            subtitle = "Blend the outgoing and incoming tabs while they move",
                            checked = state.customTransition.fade,
                            onCheckedChange = {
                                tick()
                                vm.setCustomTransitionFade(it)
                            }
                        )
                    }
                }
            }

            // ---- Appearance ----
            Spacer(Modifier.height(16.dp))
            SectionLabel("Appearance")
            Spacer(Modifier.height(8.dp))
            Box(Modifier.fillMaxWidth().panel(shape = RoundedCornerShape(10.dp))) {
                Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    Text(
                        text = "Theme",
                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp),
                        color = Bone
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Dark keeps the night vigil; Light uses parchment tones; Adaptive follows your phone.",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp, lineHeight = 16.sp),
                        color = Ash
                    )
                    Spacer(Modifier.height(4.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ThemeMode.entries.forEach { mode ->
                            ChoiceChip(
                                label = mode.label,
                                selected = state.themeMode == mode,
                                onClick = {
                                    tick()
                                    vm.setThemeMode(mode)
                                }
                            )
                        }
                    }
                    Box(Modifier.fillMaxWidth().height(1.dp).background(LineSoft))
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Interface density",
                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp),
                        color = Bone
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Comfortable leaves breathing room; Compact tightens padding and spacing.",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp, lineHeight = 16.sp),
                        color = Ash
                    )
                    Spacer(Modifier.height(4.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("comfortable" to "Comfortable", "compact" to "Compact").forEach { (value, label) ->
                            ChoiceChip(
                                label = label,
                                selected = state.density == value,
                                onClick = {
                                    tick()
                                    vm.setDensity(value)
                                }
                            )
                        }
                    }
                    Box(Modifier.fillMaxWidth().height(1.dp).background(LineSoft))
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "UI scale",
                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp),
                        color = Bone
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Preset magnification for text, icons and spacing.",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp, lineHeight = 16.sp),
                        color = Ash
                    )
                    Spacer(Modifier.height(4.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ProgressBackup.UI_SCALES.forEach { scale ->
                            ChoiceChip(
                                label = "$scale%",
                                selected = state.uiScale == scale,
                                onClick = {
                                    tick()
                                    vm.setUiScale(scale)
                                }
                            )
                        }
                    }
                }
            }

            // ---- Screen layouts ----
            Spacer(Modifier.height(16.dp))
            SectionLabel("Screen layouts")
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Auto follows your device width. Tablet forces the split or wide layout; Small forces single-pane lists with overlays.",
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 17.sp),
                color = Ash
            )
            Spacer(Modifier.height(8.dp))
            Box(Modifier.fillMaxWidth().panel(shape = RoundedCornerShape(10.dp))) {
                Column(Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
                    val screens = listOf(
                        Triple("foes", "Foes", state.layoutFoes),
                        Triple("atlas", "Atlas", state.layoutAtlas),
                        Triple("armory", "Armory", state.layoutArmory),
                        Triple("hunt", "Hunt", state.layoutHunt)
                    )
                    screens.forEachIndexed { index, (key, label, current) ->
                        if (index > 0) {
                            Box(Modifier.fillMaxWidth().height(1.dp).background(LineSoft))
                        }
                        Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.5.sp),
                                color = Bone
                            )
                            Spacer(Modifier.height(2.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("auto" to "Auto", "tablet" to "Tablet", "small" to "Small").forEach { (value, optionLabel) ->
                                    ChoiceChip(
                                        label = optionLabel,
                                        selected = current == value,
                                        onClick = {
                                            tick()
                                            vm.setScreenLayout(key, value)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // ---- Wallpaper ----
            Spacer(Modifier.height(16.dp))
            SectionLabel("Wallpaper")
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Choose the backdrop behind the compendium or pick a photo from your phone. " +
                    "Panels adapt to the active theme so text remains readable.",
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 17.sp),
                color = Ash
            )
            Spacer(Modifier.height(8.dp))
            val presetRows = listOf(
                listOf(WallpaperOptions.GRACE to "Grace", "erdtree" to "Erdtree"),
                listOf("crimson" to "Crimson", "glintstone" to "Glintstone")
            )
            presetRows.forEachIndexed { rowIndex, row ->
                if (rowIndex > 0) Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    row.forEach { (id, label) ->
                        WallpaperTile(
                            label = label,
                            selected = state.wallpaper == id,
                            onClick = {
                                tick()
                                vm.setWallpaper(id)
                                wallpaperStatus = null
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            CompendiumBackground(
                                wallpaper = id,
                                revision = state.customWallpaperRevision,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Box(Modifier.fillMaxWidth().panel(shape = RoundedCornerShape(10.dp))) {
                Column(Modifier.padding(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val thumbShape = RoundedCornerShape(7.dp)
                        Box(
                            modifier = Modifier
                                .size(width = 72.dp, height = 46.dp)
                                .clip(thumbShape)
                                .border(
                                    1.dp,
                                    if (state.wallpaper == WallpaperOptions.CUSTOM) Gold else LineSoft,
                                    thumbShape
                                )
                        ) {
                            if (customExists) {
                                CompendiumBackground(
                                    wallpaper = WallpaperOptions.CUSTOM,
                                    revision = state.customWallpaperRevision,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Box(
                                    modifier = Modifier.fillMaxSize().background(ScreenBrush),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        painterResource(R.drawable.ic_image),
                                        contentDescription = null,
                                        tint = GoldLine,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = if (customExists) "Custom image" else "Custom wallpaper",
                                style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.5.sp),
                                color = Bone,
                                maxLines = 1
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = if (customExists) {
                                    if (state.wallpaper == WallpaperOptions.CUSTOM) {
                                        "Active · saved on this device"
                                    } else {
                                        "Saved on this device"
                                    }
                                } else {
                                    "Pick a photo from your phone"
                                },
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                color = Ash,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (customExists) {
                            ChoiceChip(
                                label = if (state.wallpaper == WallpaperOptions.CUSTOM) "Active" else "Use",
                                selected = state.wallpaper == WallpaperOptions.CUSTOM,
                                onClick = {
                                    tick()
                                    vm.setWallpaper(WallpaperOptions.CUSTOM)
                                    wallpaperStatus = null
                                }
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                tick()
                                imageLauncher.launch("image/*")
                            },
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, GoldLine),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldHi),
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(
                                painterResource(R.drawable.ic_image),
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                if (customExists) "Change image" else "Choose image",
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (customExists) {
                            OutlinedButton(
                                onClick = {
                                    tick()
                                    vm.removeCustomWallpaper()
                                    wallpaperStatus = "Custom wallpaper deleted."
                                },
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, Crimson.copy(alpha = 0.55f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonInk),
                                contentPadding = PaddingValues(horizontal = 10.dp),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(
                                    painterResource(R.drawable.ic_trash),
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text("Delete", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                    if (state.wallpaper != WallpaperOptions.DEFAULT) {
                        Spacer(Modifier.height(6.dp))
                        OutlinedButton(
                            onClick = {
                                tick()
                                vm.setWallpaper(WallpaperOptions.DEFAULT)
                                wallpaperStatus = "Wallpaper removed · default restored."
                            },
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, GoldLine),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Bone),
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Icon(
                                painterResource(R.drawable.ic_x),
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Remove active wallpaper", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    wallpaperStatus?.let { status ->
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = status,
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                            color = BoneDim
                        )
                    }
                }
            }

            // ---- Motion & feedback ----
            Spacer(Modifier.height(16.dp))
            SectionLabel("Motion & feedback")
            Spacer(Modifier.height(8.dp))
            Box(Modifier.fillMaxWidth().panel(shape = RoundedCornerShape(10.dp))) {
                Column(Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
                    ToggleRow(
                        title = "Animations",
                        subtitle = "Transitions, map pins, progress rings and overlays",
                        checked = state.animations,
                        onCheckedChange = vm::setAnimations
                    )
                    Box(Modifier.fillMaxWidth().height(1.dp).background(LineSoft))
                    ToggleRow(
                        title = "Haptic feedback",
                        subtitle = "A subtle tap on pins, kill toggles, deaths and navigation",
                        checked = state.haptics,
                        onCheckedChange = vm::setHaptics
                    )
                    Box(Modifier.fillMaxWidth().height(1.dp).background(LineSoft))
                    ToggleRow(
                        title = "Death effects",
                        subtitle = "Show the crimson death flourish and buzzing when a death is added",
                        checked = state.deathAlerts,
                        onCheckedChange = vm::setDeathAlerts
                    )
                }
            }

            // ---- Display & performance ----
            Spacer(Modifier.height(16.dp))
            SectionLabel("Display & performance")
            Spacer(Modifier.height(8.dp))
            Box(Modifier.fillMaxWidth().panel(shape = RoundedCornerShape(10.dp))) {
                Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    Text(
                        text = "Frame rate",
                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp),
                        color = Bone
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Requests high-refresh display mode at the current resolution. Auto follows the system; 120 fps needs a 120 Hz display.",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp, lineHeight = 16.sp),
                        color = Ash
                    )
                    Spacer(Modifier.height(4.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        DisplayModeRules.MODES.forEach { mode ->
                            val label = when (mode) {
                                DisplayModeRules.AUTO -> "Auto"
                                DisplayModeRules.F60 -> "60 fps"
                                DisplayModeRules.F120 -> "120 fps"
                                else -> mode
                            }
                            ChoiceChip(
                                label = label,
                                selected = state.frameRate == mode,
                                onClick = {
                                    tick()
                                    vm.setFrameRate(mode)
                                }
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = when {
                            state.displayMaxHz == 0 ->
                                "Checking this display's refresh rates…"
                            state.displaySupports120 ->
                                "Display: ${state.displayHz} Hz active · up to ${state.displayMaxHz} Hz available · 120 fps supported"
                            else ->
                                "Display: ${state.displayHz} Hz active · ${state.displayMaxHz} Hz max · 120 fps unavailable on this screen"
                        },
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp, lineHeight = 16.sp),
                        color = if (state.frameRate == DisplayModeRules.F120 && state.displayMaxHz > 0 && !state.displaySupports120) {
                            CrimsonInk
                        } else {
                            BoneDim
                        }
                    )
                }
            }

            // ---- Ledger & pages ----
            Spacer(Modifier.height(16.dp))
            SectionLabel("Ledger & pages")
            Spacer(Modifier.height(8.dp))
            Box(Modifier.fillMaxWidth().panel(shape = RoundedCornerShape(10.dp))) {
                Column(Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
                    ToggleRow(
                        title = "Hide slain foes",
                        subtitle = "Keep the foe ledger focused on bosses still standing",
                        checked = state.hideSlain,
                        onCheckedChange = vm::setHideSlain
                    )
                    Box(Modifier.fillMaxWidth().height(1.dp).background(LineSoft))
                    ToggleRow(
                        title = "Keep screen awake",
                        subtitle = "Prevent the display from sleeping while the app is open",
                        checked = state.keepAwake,
                        onCheckedChange = vm::setKeepAwake
                    )
                    Box(Modifier.fillMaxWidth().height(1.dp).background(LineSoft))
                    Spacer(Modifier.height(10.dp))
                    SectionLabel("Rows per page", color = Ash)
                    Spacer(Modifier.height(2.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(0.dp)
                    ) {
                        HuntRules.PAGE_SIZE_OPTIONS.forEach { size ->
                            ChoiceChip(
                                label = size.toString(),
                                selected = state.foesPageSize == size && state.armPageSize == size,
                                onClick = {
                                    tick()
                                    vm.setDefaultPageSize(size)
                                }
                            )
                        }
                    }
                    Text(
                        text = "Applies to the foe ledger and the armory. You can change it per list from the pager.",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp, lineHeight = 16.sp),
                        color = Ash,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }
            }

            // ---- Progress & data ----
            Spacer(Modifier.height(16.dp))
            SectionLabel("Progress & data")
            Spacer(Modifier.height(8.dp))
            Box(Modifier.fillMaxWidth().panel(shape = RoundedCornerShape(10.dp))) {
                Column(Modifier.padding(14.dp)) {
                    SettingsStatRow("Foes slain", "${state.killed.size} of ${data.bosses.size}")
                    SettingsStatRow(
                        "Runes earned",
                        formatNumber(
                            state.killed.mapNotNull { data.bossById[it]?.runes }.sumOf { it.toLong() }
                        )
                    )
                    SettingsStatRow("Deaths recorded", formatNumber(state.deaths.values.sum()))
                    SettingsStatRow("Area maps", data.tabs.size.toString())
                    SettingsStatRow("Hunt sessions", remember(state.huntEvents) {
                        com.tarnished.compendium.domain.HuntHistory.summarize(state.huntEvents).sessions.size
                    }.toString())
                    Spacer(Modifier.height(10.dp))
                    Box(Modifier.fillMaxWidth().height(1.dp).background(LineSoft))
                    Spacer(Modifier.height(12.dp))
                    SectionLabel("Share progress", color = Ash)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Share a text summary or a locally rendered 1080×1350 progress card. Nothing is uploaded to an account or server.",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp, lineHeight = 16.sp),
                        color = Ash
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                tick()
                                runCatching { ProgressShare.shareText(context, data, state) }
                                    .onFailure { shareStatus = "No app available to share text." }
                            },
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, GoldLine),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldHi),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(
                                painterResource(R.drawable.ic_share),
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                "Text",
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                tick()
                                shareStatus = null
                                scope.launch {
                                    runCatching { ProgressShare.shareImage(context, data, state) }
                                        .onFailure { shareStatus = "Could not build the progress image." }
                                }
                            },
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, GoldLine),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldHi),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(
                                painterResource(R.drawable.ic_image_share),
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                "Image",
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1
                            )
                        }
                    }
                    shareStatus?.let { status ->
                        Spacer(Modifier.height(5.dp))
                        Text(
                            text = status,
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                            color = CrimsonInk
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Box(Modifier.fillMaxWidth().height(1.dp).background(LineSoft))
                    Spacer(Modifier.height(12.dp))
                    SectionLabel("Backup & restore", color = Ash)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Save progress and settings to a JSON file you choose. Custom wallpaper images stay " +
                            "on this device and are not included in the file.",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp, lineHeight = 16.sp),
                        color = Ash
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            tick()
                            val date = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE)
                            exportLauncher.launch("tarnished-compendium-backup-$date.json")
                        },
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, GoldLine),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldHi),
                        contentPadding = PaddingValues(horizontal = 14.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(
                            painterResource(R.drawable.ic_upload),
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(7.dp))
                        Text("Export progress to JSON file", style = MaterialTheme.typography.labelLarge)
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            tick()
                            importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                        },
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, GoldLine),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldHi),
                        contentPadding = PaddingValues(horizontal = 14.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(
                            painterResource(R.drawable.ic_download),
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(7.dp))
                        Text("Import progress from JSON file", style = MaterialTheme.typography.labelLarge)
                    }
                    backupStatus?.let { status ->
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = status,
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                            color = if (backupOk) BoneDim else CrimsonInk
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Box(Modifier.fillMaxWidth().height(1.dp).background(LineSoft))
                    Spacer(Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = { confirmClearHistory = true },
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, GoldLine),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldHi),
                        contentPadding = PaddingValues(horizontal = 14.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(
                            painterResource(R.drawable.ic_history),
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(7.dp))
                        Text("Clear hunt history", style = MaterialTheme.typography.labelLarge)
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { confirmReset = true },
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, Crimson.copy(alpha = 0.65f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonInk),
                        contentPadding = PaddingValues(horizontal = 14.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(
                            painterResource(R.drawable.ic_reset),
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(7.dp))
                        Text("Reset hunt progress", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            // ---- About ----
            Spacer(Modifier.height(16.dp))
            SectionLabel("About")
            Spacer(Modifier.height(8.dp))
            Box(Modifier.fillMaxWidth().panel(shape = RoundedCornerShape(10.dp))) {
                Column(Modifier.padding(14.dp)) {
                    Text(
                        text = "Tarnished Compendium",
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                        color = GoldHi
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "An offline field guide to the Lands Between. Boss dossiers, area maps, " +
                            "weapons, shields and armour are bundled with the app. Slain marks, deaths " +
                            "and settings never leave this device.",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 18.sp),
                        color = BoneDim
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                tick()
                                openUrl(context, GITHUB_URL)
                            },
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, GoldLine),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldHi),
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(
                                painterResource(R.drawable.ic_link),
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("GitHub", style = MaterialTheme.typography.labelMedium)
                        }
                        OutlinedButton(
                            onClick = {
                                tick()
                                openUrl(context, WEBSITE_URL)
                            },
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, GoldLine),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldHi),
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(
                                painterResource(R.drawable.ic_globe),
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Website", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }

    if (confirmClearHistory) {
        AlertDialog(
            onDismissRequest = { confirmClearHistory = false },
            containerColor = Umber,
            shape = RoundedCornerShape(12.dp),
            titleContentColor = Bone,
            textContentColor = BoneDim,
            title = { Text("Clear hunt history?", style = MaterialTheme.typography.titleLarge) },
            text = {
                Text(
                    "This clears recorded sessions, streaks, per-boss averages and clear times. " +
                        "Your slain marks and death tallies stay as they are.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmClearHistory = false
                    tick()
                    vm.clearHuntHistory()
                }) {
                    Text("Clear", color = CrimsonInk, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearHistory = false }) {
                    Text("Cancel", color = BoneDim)
                }
            }
        )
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
                    tick()
                    vm.resetProgress()
                }) {
                    Text("Reset", color = CrimsonInk, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmReset = false }) {
                    Text("Cancel", color = BoneDim)
                }
            }
        )
    }
}

@Composable
private fun TransitionPreview(
    preset: TransitionPreset,
    navStyle: NavStyle,
    custom: CustomTransition,
    modifier: Modifier = Modifier
) {
    val motion = LocalMotionEnabled.current
    val density = LocalDensity.current
    val plan = TransitionRules.plan(preset, navStyle, true, custom)
    var step by remember { mutableStateOf(0) }
    LaunchedEffect(
        preset, navStyle, custom.durationMs, custom.distanceDp, custom.fade
    ) {
        step += 1
    }
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier = modifier
            .height(96.dp)
            .clip(shape)
            .background(Panel, shape)
            .border(1.dp, LineSoft, shape),
        contentAlignment = Alignment.Center
    ) {
        AnimatedContent(
            targetState = step,
            transitionSpec = {
                if (!motion) {
                    EnterTransition.None togetherWith ExitTransition.None
                } else {
                    val duration = plan.durationMs
                    var enter: EnterTransition = if (plan.fade) {
                        fadeIn(tween(duration))
                    } else {
                        EnterTransition.None
                    }
                    var exit: ExitTransition = if (plan.fade) {
                        fadeOut(tween((duration * 2) / 3))
                    } else {
                        ExitTransition.None
                    }
                    if (plan.travelDp > 0) {
                        val travelPx = with(density) { plan.travelDp.dp.roundToPx() }
                        val exitPx = (travelPx * 0.55f).toInt()
                        if (plan.axis == "vertical") {
                            enter += slideInVertically(tween(duration)) { plan.direction * travelPx }
                            exit += slideOutVertically(tween((duration * 0.8).toInt())) {
                                -plan.direction * exitPx
                            }
                        } else {
                            enter += slideInHorizontally(tween(duration)) { plan.direction * travelPx }
                            exit += slideOutHorizontally(tween((duration * 0.8).toInt())) {
                                -plan.direction * exitPx
                            }
                        }
                    }
                    enter togetherWith exit
                }
            },
            label = "transitionPreview"
        ) { value ->
            Row(
                modifier = Modifier.fillMaxSize().padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (value % 2 == 0) GoldGradSoft else CrimsonSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (value % 2 == 0) "I" else "II",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = Cinzel,
                            fontSize = 16.sp
                        ),
                        color = if (value % 2 == 0) GoldHi else CrimsonInk,
                        maxLines = 1
                    )
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        text = if (value % 2 == 0) "Foes · The ledger" else "Atlas · Charted lands",
                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.sp),
                        color = Bone,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = buildString {
                            append("${plan.durationMs} ms · ")
                            if (plan.travelDp > 0) {
                                append("${plan.travelDp} dp ${plan.axis} slide")
                            } else {
                                append("no slide")
                            }
                            if (plan.fade) append(" · fade")
                        },
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.5.sp,
                            letterSpacing = 0.3.sp,
                            fontWeight = FontWeight.Normal
                        ),
                        color = Ash,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun StepSetting(
    title: String,
    value: String,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    decreaseEnabled: Boolean,
    increaseEnabled: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
            color = BoneDim,
            modifier = Modifier.weight(1f)
        )
        IconButton(
            onClick = onDecrease,
            enabled = decreaseEnabled,
            modifier = Modifier.size(48.dp)
        ) {
            Icon(
                painterResource(R.drawable.ic_minus),
                contentDescription = "Decrease $title",
                tint = if (decreaseEnabled) GoldHi else AshDim,
                modifier = Modifier.size(16.dp)
            )
        }
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.5.sp),
            color = Bone,
            maxLines = 1,
            modifier = Modifier.width(72.dp),
            textAlign = TextAlign.Center
        )
        IconButton(
            onClick = onIncrease,
            enabled = increaseEnabled,
            modifier = Modifier.size(48.dp)
        ) {
            Icon(
                painterResource(R.drawable.ic_plus),
                contentDescription = "Increase $title",
                tint = if (increaseEnabled) GoldHi else AshDim,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun WallpaperTile(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    preview: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(10.dp)
    val borderColor by animateColorAsState(
        targetValue = if (selected) Gold else LineSoft,
        animationSpec = tween(180),
        label = "wallpaperBorder"
    )
    Column(
        modifier = modifier
            .clip(shape)
            .background(if (selected) GoldSoft else Panel, shape)
            .border(1.dp, borderColor, shape)
            .semantics {
                this.selected = selected
                role = Role.RadioButton
                contentDescription = "$label wallpaper"
            }
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(6.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(74.dp)
                .clip(RoundedCornerShape(7.dp))
                .border(1.dp, LineSoft, RoundedCornerShape(7.dp))
        ) {
            preview()
            if (selected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(5.dp)
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(Gold, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painterResource(R.drawable.ic_check),
                        contentDescription = null,
                        tint = GoldInk,
                        modifier = Modifier.size(11.dp)
                    )
                }
            }
        }
        Spacer(Modifier.height(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = 11.5.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = if (selected) GoldHi else BoneDim,
            maxLines = 1,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun SettingsStatRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
            color = BoneDim,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.5.sp),
            color = Bone
        )
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp),
                color = Bone
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp, lineHeight = 16.sp),
                color = Ash
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedThumbColor = GoldInk,
                checkedTrackColor = Gold,
                checkedBorderColor = GoldHi,
                uncheckedThumbColor = Ash,
                uncheckedTrackColor = Panel,
                uncheckedBorderColor = GoldLine
            )
        )
    }
}

@Composable
private fun NavStyleCard(
    style: NavStyle,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(8.dp)
    val motion = LocalMotionEnabled.current
    val borderColor by animateColorAsState(
        targetValue = if (selected) Gold else LineSoft,
        animationSpec = tween(if (motion) 200 else 0),
        label = "navCardBorder"
    )
    val bgColor by animateColorAsState(
        targetValue = if (selected) GoldSoft else Panel,
        animationSpec = tween(if (motion) 200 else 0),
        label = "navCardBg"
    )
    Column(
        modifier = modifier
            .clip(shape)
            .background(bgColor, shape)
            .border(1.dp, borderColor, shape)
            .semantics {
                this.selected = selected
                role = Role.RadioButton
            }
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(Ink, RoundedCornerShape(5.dp))
                .border(1.dp, LineSoft, RoundedCornerShape(5.dp))
        ) {
            when (style) {
                NavStyle.Pill -> Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 6.dp)
                        .fillMaxWidth(0.72f)
                        .height(13.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(Gold.copy(alpha = if (selected) 0.9f else 0.55f), RoundedCornerShape(7.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    NavDots(color = Ink)
                }
                NavStyle.Dock -> Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(13.dp)
                        .background(Gold.copy(alpha = if (selected) 0.9f else 0.55f)),
                    contentAlignment = Alignment.Center
                ) {
                    NavDots(color = Ink)
                }
                NavStyle.Rail -> Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .fillMaxHeight()
                        .width(14.dp)
                        .background(Gold.copy(alpha = if (selected) 0.9f else 0.55f)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        repeat(3) {
                            Box(Modifier.size(3.dp).clip(CircleShape).background(Ink))
                        }
                    }
                }
                NavStyle.Crown -> {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(13.dp)
                            .background(Gold.copy(alpha = if (selected) 0.9f else 0.55f)),
                        contentAlignment = Alignment.Center
                    ) {
                        NavDots(color = Ink)
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 4.dp)
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(Gold)
                            .border(1.dp, GoldHi, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_brand),
                            contentDescription = null,
                            tint = Ink,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
                NavStyle.Arc -> {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 8.dp)
                            .fillMaxWidth(0.72f)
                            .height(1.5.dp)
                            .background(Gold.copy(alpha = if (selected) 0.9f else 0.55f))
                    )
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 5.dp)
                            .fillMaxWidth(0.72f),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        repeat(4) { index ->
                            val active = index == 0
                            Box(
                                modifier = Modifier
                                    .padding(bottom = if (active) 4.dp else 0.dp)
                                    .size(if (active) 7.dp else 4.dp)
                                    .clip(CircleShape)
                                    .background(Gold.copy(alpha = if (active) 1f else 0.55f))
                            )
                        }
                    }
                }
                NavStyle.CrownGlass -> {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 5.dp)
                            .fillMaxWidth(0.72f)
                            .height(13.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(Gold.copy(alpha = if (selected) 0.78f else 0.45f), RoundedCornerShape(7.dp))
                            .border(1.dp, GoldLine, RoundedCornerShape(7.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        NavDots(color = Ink)
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 2.dp)
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(Gold)
                            .border(1.dp, GoldHi, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_brand),
                            contentDescription = null,
                            tint = Ink,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(7.dp))
        Text(
            text = style.label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = 10.5.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = if (selected) GoldHi else BoneDim,
            maxLines = 1,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun NavDots(color: Color) {
    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        repeat(4) {
            Box(Modifier.size(4.dp).clip(CircleShape).background(color))
        }
    }
}

private fun importCustomWallpaper(context: Context, uri: Uri): Boolean = runCatching {
    val temp = File(context.cacheDir, "wallpaper_import.tmp")
    context.contentResolver.openInputStream(uri)?.use { input ->
        temp.outputStream().use { output -> input.copyTo(output) }
    } ?: error("Could not open the selected image.")
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(temp.absolutePath, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
        temp.delete()
        error("That file is not an image.")
    }
    temp.copyTo(customWallpaperFile(context), overwrite = true)
    temp.delete()
    true
}.getOrDefault(false)

private fun openUrl(context: Context, url: String) {
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }
}
