package com.example.navigation

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.PocketOpsApplication
import com.example.R
import com.example.presentation.calendar.CalendarScreen
import com.example.presentation.calendar.CalendarViewModel
import com.example.presentation.dashboard.DashboardScreen
import com.example.presentation.dashboard.DashboardViewModel
import com.example.presentation.projects.ProjectDetailScreen
import com.example.presentation.projects.ProjectsScreen
import com.example.presentation.projects.ProjectsViewModel
import com.example.presentation.settings.SettingsScreen
import com.example.presentation.settings.SettingsViewModel
import com.example.presentation.statistics.StatisticsScreen
import com.example.presentation.statistics.StatisticsViewModel
import com.example.presentation.tasks.TasksScreen
import com.example.presentation.tasks.TasksViewModel

object PocketOpsRoutes {
    const val HOME = "home"
    const val PROJECTS = "projects"
    const val TASKS = "tasks"
    const val CALENDAR = "calendar"
    const val SETTINGS = "settings"
    const val STATISTICS = "statistics"
    const val PROJECT_DETAIL = "project_detail/{projectId}"

    fun projectDetailRoute(projectId: Long) = "project_detail/$projectId"
}

data class TopLevelDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val TopLevelDestinations = listOf(
    TopLevelDestination(
        route = PocketOpsRoutes.HOME,
        labelRes = R.string.nav_home,
        selectedIcon = Icons.Filled.Home,
        unselectedIcon = Icons.Outlined.Home,
        testTag = "nav_home"
    ),
    TopLevelDestination(
        route = PocketOpsRoutes.PROJECTS,
        labelRes = R.string.nav_projects,
        selectedIcon = Icons.Filled.Folder,
        unselectedIcon = Icons.Outlined.Folder,
        testTag = "nav_projects"
    ),
    TopLevelDestination(
        route = PocketOpsRoutes.TASKS,
        labelRes = R.string.nav_tasks,
        selectedIcon = Icons.Filled.CheckCircle,
        unselectedIcon = Icons.Outlined.CheckCircle,
        testTag = "nav_tasks"
    ),
    TopLevelDestination(
        route = PocketOpsRoutes.CALENDAR,
        labelRes = R.string.nav_calendar,
        selectedIcon = Icons.Filled.CalendarMonth,
        unselectedIcon = Icons.Outlined.CalendarMonth,
        testTag = "nav_calendar"
    ),
    TopLevelDestination(
        route = PocketOpsRoutes.SETTINGS,
        labelRes = R.string.nav_settings,
        selectedIcon = Icons.Filled.Settings,
        unselectedIcon = Icons.Outlined.Settings,
        testTag = "nav_settings"
    )
)

@Composable
fun PocketOpsNavHostApp(
    app: PocketOpsApplication,
    notificationPermissionDenied: Boolean,
    onRequestNotificationPermission: () -> Unit
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val isTopLevelRoute = TopLevelDestinations.any { dest ->
        currentDestination?.hierarchy?.any { it.route == dest.route } == true
    }

    val navigateToTopLevel: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val dashboardViewModel: DashboardViewModel = viewModel(
        factory = DashboardViewModel.Factory(app.repository, app.preferencesManager)
    )
    val projectsViewModel: ProjectsViewModel = viewModel(
        factory = ProjectsViewModel.Factory(app.repository, app.preferencesManager)
    )
    val tasksViewModel: TasksViewModel = viewModel(
        factory = TasksViewModel.Factory(app.repository, app.preferencesManager)
    )
    val calendarViewModel: CalendarViewModel = viewModel(
        factory = CalendarViewModel.Factory(app.repository, app.preferencesManager)
    )
    val statisticsViewModel: StatisticsViewModel = viewModel(
        factory = StatisticsViewModel.Factory(app.repository, app.preferencesManager)
    )
    val settingsViewModel: SettingsViewModel = viewModel(
        factory = SettingsViewModel.Factory(app.preferencesManager, app.repository, app.backupManager)
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 840.dp

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (isTopLevelRoute && !useNavigationRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp
                    ) {
                        TopLevelDestinations.forEach { dest ->
                            val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTopLevel(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(dest.labelRes),
                                        maxLines = 1
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isTopLevelRoute && useNavigationRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        TopLevelDestinations.forEach { dest ->
                            val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTopLevel(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = PocketOpsRoutes.HOME,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(PocketOpsRoutes.HOME) {
                        DashboardScreen(
                            viewModel = dashboardViewModel,
                            onOpenProjects = { navigateToTopLevel(PocketOpsRoutes.PROJECTS) },
                            onOpenTasks = { navigateToTopLevel(PocketOpsRoutes.TASKS) },
                            onOpenProjectDetail = { projectId ->
                                navController.navigate(PocketOpsRoutes.projectDetailRoute(projectId))
                            },
                            onOpenStatistics = {
                                navController.navigate(PocketOpsRoutes.STATISTICS)
                            },
                            onRequestNotificationPermission = onRequestNotificationPermission
                        )
                    }

                    composable(PocketOpsRoutes.PROJECTS) {
                        ProjectsScreen(
                            viewModel = projectsViewModel,
                            onOpenProjectDetail = { projectId ->
                                navController.navigate(PocketOpsRoutes.projectDetailRoute(projectId))
                            }
                        )
                    }

                    composable(PocketOpsRoutes.TASKS) {
                        TasksScreen(
                            viewModel = tasksViewModel,
                            onRequestNotificationPermission = onRequestNotificationPermission
                        )
                    }

                    composable(PocketOpsRoutes.CALENDAR) {
                        CalendarScreen(
                            viewModel = calendarViewModel,
                            onRequestNotificationPermission = onRequestNotificationPermission
                        )
                    }

                    composable(PocketOpsRoutes.SETTINGS) {
                        SettingsScreen(
                            viewModel = settingsViewModel,
                            notificationPermissionDenied = notificationPermissionDenied,
                            onRequestNotificationPermission = onRequestNotificationPermission
                        )
                    }

                    composable(PocketOpsRoutes.STATISTICS) {
                        StatisticsScreen(
                            viewModel = statisticsViewModel,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(
                        route = PocketOpsRoutes.PROJECT_DETAIL,
                        arguments = listOf(navArgument("projectId") { type = NavType.LongType })
                    ) { backStackEntry ->
                        val projectId = backStackEntry.arguments?.getLong("projectId") ?: return@composable
                        ProjectDetailScreen(
                            projectId = projectId,
                            viewModel = projectsViewModel,
                            onBack = { navController.popBackStack() },
                            onRequestNotificationPermission = onRequestNotificationPermission
                        )
                    }
                }
            }
        }
    }
}
