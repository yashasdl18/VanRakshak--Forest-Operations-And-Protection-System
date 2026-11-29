package com.example.app

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Report
import androidx.compose.material.icons.outlined.Assignment
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.ReportProblem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.core.constants.NavRoutes
import com.example.ui.screens.dashboard.DashboardScreen
import com.example.ui.screens.dashboard.DashboardViewModel
import com.example.ui.screens.incidents.IncidentDetailScreen
import com.example.ui.screens.incidents.IncidentsScreen
import com.example.ui.screens.incidents.IncidentsViewModel
import com.example.ui.screens.incidents.ReportPlaceholderScreen
import com.example.ui.screens.map.MapScreen
import com.example.ui.screens.map.MapViewModel
import com.example.ui.screens.notifications.NotificationsScreen
import com.example.ui.screens.onboarding.OnboardingScreen
import com.example.ui.screens.profile.ProfileScreen
import com.example.ui.screens.profile.SettingsScreen
import com.example.ui.screens.splash.SplashScreen
import com.example.ui.screens.tasks.TaskDetailScreen
import com.example.ui.screens.tasks.TasksScreen
import com.example.ui.screens.tasks.TasksViewModel
import com.example.ui.theme.VanRakshakTheme

private data class TopLevelDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val TopLevelDestinations = listOf(
    TopLevelDestination(
        route = NavRoutes.HOME,
        label = "Home",
        selectedIcon = Icons.Filled.Home,
        unselectedIcon = Icons.Outlined.Home,
        testTag = "nav_home"
    ),
    TopLevelDestination(
        route = NavRoutes.INCIDENTS,
        label = "Incidents",
        selectedIcon = Icons.Filled.Report,
        unselectedIcon = Icons.Outlined.ReportProblem,
        testTag = "nav_incidents"
    ),
    TopLevelDestination(
        route = NavRoutes.MAP,
        label = "Map",
        selectedIcon = Icons.Filled.Map,
        unselectedIcon = Icons.Outlined.Map,
        testTag = "nav_map"
    ),
    TopLevelDestination(
        route = NavRoutes.TASKS,
        label = "Tasks",
        selectedIcon = Icons.Filled.Assignment,
        unselectedIcon = Icons.Outlined.Assignment,
        testTag = "nav_tasks"
    ),
    TopLevelDestination(
        route = NavRoutes.PROFILE,
        label = "Profile",
        selectedIcon = Icons.Filled.Person,
        unselectedIcon = Icons.Outlined.Person,
        testTag = "nav_profile"
    )
)

@Composable
fun VanRakshakApp(
    container: AppContainer,
    startDestination: String = NavRoutes.SPLASH
) {
    val appViewModel: AppViewModel = viewModel(
        factory = AppViewModel.Factory(container.preferencesRepository)
    )
    val preferences by appViewModel.preferences.collectAsStateWithLifecycle()
    val unreadCount by appViewModel.unreadNotificationCount.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(preferences.storageErrorMessage) {
        val message = preferences.storageErrorMessage
        if (!message.isNullOrBlank()) {
            snackbarHostState.showSnackbar(message)
            appViewModel.clearStorageWarning()
        }
    }

    VanRakshakTheme(themeMode = preferences.themeMode) {
        val navBackStackEntry by navController.currentBackStackEntryAsState()
        val currentDestination = navBackStackEntry?.destination
        val currentRoute = currentDestination?.route
        val showChrome = TopLevelDestinations.any { it.route == currentRoute }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavRail = maxWidth >= 600.dp

            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (showChrome && !useNavRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            TopLevelDestinations.forEach { dest ->
                                val selected = currentDestination?.hierarchy?.any {
                                    it.route == dest.route
                                } == true
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateToTopLevel(navController, dest.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label
                                        )
                                    },
                                    label = { Text(dest.label, maxLines = 1) },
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
                    if (showChrome && useNavRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            TopLevelDestinations.forEach { dest ->
                                val selected = currentDestination?.hierarchy?.any {
                                    it.route == dest.route
                                } == true
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateToTopLevel(navController, dest.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label
                                        )
                                    },
                                    label = { Text(dest.label, maxLines = 1) },
                                    modifier = Modifier.testTag(dest.testTag)
                                )
                            }
                        }
                    }

                    VanRakshakNavHost(
                        navController = navController,
                        startDestination = startDestination,
                        container = container,
                        appViewModel = appViewModel,
                        preferences = preferences,
                        unreadCount = unreadCount,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun VanRakshakNavHost(
    navController: NavHostController,
    startDestination: String,
    container: AppContainer,
    appViewModel: AppViewModel,
    preferences: com.example.core.model.UserPreferences,
    unreadCount: Int,
    modifier: Modifier = Modifier
) {
    val dashboardViewModel: DashboardViewModel = viewModel(
        factory = DashboardViewModel.Factory(
            container.dashboardService,
            container.incidentService,
            container.taskService
        )
    )
    val incidentsViewModel: IncidentsViewModel = viewModel(
        factory = IncidentsViewModel.Factory(container.incidentService)
    )
    val mapViewModel: MapViewModel = viewModel(
        factory = MapViewModel.Factory(container.dashboardService, container.incidentService)
    )
    val tasksViewModel: TasksViewModel = viewModel(
        factory = TasksViewModel.Factory(container.taskService)
    )

    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = modifier
    ) {
        composable(NavRoutes.SPLASH) {
            SplashScreen(
                onboardingCompleted = preferences.onboardingCompleted,
                onNavigateNext = { completed ->
                    val target = if (completed) NavRoutes.HOME else NavRoutes.ONBOARDING
                    navController.navigate(target) {
                        popUpTo(NavRoutes.SPLASH) { inclusive = true }
                    }
                }
            )
        }

        composable(NavRoutes.ONBOARDING) {
            OnboardingScreen(
                onFinishOnboarding = {
                    appViewModel.completeOnboarding()
                    navController.navigate(NavRoutes.HOME) {
                        popUpTo(NavRoutes.ONBOARDING) { inclusive = true }
                    }
                }
            )
        }

        composable(NavRoutes.HOME) {
            DashboardScreen(
                viewModel = dashboardViewModel,
                demoRole = preferences.demoRole,
                unreadNotificationCount = unreadCount,
                onNotificationsClick = { navController.navigate(NavRoutes.NOTIFICATIONS) },
                onReportIncidentClick = { category ->
                    navController.navigate(NavRoutes.reportPlaceholder(category))
                },
                onViewAllIncidentsClick = { navigateToTopLevel(navController, NavRoutes.INCIDENTS) },
                onIncidentClick = { id -> navController.navigate(NavRoutes.incidentDetail(id)) },
                onViewAllTasksClick = { navigateToTopLevel(navController, NavRoutes.TASKS) },
                onTaskClick = { id -> navController.navigate(NavRoutes.taskDetail(id)) },
                onSwitchRoleClick = { navigateToTopLevel(navController, NavRoutes.PROFILE) }
            )
        }

        composable(NavRoutes.INCIDENTS) {
            IncidentsScreen(
                viewModel = incidentsViewModel,
                onIncidentClick = { id -> navController.navigate(NavRoutes.incidentDetail(id)) }
            )
        }

        composable(NavRoutes.MAP) {
            MapScreen(
                viewModel = mapViewModel,
                onIncidentClick = { id -> navController.navigate(NavRoutes.incidentDetail(id)) }
            )
        }

        composable(NavRoutes.TASKS) {
            TasksScreen(
                viewModel = tasksViewModel,
                onTaskClick = { id -> navController.navigate(NavRoutes.taskDetail(id)) }
            )
        }

        composable(NavRoutes.PROFILE) {
            ProfileScreen(
                preferences = preferences,
                onSelectDemoRole = appViewModel::setDemoRole,
                onToggleNotifications = appViewModel::setNotificationsEnabled,
                onSelectThemeMode = appViewModel::setThemeMode,
                onOpenSettings = { navController.navigate(NavRoutes.SETTINGS) },
                onResetOnboarding = {
                    appViewModel.resetOnboarding()
                    navController.navigate(NavRoutes.ONBOARDING) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            inclusive = true
                        }
                    }
                }
            )
        }

        composable(NavRoutes.SETTINGS) {
            SettingsScreen(
                preferences = preferences,
                onBack = { navController.popBackStack() },
                onToggleNotifications = appViewModel::setNotificationsEnabled,
                onSelectThemeMode = appViewModel::setThemeMode,
                onResetOnboarding = {
                    appViewModel.resetOnboarding()
                    navController.navigate(NavRoutes.ONBOARDING) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            inclusive = true
                        }
                    }
                }
            )
        }

        composable(NavRoutes.NOTIFICATIONS) {
            NotificationsScreen(
                readNotificationIds = preferences.readNotificationIds,
                onBack = { navController.popBackStack() },
                onMarkRead = appViewModel::markNotificationRead,
                onMarkAllRead = appViewModel::markAllNotificationsRead,
                onOpenIncident = { id -> navController.navigate(NavRoutes.incidentDetail(id)) },
                onOpenTask = { id -> navController.navigate(NavRoutes.taskDetail(id)) }
            )
        }

        composable(
            route = NavRoutes.INCIDENT_DETAIL,
            arguments = listOf(navArgument(NavRoutes.ARG_INCIDENT_ID) { type = NavType.StringType })
        ) { backStackEntry ->
            val incidentId = backStackEntry.arguments?.getString(NavRoutes.ARG_INCIDENT_ID).orEmpty()
            IncidentDetailScreen(
                incidentId = incidentId,
                incidentService = container.incidentService,
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = NavRoutes.TASK_DETAIL,
            arguments = listOf(navArgument(NavRoutes.ARG_TASK_ID) { type = NavType.StringType })
        ) { backStackEntry ->
            val taskId = backStackEntry.arguments?.getString(NavRoutes.ARG_TASK_ID).orEmpty()
            TaskDetailScreen(
                taskId = taskId,
                taskService = container.taskService,
                onBack = { navController.popBackStack() },
                onOpenIncident = { id -> navController.navigate(NavRoutes.incidentDetail(id)) }
            )
        }

        composable(
            route = NavRoutes.REPORT_PLACEHOLDER,
            arguments = listOf(
                navArgument(NavRoutes.ARG_CATEGORY) {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            )
        ) { backStackEntry ->
            val category = backStackEntry.arguments?.getString(NavRoutes.ARG_CATEGORY)
            ReportPlaceholderScreen(
                selectedCategory = category,
                onBack = { navController.popBackStack() }
            )
        }
    }
}

private fun navigateToTopLevel(navController: NavHostController, route: String) {
    navController.navigate(route) {
        popUpTo(NavRoutes.HOME) {
            saveState = true
        }
        launchSingleTop = true
        restoreState = true
    }
}
