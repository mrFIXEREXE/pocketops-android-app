package com.example.presentation.calendar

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
import com.example.domain.model.UiState
import com.example.domain.model.WeekStartDay
import com.example.domain.usecase.DashboardCalculator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

enum class CalendarViewMode { MONTH, WEEK, DAY }

data class CalendarScreenContent(
    val selectedDateMillis: Long,
    val displayedMonthYear: Pair<Int, Int>, // (month 0-11, year)
    val viewMode: CalendarViewMode,
    val weekStartDay: WeekStartDay,
    val tasksByDayMillis: Map<Long, List<TaskItem>>,
    val selectedDayTasks: List<TaskItem>,
    val projects: List<ProjectEntity>,
    val isArabic: Boolean
)

class CalendarViewModel(
    private val repository: PocketOpsRepository,
    preferencesManager: PreferencesManager
) : ViewModel() {

    private val initialCal = Calendar.getInstance()
    private val selectedDateMillis = MutableStateFlow(
        DashboardCalculator.startOfDayMillis(initialCal.timeInMillis)
    )
    private val displayedMonthYear = MutableStateFlow(
        initialCal.get(Calendar.MONTH) to initialCal.get(Calendar.YEAR)
    )
    private val viewMode = MutableStateFlow(CalendarViewMode.MONTH)

    val uiState: StateFlow<UiState<CalendarScreenContent>> = combine(
        repository.taskItems,
        repository.allProjectsRaw,
        preferencesManager.userPreferences,
        selectedDateMillis,
        combine(displayedMonthYear, viewMode) { m, v -> m to v }
    ) { tasks, projects, prefs, selDate, (monthYear, mode) ->
        val grouped = tasks
            .filter { it.dueDate != null }
            .groupBy { DashboardCalculator.startOfDayMillis(it.dueDate!!) }

        val selectedTasks = grouped[selDate].orEmpty()
            .sortedWith(compareBy<TaskItem> { it.isCompleted }.thenBy { it.dueTimeMinutes ?: Int.MAX_VALUE })

        UiState.Success(
            CalendarScreenContent(
                selectedDateMillis = selDate,
                displayedMonthYear = monthYear,
                viewMode = mode,
                weekStartDay = prefs.weekStartDay,
                tasksByDayMillis = grouped,
                selectedDayTasks = selectedTasks,
                projects = projects,
                isArabic = prefs.language == AppLanguage.ARABIC
            )
        ) as UiState<CalendarScreenContent>
    }.catch { error ->
        emit(UiState.Error(error.message ?: "Failed to load calendar"))
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = UiState.Loading
    )

    fun selectDate(dayMillis: Long) {
        val normalized = DashboardCalculator.startOfDayMillis(dayMillis)
        selectedDateMillis.value = normalized
        val cal = Calendar.getInstance().apply { timeInMillis = normalized }
        displayedMonthYear.value = cal.get(Calendar.MONTH) to cal.get(Calendar.YEAR)
    }

    fun jumpToToday() {
        selectDate(System.currentTimeMillis())
    }

    fun shiftMonth(delta: Int) {
        val (month, year) = displayedMonthYear.value
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month)
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, delta)
        }
        displayedMonthYear.value = cal.get(Calendar.MONTH) to cal.get(Calendar.YEAR)
    }

    fun setViewMode(mode: CalendarViewMode) {
        viewMode.value = mode
    }

    fun saveTask(task: TaskEntity, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveTask(task)
            onComplete()
        }
    }

    fun toggleTaskCompletion(taskId: Long) {
        viewModelScope.launch { repository.toggleTaskCompletion(taskId) }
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
            return CalendarViewModel(repository, preferencesManager) as T
        }
    }
}
