package com.example.domain.model

import com.example.ui.theme.AppThemeMode

enum class ProjectStatus(val code: String) {
    ACTIVE("ACTIVE"),
    ON_HOLD("ON_HOLD"),
    COMPLETED("COMPLETED"),
    ARCHIVED("ARCHIVED");

    companion object {
        fun fromCode(code: String): ProjectStatus =
            entries.firstOrNull { it.code == code } ?: ACTIVE
    }
}

enum class TaskPriority(val code: String, val weight: Int) {
    HIGH("HIGH", 3),
    MEDIUM("MEDIUM", 2),
    LOW("LOW", 1);

    companion object {
        fun fromCode(code: String): TaskPriority =
            entries.firstOrNull { it.code == code } ?: MEDIUM
    }
}

enum class TaskStatus(val code: String) {
    TODO("TODO"),
    IN_PROGRESS("IN_PROGRESS"),
    COMPLETED("COMPLETED");

    companion object {
        fun fromCode(code: String): TaskStatus =
            entries.firstOrNull { it.code == code } ?: TODO
    }
}

enum class TaskRecurrence(val code: String) {
    NONE("NONE"),
    DAILY("DAILY"),
    WEEKLY("WEEKLY"),
    MONTHLY("MONTHLY");

    companion object {
        fun fromCode(code: String): TaskRecurrence =
            entries.firstOrNull { it.code == code } ?: NONE
    }
}

enum class AppLanguage(val code: String) {
    ENGLISH("en"),
    ARABIC("ar");

    companion object {
        fun fromCode(code: String): AppLanguage =
            entries.firstOrNull { it.code == code } ?: ENGLISH
    }
}

enum class WeekStartDay(val dayOfWeekValue: Int) {
    SATURDAY(6),
    SUNDAY(7),
    MONDAY(1);

    companion object {
        fun fromValue(value: Int): WeekStartDay =
            entries.firstOrNull { it.dayOfWeekValue == value } ?: MONDAY
    }
}

data class UserPreferences(
    val displayName: String = "Adem",
    val language: AppLanguage = AppLanguage.ENGLISH,
    val themeMode: AppThemeMode = AppThemeMode.DARK,
    val notificationsEnabled: Boolean = true,
    val weekStartDay: WeekStartDay = WeekStartDay.SATURDAY
)

data class ProjectWithProgress(
    val id: Long,
    val name: String,
    val description: String,
    val colorHex: String,
    val iconKey: String,
    val createdAt: Long,
    val deadline: Long?,
    val status: ProjectStatus,
    val totalTasks: Int,
    val completedTasks: Int,
    val overdueTasks: Int
) {
    val progress: Float
        get() = if (totalTasks == 0) 0f else completedTasks.toFloat() / totalTasks.toFloat()
    val progressPercent: Int
        get() = (progress * 100).toInt()
}

data class TaskItem(
    val id: Long,
    val title: String,
    val description: String,
    val projectId: Long?,
    val projectName: String?,
    val projectColorHex: String?,
    val priority: TaskPriority,
    val status: TaskStatus,
    val dueDate: Long?,
    val dueTimeMinutes: Int?,
    val reminderEnabled: Boolean,
    val recurrence: TaskRecurrence,
    val createdAt: Long,
    val completedAt: Long?,
    val subtaskTotal: Int,
    val subtaskCompleted: Int,
    val noteCount: Int,
    val isOverdue: Boolean
) {
    val isCompleted: Boolean get() = status == TaskStatus.COMPLETED
}

data class DashboardSummary(
    val activeProjects: Int = 0,
    val totalTasks: Int = 0,
    val completedTasks: Int = 0,
    val pendingTasks: Int = 0,
    val overdueTasks: Int = 0,
    val productivityPercent: Int = 0
)

data class TaskTemplate(
    val titleEn: String,
    val titleAr: String,
    val descriptionEn: String,
    val descriptionAr: String,
    val priority: TaskPriority,
    val recurrence: TaskRecurrence = TaskRecurrence.NONE
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
