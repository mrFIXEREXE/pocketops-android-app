package com.example.data.repository

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.example.data.entity.ProjectEntity
import com.example.data.entity.SubtaskEntity
import com.example.data.entity.TaskEntity
import com.example.data.entity.TaskNoteEntity
import com.example.data.entity.TaskReminderEntity
import com.example.data.local.PocketOpsDatabase
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@JsonClass(generateAdapter = true)
data class PocketOpsBackupPayload(
    val schemaVersion: Int = 1,
    val exportedAt: Long = System.currentTimeMillis(),
    val appName: String = "PocketOps",
    val projects: List<BackupProject> = emptyList(),
    val tasks: List<BackupTask> = emptyList(),
    val subtasks: List<BackupSubtask> = emptyList(),
    val notes: List<BackupNote> = emptyList(),
    val reminders: List<BackupReminder> = emptyList()
)

@JsonClass(generateAdapter = true)
data class BackupProject(
    val id: Long,
    val name: String,
    val description: String,
    val color: String,
    val iconKey: String,
    val createdAt: Long,
    val deadline: Long?,
    val status: String
)

@JsonClass(generateAdapter = true)
data class BackupTask(
    val id: Long,
    val title: String,
    val description: String,
    val projectId: Long?,
    val priority: String,
    val status: String,
    val dueDate: Long?,
    val dueTimeMinutes: Int?,
    val reminderEnabled: Boolean,
    val recurrence: String,
    val createdAt: Long,
    val completedAt: Long?
)

@JsonClass(generateAdapter = true)
data class BackupSubtask(
    val id: Long,
    val taskId: Long,
    val title: String,
    val isCompleted: Boolean,
    val createdAt: Long
)

@JsonClass(generateAdapter = true)
data class BackupNote(
    val id: Long,
    val taskId: Long,
    val content: String,
    val createdAt: Long
)

@JsonClass(generateAdapter = true)
data class BackupReminder(
    val id: Long,
    val taskId: Long,
    val triggerAt: Long,
    val isEnabled: Boolean
)

class BackupManager(
    private val context: Context,
    private val database: PocketOpsDatabase
) {
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val adapter = moshi.adapter(PocketOpsBackupPayload::class.java).indent("  ")

    suspend fun exportJsonString(): String = withContext(Dispatchers.IO) {
        val projectDao = database.projectDao()
        val taskDao = database.taskDao()

        val payload = PocketOpsBackupPayload(
            schemaVersion = 1,
            exportedAt = System.currentTimeMillis(),
            projects = projectDao.getAllProjectsSnapshot().map {
                BackupProject(
                    id = it.id,
                    name = it.name,
                    description = it.description,
                    color = it.color,
                    iconKey = it.iconKey,
                    createdAt = it.createdAt,
                    deadline = it.deadline,
                    status = it.status
                )
            },
            tasks = taskDao.getAllTasksSnapshot().map {
                BackupTask(
                    id = it.id,
                    title = it.title,
                    description = it.description,
                    projectId = it.projectId,
                    priority = it.priority,
                    status = it.status,
                    dueDate = it.dueDate,
                    dueTimeMinutes = it.dueTimeMinutes,
                    reminderEnabled = it.reminderEnabled,
                    recurrence = it.recurrence,
                    createdAt = it.createdAt,
                    completedAt = it.completedAt
                )
            },
            subtasks = taskDao.getAllSubtasksSnapshot().map {
                BackupSubtask(
                    id = it.id,
                    taskId = it.taskId,
                    title = it.title,
                    isCompleted = it.isCompleted,
                    createdAt = it.createdAt
                )
            },
            notes = taskDao.getAllNotesSnapshot().map {
                BackupNote(
                    id = it.id,
                    taskId = it.taskId,
                    content = it.content,
                    createdAt = it.createdAt
                )
            },
            reminders = taskDao.getAllRemindersSnapshot().map {
                BackupReminder(
                    id = it.id,
                    taskId = it.taskId,
                    triggerAt = it.triggerAt,
                    isEnabled = it.isEnabled
                )
            }
        )
        adapter.toJson(payload)
    }

    suspend fun exportToUri(uri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val json = exportJsonString()
            val out = context.contentResolver.openOutputStream(uri)
                ?: error("Unable to open output stream for backup file.")
            out.use { stream ->
                stream.write(json.toByteArray(Charsets.UTF_8))
                stream.flush()
            }
        }
    }

    suspend fun restoreFromUri(uri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val input = context.contentResolver.openInputStream(uri)
                ?: error("Unable to open selected backup file.")
            val json = input.use { it.bufferedReader(Charsets.UTF_8).readText() }
            restoreFromJsonString(json).getOrThrow()
        }
    }

    suspend fun restoreFromJsonString(json: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = adapter.fromJson(json)
                ?: throw IllegalArgumentException("Invalid PocketOps JSON backup.")
            if (payload.appName != "PocketOps" || payload.schemaVersion <= 0) {
                throw IllegalArgumentException("Incompatible PocketOps backup schema.")
            }
            val validProjectIds = payload.projects.map { it.id }.toSet()
            val validTaskIds = payload.tasks.map { it.id }.toSet()

            database.withTransaction {
                database.taskDao().deleteAllTasks()
                database.projectDao().deleteAllProjects()

                if (payload.projects.isNotEmpty()) {
                    database.projectDao().insertProjects(
                        payload.projects.map {
                            ProjectEntity(
                                id = it.id,
                                name = it.name,
                                description = it.description,
                                color = it.color,
                                iconKey = it.iconKey,
                                createdAt = it.createdAt,
                                deadline = it.deadline,
                                status = it.status
                            )
                        }
                    )
                }

                if (payload.tasks.isNotEmpty()) {
                    database.taskDao().insertTasks(
                        payload.tasks.map {
                            TaskEntity(
                                id = it.id,
                                title = it.title,
                                description = it.description,
                                projectId = it.projectId?.takeIf { pid -> pid in validProjectIds },
                                priority = it.priority,
                                status = it.status,
                                dueDate = it.dueDate,
                                dueTimeMinutes = it.dueTimeMinutes,
                                reminderEnabled = it.reminderEnabled,
                                recurrence = it.recurrence,
                                createdAt = it.createdAt,
                                completedAt = it.completedAt
                            )
                        }
                    )
                }

                val filteredSubtasks = payload.subtasks.filter { it.taskId in validTaskIds }
                if (filteredSubtasks.isNotEmpty()) {
                    database.taskDao().insertSubtasks(
                        filteredSubtasks.map {
                            SubtaskEntity(
                                id = it.id,
                                taskId = it.taskId,
                                title = it.title,
                                isCompleted = it.isCompleted,
                                createdAt = it.createdAt
                            )
                        }
                    )
                }

                val filteredNotes = payload.notes.filter { it.taskId in validTaskIds }
                if (filteredNotes.isNotEmpty()) {
                    database.taskDao().insertNotes(
                        filteredNotes.map {
                            TaskNoteEntity(
                                id = it.id,
                                taskId = it.taskId,
                                content = it.content,
                                createdAt = it.createdAt
                            )
                        }
                    )
                }

                val filteredReminders = payload.reminders.filter { it.taskId in validTaskIds }
                if (filteredReminders.isNotEmpty()) {
                    database.taskDao().insertReminders(
                        filteredReminders.map {
                            TaskReminderEntity(
                                id = it.id,
                                taskId = it.taskId,
                                triggerAt = it.triggerAt,
                                isEnabled = it.isEnabled
                            )
                        }
                    )
                }
            }
        }
    }
}
