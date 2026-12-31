package com.tarnished.compendium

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
    fun armoryBundlesEveryMaxrollKind() {
        val armory = root().getJSONObject("armory")
        val expected = linkedMapOf(
            "weapons" to 474,
            "shields" to 81,
            "armors" to 740,
            "talismans" to 155,
            "ashes" to 257,
            "spells" to 206,
            "goods" to 902,
            "spirits" to 84,
            "runes" to 6,
            "classes" to 12
        )
        val orders = armory.getJSONObject("orders")
        val ids = mutableSetOf<String>()
        var total = 0
        expected.forEach { (kind, count) ->
            val items = armory.getJSONArray(kind)
            assertEquals(kind, count, items.length())
            total += count
            val order = orders.getJSONArray(kind)
            assertTrue("$kind has no categories", order.length() > 0)
            val categories = (0 until order.length()).map { order.getString(it) }.toSet()
            for (i in 0 until items.length()) {
                val item = items.getJSONObject(i)
                val name = item.getString("name")
                assertTrue("$kind/$name duplicate id", ids.add(item.getString("id")))
                assertTrue("$kind/$name has no category", item.optString("cat").isNotBlank())
                assertTrue("$kind/$name category missing from orders", item.getString("cat") in categories)
                assertTrue("$kind/$name has no description", item.optString("desc").isNotBlank())
                assertTrue("$kind/$name has no description length", item.optString("desc").length >= 10 || kind == "classes")
                assertTrue("$kind/$name has no facts", item.optJSONArray("facts") != null)
                assertTrue("$kind/$name dlc flag", item.optInt("dlc", 0) in 0..1)
            }
        }
        assertEquals(2917, total)
    }

    @Test
    fun everyArmoryItemHasBundledIconAsset() {
        val armory = root().getJSONObject("armory")
        val assets = assetFile().parentFile
        val kinds = listOf(
            "weapons", "shields", "armors", "talismans", "ashes",
            "spells", "goods", "spirits", "runes", "classes"
        )
        for (kind in kinds) {
            val items = armory.getJSONArray(kind)
            for (i in 0 until items.length()) {
                val item = items.getJSONObject(i)
                val name = item.optString("name")
                val icon = item.optString("icon")
                assertTrue("$kind/$name missing icon field", icon.isNotBlank())
                assertTrue("$kind/$name missing icon asset $icon", File(assets, icon).isFile)
                assertTrue("$kind/$name still uses fallback icon $icon", !icon.contains("fallback_"))
            }
        }
    }

    @Test
    fun bundledWallpaperAndFontsExist() {
        val assets = assetFile().parentFile
        assertTrue(File(assets, "wallpapers/grace.webp").isFile)
        val resFonts = File(assets.parentFile, "res/font")
        assertTrue(File(resFonts, "imfell_regular.ttf").isFile)
        assertTrue(File(resFonts, "imfell_italic.ttf").isFile)
    }

    @Test
    fun talismansAreBundledOfflineWithRequiredFields() {
        val armory = root().getJSONObject("armory")
        val talismans = armory.getJSONArray("talismans")
        assertEquals(155, talismans.length())
        val orders = armory.getJSONObject("orders").getJSONArray("talismans")
        assertEquals(1, orders.length())
        for (i in 0 until talismans.length()) {
            val item = talismans.getJSONObject(i)
            assertTrue(item.optString("pass").isNotBlank())
            assertTrue(item.optString("loc").isNotBlank())
            assertEquals(0, item.optInt("dlc", 0).let { if (it == 0 || it == 1) 0 else 1 })
        }
    }
}
