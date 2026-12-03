package com.example.presentation.projects

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.entity.TaskEntity
import com.example.domain.model.ProjectStatus
import com.example.domain.model.TaskItem
import com.example.presentation.components.EmptyStateView
import com.example.presentation.components.LoadingStateView
import com.example.presentation.components.PocketOpsCard
import com.example.presentation.components.PocketOpsConfirmDialog
import com.example.presentation.components.ProjectFormSheet
import com.example.presentation.components.ProjectStatusBadge
import com.example.presentation.components.TaskCard
import com.example.presentation.components.TaskDetailSheet
import com.example.presentation.components.TaskFormSheet
import com.example.presentation.components.formatShortDate
import com.example.presentation.components.parseHexColor
import com.example.presentation.components.projectIconForKey
import com.example.ui.theme.LocalPocketOpsColors
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectDetailScreen(
    projectId: Long,
    viewModel: ProjectsViewModel,
    onBack: () -> Unit,
    onRequestNotificationPermission: () -> Unit
) {
    BackHandler(onBack = onBack)

    val detailState by viewModel.observeProjectDetail(projectId)
        .collectAsStateWithLifecycle(initialValue = null)
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var showEditProject by remember { mutableStateOf(false) }
    var showDeleteProjectConfirm by remember { mutableStateOf(false) }
    var showTaskSheet by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<TaskEntity?>(null) }
    var selectedTaskForDetail by remember { mutableStateOf<TaskItem?>(null) }
    var taskPendingDelete by remember { mutableStateOf<TaskItem?>(null) }

    val project = detailState?.project
    val semantic = LocalPocketOpsColors.current

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("project_detail_back")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back)
                        )
                    }
                },
                title = {
                    Text(
                        text = project?.name ?: stringResource(R.string.project_details_title),
                        maxLines = 1
                    )
                },
                actions = {
                    if (project != null) {
                        IconButton(
                            onClick = { showEditProject = true },
                            modifier = Modifier.testTag("project_detail_edit")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Edit,
                                contentDescription = stringResource(R.string.projects_edit)
                            )
                        }
                        val isArchived = project.status == ProjectStatus.ARCHIVED
                        IconButton(
                            onClick = {
                                val nextStatus = if (isArchived) ProjectStatus.ACTIVE else ProjectStatus.ARCHIVED
                                viewModel.setProjectStatus(project.id, nextStatus) {
                                    scope.launch {
                                        snackbarHostState.showSnackbar(context.getString(R.string.snackbar_saved))
                                    }
                                }
                            },
                            modifier = Modifier.testTag("project_detail_archive")
                        ) {
                            Icon(
                                imageVector = if (isArchived) Icons.Filled.Unarchive else Icons.Filled.Archive,
                                contentDescription = stringResource(
                                    if (isArchived) R.string.project_unarchive else R.string.project_archive
                                )
                            )
                        }
                        IconButton(
                            onClick = { showDeleteProjectConfirm = true },
                            modifier = Modifier.testTag("project_detail_delete")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = stringResource(R.string.project_delete),
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            if (project != null) {
                FloatingActionButton(
                    onClick = {
                        editingTask = null
                        showTaskSheet = true
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = Color.White,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.testTag("project_detail_add_task_fab")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.tasks_add))
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            val content = detailState
            if (content == null) {
                LoadingStateView()
            } else if (content.project == null) {
                Box(modifier = Modifier.padding(16.dp)) {
                    EmptyStateView(
                        title = stringResource(R.string.projects_empty_title),
                        description = stringResource(R.string.projects_empty_desc),
                        actionLabel = stringResource(R.string.action_back),
                        onActionClick = onBack
                    )
                }
            } else {
                val p = content.project
                val accent = parseHexColor(p.colorHex)
                val currentSelectedTask = selectedTaskForDetail?.let { sel ->
                    content.tasks.firstOrNull { it.id == sel.id } ?: sel
                }

                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 8.dp,
                        bottom = 92.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        PocketOpsCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(18.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(46.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(accent.copy(alpha = 0.16f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = projectIconForKey(p.iconKey),
                                                contentDescription = p.name,
                                                tint = accent
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column {
                                            Text(
                                                text = p.name,
                                                style = MaterialTheme.typography.titleLarge,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = formatShortDate(p.createdAt),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    ProjectStatusBadge(status = p.status)
                                }

                                if (p.description.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = p.description,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                Spacer(modifier = Modifier.height(16.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = stringResource(R.string.dashboard_productivity),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "${p.progressPercent}%",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = accent
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                LinearProgressIndicator(
                                    progress = { p.progress },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(6.dp)),
                                    color = accent,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                    strokeCap = StrokeCap.Round
                                )

                                Spacer(modifier = Modifier.height(16.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    DetailStatPill(
                                        label = stringResource(R.string.dashboard_total_tasks),
                                        value = p.totalTasks.toString(),
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    DetailStatPill(
                                        label = stringResource(R.string.dashboard_completed),
                                        value = p.completedTasks.toString(),
                                        color = semantic.success,
                                        modifier = Modifier.weight(1f)
                                    )
                                    DetailStatPill(
                                        label = stringResource(R.string.project_overdue_tasks),
                                        value = p.overdueTasks.toString(),
                                        color = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Text(
                            text = stringResource(R.string.tasks_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }

                    if (content.tasks.isEmpty()) {
                        item {
                            EmptyStateView(
                                title = stringResource(R.string.tasks_empty_title),
                                description = stringResource(R.string.dashboard_empty_tasks_desc),
                                actionLabel = stringResource(R.string.tasks_add),
                                onActionClick = {
                                    editingTask = null
                                    showTaskSheet = true
                                },
                                showIllustration = false
                            )
                        }
                    } else {
                        items(content.tasks, key = { it.id }) { task ->
                            TaskCard(
                                task = task,
                                onToggleComplete = { viewModel.toggleTaskCompletion(task.id) },
                                onClick = { selectedTaskForDetail = task },
                                onDeleteRequest = { taskPendingDelete = task }
                            )
                        }
                    }
                }

                if (showEditProject && content.projectEntity != null) {
                    ProjectFormSheet(
                        existingProject = content.projectEntity,
                        onDismiss = { showEditProject = false },
                        onSave = { updated ->
                            viewModel.saveProject(updated) {
                                showEditProject = false
                                scope.launch {
                                    snackbarHostState.showSnackbar(context.getString(R.string.snackbar_saved))
                                }
                            }
                        }
                    )
                }

                if (showDeleteProjectConfirm) {
                    PocketOpsConfirmDialog(
                        title = stringResource(R.string.project_delete_confirm_title),
                        body = stringResource(R.string.project_delete_confirm_body),
                        confirmLabel = stringResource(R.string.action_delete),
                        onConfirm = {
                            showDeleteProjectConfirm = false
                            viewModel.deleteProject(projectId) {
                                onBack()
                            }
                        },
                        onDismiss = { showDeleteProjectConfirm = false }
                    )
                }

                if (showTaskSheet) {
                    TaskFormSheet(
                        existingTask = editingTask,
                        projects = content.allProjectsRaw,
                        initialProjectId = projectId,
                        isArabic = content.isArabic,
                        onRequestNotificationPermission = onRequestNotificationPermission,
                        onDismiss = {
                            showTaskSheet = false
                            editingTask = null
                        },
                        onSave = { savedTask ->
                            viewModel.saveTask(savedTask) {
                                showTaskSheet = false
                                editingTask = null
                                scope.launch {
                                    snackbarHostState.showSnackbar(context.getString(R.string.snackbar_saved))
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

@Composable
private fun DetailStatPill(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = color
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}
