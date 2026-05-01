package com.example.habittracker.reminder

import android.Manifest
import android.content.Context
import android.content.Intent
import android.app.NotificationManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationManagerCompat
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.MediumTest
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import com.example.habittracker.R
import com.example.habittracker.data.dao.HabitDao
import com.example.habittracker.data.db.DatabaseProvider
import com.example.habittracker.data.entity.HabitEntity
import com.example.habittracker.data.entity.HabitLogEntity
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.ZoneId
import java.util.regex.Pattern

@MediumTest
@RunWith(AndroidJUnit4::class)
class NotificationActionEndToEndTest {

    private lateinit var context: Context
    private lateinit var dao: HabitDao
    private lateinit var device: UiDevice
    private val createdHabitIds = mutableListOf<Long>()

    @Before
    fun setUp() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        context = instrumentation.targetContext
        device = UiDevice.getInstance(instrumentation)
        dao = DatabaseProvider.get(context).habitDao()
    }

    @After
    fun tearDown() = runBlocking {
        NotificationManagerCompat.from(context).cancelAll()
        createdHabitIds.forEach { habitId ->
            dao.deleteLogsForHabit(habitId)
            dao.deleteHabitById(habitId)
        }
        DatabaseProvider.resetForTests()
    }

    @Test
    fun tappingNotificationAction_marksHabitComplete_endToEnd() = runBlocking {
        ensureNotificationPermissionGranted()
        NotificationManagerCompat.from(context).cancelAll()

        val habitTitle = "E2E Notification ${System.currentTimeMillis()}"
        val habitId = createTestHabit(habitTitle)
        val today = todayStartMillis()

        // Trigger receiver through the framework so goAsync()/PendingResult is valid.
        context.sendBroadcast(
            Intent(context, ReminderReceiver::class.java).apply {
                action = ReminderConstants.ACTION_REMINDER
                putExtra(ReminderConstants.EXTRA_HABIT_ID, habitId)
                putExtra(ReminderConstants.EXTRA_HABIT_TITLE, habitTitle)
            }
        )

        val actionLabel = context.getString(R.string.notification_action_complete)
        tapNotificationActionFromSystemUi(habitId, habitTitle, actionLabel)

        val log = awaitCompletedLog(habitId, today, timeoutMs = 15_000)
        assertNotNull("Tapping notification action should create/update today's log", log)
        assertTrue("Habit log should be marked completed", log!!.isCompleted)
    }

    private suspend fun tapNotificationActionFromSystemUi(
        habitId: Long,
        habitTitle: String,
        actionLabel: String
    ) {
        val notification = awaitNotification(habitId.notificationId())
        assertNotNull("Expected reminder notification to be posted", notification)

        device.pressHome()
        val actionRegex = Pattern.compile("(?i).*${Pattern.quote(actionLabel)}.*")
        val titleRegex = Pattern.compile("(?i).*${Pattern.quote(habitTitle)}.*")

        repeat(3) { attempt ->
            device.openNotification()

            val actionButton = device.wait(Until.findObject(By.text(actionRegex)), 6_000)
            if (actionButton != null) {
                Log.d("NotificationActionE2E", "Clicking action button on attempt=${attempt + 1}")
                actionButton.click()
                device.waitForIdle()
                return
            }

            // Some builds collapse actions by default; click the habit row to expand.
            val row = device.wait(Until.findObject(By.text(titleRegex)), 1_500)
            row?.click()

            val expandedActionButton = device.wait(Until.findObject(By.text(actionRegex)), 3_000)
            if (expandedActionButton != null) {
                Log.d("NotificationActionE2E", "Clicking expanded action button on attempt=${attempt + 1}")
                expandedActionButton.click()
                device.waitForIdle()
                return
            }

            Log.d("NotificationActionE2E", "Action button not visible on attempt=${attempt + 1}")
            device.pressBack()
        }

        val active = context
            .getSystemService(NotificationManager::class.java)
            .activeNotifications
            .joinToString { "#${it.id}:${it.notification.extras?.getCharSequence("android.title")}" }
        assertTrue(
            "Expected notification action '$actionLabel' to be visible in shade. Active notifications: $active",
            false
        )
    }

    private suspend fun awaitNotification(
        notificationId: Int,
        timeoutMs: Long = 10_000,
        pollMs: Long = 200
    ): android.service.notification.StatusBarNotification? {
        val manager = context.getSystemService(NotificationManager::class.java)
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            val match = manager.activeNotifications.firstOrNull { it.id == notificationId }
            if (match != null) return match
            delay(pollMs)
        }
        return manager.activeNotifications.firstOrNull { it.id == notificationId }
    }

    private suspend fun awaitCompletedLog(
        habitId: Long,
        todayStartMillis: Long,
        timeoutMs: Long = 7_000,
        pollMs: Long = 100
    ): HabitLogEntity? {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            val log = dao.getLatestHabitLogForDate(habitId, todayStartMillis)
            if (log?.isCompleted == true) return log
            delay(pollMs)
        }
        return dao.getLatestHabitLogForDate(habitId, todayStartMillis)
    }

    private suspend fun createTestHabit(title: String): Long {
        val habitId = dao.insertHabit(
            HabitEntity(
                title = title,
                description = "",
                category = "Testing",
                targetDaysPerWeek = 7,
                reminderTime = "08:00",
                categoryColor = 0xFF6366F1L,
                timeOfDay = "ANYTIME",
                targetValue = 1,
                unit = "times",
                triggerContext = ""
            )
        )
        createdHabitIds += habitId
        return habitId
    }

    private fun ensureNotificationPermissionGranted() {
        runCatching {
            val pfd = InstrumentationRegistry.getInstrumentation().uiAutomation.executeShellCommand(
                "appops set ${context.packageName} POST_NOTIFICATION allow"
            )
            pfd.close()
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching {
                val pfd = InstrumentationRegistry.getInstrumentation().uiAutomation.executeShellCommand(
                    "pm grant ${context.packageName} ${Manifest.permission.POST_NOTIFICATIONS}"
                )
                pfd.close()
            }
        }

        val notificationsEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
        assumeTrue("Notifications are disabled for ${context.packageName}", notificationsEnabled)
    }

    private fun todayStartMillis(): Long =
        LocalDate.now()
            .atStartOfDay(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()

}
