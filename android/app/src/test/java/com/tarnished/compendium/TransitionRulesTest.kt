package com.tarnished.compendium

import com.tarnished.compendium.domain.CustomTransition
import com.tarnished.compendium.domain.TransitionPreset
import com.tarnished.compendium.domain.TransitionRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TransitionRulesTest {
    private val custom = CustomTransition()

    @Test
    fun presetsResolveExpectedPlans() {
        val matchPill = TransitionRules.plan(TransitionPreset.Match, NavStyle.Pill, true, custom)
        assertEquals(280, matchPill.durationMs)
        assertEquals(30, matchPill.travelDp)
        assertEquals("horizontal", matchPill.axis)
        assertEquals(1, matchPill.direction)
        assertTrue(matchPill.fade)

        val matchRail = TransitionRules.plan(TransitionPreset.Match, NavStyle.Rail, false, custom)
        assertEquals("vertical", matchRail.axis)
        assertEquals(-1, matchRail.direction)

        val slide = TransitionRules.plan(TransitionPreset.Slide, NavStyle.CrownGlass, true, custom)
        assertEquals(240, slide.durationMs)
        assertEquals(56, slide.travelDp)
        assertEquals("horizontal", slide.axis)
        assertFalse(slide.fade)

        val fade = TransitionRules.plan(TransitionPreset.Fade, NavStyle.Dock, true, custom)
        assertEquals(200, fade.durationMs)
        assertEquals(0, fade.travelDp)
        assertTrue(fade.fade)

        val lift = TransitionRules.plan(TransitionPreset.Lift, NavStyle.Arc, true, custom)
        assertEquals(260, lift.durationMs)
        assertEquals(24, lift.travelDp)
        assertEquals("vertical", lift.axis)
        assertTrue(lift.fade)
    }

    @Test
    fun customClampsDurationAndDistance() {
        val fast = TransitionRules.plan(
            TransitionPreset.Custom,
            NavStyle.Pill,
            true,
            CustomTransition(durationMs = 20, distanceDp = -20, fade = false)
        )
        assertEquals(TransitionRules.MIN_DURATION, fast.durationMs)
        assertEquals(TransitionRules.MIN_DISTANCE, fast.travelDp)
        assertFalse(fast.fade)
        assertEquals("horizontal", fast.axis)

        val slow = TransitionRules.plan(
            TransitionPreset.Custom,
            NavStyle.Pill,
            true,
            CustomTransition(durationMs = 5000, distanceDp = 500, fade = true)
        )
        assertEquals(TransitionRules.MAX_DURATION, slow.durationMs)
        assertEquals(TransitionRules.MAX_DISTANCE, slow.travelDp)
        assertTrue(slow.fade)
    }

    @Test
    fun parsePresetAcceptsNamesLabelsAndRejectsUnknown() {
        assertEquals(TransitionPreset.Match, TransitionRules.parsePreset("Match"))
        assertEquals(TransitionPreset.Custom, TransitionRules.parsePreset("custom"))
        assertEquals(TransitionPreset.Lift, TransitionRules.parsePreset("lift"))
        assertEquals(TransitionPreset.Fade, TransitionRules.parsePreset("Fade"))
        assertNull(TransitionRules.parsePreset("warp"))
        assertNull(TransitionRules.parsePreset(null))
        assertEquals(TransitionPreset.entries.size, TransitionRules.PRESET_KEYS.size)
    }
}
