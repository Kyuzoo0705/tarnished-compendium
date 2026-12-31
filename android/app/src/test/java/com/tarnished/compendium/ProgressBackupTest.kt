package com.tarnished.compendium

import com.tarnished.compendium.data.ArmoryLoadout
import com.tarnished.compendium.data.ProgressBackup
import com.tarnished.compendium.domain.HuntEvent
import com.tarnished.compendium.domain.HuntHistory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressBackupTest {
    private val ids = setOf("r001", "r002")

    @Test
    fun roundTripPreservesKnownProgressAndSettings() {
        val json = ProgressBackup.encode(
            killed = setOf("r002"),
            deaths = mapOf("r001" to 7, "r002" to 0),
            navStyle = "Rail",
            animations = false,
            haptics = true,
            hideSlain = true,
            pageSize = 48
        )
        val decoded = ProgressBackup.decode(json, ids).getOrThrow()
        assertEquals(setOf("r002"), decoded.killed)
        assertEquals(mapOf("r001" to 7), decoded.deaths)
        assertEquals("Rail", decoded.settings.navStyle)
        assertEquals(false, decoded.settings.animations)
        assertEquals(true, decoded.settings.haptics)
        assertEquals(true, decoded.settings.hideSlain)
        assertEquals(48, decoded.settings.pageSize)
    }

    @Test
    fun decodeIgnoresUnknownBossIdsAndInvalidPageSize() {
        val json = """
            {
              "app": "tarnished-compendium",
              "version": 1,
              "killed": ["r001", "ghost", 12],
              "deaths": {"r001": 3, "ghost": 99, "r002": -4, "bad": "x"},
              "settings": {"navStyle": "Dock", "pageSize": 7}
            }
        """.trimIndent()
        val decoded = ProgressBackup.decode(json, ids).getOrThrow()
        assertEquals(setOf("r001"), decoded.killed)
        assertEquals(mapOf("r001" to 3), decoded.deaths)
        assertEquals("Dock", decoded.settings.navStyle)
        assertNull(decoded.settings.pageSize)
    }

    @Test
    fun decodeRejectsMalformedOrForeignBackups() {
        assertTrue(ProgressBackup.decode("", ids).isFailure)
        assertTrue(ProgressBackup.decode("not json", ids).isFailure)
        assertTrue(ProgressBackup.decode("""{"app":"other","killed":[]}""", ids).isFailure)
        assertTrue(
            ProgressBackup.decode(
                """{"app":"tarnished-compendium","version":99,"killed":[]}""",
                ids
            ).isFailure
        )
        assertTrue(
            ProgressBackup.decode("""{"app":"tarnished-compendium","version":1}""", ids).isFailure
        )
        assertTrue(
            ProgressBackup.decode(
                """{"app":"tarnished-compendium","version":1,"killed":"nope"}""",
                ids
            ).isFailure
        )
    }

    @Test
    fun roundTripPreservesVersionTwoSettings() {
        val json = ProgressBackup.encode(
            killed = setOf("r001"),
            deaths = mapOf("r001" to 2),
            foesView = "gallery",
            armView = "grid",
            wallpaper = "erdtree",
            startTab = "Hunt",
            keepAwake = true,
            deathAlerts = false,
            themeMode = "light",
            uiScale = 115,
            density = "compact",
            layoutFoes = "tablet",
            layoutAtlas = "small",
            layoutArmory = "auto",
            layoutHunt = "tablet"
        )
        val decoded = ProgressBackup.decode(json, ids).getOrThrow()
        assertEquals("gallery", decoded.settings.foesView)
        assertEquals("grid", decoded.settings.armView)
        assertEquals("erdtree", decoded.settings.wallpaper)
        assertEquals("Hunt", decoded.settings.startTab)
        assertEquals(true, decoded.settings.keepAwake)
        assertEquals(false, decoded.settings.deathAlerts)
        assertEquals("light", decoded.settings.themeMode)
        assertEquals(115, decoded.settings.uiScale)
        assertEquals("compact", decoded.settings.density)
        assertEquals("tablet", decoded.settings.layoutFoes)
        assertEquals("small", decoded.settings.layoutAtlas)
        assertEquals("auto", decoded.settings.layoutArmory)
        assertEquals("tablet", decoded.settings.layoutHunt)
    }

    @Test
    fun decodeValidatesAppearanceAndLayoutSettings() {
        val json = """
            {
              "app": "tarnished-compendium",
              "version": 2,
              "killed": [],
              "settings": {
                "themeMode": "neon",
                "uiScale": 99,
                "density": "roomy",
                "layoutFoes": "phone",
                "layoutAtlas": "tablet",
                "layoutHunt": "small"
              }
            }
        """.trimIndent()
        val decoded = ProgressBackup.decode(json, ids).getOrThrow()
        assertNull(decoded.settings.themeMode)
        assertNull(decoded.settings.uiScale)
        assertNull(decoded.settings.density)
        assertNull(decoded.settings.layoutFoes)
        assertEquals("tablet", decoded.settings.layoutAtlas)
        assertEquals("small", decoded.settings.layoutHunt)
    }

    @Test
    fun decodeValidatesVersionTwoSettings() {
        val json = """
            {
              "app": "tarnished-compendium",
              "version": 2,
              "killed": [],
              "settings": {
                "foesView": "grid",
                "armView": "gallery",
                "wallpaper": "custom",
                "startTab": "atlas",
                "keepAwake": "yes"
              }
            }
        """.trimIndent()
        val decoded = ProgressBackup.decode(json, ids).getOrThrow()
        assertNull(decoded.settings.foesView)
        assertNull(decoded.settings.armView)
        assertNull(decoded.settings.wallpaper)
        assertEquals("Atlas", decoded.settings.startTab)
        assertNull(decoded.settings.keepAwake)
    }

    @Test
    fun encodeAndDecodeKeepOtherCauseDeaths() {
        val json = ProgressBackup.encode(
            killed = emptySet(),
            deaths = mapOf("other" to 4, "ghost" to 2)
        )
        val decoded = ProgressBackup.decode(json, ids).getOrThrow()
        assertEquals(mapOf("other" to 4), decoded.deaths)
        val fromWeb = ProgressBackup.decode(
            """{"app":"tarnished-compendium","version":2,"killed":[],"deaths":{"other":3,"ghost":9}}""",
            ids
        ).getOrThrow()
        assertEquals(mapOf("other" to 3), fromWeb.deaths)
    }

    @Test
    fun decodeAllowsExplicitEmptyProgress() {
        val decoded = ProgressBackup.decode(
            """{"app":"tarnished-compendium","version":1,"killed":[],"deaths":{}}""",
            ids
        ).getOrThrow()
        assertTrue(decoded.killed.isEmpty())
        assertTrue(decoded.deaths.isEmpty())
    }

    @Test
    fun roundTripPreservesVersionThreeFields() {
        val events = listOf(
            HuntEvent(at = 1000L, kind = HuntHistory.KIND_KILL, bossId = "r001"),
            HuntEvent(at = 2000L, kind = HuntHistory.KIND_DEATH, bossId = "r001", delta = 2),
            HuntEvent(at = 3000L, kind = HuntHistory.KIND_DEATH, bossId = "other", delta = 1)
        )
        val json = ProgressBackup.encode(
            killed = setOf("r001"),
            deaths = mapOf("r001" to 2),
            transitionPreset = "Custom",
            transitionDurationMs = 420,
            transitionDistanceDp = 64,
            transitionFade = false,
            frameRate = "120",
            huntEvents = events,
            favourites = setOf("w1"),
            loadouts = listOf(ArmoryLoadout("l1", "Boss run", listOf("w1", "w2")))
        )
        assertEquals(3, org.json.JSONObject(json).getInt("version"))
        val decoded = ProgressBackup.decode(json, ids).getOrThrow()
        assertEquals("Custom", decoded.settings.transitionPreset)
        assertEquals(420, decoded.settings.transitionDurationMs)
        assertEquals(64, decoded.settings.transitionDistanceDp)
        assertEquals(false, decoded.settings.transitionFade)
        assertEquals("120", decoded.settings.frameRate)
        assertEquals(events, decoded.huntEvents)
        assertEquals(setOf("w1"), decoded.favourites)
        assertEquals(1, decoded.loadouts.size)
        assertEquals("Boss run", decoded.loadouts.single().name)
        assertEquals(listOf("w1", "w2"), decoded.loadouts.single().itemIds)
    }

    @Test
    fun decodeValidatesVersionThreeFields() {
        val json = """
            {
              "app":"tarnished-compendium",
              "version":3,
              "killed":[],
              "settings":{
                "wallpaper":"grace",
                "transitionPreset":"Warp",
                "transitionDurationMs":9999,
                "transitionDistanceDp":-1,
                "frameRate":"144"
              },
              "huntEvents":[
                {"at":1000,"kind":"kill","bossId":"r001"},
                {"at":1001,"kind":"kill","bossId":"ghost"},
                {"at":1002,"kind":"dance","bossId":"r001"},
                {"at":0,"kind":"death","bossId":null}
              ],
              "favourites":["w1", 4, ""],
              "loadouts":[{"id":"l1","name":"Set","items":["w1","w2",3]}]
            }
        """.trimIndent()
        val decoded = ProgressBackup.decode(json, ids).getOrThrow()
        assertEquals("grace", decoded.settings.wallpaper)
        assertNull(decoded.settings.transitionPreset)
        assertNull(decoded.settings.transitionDurationMs)
        assertNull(decoded.settings.transitionDistanceDp)
        assertNull(decoded.settings.frameRate)
        assertEquals(1, decoded.huntEvents.size)
        assertEquals("r001", decoded.huntEvents.single().bossId)
        assertEquals(setOf("w1"), decoded.favourites)
        assertEquals(listOf("w1", "w2"), decoded.loadouts.single().itemIds)
    }

    @Test
    fun decodeAcceptsLegacyDefaultWallpaperId() {
        val decoded = ProgressBackup.decode(
            """{"app":"tarnished-compendium","version":2,"killed":[],"settings":{"wallpaper":"default"}}""",
            ids
        ).getOrThrow()
        assertEquals("default", decoded.settings.wallpaper)
    }
}
