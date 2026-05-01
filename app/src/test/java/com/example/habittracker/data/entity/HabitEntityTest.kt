package com.example.habittracker.data.entity

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests for [HabitEntity] data class.
 *
 * Covers:
 * - Default primary-key value (0 = auto-generate)
 * - Field assignment round-trip
 * - copy() semantics
 * - Structural equality
 */
class HabitEntityTest {

    private fun makeHabit(
        id: Long = 0L,
        title: String = "Drink Water",
        description: String = "8 glasses per day",
        category: String = "Health",
        targetDaysPerWeek: Int = 7,
        reminderTime: String = "08:00",
        categoryColor: Long = 0xFF6366F1L,
        timeOfDay: String = "MORNING",
        targetValue: Int = 8,
        unit: String = "glasses",
        triggerContext: String = ""
    ) = HabitEntity(
        id = id,
        title = title,
        description = description,
        category = category,
        targetDaysPerWeek = targetDaysPerWeek,
        reminderTime = reminderTime,
        categoryColor = categoryColor,
        timeOfDay = timeOfDay,
        targetValue = targetValue,
        unit = unit,
        triggerContext = triggerContext
    )

    // ── Default values ────────────────────────────────────────────────────────

    @Test
    fun `default id is zero indicating auto-generate`() {
        val habit = makeHabit()
        assertEquals(0L, habit.id)
    }

    @Test
    fun `all fields are set correctly`() {
        val habit = makeHabit(
            id = 42L,
            title = "Exercise",
            description = "30 min workout",
            category = "Fitness",
            targetDaysPerWeek = 5,
            reminderTime = "07:30",
            categoryColor = 0xFF10B981L,
            timeOfDay = "MORNING",
            targetValue = 30,
            unit = "minutes",
            triggerContext = "AFTER_RUN"
        )
        assertEquals(42L, habit.id)
        assertEquals("Exercise", habit.title)
        assertEquals("30 min workout", habit.description)
        assertEquals("Fitness", habit.category)
        assertEquals(5, habit.targetDaysPerWeek)
        assertEquals("07:30", habit.reminderTime)
        assertEquals(0xFF10B981L, habit.categoryColor)
        assertEquals("MORNING", habit.timeOfDay)
        assertEquals(30, habit.targetValue)
        assertEquals("minutes", habit.unit)
        assertEquals("AFTER_RUN", habit.triggerContext)
    }

    // ── Equality ──────────────────────────────────────────────────────────────

    @Test
    fun `two habits with identical fields are equal`() {
        val a = makeHabit(id = 1L, title = "Read")
        val b = makeHabit(id = 1L, title = "Read")
        assertEquals(a, b)
    }

    @Test
    fun `two habits with different ids are not equal`() {
        val a = makeHabit(id = 1L)
        val b = makeHabit(id = 2L)
        assertNotEquals(a, b)
    }

    @Test
    fun `two habits with different titles are not equal`() {
        val a = makeHabit(title = "Read")
        val b = makeHabit(title = "Run")
        assertNotEquals(a, b)
    }

    // ── copy() ────────────────────────────────────────────────────────────────

    @Test
    fun `copy changes only specified fields`() {
        val original = makeHabit(id = 1L, title = "Meditate", targetValue = 10)
        val updated  = original.copy(targetValue = 20)
        assertEquals(1L, updated.id)
        assertEquals("Meditate", updated.title)
        assertEquals(20, updated.targetValue)
    }

    // ── Business-logic invariants ─────────────────────────────────────────────

    @Test
    fun `targetDaysPerWeek is in valid range 0 to 7`() {
        for (days in 0..7) {
            val habit = makeHabit(targetDaysPerWeek = days)
            assertTrue("Expected 0..7, got ${habit.targetDaysPerWeek}",
                habit.targetDaysPerWeek in 0..7)
        }
    }

    @Test
    fun `timeOfDay accepts all valid slot names`() {
        val validSlots = listOf("MORNING", "AFTERNOON", "EVENING", "ANYTIME")
        for (slot in validSlots) {
            val habit = makeHabit(timeOfDay = slot)
            assertEquals(slot, habit.timeOfDay)
        }
    }

    @Test
    fun `empty reminderTime represents no reminder`() {
        val habit = makeHabit(reminderTime = "")
        assertTrue(habit.reminderTime.isEmpty())
    }

    @Test
    fun `empty triggerContext represents no trigger`() {
        val habit = makeHabit(triggerContext = "")
        assertTrue(habit.triggerContext.isEmpty())
    }
}
