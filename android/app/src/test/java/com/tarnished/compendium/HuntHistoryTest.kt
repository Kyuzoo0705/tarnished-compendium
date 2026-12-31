package com.tarnished.compendium

import com.tarnished.compendium.domain.HuntEvent
import com.tarnished.compendium.domain.HuntHistory
import com.tarnished.compendium.domain.HuntRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HuntHistoryTest {
    private val minute = 60_000L
    private val base = 1_700_000_000_000L

    private fun kill(at: Long, boss: String) =
        HuntEvent(at = at, kind = HuntHistory.KIND_KILL, bossId = boss)

    private fun unkill(at: Long, boss: String) =
        HuntEvent(at = at, kind = HuntHistory.KIND_UNKILL, bossId = boss)

    private fun death(at: Long, boss: String?, delta: Int = 1) =
        HuntEvent(at = at, kind = HuntHistory.KIND_DEATH, bossId = boss, delta = delta)

    @Test
    fun emptyHistoryHasNoSessionsOrStats() {
        val summary = HuntHistory.summarize(emptyList())
        assertTrue(summary.sessions.isEmpty())
        assertTrue(summary.bossStats.isEmpty())
        assertEquals(0, summary.bestStreak)
        assertEquals(0, summary.totalKills)
        assertEquals(0, summary.totalDeaths)
    }

    @Test
    fun idleGapStartsNewSessionAtFortyFiveMinutes() {
        val events = listOf(
            kill(base, "b1"),
            kill(base + 45 * minute, "b2"),
            kill(base + 45 * minute + HuntHistory.SESSION_GAP_MS + 1, "b1")
        )
        val summary = HuntHistory.summarize(events)
        assertEquals(2, summary.sessions.size)
        assertEquals(2, summary.sessions[0].kills)
        assertEquals(1, summary.sessions[1].kills)
        assertEquals(3, summary.totalKills)
        assertEquals(listOf("b1"), summary.sessions[1].bossIds)
        assertEquals(base, summary.sessions[0].startedAt)
        assertEquals(base + 45 * minute, summary.sessions[0].endedAt)
    }

    @Test
    fun clearTimeRunsFromFirstDeathToKillOrDashWhenAbsent() {
        val events = listOf(
            death(base, "b1"),
            death(base + 10_000L, "b1"),
            kill(base + 100_000L, "b1"),
            kill(base + 200_000L, "b2")
        )
        val summary = HuntHistory.summarize(events)
        val b1 = summary.bossStats.first { it.bossId == "b1" }
        val b2 = summary.bossStats.first { it.bossId == "b2" }
        assertEquals(1, b1.kills)
        assertEquals(2, b1.deaths)
        assertEquals(100L, b1.clearSeconds)
        assertEquals(2f, b1.averageDeaths, 0.001f)
        assertNull(b2.clearSeconds)
        assertEquals("1m 40s", HuntHistory.formatClearTime(b1.clearSeconds))
        assertEquals("—", HuntHistory.formatClearTime(b2.clearSeconds))
        assertEquals("45s", HuntHistory.formatClearTime(45))
        assertEquals("1h 1m", HuntHistory.formatClearTime(3660))
    }

    @Test
    fun streakResetsOnDeathAndTracksBestPerSessionAndOverall() {
        val events = listOf(
            kill(base, "b1"),
            kill(base + minute, "b2"),
            death(base + 2 * minute, "b3"),
            kill(base + 3 * minute, "b3"),
            death(base + 4 * minute, "b1"),
            kill(base + 5 * minute, "b1"),
            kill(base + 6 * minute, "b2"),
            kill(base + 7 * minute, "b3")
        )
        val summary = HuntHistory.summarize(events)
        assertEquals(3, summary.sessions.single().bestStreak)
        assertEquals(3, summary.bestStreak)
        assertEquals(2, summary.totalDeaths)
    }

    @Test
    fun otherDeathsCountInTotalsButNotBossStats() {
        val events = listOf(
            death(base, HuntRules.OTHER_DEATH_ID),
            death(base + 1_000L, "b1"),
            kill(base + 61_000L, "b1")
        )
        val summary = HuntHistory.summarize(events)
        assertEquals(2, summary.totalDeaths)
        assertEquals(1, summary.bossStats.size)
        assertEquals(1, summary.bossStats.single().deaths)
        assertEquals(1f, summary.bossStats.single().averageDeaths, 0.001f)
        assertEquals(60L, summary.bossStats.single().clearSeconds)
    }

    @Test
    fun unkillReducesKillsAndBossTally() {
        val events = listOf(
            kill(base, "b1"),
            kill(base + minute, "b2"),
            unkill(base + 2 * minute, "b2")
        )
        val summary = HuntHistory.summarize(events)
        assertEquals(1, summary.totalKills)
        val b2 = summary.bossStats.first { it.bossId == "b2" }
        assertEquals(0, b2.kills)
        assertTrue(summary.sessions.single().bossIds == listOf("b1"))
    }

    @Test
    fun appendKeepsLatestEventsUpToLimit() {
        val many = (0 until HuntHistory.MAX_EVENTS).map { kill(base + it, "b1") }
        val appended = HuntHistory.append(many, kill(base + 10_000L, "b2"))
        assertEquals(HuntHistory.MAX_EVENTS, appended.size)
        assertEquals("b2", appended.last().bossId)
        assertEquals(1, appended.first().at - base)
    }
}
