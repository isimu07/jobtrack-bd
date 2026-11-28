package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.core.preferences.PreferencesManager
import com.example.data.local.JobTrackDatabase

class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED ||
            action == "android.intent.action.QUICKBOOT_POWERON" ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED ||
            action == Intent.ACTION_TIME_CHANGED ||
            action == Intent.ACTION_TIMEZONE_CHANGED
        ) {
            val db = JobTrackDatabase.getInstance(context)
            val prefs = PreferencesManager(context)
            val scheduler = ReminderScheduler(context, db, prefs)
            scheduler.ensureDailySweepScheduled()
            scheduler.enqueueImmediateReschedule()
        }
    }
}
