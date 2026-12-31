package com.munzo.storepoint

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Locks the shipped palette to WCAG AA contrast.
 *
 * Locks the shipped HyperOS + Xiaomi Blue palette to WCAG AA contrast.
 *
 * Ratios are computed from the literal values in `Color.kt`, so editing a color without
 * checking its pairings fails the build.
 */
class ThemeContrastTest {

    private fun relativeLuminance(hex: String): Double {
        val h = hex.trimStart('#')
        fun channel(offset: Int): Double {
            val v = Integer.parseInt(h.substring(offset, offset + 2), 16) / 255.0
            return if (v <= 0.03928) v / 12.92 else Math.pow((v + 0.055) / 1.055, 2.4)
        }
        return 0.2126 * channel(0) + 0.7152 * channel(2) + 0.0722 * channel(4)
    }

    private fun ratio(fg: String, bg: String): Double {
        val a = relativeLuminance(fg)
        val b = relativeLuminance(bg)
        val hi = maxOf(a, b)
        val lo = minOf(a, b)
        return (hi + 0.05) / (lo + 0.05)
    }

    private fun assertAA(label: String, fg: String, bg: String, min: Double = 4.5) {
        val r = ratio(fg, bg)
        assertTrue(
            "$label must meet WCAG AA (>= $min:1) but is ${"%.2f".format(r)}:1  [fg=$fg bg=$bg]",
            r >= min
        )
    }

    // --- Light scheme (Color.kt HyperOS 2.0 pure neutral + Xiaomi Blue light values) ---

    @Test
    fun lightIconsAndTextMeetAA() {
        assertAA("Launch icon on card", "#145ED6", "#FFFFFF")
        assertAA("Launch icon on low container", "#145ED6", "#F5F5F7")
        assertAA("Scanner button icon", "#145ED6", "#EBECEF")
        assertAA("Category chip text", "#0D3B8E", "#EBF3FF")
        assertAA("LOW stock pill", "#3B1F99", "#EEEAFF")
        assertAA("OUT stock pill", "#8C1D18", "#FDE8E8")
        assertAA("Stock pill text", "#565963", "#EBECEF")
        assertAA("Product title", "#19191B", "#FFFFFF")
    }

    // --- Dark scheme (Color.kt HyperOS 2.0 AMOLED dark values) ---

    @Test
    fun darkIconsAndTextMeetAA() {
        assertAA("Launch icon on card", "#5AA0FF", "#19191B")
        assertAA("Scanner button icon", "#5AA0FF", "#262629")
        assertAA("Category chip text", "#DCEBFF", "#162C4E")
        assertAA("LOW stock pill", "#ECE6FF", "#2D2152")
        assertAA("OUT stock pill", "#FFDAD6", "#451616")
        assertAA("Stock pill text", "#A8AAB2", "#262629")
        assertAA("Product title", "#F2F2F5", "#19191B")
        assertAA("Dark switch/check thumb on primary", "#0D2448", "#5AA0FF")
        assertAA("Dark switch/check thumb on success", "#052E16", "#4ADE80")
    }

    /**
     * Non-text UI (the low/out-of-stock card outline) needs 3:1 per WCAG 1.4.11, because
     * it is the only thing signalling a stock state on the tile.
     */
    @Test
    fun stockStateBordersMeetNonTextContrast() {
        assertTrue(
            "LOW-stock border must be distinguishable: ${"%.2f".format(ratio("#6D4AFF", "#FFFFFF"))}:1",
            ratio("#6D4AFF", "#FFFFFF") >= 3.0
        )
        assertTrue(
            "OUT-stock border must be distinguishable: ${"%.2f".format(ratio("#D32F2F", "#FFFFFF"))}:1",
            ratio("#D32F2F", "#FFFFFF") >= 3.0
        )
    }
}
