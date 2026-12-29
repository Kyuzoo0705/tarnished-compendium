package com.kyuzoo.tarnishedcompendium.domain

import com.kyuzoo.tarnishedcompendium.data.Boss

object FoeFilters {
    fun apply(
        bosses: List<Boss>,
        killed: Set<String>,
        regionNames: Map<String, String>,
        query: String,
        rank: String,
        status: String,
        areaTab: Int
    ): List<Boss> {
        val q = query.trim().lowercase()
        return bosses.filter { b ->
            if (rank == "main" && !b.isMain) return@filter false
            if (rank == "mini" && b.isMain) return@filter false
            if (rank == "dlc" && !b.isDlc) return@filter false
            if (areaTab > 0 && b.tab != areaTab) return@filter false
            val isKilled = b.id in killed
            if (status == "slain" && !isKilled) return@filter false
            if (status == "left" && isKilled) return@filter false
            if (q.isNotEmpty()) {
                val haystack = buildString {
                    append(b.name).append(' ')
                    append(b.location).append(' ')
                    append(b.type).append(' ')
                    append(regionNames[b.region].orEmpty())
                }.lowercase()
                if (!haystack.contains(q)) return@filter false
            }
            true
        }
    }
}

object ArmoryFilters {
    fun apply(
        items: List<com.kyuzoo.tarnishedcompendium.data.GearItem>,
        query: String,
        category: String,
        dlc: String
    ): List<com.kyuzoo.tarnishedcompendium.data.GearItem> {
        val q = query.trim().lowercase()
        return items.filter { item ->
            if (category != "all" && item.category != category) return@filter false
            if (dlc == "base" && item.dlc) return@filter false
            if (dlc == "dlc" && !item.dlc) return@filter false
            if (q.isNotEmpty()) {
                val haystack = (item.name + " " + item.category).lowercase()
                if (!haystack.contains(q)) return@filter false
            }
            true
        }
    }
}
