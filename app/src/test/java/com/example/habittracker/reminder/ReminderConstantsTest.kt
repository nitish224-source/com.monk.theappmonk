package com.example.habittracker.reminder

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests for [ReminderConstants].
 *
 * Verifies that all action strings and extra keys are non-empty, correctly
 * namespaced under the app's package, and unique from each other.
 * These invariants are relied on by ReminderReceiver, MarkCompleteReceiver,
 * and PendingIntent construction in AlarmScheduler / NotificationHelper.
 */
class ReminderConstantsTest {

    @Test
    fun `CHANNEL_ID is non-empty`() {
        assertTrue(ReminderConstants.CHANNEL_ID.isNotBlank())
    }

    @Test
    fun `ACTION_REMINDER is non-empty`() {
        assertTrue(ReminderConstants.ACTION_REMINDER.isNotBlank())
    }

    @Test
    fun `ACTION_MARK_COMPLETE is non-empty`() {
        assertTrue(ReminderConstants.ACTION_MARK_COMPLETE.isNotBlank())
    }

    @Test
    fun `EXTRA_HABIT_ID is non-empty`() {
        assertTrue(ReminderConstants.EXTRA_HABIT_ID.isNotBlank())
    }

    @Test
    fun `EXTRA_HABIT_TITLE is non-empty`() {
        assertTrue(ReminderConstants.EXTRA_HABIT_TITLE.isNotBlank())
    }

    @Test
    fun `ACTION_REMINDER and ACTION_MARK_COMPLETE are distinct`() {
        assertFalse(
            "Two distinct actions must not share the same string",
            ReminderConstants.ACTION_REMINDER == ReminderConstants.ACTION_MARK_COMPLETE
        )
    }

    @Test
    fun `EXTRA_HABIT_ID and EXTRA_HABIT_TITLE are distinct`() {
        assertFalse(
            "Two distinct extras must not share the same key",
            ReminderConstants.EXTRA_HABIT_ID == ReminderConstants.EXTRA_HABIT_TITLE
        )
    }

    @Test
    fun `action strings are scoped to the app package`() {
        val appPackage = "com.example.habittracker"
        assertTrue(
            "ACTION_REMINDER should start with app package",
            ReminderConstants.ACTION_REMINDER.startsWith(appPackage)
        )
        assertTrue(
            "ACTION_MARK_COMPLETE should start with app package",
            ReminderConstants.ACTION_MARK_COMPLETE.startsWith(appPackage)
        )
    }

    @Test
    fun `CHANNEL_ID does not contain whitespace`() {
        assertFalse(
            "Channel ID must not contain spaces (system notification channel)",
            ReminderConstants.CHANNEL_ID.any { it.isWhitespace() }
        )
    }

    @Test
    fun `notificationId stays non-negative for large habit ids`() {
        val largeId = Long.MAX_VALUE
        assertTrue(largeId.notificationId() >= 0)
    }

    @Test
    fun `notificationId is stable for same habit id`() {
        val id = 1234567890123L
        assertTrue(id.notificationId() == id.notificationId())
    }
}
