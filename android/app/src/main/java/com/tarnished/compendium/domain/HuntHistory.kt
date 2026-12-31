package com.tarnished.compendium.domain

/** A single hunt action, stored locally so sessions and clears can be derived. */
data class HuntEvent(
    val at: Long,
    val kind: String,
    val bossId: String? = null,
    val delta: Int = 1
)

data class BossHuntStats(
    val bossId: String,
    val kills: Int,
    val deaths: Int,
    val averageDeaths: Float,
    val clearSeconds: Long?
)

data class HuntSessionSummary(
    val startedAt: Long,
    val endedAt: Long,
    val kills: Int,
    val deaths: Int,
    val bestStreak: Int,
    val fastestClearSeconds: Long?,
    val bossIds: List<String>
)

data class HuntHistorySummary(
    val sessions: List<HuntSessionSummary>,
    val bossStats: List<BossHuntStats>,
    val bestStreak: Int,
    val totalKills: Int,
    val totalDeaths: Int
)

object HuntHistory {
    const val SESSION_GAP_MS = 45 * 60 * 1000L
    const val KIND_KILL = "kill"
    const val KIND_UNKILL = "unkill"
    const val KIND_DEATH = "death"
    const val MAX_EVENTS = 800

    fun append(events: List<HuntEvent>, event: HuntEvent): List<HuntEvent> {
        val next = events + event
        return if (next.size > MAX_EVENTS) next.takeLast(MAX_EVENTS) else next
    }

    fun summarize(events: List<HuntEvent>): HuntHistorySummary {
        if (events.isEmpty()) {
            return HuntHistorySummary(emptyList(), emptyList(), 0, 0, 0)
        }
        val sorted = events.sortedBy { it.at }
        val groups = mutableListOf<MutableList<HuntEvent>>()
        var current = mutableListOf<HuntEvent>()
        var previousAt = sorted.first().at
        for (event in sorted) {
            if (current.isNotEmpty() && event.at - previousAt > SESSION_GAP_MS) {
                groups += current
                current = mutableListOf()
            }
            current += event
            previousAt = event.at
        }
        if (current.isNotEmpty()) groups += current

        data class BossTally(
            var kills: Int = 0,
            var deaths: Int = 0,
            var latestClear: Long? = null
        )

        val bossTallies = linkedMapOf<String, BossTally>()
        fun tally(id: String): BossTally = bossTallies.getOrPut(id) { BossTally() }

        val sessions = groups.map { group ->
            var kills = 0
            var deaths = 0
            var streak = 0
            var bestStreak = 0
            val firstDeath = mutableMapOf<String, Long>()
            val clearTimes = mutableListOf<Long>()
            val bossIds = mutableListOf<String>()
            for (event in group) {
                val bossId = event.bossId
                when (event.kind) {
                    KIND_DEATH -> {
                        val count = event.delta
                        if (count == 0) continue
                        if (count > 0) {
                            deaths += count
                            streak = 0
                            if (bossId != null && bossId != HuntRules.OTHER_DEATH_ID) {
                                tally(bossId).deaths += count
                                if (bossId !in firstDeath) firstDeath[bossId] = event.at
                            }
                        } else {
                            deaths = (deaths + count).coerceAtLeast(0)
                            if (bossId != null && bossId != HuntRules.OTHER_DEATH_ID) {
                                val t = tally(bossId)
                                t.deaths = (t.deaths + count).coerceAtLeast(0)
                            }
                        }
                    }
                    KIND_KILL -> {
                        if (bossId == null) continue
                        kills += 1
                        streak += 1
                        if (streak > bestStreak) bestStreak = streak
                        if (bossId !in bossIds) bossIds += bossId
                        val t = tally(bossId)
                        t.kills += 1
                        val start = firstDeath.remove(bossId)
                        if (start != null) {
                            val seconds = ((event.at - start) / 1000L).coerceAtLeast(0L)
                            clearTimes += seconds
                            t.latestClear = seconds
                        }
                    }
                    KIND_UNKILL -> {
                        if (bossId == null) continue
                        if (kills > 0) kills -= 1
                        val t = tally(bossId)
                        if (t.kills > 0) t.kills -= 1
                        if (t.kills == 0) bossIds.remove(bossId)
                        if (streak > 0) streak -= 1
                    }
                }
            }
            HuntSessionSummary(
                startedAt = group.first().at,
                endedAt = group.last().at,
                kills = kills,
                deaths = deaths,
                bestStreak = bestStreak,
                fastestClearSeconds = clearTimes.minOrNull(),
                bossIds = bossIds
            )
        }

        val bossStats = bossTallies.map { (id, t) ->
            BossHuntStats(
                bossId = id,
                kills = t.kills,
                deaths = t.deaths,
                averageDeaths = if (t.kills > 0) t.deaths.toFloat() / t.kills else t.deaths.toFloat(),
                clearSeconds = t.latestClear
            )
        }.sortedWith(
            compareByDescending<BossHuntStats> { it.kills }
                .thenByDescending { it.deaths }
                .thenBy { it.bossId }
        )

        return HuntHistorySummary(
            sessions = sessions,
            bossStats = bossStats,
            bestStreak = sessions.maxOfOrNull { it.bestStreak } ?: 0,
            totalKills = sessions.sumOf { it.kills },
            totalDeaths = sessions.sumOf { it.deaths }
        )
    }

    fun formatClearTime(seconds: Long?): String {
        if (seconds == null) return "—"
        val safe = seconds.coerceAtLeast(0L)
        return when {
            safe < 60 -> "${safe}s"
            safe < 3600 -> "${safe / 60}m ${safe % 60}s"
            else -> "${safe / 3600}h ${(safe % 3600) / 60}m"
        }
    }
}
