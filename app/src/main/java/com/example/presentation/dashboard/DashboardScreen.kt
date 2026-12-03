package com.example.presentation.dashboard

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.PendingActions
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.entity.TaskEntity
import com.example.domain.model.AppLanguage
import com.example.domain.model.DashboardSummary
import com.example.domain.model.ProjectWithProgress
import com.example.domain.model.TaskItem
import com.example.domain.model.UiState
import com.example.presentation.components.EmptyStateView
import com.example.presentation.components.ErrorStateCard
import com.example.presentation.components.LoadingStateView
import com.example.presentation.components.PocketOpsCard
import com.example.presentation.components.PocketOpsConfirmDialog
import com.example.presentation.components.ProjectFormSheet
import com.example.presentation.components.TaskCard
import com.example.presentation.components.TaskDetailSheet
import com.example.presentation.components.TaskFormSheet
import com.example.presentation.components.formatFullHeaderDate
import com.example.presentation.components.parseHexColor
import com.example.presentation.components.projectIconForKey
import com.example.ui.theme.LocalPocketOpsColors
import kotlinx.coroutines.launch
import java.util.Calendar

@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel,
    onOpenProjects: () -> Unit,
    onOpenTasks: () -> Unit,
    onOpenProjectDetail: (Long) -> Unit,
    onOpenStatistics: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var showProjectSheet by remember { mutableStateOf(false) }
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
                modifier = Modifier.testTag("dashboard_quick_add_fab")
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = stringResource(R.string.quick_add)
                )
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
                is UiState.Error -> {
                    Box(modifier = Modifier.padding(16.dp)) {
                        ErrorStateCard(message = state.message)
                    }
                }
                is UiState.Success -> {
                    val data = state.data
                    val isArabic = data.userPreferences.language == AppLanguage.ARABIC
                    val currentSelectedTask = selectedTaskForDetail?.let { sel ->
                        data.upcomingTasks.firstOrNull { it.id == sel.id } ?: sel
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
                        verticalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        item {
                            DashboardHeader(
                                displayName = data.userPreferences.displayName,
                                onOpenStatistics = onOpenStatistics
                            )
                        }

                        item {
                            TodaysOverviewCard(
                                summary = data.summary,
                                onOpenStatistics = onOpenStatistics
                            )
                        }

                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.dashboard_my_projects),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    TextButton(
                                        onClick = { showProjectSheet = true },
                                        modifier = Modifier.testTag("dashboard_new_project_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Add,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(stringResource(R.string.projects_add))
                                    }
                                    TextButton(
                                        onClick = onOpenProjects,
                                        modifier = Modifier.testTag("dashboard_see_all_projects")
                                    ) {
                                        Text(stringResource(R.string.dashboard_see_all))
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))

                            if (data.activeProjects.isEmpty()) {
                                EmptyStateView(
                                    title = stringResource(R.string.dashboard_empty_projects_title),
                                    description = stringResource(R.string.dashboard_empty_projects_desc),
                                    actionLabel = stringResource(R.string.projects_add),
                                    onActionClick = { showProjectSheet = true },
                                    showIllustration = false
                                )
                            } else {
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    items(data.activeProjects, key = { it.id }) { project ->
                                        DashboardProjectMiniCard(
                                            project = project,
                                            onClick = { onOpenProjectDetail(project.id) }
                                        )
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
                                    text = stringResource(R.string.dashboard_upcoming_tasks),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                TextButton(
                                    onClick = onOpenTasks,
                                    modifier = Modifier.testTag("dashboard_see_all_tasks")
                                ) {
                                    Text(stringResource(R.string.dashboard_see_all))
                                }
                            }
                        }

                        if (data.upcomingTasks.isEmpty()) {
                            item {
                                EmptyStateView(
                                    title = stringResource(R.string.dashboard_empty_tasks_title),
                                    description = stringResource(R.string.dashboard_empty_tasks_desc),
                                    actionLabel = stringResource(R.string.tasks_add),
                                    onActionClick = {
                                        editingTask = null
                                        showTaskSheet = true
                                    },
                                    showIllustration = true
                                )
                            }
                        } else {
                            items(data.upcomingTasks, key = { it.id }) { task ->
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

                    if (showProjectSheet) {
                        ProjectFormSheet(
                            onDismiss = { showProjectSheet = false },
                            onSave = { project ->
                                viewModel.saveProject(project) {
                                    showProjectSheet = false
                                    scope.launch {
                                        snackbarHostState.showSnackbar(
                                            context.getString(R.string.snackbar_saved)
                                        )
                                    }
                                }
                            }
                        )
                    }

                    if (showTaskSheet) {
                        TaskFormSheet(
                            existingTask = editingTask,
                            projects = data.allProjectsRaw,
                            isArabic = isArabic,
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
                                viewModel.toggleTaskCompletion(currentSelectedTask.id) { completed ->
                                    if (completed) {
                                        selectedTaskForDetail = null
                                        scope.launch {
                                            snackbarHostState.showSnackbar(
                                                context.getString(R.string.snackbar_completed)
                                            )
                                        }
                                    }
                                }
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

@Composable
private fun DashboardHeader(
    displayName: String,
    onOpenStatistics: () -> Unit
) {
    val hour = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
    val greetingRes = when {
        hour < 12 -> R.string.greeting_morning
        hour < 18 -> R.string.greeting_afternoon
        else -> R.string.greeting_evening
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(id = R.drawable.ic_pocketops_logo),
                    contentDescription = stringResource(R.string.app_name),
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.Crop
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = stringResource(R.string.brand_company),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    onClick = onOpenStatistics,
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("dashboard_stats_icon_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.BarChart,
                            contentDescription = stringResource(R.string.nav_statistics),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Image(
                    painter = painterResource(id = R.drawable.img_profile_avatar),
                    contentDescription = displayName,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape),
                    contentScale = ContentScale.Crop
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        Text(
            text = "${stringResource(greetingRes)}, $displayName!",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = formatFullHeaderDate(System.currentTimeMillis()),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun TodaysOverviewCard(
    summary: DashboardSummary,
    onOpenStatistics: () -> Unit
) {
    val semantic = LocalPocketOpsColors.current
    val animatedProgress by animateFloatAsState(
        targetValue = (summary.productivityPercent / 100f).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 500),
        label = "overviewProgress"
    )

    PocketOpsCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.dashboard_overview_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${stringResource(R.string.dashboard_productivity)}: ${summary.productivityPercent}%",
                        style = MaterialTheme.typography.bodyMedium,
                        color = semantic.success,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Button(
                    onClick = onOpenStatistics,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier
                        .height(40.dp)
                        .testTag("dashboard_view_analytics_button")
                ) {
                    Text(
                        text = stringResource(R.string.dashboard_view_analytics),
                        style = MaterialTheme.typography.labelMedium
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(8.dp)),
                color = semantic.success,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                strokeCap = StrokeCap.Round
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OverviewMetricTile(
                    icon = Icons.Filled.FolderOpen,
                    label = stringResource(R.string.dashboard_active_projects),
                    value = summary.activeProjects.toString(),
                    accent = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                OverviewMetricTile(
                    icon = Icons.Filled.TaskAlt,
                    label = stringResource(R.string.dashboard_total_tasks),
                    value = summary.totalTasks.toString(),
                    accent = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OverviewMetricTile(
                    icon = Icons.Filled.CheckCircle,
                    label = stringResource(R.string.dashboard_completed),
                    value = summary.completedTasks.toString(),
                    accent = semantic.success,
                    modifier = Modifier.weight(1f)
                )
                OverviewMetricTile(
                    icon = Icons.Filled.PendingActions,
                    label = stringResource(R.string.dashboard_pending),
                    value = summary.pendingTasks.toString(),
                    accent = semantic.warning,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun OverviewMetricTile(
    icon: ImageVector,
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun DashboardProjectMiniCard(
    project: ProjectWithProgress,
    onClick: () -> Unit
) {
    val accent = parseHexColor(project.colorHex)
    PocketOpsCard(
        onClick = onClick,
        modifier = Modifier
            .width(210.dp)
            .testTag("dashboard_project_card_${project.id}")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = projectIconForKey(project.iconKey),
                        contentDescription = project.name,
                        tint = accent,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Text(
                    text = "${project.progressPercent}%",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = project.name,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.project_tasks_count, project.totalTasks),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(12.dp))

            LinearProgressIndicator(
                progress = { project.progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = accent,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                strokeCap = StrokeCap.Round
            )
        }
    }
}
