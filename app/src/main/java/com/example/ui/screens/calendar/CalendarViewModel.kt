package com.example.ui.screens.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.model.ExamType
import com.example.core.model.ReminderEventType
import com.example.core.util.DateUtils
import com.example.data.local.entity.JobWithExams
import com.example.data.repository.JobRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.util.Calendar

data class CalendarEventItem(
    val uniqueKey: String,
    val jobId: Long,
    val dateIso: String,
    val eventType: ReminderEventType,
    val organizationName: String,
    val positionTitle: String,
    val examType: ExamType? = null,
    val examTime: String = "",
    val venue: String = ""
)

data class CalendarUiState(
    val currentYear: Int,
    val currentMonth: Int,
    val selectedDateIso: String,
    val eventsByDate: Map<String, List<CalendarEventItem>> = emptyMap(),
    val selectedDayEvents: List<CalendarEventItem> = emptyList()
)

class CalendarViewModel(repository: JobRepository) : ViewModel() {

    private val todayCal = Calendar.getInstance()
    private val currentYearMonth = MutableStateFlow(
        todayCal.get(Calendar.YEAR) to (todayCal.get(Calendar.MONTH) + 1)
    )
    private val selectedDateIso = MutableStateFlow(DateUtils.todayIso())

    val uiState: StateFlow<CalendarUiState> = combine(
        repository.allJobsWithExams,
        currentYearMonth,
        selectedDateIso
    ) { jobs, ym, selected ->
        val eventsMap = buildEventsMap(jobs)
        CalendarUiState(
            currentYear = ym.first,
            currentMonth = ym.second,
            selectedDateIso = selected,
            eventsByDate = eventsMap,
            selectedDayEvents = eventsMap[selected].orEmpty()
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = CalendarUiState(
            currentYear = todayCal.get(Calendar.YEAR),
            currentMonth = todayCal.get(Calendar.MONTH) + 1,
            selectedDateIso = DateUtils.todayIso()
        )
    )

    fun selectDate(iso: String) {
        selectedDateIso.value = iso
    }

    fun previousMonth() {
        val (y, m) = currentYearMonth.value
        currentYearMonth.value = if (m == 1) (y - 1) to 12 else y to (m - 1)
    }

    fun nextMonth() {
        val (y, m) = currentYearMonth.value
        currentYearMonth.value = if (m == 12) (y + 1) to 1 else y to (m + 1)
    }

    private fun buildEventsMap(jobs: List<JobWithExams>): Map<String, List<CalendarEventItem>> {
        val map = mutableMapOf<String, MutableList<CalendarEventItem>>()

        for (item in jobs) {
            val job = item.job
            if (DateUtils.isValidIsoDate(job.applicationDeadline)) {
                map.getOrPut(job.applicationDeadline) { mutableListOf() }.add(
                    CalendarEventItem(
                        uniqueKey = "CAL_APP_${job.id}",
                        jobId = job.id,
                        dateIso = job.applicationDeadline,
                        eventType = ReminderEventType.APPLICATION_DEADLINE,
                        organizationName = job.organizationName,
                        positionTitle = job.positionTitle
                    )
                )
            }
            if (DateUtils.isValidIsoDate(job.admitCardDeadline)) {
                map.getOrPut(job.admitCardDeadline) { mutableListOf() }.add(
                    CalendarEventItem(
                        uniqueKey = "CAL_ADMIT_${job.id}",
                        jobId = job.id,
                        dateIso = job.admitCardDeadline,
                        eventType = ReminderEventType.ADMIT_CARD_DEADLINE,
                        organizationName = job.organizationName,
                        positionTitle = job.positionTitle
                    )
                )
            }
            for (exam in item.exams) {
                if (DateUtils.isValidIsoDate(exam.examDate)) {
                    map.getOrPut(exam.examDate) { mutableListOf() }.add(
                        CalendarEventItem(
                            uniqueKey = "CAL_EXAM_${exam.id}",
                            jobId = job.id,
                            dateIso = exam.examDate,
                            eventType = ReminderEventType.EXAM_DATE,
                            organizationName = job.organizationName,
                            positionTitle = job.positionTitle,
                            examType = ExamType.fromKey(exam.examType),
                            examTime = exam.examStartTime,
                            venue = exam.examVenue
                        )
                    )
                }
            }
        }
        return map
    }
}
