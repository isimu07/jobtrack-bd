package com.example.ui.screens.jobs

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.i18n.AppStrings
import com.example.core.model.ExamType
import com.example.core.util.DateUtils
import com.example.data.local.entity.ExamScheduleEntity
import com.example.data.repository.JobRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ExamFormState(
    val id: Long = 0L,
    val syncUuid: String? = null,
    val createdAt: Long = 0L,
    val jobId: Long = 0L,
    val examType: ExamType = ExamType.PRELIMINARY,
    val examDate: String = "",
    val examStartTime: String = "10:00",
    val examEndTime: String = "",
    val examVenue: String = "",
    val examInstructions: String = "",
    val examNoticeUrl: String = "",
    val admitCardRequired: Boolean = true,
    val isCompleted: Boolean = false,
    val dateError: String? = null,
    val timeError: String? = null,
    val isSaving: Boolean = false
)

class ExamFormViewModel(
    private val repository: JobRepository,
    private val jobId: Long,
    private val editExamId: Long?
) : ViewModel() {

    private val _state = MutableStateFlow(ExamFormState(jobId = jobId))
    val state: StateFlow<ExamFormState> = _state.asStateFlow()

    init {
        if (editExamId != null && editExamId > 0L) {
            viewModelScope.launch {
                val existing = repository.getExamById(editExamId)
                if (existing != null) {
                    _state.update {
                        it.copy(
                            id = existing.id,
                            syncUuid = existing.syncUuid,
                            createdAt = existing.createdAt,
                            jobId = existing.jobId,
                            examType = ExamType.fromKey(existing.examType),
                            examDate = existing.examDate,
                            examStartTime = existing.examStartTime,
                            examEndTime = existing.examEndTime,
                            examVenue = existing.examVenue,
                            examInstructions = existing.examInstructions,
                            examNoticeUrl = existing.examNoticeUrl,
                            admitCardRequired = existing.admitCardRequired,
                            isCompleted = existing.isCompleted
                        )
                    }
                }
            }
        }
    }

    fun update(transform: (ExamFormState) -> ExamFormState) {
        _state.update(transform)
    }

    fun save(strings: AppStrings, onSaved: () -> Unit) {
        val current = _state.value
        val dateErr = if (!DateUtils.isValidIsoDate(current.examDate)) strings.errExamDateRequired else null
        val timeErr = if (!DateUtils.validateTimeOrder(current.examStartTime, current.examEndTime)) {
            strings.errExamTimeOrder
        } else null

        if (dateErr != null || timeErr != null) {
            _state.update { it.copy(dateError = dateErr, timeError = timeErr) }
            return
        }

        _state.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val base = ExamScheduleEntity(
                id = current.id,
                jobId = jobId,
                examType = current.examType.key,
                examDate = current.examDate.trim(),
                examStartTime = current.examStartTime.ifBlank { "10:00" },
                examEndTime = current.examEndTime.trim(),
                examVenue = current.examVenue.trim(),
                examInstructions = current.examInstructions.trim(),
                examNoticeUrl = current.examNoticeUrl.trim(),
                admitCardRequired = current.admitCardRequired,
                isCompleted = current.isCompleted
            )
            val entity = if (current.syncUuid != null) {
                base.copy(syncUuid = current.syncUuid, createdAt = current.createdAt)
            } else {
                base
            }
            repository.saveExam(entity)
            _state.update { it.copy(isSaving = false) }
            onSaved()
        }
    }
}
