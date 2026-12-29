package com.kyuzoo.tarnishedcompendium

import com.kyuzoo.tarnishedcompendium.domain.HuntRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HuntRulesTest {
    private val total = 358

    @Test
    fun thresholdsMatchWebLadder() {
        assertEquals(0, HuntRules.titleThreshold(0, total))
        assertEquals(36, HuntRules.titleThreshold(10, total))
        assertEquals(90, HuntRules.titleThreshold(25, total))
        assertEquals(179, HuntRules.titleThreshold(50, total))
        assertEquals(269, HuntRules.titleThreshold(75, total))
        assertEquals(358, HuntRules.titleThreshold(100, total))
        assertEquals(0, HuntRules.titleThreshold(10, 0))
    }

    @Test
    fun titleIndexAtBoundaries() {
        val expectations = mapOf(
            -5 to 0,
            0 to 0,
            35 to 0,
            36 to 1,
            89 to 1,
            90 to 2,
            178 to 2,
            179 to 3,
            268 to 3,
            269 to 4,
            357 to 4,
            358 to 5,
            400 to 5
        )
        expectations.forEach { (killed, expected) ->
            assertEquals("killed=$killed", expected, HuntRules.titleIndex(killed, total))
        }
    }

    @Test
    fun progressShowsCurrentAndNextMilestone() {
        val start = HuntRules.titleProgress(35, total)
        assertEquals("Tarnished", start.current.name)
        assertEquals("A Tarnished Rising", start.next?.name)
        assertEquals(36, start.nextNeed)
        assertEquals(35f / 36f, start.fraction, 0.0001f)
        assertFalse(start.allEarned)

        val reached = HuntRules.titleProgress(36, total)
        assertEquals("A Tarnished Rising", reached.current.name)
        assertEquals("Blood on the Grace", reached.next?.name)
        assertEquals(90, reached.nextNeed)
        assertEquals(0f, reached.fraction, 0.0001f)

        val half = HuntRules.titleProgress(224, total)
        assertEquals("The Lands Between Tremble", half.current.name)
        assertEquals(90, half.nextNeed - 179)
        assertEquals(45f / 90f, half.fraction, 0.0001f)

        val end = HuntRules.titleProgress(358, total)
        assertEquals("Elden Lord", end.current.name)
        assertNull(end.next)
        assertTrue(end.allEarned)
        assertEquals(1f, end.fraction, 0.0001f)
    }

    @Test
    fun progressHandlesEmptyCompendium() {
        val empty = HuntRules.titleProgress(0, 0)
        assertEquals("Tarnished", empty.current.name)
        assertFalse(empty.allEarned)
        assertEquals(0, HuntRules.titleIndex(10, 0))
    }

    @Test
    fun titleAnnouncementIsHighWaterMark() {
        val firstRun = HuntRules.announceTitle(null, 0, total)
        assertNull(firstRun.unlockedIndex)
        assertEquals(0, firstRun.storedIndex)

        val silent = HuntRules.announceTitle(0, 0, total)
        assertNull(silent.unlockedIndex)
        assertEquals(0, silent.storedIndex)

        val unlocked = HuntRules.announceTitle(0, 36, total)
        assertEquals(1, unlocked.unlockedIndex)
        assertEquals(1, unlocked.storedIndex)

        val repeated = HuntRules.announceTitle(1, 50, total)
        assertNull(repeated.unlockedIndex)
        assertEquals(1, repeated.storedIndex)

        val regressed = HuntRules.announceTitle(1, 0, total)
        assertNull(regressed.unlockedIndex)
        assertEquals(1, regressed.storedIndex)

        val jump = HuntRules.announceTitle(1, 90, total)
        assertEquals(2, jump.unlockedIndex)
    }

    @Test
    fun runesCountOnlySlainBossesWithKnownBounty() {
        val runes = mapOf(
            "r001" to 3200,
            "r002" to null,
            "r003" to 60000,
            "r004" to 0
        )
        val summary = HuntRules.runeSummary(setOf("r001", "r003"), runes)
        assertEquals(63200L, summary.total)
        assertEquals(2, summary.knownCount)
        assertEquals(0, summary.unknownCount)

        val withUnknown = HuntRules.runeSummary(setOf("r001", "r002", "r004", "missing"), runes)
        assertEquals(3200L, withUnknown.total)
        assertEquals(1, withUnknown.knownCount)
        // null bounty counts as unknown; zero is treated as unknown bounty too
        assertEquals(2, withUnknown.unknownCount)

        val removed = HuntRules.runeSummary(setOf("r003"), runes)
        assertEquals(60000L, removed.total)
        assertEquals(1, removed.knownCount)
    }

    @Test
    fun pageSizeOptionsMatchWeb() {
        assertEquals(listOf(12, 24, 48, 96), HuntRules.PAGE_SIZE_OPTIONS)
        assertEquals(24, HuntRules.DEFAULT_PAGE_SIZE)
    }

    @Test
    fun paginationSlicesAndClamps() {
        val items = (1..358).toList()
        val first = HuntRules.paginate(items, 1, 24)
        assertEquals(24, first.items.size)
        assertEquals(15, first.totalPages)
        assertEquals(1, first.fromItem)
        assertEquals(24, first.toItem)
        assertEquals(1, first.items.first())
        assertEquals(24, first.items.last())

        val last = HuntRules.paginate(items, 15, 24)
        assertEquals(22, last.items.size)
        assertEquals(337, last.fromItem)
        assertEquals(358, last.toItem)
        assertEquals(358, last.items.last())

        val clampedHigh = HuntRules.paginate(items, 999, 24)
        assertEquals(15, clampedHigh.page)
        val clampedLow = HuntRules.paginate(items, 0, 24)
        assertEquals(1, clampedLow.page)

        val large = HuntRules.paginate(items, 4, 96)
        assertEquals(4, large.totalPages)
        assertEquals(70, large.items.size)
        assertEquals(289, large.fromItem)
        assertEquals(358, large.toItem)

        val empty = HuntRules.paginate(emptyList<Int>(), 3, 24)
        assertEquals(0, empty.totalPages)
        assertEquals(1, empty.page)
        assertTrue(empty.items.isEmpty())
        assertEquals(0, empty.fromItem)
        assertEquals(0, empty.toItem)
    }

    @Test
    fun pagerNumbersUseEllipses() {
        assertTrue(HuntRules.pagerNumbers(1, 0).isEmpty())
        assertEquals(listOf(1, 2, 3, 4, 5, 6, 7), HuntRules.pagerNumbers(3, 7))
        assertEquals(listOf(1, 2, 3, 4, 5, null, 15), HuntRules.pagerNumbers(1, 15))
        assertEquals(listOf(1, 2, 3, 4, 5, null, 15), HuntRules.pagerNumbers(4, 15))
        assertEquals(listOf(1, null, 4, 5, 6, null, 15), HuntRules.pagerNumbers(5, 15))
        assertEquals(listOf(1, null, 7, 8, 9, null, 15), HuntRules.pagerNumbers(8, 15))
        assertEquals(listOf(1, null, 11, 12, 13, 14, 15), HuntRules.pagerNumbers(12, 15))
        assertEquals(listOf(1, null, 11, 12, 13, 14, 15), HuntRules.pagerNumbers(99, 15))
    }
}
