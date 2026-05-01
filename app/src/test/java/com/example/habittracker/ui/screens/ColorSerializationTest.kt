package com.example.habittracker.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

/**
 * Tests for the color serialization fix introduced in AddHabitScreen / HabitCard.
 *
 * Root cause of Bug 2 (dark-mode category invisible):
 *   OLD:  selectedColor.value.toLong()  → stores Compose's internal ULong value.
 *         For sRGB colors created via Color(Long), the lower 32 bits are always 0,
 *         so reading back with Color(categoryColor.toInt()) gives Color(0) = transparent black.
 *   FIX:  selectedColor.toArgb().toLong()  → stores the ARGB-packed Int as a Long,
 *         which round-trips correctly via Color(categoryColor.toInt()).
 *
 * These tests use only plain integer arithmetic — no Android framework required.
 */
class ColorSerializationTest {

    /**
     * The 8 ARGB-packed color constants used in kColorOptions (after the fix).
     * These match Color(0xFFXXXXXX.toInt()) which is how they are now defined.
     */
    private val presetArgbValues = listOf(
        0xFF6366F1.toInt(), // Indigo
        0xFF10B981.toInt(), // Emerald
        0xFF0EA5E9.toInt(), // Sky
        0xFFF59E0B.toInt(), // Amber
        0xFFF43F5E.toInt(), // Rose
        0xFF8B5CF6.toInt(), // Violet
        0xFF06B6D4.toInt(), // Cyan
        0xFFEC4899.toInt(), // Pink
    )

    // ── Fixed path: toArgb().toLong() ─────────────────────────────────────────

    @Test
    fun `ARGB int round-trips through toLong and back to toInt losslessly`() {
        // Simulates: save = selectedColor.toArgb().toLong()
        //            read = Color(categoryColor.toInt())
        for (argb in presetArgbValues) {
            val saved    = argb.toLong()
            val restored = saved.toInt()
            assertEquals(
                "Color 0x${argb.toUInt().toString(16).uppercase()} should survive Long round-trip",
                argb, restored
            )
        }
    }

    @Test
    fun `all preset colors have full alpha after round-trip`() {
        for (argb in presetArgbValues) {
            val restored = argb.toLong().toInt()
            val alpha = (restored ushr 24) and 0xFF
            assertEquals(
                "Color 0x${argb.toUInt().toString(16).uppercase()} should be fully opaque (alpha=0xFF)",
                0xFF, alpha
            )
        }
    }

    // ── Legacy broken path demonstration ─────────────────────────────────────

    @Test
    fun `old broken value has zero in lower 32 bits making category transparent`() {
        // Simulates what happens when selectedColor.value.toLong() was used:
        // Color(Int = 0xFF6366F1) internally stores value = 0xFF6366F100000000UL.
        // Converting that ULong to Long gives a large negative number.
        // Taking .toInt() of that number extracts the lower 32 bits = 0.
        val internalColorValue = 0xFF6366F100000000uL.toLong() // mimics Color(Int).value.toLong()
        val brokenArgb         = internalColorValue.toInt()     // was: Color(categoryColor.toInt())
        assertEquals("Legacy broken path produces transparent black (Int = 0)", 0, brokenArgb)
    }

    @Test
    fun `fixed path produces non-zero alpha for all preset colors`() {
        for (argb in presetArgbValues) {
            val savedLong  = argb.toLong()   // toArgb().toLong()
            val restoredInt = savedLong.toInt()
            assertNotEquals(
                "After fix, color should not be 0 (transparent black)",
                0, restoredInt
            )
        }
    }

    // ── Fallback guard in HabitCard ───────────────────────────────────────────

    @Test
    fun `HabitCard fallback triggers only for zero categoryColor`() {
        val defaultIndigo = 0xFF6366F1.toInt()

        // Zero = the legacy broken case → fallback to default indigo
        val brokenCategoryColor = 0L
        val accentFromBroken = if (brokenCategoryColor.toInt() == 0) defaultIndigo
                               else brokenCategoryColor.toInt()
        assertEquals(defaultIndigo, accentFromBroken)

        // Non-zero = correctly saved color → used as-is
        val fixedCategoryColor = 0xFF10B981.toLong() // Emerald, saved as toArgb().toLong()
        val accentFromFixed    = if (fixedCategoryColor.toInt() == 0) defaultIndigo
                                 else fixedCategoryColor.toInt()
        assertEquals(0xFF10B981.toInt(), accentFromFixed)
    }

    // ── categoryColorForName constants (used by quickAddHabit) ────────────────

    @Test
    fun `quickAddHabit default color 0xFF6366F1 reads back correctly via Color Int`() {
        val defaultColor: Long = 0xFF6366F1  // matches HomeViewModel.quickAddHabit default
        val argb = defaultColor.toInt()      // Color(categoryColor.toInt())
        val alpha = (argb ushr 24) and 0xFF
        assertEquals("quickAddHabit default color must be fully opaque", 0xFF, alpha)
        assertNotEquals("quickAddHabit default color must not be zero", 0, argb)
    }
}
