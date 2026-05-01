package com.example.habittracker.data.entity

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests for [HabitLogEntity] data class.
 *
 * Covers:
 * - Default primary-key and progressValue values
 * - Field assignment round-trip
 * - Completion flag semantics
 * - copy() semantics for optimistic UI updates
 */
class HabitLogEntityTest {

    private val todayMillis = System.currentTimeMillis()

    private fun makeLog(
        id: Long = 0L,
        habitId: Long = 1L,
        date: Long = todayMillis,
        isCompleted: Boolean = false,
        progressValue: Int = 0
    ) = HabitLogEntity(
        id            = id,
        habitId       = habitId,
        date          = date,
        isCompleted   = isCompleted,
        progressValue = progressValue
    )

    // ── Defaults ──────────────────────────────────────────────────────────────

    @Test
    fun `default id is zero indicating auto-generate`() {
        val log = makeLog()
        assertEquals(0L, log.id)
    }

    @Test
    fun `default progressValue is zero`() {
        val log = makeLog()
        assertEquals(0, log.progressValue)
    }

    @Test
    fun `default isCompleted is false`() {
        val log = makeLog()
        assertFalse(log.isCompleted)
    }

    // ── Field assignment ──────────────────────────────────────────────────────

    @Test
    fun `all fields are set correctly`() {
        val log = makeLog(
            id            = 7L,
            habitId       = 3L,
            date          = 1_700_000_000_000L,
            isCompleted   = true,
            progressValue = 5
        )
        assertEquals(7L, log.id)
        assertEquals(3L, log.habitId)
        assertEquals(1_700_000_000_000L, log.date)
        assertTrue(log.isCompleted)
        assertEquals(5, log.progressValue)
    }

    // ── Equality ──────────────────────────────────────────────────────────────

    @Test
    fun `two logs with identical fields are equal`() {
        val a = makeLog(id = 1L, habitId = 2L, date = todayMillis, isCompleted = true)
        val b = makeLog(id = 1L, habitId = 2L, date = todayMillis, isCompleted = true)
        assertEquals(a, b)
    }

    @Test
    fun `two logs with different ids are not equal`() {
        val a = makeLog(id = 1L)
        val b = makeLog(id = 2L)
        assertNotEquals(a, b)
    }

    @Test
    fun `two logs with different completion status are not equal`() {
        val incomplete = makeLog(isCompleted = false)
        val complete   = makeLog(isCompleted = true)
        assertNotEquals(incomplete, complete)
    }

    // ── copy() for optimistic UI updates ──────────────────────────────────────

    @Test
    fun `copy isCompleted true marks habit done without changing other fields`() {
        val original = makeLog(id = 5L, habitId = 2L, progressValue = 3)
        val updated  = original.copy(isCompleted = true)
        assertEquals(5L, updated.id)
        assertEquals(2L, updated.habitId)
        assertEquals(3,  updated.progressValue)
        assertTrue(updated.isCompleted)
    }

    @Test
    fun `copy progressValue increments correctly`() {
        val log      = makeLog(progressValue = 4)
        val updated  = log.copy(progressValue = log.progressValue + 1)
        assertEquals(5, updated.progressValue)
    }

    // ── Edge cases ────────────────────────────────────────────────────────────

    @Test
    fun `zero progressValue with isCompleted true is valid (boolean-only habit)`() {
        val log = makeLog(isCompleted = true, progressValue = 0)
        assertTrue(log.isCompleted)
        assertEquals(0, log.progressValue)
    }

    @Test
    fun `large progressValue is stored without overflow`() {
        val large = Int.MAX_VALUE
        val log   = makeLog(progressValue = large)
        assertEquals(large, log.progressValue)
    }
}
