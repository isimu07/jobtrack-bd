package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.core.i18n.stringsFor
import com.example.core.model.AdmitCardStatus
import com.example.core.model.ApplicationStatus
import com.example.core.model.ExamType
import com.example.core.model.ReminderEventType
import com.example.core.preferences.PreferencesManager
import com.example.data.local.JobTrackDatabase
import com.example.data.local.entity.NotificationLogEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReminderAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val dedupeKey = intent.getStringExtra(ReminderScheduler.EXTRA_DEDUPE_KEY)
        val jobId = intent.getLongExtra(ReminderScheduler.EXTRA_JOB_ID, -1L)
        val examIdRaw = intent.getLongExtra(ReminderScheduler.EXTRA_EXAM_ID, -1L)
        val examId = if (examIdRaw > 0L) examIdRaw else null
        val eventType = ReminderEventType.fromKey(intent.getStringExtra(ReminderScheduler.EXTRA_EVENT_TYPE))
        val eventDate = intent.getStringExtra(ReminderScheduler.EXTRA_EVENT_DATE).orEmpty()
        val daysBefore = intent.getIntExtra(ReminderScheduler.EXTRA_DAYS_BEFORE, 0)

        if (dedupeKey.isNullOrBlank() || jobId <= 0L) {
            pendingResult.finish()
            return
        }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = JobTrackDatabase.getInstance(context)
                val logDao = db.notificationLogDao()
                if (logDao.hasBeenSent(dedupeKey)) return@launch

                val jobWithExams = db.jobCircularDao().getJobWithExamsOnce(jobId) ?: return@launch
                val job = jobWithExams.job
                val appStatus = ApplicationStatus.fromKey(job.applicationStatus)
                val admitStatus = AdmitCardStatus.fromKey(job.admitCardStatus)

                if (job.isCompleted || appStatus.isTerminalCancelled()) return@launch

                val shouldFire = when (eventType) {
                    ReminderEventType.APPLICATION_DEADLINE ->
                        !appStatus.isSubmittedOrComplete() && job.applicationDeadline == eventDate
                    ReminderEventType.ADMIT_CARD_DEADLINE ->
                        admitStatus != AdmitCardStatus.DOWNLOADED && job.admitCardDeadline == eventDate
                    ReminderEventType.EXAM_DATE -> {
                        val exam = jobWithExams.exams.firstOrNull { it.id == examId }
                        exam != null && !exam.isCompleted && exam.examDate == eventDate
                    }
                }
                if (!shouldFire) return@launch

                val prefs = PreferencesManager(context).getSnapshot()
                val strings = stringsFor(prefs.language)
                val exam = examId?.let { id -> jobWithExams.exams.firstOrNull { it.id == id } }
                val examLabel = exam?.let { strings.examTypeLabel(ExamType.fromKey(it.examType)) }

                val (title, body) = NotificationHelper.buildReminderContent(
                    language = prefs.language,
                    eventType = eventType,
                    organizationName = job.organizationName,
                    positionTitle = job.positionTitle,
                    eventDate = eventDate,
                    daysBefore = daysBefore,
                    examTypeLabel = examLabel,
                    examTime = exam?.examStartTime,
                    venue = exam?.examVenue
                )

                val posted = NotificationHelper.showNotification(
                    context = context,
                    notificationId = dedupeKey.hashCode(),
                    jobId = job.id,
                    eventType = eventType,
                    title = title,
                    message = body
                )

                if (posted) {
                    logDao.insertLog(
                        NotificationLogEntity(
                            dedupeKey = dedupeKey,
                            jobId = job.id,
                            examId = examId,
                            eventType = eventType.key,
                            title = title,
                            message = body,
                            eventDate = eventDate,
                            daysBefore = daysBefore
                        )
                    )
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
