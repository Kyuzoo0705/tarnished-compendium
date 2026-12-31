package com.kyuzoo.tarnishedcompendium

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class DataIntegrityTest {
    private fun assetFile(): File {
        val candidates = listOf(
            File("src/main/assets/compendium.json"),
            File("app/src/main/assets/compendium.json"),
            File("android/app/src/main/assets/compendium.json")
        )
        return candidates.firstOrNull { it.exists() }
            ?: error("compendium.json not found from ${File(".").absolutePath}")
    }

    private fun root(): JSONObject = JSONObject(assetFile().readText())

    @Test
    fun everyBossHasDetailedDescriptionAndLore() {
        val data = root()
        val bosses = data.getJSONArray("bosses")
        val meta = data.getJSONObject("meta")
        assertEquals(358, bosses.length())
        assertEquals(358, meta.getInt("total"))
        for (i in 0 until bosses.length()) {
            val boss = bosses.getJSONObject(i)
            val name = boss.optString("name")
            val desc = boss.optString("loreDesc")
            val lore = boss.optString("lore")
            assertTrue("$name is missing a description", desc.length >= 100)
            assertTrue("$name is missing extended lore", lore.length >= 400)
        }
    }

    @Test
    fun talismansAreBundledOfflineWithRequiredFields() {
        val armory = root().getJSONObject("armory")
        val talismans = armory.getJSONArray("talismans")
        assertEquals(155, talismans.length())
        val orders = armory.getJSONObject("orders").getJSONArray("talismans")
        assertEquals(1, orders.length())
        val ids = mutableSetOf<String>()
        val names = mutableSetOf<String>()
        for (i in 0 until talismans.length()) {
            val item = talismans.getJSONObject(i)
            assertTrue(ids.add(item.getString("id")))
            assertTrue(names.add(item.getString("name")))
            assertTrue(item.optString("pass").isNotBlank())
            assertTrue(item.optString("loc").isNotBlank())
            assertEquals(0, item.optInt("dlc", 0).let { if (it == 0 || it == 1) 0 else 1 })
        }
    }
}
