package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.dao.ProjectDao
import com.example.data.dao.TaskDao
import com.example.data.entity.ProjectEntity
import com.example.data.entity.SubtaskEntity
import com.example.data.entity.TaskEntity
import com.example.data.entity.TaskNoteEntity
import com.example.data.entity.TaskReminderEntity
import com.example.data.local.PocketOpsDatabase
import com.example.data.local.PreferencesManager
import com.example.domain.model.DashboardSummary
import com.example.domain.model.ProjectStatus
import com.example.domain.model.ProjectWithProgress
import com.example.domain.model.TaskItem
import com.example.domain.model.TaskRecurrence
import com.example.domain.model.TaskStatus
import com.example.domain.usecase.DashboardCalculator
import com.example.notifications.TaskReminderScheduler
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first

data class DeletedTaskSnapshot(
    val task: TaskEntity,
    val subtasks: List<SubtaskEntity>,
    val notes: List<TaskNoteEntity>
)

class PocketOpsRepository(
    private val database: PocketOpsDatabase,
    private val projectDao: ProjectDao,
    private val taskDao: TaskDao,
    private val preferencesManager: PreferencesManager,
    private val reminderScheduler: TaskReminderScheduler
) {

    val allProjectsRaw: Flow<List<ProjectEntity>> = projectDao.getAllProjects()
    val allTasksRaw: Flow<List<TaskEntity>> = taskDao.getAllTasks()

    val projectsWithProgress: Flow<List<ProjectWithProgress>> = combine(
        projectDao.getAllProjects(),
        taskDao.getAllTasks()
    ) { projects, tasks ->
        DashboardCalculator.mapProjectsWithProgress(projects, tasks)
    }

    val dashboardSummary: Flow<DashboardSummary> = combine(
        projectDao.getAllProjects(),
        taskDao.getAllTasks()
    ) { projects, tasks ->
        DashboardCalculator.computeDashboardSummary(projects, tasks)
    }

    val taskItems: Flow<List<TaskItem>> = combine(
        taskDao.getAllTasks(),
        projectDao.getAllProjects(),
        taskDao.getAllSubtasks(),
        taskDao.getAllNotes()
    ) { tasks, projects, subtasks, notes ->
        DashboardCalculator.mapTaskItems(tasks, projects, subtasks, notes)
    }

    fun observeProjectWithProgress(projectId: Long): Flow<ProjectWithProgress?> = combine(
        projectDao.observeProjectById(projectId),
        taskDao.getTasksForProject(projectId)
    ) { project, tasks ->
        project?.let {
            DashboardCalculator.mapProjectsWithProgress(listOf(it), tasks).firstOrNull()
        }
    }

    fun observeTasksForProject(projectId: Long): Flow<List<TaskItem>> = combine(
        taskDao.getTasksForProject(projectId),
        projectDao.getAllProjects(),
        taskDao.getAllSubtasks(),
        taskDao.getAllNotes()
    ) { tasks, projects, subtasks, notes ->
        DashboardCalculator.mapTaskItems(tasks, projects, subtasks, notes)
    }

    fun observeSubtasksForTask(taskId: Long): Flow<List<SubtaskEntity>> =
        taskDao.getSubtasksForTask(taskId)

    fun observeNotesForTask(taskId: Long): Flow<List<TaskNoteEntity>> =
        taskDao.getNotesForTask(taskId)

    suspend fun getProjectById(id: Long): ProjectEntity? = projectDao.getProjectById(id)

    suspend fun getTaskById(id: Long): TaskEntity? = taskDao.getTaskById(id)

    suspend fun saveProject(project: ProjectEntity): Long {
        return if (project.id == 0L) {
            projectDao.insertProject(project)
        } else {
            projectDao.updateProject(project)
            project.id
        }
    }

    suspend fun setProjectStatus(projectId: Long, status: ProjectStatus) {
        val existing = projectDao.getProjectById(projectId) ?: return
        projectDao.updateProject(existing.copy(status = status.code))
    }

    suspend fun deleteProject(projectId: Long) {
        projectDao.deleteProjectById(projectId)
    }

    suspend fun saveTask(task: TaskEntity): Long {
        val id = if (task.id == 0L) {
            taskDao.insertTask(task)
        } else {
            taskDao.updateTask(task)
            task.id
        }
        val saved = task.copy(id = id)
        syncTaskReminder(saved)
        return id
    }

    suspend fun toggleTaskCompletion(taskId: Long): Boolean {
        val existing = taskDao.getTaskById(taskId) ?: return false
        val completing = existing.status != TaskStatus.COMPLETED.code
        val updated = existing.copy(
            status = if (completing) TaskStatus.COMPLETED.code else TaskStatus.TODO.code,
            completedAt = if (completing) System.currentTimeMillis() else null
        )
        taskDao.updateTask(updated)

        if (completing) {
            reminderScheduler.cancelReminder(taskId)
            val recurrence = TaskRecurrence.fromCode(existing.recurrence)
            if (recurrence != TaskRecurrence.NONE) {
                val nextDueDate = DashboardCalculator.nextRecurrenceDueDate(existing.dueDate, recurrence)
                val nextTask = existing.copy(
                    id = 0,
                    status = TaskStatus.TODO.code,
                    dueDate = nextDueDate,
                    createdAt = System.currentTimeMillis(),
                    completedAt = null
                )
                val nextId = taskDao.insertTask(nextTask)
                syncTaskReminder(nextTask.copy(id = nextId))
            }
        } else {
            syncTaskReminder(updated)
        }
        return completing
    }

    suspend fun deleteTaskWithSnapshot(taskId: Long): DeletedTaskSnapshot? {
        val task = taskDao.getTaskById(taskId) ?: return null
        val subtasks = taskDao.getAllSubtasksSnapshot().filter { it.taskId == taskId }
        val notes = taskDao.getAllNotesSnapshot().filter { it.taskId == taskId }
        reminderScheduler.cancelReminder(taskId)
        taskDao.deleteTaskById(taskId)
        return DeletedTaskSnapshot(task = task, subtasks = subtasks, notes = notes)
    }

    suspend fun restoreDeletedTask(snapshot: DeletedTaskSnapshot) {
        database.withTransaction {
            val restoredId = taskDao.insertTask(snapshot.task)
            if (snapshot.subtasks.isNotEmpty()) {
                taskDao.insertSubtasks(snapshot.subtasks.map { it.copy(taskId = restoredId) })
            }
            if (snapshot.notes.isNotEmpty()) {
                taskDao.insertNotes(snapshot.notes.map { it.copy(taskId = restoredId) })
            }
        }
        syncTaskReminder(snapshot.task)
    }

    suspend fun addSubtask(taskId: Long, title: String) {
        val cleaned = title.trim()
        if (cleaned.isEmpty()) return
        taskDao.insertSubtask(SubtaskEntity(taskId = taskId, title = cleaned))
    }

    suspend fun toggleSubtask(subtask: SubtaskEntity) {
        taskDao.updateSubtask(subtask.copy(isCompleted = !subtask.isCompleted))
    }

    suspend fun deleteSubtask(subtaskId: Long) {
        taskDao.deleteSubtaskById(subtaskId)
    }

    suspend fun addTaskNote(taskId: Long, content: String) {
        val cleaned = content.trim()
        if (cleaned.isEmpty()) return
        taskDao.insertNote(TaskNoteEntity(taskId = taskId, content = cleaned))
    }

    suspend fun deleteTaskNote(noteId: Long) {
        taskDao.deleteNoteById(noteId)
    }

    suspend fun rescheduleAllReminders(enabled: Boolean) {
        val tasks = taskDao.getAllTasksSnapshot()
        val projects = projectDao.getAllProjectsSnapshot().associateBy { it.id }
        for (task in tasks) {
            if (enabled) {
                reminderScheduler.scheduleReminder(
                    task = task,
                    projectName = task.projectId?.let { projects[it]?.name },
                    notificationsEnabled = true
                )
            } else {
                reminderScheduler.cancelReminder(task.id)
            }
        }
    }

    private suspend fun syncTaskReminder(task: TaskEntity) {
        val prefs = preferencesManager.userPreferences.first()
        taskDao.deleteRemindersForTask(task.id)
        if (task.reminderEnabled && task.dueDate != null && task.status != TaskStatus.COMPLETED.code) {
            val triggerAt = TaskReminderScheduler.computeTriggerTimeMillis(task.dueDate, task.dueTimeMinutes)
            taskDao.insertReminder(
                TaskReminderEntity(
                    taskId = task.id,
                    triggerAt = triggerAt,
                    isEnabled = true
                )
            )
        }
        val projectName = task.projectId?.let { projectDao.getProjectById(it)?.name }
        reminderScheduler.scheduleReminder(
            task = task,
            projectName = projectName,
            notificationsEnabled = prefs.notificationsEnabled
        )
    }
}
