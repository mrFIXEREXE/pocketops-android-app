package com.example.presentation.tasks

import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.entity.TaskEntity
import com.example.domain.model.TaskItem
import com.example.domain.model.TaskPriority
import com.example.domain.model.UiState
import com.example.presentation.components.EmptyStateView
import com.example.presentation.components.ErrorStateCard
import com.example.presentation.components.LoadingStateView
import com.example.presentation.components.PocketOpsConfirmDialog
import com.example.presentation.components.TaskCard
import com.example.presentation.components.TaskDetailSheet
import com.example.presentation.components.TaskFormSheet
import kotlinx.coroutines.launch

@Composable
fun TasksScreen(
    viewModel: TasksViewModel,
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
    var showSortMenu by remember { mutableStateOf(false) }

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
                modifier = Modifier.testTag("tasks_add_fab")
            ) {
                Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.tasks_add))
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
                    val filter = data.filterState
                    val currentSelectedTask = selectedTaskForDetail?.let { sel ->
                        data.tasks.firstOrNull { it.id == sel.id } ?: sel
                    }

                    Column(
                        modifier = Modifier
                            .widthIn(max = 720.dp)
                            .fillMaxSize()
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.tasks_title),
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Box {
                                    Surface(
                                        onClick = { showSortMenu = true },
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surface
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Sort,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                            val sortLabel = when (filter.sortMode) {
                                                TaskSortMode.DUE_DATE -> R.string.sort_due_date
                                                TaskSortMode.PRIORITY -> R.string.sort_priority
                                                TaskSortMode.CREATED -> R.string.sort_created
                                            }
                                            Text(
                                                text = stringResource(sortLabel),
                                                style = MaterialTheme.typography.labelMedium
                                            )
                                        }
                                    }
                                    DropdownMenu(
                                        expanded = showSortMenu,
                                        onDismissRequest = { showSortMenu = false }
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.sort_due_date)) },
                                            onClick = {
                                                viewModel.updateSortMode(TaskSortMode.DUE_DATE)
                                                showSortMenu = false
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.sort_priority)) },
                                            onClick = {
                                                viewModel.updateSortMode(TaskSortMode.PRIORITY)
                                                showSortMenu = false
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.sort_created)) },
                                            onClick = {
                                                viewModel.updateSortMode(TaskSortMode.CREATED)
                                                showSortMenu = false
                                            }
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            OutlinedTextField(
                                value = filter.query,
                                onValueChange = viewModel::updateQuery,
                                placeholder = { Text(stringResource(R.string.tasks_search_hint)) },
                                leadingIcon = {
                                    Icon(Icons.Filled.Search, contentDescription = null)
                                },
                                trailingIcon = {
                                    if (filter.query.isNotEmpty()) {
                                        IconButton(onClick = { viewModel.updateQuery("") }) {
                                            Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.action_clear))
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("tasks_search_input")
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                TaskSmartFilter.entries.forEach { smart ->
                                    val labelRes = when (smart) {
                                        TaskSmartFilter.ALL -> R.string.filter_all
                                        TaskSmartFilter.TODAY -> R.string.filter_today
                                        TaskSmartFilter.OVERDUE -> R.string.filter_overdue
                                        TaskSmartFilter.UNASSIGNED -> R.string.filter_unassigned
                                        TaskSmartFilter.COMPLETED -> R.string.filter_completed
                                    }
                                    FilterChip(
                                        selected = filter.smartFilter == smart,
                                        onClick = { viewModel.updateSmartFilter(smart) },
                                        label = { Text(stringResource(labelRes)) }
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = filter.priorityFilter == null,
                                    onClick = { viewModel.updatePriorityFilter(null) },
                                    label = { Text(stringResource(R.string.priority_all)) }
                                )
                                TaskPriority.entries.forEach { pri ->
                                    val labelRes = when (pri) {
                                        TaskPriority.HIGH -> R.string.priority_high
                                        TaskPriority.MEDIUM -> R.string.priority_medium
                                        TaskPriority.LOW -> R.string.priority_low
                                    }
                                    FilterChip(
                                        selected = filter.priorityFilter == pri,
                                        onClick = { viewModel.updatePriorityFilter(pri) },
                                        label = { Text(stringResource(labelRes)) }
                                    )
                                }
                            }
                        }

                        if (data.tasks.isEmpty()) {
                            Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                                EmptyStateView(
                                    title = stringResource(R.string.tasks_empty_title),
                                    description = stringResource(R.string.tasks_empty_desc),
                                    actionLabel = stringResource(R.string.tasks_add),
                                    onActionClick = {
                                        editingTask = null
                                        showTaskSheet = true
                                    }
                                )
                            }
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(
                                    start = 16.dp,
                                    end = 16.dp,
                                    top = 4.dp,
                                    bottom = 92.dp
                                ),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(data.tasks, key = { it.id }) { task ->
                                    TaskCard(
                                        task = task,
                                        onToggleComplete = {
                                            viewModel.toggleTaskCompletion(task.id) { completed ->
                                                if (completed) {
                                                    scope.launch {
                                                        snackbarHostState.showSnackbar(
                                                            context.getString(R.string.snackbar_completed)
                                                        )
                                                    }
                                                }
                                            }
                                        },
                                        onClick = { selectedTaskForDetail = task },
                                        onDeleteRequest = { taskPendingDelete = task }
                                    )
                                }
                            }
                        }
                    }

                    if (showTaskSheet) {
                        TaskFormSheet(
                            existingTask = editingTask,
                            projects = data.projects,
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
                            onToggleTaskComplete = {
                                viewModel.toggleTaskCompletion(currentSelectedTask.id)
                            },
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
