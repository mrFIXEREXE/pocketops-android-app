package com.example.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.example.data.entity.TaskEntity
import java.util.Calendar

class TaskReminderScheduler(private val context: Context) {

    fun scheduleReminder(
        task: TaskEntity,
        projectName: String? = null,
        notificationsEnabled: Boolean = true
    ) {
        cancelReminder(task.id)
        if (!notificationsEnabled || !task.reminderEnabled || task.status == "COMPLETED") return
        val dueDate = task.dueDate ?: return

        val triggerAt = computeTriggerTimeMillis(dueDate, task.dueTimeMinutes)
        if (triggerAt <= System.currentTimeMillis()) return

        TaskReminderReceiver.ensureChannel(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pendingIntent = buildPendingIntent(task.id, task.title, projectName)

        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerAt,
            pendingIntent
        )
    }

    fun cancelReminder(taskId: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, TaskReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            taskId.toInt(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    private fun buildPendingIntent(
        taskId: Long,
        taskTitle: String,
        projectName: String?
    ): PendingIntent {
        val intent = Intent(context, TaskReminderReceiver::class.java).apply {
            putExtra(TaskReminderReceiver.EXTRA_TASK_ID, taskId)
            putExtra(TaskReminderReceiver.EXTRA_TASK_TITLE, taskTitle)
            putExtra(TaskReminderReceiver.EXTRA_PROJECT_NAME, projectName)
        }
        return PendingIntent.getBroadcast(
            context,
            taskId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        fun computeTriggerTimeMillis(dueDateMillis: Long, dueTimeMinutes: Int?): Long {
            val minutes = dueTimeMinutes ?: (9 * 60) // Default 09:00 AM if no time set
            val cal = Calendar.getInstance().apply {
                timeInMillis = dueDateMillis
                set(Calendar.HOUR_OF_DAY, minutes / 60)
                set(Calendar.MINUTE, minutes % 60)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            return cal.timeInMillis
        }
    }
}
