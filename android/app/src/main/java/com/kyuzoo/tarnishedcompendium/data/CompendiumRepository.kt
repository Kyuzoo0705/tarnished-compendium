package com.kyuzoo.tarnishedcompendium.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

class CompendiumRepository(private val context: Context) {

    suspend fun load(): CompendiumData = withContext(Dispatchers.IO) {
        val text = context.assets.open("compendium.json")
            .bufferedReader(Charsets.UTF_8)
            .use { it.readText() }
        parse(JSONObject(text))
    }

    internal fun parse(root: JSONObject): CompendiumData {
        val metaObj = root.getJSONObject("meta")
        val meta = Meta(
            title = metaObj.optString("title", "Tarnished Compendium"),
            total = metaObj.optInt("total"),
            mains = metaObj.optInt("mains"),
            minis = metaObj.optInt("minis"),
            dlc = metaObj.optInt("dlc"),
            base = metaObj.optInt("base")
        )

        val mastersArr = root.optJSONArray("masters")
        val masters = if (mastersArr == null) emptyList() else (0 until mastersArr.length()).mapNotNull {
            mastersArr.optJSONObject(it)?.toMaster()
        }

        val tabsArr = root.getJSONArray("tabs")
        val tabs = (0 until tabsArr.length()).mapNotNull { tabsArr.optJSONObject(it)?.toTab() }

        val regionsArr = root.getJSONArray("regions")
        val regions = (0 until regionsArr.length()).mapNotNull { regionsArr.optJSONObject(it)?.toRegion() }

        val bossesArr = root.getJSONArray("bosses")
        val bosses = (0 until bossesArr.length()).mapNotNull { bossesArr.optJSONObject(it)?.toBoss() }

        val armoryObj = root.optJSONObject("armory") ?: JSONObject()
        val ordersObj = armoryObj.optJSONObject("orders")
        val orders = mutableMapOf<String, List<String>>()
        if (ordersObj != null) {
            for (kind in listOf("weapons", "shields", "armors", "talismans")) {
                orders[kind] = ordersObj.optJSONArray(kind)?.strings() ?: emptyList()
            }
        }
        val armory = Armory(
            weapons = armoryObj.toGearList("weapons"),
            shields = armoryObj.toGearList("shields"),
            armors = armoryObj.toGearList("armors"),
            talismans = armoryObj.toGearList("talismans"),
            orders = orders
        )
        return CompendiumData(meta, masters, tabs, regions, bosses, armory)
    }
}
