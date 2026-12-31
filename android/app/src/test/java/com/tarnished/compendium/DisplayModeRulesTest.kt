package com.tarnished.compendium

import com.tarnished.compendium.domain.DisplayModeInfo
import com.tarnished.compendium.domain.DisplayModeRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DisplayModeRulesTest {
    private val modes = listOf(
        DisplayModeInfo(1, 1080, 2400, 60f),
        DisplayModeInfo(2, 1080, 2400, 90f),
        DisplayModeInfo(3, 1080, 2400, 120f),
        DisplayModeInfo(4, 1440, 3200, 60f),
        DisplayModeInfo(5, 720, 1600, 120f)
    )

    @Test
    fun autoLeavesSystemDefaultModeAlone() {
        assertNull(DisplayModeRules.selectModeId(modes, 1080, 2400, DisplayModeRules.AUTO))
    }

    @Test
    fun capPicksHighestRefreshAtCurrentResolution() {
        assertEquals(3, DisplayModeRules.selectModeId(modes, 1080, 2400, DisplayModeRules.F120))
        assertEquals(1, DisplayModeRules.selectModeId(modes, 1080, 2400, DisplayModeRules.F60))
        assertEquals(5, DisplayModeRules.selectModeId(modes, 720, 1600, DisplayModeRules.F120))
    }

    @Test
    fun capUsesLowestModeWhenNoModeFitsCap() {
        val onlyHigh = listOf(
            DisplayModeInfo(10, 1080, 2400, 90f),
            DisplayModeInfo(11, 1080, 2400, 120f)
        )
        assertEquals(10, DisplayModeRules.selectModeId(onlyHigh, 1080, 2400, DisplayModeRules.F60))
    }

    @Test
    fun capPicksCloseToCapNotAlwaysMax() {
        val highOnly = listOf(
            DisplayModeInfo(20, 1080, 2400, 60f),
            DisplayModeInfo(21, 1080, 2400, 120f)
        )
        assertEquals(20, DisplayModeRules.selectModeId(highOnly, 1080, 2400, DisplayModeRules.F60))
        assertEquals(21, DisplayModeRules.selectModeId(highOnly, 1080, 2400, DisplayModeRules.F120))
    }

    @Test
    fun summaryReportsActiveAndMaxRefresh() {
        val summary = DisplayModeRules.summary(modes, 1)
        assertEquals(60, summary.currentHz)
        assertEquals(120, summary.maxHz)
        assertEquals(120, DisplayModeRules.summary(modes, 3).currentHz)
        assertEquals(0, DisplayModeRules.summary(emptyList(), 0).maxHz)
    }

    @Test
    fun supportsChecksDisplayCapability() {
        assertTrue(DisplayModeRules.supports(modes, 120))
        assertFalse(DisplayModeRules.supports(modes.filter { it.refreshRate < 120f }, 120))
        assertTrue(DisplayModeRules.supports(modes, 60))
    }
}
