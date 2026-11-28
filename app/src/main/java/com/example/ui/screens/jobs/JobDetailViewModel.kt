package com.example.ui.screens.jobs

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.entity.JobWithExams
import com.example.data.repository.JobRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class JobDetailViewModel(
    private val repository: JobRepository,
    private val jobId: Long
) : ViewModel() {

    val jobWithExams: StateFlow<JobWithExams?> = repository.observeJobWithExams(jobId)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    fun markAdmitCardDownloaded() {
        viewModelScope.launch {
            repository.markAdmitCardDownloaded(jobId)
        }
    }

    fun markApplicationCompleted() {
        viewModelScope.launch {
            repository.markApplicationCompleted(jobId)
        }
    }

    fun toggleExamCompleted(examId: Long, completed: Boolean) {
        viewModelScope.launch {
            repository.toggleExamCompleted(examId, completed)
        }
    }

    fun deleteExam(examId: Long) {
        viewModelScope.launch {
            repository.deleteExam(examId)
        }
    }

    fun deleteJob(onDeleted: () -> Unit) {
        viewModelScope.launch {
            repository.deleteJob(jobId)
            onDeleted()
        }
    }
}
