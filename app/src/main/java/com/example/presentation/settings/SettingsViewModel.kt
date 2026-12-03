package com.example.presentation.settings

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.PreferencesManager
import com.example.data.repository.BackupManager
import com.example.data.repository.PocketOpsRepository
import com.example.domain.model.AppLanguage
import com.example.domain.model.UserPreferences
import com.example.domain.model.WeekStartDay
import com.example.ui.theme.AppThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface BackupOperationState {
    data object Idle : BackupOperationState
    data object InProgress : BackupOperationState
    data class Failure(val errorMessage: String) : BackupOperationState
}

class SettingsViewModel(
    private val preferencesManager: PreferencesManager,
    private val repository: PocketOpsRepository,
    private val backupManager: BackupManager
) : ViewModel() {

    val preferences: StateFlow<UserPreferences> = preferencesManager.userPreferences
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = UserPreferences()
        )

    private val _backupState = MutableStateFlow<BackupOperationState>(BackupOperationState.Idle)
    val backupState: StateFlow<BackupOperationState> = _backupState.asStateFlow()

    fun updateDisplayName(name: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            preferencesManager.updateDisplayName(name)
            onDone()
        }
    }

    fun updateLanguage(language: AppLanguage) {
        viewModelScope.launch {
            preferencesManager.updateLanguage(language)
        }
    }

    fun updateThemeMode(mode: AppThemeMode) {
        viewModelScope.launch {
            preferencesManager.updateThemeMode(mode)
        }
    }

    fun updateNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesManager.updateNotificationsEnabled(enabled)
            repository.rescheduleAllReminders(enabled)
        }
    }

    fun updateWeekStartDay(day: WeekStartDay) {
        viewModelScope.launch {
            preferencesManager.updateWeekStartDay(day)
        }
    }

    fun exportBackup(uri: Uri, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _backupState.value = BackupOperationState.InProgress
            val result = backupManager.exportToUri(uri)
            result.fold(
                onSuccess = {
                    _backupState.value = BackupOperationState.Idle
                    onSuccess()
                },
                onFailure = { err ->
                    _backupState.value = BackupOperationState.Failure(
                        err.message ?: "Failed to export backup"
                    )
                }
            )
        }
    }

    fun restoreBackup(uri: Uri, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _backupState.value = BackupOperationState.InProgress
            val result = backupManager.restoreFromUri(uri)
            result.fold(
                onSuccess = {
                    val enabled = preferences.value.notificationsEnabled
                    repository.rescheduleAllReminders(enabled)
                    _backupState.value = BackupOperationState.Idle
                    onSuccess()
                },
                onFailure = { err ->
                    _backupState.value = BackupOperationState.Failure(
                        err.message ?: "Invalid PocketOps backup file"
                    )
                }
            )
        }
    }

    fun clearBackupError() {
        _backupState.value = BackupOperationState.Idle
    }

    class Factory(
        private val preferencesManager: PreferencesManager,
        private val repository: PocketOpsRepository,
        private val backupManager: BackupManager
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SettingsViewModel(preferencesManager, repository, backupManager) as T
        }
    }
}
