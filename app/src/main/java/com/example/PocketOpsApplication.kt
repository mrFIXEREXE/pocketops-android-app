package com.example

import android.app.Application
import com.example.data.local.PocketOpsDatabase
import com.example.data.local.PreferencesManager
import com.example.data.repository.BackupManager
import com.example.data.repository.PocketOpsRepository
import com.example.notifications.TaskReminderReceiver
import com.example.notifications.TaskReminderScheduler

class PocketOpsApplication : Application() {

    lateinit var database: PocketOpsDatabase
        private set
    lateinit var preferencesManager: PreferencesManager
        private set
    lateinit var reminderScheduler: TaskReminderScheduler
        private set
    lateinit var repository: PocketOpsRepository
        private set
    lateinit var backupManager: BackupManager
        private set

    override fun onCreate() {
        super.onCreate()
        TaskReminderReceiver.ensureChannel(this)
        database = PocketOpsDatabase.getInstance(this)
        preferencesManager = PreferencesManager(this)
        reminderScheduler = TaskReminderScheduler(this)
        repository = PocketOpsRepository(
            database = database,
            projectDao = database.projectDao(),
            taskDao = database.taskDao(),
            preferencesManager = preferencesManager,
            reminderScheduler = reminderScheduler
        )
        backupManager = BackupManager(
            context = this,
            database = database
        )
    }
}
