package com.example.data.repository

import com.example.core.model.AdmitCardStatus
import com.example.core.model.ApplicationStatus
import com.example.data.local.dao.ExamScheduleDao
import com.example.data.local.dao.JobCircularDao
import com.example.data.local.dao.NotificationLogDao
import com.example.data.local.entity.ExamScheduleEntity
import com.example.data.local.entity.JobCircularEntity
import com.example.data.local.entity.JobWithExams
import com.example.data.local.entity.NotificationLogEntity
import com.example.notifications.ReminderScheduler
import kotlinx.coroutines.flow.Flow

class JobRepository(
    private val jobDao: JobCircularDao,
    private val examDao: ExamScheduleDao,
    private val notificationLogDao: NotificationLogDao,
    private val reminderScheduler: ReminderScheduler
) {
    val allJobsWithExams: Flow<List<JobWithExams>> = jobDao.observeAllJobsWithExams()
    val allExams: Flow<List<ExamScheduleEntity>> = examDao.observeAllExams()
    val notificationLogs: Flow<List<NotificationLogEntity>> = notificationLogDao.observeAllLogs()

    fun observeJobWithExams(jobId: Long): Flow<JobWithExams?> =
        jobDao.observeJobWithExams(jobId)

    suspend fun getJobWithExamsOnce(jobId: Long): JobWithExams? =
        jobDao.getJobWithExamsOnce(jobId)

    suspend fun getExamById(examId: Long): ExamScheduleEntity? =
        examDao.getExamById(examId)

    suspend fun saveJob(job: JobCircularEntity): Long {
        val now = System.currentTimeMillis()
        val id = if (job.id == 0L) {
            jobDao.insertJob(job.copy(createdAt = now, updatedAt = now))
        } else {
            jobDao.updateJob(job.copy(updatedAt = now))
            job.id
        }
        reminderScheduler.rescheduleAll()
        return id
    }

    suspend fun deleteJob(jobId: Long) {
        notificationLogDao.deleteLogsForJob(jobId)
        jobDao.deleteJobById(jobId)
        reminderScheduler.rescheduleAll()
    }

    suspend fun markAdmitCardDownloaded(jobId: Long) {
        val job = jobDao.getJobById(jobId) ?: return
        jobDao.updateJob(
            job.copy(
                admitCardStatus = AdmitCardStatus.DOWNLOADED.key,
                updatedAt = System.currentTimeMillis()
            )
        )
        reminderScheduler.rescheduleAll()
    }

    suspend fun markApplicationCompleted(jobId: Long) {
        val job = jobDao.getJobById(jobId) ?: return
        val currentAppStatus = ApplicationStatus.fromKey(job.applicationStatus)
        val updatedAppStatus = if (currentAppStatus == ApplicationStatus.NOT_APPLIED ||
            currentAppStatus == ApplicationStatus.APPLICATION_STARTED ||
            currentAppStatus == ApplicationStatus.PAYMENT_PENDING
        ) {
            ApplicationStatus.APPLIED_SUCCESSFULLY.key
        } else {
            job.applicationStatus
        }
        jobDao.updateJob(
            job.copy(
                isCompleted = true,
                applicationStatus = updatedAppStatus,
                updatedAt = System.currentTimeMillis()
            )
        )
        reminderScheduler.rescheduleAll()
    }

    suspend fun saveExam(exam: ExamScheduleEntity): Long {
        val id = if (exam.id == 0L) {
            examDao.insertExam(exam.copy(createdAt = System.currentTimeMillis()))
        } else {
            examDao.updateExam(exam)
            exam.id
        }
        reminderScheduler.rescheduleAll()
        return id
    }

    suspend fun toggleExamCompleted(examId: Long, completed: Boolean) {
        val exam = examDao.getExamById(examId) ?: return
        examDao.updateExam(exam.copy(isCompleted = completed))
        reminderScheduler.rescheduleAll()
    }

    suspend fun deleteExam(examId: Long) {
        examDao.deleteExamById(examId)
        reminderScheduler.rescheduleAll()
    }

    suspend fun clearNotificationHistory() {
        notificationLogDao.clearAllLogs()
    }

    suspend fun rescheduleAllReminders() {
        reminderScheduler.rescheduleAll()
    }
}
