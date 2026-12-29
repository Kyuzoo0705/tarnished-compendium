package com.kyuzoo.tarnishedcompendium.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyuzoo.tarnishedcompendium.CompendiumViewModel
import com.kyuzoo.tarnishedcompendium.NavStyle
import com.kyuzoo.tarnishedcompendium.R
import com.kyuzoo.tarnishedcompendium.UiState
import com.kyuzoo.tarnishedcompendium.data.CompendiumData
import com.kyuzoo.tarnishedcompendium.data.ProgressBackup
import com.kyuzoo.tarnishedcompendium.domain.HuntRules
import com.kyuzoo.tarnishedcompendium.domain.formatNumber

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsOverlay(
    data: CompendiumData,
    state: UiState,
    vm: CompendiumViewModel
) {
    var confirmReset by remember { mutableStateOf(false) }
    var showImport by remember { mutableStateOf(false) }
    var importText by remember { mutableStateOf("") }
    var importError by remember { mutableStateOf<String?>(null) }
    var backupStatus by remember { mutableStateOf<String?>(null) }
    val hapticsOn = LocalHapticsEnabled.current
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val clipboard = remember(context) {
        context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    }
    val tick: () -> Unit = {
        if (hapticsOn) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ScreenBrush)
            .pointerInput(Unit) { detectTapGestures { } }
    ) {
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
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = vm::closeSettings,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Panel, CircleShape)
                        .border(1.dp, LineSoft, CircleShape)
                ) {
                    Icon(
                        painterResource(R.drawable.ic_chev_left),
                        contentDescription = "Close settings",
                        tint = Bone
                    )
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.headlineSmall,
                    color = Bone,
                    modifier = Modifier.weight(1f)
                )
                TagBadge(
                    text = "On this device",
                    contentColor = GoldHi,
                    background = GoldSoft,
                    borderColor = GoldLine,
                    modifier = Modifier.padding(end = 6.dp)
                )
            }

            Box(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp)
                        .padding(top = 6.dp, bottom = 28.dp)
                ) {
                    SectionLabel("Navigation")
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NavStyle.entries.forEach { style ->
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
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = state.navStyle.blurb,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                        color = Ash
                    )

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
                                subtitle = "A subtle tap on pins, kill toggles and navigation",
                                checked = state.haptics,
                                onCheckedChange = vm::setHaptics
                            )
                        }
                    }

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
                                        onClick = { vm.setDefaultPageSize(size) }
                                    )
                                }
                            }
                            Text(
                                text = "Applies to the foe ledger and the armory.",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                                color = Ash,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                        }
                    }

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
                            Spacer(Modifier.height(10.dp))
                            Box(Modifier.fillMaxWidth().height(1.dp).background(LineSoft))
                            Spacer(Modifier.height(12.dp))
                            SectionLabel("Backup & restore", color = Ash)
                            Spacer(Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = {
                                    tick()
                                    val copied = runCatching {
                                        clipboard.setPrimaryClip(
                                            ClipData.newPlainText(
                                                "Tarnished Compendium backup",
                                                vm.exportBackup()
                                            )
                                        )
                                    }.isSuccess
                                    backupStatus = if (copied) {
                                        "Backup JSON copied to clipboard."
                                    } else {
                                        "Could not copy the backup to the clipboard."
                                    }
                                },
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, GoldLine),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldHi),
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) {
                                Icon(
                                    painterResource(R.drawable.ic_upload),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(7.dp))
                                Text("Export progress to clipboard", style = MaterialTheme.typography.labelLarge)
                            }
                            Spacer(Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = {
                                    tick()
                                    importError = null
                                    showImport = true
                                },
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, GoldLine),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldHi),
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) {
                                Icon(
                                    painterResource(R.drawable.ic_download),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(7.dp))
                                Text("Import progress from backup", style = MaterialTheme.typography.labelLarge)
                            }
                            backupStatus?.let { status ->
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = status,
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                                    color = BoneDim
                                )
                            }
                            Spacer(Modifier.height(12.dp))
                            Box(Modifier.fillMaxWidth().height(1.dp).background(LineSoft))
                            Spacer(Modifier.height(12.dp))
                            OutlinedButton(
                                onClick = { confirmReset = true },
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, Crimson.copy(alpha = 0.65f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonInk),
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp),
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
                        }
                    }
                }
            }
        }
    }

    if (showImport) {
        AlertDialog(
            onDismissRequest = {
                showImport = false
                importError = null
            },
            containerColor = Umber,
            shape = RoundedCornerShape(12.dp),
            titleContentColor = Bone,
            textContentColor = BoneDim,
            title = { Text("Import backup", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column {
                    Text(
                        "Paste a backup JSON exported from this app. Importing replaces your current slain marks, deaths and saved settings.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = importText,
                        onValueChange = {
                            importText = it
                            importError = null
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 140.dp),
                        textStyle = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                        placeholder = {
                            Text(
                                "Paste backup JSON here…",
                                style = MaterialTheme.typography.bodySmall,
                                color = AshDim
                            )
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Bone,
                            unfocusedTextColor = Bone,
                            cursorColor = GoldHi,
                            focusedBorderColor = Gold,
                            unfocusedBorderColor = LineSoft,
                            focusedContainerColor = Panel,
                            unfocusedContainerColor = Panel,
                            focusedPlaceholderColor = AshDim,
                            unfocusedPlaceholderColor = AshDim
                        )
                    )
                    importError?.let { error ->
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = error,
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                            color = CrimsonInk
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    TextButton(
                        onClick = {
                            val pasted = runCatching {
                                clipboard.primaryClip
                                    ?.getItemAt(0)
                                    ?.coerceToText(context)
                                    ?.toString()
                            }.getOrNull()
                            if (pasted.isNullOrBlank()) {
                                importError = "Clipboard is empty."
                            } else {
                                importText = pasted
                                importError = null
                            }
                        }
                    ) {
                        Text("Paste from clipboard", color = GoldHi)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val parsed = ProgressBackup.decode(importText, data.bossById.keys)
                    parsed.onSuccess { backup ->
                        tick()
                        vm.importBackup(backup)
                        backupStatus = "Backup imported · ${backup.killed.size} slain · " +
                            "${backup.deaths.values.sum()} deaths"
                        showImport = false
                        importText = ""
                        importError = null
                    }.onFailure { error ->
                        importError = error.message ?: "Could not read that backup."
                    }
                }) {
                    Text("Import", color = GoldHi, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showImport = false
                    importError = null
                }) {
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
