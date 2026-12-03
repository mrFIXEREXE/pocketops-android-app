package com.example

import com.example.data.entity.ProjectEntity
import com.example.data.entity.SubtaskEntity
import com.example.data.entity.TaskEntity
import com.example.data.entity.TaskNoteEntity
import com.example.data.repository.BackupProject
import com.example.data.repository.BackupTask
import com.example.data.repository.PocketOpsBackupPayload
import com.example.domain.model.ProjectStatus
import com.example.domain.model.TaskPriority
import com.example.domain.model.TaskRecurrence
import com.example.domain.model.TaskStatus
import com.example.domain.usecase.DashboardCalculator
import com.example.notifications.TaskReminderScheduler
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class ExampleUnitTest {

    @Test
    fun dashboardCalculator_computesAccurateSummaryAndProgress() {
        val now = System.currentTimeMillis()
        val yesterday = now - 24L * 60L * 60L * 1000L
        val tomorrow = now + 24L * 60L * 60L * 1000L

        val projects = listOf(
            ProjectEntity(id = 1, name = "Core App", status = ProjectStatus.ACTIVE.code),
            ProjectEntity(id = 2, name = "Legacy", status = ProjectStatus.ARCHIVED.code)
        )
        val tasks = listOf(
            TaskEntity(id = 1, title = "Done", projectId = 1, status = TaskStatus.COMPLETED.code, dueDate = yesterday),
            TaskEntity(id = 2, title = "Late", projectId = 1, status = TaskStatus.TODO.code, dueDate = yesterday),
            TaskEntity(id = 3, title = "Upcoming", projectId = 1, status = TaskStatus.TODO.code, dueDate = tomorrow)
        )

        val summary = DashboardCalculator.computeDashboardSummary(projects, tasks, now)
        assertEquals(1, summary.activeProjects)
        assertEquals(3, summary.totalTasks)
        assertEquals(1, summary.completedTasks)
        assertEquals(2, summary.pendingTasks)
        assertEquals(1, summary.overdueTasks)
        assertEquals(33, summary.productivityPercent)

        val projectsWithProgress = DashboardCalculator.mapProjectsWithProgress(projects, tasks, now)
        assertEquals(33, projectsWithProgress.first().progressPercent)
        assertEquals(1, projectsWithProgress.first().overdueTasks)
    }

    @Test
    fun dashboardCalculator_mapsSubtasksAndNotesOntoTaskItems() {
        val projects = listOf(ProjectEntity(id = 10, name = "PocketOps", color = "#7568F5"))
        val tasks = listOf(TaskEntity(id = 100, title = "Ship v1.0", projectId = 10, priority = TaskPriority.HIGH.code))
        val subtasks = listOf(
            SubtaskEntity(id = 1, taskId = 100, title = "UI", isCompleted = true),
            SubtaskEntity(id = 2, taskId = 100, title = "QA", isCompleted = false)
        )
        val notes = listOf(TaskNoteEntity(id = 1, taskId = 100, content = "Verified"))

        val mapped = DashboardCalculator.mapTaskItems(tasks, projects, subtasks, notes)
        assertEquals(1, mapped.size)
        val item = mapped.first()
        assertEquals("PocketOps", item.projectName)
        assertEquals(2, item.subtaskTotal)
        assertEquals(1, item.subtaskCompleted)
        assertEquals(1, item.noteCount)
        assertFalse(item.isCompleted)
    }

    @Test
    fun recurrence_calculatesNextDueDateCorrectly() {
        val baseCal = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 3, 12, 0, 0)
        }
        val base = DashboardCalculator.startOfDayMillis(baseCal.timeInMillis)

        val nextDaily = DashboardCalculator.nextRecurrenceDueDate(base, TaskRecurrence.DAILY)
        val nextWeekly = DashboardCalculator.nextRecurrenceDueDate(base, TaskRecurrence.WEEKLY)
        val nextMonthly = DashboardCalculator.nextRecurrenceDueDate(base, TaskRecurrence.MONTHLY)

        assertTrue(nextDaily > base)
        assertTrue(nextWeekly > nextDaily)
        assertTrue(nextMonthly > nextWeekly)
    }

    @Test
    fun reminderScheduler_computesExactTriggerTime() {
        val dayStart = DashboardCalculator.startOfDayMillis(System.currentTimeMillis())
        val trigger = TaskReminderScheduler.computeTriggerTimeMillis(dayStart, 14 * 60 + 30)
        val cal = Calendar.getInstance().apply { timeInMillis = trigger }
        assertEquals(14, cal.get(Calendar.HOUR_OF_DAY))
        assertEquals(30, cal.get(Calendar.MINUTE))
    }

    @Test
    fun backupPayload_moshiRoundTripPreservesData() {
        val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
        val adapter = moshi.adapter(PocketOpsBackupPayload::class.java)

        val payload = PocketOpsBackupPayload(
            projects = listOf(
                BackupProject(
                    id = 1,
                    name = "ADEM TECH",
                    description = "Flagship",
                    color = "#7568F5",
                    iconKey = "rocket",
                    createdAt = 1000L,
                    deadline = null,
                    status = "ACTIVE"
                )
            ),
            tasks = listOf(
                BackupTask(
                    id = 2,
                    title = "Launch",
                    description = "",
                    projectId = 1,
                    priority = "HIGH",
                    status = "TODO",
                    dueDate = 2000L,
                    dueTimeMinutes = 540,
                    reminderEnabled = true,
                    recurrence = "NONE",
                    createdAt = 1000L,
                    completedAt = null
                )
            )
        )

        val json = adapter.toJson(payload)
        val parsed = adapter.fromJson(json)
        assertNotNull(parsed)
        assertEquals("PocketOps", parsed?.appName)
        assertEquals(1, parsed?.projects?.size)
        assertEquals("Launch", parsed?.tasks?.firstOrNull()?.title)
    }
}
