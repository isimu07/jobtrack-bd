package com.example

import com.example.core.model.AdmitCardStatus
import com.example.core.model.ApplicationStatus
import com.example.core.model.ExamType
import com.example.core.model.JobCategory
import com.example.core.model.UrgencyLevel
import com.example.core.util.DateUtils
import com.example.data.backup.ExamBackupDto
import com.example.data.backup.JobBackupDto
import com.example.data.backup.JobTrackBackupPayload
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun date_validation_and_urgency_classification() {
        assertTrue(DateUtils.validateDateOrder("2026-12-01", "2026-12-10"))
        assertFalse(DateUtils.validateDateOrder("2026-12-15", "2026-12-10"))
        assertTrue(DateUtils.validateTimeOrder("10:00", "12:00"))
        assertFalse(DateUtils.validateTimeOrder("14:00", "12:00"))

        assertEquals(
            UrgencyLevel.COMPLETED,
            DateUtils.classifyUrgency("2026-12-01", isCompleted = true, todayIso = "2026-12-05")
        )
        assertEquals(
            UrgencyLevel.OVERDUE,
            DateUtils.classifyUrgency("2026-12-01", isCompleted = false, todayIso = "2026-12-05")
        )
        assertEquals(
            UrgencyLevel.DUE_SOON,
            DateUtils.classifyUrgency("2026-12-07", isCompleted = false, todayIso = "2026-12-05")
        )
        assertEquals(
            UrgencyLevel.UPCOMING,
            DateUtils.classifyUrgency("2026-12-20", isCompleted = false, todayIso = "2026-12-05")
        )
    }

    @Test
    fun bangla_digit_conversion_works() {
        assertEquals("০৫ ডিসে ২০২৬", DateUtils.formatDisplayDate("2026-12-05", com.example.core.model.AppLanguage.BN))
        assertEquals("05 Dec 2026", DateUtils.formatDisplayDate("2026-12-05", com.example.core.model.AppLanguage.EN))
    }

    @Test
    fun moshi_backup_payload_serializes_and_deserializes() {
        val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
        val adapter = moshi.adapter(JobTrackBackupPayload::class.java)

        val payload = JobTrackBackupPayload(
            jobs = listOf(
                JobBackupDto(
                    syncUuid = "job-uuid-1",
                    organizationName = "Bangladesh Bank",
                    positionTitle = "Assistant Director",
                    category = JobCategory.BANK.key,
                    applicationDeadline = "2026-12-20",
                    applicationStatus = ApplicationStatus.APPLIED_SUCCESSFULLY.key,
                    admitCardStatus = AdmitCardStatus.AVAILABLE.key
                )
            ),
            exams = listOf(
                ExamBackupDto(
                    syncUuid = "exam-uuid-1",
                    jobSyncUuid = "job-uuid-1",
                    examType = ExamType.PRELIMINARY.key,
                    examDate = "2027-01-15",
                    examStartTime = "10:00",
                    examVenue = "Dhaka"
                )
            )
        )

        val json = adapter.toJson(payload)
        val decoded = adapter.fromJson(json)
        assertEquals(1, decoded?.jobs?.size)
        assertEquals(1, decoded?.exams?.size)
        assertEquals("Bangladesh Bank", decoded?.jobs?.first()?.organizationName)
        assertEquals("Dhaka", decoded?.exams?.first()?.examVenue)
    }
}
