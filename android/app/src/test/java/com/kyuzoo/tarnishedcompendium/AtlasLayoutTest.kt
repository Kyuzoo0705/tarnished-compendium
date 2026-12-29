package com.kyuzoo.tarnishedcompendium

import com.kyuzoo.tarnishedcompendium.domain.AtlasLayout
import kotlin.math.hypot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AtlasLayoutTest {
    @Test
    fun mapsCropCoordinatesToPercentages() {
        val positions = AtlasLayout.pinPositions(
            points = mapOf("r001" to (200.0 to 300.0)),
            crop = listOf(100.0, 200.0, 300.0, 400.0)
        )
        val (u, v) = positions.getValue("r001")
        assertEquals(50f, u, 0.001f)
        assertEquals(50f, v, 0.001f)
    }

    @Test
    fun clampsToBoundsAndSeparatesOverlappingPins() {
        val positions = AtlasLayout.pinPositions(
            points = mapOf(
                "a" to (50.0 to 50.0),
                "b" to (50.0 to 50.0),
                "c" to (150.0 to -20.0),
                "d" to (-40.0 to 130.0)
            ),
            crop = listOf(0.0, 0.0, 100.0, 100.0)
        )
        assertEquals(4, positions.size)
        positions.values.forEach { (u, v) ->
            assertTrue("u=$u", u in AtlasLayout.MIN_U..AtlasLayout.MAX_U)
            assertTrue("v=$v", v in AtlasLayout.MIN_V..AtlasLayout.MAX_V)
        }
        val (au, av) = positions.getValue("a")
        val (bu, bv) = positions.getValue("b")
        assertTrue("distance=${hypot(au - bu, av - bv)}", hypot(au - bu, av - bv) >= 3.0f)
        assertEquals(92f, positions.getValue("c").first, 0.001f)
        assertEquals(10f, positions.getValue("c").second, 0.001f)
        assertEquals(8f, positions.getValue("d").first, 0.001f)
        assertEquals(90f, positions.getValue("d").second, 0.001f)
    }

    @Test
    fun mapsWholeMapCoordinatesToPercentagesAndClamps() {
        val positions = AtlasLayout.wholeMapPositions(
            points = mapOf(
                "center" to (500.0 to 250.0),
                "corner" to (0.0 to 500.0),
                "outside" to (1200.0 to -50.0)
            ),
            masterWidth = 1000,
            masterHeight = 500
        )
        assertEquals(50f, positions.getValue("center").first, 0.001f)
        assertEquals(50f, positions.getValue("center").second, 0.001f)
        assertEquals(2f, positions.getValue("corner").first, 0.001f)
        assertEquals(98f, positions.getValue("corner").second, 0.001f)
        assertEquals(98f, positions.getValue("outside").first, 0.001f)
        assertEquals(2f, positions.getValue("outside").second, 0.001f)
        assertTrue(AtlasLayout.wholeMapPositions(emptyMap(), 1000, 500).isEmpty())
        assertTrue(AtlasLayout.wholeMapPositions(mapOf("a" to (1.0 to 1.0)), 0, 500).isEmpty())
    }

    @Test
    fun isDeterministicAndHandlesInvalidInput() {
        val points = mapOf(
            "x" to (2820.0 to 6810.0),
            "y" to (2825.0 to 6812.0),
            "z" to (3500.0 to 7000.0)
        )
        val crop = listOf(1520.0, 5885.0, 5961.0, 9216.0)
        assertEquals(
            AtlasLayout.pinPositions(points, crop),
            AtlasLayout.pinPositions(points, crop)
        )
        assertTrue(AtlasLayout.pinPositions(emptyMap(), crop).isEmpty())
        assertTrue(AtlasLayout.pinPositions(points, listOf(1.0, 2.0)).isEmpty())
        assertTrue(AtlasLayout.pinPositions(points, listOf(5.0, 5.0, 5.0, 5.0)).isEmpty())
    }
}
