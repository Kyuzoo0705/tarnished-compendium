package com.tarnished.compendium.domain

data class DisplayModeInfo(
    val id: Int,
    val width: Int,
    val height: Int,
    val refreshRate: Float
)

data class DisplaySummary(
    val currentHz: Int,
    val maxHz: Int
)

object DisplayModeRules {
    const val AUTO = "auto"
    const val F60 = "60"
    const val F120 = "120"
    val MODES: List<String> = listOf(AUTO, F60, F120)

    /**
     * Chooses a display mode at the current resolution for the requested cap.
     * Null means "no preference" (system default), used by Auto.
     */
    fun selectModeId(
        modes: List<DisplayModeInfo>,
        currentWidth: Int,
        currentHeight: Int,
        setting: String
    ): Int? {
        if (setting == AUTO) return null
        val target = setting.toIntOrNull() ?: return null
        if (modes.isEmpty()) return null
        val sameResolution = if (currentWidth > 0 && currentHeight > 0) {
            modes.filter { it.width == currentWidth && it.height == currentHeight }
        } else {
            val maxArea = modes.maxOf { it.width.toLong() * it.height.toLong() }
            modes.filter { it.width.toLong() * it.height.toLong() == maxArea }
        }
        val candidates = sameResolution.ifEmpty { modes }
        val withinCap = candidates.filter { it.refreshRate <= target + 0.5f }
        return if (withinCap.isNotEmpty()) {
            withinCap.maxByOrNull { it.refreshRate }?.id
        } else {
            candidates.minByOrNull { it.refreshRate }?.id
        }
    }

    fun summary(modes: List<DisplayModeInfo>, currentModeId: Int): DisplaySummary {
        if (modes.isEmpty()) return DisplaySummary(0, 0)
        val current = modes.firstOrNull { it.id == currentModeId } ?: modes.maxByOrNull { it.refreshRate }
        return DisplaySummary(
            currentHz = (current?.refreshRate ?: 0f).toInt(),
            maxHz = (modes.maxOfOrNull { it.refreshRate } ?: 0f).toInt()
        )
    }

    fun supports(modes: List<DisplayModeInfo>, targetHz: Int): Boolean =
        modes.any { it.refreshRate >= targetHz - 0.5f }
}
