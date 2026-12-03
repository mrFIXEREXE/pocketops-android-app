package com.example.presentation.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.entity.ProjectEntity
import com.example.data.entity.TaskEntity
import com.example.domain.model.ProjectStatus
import com.example.domain.model.TaskPriority
import com.example.domain.model.TaskRecurrence
import com.example.domain.model.TaskStatus
import com.example.domain.model.TaskTemplate
import com.example.domain.usecase.DashboardCalculator
import java.util.Calendar

val BuiltInTaskTemplates = listOf(
    TaskTemplate(
        titleEn = "Daily Standup",
        titleAr = "اجتماع الوقفة اليومي",
        descriptionEn = "Sync progress, blockers, and priorities for today.",
        descriptionAr = "مراجعة الإنجاز والعوائق وأولويات اليوم.",
        priority = TaskPriority.MEDIUM,
        recurrence = TaskRecurrence.DAILY
    ),
    TaskTemplate(
        titleEn = "Deep Work Sprint",
        titleAr = "جلسة تركيز عميق",
        descriptionEn = "90-minute uninterrupted focus block on key deliverable.",
        descriptionAr = "جلسة عمل مركّزة لمدة 90 دقيقة على المهمة الأساسية.",
        priority = TaskPriority.HIGH,
        recurrence = TaskRecurrence.NONE
    ),
    TaskTemplate(
        titleEn = "Weekly Review",
        titleAr = "المراجعة الأسبوعية",
        descriptionEn = "Audit completed milestones and plan next week.",
        descriptionAr = "مراجعة الإنجازات والتخطيط للأسبوع القادم.",
        priority = TaskPriority.MEDIUM,
        recurrence = TaskRecurrence.WEEKLY
    ),
    TaskTemplate(
        titleEn = "Client Follow-up",
        titleAr = "متابعة العميل",
        descriptionEn = "Send status update and confirm next steps.",
        descriptionAr = "إرسال تحديث الحالة وتأكيد الخطوات القادمة.",
        priority = TaskPriority.HIGH,
        recurrence = TaskRecurrence.NONE
    )
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TaskFormSheet(
    existingTask: TaskEntity? = null,
    projects: List<ProjectEntity>,
    initialProjectId: Long? = null,
    initialDueDate: Long? = null,
    isArabic: Boolean = false,
    onRequestNotificationPermission: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (TaskEntity) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember(existingTask) { mutableStateOf(existingTask?.title.orEmpty()) }
    var description by remember(existingTask) { mutableStateOf(existingTask?.description.orEmpty()) }
    var selectedProjectId by remember(existingTask, initialProjectId) {
        mutableStateOf(existingTask?.projectId ?: initialProjectId)
    }
    var priority by remember(existingTask) {
        mutableStateOf(existingTask?.let { TaskPriority.fromCode(it.priority) } ?: TaskPriority.MEDIUM)
    }
    var dueDate by remember(existingTask, initialDueDate) {
        mutableStateOf(existingTask?.dueDate ?: initialDueDate)
    }
    var dueTimeMinutes by remember(existingTask) { mutableStateOf(existingTask?.dueTimeMinutes) }
    var reminderEnabled by remember(existingTask) { mutableStateOf(existingTask?.reminderEnabled ?: false) }
    var recurrence by remember(existingTask) {
        mutableStateOf(existingTask?.let { TaskRecurrence.fromCode(it.recurrence) } ?: TaskRecurrence.NONE)
    }
    var showTitleError by remember { mutableStateOf(false) }

    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    val availableProjects = remember(projects) {
        projects.filter { it.status != ProjectStatus.ARCHIVED.code }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Text(
                text = stringResource(if (existingTask == null) R.string.tasks_add else R.string.tasks_edit),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (existingTask == null) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.task_templates),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BuiltInTaskTemplates.forEach { template ->
                        AssistChip(
                            onClick = {
                                title = if (isArabic) template.titleAr else template.titleEn
                                description = if (isArabic) template.descriptionAr else template.descriptionEn
                                priority = template.priority
                                recurrence = template.recurrence
                                showTitleError = false
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.FlashOn,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = {
                                Text(text = if (isArabic) template.titleAr else template.titleEn)
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            OutlinedTextField(
                value = title,
                onValueChange = {
                    title = it
                    if (showTitleError && it.isNotBlank()) showTitleError = false
                },
                label = { Text(stringResource(R.string.task_title)) },
                isError = showTitleError,
                supportingText = if (showTitleError) {
                    { Text(stringResource(R.string.task_title_required)) }
                } else null,
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("task_title_input")
            )

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text(stringResource(R.string.task_description)) },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("task_desc_input")
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = stringResource(R.string.task_priority),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TaskPriority.entries.forEach { item ->
                    val labelRes = when (item) {
                        TaskPriority.LOW -> R.string.priority_low
                        TaskPriority.MEDIUM -> R.string.priority_medium
                        TaskPriority.HIGH -> R.string.priority_high
                    }
                    FilterChip(
                        selected = priority == item,
                        onClick = { priority = item },
                        label = { Text(stringResource(labelRes)) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = stringResource(R.string.task_project),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedProjectId == null,
                    onClick = { selectedProjectId = null },
                    label = { Text(stringResource(R.string.task_no_project)) }
                )
                availableProjects.forEach { project ->
                    FilterChip(
                        selected = selectedProjectId == project.id,
                        onClick = { selectedProjectId = project.id },
                        label = { Text(project.name) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = stringResource(R.string.task_due_date),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = { showDatePicker = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Icon(Icons.Filled.Event, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = dueDate?.let { formatCompactDate(it) }
                            ?: stringResource(R.string.project_no_deadline),
                        maxLines = 1
                    )
                }

                OutlinedButton(
                    onClick = {
                        if (dueDate == null) {
                            dueDate = DashboardCalculator.startOfDayMillis(System.currentTimeMillis())
                        }
                        showTimePicker = true
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Icon(Icons.Filled.AccessTime, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = dueTimeMinutes?.let { formatTimeMinutes(it) }
                            ?: stringResource(R.string.task_due_time),
                        maxLines = 1
                    )
                }

                if (dueDate != null || dueTimeMinutes != null) {
                    IconButton(onClick = {
                        dueDate = null
                        dueTimeMinutes = null
                        reminderEnabled = false
                    }) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.action_clear)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.task_reminder),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Switch(
                    checked = reminderEnabled,
                    onCheckedChange = { checked ->
                        if (checked) {
                            if (dueDate == null) {
                                dueDate = DashboardCalculator.startOfDayMillis(System.currentTimeMillis())
                            }
                            onRequestNotificationPermission()
                        }
                        reminderEnabled = checked
                    }
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = stringResource(R.string.task_recurrence),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TaskRecurrence.entries.forEach { rec ->
                    val labelRes = when (rec) {
                        TaskRecurrence.NONE -> R.string.recurrence_none
                        TaskRecurrence.DAILY -> R.string.recurrence_daily
                        TaskRecurrence.WEEKLY -> R.string.recurrence_weekly
                        TaskRecurrence.MONTHLY -> R.string.recurrence_monthly
                    }
                    FilterChip(
                        selected = recurrence == rec,
                        onClick = { recurrence = rec },
                        label = { Text(stringResource(labelRes)) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = {
                    val trimmed = title.trim()
                    if (trimmed.isEmpty()) {
                        showTitleError = true
                    } else {
                        onSave(
                            TaskEntity(
                                id = existingTask?.id ?: 0L,
                                title = trimmed,
                                description = description.trim(),
                                projectId = selectedProjectId,
                                priority = priority.code,
                                status = existingTask?.status ?: TaskStatus.TODO.code,
                                dueDate = dueDate?.let { DashboardCalculator.startOfDayMillis(it) },
                                dueTimeMinutes = dueTimeMinutes,
                                reminderEnabled = reminderEnabled,
                                recurrence = recurrence.code,
                                createdAt = existingTask?.createdAt ?: System.currentTimeMillis(),
                                completedAt = existingTask?.completedAt
                            )
                        )
                    }
                },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("task_save_button")
            ) {
                Text(
                    text = stringResource(
                        if (existingTask == null) R.string.task_create_cta else R.string.task_save_cta
                    ),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }

    if (showDatePicker) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = dueDate ?: System.currentTimeMillis()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        state.selectedDateMillis?.let {
                            dueDate = DashboardCalculator.startOfDayMillis(it)
                        }
                        showDatePicker = false
                    }
                ) {
                    Text(stringResource(R.string.action_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        ) {
            DatePicker(state = state)
        }
    }

    if (showTimePicker) {
        val cal = Calendar.getInstance()
        val initialHour = dueTimeMinutes?.div(60) ?: cal.get(Calendar.HOUR_OF_DAY)
        val initialMinute = dueTimeMinutes?.rem(60) ?: 0
        val timeState = rememberTimePickerState(
            initialHour = initialHour,
            initialMinute = initialMinute,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        dueTimeMinutes = timeState.hour * 60 + timeState.minute
                        showTimePicker = false
                    }
                ) {
                    Text(stringResource(R.string.action_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
            text = {
                TimePicker(state = timeState)
            }
        )
    }
}
