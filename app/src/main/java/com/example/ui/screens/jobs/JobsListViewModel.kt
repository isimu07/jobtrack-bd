package com.example.ui.screens.jobs

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.model.ApplicationStatus
import com.example.core.model.ExamType
import com.example.core.model.JobCategory
import com.example.core.model.JobFilter
import com.example.core.model.JobSort
import com.example.core.util.DateUtils
import com.example.data.local.entity.JobWithExams
import com.example.data.repository.JobRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class JobsListUiState(
    val searchQuery: String = "",
    val selectedFilter: JobFilter = JobFilter.ALL,
    val selectedSort: JobSort = JobSort.NEAREST_DEADLINE,
    val jobs: List<JobWithExams> = emptyList(),
    val totalCount: Int = 0
)

class JobsListViewModel(repository: JobRepository) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val selectedFilter = MutableStateFlow(JobFilter.ALL)
    private val selectedSort = MutableStateFlow(JobSort.NEAREST_DEADLINE)

    val uiState: StateFlow<JobsListUiState> = combine(
        repository.allJobsWithExams,
        searchQuery,
        selectedFilter,
        selectedSort
    ) { allJobs, query, filter, sort ->
        val today = DateUtils.todayIso()
        val q = query.trim().lowercase()

        val filtered = allJobs.filter { item ->
            val job = item.job
            val appStatus = ApplicationStatus.fromKey(job.applicationStatus)
            val category = JobCategory.fromKey(job.category)

            val matchesSearch = if (q.isEmpty()) {
                true
            } else {
                job.organizationName.lowercase().contains(q) ||
                    job.positionTitle.lowercase().contains(q) ||
                    job.circularNumber.lowercase().contains(q) ||
                    item.exams.any { exam ->
                        val type = ExamType.fromKey(exam.examType)
                        type.name.lowercase().contains(q)
                    }
            }

            val matchesFilter = when (filter) {
                JobFilter.ALL -> true
                JobFilter.GOVERNMENT -> category == JobCategory.GOVERNMENT
                JobFilter.BANK -> category == JobCategory.BANK
                JobFilter.PRIVATE -> category == JobCategory.PRIVATE
                JobFilter.APPLIED -> appStatus.isSubmittedOrComplete()
                JobFilter.NOT_APPLIED -> !appStatus.isSubmittedOrComplete() && !appStatus.isTerminalCancelled()
                JobFilter.UPCOMING_EXAMS -> item.exams.any {
                    !it.isCompleted && (DateUtils.daysUntil(it.examDate, today) ?: -1L) >= 0L
                }
                JobFilter.COMPLETED_EXAMS -> item.exams.any { it.isCompleted }
                JobFilter.OVERDUE -> {
                    val appOverdue = !job.isCompleted && !appStatus.isSubmittedOrComplete() &&
                        !appStatus.isTerminalCancelled() &&
                        (DateUtils.daysUntil(job.applicationDeadline, today) ?: 0L) < 0L
                    val admitOverdue = !job.isCompleted && !appStatus.isTerminalCancelled() &&
                        job.admitCardDeadline.isNotBlank() &&
                        (DateUtils.daysUntil(job.admitCardDeadline, today) ?: 0L) < 0L
                    val examOverdue = !job.isCompleted && item.exams.any {
                        !it.isCompleted && (DateUtils.daysUntil(it.examDate, today) ?: 0L) < 0L
                    }
                    appOverdue || admitOverdue || examOverdue
                }
            }

            matchesSearch && matchesFilter
        }

        val sorted = when (sort) {
            JobSort.NEAREST_DEADLINE -> filtered.sortedBy { it.job.applicationDeadline }
            JobSort.LATEST_CIRCULAR -> filtered.sortedByDescending {
                it.job.circularPublicationDate.ifBlank { it.job.applicationDeadline }
            }
            JobSort.ORGANIZATION_NAME -> filtered.sortedBy { it.job.organizationName.lowercase() }
            JobSort.EXAM_DATE -> filtered.sortedBy { item ->
                item.exams
                    .filter { !it.isCompleted }
                    .minOfOrNull { it.examDate }
                    ?: item.exams.minOfOrNull { it.examDate }
                    ?: "9999-12-31"
            }
        }

        JobsListUiState(
            searchQuery = query,
            selectedFilter = filter,
            selectedSort = sort,
            jobs = sorted,
            totalCount = allJobs.size
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = JobsListUiState()
    )

    fun onSearchQueryChanged(query: String) {
        searchQuery.value = query
    }

    fun onFilterSelected(filter: JobFilter) {
        selectedFilter.value = filter
    }

    fun onSortSelected(sort: JobSort) {
        selectedSort.value = sort
    }
}
