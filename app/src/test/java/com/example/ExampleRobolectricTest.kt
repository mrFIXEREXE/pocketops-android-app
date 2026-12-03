package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.entity.ProjectEntity
import com.example.data.entity.TaskEntity
import com.example.data.local.PocketOpsDatabase
import com.example.data.repository.BackupManager
import com.example.domain.model.ProjectStatus
import com.example.domain.model.TaskPriority
import com.example.domain.model.TaskRecurrence
import com.example.domain.model.TaskStatus
import com.example.domain.usecase.DashboardCalculator
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `app name matches PocketOps`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("PocketOps", context.getString(R.string.app_name))
    }

    @Test
    fun `dashboard renders key navigation and quick add controls`() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dashboard_quick_add_fab").assertIsDisplayed()
        composeRule.onNodeWithTag("dashboard_view_analytics_button").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_home").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_projects").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_tasks").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_calendar").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_settings").assertIsDisplayed()

        composeRule.onNodeWithTag("dashboard_view_analytics_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("statistics_back").assertIsDisplayed()
    }

    @Test
    fun `room foreign key sets task projectId null when project deleted`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, PocketOpsDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val projectId = db.projectDao().insertProject(
                ProjectEntity(name = "Alpha Launch", status = ProjectStatus.ACTIVE.code)
            )
            val taskId = db.taskDao().insertTask(
                TaskEntity(title = "Prepare release", projectId = projectId, priority = TaskPriority.HIGH.code)
            )
            db.projectDao().deleteProjectById(projectId)
            val taskAfter = db.taskDao().getTaskById(taskId)!!
            assertNull(taskAfter.projectId)
        } finally {
            db.close()
        }
    }

    @Test
    fun `dashboard calculator computes accurate live percentages and overdue state`() {
        val now = System.currentTimeMillis()
        val yesterday = now - 24L * 60L * 60L * 1000L
        val tomorrow = now + 24L * 60L * 60L * 1000L

        val projects = listOf(
            ProjectEntity(id = 1, name = "P1", status = ProjectStatus.ACTIVE.code),
            ProjectEntity(id = 2, name = "P2", status = ProjectStatus.ARCHIVED.code)
        )
        val tasks = listOf(
            TaskEntity(id = 1, title = "Done", projectId = 1, status = TaskStatus.COMPLETED.code, dueDate = yesterday),
            TaskEntity(id = 2, title = "Late", projectId = 1, status = TaskStatus.TODO.code, dueDate = yesterday),
            TaskEntity(id = 3, title = "Future", projectId = 1, status = TaskStatus.TODO.code, dueDate = tomorrow)
        )

        val summary = DashboardCalculator.computeDashboardSummary(projects, tasks, now)
        assertEquals(1, summary.activeProjects)
        assertEquals(3, summary.totalTasks)
        assertEquals(1, summary.completedTasks)
        assertEquals(2, summary.pendingTasks)
        assertEquals(1, summary.overdueTasks)
        assertEquals(33, summary.productivityPercent)
        assertFalse(DashboardCalculator.isTaskOverdue(tasks[0], now))
        assertTrue(DashboardCalculator.isTaskOverdue(tasks[1], now))
        assertFalse(DashboardCalculator.isTaskOverdue(tasks[2], now))
    }

    @Test
    fun `backup manager exports and restores projects and tasks accurately`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, PocketOpsDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val backupManager = BackupManager(context, db)
            val pId = db.projectDao().insertProject(ProjectEntity(name = "Ops Core"))
            db.taskDao().insertTask(
                TaskEntity(
                    title = "Audit schema",
                    projectId = pId,
                    recurrence = TaskRecurrence.WEEKLY.code
                )
            )
            val json = backupManager.exportJsonString()

            db.taskDao().deleteAllTasks()
            db.projectDao().deleteAllProjects()
            assertEquals(0, db.taskDao().getAllTasksSnapshot().size)

            val result = backupManager.restoreFromJsonString(json)
            assertTrue(result.isSuccess)
            assertEquals(1, db.projectDao().getAllProjectsSnapshot().size)
            assertEquals("Audit schema", db.taskDao().getAllTasksSnapshot().first().title)

            val invalid = backupManager.restoreFromJsonString("{\"invalid\":true}")
            assertTrue(invalid.isFailure)
        } finally {
            db.close()
        }
    }
}
