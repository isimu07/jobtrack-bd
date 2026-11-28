package com.example.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.core.i18n.stringsFor
import com.example.core.model.AdmitCardStatus
import com.example.core.model.ApplicationStatus
import com.example.core.model.ExamType
import com.example.core.model.ReminderEventType
import com.example.core.preferences.PreferencesManager
import com.example.core.util.DateUtils
import com.example.data.local.JobTrackDatabase
import com.example.data.local.entity.NotificationLogEntity

class RescheduleRemindersWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val db = JobTrackDatabase.getInstance(applicationContext)
        val prefs = PreferencesManager(applicationContext)
        val scheduler = ReminderScheduler(applicationContext, db, prefs)
        scheduler.rescheduleAll()
        return Result.success()
    }
}

class DailyReminderSweepWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val db = JobTrackDatabase.getInstance(applicationContext)
        val prefsManager = PreferencesManager(applicationContext)
        val prefs = prefsManager.getSnapshot()
        val strings = stringsFor(prefs.language)
        val today = DateUtils.todayIso()
        val jobs = db.jobCircularDao().getAllJobsWithExamsOnce()
        val logDao = db.notificationLogDao()

        val leadDays = buildList {
            addAll(prefs.reminderLeadDays)
            if (prefs.remindOnEventDay) add(0)
        }.distinct()

        for (item in jobs) {
            val job = item.job
            val appStatus = ApplicationStatus.fromKey(job.applicationStatus)
            val admitStatus = AdmitCardStatus.fromKey(job.admitCardStatus)
            if (job.isCompleted || appStatus.isTerminalCancelled()) continue

            if (!appStatus.isSubmittedOrComplete() && DateUtils.isValidIsoDate(job.applicationDeadline)) {
                val diff = DateUtils.daysUntil(job.applicationDeadline, today)?.toInt()
                if (diff != null && diff in leadDays) {
                    val key = ReminderScheduler.buildDedupeKey(
                        ReminderEventType.APPLICATION_DEADLINE,
                        job.id,
                        null,
                        job.applicationDeadline,
                        diff
                    )
                    if (!logDao.hasBeenSent(key)) {
                        val (title, body) = NotificationHelper.buildReminderContent(
                            language = prefs.language,
                            eventType = ReminderEventType.APPLICATION_DEADLINE,
                            organizationName = job.organizationName,
                            positionTitle = job.positionTitle,
                            eventDate = job.applicationDeadline,
                            daysBefore = diff
                        )
                        if (NotificationHelper.showNotification(applicationContext, key.hashCode(), job.id, ReminderEventType.APPLICATION_DEADLINE, title, body)) {
                            logDao.insertLog(
                                NotificationLogEntity(
                                    dedupeKey = key,
                                    jobId = job.id,
                                    examId = null,
                                    eventType = ReminderEventType.APPLICATION_DEADLINE.key,
                                    title = title,
                                    message = body,
                                    eventDate = job.applicationDeadline,
                                    daysBefore = diff
                                )
                            )
                        }
                    }
                }
            }

            if (admitStatus != AdmitCardStatus.DOWNLOADED && DateUtils.isValidIsoDate(job.admitCardDeadline)) {
                val diff = DateUtils.daysUntil(job.admitCardDeadline, today)?.toInt()
                if (diff != null && diff in leadDays) {
                    val key = ReminderScheduler.buildDedupeKey(
                        ReminderEventType.ADMIT_CARD_DEADLINE,
                        job.id,
                        null,
                        job.admitCardDeadline,
                        diff
                    )
                    if (!logDao.hasBeenSent(key)) {
                        val (title, body) = NotificationHelper.buildReminderContent(
                            language = prefs.language,
                            eventType = ReminderEventType.ADMIT_CARD_DEADLINE,
                            organizationName = job.organizationName,
                            positionTitle = job.positionTitle,
                            eventDate = job.admitCardDeadline,
                            daysBefore = diff
                        )
                        if (NotificationHelper.showNotification(applicationContext, key.hashCode(), job.id, ReminderEventType.ADMIT_CARD_DEADLINE, title, body)) {
                            logDao.insertLog(
                                NotificationLogEntity(
                                    dedupeKey = key,
                                    jobId = job.id,
                                    examId = null,
                                    eventType = ReminderEventType.ADMIT_CARD_DEADLINE.key,
                                    title = title,
                                    message = body,
                                    eventDate = job.admitCardDeadline,
                                    daysBefore = diff
                                )
                            )
                        }
                    }
                }
            }

            for (exam in item.exams) {
                if (exam.isCompleted || !DateUtils.isValidIsoDate(exam.examDate)) continue
                val diff = DateUtils.daysUntil(exam.examDate, today)?.toInt()
                if (diff != null && diff in leadDays) {
                    val key = ReminderScheduler.buildDedupeKey(
                        ReminderEventType.EXAM_DATE,
                        job.id,
                        exam.id,
                        exam.examDate,
                        diff
                    )
                    if (!logDao.hasBeenSent(key)) {
                        val (title, body) = NotificationHelper.buildReminderContent(
                            language = prefs.language,
                            eventType = ReminderEventType.EXAM_DATE,
                            organizationName = job.organizationName,
                            positionTitle = job.positionTitle,
                            eventDate = exam.examDate,
                            daysBefore = diff,
                            examTypeLabel = strings.examTypeLabel(ExamType.fromKey(exam.examType)),
                            examTime = exam.examStartTime,
                            venue = exam.examVenue
                        )
                        if (NotificationHelper.showNotification(applicationContext, key.hashCode(), job.id, ReminderEventType.EXAM_DATE, title, body)) {
                            logDao.insertLog(
                                NotificationLogEntity(
                                    dedupeKey = key,
                                    jobId = job.id,
                                    examId = exam.id,
                                    eventType = ReminderEventType.EXAM_DATE.key,
                                    title = title,
                                    message = body,
                                    eventDate = exam.examDate,
                                    daysBefore = diff
                                )
                            )
                        }
                    }
                }
            }
        }

        // Also refresh alarm schedules for upcoming days
        ReminderScheduler(applicationContext, db, prefsManager).rescheduleAll()
        return Result.success()
    }
}
