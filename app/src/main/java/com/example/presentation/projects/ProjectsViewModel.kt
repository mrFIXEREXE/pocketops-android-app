package com.example.presentation.projects

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.entity.ProjectEntity
import com.example.data.entity.SubtaskEntity
import com.example.data.entity.TaskEntity
import com.example.data.local.PreferencesManager
import com.example.data.repository.DeletedTaskSnapshot
import com.example.data.repository.PocketOpsRepository
import com.example.domain.model.AppLanguage
import com.example.domain.model.ProjectStatus
import com.example.domain.model.ProjectWithProgress
import com.example.domain.model.TaskItem
import com.example.domain.model.UiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ProjectsListContent(
    val projects: List<ProjectWithProgress>,
    val selectedFilter: ProjectStatus?
)

data class ProjectDetailContent(
    val project: ProjectWithProgress?,
    val projectEntity: ProjectEntity?,
    val tasks: List<TaskItem>,
    val allProjectsRaw: List<ProjectEntity>,
    val isArabic: Boolean
)

class ProjectsViewModel(
    private val repository: PocketOpsRepository,
    private val preferencesManager: PreferencesManager
) : ViewModel() {

    private val _selectedFilter = MutableStateFlow<ProjectStatus?>(null)
    val selectedFilter: StateFlow<ProjectStatus?> = _selectedFilter.asStateFlow()

    val uiState: StateFlow<UiState<ProjectsListContent>> = combine(
        repository.projectsWithProgress,
        _selectedFilter
    ) { projects, filter ->
        val filtered = if (filter == null) {
            projects.filter { it.status != ProjectStatus.ARCHIVED }
        } else {
            projects.filter { it.status == filter }
        }
        UiState.Success(ProjectsListContent(projects = filtered, selectedFilter = filter)) as UiState<ProjectsListContent>
    }.catch { error ->
        emit(UiState.Error(error.message ?: "Failed to load projects"))
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = UiState.Loading
    )

    fun setFilter(status: ProjectStatus?) {
        _selectedFilter.value = status
    }

    fun observeProjectDetail(projectId: Long) = combine(
        repository.observeProjectWithProgress(projectId),
        repository.observeTasksForProject(projectId),
        repository.allProjectsRaw,
        preferencesManager.userPreferences
    ) { project, tasks, rawProjects, prefs ->
        val entity = rawProjects.firstOrNull { it.id == projectId }
        ProjectDetailContent(
            project = project,
            projectEntity = entity,
            tasks = tasks,
            allProjectsRaw = rawProjects,
            isArabic = prefs.language == AppLanguage.ARABIC
        )
    }

    fun saveProject(project: ProjectEntity, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveProject(project)
            onComplete()
        }
    }

    fun setProjectStatus(projectId: Long, status: ProjectStatus, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            repository.setProjectStatus(projectId, status)
            onComplete()
        }
    }

    fun deleteProject(projectId: Long, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteProject(projectId)
            onComplete()
        }
    }

    fun saveTask(task: TaskEntity, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveTask(task)
            onComplete()
        }
    }

    fun toggleTaskCompletion(taskId: Long, onResult: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val completed = repository.toggleTaskCompletion(taskId)
            onResult(completed)
        }
    }

    fun deleteTask(taskId: Long, onDeleted: (DeletedTaskSnapshot) -> Unit) {
        viewModelScope.launch {
            val snapshot = repository.deleteTaskWithSnapshot(taskId)
            if (snapshot != null) onDeleted(snapshot)
        }
    }

    fun restoreDeletedTask(snapshot: DeletedTaskSnapshot) {
        viewModelScope.launch { repository.restoreDeletedTask(snapshot) }
    }

    suspend fun getProjectEntity(id: Long): ProjectEntity? = repository.getProjectById(id)
    suspend fun getTaskEntity(id: Long): TaskEntity? = repository.getTaskById(id)
    fun observeSubtasks(taskId: Long) = repository.observeSubtasksForTask(taskId)
    fun observeNotes(taskId: Long) = repository.observeNotesForTask(taskId)

    fun addSubtask(taskId: Long, title: String) {
        viewModelScope.launch { repository.addSubtask(taskId, title) }
    }

    fun toggleSubtask(subtask: SubtaskEntity) {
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

    class Factory(
        private val repository: PocketOpsRepository,
        private val preferencesManager: PreferencesManager
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ProjectsViewModel(repository, preferencesManager) as T
        }
    }
}
