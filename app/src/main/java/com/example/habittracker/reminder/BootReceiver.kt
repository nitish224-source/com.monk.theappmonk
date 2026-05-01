package com.example.habittracker.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (
            Intent.ACTION_BOOT_COMPLETED == intent.action ||
            Intent.ACTION_LOCKED_BOOT_COMPLETED == intent.action
        ) {
            val work = OneTimeWorkRequestBuilder<RescheduleWorker>().build()
            WorkManager.getInstance(context)
                .enqueueUniqueWork("reschedule_habits", ExistingWorkPolicy.REPLACE, work)
        }
    }
}
