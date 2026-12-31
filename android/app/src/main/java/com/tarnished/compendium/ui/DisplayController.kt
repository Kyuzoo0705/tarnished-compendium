package com.tarnished.compendium.ui

import android.app.Activity
import android.os.Build
import com.tarnished.compendium.domain.DisplayModeInfo
import com.tarnished.compendium.domain.DisplayModeRules
import com.tarnished.compendium.domain.DisplaySummary

data class DisplayApplyResult(
    val summary: DisplaySummary,
    val supports120: Boolean
)

/** Applies the Auto / 60 / 120 preference to the activity display without changing resolution. */
@Suppress("DEPRECATION")
fun applyDisplayMode(activity: Activity, setting: String): DisplayApplyResult {
    val display = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        activity.display
    } else {
        activity.windowManager.defaultDisplay
    }
    val modes = display?.supportedModes?.map { mode ->
        DisplayModeInfo(
            id = mode.modeId,
            width = mode.physicalWidth,
            height = mode.physicalHeight,
            refreshRate = mode.refreshRate
        )
    }.orEmpty()
    val currentMode = display?.mode
    val currentModeId = currentMode?.modeId ?: 0
    val selected = DisplayModeRules.selectModeId(
        modes = modes,
        currentWidth = currentMode?.physicalWidth ?: 0,
        currentHeight = currentMode?.physicalHeight ?: 0,
        setting = setting
    )
    val attrs = activity.window.attributes
    val preferred = selected ?: 0
    if (attrs.preferredDisplayModeId != preferred) {
        attrs.preferredDisplayModeId = preferred
        activity.window.attributes = attrs
    }
    val activeRate = modes.firstOrNull { it.id == (selected ?: currentModeId) }?.refreshRate
        ?: currentMode?.refreshRate
        ?: 0f
    val maxRate = modes.maxOfOrNull { it.refreshRate } ?: 0f
    val summary = DisplaySummary(
        currentHz = activeRate.toInt(),
        maxHz = maxRate.toInt()
    )
    return DisplayApplyResult(
        summary = summary,
        supports120 = DisplayModeRules.supports(modes, 120)
    )
}
