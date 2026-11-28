package com.example

import android.app.Application
import com.example.core.preferences.PreferencesManager
import com.example.data.backup.BackupManager
import com.example.data.local.JobTrackDatabase
import com.example.data.repository.JobRepository
import com.example.notifications.NotificationHelper
import com.example.notifications.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AppContainer(private val application: Application) {
    val database: JobTrackDatabase by lazy { JobTrackDatabase.getInstance(application) }
    val preferencesManager: PreferencesManager by lazy { PreferencesManager(application) }
    val reminderScheduler: ReminderScheduler by lazy {
        ReminderScheduler(application, database, preferencesManager)
    }
    val repository: JobRepository by lazy {
        JobRepository(
            jobDao = database.jobCircularDao(),
            examDao = database.examScheduleDao(),
            notificationLogDao = database.notificationLogDao(),
            reminderScheduler = reminderScheduler
        )
    }
    val backupManager: BackupManager by lazy {
        BackupManager(application, database, reminderScheduler)
    }
}

class JobTrackApp : Application() {
    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        NotificationHelper.createChannels(this)
        container.reminderScheduler.ensureDailySweepScheduled()
        appScope.launch {
            container.reminderScheduler.rescheduleAll()
        }
    }
}
