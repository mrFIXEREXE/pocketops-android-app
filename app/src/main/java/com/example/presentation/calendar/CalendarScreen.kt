package com.example.presentation.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.entity.TaskEntity
import com.example.domain.model.TaskItem
import com.example.domain.model.UiState
import com.example.domain.model.WeekStartDay
import com.example.domain.usecase.DashboardCalculator
import com.example.presentation.components.EmptyStateView
import com.example.presentation.components.ErrorStateCard
import com.example.presentation.components.LoadingStateView
import com.example.presentation.components.PocketOpsCard
import com.example.presentation.components.PocketOpsConfirmDialog
import com.example.presentation.components.TaskCard
import com.example.presentation.components.TaskDetailSheet
import com.example.presentation.components.TaskFormSheet
import com.example.presentation.components.formatShortDate
import com.example.ui.theme.LocalPocketOpsColors
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun CalendarScreen(
    viewModel: CalendarViewModel,
    onRequestNotificationPermission: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var showTaskSheet by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<TaskEntity?>(null) }
    var selectedTaskForDetail by remember { mutableStateOf<TaskItem?>(null) }
    var taskPendingDelete by remember { mutableStateOf<TaskItem?>(null) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingTask = null
                    showTaskSheet = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = Color.White,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.testTag("calendar_add_fab")
            ) {
                Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.calendar_add_for_date))
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            when (val state = uiState) {
                is UiState.Loading -> LoadingStateView()
                is UiState.Error -> Box(Modifier.padding(16.dp)) { ErrorStateCard(state.message) }
                is UiState.Success -> {
                    val data = state.data
                    val todayMillis = remember { DashboardCalculator.startOfDayMillis(System.currentTimeMillis()) }
                    val currentSelectedTask = selectedTaskForDetail?.let { sel ->
                        data.selectedDayTasks.firstOrNull { it.id == sel.id } ?: sel
                    }

                    LazyColumn(
                        modifier = Modifier
                            .widthIn(max = 720.dp)
                            .fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 12.dp,
                            bottom = 92.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.calendar_title),
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                TextButton(onClick = viewModel::jumpToToday) {
                                    Text(stringResource(R.string.calendar_today))
                                }
                            }
                        }

                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CalendarViewMode.entries.forEach { mode ->
                                    val labelRes = when (mode) {
                                        CalendarViewMode.MONTH -> R.string.calendar_month
                                        CalendarViewMode.WEEK -> R.string.calendar_week
                                        CalendarViewMode.DAY -> R.string.calendar_day
                                    }
                                    FilterChip(
                                        selected = data.viewMode == mode,
                                        onClick = { viewModel.setViewMode(mode) },
                                        label = { Text(stringResource(labelRes)) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        if (data.viewMode != CalendarViewMode.DAY) {
                            item {
                                PocketOpsCard(modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        MonthNavigationHeader(
                                            month = data.displayedMonthYear.first,
                                            year = data.displayedMonthYear.second,
                                            onPrevMonth = { viewModel.shiftMonth(-1) },
                                            onNextMonth = { viewModel.shiftMonth(1) }
                                        )
                                        Spacer(modifier = Modifier.height(10.dp))
                                        WeekdayHeaderRow(weekStartDay = data.weekStartDay)
                                        Spacer(modifier = Modifier.height(8.dp))

                                        if (data.viewMode == CalendarViewMode.MONTH) {
                                            MonthDaysGrid(
                                                month = data.displayedMonthYear.first,
                                                year = data.displayedMonthYear.second,
                                                weekStartDay = data.weekStartDay,
                                                selectedDateMillis = data.selectedDateMillis,
                                                todayMillis = todayMillis,
                                                tasksByDayMillis = data.tasksByDayMillis,
                                                onSelectDate = viewModel::selectDate
                                            )
                                        } else {
                                            WeekDaysRow(
                                                selectedDateMillis = data.selectedDateMillis,
                                                weekStartDay = data.weekStartDay,
                                                todayMillis = todayMillis,
                                                tasksByDayMillis = data.tasksByDayMillis,
                                                onSelectDate = viewModel::selectDate
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = formatShortDate(data.selectedDateMillis),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Button(
                                    onClick = {
                                        editingTask = null
                                        showTaskSheet = true
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    modifier = Modifier.height(40.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = stringResource(R.string.tasks_add),
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }
                        }

                        if (data.selectedDayTasks.isEmpty()) {
                            item {
                                EmptyStateView(
                                    title = formatShortDate(data.selectedDateMillis),
                                    description = stringResource(R.string.calendar_no_tasks_day),
                                    actionLabel = stringResource(R.string.calendar_add_for_date),
                                    onActionClick = {
                                        editingTask = null
                                        showTaskSheet = true
                                    },
                                    showIllustration = false
                                )
                            }
                        } else {
                            items(data.selectedDayTasks, key = { it.id }) { task ->
                                TaskCard(
                                    task = task,
                                    onToggleComplete = { viewModel.toggleTaskCompletion(task.id) },
                                    onClick = { selectedTaskForDetail = task },
                                    onDeleteRequest = { taskPendingDelete = task }
                                )
                            }
                        }
                    }

                    if (showTaskSheet) {
                        TaskFormSheet(
                            existingTask = editingTask,
                            projects = data.projects,
                            initialDueDate = data.selectedDateMillis,
                            isArabic = data.isArabic,
                            onRequestNotificationPermission = onRequestNotificationPermission,
                            onDismiss = {
                                showTaskSheet = false
                                editingTask = null
                            },
                            onSave = { task ->
                                viewModel.saveTask(task) {
                                    showTaskSheet = false
                                    editingTask = null
                                    scope.launch {
                                        snackbarHostState.showSnackbar(
                                            context.getString(R.string.snackbar_saved)
                                        )
                                    }
                                }
                            }
                        )
                    }

                    if (currentSelectedTask != null) {
                        val subtasks by viewModel.observeSubtasks(currentSelectedTask.id)
                            .collectAsStateWithLifecycle(initialValue = emptyList())
                        val notes by viewModel.observeNotes(currentSelectedTask.id)
                            .collectAsStateWithLifecycle(initialValue = emptyList())

                        TaskDetailSheet(
                            task = currentSelectedTask,
                            subtasks = subtasks,
                            notes = notes,
                            onToggleTaskComplete = { viewModel.toggleTaskCompletion(currentSelectedTask.id) },
                            onEditTask = {
                                val targetId = currentSelectedTask.id
                                selectedTaskForDetail = null
                                scope.launch {
                                    editingTask = viewModel.getTaskEntity(targetId)
                                    showTaskSheet = true
                                }
                            },
                            onDeleteTask = {
                                taskPendingDelete = currentSelectedTask
                                selectedTaskForDetail = null
                            },
                            onAddSubtask = { viewModel.addSubtask(currentSelectedTask.id, it) },
                            onToggleSubtask = { viewModel.toggleSubtask(it) },
                            onDeleteSubtask = { viewModel.deleteSubtask(it) },
                            onAddNote = { viewModel.addNote(currentSelectedTask.id, it) },
                            onDeleteNote = { viewModel.deleteNote(it) },
                            onDismiss = { selectedTaskForDetail = null }
                        )
                    }

                    taskPendingDelete?.let { task ->
                        PocketOpsConfirmDialog(
                            title = stringResource(R.string.task_delete_confirm_title),
                            body = stringResource(R.string.task_delete_confirm_body),
                            confirmLabel = stringResource(R.string.action_delete),
                            onConfirm = {
                                taskPendingDelete = null
                                viewModel.deleteTask(task.id) { snapshot ->
                                    scope.launch {
                                        val result = snackbarHostState.showSnackbar(
                                            message = context.getString(R.string.snackbar_task_deleted),
                                            actionLabel = context.getString(R.string.action_undo),
                                            duration = SnackbarDuration.Short
                                        )
                                        if (result == SnackbarResult.ActionPerformed) {
                                            viewModel.restoreDeletedTask(snapshot)
                                        }
                                    }
                                }
                            },
                            onDismiss = { taskPendingDelete = null }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthNavigationHeader(
    month: Int,
    year: Int,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit
) {
    val label = remember(month, year) {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(cal.time)
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onPrevMonth) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = stringResource(R.string.action_back)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        IconButton(onClick = onNextMonth) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null
            )
        }
    }
}

@Composable
private fun WeekdayHeaderRow(weekStartDay: WeekStartDay) {
    val orderedCalendarDays = remember(weekStartDay) {
        val firstCalDay = when (weekStartDay) {
            WeekStartDay.SATURDAY -> Calendar.SATURDAY
            WeekStartDay.SUNDAY -> Calendar.SUNDAY
            WeekStartDay.MONDAY -> Calendar.MONDAY
        }
        List(7) { offset -> ((firstCalDay - 1 + offset) % 7) + 1 }
    }
    val formatter = remember { SimpleDateFormat("EEE", Locale.getDefault()) }

    Row(modifier = Modifier.fillMaxWidth()) {
        orderedCalendarDays.forEach { calDay ->
            val cal = Calendar.getInstance().apply { set(Calendar.DAY_OF_WEEK, calDay) }
            Text(
                text = formatter.format(cal.time),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun MonthDaysGrid(
    month: Int,
    year: Int,
    weekStartDay: WeekStartDay,
    selectedDateMillis: Long,
    todayMillis: Long,
    tasksByDayMillis: Map<Long, List<TaskItem>>,
    onSelectDate: (Long) -> Unit
) {
    val firstCalDay = when (weekStartDay) {
        WeekStartDay.SATURDAY -> Calendar.SATURDAY
        WeekStartDay.SUNDAY -> Calendar.SUNDAY
        WeekStartDay.MONDAY -> Calendar.MONDAY
    }

    val cells = remember(month, year, weekStartDay) {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val firstDayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
        val leadingEmpty = (firstDayOfWeek - firstCalDay + 7) % 7
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)

        val list = mutableListOf<Pair<Int, Long>?>()
        repeat(leadingEmpty) { list.add(null) }
        for (day in 1..daysInMonth) {
            cal.set(Calendar.DAY_OF_MONTH, day)
            list.add(day to DashboardCalculator.startOfDayMillis(cal.timeInMillis))
        }
        while (list.size % 7 != 0) {
            list.add(null)
        }
        list.chunked(7)
    }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        cells.forEach { week ->
            Row(modifier = Modifier.fillMaxWidth()) {
                week.forEach { cell ->
                    if (cell == null) {
                        Spacer(modifier = Modifier.weight(1f).height(48.dp))
                    } else {
                        val (dayNumber, dayMillis) = cell
                        CalendarDayCell(
                            dayNumber = dayNumber,
                            isSelected = dayMillis == selectedDateMillis,
                            isToday = dayMillis == todayMillis,
                            dayTasks = tasksByDayMillis[dayMillis].orEmpty(),
                            onClick = { onSelectDate(dayMillis) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WeekDaysRow(
    selectedDateMillis: Long,
    weekStartDay: WeekStartDay,
    todayMillis: Long,
    tasksByDayMillis: Map<Long, List<TaskItem>>,
    onSelectDate: (Long) -> Unit
) {
    val firstCalDay = when (weekStartDay) {
        WeekStartDay.SATURDAY -> Calendar.SATURDAY
        WeekStartDay.SUNDAY -> Calendar.SUNDAY
        WeekStartDay.MONDAY -> Calendar.MONDAY
    }
    val weekDays = remember(selectedDateMillis, weekStartDay) {
        val cal = Calendar.getInstance().apply { timeInMillis = selectedDateMillis }
        val diff = (cal.get(Calendar.DAY_OF_WEEK) - firstCalDay + 7) % 7
        cal.add(Calendar.DAY_OF_YEAR, -diff)
        List(7) { idx ->
            val d = cal.get(Calendar.DAY_OF_MONTH)
            val m = DashboardCalculator.startOfDayMillis(cal.timeInMillis)
            cal.add(Calendar.DAY_OF_YEAR, 1)
            d to m
        }
    }

    Row(modifier = Modifier.fillMaxWidth()) {
        weekDays.forEach { (dayNumber, dayMillis) ->
            CalendarDayCell(
                dayNumber = dayNumber,
                isSelected = dayMillis == selectedDateMillis,
                isToday = dayMillis == todayMillis,
                dayTasks = tasksByDayMillis[dayMillis].orEmpty(),
                onClick = { onSelectDate(dayMillis) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun CalendarDayCell(
    dayNumber: Int,
    isSelected: Boolean,
    isToday: Boolean,
    dayTasks: List<TaskItem>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val semantic = LocalPocketOpsColors.current
    val bgColor = when {
        isSelected -> MaterialTheme.colorScheme.primary
        isToday -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
        else -> Color.Transparent
    }
    val textColor = when {
        isSelected -> Color.White
        isToday -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurface
    }

    Column(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .then(
                if (isToday && !isSelected) {
                    Modifier.border(1.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp))
                } else Modifier
            )
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = dayNumber.toString(),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium,
            color = textColor
        )
        if (dayTasks.isNotEmpty()) {
            Spacer(modifier = Modifier.height(3.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                dayTasks.take(3).forEach { task ->
                    val dotColor = when {
                        isSelected -> Color.White
                        task.isCompleted -> semantic.success
                        task.isOverdue -> MaterialTheme.colorScheme.error
                        else -> MaterialTheme.colorScheme.primary
                    }
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                }
            }
        }
    }
}
