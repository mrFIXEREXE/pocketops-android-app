package com.example.presentation.statistics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.PreferencesManager
import com.example.data.repository.PocketOpsRepository
import com.example.domain.model.ProjectStatus
import com.example.domain.model.TaskPriority
import com.example.domain.model.UiState
import com.example.domain.model.WeekStartDay
import com.example.domain.usecase.DashboardCalculator
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class ChartBarPoint(
    val label: String,
    val count: Int
)

data class PriorityBreakdown(
    val priority: TaskPriority,
    val count: Int,
    val fraction: Float
)

data class StatisticsContent(
    val totalTasks: Int,
    val completedTasks: Int,
    val overdueTasks: Int,
    val completionRatePercent: Int,
    val completedProjects: Int,
    val totalProjects: Int,
    val weeklySeries: List<ChartBarPoint>,
    val monthlySeries: List<ChartBarPoint>,
    val priorityBreakdown: List<PriorityBreakdown>
)

class StatisticsViewModel(
    repository: PocketOpsRepository,
    preferencesManager: PreferencesManager
) : ViewModel() {

    val uiState: StateFlow<UiState<StatisticsContent>> = combine(
        repository.allProjectsRaw,
        repository.taskItems,
        preferencesManager.userPreferences
    ) { projects, tasks, prefs ->
        val totalTasks = tasks.size
        val completedTasks = tasks.count { it.isCompleted }
        val overdueTasks = tasks.count { it.isOverdue }
        val completionRate = if (totalTasks == 0) 0 else ((completedTasks * 100f) / totalTasks).toInt()
        val completedProjects = projects.count { it.status == ProjectStatus.COMPLETED.code }

        val completedDayCounts = tasks
            .filter { it.isCompleted && it.completedAt != null }
            .groupBy { DashboardCalculator.startOfDayMillis(it.completedAt!!) }
            .mapValues { it.value.size }

        val weeklySeries = buildWeeklySeries(prefs.weekStartDay, completedDayCounts)
        val monthlySeries = buildMonthlySeries(completedDayCounts)

        val priorityBreakdown = listOf(
            TaskPriority.HIGH,
            TaskPriority.MEDIUM,
            TaskPriority.LOW
        ).map { pri ->
            val count = tasks.count { it.priority == pri }
            val fraction = if (totalTasks == 0) 0f else count.toFloat() / totalTasks.toFloat()
            PriorityBreakdown(priority = pri, count = count, fraction = fraction)
        }

        UiState.Success(
            StatisticsContent(
                totalTasks = totalTasks,
                completedTasks = completedTasks,
                overdueTasks = overdueTasks,
                completionRatePercent = completionRate,
                completedProjects = completedProjects,
                totalProjects = projects.size,
                weeklySeries = weeklySeries,
                monthlySeries = monthlySeries,
                priorityBreakdown = priorityBreakdown
            )
        ) as UiState<StatisticsContent>
    }.catch { error ->
        emit(UiState.Error(error.message ?: "Failed to load statistics"))
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = UiState.Loading
    )

    private fun buildWeeklySeries(
        weekStartDay: WeekStartDay,
        completedDayCounts: Map<Long, Int>
    ): List<ChartBarPoint> {
        val firstCalDay = when (weekStartDay) {
            WeekStartDay.SATURDAY -> Calendar.SATURDAY
            WeekStartDay.SUNDAY -> Calendar.SUNDAY
            WeekStartDay.MONDAY -> Calendar.MONDAY
        }
        val cal = Calendar.getInstance()
        val diff = (cal.get(Calendar.DAY_OF_WEEK) - firstCalDay + 7) % 7
        cal.add(Calendar.DAY_OF_YEAR, -diff)
        val dayFmt = SimpleDateFormat("EEE", Locale.getDefault())

        return List(7) {
            val dayStart = DashboardCalculator.startOfDayMillis(cal.timeInMillis)
            val label = dayFmt.format(cal.time)
            val count = completedDayCounts[dayStart] ?: 0
            cal.add(Calendar.DAY_OF_YEAR, 1)
            ChartBarPoint(label = label, count = count)
        }
    }

    private fun buildMonthlySeries(completedDayCounts: Map<Long, Int>): List<ChartBarPoint> {
        val today = DashboardCalculator.startOfDayMillis(System.currentTimeMillis())
        val cal = Calendar.getInstance().apply { timeInMillis = today }
        val currentMonth = cal.get(Calendar.MONTH)
        val currentYear = cal.get(Calendar.YEAR)

        val buckets = IntArray(4)
        completedDayCounts.forEach { (dayMillis, count) ->
            val c = Calendar.getInstance().apply { timeInMillis = dayMillis }
            if (c.get(Calendar.YEAR) == currentYear && c.get(Calendar.MONTH) == currentMonth) {
                val dom = c.get(Calendar.DAY_OF_MONTH)
                val weekIdx = ((dom - 1) / 7).coerceIn(0, 3)
                buckets[weekIdx] += count
            }
        }
        return listOf(
            ChartBarPoint("W1", buckets[0]),
            ChartBarPoint("W2", buckets[1]),
            ChartBarPoint("W3", buckets[2]),
            ChartBarPoint("W4+", buckets[3])
        )
    }

    class Factory(
        private val repository: PocketOpsRepository,
        private val preferencesManager: PreferencesManager
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return StatisticsViewModel(repository, preferencesManager) as T
        }
    }
}
