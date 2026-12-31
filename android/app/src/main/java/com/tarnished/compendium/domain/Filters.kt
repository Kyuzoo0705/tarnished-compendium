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
    val SCALING_ATTRS: List<String> = listOf("STR", "DEX", "INT", "FAI", "ARC")
    val STATUS_OPTIONS: List<String> = listOf(
        "Blood loss", "Poison", "Scarlet rot", "Frostbite", "Sleep", "Madness", "Death blight"
    )
    val WEIGHT_BANDS: List<Pair<String, String>> = listOf(
        "all" to "Any weight",
        "light" to "Light · 5 or less",
        "medium" to "Medium · above 5 to 10",
        "heavy" to "Heavy · above 10"
    )

    fun apply(
        items: List<com.tarnished.compendium.data.GearItem>,
        query: String,
        category: String,
        dlc: String,
        scaling: String = "all",
        reqAttr: String = "all",
        reqMin: Int = 0,
        status: String = "all",
        weightBand: String = "all",
        favouritesOnly: Boolean = false,
        favourites: Set<String> = emptySet(),
        loadoutItems: Set<String>? = null
    ): List<com.tarnished.compendium.data.GearItem> {
        val q = query.trim().lowercase()
        return items.filter { item ->
            if (category != "all" && item.category != category) return@filter false
            if (dlc == "base" && item.dlc) return@filter false
            if (dlc == "dlc" && !item.dlc) return@filter false
            if (scaling != "all" && item.scaling.none { it.first.equals(scaling, ignoreCase = true) }) {
                return@filter false
            }
            if (reqAttr != "all") {
                val req = item.requirements.firstOrNull { it.first.equals(reqAttr, ignoreCase = true) }
                    ?: return@filter false
                if (reqMin > 0 && req.second < reqMin) return@filter false
            } else if (reqMin > 0 && item.requirements.none { it.second >= reqMin }) {
                return@filter false
            }
            if (status != "all" && item.statusBuildups.none { it.equals(status, ignoreCase = true) }) {
                return@filter false
            }
            if (weightBand != "all") {
                val w = item.weight
                val matches = when (weightBand) {
                    "light" -> w <= 5.0
                    "medium" -> w > 5.0 && w <= 10.0
                    "heavy" -> w > 10.0
                    else -> true
                }
                if (!matches) return@filter false
            }
            if (favouritesOnly && item.id !in favourites) return@filter false
            if (loadoutItems != null && item.id !in loadoutItems) return@filter false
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
