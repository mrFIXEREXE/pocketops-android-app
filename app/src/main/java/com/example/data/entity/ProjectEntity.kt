package com.example.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String = "",
    val color: String = "#7568F5",
    val iconKey: String = "folder",
    val createdAt: Long = System.currentTimeMillis(),
    val deadline: Long? = null,
    val status: String = "ACTIVE" // ACTIVE, ON_HOLD, COMPLETED, ARCHIVED
)
