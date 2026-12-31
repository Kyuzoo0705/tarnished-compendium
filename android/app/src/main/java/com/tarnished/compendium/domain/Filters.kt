package com.tarnished.compendium.domain

import com.tarnished.compendium.data.Boss

object FoeFilters {
    fun apply(
        bosses: List<Boss>,
        killed: Set<String>,
        regionNames: Map<String, String>,
        query: String,
        rank: String,
        status: String,
        areaTab: Int,
        difficulty: Int = 0,
        order: String = "progression"
    ): List<Boss> {
        val q = query.trim().lowercase()
        val filtered = bosses.filter { b ->
            if (rank == "main" && !b.isMain) return@filter false
            if (rank == "mini" && b.isMain) return@filter false
            if (rank == "dlc" && !b.isDlc) return@filter false
            if (areaTab > 0 && b.tab != areaTab) return@filter false
            if (difficulty in 1..5 && b.diff != difficulty) return@filter false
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
        return when (order) {
            "diff-desc" -> filtered.sortedWith(
                compareByDescending<Boss> { it.diff }.thenBy { it.order }
            )
            "diff-asc" -> filtered.sortedWith(
                compareBy<Boss> { it.diff }.thenBy { it.order }
            )
            "region" -> filtered.sortedWith(
                compareBy<Boss> { it.tab }.thenBy { it.order }
            )
            "name" -> filtered.sortedWith(
                compareBy<Boss> { it.name.lowercase() }.thenBy { it.order }
            )
            else -> filtered.sortedBy { it.order }
        }
    }
}

object ArmoryFilters {
    fun apply(
        items: List<com.tarnished.compendium.data.GearItem>,
        query: String,
        category: String,
        dlc: String
    ): List<com.tarnished.compendium.data.GearItem> {
        val q = query.trim().lowercase()
        return items.filter { item ->
            if (category != "all" && item.category != category) return@filter false
            if (dlc == "base" && item.dlc) return@filter false
            if (dlc == "dlc" && !item.dlc) return@filter false
            if (q.isNotEmpty()) {
                val haystack = buildString {
                    append(item.name).append(' ')
                    append(item.category).append(' ')
                    append(item.description).append(' ')
                    append(item.location).append(' ')
                    append(item.armorSet).append(' ')
                    append(item.passive).append(' ')
                    append(item.skill).append(' ')
                    append(item.lore).append(' ')
                    item.facts.forEach { append(it.first).append(' ').append(it.second).append(' ') }
                }.lowercase()
                if (!haystack.contains(q)) return@filter false
            }
            true
        }
    }
}

data class ArmorSetGroup(
    val name: String,
    val pieces: List<com.tarnished.compendium.data.GearItem>
) {
    val isSet: Boolean get() = name != ArmorGroups.INDIVIDUAL_GROUP
}

object ArmorGroups {
    const val INDIVIDUAL_GROUP = "Individual pieces"

    fun group(armors: List<com.tarnished.compendium.data.GearItem>): List<ArmorSetGroup> {
        val grouped = armors.groupBy { it.armorSet.trim() }
        val sets = grouped
            .filterKeys { it.isNotEmpty() }
            .map { (name, pieces) -> ArmorSetGroup(name, pieces) }
            .sortedBy { it.name.lowercase() }
        val individual = grouped[""].orEmpty()
        return if (individual.isEmpty()) sets else sets + ArmorSetGroup(INDIVIDUAL_GROUP, individual)
    }
}
