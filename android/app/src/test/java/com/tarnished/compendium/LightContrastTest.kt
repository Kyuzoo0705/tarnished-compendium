package com.tarnished.compendium

import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

class LightContrastTest {
    private fun linear(channel: Int): Double {
        val c = channel / 255.0
        return if (c <= 0.03928) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
    }

    private fun luminance(rgb: Int): Double =
        0.2126 * linear((rgb shr 16) and 0xFF) +
            0.7152 * linear((rgb shr 8) and 0xFF) +
            0.0722 * linear(rgb and 0xFF)

    private fun contrast(fg: Int, bg: Int): Double {
        val a = luminance(fg)
        val b = luminance(bg)
        return (max(a, b) + 0.05) / (min(a, b) + 0.05)
    }

    @Test
    fun lightPaletteTextMeetsContrast() {
        val ink = 0xF8F0E2
        val panel = 0xFFFBF3
        val pairs = listOf(
            "bone on ink" to (0x241B12 to ink),
            "bone on panel" to (0x241B12 to panel),
            "parch on panel" to (0x392B1E to panel),
            "boneDim on panel" to (0x463828 to panel),
            "ash on panel" to (0x6A5944 to panel),
            "ashDim on panel" to (0x7D6B55 to panel),
            "gold on panel" to (0x7A5518 to panel),
            "goldHi on panel" to (0x583A08 to panel),
            "goldHi on goldSoft" to (0x583A08 to 0xF3E3C4),
            "crimsonInk on panel" to (0x7A1F18 to panel),
            "crimsonInk on crimsonSoft" to (0x7A1F18 to 0xF6DFDA),
            "dlcInk on dlcSoft" to (0x7A1F18 to 0xF6DFDA),
            "sageInk on sageSoft" to (0x365326 to 0xE3EDD8),
            "goldInk on gold" to (0xFFF9EC to 0x7A5518)
        )
        pairs.forEach { (name, colors) ->
            val ratio = contrast(colors.first, colors.second)
            assertTrue("$name contrast $ratio below 4.5", ratio >= 4.5)
        }
    }

    @Test
    fun mediaTokensStayReadableOnDarkArtwork() {
        val scrim = 0x080605
        val pairs = listOf(
            "OnMedia on scrim" to (0xF6ECD8 to scrim),
            "OnMediaDim on scrim" to (0xD9CCBB to scrim),
            "MediaGold on scrim" to (0xD8B46B to scrim),
            "MediaCrimson on scrim" to (0xF0A79E to scrim)
        )
        pairs.forEach { (name, colors) ->
            val ratio = contrast(colors.first, colors.second)
            assertTrue("$name contrast $ratio below 4.5", ratio >= 4.5)
        }
    }
}
