package com.example.ui.screens.notifications

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.preferences.PreferencesManager
import com.example.data.local.entity.NotificationLogEntity
import com.example.data.repository.JobRepository
import com.example.notifications.PlannedReminder
import com.example.notifications.ReminderScheduler
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class NotificationsUiState(
    val plannedReminders: List<PlannedReminder> = emptyList(),
    val deliveredLogs: List<NotificationLogEntity> = emptyList()
)

class NotificationsViewModel(
    private val repository: JobRepository,
    preferencesManager: PreferencesManager,
    private val reminderScheduler: ReminderScheduler
) : ViewModel() {

    val uiState: StateFlow<NotificationsUiState> = combine(
        repository.allJobsWithExams,
        preferencesManager.preferencesFlow,
        repository.notificationLogs
    ) { jobs, prefs, logs ->
        val sentKeys = logs.map { it.dedupeKey }.toSet()
        val planned = reminderScheduler.computePlannedReminders(jobs, prefs)
            .filter { it.dedupeKey !in sentKeys }
        NotificationsUiState(
            plannedReminders = planned,
            deliveredLogs = logs
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = NotificationsUiState()
    )

    fun canScheduleExactAlarms(): Boolean = reminderScheduler.canScheduleExactAlarms()

    fun clearHistory() {
        viewModelScope.launch {
            repository.clearNotificationHistory()
        }
    }
}
