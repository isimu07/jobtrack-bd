package com.example.data.backup

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.example.data.local.JobTrackDatabase
import com.example.data.local.entity.ExamScheduleEntity
import com.example.data.local.entity.JobCircularEntity
import com.example.notifications.ReminderScheduler
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

@JsonClass(generateAdapter = true)
data class JobTrackBackupPayload(
    val schemaVersion: Int = 1,
    val exportedAtMillis: Long = System.currentTimeMillis(),
    val jobs: List<JobBackupDto> = emptyList(),
    val exams: List<ExamBackupDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class JobBackupDto(
    val syncUuid: String,
    val organizationName: String,
    val positionTitle: String,
    val category: String,
    val circularNumber: String = "",
    val circularPublicationDate: String = "",
    val applicationStartDate: String = "",
    val applicationDeadline: String,
    val applicationUrl: String = "",
    val applicationFee: String = "",
    val circularNotes: String = "",
    val circularAttachmentUri: String = "",
    val circularAttachmentName: String = "",
    val circularAttachmentMime: String = "",
    val applicationStatus: String,
    val applicationDate: String = "",
    val applicantId: String = "",
    val trackingNumber: String = "",
    val paymentTransactionId: String = "",
    val applicationNotes: String = "",
    val isCompleted: Boolean = false,
    val admitCardAvailableDate: String = "",
    val admitCardStartDate: String = "",
    val admitCardDeadline: String = "",
    val admitCardUrl: String = "",
    val admitCardStatus: String,
    val admitCardAttachmentUri: String = "",
    val admitCardAttachmentName: String = "",
    val admitCardAttachmentMime: String = "",
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)

@JsonClass(generateAdapter = true)
data class ExamBackupDto(
    val syncUuid: String,
    val jobSyncUuid: String,
    val examType: String,
    val examDate: String,
    val examStartTime: String,
    val examEndTime: String = "",
    val examVenue: String = "",
    val examInstructions: String = "",
    val examNoticeUrl: String = "",
    val admitCardRequired: Boolean = true,
    val isCompleted: Boolean = false,
    val createdAt: Long = 0L
)

data class RestoreSummary(
    val jobsRestoredOrMerged: Int,
    val examsRestoredOrMerged: Int
)

class BackupManager(
    private val context: Context,
    private val database: JobTrackDatabase,
    private val reminderScheduler: ReminderScheduler
) {
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val backupAdapter = moshi.adapter(JobTrackBackupPayload::class.java).indent("  ")

    suspend fun buildJsonBackup(): String {
        val allJobsWithExams = database.jobCircularDao().getAllJobsWithExamsOnce()
        val jobDtos = allJobsWithExams.map { item ->
            val j = item.job
            JobBackupDto(
                syncUuid = j.syncUuid,
                organizationName = j.organizationName,
                positionTitle = j.positionTitle,
                category = j.category,
                circularNumber = j.circularNumber,
                circularPublicationDate = j.circularPublicationDate,
                applicationStartDate = j.applicationStartDate,
                applicationDeadline = j.applicationDeadline,
                applicationUrl = j.applicationUrl,
                applicationFee = j.applicationFee,
                circularNotes = j.circularNotes,
                circularAttachmentUri = j.circularAttachmentUri,
                circularAttachmentName = j.circularAttachmentName,
                circularAttachmentMime = j.circularAttachmentMime,
                applicationStatus = j.applicationStatus,
                applicationDate = j.applicationDate,
                applicantId = j.applicantId,
                trackingNumber = j.trackingNumber,
                paymentTransactionId = j.paymentTransactionId,
                applicationNotes = j.applicationNotes,
                isCompleted = j.isCompleted,
                admitCardAvailableDate = j.admitCardAvailableDate,
                admitCardStartDate = j.admitCardStartDate,
                admitCardDeadline = j.admitCardDeadline,
                admitCardUrl = j.admitCardUrl,
                admitCardStatus = j.admitCardStatus,
                admitCardAttachmentUri = j.admitCardAttachmentUri,
                admitCardAttachmentName = j.admitCardAttachmentName,
                admitCardAttachmentMime = j.admitCardAttachmentMime,
                createdAt = j.createdAt,
                updatedAt = j.updatedAt
            )
        }
        val examDtos = allJobsWithExams.flatMap { item ->
            item.exams.map { e ->
                ExamBackupDto(
                    syncUuid = e.syncUuid,
                    jobSyncUuid = item.job.syncUuid,
                    examType = e.examType,
                    examDate = e.examDate,
                    examStartTime = e.examStartTime,
                    examEndTime = e.examEndTime,
                    examVenue = e.examVenue,
                    examInstructions = e.examInstructions,
                    examNoticeUrl = e.examNoticeUrl,
                    admitCardRequired = e.admitCardRequired,
                    isCompleted = e.isCompleted,
                    createdAt = e.createdAt
                )
            }
        }
        return backupAdapter.toJson(
            JobTrackBackupPayload(
                jobs = jobDtos,
                exams = examDtos
            )
        )
    }

    suspend fun exportJsonToUri(uri: Uri): Boolean {
        return try {
            val json = buildJsonBackup()
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(json.toByteArray(Charsets.UTF_8))
                out.flush()
            } ?: return false
            true
        } catch (_: Exception) {
            false
        }
    }

    suspend fun restoreFromJsonString(json: String): RestoreSummary {
        val payload = backupAdapter.fromJson(json)
            ?: throw IllegalArgumentException("Invalid backup JSON")

        val jobDao = database.jobCircularDao()
        val examDao = database.examScheduleDao()
        val syncUuidToJobId = mutableMapOf<String, Long>()
        var jobCount = 0
        var examCount = 0

        database.withTransaction {
            for (dto in payload.jobs) {
                val existing = jobDao.getBySyncUuid(dto.syncUuid)
                    ?: jobDao.findByNaturalKey(
                        org = dto.organizationName,
                        pos = dto.positionTitle,
                        deadline = dto.applicationDeadline,
                        circularNumber = dto.circularNumber
                    )

                val entity = JobCircularEntity(
                    id = existing?.id ?: 0L,
                    syncUuid = existing?.syncUuid ?: dto.syncUuid,
                    organizationName = dto.organizationName,
                    positionTitle = dto.positionTitle,
                    category = dto.category,
                    circularNumber = dto.circularNumber,
                    circularPublicationDate = dto.circularPublicationDate,
                    applicationStartDate = dto.applicationStartDate,
                    applicationDeadline = dto.applicationDeadline,
                    applicationUrl = dto.applicationUrl,
                    applicationFee = dto.applicationFee,
                    circularNotes = dto.circularNotes,
                    circularAttachmentUri = dto.circularAttachmentUri,
                    circularAttachmentName = dto.circularAttachmentName,
                    circularAttachmentMime = dto.circularAttachmentMime,
                    applicationStatus = dto.applicationStatus,
                    applicationDate = dto.applicationDate,
                    applicantId = dto.applicantId,
                    trackingNumber = dto.trackingNumber,
                    paymentTransactionId = dto.paymentTransactionId,
                    applicationNotes = dto.applicationNotes,
                    isCompleted = dto.isCompleted,
                    admitCardAvailableDate = dto.admitCardAvailableDate,
                    admitCardStartDate = dto.admitCardStartDate,
                    admitCardDeadline = dto.admitCardDeadline,
                    admitCardUrl = dto.admitCardUrl,
                    admitCardStatus = dto.admitCardStatus,
                    admitCardAttachmentUri = dto.admitCardAttachmentUri,
                    admitCardAttachmentName = dto.admitCardAttachmentName,
                    admitCardAttachmentMime = dto.admitCardAttachmentMime,
                    createdAt = if (dto.createdAt > 0L) dto.createdAt else System.currentTimeMillis(),
                    updatedAt = System.currentTimeMillis()
                )

                val persistedId = if (existing == null) {
                    jobDao.insertJob(entity)
                } else {
                    jobDao.updateJob(entity)
                    existing.id
                }
                syncUuidToJobId[dto.syncUuid] = persistedId
                jobCount++
            }

            for (edto in payload.exams) {
                val resolvedJobId = syncUuidToJobId[edto.jobSyncUuid]
                    ?: jobDao.getBySyncUuid(edto.jobSyncUuid)?.id
                    ?: continue

                val existingExam = examDao.getBySyncUuid(edto.syncUuid)
                    ?: examDao.findByNaturalKey(
                        jobId = resolvedJobId,
                        examType = edto.examType,
                        examDate = edto.examDate,
                        examStartTime = edto.examStartTime
                    )

                val examEntity = ExamScheduleEntity(
                    id = existingExam?.id ?: 0L,
                    syncUuid = existingExam?.syncUuid ?: edto.syncUuid,
                    jobId = resolvedJobId,
                    examType = edto.examType,
                    examDate = edto.examDate,
                    examStartTime = edto.examStartTime,
                    examEndTime = edto.examEndTime,
                    examVenue = edto.examVenue,
                    examInstructions = edto.examInstructions,
                    examNoticeUrl = edto.examNoticeUrl,
                    admitCardRequired = edto.admitCardRequired,
                    isCompleted = edto.isCompleted,
                    createdAt = if (edto.createdAt > 0L) edto.createdAt else System.currentTimeMillis()
                )

                if (existingExam == null) {
                    examDao.insertExam(examEntity)
                } else {
                    examDao.updateExam(examEntity)
                }
                examCount++
            }
        }

        reminderScheduler.rescheduleAll()
        return RestoreSummary(jobsRestoredOrMerged = jobCount, examsRestoredOrMerged = examCount)
    }

    suspend fun restoreFromUri(uri: Uri): RestoreSummary? {
        return try {
            val content = context.contentResolver.openInputStream(uri)?.use { input ->
                input.bufferedReader(Charsets.UTF_8).readText()
            } ?: return null
            restoreFromJsonString(content)
        } catch (_: Exception) {
            null
        }
    }

    suspend fun buildCsvExport(): String {
        val jobs = database.jobCircularDao().getAllJobsWithExamsOnce()
        val sb = StringBuilder()
        // UTF-8 BOM for proper Bangla rendering when opened in Excel
        sb.append('\uFEFF')
        sb.append(
            listOf(
                "Organization",
                "Position",
                "Category",
                "Circular No",
                "Circular Date",
                "App Start Date",
                "App Deadline",
                "Fee",
                "Application Status",
                "Application Date",
                "Applicant ID",
                "Tracking No",
                "Payment Trx ID",
                "Admit Card Status",
                "Admit Card Deadline",
                "Upcoming/Scheduled Exams",
                "Completed",
                "Website URL",
                "Notes"
            ).joinToString(",") { csvCell(it) }
        )
        sb.append('\n')

        for (item in jobs) {
            val j = item.job
            val examSummary = item.exams.joinToString(" | ") { e ->
                "${e.examType} (${e.examDate} ${e.examStartTime}${if (e.examVenue.isNotBlank()) " @ ${e.examVenue}" else ""})"
            }
            sb.append(
                listOf(
                    j.organizationName,
                    j.positionTitle,
                    j.category,
                    j.circularNumber,
                    j.circularPublicationDate,
                    j.applicationStartDate,
                    j.applicationDeadline,
                    j.applicationFee,
                    j.applicationStatus,
                    j.applicationDate,
                    j.applicantId,
                    j.trackingNumber,
                    j.paymentTransactionId,
                    j.admitCardStatus,
                    j.admitCardDeadline,
                    examSummary,
                    if (j.isCompleted) "Yes" else "No",
                    j.applicationUrl,
                    j.circularNotes
                ).joinToString(",") { csvCell(it) }
            )
            sb.append('\n')
        }
        return sb.toString()
    }

    suspend fun exportCsvToUri(uri: Uri): Boolean {
        return try {
            val csv = buildCsvExport()
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(csv.toByteArray(Charsets.UTF_8))
                out.flush()
            } ?: return false
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun csvCell(raw: String): String {
        val escaped = raw.replace("\"", "\"\"").replace("\r\n", " ").replace("\n", " ")
        return "\"$escaped\""
    }
}
