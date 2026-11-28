package com.example.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.core.i18n.stringsFor
import com.example.core.model.AdmitCardStatus
import com.example.core.model.ApplicationStatus
import com.example.core.model.ExamType
import com.example.core.model.ReminderEventType
import com.example.core.preferences.PreferencesManager
import com.example.core.preferences.UserPreferences
import com.example.core.util.DateUtils
import com.example.data.local.JobTrackDatabase
import com.example.data.local.entity.JobWithExams
import java.util.concurrent.TimeUnit

data class PlannedReminder(
    val dedupeKey: String,
    val requestCode: Int,
    val jobId: Long,
    val examId: Long?,
    val organizationName: String,
    val positionTitle: String,
    val eventType: ReminderEventType,
    val eventDate: String,
    val daysBefore: Int,
    val triggerAtMillis: Long,
    val examTypeLabel: String? = null,
    val examStartTime: String? = null,
    val examVenue: String? = null
)

class ReminderScheduler(
    private val context: Context,
    private val database: JobTrackDatabase,
    private val preferencesManager: PreferencesManager
) {
    private val alarmPrefs = context.getSharedPreferences("jobtrack_alarms", Context.MODE_PRIVATE)
    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun canScheduleExactAlarms(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun computePlannedReminders(
        jobsWithExams: List<JobWithExams>,
        prefs: UserPreferences,
        nowMillis: Long = System.currentTimeMillis()
    ): List<PlannedReminder> {
        val strings = stringsFor(prefs.language)
        val leadDays = buildList {
            addAll(prefs.reminderLeadDays.sortedDescending())
            if (prefs.remindOnEventDay) add(0)
        }.distinct()

        val result = mutableListOf<PlannedReminder>()

        for (item in jobsWithExams) {
            val job = item.job
            val appStatus = ApplicationStatus.fromKey(job.applicationStatus)
            val admitStatus = AdmitCardStatus.fromKey(job.admitCardStatus)

            if (job.isCompleted || appStatus.isTerminalCancelled()) {
                continue
            }

            // 1. Application deadline reminders (skip if already applied or payment completed)
            if (!appStatus.isSubmittedOrComplete() && DateUtils.isValidIsoDate(job.applicationDeadline)) {
                for (daysBefore in leadDays) {
                    val triggerAt = DateUtils.computeTriggerMillis(
                        eventIso = job.applicationDeadline,
                        daysBefore = daysBefore,
                        reminderHour = prefs.reminderHour,
                        reminderMinute = prefs.reminderMinute
                    ) ?: continue

                    if (triggerAt > nowMillis) {
                        val key = buildDedupeKey(
                            ReminderEventType.APPLICATION_DEADLINE,
                            job.id,
                            null,
                            job.applicationDeadline,
                            daysBefore
                        )
                        result.add(
                            PlannedReminder(
                                dedupeKey = key,
                                requestCode = key.hashCode(),
                                jobId = job.id,
                                examId = null,
                                organizationName = job.organizationName,
                                positionTitle = job.positionTitle,
                                eventType = ReminderEventType.APPLICATION_DEADLINE,
                                eventDate = job.applicationDeadline,
                                daysBefore = daysBefore,
                                triggerAtMillis = triggerAt
                            )
                        )
                    }
                }
            }

            // 2. Admit card deadline reminders (skip if already downloaded)
            if (admitStatus != AdmitCardStatus.DOWNLOADED && DateUtils.isValidIsoDate(job.admitCardDeadline)) {
                for (daysBefore in leadDays) {
                    val triggerAt = DateUtils.computeTriggerMillis(
                        eventIso = job.admitCardDeadline,
                        daysBefore = daysBefore,
                        reminderHour = prefs.reminderHour,
                        reminderMinute = prefs.reminderMinute
                    ) ?: continue

                    if (triggerAt > nowMillis) {
                        val key = buildDedupeKey(
                            ReminderEventType.ADMIT_CARD_DEADLINE,
                            job.id,
                            null,
                            job.admitCardDeadline,
                            daysBefore
                        )
                        result.add(
                            PlannedReminder(
                                dedupeKey = key,
                                requestCode = key.hashCode(),
                                jobId = job.id,
                                examId = null,
                                organizationName = job.organizationName,
                                positionTitle = job.positionTitle,
                                eventType = ReminderEventType.ADMIT_CARD_DEADLINE,
                                eventDate = job.admitCardDeadline,
                                daysBefore = daysBefore,
                                triggerAtMillis = triggerAt
                            )
                        )
                    }
                }
            }

            // 3. Examination date reminders (skip completed exams)
            for (exam in item.exams) {
                if (exam.isCompleted || !DateUtils.isValidIsoDate(exam.examDate)) continue
                val examLabel = strings.examTypeLabel(ExamType.fromKey(exam.examType))
                for (daysBefore in leadDays) {
                    val triggerAt = DateUtils.computeTriggerMillis(
                        eventIso = exam.examDate,
                        daysBefore = daysBefore,
                        reminderHour = prefs.reminderHour,
                        reminderMinute = prefs.reminderMinute
                    ) ?: continue

                    if (triggerAt > nowMillis) {
                        val key = buildDedupeKey(
                            ReminderEventType.EXAM_DATE,
                            job.id,
                            exam.id,
                            exam.examDate,
                            daysBefore
                        )
                        result.add(
                            PlannedReminder(
                                dedupeKey = key,
                                requestCode = key.hashCode(),
                                jobId = job.id,
                                examId = exam.id,
                                organizationName = job.organizationName,
                                positionTitle = job.positionTitle,
                                eventType = ReminderEventType.EXAM_DATE,
                                eventDate = exam.examDate,
                                daysBefore = daysBefore,
                                triggerAtMillis = triggerAt,
                                examTypeLabel = examLabel,
                                examStartTime = exam.examStartTime,
                                examVenue = exam.examVenue
                            )
                        )
                    }
                }
            }
        }

        return result.sortedBy { it.triggerAtMillis }
    }

    suspend fun rescheduleAll() {
        cancelAllScheduledAlarms()
        val jobsWithExams = database.jobCircularDao().getAllJobsWithExamsOnce()
        val prefs = preferencesManager.getSnapshot()
        val planned = computePlannedReminders(jobsWithExams, prefs)
        val registeredCodes = mutableSetOf<String>()

        for (reminder in planned) {
            if (database.notificationLogDao().hasBeenSent(reminder.dedupeKey)) continue
            scheduleAlarm(reminder)
            registeredCodes.add(reminder.requestCode.toString())
        }

        alarmPrefs.edit().putStringSet(KEY_REGISTERED_CODES, registeredCodes).apply()
    }

    fun ensureDailySweepScheduled() {
        val workRequest = PeriodicWorkRequestBuilder<DailyReminderSweepWorker>(
            24, TimeUnit.HOURS
        ).build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            UNIQUE_DAILY_SWEEP_WORK,
            ExistingPeriodicWorkPolicy.KEEP,
            workRequest
        )
    }

    fun enqueueImmediateReschedule() {
        val request = OneTimeWorkRequestBuilder<RescheduleRemindersWorker>().build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            UNIQUE_RESCHEDULE_WORK,
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    private fun scheduleAlarm(reminder: PlannedReminder) {
        val pendingIntent = buildAlarmPendingIntent(reminder)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        reminder.triggerAtMillis,
                        pendingIntent
                    )
                } else {
                    alarmManager.setAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        reminder.triggerAtMillis,
                        pendingIntent
                    )
                }
            } else {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    reminder.triggerAtMillis,
                    pendingIntent
                )
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                reminder.triggerAtMillis,
                pendingIntent
            )
        }
    }

    private fun cancelAllScheduledAlarms() {
        val existing = alarmPrefs.getStringSet(KEY_REGISTERED_CODES, emptySet()).orEmpty()
        for (codeStr in existing) {
            val code = codeStr.toIntOrNull() ?: continue
            val intent = Intent(context, ReminderAlarmReceiver::class.java)
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                code,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pendingIntent != null) {
                alarmManager.cancel(pendingIntent)
                pendingIntent.cancel()
            }
        }
        alarmPrefs.edit().remove(KEY_REGISTERED_CODES).apply()
    }

    private fun buildAlarmPendingIntent(reminder: PlannedReminder): PendingIntent {
        val intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
            putExtra(EXTRA_DEDUPE_KEY, reminder.dedupeKey)
            putExtra(EXTRA_JOB_ID, reminder.jobId)
            putExtra(EXTRA_EXAM_ID, reminder.examId ?: -1L)
            putExtra(EXTRA_EVENT_TYPE, reminder.eventType.key)
            putExtra(EXTRA_EVENT_DATE, reminder.eventDate)
            putExtra(EXTRA_DAYS_BEFORE, reminder.daysBefore)
        }
        return PendingIntent.getBroadcast(
            context,
            reminder.requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        private const val KEY_REGISTERED_CODES = "registered_codes"
        private const val UNIQUE_DAILY_SWEEP_WORK = "jobtrack_daily_reminder_sweep"
        private const val UNIQUE_RESCHEDULE_WORK = "jobtrack_reschedule_reminders"

        const val EXTRA_DEDUPE_KEY = "extra_dedupe_key"
        const val EXTRA_JOB_ID = "extra_job_id"
        const val EXTRA_EXAM_ID = "extra_exam_id"
        const val EXTRA_EVENT_TYPE = "extra_event_type"
        const val EXTRA_EVENT_DATE = "extra_event_date"
        const val EXTRA_DAYS_BEFORE = "extra_days_before"

        fun buildDedupeKey(
            eventType: ReminderEventType,
            jobId: Long,
            examId: Long?,
            eventDate: String,
            daysBefore: Int
        ): String = "${eventType.key}_J${jobId}_E${examId ?: 0L}_${eventDate}_D${daysBefore}"
    }
}
