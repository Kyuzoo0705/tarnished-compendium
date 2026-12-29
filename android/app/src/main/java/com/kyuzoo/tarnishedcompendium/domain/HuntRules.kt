package com.kyuzoo.tarnishedcompendium.domain

data class Milestone(val percent: Int, val name: String)

data class TitleProgress(
    val index: Int,
    val current: Milestone,
    val next: Milestone?,
    val currentNeed: Int,
    val nextNeed: Int,
    val killed: Int,
    val total: Int,
    val fraction: Float,
    val allEarned: Boolean
)

data class RuneSummary(
    val total: Long,
    val knownCount: Int,
    val unknownCount: Int
)

data class TitleAnnouncement(
    val storedIndex: Int,
    val unlockedIndex: Int?
)

data class Page<T>(
    val items: List<T>,
    val page: Int,
    val totalPages: Int,
    val totalItems: Int,
    val pageSize: Int,
    val fromItem: Int,
    val toItem: Int
)

/** Pure rules shared by the Android UI and JVM unit tests. */
object HuntRules {
    /** Death tally key shared with the web tracker for non-boss causes. */
    const val OTHER_DEATH_ID = "other"

    val TITLES: List<Milestone> = listOf(
        Milestone(0, "Tarnished"),
        Milestone(10, "A Tarnished Rising"),
        Milestone(25, "Blood on the Grace"),
        Milestone(50, "The Lands Between Tremble"),
        Milestone(75, "The Elden Throne Awaits"),
        Milestone(100, "Elden Lord")
    )

    val PAGE_SIZE_OPTIONS: List<Int> = listOf(12, 24, 48, 96)
    const val DEFAULT_PAGE_SIZE = 24

    fun titleThreshold(percent: Int, total: Int): Int {
        if (percent <= 0 || total <= 0) return 0
        return (total * percent + 99) / 100
    }

    fun titleIndex(killed: Int, total: Int): Int {
        if (total <= 0) return 0
        var idx = 0
        TITLES.forEachIndexed { i, milestone ->
            if (killed >= titleThreshold(milestone.percent, total)) idx = i
        }
        return idx
    }

    fun titleProgress(killed: Int, total: Int): TitleProgress {
        val safeKilled = killed.coerceAtLeast(0)
        if (total <= 0) {
            return TitleProgress(
                index = 0,
                current = TITLES[0],
                next = TITLES[1],
                currentNeed = 0,
                nextNeed = 0,
                killed = safeKilled,
                total = 0,
                fraction = 0f,
                allEarned = false
            )
        }
        val idx = titleIndex(safeKilled, total)
        val current = TITLES[idx]
        val next = TITLES.getOrNull(idx + 1)
        val currentNeed = titleThreshold(current.percent, total)
        if (next == null) {
            return TitleProgress(
                index = idx,
                current = current,
                next = null,
                currentNeed = currentNeed,
                nextNeed = total,
                killed = safeKilled,
                total = total,
                fraction = 1f,
                allEarned = true
            )
        }
        val nextNeed = titleThreshold(next.percent, total)
        val span = nextNeed - currentNeed
        val fraction = if (span <= 0) 1f else ((safeKilled - currentNeed).toFloat() / span).coerceIn(0f, 1f)
        return TitleProgress(
            index = idx,
            current = current,
            next = next,
            currentNeed = currentNeed,
            nextNeed = nextNeed,
            killed = safeKilled,
            total = total,
            fraction = fraction,
            allEarned = false
        )
    }

    /** High-water title announcement: never announces twice and never moves the stored index down. */
    fun announceTitle(announcedIndex: Int?, killed: Int, total: Int): TitleAnnouncement {
        val idx = titleIndex(killed, total)
        if (announcedIndex == null) {
            return TitleAnnouncement(storedIndex = idx, unlockedIndex = null)
        }
        return if (idx > announcedIndex) {
            TitleAnnouncement(storedIndex = idx, unlockedIndex = idx)
        } else {
            TitleAnnouncement(storedIndex = announcedIndex, unlockedIndex = null)
        }
    }

    fun runeSummary(killedIds: Set<String>, runesById: Map<String, Int?>): RuneSummary {
        var total = 0L
        var known = 0
        var unknown = 0
        for (id in killedIds) {
            val runes = runesById[id]
            if (runes != null && runes > 0) {
                total += runes
                known++
            } else if (runesById.containsKey(id)) {
                unknown++
            }
        }
        return RuneSummary(total, known, unknown)
    }

    fun clampPage(requestedPage: Int, totalItems: Int, pageSize: Int): Int {
        val safeSize = pageSize.coerceAtLeast(1)
        val pages = if (totalItems <= 0) 0 else (totalItems + safeSize - 1) / safeSize
        if (pages == 0) return 1
        return requestedPage.coerceIn(1, pages)
    }

    fun <T> paginate(items: List<T>, requestedPage: Int, pageSize: Int): Page<T> {
        val safeSize = pageSize.coerceAtLeast(1)
        val total = items.size
        val totalPages = if (total == 0) 0 else (total + safeSize - 1) / safeSize
        val page = clampPage(requestedPage, total, safeSize)
        if (total == 0) {
            return Page(emptyList(), 1, 0, 0, safeSize, 0, 0)
        }
        val start = (page - 1) * safeSize
        val endExclusive = minOf(start + safeSize, total)
        val slice = items.subList(start, endExclusive)
        return Page(
            items = slice,
            page = page,
            totalPages = totalPages,
            totalItems = total,
            pageSize = safeSize,
            fromItem = start + 1,
            toItem = endExclusive
        )
    }

    /** Page numbers for the pager, with null marking an ellipsis. */
    fun pagerNumbers(page: Int, totalPages: Int): List<Int?> {
        if (totalPages <= 0) return emptyList()
        val p = page.coerceIn(1, totalPages)
        if (totalPages <= 7) return (1..totalPages).toList()
        return when {
            p <= 4 -> listOf(1, 2, 3, 4, 5, null, totalPages)
            p >= totalPages - 3 -> listOf(1, null, totalPages - 4, totalPages - 3, totalPages - 2, totalPages - 1, totalPages)
            else -> listOf(1, null, p - 1, p, p + 1, null, totalPages)
        }
    }
}
