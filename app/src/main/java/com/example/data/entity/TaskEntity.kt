package com.example.data.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "tasks",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index(value = ["projectId"])]
)
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String = "",
    val projectId: Long? = null,
    val priority: String = "MEDIUM", // LOW, MEDIUM, HIGH
    val status: String = "TODO", // TODO, IN_PROGRESS, COMPLETED
    val dueDate: Long? = null,
    val dueTimeMinutes: Int? = null,
    val reminderEnabled: Boolean = false,
    val recurrence: String = "NONE", // NONE, DAILY, WEEKLY, MONTHLY
    val createdAt: Long = System.currentTimeMillis(),
    val completedAt: Long? = null
)
