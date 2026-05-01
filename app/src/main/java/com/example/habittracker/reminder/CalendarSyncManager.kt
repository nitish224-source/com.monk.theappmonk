package com.example.habittracker.reminder

import android.Manifest
import android.content.ContentResolver
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import android.util.Log
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.util.concurrent.TimeUnit

class CalendarSyncManager(private val context: Context) {

    private val resolver: ContentResolver = context.contentResolver

    fun hasCalendarPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_CALENDAR) == PackageManager.PERMISSION_GRANTED &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED

    /**
     * Insert a recurring calendar event for the habit. Assumes permission was granted.
     */
    fun addHabitEvent(title: String, time24h: String, notes: String? = null) {
        if (!hasCalendarPermission()) return

        try {
            val calendarId = findDefaultCalendarId() ?: return
            val startMillis = LocalDate.now()
                .atTime(LocalTime.parse(time24h))
                .atZone(ZoneId.systemDefault())
                .toInstant()
                .toEpochMilli()

            val values = ContentValues().apply {
                put(CalendarContract.Events.CALENDAR_ID, calendarId)
                put(CalendarContract.Events.DTSTART, startMillis)
                put(CalendarContract.Events.DTEND, startMillis + TimeUnit.MINUTES.toMillis(30))
                put(CalendarContract.Events.TITLE, title)
                put(CalendarContract.Events.EVENT_TIMEZONE, ZoneId.systemDefault().id)
                put(
                    CalendarContract.Events.DESCRIPTION,
                    buildString {
                        append(APP_TAG)
                        if (!notes.isNullOrBlank()) {
                            append(" - ")
                            append(notes)
                        }
                    }
                )
                put(CalendarContract.Events.RRULE, "FREQ=DAILY")
            }

            resolver.insert(CalendarContract.Events.CONTENT_URI, values)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to add calendar event", e)
        }
    }

    /**
     * Read back events created by the app (by description tag).
     */
    fun fetchAppEvents(): List<CalendarEvent> {
        if (!hasCalendarPermission()) return emptyList()
        return try {
            val projection = arrayOf(
                CalendarContract.Events._ID,
                CalendarContract.Events.TITLE,
                CalendarContract.Events.DTSTART
            )
            val selection = "${CalendarContract.Events.DESCRIPTION} LIKE ?"
            val selectionArgs = arrayOf("%$APP_TAG%")

            val cursor = resolver.query(
                CalendarContract.Events.CONTENT_URI,
                projection,
                selection,
                selectionArgs,
                null
            )

            cursor?.use { c ->
                buildList {
                    val idIndex = c.getColumnIndex(CalendarContract.Events._ID)
                    val titleIndex = c.getColumnIndex(CalendarContract.Events.TITLE)
                    val startIndex = c.getColumnIndex(CalendarContract.Events.DTSTART)
                    while (c.moveToNext()) {
                        add(
                            CalendarEvent(
                                id = c.getLong(idIndex),
                                title = c.getString(titleIndex) ?: "",
                                start = c.getLong(startIndex)
                            )
                        )
                    }
                }
            } ?: emptyList()
        } catch (e: Exception) {
            Log.e(TAG, "Failed to fetch calendar events", e)
            emptyList()
        }
    }

    private fun findDefaultCalendarId(): Long? {
        return try {
            val projection = arrayOf(
                CalendarContract.Calendars._ID,
                CalendarContract.Calendars.IS_PRIMARY,
                CalendarContract.Calendars.VISIBLE
            )
            val cursor = resolver.query(
                CalendarContract.Calendars.CONTENT_URI,
                projection,
                "${CalendarContract.Calendars.VISIBLE} = 1",
                null,
                null
            )

            cursor?.use { c ->
                var fallback: Long? = null
                val idIndex = c.getColumnIndex(CalendarContract.Calendars._ID)
                val primaryIndex = c.getColumnIndex(CalendarContract.Calendars.IS_PRIMARY)
                while (c.moveToNext()) {
                    val id = c.getLong(idIndex)
                    val isPrimary = primaryIndex != -1 && c.getInt(primaryIndex) == 1
                    if (fallback == null) fallback = id
                    if (isPrimary) return id
                }
                return fallback
            }
            null
        } catch (e: Exception) {
            Log.e(TAG, "Failed to find default calendar id", e)
            null
        }
    }

    companion object {
        const val APP_TAG = "Created by HabitTracker"
        private const val TAG = "CalendarSyncManager"
    }
}

data class CalendarEvent(
    val id: Long,
    val title: String,
    val start: Long
)
