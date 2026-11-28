package com.example.ui.screens.settings

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.i18n.AppStrings
import com.example.core.model.AppLanguage
import com.example.core.model.ThemeMode
import com.example.core.preferences.PreferencesManager
import com.example.core.preferences.UserPreferences
import com.example.data.backup.BackupManager
import com.example.notifications.ReminderScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SettingsViewModel(
    private val preferencesManager: PreferencesManager,
    private val backupManager: BackupManager,
    private val reminderScheduler: ReminderScheduler
) : ViewModel() {

    val preferences: StateFlow<UserPreferences> = preferencesManager.preferencesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = UserPreferences()
        )

    private val _messages = MutableSharedFlow<String>()
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            preferencesManager.setLanguage(language)
            reminderScheduler.rescheduleAll()
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            preferencesManager.setThemeMode(mode)
        }
    }

    fun toggleLeadDay(day: Int) {
        viewModelScope.launch {
            preferencesManager.toggleLeadDay(day)
            reminderScheduler.rescheduleAll()
        }
    }

    fun setRemindOnEventDay(enabled: Boolean) {
        viewModelScope.launch {
            preferencesManager.setRemindOnEventDay(enabled)
            reminderScheduler.rescheduleAll()
        }
    }

    fun setReminderTime(hour: Int, minute: Int) {
        viewModelScope.launch {
            preferencesManager.setReminderTime(hour, minute)
            reminderScheduler.rescheduleAll()
        }
    }

    fun exportJsonBackup(uri: Uri, strings: AppStrings) {
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) { backupManager.exportJsonToUri(uri) }
            _messages.emit(if (ok) strings.backupSuccessMsg else strings.backupErrorMsg)
        }
    }

    fun restoreJsonBackup(uri: Uri, strings: AppStrings) {
        viewModelScope.launch {
            val summary = withContext(Dispatchers.IO) { backupManager.restoreFromUri(uri) }
            if (summary != null) {
                _messages.emit(strings.restoreSuccessMsg(summary.jobsRestoredOrMerged, summary.examsRestoredOrMerged))
            } else {
                _messages.emit(strings.backupErrorMsg)
            }
        }
    }

    fun exportCsv(uri: Uri, strings: AppStrings) {
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) { backupManager.exportCsvToUri(uri) }
            _messages.emit(if (ok) strings.csvSuccessMsg else strings.backupErrorMsg)
        }
    }
}
