package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.dao.ProjectDao
import com.example.data.dao.TaskDao
import com.example.data.entity.ProjectEntity
import com.example.data.entity.SubtaskEntity
import com.example.data.entity.TaskEntity
import com.example.data.entity.TaskNoteEntity
import com.example.data.entity.TaskReminderEntity

@Database(
    entities = [
        ProjectEntity::class,
        TaskEntity::class,
        SubtaskEntity::class,
        TaskNoteEntity::class,
        TaskReminderEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class PocketOpsDatabase : RoomDatabase() {
    abstract fun projectDao(): ProjectDao
    abstract fun taskDao(): TaskDao

    companion object {
        @Volatile
        private var INSTANCE: PocketOpsDatabase? = null

        fun getInstance(context: Context): PocketOpsDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    PocketOpsDatabase::class.java,
                    "pocketops_database.db"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
