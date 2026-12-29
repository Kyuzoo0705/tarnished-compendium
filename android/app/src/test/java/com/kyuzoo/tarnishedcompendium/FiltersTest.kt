package com.kyuzoo.tarnishedcompendium

import com.kyuzoo.tarnishedcompendium.data.Boss
import com.kyuzoo.tarnishedcompendium.data.BossGuide
import com.kyuzoo.tarnishedcompendium.data.BossTip
import com.kyuzoo.tarnishedcompendium.data.GearItem
import com.kyuzoo.tarnishedcompendium.domain.ArmoryFilters
import com.kyuzoo.tarnishedcompendium.domain.FoeFilters
import com.kyuzoo.tarnishedcompendium.domain.formatNumber
import com.kyuzoo.tarnishedcompendium.domain.formatStat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FiltersTest {
    private fun boss(
        id: String,
        name: String,
        rank: String = "mini",
        master: String = "M00",
        location: String = "Somewhere",
        type: String = "Field Boss",
        region: String = "limgrave",
        tab: Int = 1
    ) = Boss(
        id = id,
        n = 1,
        name = name,
        type = type,
        rank = rank,
        location = location,
        region = region,
        tab = tab,
        master = master,
        x = 0.0,
        y = 0.0,
        diff = 2,
        runes = 1000,
        tags = emptyList(),
        tip = BossTip(),
        order = 1,
        route = "",
        guide = BossGuide(),
        loreDesc = "",
        lore = ""
    )

    private val bosses = listOf(
        boss("r001", "Grafted Scion", location = "Chapel of Anticipation"),
        boss("r002", "Margit, the Fell Omen", rank = "main", location = "Stormveil Castle", type = "Shardbearer"),
        boss("r003", "Messmer the Impaler", rank = "main", master = "M10", tab = 12, region = "rauh", type = "Shardbearer")
    )
    private val regions = mapOf("limgrave" to "Limgrave", "rauh" to "Rauh")
    private val killed = setOf("r001")

    @Test
    fun rankStatusAreaAndQueryFilters() {
        assertEquals(3, FoeFilters.apply(bosses, killed, regions, "", "all", "all", 0).size)
        assertEquals(listOf("r002", "r003"), FoeFilters.apply(bosses, killed, regions, "", "main", "all", 0).map { it.id })
        assertEquals(listOf("r001"), FoeFilters.apply(bosses, killed, regions, "", "mini", "all", 0).map { it.id })
        assertEquals(listOf("r003"), FoeFilters.apply(bosses, killed, regions, "", "dlc", "all", 0).map { it.id })
        assertEquals(listOf("r001"), FoeFilters.apply(bosses, killed, regions, "", "all", "slain", 0).map { it.id })
        assertEquals(listOf("r002", "r003"), FoeFilters.apply(bosses, killed, regions, "", "all", "left", 0).map { it.id })
        assertEquals(listOf("r003"), FoeFilters.apply(bosses, killed, regions, "", "all", "all", 12).map { it.id })
        assertEquals(listOf("r002"), FoeFilters.apply(bosses, killed, regions, "stormveil", "all", "all", 0).map { it.id })
        assertEquals(listOf("r002", "r003"), FoeFilters.apply(bosses, killed, regions, "shardbearer", "all", "all", 0).map { it.id })
        assertEquals(listOf("r003"), FoeFilters.apply(bosses, killed, regions, "  RAUH ", "all", "all", 0).map { it.id })
        assertTrue(FoeFilters.apply(bosses, killed, regions, "nobody", "all", "all", 0).isEmpty())
    }

    @Test
    fun armoryFiltersByCategoryOriginAndName() {
        val items = listOf(
            GearItem(id = "w1", kind = "weapons", name = "Broadsword", category = "Straight Swords", dlc = false, weight = 4.0),
            GearItem(id = "w2", kind = "weapons", name = "Milady", category = "Light Greatswords", dlc = true, weight = 3.5),
            GearItem(id = "w3", kind = "weapons", name = "Dagger", category = "Daggers", dlc = false, weight = 1.5)
        )
        assertEquals(3, ArmoryFilters.apply(items, "", "all", "all").size)
        assertEquals(listOf("w1", "w3"), ArmoryFilters.apply(items, "", "all", "base").map { it.id })
        assertEquals(listOf("w2"), ArmoryFilters.apply(items, "", "all", "dlc").map { it.id })
        assertEquals(listOf("w2"), ArmoryFilters.apply(items, "", "Light Greatswords", "all").map { it.id })
        assertEquals(listOf("w1"), ArmoryFilters.apply(items, "broad", "all", "all").map { it.id })
        assertTrue(ArmoryFilters.apply(items, "missing", "all", "all").isEmpty())
    }

    @Test
    fun formatsNumbersAndStats() {
        assertEquals("0", formatNumber(0))
        assertEquals("3,200", formatNumber(3200))
        assertEquals("15,421,069", formatNumber(15421069))
        assertEquals("-1,234", formatNumber(-1234))
        assertEquals("117", formatStat(117.0))
        assertEquals("4.5", formatStat(4.5))
        assertEquals("2.3", formatStat(2.34))
        assertEquals("0", formatStat(0.0))
    }
}
