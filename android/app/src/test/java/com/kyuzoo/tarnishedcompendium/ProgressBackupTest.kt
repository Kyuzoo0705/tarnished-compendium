package com.kyuzoo.tarnishedcompendium

import com.kyuzoo.tarnishedcompendium.data.ProgressBackup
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
}
