package com.example.habittracker.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.habittracker.data.db.DatabaseProvider
import com.example.habittracker.reminder.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class ActivityTransitionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        Log.d("ActivityTransition", "Received transition event: ${intent?.action}")
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO + SupervisorJob()).launch {
            try {
                val dao = DatabaseProvider.get(context).habitDao()
                val afterRunHabits = dao.getHabitsByTrigger("AFTER_RUN")
                afterRunHabits.forEach { habit ->
                    NotificationHelper.showReminder(context, habit.id, habit.title, null)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
