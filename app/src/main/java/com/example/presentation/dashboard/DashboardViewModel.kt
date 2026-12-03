package com.example.presentation.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.entity.ProjectEntity
import com.example.data.entity.TaskEntity
import com.example.data.local.PreferencesManager
import com.example.data.repository.DeletedTaskSnapshot
import com.example.data.repository.PocketOpsRepository
import com.example.domain.model.DashboardSummary
import com.example.domain.model.ProjectStatus
import com.example.domain.model.ProjectWithProgress
import com.example.domain.model.TaskItem
import com.example.domain.model.UiState
import com.example.domain.model.UserPreferences
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DashboardContent(
    val summary: DashboardSummary,
    val activeProjects: List<ProjectWithProgress>,
    val allProjectsRaw: List<ProjectEntity>,
    val upcomingTasks: List<TaskItem>,
    val userPreferences: UserPreferences
)

class DashboardViewModel(
    private val repository: PocketOpsRepository,
    preferencesManager: PreferencesManager
) : ViewModel() {

    val uiState: StateFlow<UiState<DashboardContent>> = combine(
        repository.dashboardSummary,
        repository.projectsWithProgress,
        repository.allProjectsRaw,
        repository.taskItems,
        preferencesManager.userPreferences
    ) { summary, projects, rawProjects, tasks, prefs ->
        val activeProjects = projects.filter { it.status == ProjectStatus.ACTIVE }
        val upcoming = tasks
            .filter { !it.isCompleted }
            .sortedWith(
                compareBy<TaskItem> { it.dueDate ?: Long.MAX_VALUE }
                    .thenByDescending { it.priority.weight }
                    .thenByDescending { it.createdAt }
            )
            .take(6)

        UiState.Success(
            DashboardContent(
                summary = summary,
                activeProjects = activeProjects,
                allProjectsRaw = rawProjects,
                upcomingTasks = upcoming,
                userPreferences = prefs
            )
        ) as UiState<DashboardContent>
    }.catch { error ->
        emit(UiState.Error(error.message ?: "Failed to load dashboard"))
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = UiState.Loading
    )

    fun saveProject(project: ProjectEntity, onComplete: () -> Unit) {
        viewModelScope.launch {
            repository.saveProject(project)
            onComplete()
        }
    }

    fun saveTask(task: TaskEntity, onComplete: () -> Unit) {
        viewModelScope.launch {
            repository.saveTask(task)
            onComplete()
        }
    }

    fun toggleTaskCompletion(taskId: Long, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val completed = repository.toggleTaskCompletion(taskId)
            onResult(completed)
        }
    }

    fun deleteTask(taskId: Long, onDeleted: (DeletedTaskSnapshot) -> Unit) {
        viewModelScope.launch {
            val snapshot = repository.deleteTaskWithSnapshot(taskId)
            if (snapshot != null) {
                onDeleted(snapshot)
            }
        }
    }

    fun restoreDeletedTask(snapshot: DeletedTaskSnapshot) {
        viewModelScope.launch {
            repository.restoreDeletedTask(snapshot)
        }
    }

    fun observeSubtasks(taskId: Long) = repository.observeSubtasksForTask(taskId)
    fun observeNotes(taskId: Long) = repository.observeNotesForTask(taskId)

    fun addSubtask(taskId: Long, title: String) {
        viewModelScope.launch { repository.addSubtask(taskId, title) }
    }

    fun toggleSubtask(subtask: com.example.data.entity.SubtaskEntity) {
        viewModelScope.launch { repository.toggleSubtask(subtask) }
    }

    fun deleteSubtask(subtaskId: Long) {
        viewModelScope.launch { repository.deleteSubtask(subtaskId) }
    }

    fun addNote(taskId: Long, content: String) {
        viewModelScope.launch { repository.addTaskNote(taskId, content) }
    }

    fun deleteNote(noteId: Long) {
        viewModelScope.launch { repository.deleteTaskNote(noteId) }
    }

    suspend fun getTaskEntity(taskId: Long): TaskEntity? = repository.getTaskById(taskId)

    class Factory(
        private val repository: PocketOpsRepository,
        private val preferencesManager: PreferencesManager
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return DashboardViewModel(repository, preferencesManager) as T
        }
    }
}
