package com.example.presentation.tasks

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
import com.example.domain.model.TaskItem
import com.example.domain.model.TaskPriority
import com.example.domain.model.UiState
import com.example.domain.usecase.DashboardCalculator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class TaskSmartFilter { ALL, TODAY, OVERDUE, UNASSIGNED, COMPLETED }
enum class TaskSortMode { DUE_DATE, PRIORITY, CREATED }

data class TasksFilterState(
    val query: String = "",
    val smartFilter: TaskSmartFilter = TaskSmartFilter.ALL,
    val priorityFilter: TaskPriority? = null,
    val sortMode: TaskSortMode = TaskSortMode.DUE_DATE
)

data class TasksScreenContent(
    val tasks: List<TaskItem>,
    val projects: List<ProjectEntity>,
    val filterState: TasksFilterState,
    val isArabic: Boolean
)

class TasksViewModel(
    private val repository: PocketOpsRepository,
    preferencesManager: PreferencesManager
) : ViewModel() {

    private val filterState = MutableStateFlow(TasksFilterState())

    val uiState: StateFlow<UiState<TasksScreenContent>> = combine(
        repository.taskItems,
        repository.allProjectsRaw,
        filterState,
        preferencesManager.userPreferences
    ) { allTasks, projects, filter, prefs ->
        val todayStart = DashboardCalculator.startOfDayMillis(System.currentTimeMillis())

        val filtered = allTasks.filter { task ->
            val matchesQuery = filter.query.isBlank() ||
                task.title.contains(filter.query, ignoreCase = true) ||
                task.description.contains(filter.query, ignoreCase = true) ||
                (task.projectName?.contains(filter.query, ignoreCase = true) == true)

            val matchesSmart = when (filter.smartFilter) {
                TaskSmartFilter.ALL -> true
                TaskSmartFilter.TODAY -> task.dueDate != null &&
                    DashboardCalculator.startOfDayMillis(task.dueDate) == todayStart
                TaskSmartFilter.OVERDUE -> task.isOverdue
                TaskSmartFilter.UNASSIGNED -> task.projectId == null
                TaskSmartFilter.COMPLETED -> task.isCompleted
            }

            val matchesPriority = filter.priorityFilter == null || task.priority == filter.priorityFilter

            matchesQuery && matchesSmart && matchesPriority
        }

        val sorted = when (filter.sortMode) {
            TaskSortMode.DUE_DATE -> filtered.sortedWith(
                compareBy<TaskItem> { it.isCompleted }
                    .thenBy { it.dueDate ?: Long.MAX_VALUE }
                    .thenByDescending { it.priority.weight }
            )
            TaskSortMode.PRIORITY -> filtered.sortedWith(
                compareBy<TaskItem> { it.isCompleted }
                    .thenByDescending { it.priority.weight }
                    .thenBy { it.dueDate ?: Long.MAX_VALUE }
            )
            TaskSortMode.CREATED -> filtered.sortedWith(
                compareBy<TaskItem> { it.isCompleted }
                    .thenByDescending { it.createdAt }
            )
        }

        UiState.Success(
            TasksScreenContent(
                tasks = sorted,
                projects = projects,
                filterState = filter,
                isArabic = prefs.language == AppLanguage.ARABIC
            )
        ) as UiState<TasksScreenContent>
    }.catch { error ->
        emit(UiState.Error(error.message ?: "Failed to load tasks"))
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = UiState.Loading
    )

    fun updateQuery(query: String) {
        filterState.value = filterState.value.copy(query = query)
    }

    fun updateSmartFilter(smartFilter: TaskSmartFilter) {
        filterState.value = filterState.value.copy(smartFilter = smartFilter)
    }

    fun updatePriorityFilter(priority: TaskPriority?) {
        filterState.value = filterState.value.copy(priorityFilter = priority)
    }

    fun updateSortMode(sortMode: TaskSortMode) {
        filterState.value = filterState.value.copy(sortMode = sortMode)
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
            return TasksViewModel(repository, preferencesManager) as T
        }
    }
}
