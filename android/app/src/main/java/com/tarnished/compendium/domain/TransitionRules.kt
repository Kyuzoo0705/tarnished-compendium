package com.tarnished.compendium.domain

import com.tarnished.compendium.NavStyle

enum class TransitionPreset(val label: String) {
    Match("Match nav"),
    Slide("Slide"),
    Fade("Fade"),
    Lift("Lift"),
    Custom("Custom")
}

data class CustomTransition(
    val durationMs: Int = 260,
    val distanceDp: Int = 28,
    val fade: Boolean = true
)

/** Resolved tab transition: axis is "horizontal" or "vertical"; direction is +1 forward, -1 back. */
data class TabTransitionPlan(
    val durationMs: Int,
    val travelDp: Int,
    val axis: String,
    val direction: Int,
    val fade: Boolean
)

object TransitionRules {
    const val MIN_DURATION = 120
    const val MAX_DURATION = 800
    const val MIN_DISTANCE = 0
    const val MAX_DISTANCE = 120
    const val DEFAULT_DURATION = 260
    const val DEFAULT_DISTANCE = 28

    val PRESET_KEYS: List<String> = TransitionPreset.entries.map { it.name }

    fun sanitizeDuration(value: Int): Int = value.coerceIn(MIN_DURATION, MAX_DURATION)
    fun sanitizeDistance(value: Int): Int = value.coerceIn(MIN_DISTANCE, MAX_DISTANCE)

    fun plan(
        preset: TransitionPreset,
        navStyle: NavStyle,
        forward: Boolean,
        custom: CustomTransition
    ): TabTransitionPlan {
        val direction = if (forward) 1 else -1
        return when (preset) {
            TransitionPreset.Match -> {
                val vertical = navStyle == NavStyle.Rail
                TabTransitionPlan(
                    durationMs = 280,
                    travelDp = 30,
                    axis = if (vertical) "vertical" else "horizontal",
                    direction = direction,
                    fade = true
                )
            }
            TransitionPreset.Slide -> TabTransitionPlan(
                durationMs = 240,
                travelDp = 56,
                axis = "horizontal",
                direction = direction,
                fade = false
            )
            TransitionPreset.Fade -> TabTransitionPlan(
                durationMs = 200,
                travelDp = 0,
                axis = "horizontal",
                direction = direction,
                fade = true
            )
            TransitionPreset.Lift -> TabTransitionPlan(
                durationMs = 260,
                travelDp = 24,
                axis = "vertical",
                direction = direction,
                fade = true
            )
            TransitionPreset.Custom -> TabTransitionPlan(
                durationMs = sanitizeDuration(custom.durationMs),
                travelDp = sanitizeDistance(custom.distanceDp),
                axis = "horizontal",
                direction = direction,
                fade = custom.fade
            )
        }
    }

    fun parsePreset(raw: String?): TransitionPreset? =
        TransitionPreset.entries.firstOrNull { it.label.equals(raw, ignoreCase = true) || it.name.equals(raw, ignoreCase = true) }
}
