package com.example.ui.screens.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.model.AdmitCardStatus
import com.example.core.model.ApplicationStatus
import com.example.core.model.ExamType
import com.example.core.model.JobCategory
import com.example.core.model.ReminderEventType
import com.example.core.model.UrgencyLevel
import com.example.core.util.DateUtils
import com.example.data.local.entity.JobWithExams
import com.example.data.repository.JobRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class DashboardDeadlineItem(
    val uniqueKey: String,
    val jobId: Long,
    val organizationName: String,
    val positionTitle: String,
    val category: JobCategory,
    val eventType: ReminderEventType,
    val examType: ExamType? = null,
    val dateIso: String,
    val daysDiff: Long,
    val urgency: UrgencyLevel,
    val subtitleExtra: String = ""
)

data class DashboardUiState(
    val totalApplications: Int = 0,
    val inProgress: Int = 0,
    val upcomingAppDeadlines: Int = 0,
    val upcomingAdmitDeadlines: Int = 0,
    val upcomingExams: Int = 0,
    val completedExams: Int = 0,
    val overdueTasks: Int = 0,
    val upcomingDeadlines: List<DashboardDeadlineItem> = emptyList(),
    val isEmpty: Boolean = true
)

class DashboardViewModel(repository: JobRepository) : ViewModel() {

    val uiState: StateFlow<DashboardUiState> = repository.allJobsWithExams
        .map { jobs -> computeState(jobs) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = DashboardUiState()
        )

    private fun computeState(jobsWithExams: List<JobWithExams>): DashboardUiState {
        val today = DateUtils.todayIso()
        var inProgressCount = 0
        var upcomingAppCount = 0
        var upcomingAdmitCount = 0
        var upcomingExamCount = 0
        var completedExamCount = 0
        var overdueCount = 0
        val timeline = mutableListOf<DashboardDeadlineItem>()

        for (item in jobsWithExams) {
            val job = item.job
            val appStatus = ApplicationStatus.fromKey(job.applicationStatus)
            val admitStatus = AdmitCardStatus.fromKey(job.admitCardStatus)
            val category = JobCategory.fromKey(job.category)

            if (!job.isCompleted && !appStatus.isTerminalCancelled() &&
                (appStatus.isActiveApplication() || appStatus.isSubmittedOrComplete())
            ) {
                inProgressCount++
            }

            // Application Deadline
            if (!appStatus.isTerminalCancelled() && DateUtils.isValidIsoDate(job.applicationDeadline)) {
                val appDone = job.isCompleted || appStatus.isSubmittedOrComplete()
                val diff = DateUtils.daysUntil(job.applicationDeadline, today) ?: 0L
                val urgency = DateUtils.classifyUrgency(job.applicationDeadline, appDone, today)

                if (!appDone && diff >= 0) upcomingAppCount++
                if (!appDone && diff < 0) overdueCount++

                if (!appDone || diff >= -7) {
                    timeline.add(
                        DashboardDeadlineItem(
                            uniqueKey = "APP_${job.id}",
                            jobId = job.id,
                            organizationName = job.organizationName,
                            positionTitle = job.positionTitle,
                            category = category,
                            eventType = ReminderEventType.APPLICATION_DEADLINE,
                            dateIso = job.applicationDeadline,
                            daysDiff = diff,
                            urgency = urgency
                        )
                    )
                }
            }

            // Admit Card Deadline
            if (!appStatus.isTerminalCancelled() && DateUtils.isValidIsoDate(job.admitCardDeadline)) {
                val admitDone = job.isCompleted || admitStatus == AdmitCardStatus.DOWNLOADED
                val diff = DateUtils.daysUntil(job.admitCardDeadline, today) ?: 0L
                val urgency = DateUtils.classifyUrgency(job.admitCardDeadline, admitDone, today)

                if (!admitDone && diff >= 0) upcomingAdmitCount++
                if (!admitDone && diff < 0) overdueCount++

                if (!admitDone || diff >= -7) {
                    timeline.add(
                        DashboardDeadlineItem(
                            uniqueKey = "ADMIT_${job.id}",
                            jobId = job.id,
                            organizationName = job.organizationName,
                            positionTitle = job.positionTitle,
                            category = category,
                            eventType = ReminderEventType.ADMIT_CARD_DEADLINE,
                            dateIso = job.admitCardDeadline,
                            daysDiff = diff,
                            urgency = urgency
                        )
                    )
                }
            }

            // Exams
            for (exam in item.exams) {
                if (exam.isCompleted) {
                    completedExamCount++
                }
                if (DateUtils.isValidIsoDate(exam.examDate)) {
                    val diff = DateUtils.daysUntil(exam.examDate, today) ?: 0L
                    val examDone = exam.isCompleted || job.isCompleted
                    val urgency = DateUtils.classifyUrgency(exam.examDate, examDone, today)

                    if (!examDone && !appStatus.isTerminalCancelled()) {
                        if (diff >= 0) upcomingExamCount++ else overdueCount++
                    }

                    if (!appStatus.isTerminalCancelled() && (!examDone || diff >= -7)) {
                        timeline.add(
                            DashboardDeadlineItem(
                                uniqueKey = "EXAM_${exam.id}",
                                jobId = job.id,
                                organizationName = job.organizationName,
                                positionTitle = job.positionTitle,
                                category = category,
                                eventType = ReminderEventType.EXAM_DATE,
                                examType = ExamType.fromKey(exam.examType),
                                dateIso = exam.examDate,
                                daysDiff = diff,
                                urgency = urgency,
                                subtitleExtra = exam.examStartTime
                            )
                        )
                    }
                }
            }
        }

        // Sort upcoming & overdue items cleanly:
        // Active (non-completed) nearest date first (overdue & upcoming in chronological order), completed items after.
        val sortedTimeline = timeline.sortedWith(
            compareBy<DashboardDeadlineItem> { it.urgency == UrgencyLevel.COMPLETED }
                .thenBy { it.dateIso }
        )

        return DashboardUiState(
            totalApplications = jobsWithExams.size,
            inProgress = inProgressCount,
            upcomingAppDeadlines = upcomingAppCount,
            upcomingAdmitDeadlines = upcomingAdmitCount,
            upcomingExams = upcomingExamCount,
            completedExams = completedExamCount,
            overdueTasks = overdueCount,
            upcomingDeadlines = sortedTimeline,
            isEmpty = jobsWithExams.isEmpty()
        )
    }
}
