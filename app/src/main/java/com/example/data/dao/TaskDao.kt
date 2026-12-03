package com.example.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.entity.SubtaskEntity
import com.example.data.entity.TaskEntity
import com.example.data.entity.TaskNoteEntity
import com.example.data.entity.TaskReminderEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks ORDER BY CASE WHEN status = 'COMPLETED' THEN 1 ELSE 0 END, COALESCE(dueDate, 9223372036854775807), createdAt DESC")
    fun getAllTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks ORDER BY createdAt DESC")
    suspend fun getAllTasksSnapshot(): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun getTaskById(id: Long): TaskEntity?

    @Query("SELECT * FROM tasks WHERE projectId = :projectId ORDER BY CASE WHEN status = 'COMPLETED' THEN 1 ELSE 0 END, COALESCE(dueDate, 9223372036854775807), createdAt DESC")
    fun getTasksForProject(projectId: Long): Flow<List<TaskEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: TaskEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTasks(tasks: List<TaskEntity>)

    @Update
    suspend fun updateTask(task: TaskEntity)

    @Delete
    suspend fun deleteTask(task: TaskEntity)

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun deleteTaskById(id: Long)

    @Query("DELETE FROM tasks")
    suspend fun deleteAllTasks()

    // Subtasks
    @Query("SELECT * FROM subtasks ORDER BY createdAt ASC")
    fun getAllSubtasks(): Flow<List<SubtaskEntity>>

    @Query("SELECT * FROM subtasks")
    suspend fun getAllSubtasksSnapshot(): List<SubtaskEntity>

    @Query("SELECT * FROM subtasks WHERE taskId = :taskId ORDER BY createdAt ASC")
    fun getSubtasksForTask(taskId: Long): Flow<List<SubtaskEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubtask(subtask: SubtaskEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubtasks(subtasks: List<SubtaskEntity>)

    @Update
    suspend fun updateSubtask(subtask: SubtaskEntity)

    @Query("DELETE FROM subtasks WHERE id = :id")
    suspend fun deleteSubtaskById(id: Long)

    // Task Notes
    @Query("SELECT * FROM task_notes ORDER BY createdAt DESC")
    fun getAllNotes(): Flow<List<TaskNoteEntity>>

    @Query("SELECT * FROM task_notes")
    suspend fun getAllNotesSnapshot(): List<TaskNoteEntity>

    @Query("SELECT * FROM task_notes WHERE taskId = :taskId ORDER BY createdAt DESC")
    fun getNotesForTask(taskId: Long): Flow<List<TaskNoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNote(note: TaskNoteEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotes(notes: List<TaskNoteEntity>)

    @Query("DELETE FROM task_notes WHERE id = :id")
    suspend fun deleteNoteById(id: Long)

    // Task Reminders
    @Query("SELECT * FROM task_reminders")
    suspend fun getAllRemindersSnapshot(): List<TaskReminderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReminder(reminder: TaskReminderEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReminders(reminders: List<TaskReminderEntity>)

    @Query("DELETE FROM task_reminders WHERE taskId = :taskId")
    suspend fun deleteRemindersForTask(taskId: Long)
}
