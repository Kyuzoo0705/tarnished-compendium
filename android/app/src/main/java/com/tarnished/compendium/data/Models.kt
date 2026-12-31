package com.tarnished.compendium.data

import org.json.JSONArray
import org.json.JSONObject

data class Meta(
    val title: String,
    val total: Int,
    val mains: Int,
    val minis: Int,
    val dlc: Int,
    val base: Int
)

data class Master(
    val id: String,
    val name: String,
    val file: String,
    val width: Int,
    val height: Int,
    val bossCount: Int
)

data class MapTab(
    val id: Int,
    val name: String,
    val blurb: String,
    val master: String,
    val crop: List<Double>,
    val count: Int,
    val main: Int,
    val regions: List<String>
)

data class Region(
    val id: String,
    val name: String,
    val tab: Int,
    val master: String,
    val count: Int,
    val main: Int
)

data class BossTip(
    val deals: List<String> = emptyList(),
    val weak: List<String> = emptyList(),
    val resist: List<String> = emptyList(),
    val note: String = ""
)

data class BossGuide(
    val prep: String = "",
    val kill: String = ""
)

data class Boss(
    val id: String,
    val n: Int,
    val name: String,
    val type: String,
    val rank: String,
    val location: String,
    val region: String,
    val tab: Int,
    val master: String,
    val x: Double,
    val y: Double,
    val diff: Int,
    val runes: Int?,
    val tags: List<String>,
    val tip: BossTip,
    val order: Int,
    val route: String,
    val guide: BossGuide,
    val loreDesc: String,
    val lore: String
) {
    val isMain: Boolean get() = rank == "main"
    val isDlc: Boolean get() = master == "M10"
}

data class GearItem(
    val id: String,
    val kind: String,
    val name: String,
    val category: String,
    val dlc: Boolean,
    val weight: Double,
    val attack: List<Double> = emptyList(),
    val defense: List<Double> = emptyList(),
    val scaling: List<Pair<String, String>> = emptyList(),
    val requirements: List<Pair<String, Int>> = emptyList(),
    val skill: String = "",
    val passive: String = "",
    val location: String = "",
    val negation: List<Double> = emptyList(),
    val resistances: List<Double> = emptyList(),
    val description: String = "",
    val armorSet: String = "",
    val lore: String = "",
    val facts: List<Pair<String, String>> = emptyList(),
    val source: String = "",
    val icon: String = ""
) {
    /** Status effects mentioned by the item, used by the Armory status-buildup filter. */
    val statusBuildups: List<String>
        get() {
            val text = buildString {
                append(passive).append(' ')
                append(description).append(' ')
                append(skill).append(' ')
                append(lore).append(' ')
                facts.forEach { append(it.first).append(' ').append(it.second).append(' ') }
            }.lowercase()
            return STATUS_TERMS.filter { term -> term.aliases.any { text.contains(it) } }
                .map { it.label }
        }

    private data class StatusTerm(val label: String, val aliases: List<String>)

    private companion object {
        val STATUS_TERMS = listOf(
            StatusTerm("Blood loss", listOf("blood loss", "bleed")),
            StatusTerm("Poison", listOf("poison")),
            StatusTerm("Scarlet rot", listOf("scarlet rot", "rot buildup")),
            StatusTerm("Frostbite", listOf("frostbite", "frost buildup")),
            StatusTerm("Sleep", listOf("sleep")),
            StatusTerm("Madness", listOf("madness")),
            StatusTerm("Death blight", listOf("death blight"))
        )
    }
}

data class ArmoryLoadout(
    val id: String,
    val name: String,
    val itemIds: List<String> = emptyList()
)

data class Armory(
    val kinds: Map<String, List<GearItem>> = emptyMap(),
    val orders: Map<String, List<String>> = emptyMap()
) {
    val weapons: List<GearItem> get() = kinds["weapons"].orEmpty()
    val shields: List<GearItem> get() = kinds["shields"].orEmpty()
    val armors: List<GearItem> get() = kinds["armors"].orEmpty()
    val talismans: List<GearItem> get() = kinds["talismans"].orEmpty()
    val allItems: List<GearItem> get() = Armory.KINDS.flatMap { kinds[it].orEmpty() }

    fun items(kind: String): List<GearItem> = kinds[kind].orEmpty()

    fun categories(kind: String): List<String> = orders[kind] ?: emptyList()

    companion object {
        val KINDS = listOf(
            "weapons", "shields", "armors", "talismans", "ashes",
            "spells", "goods", "spirits", "runes", "classes"
        )
    }
}

data class CompendiumData(
    val meta: Meta,
    val masters: List<Master>,
    val tabs: List<MapTab>,
    val regions: List<Region>,
    val bosses: List<Boss>,
    val armory: Armory
) {
    val bossById: Map<String, Boss> by lazy { bosses.associateBy { it.id } }
    val regionById: Map<String, Region> by lazy { regions.associateBy { it.id } }
    val tabById: Map<Int, MapTab> by lazy { tabs.associateBy { it.id } }
    val gearById: Map<String, GearItem> by lazy {
        armory.allItems.associateBy { it.id }
    }
}

internal fun JSONObject.optStringOrNull(key: String): String? =
    if (!has(key) || isNull(key)) null else optString(key)

internal fun JSONArray.strings(): List<String> =
    (0 until length()).mapNotNull { i -> if (isNull(i)) null else optString(i) }

internal fun JSONArray.doubles(): List<Double> =
    (0 until length()).map { i -> optDouble(i, 0.0) }

internal fun JSONObject.toBoss(): Boss {
    val tipObj = optJSONObject("tip") ?: JSONObject()
    val guideObj = optJSONObject("guide") ?: JSONObject()
    return Boss(
        id = getString("id"),
        n = optInt("n", 0),
        name = getString("name"),
        type = optString("type", ""),
        rank = optString("rank", "mini"),
        location = optString("location", ""),
        region = optString("region", ""),
        tab = optInt("tab", 1),
        master = optString("master", "M00"),
        x = optDouble("x", 0.0),
        y = optDouble("y", 0.0),
        diff = optInt("diff", 1),
        runes = if (!has("runes") || isNull("runes")) null else optInt("runes"),
        tags = optJSONArray("tags")?.strings() ?: emptyList(),
        tip = BossTip(
            deals = tipObj.optJSONArray("deals")?.strings() ?: emptyList(),
            weak = tipObj.optJSONArray("weak")?.strings() ?: emptyList(),
            resist = tipObj.optJSONArray("resist")?.strings() ?: emptyList(),
            note = tipObj.optString("note", "")
        ),
        order = optInt("order", 0),
        route = optString("route", ""),
        guide = BossGuide(
            prep = guideObj.optString("prep", ""),
            kill = guideObj.optString("kill", "")
        ),
        loreDesc = optString("loreDesc", ""),
        lore = optString("lore", "")
    )
}

private fun parsePairs(arr: JSONArray?): List<Pair<String, String>> {
    if (arr == null) return emptyList()
    return (0 until arr.length()).mapNotNull { i ->
        val pair = arr.optJSONArray(i) ?: return@mapNotNull null
        val attr = pair.optString(0, "")
        val value = pair.optString(1, "")
        if (attr.isNotEmpty()) attr to value else null
    }
}

private fun parseRequirements(arr: JSONArray?): List<Pair<String, Int>> {
    if (arr == null) return emptyList()
    return (0 until arr.length()).mapNotNull { i ->
        val pair = arr.optJSONArray(i) ?: return@mapNotNull null
        val attr = pair.optString(0, "")
        val value = pair.optDouble(1, 0.0).toInt()
        if (attr.isNotEmpty()) attr to value else null
    }
}

internal fun JSONObject.toGear(kind: String): GearItem = GearItem(
    id = getString("id"),
    kind = kind,
    name = getString("name"),
    category = optString("cat", ""),
    dlc = optInt("dlc", 0) == 1,
    weight = optDouble("w", 0.0),
    attack = optJSONArray("atk")?.doubles() ?: emptyList(),
    defense = optJSONArray("def")?.doubles() ?: emptyList(),
    scaling = parsePairs(optJSONArray("sc")),
    requirements = parseRequirements(optJSONArray("req")),
    skill = optString("skill", ""),
    passive = optString("pass", ""),
    location = optString("loc", ""),
    negation = optJSONArray("neg")?.doubles() ?: emptyList(),
    resistances = optJSONArray("res")?.doubles() ?: emptyList(),
    description = optString("desc", ""),
    armorSet = optString("set", ""),
    lore = optString("lore", ""),
    facts = parseStringPairs(optJSONArray("facts")),
    source = optString("src", ""),
    icon = optString("icon", "")
)

private fun parseStringPairs(arr: JSONArray?): List<Pair<String, String>> {
    if (arr == null) return emptyList()
    return (0 until arr.length()).mapNotNull { i ->
        val pair = arr.optJSONArray(i) ?: return@mapNotNull null
        val label = pair.optString(0, "")
        val value = pair.optString(1, "")
        if (label.isNotEmpty() && value.isNotEmpty()) label to value else null
    }
}

internal fun JSONObject.toGearList(kind: String): List<GearItem> {
    val arr = optJSONArray(kind) ?: return emptyList()
    return (0 until arr.length()).mapNotNull { i -> arr.optJSONObject(i)?.toGear(kind) }
}

internal fun JSONObject.toTab(): MapTab = MapTab(
    id = optInt("id"),
    name = optString("name"),
    blurb = optString("blurb"),
    master = optString("master"),
    crop = optJSONArray("crop")?.doubles() ?: emptyList(),
    count = optInt("count"),
    main = optInt("main"),
    regions = optJSONArray("regions")?.strings() ?: emptyList()
)

internal fun JSONObject.toRegion(): Region = Region(
    id = getString("id"),
    name = optString("name"),
    tab = optInt("tab"),
    master = optString("master"),
    count = optInt("count"),
    main = optInt("main")
)

internal fun JSONObject.toMaster(): Master = Master(
    id = getString("id"),
    name = optString("name"),
    file = optString("file"),
    width = optInt("w"),
    height = optInt("h"),
    bossCount = optInt("bossCount")
)
