package com.example.habittracker.data.db

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.SmallTest
import org.junit.After
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertSame
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Instrumented tests for [DatabaseProvider].
 *
 * Verifies:
 * - The singleton returns a non-null database instance.
 * - Repeated calls return the exact same instance (no re-creation).
 * - The returned instance has the expected DAO.
 */
@SmallTest
@RunWith(AndroidJUnit4::class)
class DatabaseProviderTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @After
    fun resetSingleton() {
        // Reset the singleton between tests so each test starts clean.
        DatabaseProvider.resetForTests()
    }

    @Test
    fun get_returnsNonNullInstance() {
        val db = DatabaseProvider.get(context)
        assertNotNull(db)
        db.close()
    }

    @Test
    fun get_returnsSameInstanceOnRepeatedCalls() {
        val first  = DatabaseProvider.get(context)
        val second = DatabaseProvider.get(context)
        assertSame("DatabaseProvider must be a singleton", first, second)
        first.close()
    }

    @Test
    fun get_providesAccessToHabitDao() {
        val db  = DatabaseProvider.get(context)
        val dao = db.habitDao()
        assertNotNull("habitDao() must not return null", dao)
        db.close()
    }

    @Test
    fun get_withApplicationContext_isEquivalentToActivityContext() {
        // DatabaseProvider internally calls context.applicationContext, so both
        // application context and any other context should yield the same singleton.
        val fromApp      = DatabaseProvider.get(context.applicationContext)
        val fromActivity = DatabaseProvider.get(context)
        assertSame(fromApp, fromActivity)
        fromApp.close()
    }
}
