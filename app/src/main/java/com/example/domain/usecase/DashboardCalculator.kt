package com.example.domain.usecase

import com.example.data.entity.ProjectEntity
import com.example.data.entity.SubtaskEntity
import com.example.data.entity.TaskEntity
import com.example.data.entity.TaskNoteEntity
import com.example.domain.model.DashboardSummary
import com.example.domain.model.ProjectStatus
import com.example.domain.model.ProjectWithProgress
import com.example.domain.model.TaskItem
import com.example.domain.model.TaskPriority
import com.example.domain.model.TaskRecurrence
import com.example.domain.model.TaskStatus
import java.util.Calendar

object DashboardCalculator {

    fun startOfDayMillis(timeMillis: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = timeMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun isTaskOverdue(task: TaskEntity, nowMillis: Long = System.currentTimeMillis()): Boolean {
        if (task.status == TaskStatus.COMPLETED.code) return false
        val due = task.dueDate ?: return false
        val dueDayStart = startOfDayMillis(due)
        val todayStart = startOfDayMillis(nowMillis)
        if (dueDayStart < todayStart) return true
        if (dueDayStart > todayStart) return false
        val minutes = task.dueTimeMinutes ?: return false
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val nowMinutes = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        return minutes < nowMinutes
    }

    fun computeDashboardSummary(
        projects: List<ProjectEntity>,
        tasks: List<TaskEntity>,
        nowMillis: Long = System.currentTimeMillis()
    ): DashboardSummary {
        val activeProjects = projects.count { it.status == ProjectStatus.ACTIVE.code }
        val totalTasks = tasks.size
        val completedTasks = tasks.count { it.status == TaskStatus.COMPLETED.code }
        val pendingTasks = totalTasks - completedTasks
        val overdueTasks = tasks.count { isTaskOverdue(it, nowMillis) }
        val productivityPercent = if (totalTasks == 0) 0 else ((completedTasks * 100f) / totalTasks).toInt()
        return DashboardSummary(
            activeProjects = activeProjects,
            totalTasks = totalTasks,
            completedTasks = completedTasks,
            pendingTasks = pendingTasks,
            overdueTasks = overdueTasks,
            productivityPercent = productivityPercent
        )
    }

    fun mapProjectsWithProgress(
        projects: List<ProjectEntity>,
        tasks: List<TaskEntity>,
        nowMillis: Long = System.currentTimeMillis()
    ): List<ProjectWithProgress> {
        val tasksByProject = tasks.groupBy { it.projectId }
        return projects.map { project ->
            val projectTasks = tasksByProject[project.id].orEmpty()
            val completedCount = projectTasks.count { it.status == TaskStatus.COMPLETED.code }
            val overdueCount = projectTasks.count { isTaskOverdue(it, nowMillis) }
            ProjectWithProgress(
                id = project.id,
                name = project.name,
                description = project.description,
                colorHex = project.color,
                iconKey = project.iconKey,
                createdAt = project.createdAt,
                deadline = project.deadline,
                status = ProjectStatus.fromCode(project.status),
                totalTasks = projectTasks.size,
                completedTasks = completedCount,
                overdueTasks = overdueCount
            )
        }
    }

    fun mapTaskItems(
        tasks: List<TaskEntity>,
        projects: List<ProjectEntity>,
        subtasks: List<SubtaskEntity>,
        notes: List<TaskNoteEntity>,
        nowMillis: Long = System.currentTimeMillis()
    ): List<TaskItem> {
        val projectMap = projects.associateBy { it.id }
        val subtasksByTask = subtasks.groupBy { it.taskId }
        val notesByTask = notes.groupBy { it.taskId }
        return tasks.map { task ->
            val project = task.projectId?.let { projectMap[it] }
            val taskSubtasks = subtasksByTask[task.id].orEmpty()
            val taskNotes = notesByTask[task.id].orEmpty()
            TaskItem(
                id = task.id,
                title = task.title,
                description = task.description,
                projectId = task.projectId,
                projectName = project?.name,
                projectColorHex = project?.color,
                priority = TaskPriority.fromCode(task.priority),
                status = TaskStatus.fromCode(task.status),
                dueDate = task.dueDate,
                dueTimeMinutes = task.dueTimeMinutes,
                reminderEnabled = task.reminderEnabled,
                recurrence = TaskRecurrence.fromCode(task.recurrence),
                createdAt = task.createdAt,
                completedAt = task.completedAt,
                subtaskTotal = taskSubtasks.size,
                subtaskCompleted = taskSubtasks.count { it.isCompleted },
                noteCount = taskNotes.size,
                isOverdue = isTaskOverdue(task, nowMillis)
            )
        }
    }

    fun nextRecurrenceDueDate(currentDueDate: Long?, recurrence: TaskRecurrence): Long {
        val base = currentDueDate ?: startOfDayMillis(System.currentTimeMillis())
        val cal = Calendar.getInstance().apply { timeInMillis = base }
        when (recurrence) {
            TaskRecurrence.DAILY -> cal.add(Calendar.DAY_OF_YEAR, 1)
            TaskRecurrence.WEEKLY -> cal.add(Calendar.WEEK_OF_YEAR, 1)
            TaskRecurrence.MONTHLY -> cal.add(Calendar.MONTH, 1)
            TaskRecurrence.NONE -> Unit
        }
        return startOfDayMillis(cal.timeInMillis)
    }
}
