package com.tarnished.compendium

import com.tarnished.compendium.data.Boss
import com.tarnished.compendium.data.BossGuide
import com.tarnished.compendium.data.BossTip
import com.tarnished.compendium.data.GearItem
import com.tarnished.compendium.domain.ArmorGroups
import com.tarnished.compendium.domain.ArmoryFilters
import com.tarnished.compendium.domain.FoeFilters
import com.tarnished.compendium.domain.formatNumber
import com.tarnished.compendium.domain.formatStat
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
        tab: Int = 1,
        diff: Int = 2,
        order: Int = 1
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
        diff = diff,
        runes = 1000,
        tags = emptyList(),
        tip = BossTip(),
        order = order,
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
    fun difficultyFilterAndOrderingMatchTheWebsite() {
        val list = listOf(
            boss("a", "Alpha", diff = 2, order = 3),
            boss("b", "Beta", diff = 5, order = 1),
            boss("c", "Gamma", diff = 2, order = 2),
            boss("d", "Delta", diff = 5, order = 4)
        )
        fun ids(order: String, difficulty: Int = 0) = FoeFilters.apply(
            list,
            emptySet(),
            regions,
            "",
            "all",
            "all",
            0,
            difficulty = difficulty,
            order = order
        ).map { it.id }

        assertEquals(listOf("b", "c", "a", "d"), ids("progression"))
        assertEquals(listOf("b", "d"), ids("progression", difficulty = 5))
        assertEquals(listOf("b", "d", "c", "a"), ids("diff-desc"))
        assertEquals(listOf("c", "a", "b", "d"), ids("diff-asc"))
        assertEquals(listOf("a", "b", "d", "c"), ids("name"))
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
    fun armorySearchCoversDescriptionLocationAndArmorSet() {
        val items = listOf(
            GearItem(
                id = "a1",
                kind = "armors",
                name = "Raging Wolf Helm",
                category = "Helm",
                dlc = false,
                weight = 4.5,
                location = "Found in Volcano Manor after the first assassination.",
                description = "A helm worn by a wolf of the manor.",
                armorSet = "Raging Wolf Set"
            ),
            GearItem(
                id = "a2",
                kind = "armors",
                name = "Commoner's Headband",
                category = "Helm",
                dlc = false,
                weight = 1.5,
                location = "Dropped by wandering nobles.",
                description = "A simple cloth headband.",
                armorSet = ""
            )
        )
        assertEquals(listOf("a1"), ArmoryFilters.apply(items, "volcano", "all", "all").map { it.id })
        assertEquals(listOf("a1"), ArmoryFilters.apply(items, "raging wolf set", "all", "all").map { it.id })
        assertEquals(listOf("a2"), ArmoryFilters.apply(items, "cloth headband", "all", "all").map { it.id })
    }

    @Test
    fun armorySearchMatchesWeaponPassiveAndSkill() {
        val items = listOf(
            GearItem(
                id = "w1",
                kind = "weapons",
                name = "Broadsword",
                category = "Straight Swords",
                dlc = false,
                weight = 4.0,
                skill = "Square Off",
                passive = "Causes blood loss buildup"
            ),
            GearItem(
                id = "w2",
                kind = "weapons",
                name = "Milady",
                category = "Light Greatswords",
                dlc = true,
                weight = 3.5,
                skill = "Wing Stance"
            )
        )
        assertEquals(listOf("w1"), ArmoryFilters.apply(items, "blood loss", "all", "all").map { it.id })
        assertEquals(listOf("w2"), ArmoryFilters.apply(items, "wing stance", "all", "all").map { it.id })
    }

    @Test
    fun armorGroupsGroupSetsSortedAndIndividualPiecesLast() {
        fun piece(id: String, set: String = "") = GearItem(
            id = id,
            kind = "armors",
            name = id,
            category = "Helm",
            dlc = false,
            weight = 1.0,
            armorSet = set
        )
        val groups = ArmorGroups.group(
            listOf(
                piece("b", "Vagabond Set"),
                piece("loose1"),
                piece("a", "Raging Wolf Set"),
                piece("b2", "Vagabond Set")
            )
        )
        assertEquals(listOf("Raging Wolf Set", "Vagabond Set", ArmorGroups.INDIVIDUAL_GROUP), groups.map { it.name })
        assertEquals(listOf("b", "b2"), groups[1].pieces.map { it.id })
        assertEquals(listOf("loose1"), groups[2].pieces.map { it.id })
        assertTrue(groups[1].isSet)
        assertTrue(!groups[2].isSet)
        assertEquals(1, ArmorGroups.group(listOf(piece("only", "Some Set"))).size)
    }

    @Test
    fun armoryAdvancedFiltersCombine() {
        val items = listOf(
            GearItem(
                id = "w1", kind = "weapons", name = "Bleed Blade", category = "Curved Swords",
                dlc = false, weight = 4.0,
                scaling = listOf("DEX" to "B", "ARC" to "D"),
                requirements = listOf("STR" to 10, "DEX" to 18),
                passive = "Causes blood loss buildup"
            ),
            GearItem(
                id = "w2", kind = "weapons", name = "Heavy Maul", category = "Hammers",
                dlc = true, weight = 12.5,
                scaling = listOf("STR" to "A"),
                requirements = listOf("STR" to 30)
            ),
            GearItem(
                id = "w3", kind = "weapons", name = "Glintstone Staff", category = "Glintstone Staves",
                dlc = false, weight = 2.5,
                scaling = listOf("INT" to "S"),
                requirements = listOf("INT" to 28),
                passive = "Causes frostbite buildup"
            )
        )
        fun ids(
            scaling: String = "all",
            reqAttr: String = "all",
            reqMin: Int = 0,
            status: String = "all",
            weightBand: String = "all",
            favouritesOnly: Boolean = false,
            favourites: Set<String> = emptySet(),
            loadoutItems: Set<String>? = null
        ) = ArmoryFilters.apply(
            items = items,
            query = "",
            category = "all",
            dlc = "all",
            scaling = scaling,
            reqAttr = reqAttr,
            reqMin = reqMin,
            status = status,
            weightBand = weightBand,
            favouritesOnly = favouritesOnly,
            favourites = favourites,
            loadoutItems = loadoutItems
        ).map { it.id }

        assertEquals(listOf("w1"), ids(scaling = "DEX"))
        assertEquals(listOf("w2"), ids(scaling = "STR"))
        assertEquals(listOf("w3"), ids(scaling = "INT", reqAttr = "INT", reqMin = 28))
        assertTrue(ids(reqAttr = "INT", reqMin = 30).isEmpty())
        assertEquals(listOf("w2"), ids(reqMin = 30))
        assertEquals(listOf("w1"), ids(status = "Blood loss"))
        assertEquals(listOf("w3"), ids(status = "Frostbite"))
        assertEquals(listOf("w1", "w3"), ids(weightBand = "light"))
        assertTrue(ids(weightBand = "medium").isEmpty())
        assertEquals(listOf("w2"), ids(weightBand = "heavy"))
        assertEquals(listOf("w1"), ids(favouritesOnly = true, favourites = setOf("w1")))
        assertEquals(listOf("w2", "w3"), ids(loadoutItems = setOf("w2", "w3")))
        assertTrue(ids(loadoutItems = emptySet()).isEmpty())
        assertEquals(3, ids(loadoutItems = null).size)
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
