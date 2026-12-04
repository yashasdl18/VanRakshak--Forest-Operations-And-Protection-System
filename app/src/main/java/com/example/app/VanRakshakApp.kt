package com.example.app

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.outlined.Assignment
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Report
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.ReportProblem
import androidx.compose.material.icons.outlined.Settings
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
import androidx.compose.ui.text.style.TextOverflow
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
import com.example.core.model.Permission
import com.example.core.model.SessionState
import com.example.core.model.UserPreferences
import com.example.core.model.UserRole
import com.example.core.service.PermissionService
import com.example.ui.screens.admin.AnalyticsPlaceholderScreen
import com.example.ui.screens.admin.OperationsOverviewScreen
import com.example.ui.screens.admin.UserManagementScreen
import com.example.ui.screens.auth.AccessDeniedScreen
import com.example.ui.screens.auth.LoginScreen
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
import com.example.ui.screens.reports.CitizenReportDetailScreen
import com.example.ui.screens.reports.CitizenReportScreen
import com.example.ui.screens.reports.CitizenReportViewModel
import com.example.ui.screens.reports.MapLocationPickerScreen
import com.example.ui.screens.reports.MyReportsScreen
import com.example.ui.screens.reports.MyReportsViewModel
import com.example.ui.screens.reports.ReportReviewScreen
import com.example.ui.screens.reports.ReportSubmissionSuccessScreen
import com.example.ui.screens.splash.SplashScreen
import com.example.ui.screens.tasks.TaskDetailScreen
import com.example.ui.screens.tasks.TasksScreen
import com.example.ui.screens.tasks.TasksViewModel
import com.example.ui.components.LoadingStateView
import com.example.ui.theme.VanRakshakTheme

private data class TopLevelDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val DestHomeCitizen = TopLevelDestination(
    route = NavRoutes.HOME,
    label = "Home",
    selectedIcon = Icons.Filled.Home,
    unselectedIcon = Icons.Outlined.Home,
    testTag = "nav_home"
)

private val DestDashboard = TopLevelDestination(
    route = NavRoutes.HOME,
    label = "Dashboard",
    selectedIcon = Icons.Filled.Home,
    unselectedIcon = Icons.Outlined.Home,
    testTag = "nav_home"
)

private val DestMyReports = TopLevelDestination(
    route = NavRoutes.MY_REPORTS,
    label = "Reports",
    selectedIcon = Icons.Filled.Report,
    unselectedIcon = Icons.Outlined.ReportProblem,
    testTag = "nav_incidents"
)

private val DestIncidents = TopLevelDestination(
    route = NavRoutes.INCIDENTS,
    label = "Incidents",
    selectedIcon = Icons.Filled.Report,
    unselectedIcon = Icons.Outlined.ReportProblem,
    testTag = "nav_incidents"
)

private val DestMap = TopLevelDestination(
    route = NavRoutes.MAP,
    label = "Map",
    selectedIcon = Icons.Filled.Map,
    unselectedIcon = Icons.Outlined.Map,
    testTag = "nav_map"
)

private val DestTasks = TopLevelDestination(
    route = NavRoutes.TASKS,
    label = "Tasks",
    selectedIcon = Icons.AutoMirrored.Filled.Assignment,
    unselectedIcon = Icons.AutoMirrored.Outlined.Assignment,
    testTag = "nav_tasks"
)

private val DestAlerts = TopLevelDestination(
    route = NavRoutes.NOTIFICATIONS,
    label = "Alerts",
    selectedIcon = Icons.Filled.Notifications,
    unselectedIcon = Icons.Outlined.Notifications,
    testTag = "nav_notifications"
)

private val DestAdminOps = TopLevelDestination(
    route = NavRoutes.ADMIN_OPERATIONS,
    label = "Operations",
    selectedIcon = Icons.Filled.AdminPanelSettings,
    unselectedIcon = Icons.Outlined.AdminPanelSettings,
    testTag = "nav_admin_operations"
)

private val DestAdminUsers = TopLevelDestination(
    route = NavRoutes.ADMIN_USERS,
    label = "Users",
    selectedIcon = Icons.Filled.Groups,
    unselectedIcon = Icons.Outlined.Groups,
    testTag = "nav_admin_users"
)

private val DestAdminAnalytics = TopLevelDestination(
    route = NavRoutes.ADMIN_ANALYTICS,
    label = "Analytics",
    selectedIcon = Icons.Filled.Analytics,
    unselectedIcon = Icons.Outlined.Analytics,
    testTag = "nav_admin_analytics"
)

private val DestSettings = TopLevelDestination(
    route = NavRoutes.SETTINGS,
    label = "Settings",
    selectedIcon = Icons.Filled.Settings,
    unselectedIcon = Icons.Outlined.Settings,
    testTag = "nav_settings"
)

private val DestProfile = TopLevelDestination(
    route = NavRoutes.PROFILE,
    label = "Profile",
    selectedIcon = Icons.Filled.Person,
    unselectedIcon = Icons.Outlined.Person,
    testTag = "nav_profile"
)

private fun destinationsForRole(
    role: UserRole?,
    useNavRail: Boolean
): List<TopLevelDestination> {
    if (role == null) return emptyList()
    val candidates = when (role) {
        UserRole.CITIZEN -> listOf(
            DestHomeCitizen,
            DestMyReports,
            DestAlerts,
            DestProfile
        )
        UserRole.FOREST_OFFICER -> if (useNavRail) {
            listOf(DestDashboard, DestIncidents, DestMap, DestTasks, DestAlerts, DestProfile)
        } else {
            listOf(DestDashboard, DestIncidents, DestMap, DestTasks, DestProfile)
        }
        UserRole.ADMINISTRATOR -> if (useNavRail) {
            listOf(
                DestDashboard,
                DestIncidents,
                DestAdminOps,
                DestAdminUsers,
                DestAdminAnalytics,
                DestSettings,
                DestProfile
            )
        } else {
            listOf(
                DestDashboard,
                DestIncidents,
                DestAdminOps,
                DestAdminUsers,
                DestProfile
            )
        }
    }
    return candidates.filter { PermissionService.canAccessRoute(role, it.route) }
}

private val PublicRoutes = setOf(
    NavRoutes.SPLASH,
    NavRoutes.ONBOARDING,
    NavRoutes.LOGIN
)

@Composable
fun VanRakshakApp(
    container: AppContainer,
    startDestination: String = NavRoutes.SPLASH,
    navController: NavHostController = rememberNavController()
) {
    val appViewModel: AppViewModel = viewModel(
        factory = AppViewModel.Factory(
            preferencesRepository = container.preferencesRepository,
            authService = container.authService
        )
    )
    val preferences by appViewModel.preferences.collectAsStateWithLifecycle()
    val sessionState by appViewModel.sessionState.collectAsStateWithLifecycle()
    val isSessionInitialized by appViewModel.isSessionInitialized.collectAsStateWithLifecycle()
    val unreadCount by appViewModel.unreadNotificationCount.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(preferences.storageErrorMessage) {
        val message = preferences.storageErrorMessage
        if (!message.isNullOrBlank()) {
            snackbarHostState.showSnackbar(message)
            appViewModel.clearStorageWarning()
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val currentRoute = currentDestination?.route

    // Enforce unauthenticated / expired session redirect safely without loops
    LaunchedEffect(sessionState, isSessionInitialized, currentRoute) {
        if (isSessionInitialized &&
            sessionState !is SessionState.Authenticated &&
            currentRoute != null &&
            !PublicRoutes.contains(currentRoute)
        ) {
            navController.navigate(NavRoutes.LOGIN) {
                popUpTo(navController.graph.findStartDestination().id) {
                    inclusive = true
                }
                launchSingleTop = true
            }
        }
    }

    VanRakshakTheme(themeMode = preferences.themeMode) {
        val authenticatedSession = sessionState as? SessionState.Authenticated
        val effectiveRole = authenticatedSession?.effectiveRole

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavRail = maxWidth >= 600.dp
            val visibleDestinations = remember(effectiveRole, useNavRail) {
                destinationsForRole(effectiveRole, useNavRail)
            }
            val showChrome = authenticatedSession != null &&
                visibleDestinations.any { it.route == currentRoute }

            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (showChrome && !useNavRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            visibleDestinations.forEach { dest ->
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
                                    label = {
                                        Text(
                                            text = dest.label,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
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
                            visibleDestinations.forEach { dest ->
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
                                    label = {
                                        Text(
                                            text = dest.label,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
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
                        sessionState = sessionState,
                        isSessionInitialized = isSessionInitialized,
                        unreadCount = unreadCount,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun ProtectedRoute(
    sessionState: SessionState,
    isSessionInitialized: Boolean,
    route: String,
    appViewModel: AppViewModel,
    onAuthenticatedNavigateHome: () -> Unit,
    onReturnDashboard: () -> Unit,
    content: @Composable (SessionState.Authenticated) -> Unit
) {
    val loginUiState by appViewModel.loginUiState.collectAsStateWithLifecycle()
    if (!isSessionInitialized && sessionState !is SessionState.Authenticated) {
        LoadingStateView()
        return
    }
    when (sessionState) {
        is SessionState.Unauthenticated -> {
            LoginScreen(
                loginUiState = loginUiState,
                demoEntries = appViewModel.demoCredentialEntries,
                isSessionExpired = false,
                expiredUsername = null,
                onLoginSubmit = { user, pass, remember ->
                    appViewModel.login(user, pass, remember, onSuccess = onAuthenticatedNavigateHome)
                },
                onQuickDemoLogin = { role, remember ->
                    appViewModel.quickDemoLogin(role, remember, onSuccess = onAuthenticatedNavigateHome)
                },
                onClearAuthError = appViewModel::clearLoginError
            )
        }

        is SessionState.Expired -> {
            LoginScreen(
                loginUiState = loginUiState,
                demoEntries = appViewModel.demoCredentialEntries,
                isSessionExpired = true,
                expiredUsername = sessionState.lastUsername,
                onLoginSubmit = { user, pass, remember ->
                    appViewModel.login(user, pass, remember, onSuccess = onAuthenticatedNavigateHome)
                },
                onQuickDemoLogin = { role, remember ->
                    appViewModel.quickDemoLogin(role, remember, onSuccess = onAuthenticatedNavigateHome)
                },
                onClearAuthError = appViewModel::clearLoginError
            )
        }

        is SessionState.Authenticated -> {
            if (PermissionService.canAccessRoute(sessionState.effectiveRole, route)) {
                content(sessionState)
            } else {
                AccessDeniedScreen(
                    attemptedRoute = route,
                    activeRole = sessionState.effectiveRole,
                    onReturnDashboard = onReturnDashboard
                )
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
    preferences: UserPreferences,
    sessionState: SessionState,
    isSessionInitialized: Boolean,
    unreadCount: Int,
    modifier: Modifier = Modifier
) {
    val dashboardViewModel: DashboardViewModel = viewModel(
        factory = DashboardViewModel.Factory(
            container.dashboardService,
            container.incidentService,
            container.taskService,
            container.authService
        )
    )
    val incidentsViewModel: IncidentsViewModel = viewModel(
        factory = IncidentsViewModel.Factory(container.incidentService)
    )
    val mapViewModel: MapViewModel = viewModel(
        factory = MapViewModel.Factory(
            container.dashboardService,
            container.incidentService,
            container.deviceLocationService,
            container.mapConfiguration
        )
    )
    val tasksViewModel: TasksViewModel = viewModel(
        factory = TasksViewModel.Factory(container.taskService)
    )
    val citizenReportViewModel: CitizenReportViewModel = viewModel(
        factory = CitizenReportViewModel.Factory(
            container.incidentService,
            container.deviceLocationService
        )
    )
    val myReportsViewModel: MyReportsViewModel = viewModel(
        factory = MyReportsViewModel.Factory(container.incidentService)
    )

    val loginUiState by appViewModel.loginUiState.collectAsStateWithLifecycle()

    val navigateHomeAfterLogin: () -> Unit = {
        navController.navigate(NavRoutes.HOME) {
            popUpTo(navController.graph.findStartDestination().id) {
                inclusive = true
            }
            launchSingleTop = true
        }
    }

    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = modifier
    ) {
        composable(NavRoutes.SPLASH) {
            SplashScreen(
                onboardingCompleted = preferences.onboardingCompleted,
                isAuthenticated = sessionState is SessionState.Authenticated,
                onNavigateNext = { completed, authenticated ->
                    val target = when {
                        !completed -> NavRoutes.ONBOARDING
                        authenticated -> NavRoutes.HOME
                        else -> NavRoutes.LOGIN
                    }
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
                    val target = if (sessionState is SessionState.Authenticated) {
                        NavRoutes.HOME
                    } else {
                        NavRoutes.LOGIN
                    }
                    navController.navigate(target) {
                        popUpTo(NavRoutes.ONBOARDING) { inclusive = true }
                    }
                }
            )
        }

        composable(NavRoutes.LOGIN) {
            LaunchedEffect(sessionState) {
                if (sessionState is SessionState.Authenticated) {
                    navigateHomeAfterLogin()
                }
            }
            val expiredState = sessionState as? SessionState.Expired
            LoginScreen(
                loginUiState = loginUiState,
                demoEntries = appViewModel.demoCredentialEntries,
                isSessionExpired = expiredState != null,
                expiredUsername = expiredState?.lastUsername,
                onLoginSubmit = { user, pass, remember ->
                    appViewModel.login(user, pass, remember, onSuccess = navigateHomeAfterLogin)
                },
                onQuickDemoLogin = { role, remember ->
                    appViewModel.quickDemoLogin(role, remember, onSuccess = navigateHomeAfterLogin)
                },
                onClearAuthError = appViewModel::clearLoginError
            )
        }

        composable(NavRoutes.HOME) {
            ProtectedRoute(
                sessionState = sessionState,
                isSessionInitialized = isSessionInitialized,
                route = NavRoutes.HOME,
                appViewModel = appViewModel,
                onAuthenticatedNavigateHome = navigateHomeAfterLogin,
                onReturnDashboard = navigateHomeAfterLogin
            ) { authSession ->
                DashboardScreen(
                    viewModel = dashboardViewModel,
                    authSession = authSession,
                    unreadNotificationCount = unreadCount,
                    onNotificationsClick = { navController.navigate(NavRoutes.NOTIFICATIONS) },
                    onReportIncidentClick = { category ->
                        citizenReportViewModel.startNewDraft(category)
                        navController.navigate(NavRoutes.citizenReport(category))
                    },
                    onMyReportsClick = { navigateToTopLevel(navController, NavRoutes.MY_REPORTS) },
                    onCitizenReportClick = { id -> navController.navigate(NavRoutes.citizenReportDetail(id)) },
                    onViewAllIncidentsClick = { navigateToTopLevel(navController, NavRoutes.INCIDENTS) },
                    onIncidentClick = { id -> navController.navigate(NavRoutes.incidentDetail(id)) },
                    onViewAllTasksClick = { navigateToTopLevel(navController, NavRoutes.TASKS) },
                    onTaskClick = { id -> navController.navigate(NavRoutes.taskDetail(id)) },
                    onOpenMapClick = { navigateToTopLevel(navController, NavRoutes.MAP) },
                    onOpenAdminOperationsClick = { navigateToTopLevel(navController, NavRoutes.ADMIN_OPERATIONS) },
                    onOpenAdminUsersClick = { navigateToTopLevel(navController, NavRoutes.ADMIN_USERS) },
                    onOpenAdminAnalyticsClick = { navController.navigate(NavRoutes.ADMIN_ANALYTICS) },
                    onOpenSettingsClick = { navController.navigate(NavRoutes.SETTINGS) },
                    onSwitchRoleClick = { navigateToTopLevel(navController, NavRoutes.PROFILE) }
                )
            }
        }

        composable(NavRoutes.INCIDENTS) {
            ProtectedRoute(
                sessionState = sessionState,
                isSessionInitialized = isSessionInitialized,
                route = NavRoutes.INCIDENTS,
                appViewModel = appViewModel,
                onAuthenticatedNavigateHome = navigateHomeAfterLogin,
                onReturnDashboard = navigateHomeAfterLogin
            ) { authSession ->
                IncidentsScreen(
                    viewModel = incidentsViewModel,
                    activeRole = authSession.effectiveRole,
                    userId = authSession.user.id,
                    onIncidentClick = { id -> navController.navigate(NavRoutes.incidentDetail(id)) }
                )
            }
        }

        composable(NavRoutes.MY_REPORTS) {
            ProtectedRoute(
                sessionState = sessionState,
                isSessionInitialized = isSessionInitialized,
                route = NavRoutes.MY_REPORTS,
                appViewModel = appViewModel,
                onAuthenticatedNavigateHome = navigateHomeAfterLogin,
                onReturnDashboard = navigateHomeAfterLogin
            ) { authSession ->
                MyReportsScreen(
                    viewModel = myReportsViewModel,
                    authSession = authSession,
                    onCreateNewReport = {
                        citizenReportViewModel.startNewDraft(null)
                        navController.navigate(NavRoutes.citizenReport())
                    },
                    onReportClick = { id -> navController.navigate(NavRoutes.citizenReportDetail(id)) },
                    onReturnDashboard = navigateHomeAfterLogin
                )
            }
        }

        composable(NavRoutes.MAP) {
            ProtectedRoute(
                sessionState = sessionState,
                isSessionInitialized = isSessionInitialized,
                route = NavRoutes.MAP,
                appViewModel = appViewModel,
                onAuthenticatedNavigateHome = navigateHomeAfterLogin,
                onReturnDashboard = navigateHomeAfterLogin
            ) { authSession ->
                MapScreen(
                    viewModel = mapViewModel,
                    activeRole = authSession.effectiveRole,
                    userId = authSession.user.id,
                    onIncidentClick = { id -> navController.navigate(NavRoutes.incidentDetail(id)) }
                )
            }
        }

        composable(NavRoutes.TASKS) {
            ProtectedRoute(
                sessionState = sessionState,
                isSessionInitialized = isSessionInitialized,
                route = NavRoutes.TASKS,
                appViewModel = appViewModel,
                onAuthenticatedNavigateHome = navigateHomeAfterLogin,
                onReturnDashboard = navigateHomeAfterLogin
            ) {
                TasksScreen(
                    viewModel = tasksViewModel,
                    onTaskClick = { id -> navController.navigate(NavRoutes.taskDetail(id)) }
                )
            }
        }

        composable(NavRoutes.PROFILE) {
            ProtectedRoute(
                sessionState = sessionState,
                isSessionInitialized = isSessionInitialized,
                route = NavRoutes.PROFILE,
                appViewModel = appViewModel,
                onAuthenticatedNavigateHome = navigateHomeAfterLogin,
                onReturnDashboard = navigateHomeAfterLogin
            ) { authSession ->
                ProfileScreen(
                    authSession = authSession,
                    preferences = preferences,
                    canAccessSystemSettings = PermissionService.hasPermission(
                        authSession.effectiveRole,
                        Permission.ACCESS_SYSTEM_SETTINGS
                    ),
                    onSwitchDemoRole = appViewModel::switchDemoRole,
                    onRestoreOriginalUser = appViewModel::restoreOriginalDemoUser,
                    onUpdateDisplayName = appViewModel::updateOwnDisplayName,
                    onResetProfile = appViewModel::resetOwnProfile,
                    onSimulateSessionExpiration = appViewModel::simulateSessionExpiration,
                    onLogout = {
                        appViewModel.logout()
                        navController.navigate(NavRoutes.LOGIN) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                inclusive = true
                            }
                            launchSingleTop = true
                        }
                    },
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
        }

        composable(NavRoutes.SETTINGS) {
            ProtectedRoute(
                sessionState = sessionState,
                isSessionInitialized = isSessionInitialized,
                route = NavRoutes.SETTINGS,
                appViewModel = appViewModel,
                onAuthenticatedNavigateHome = navigateHomeAfterLogin,
                onReturnDashboard = navigateHomeAfterLogin
            ) {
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
        }

        composable(NavRoutes.ADMIN_OPERATIONS) {
            ProtectedRoute(
                sessionState = sessionState,
                isSessionInitialized = isSessionInitialized,
                route = NavRoutes.ADMIN_OPERATIONS,
                appViewModel = appViewModel,
                onAuthenticatedNavigateHome = navigateHomeAfterLogin,
                onReturnDashboard = navigateHomeAfterLogin
            ) {
                OperationsOverviewScreen()
            }
        }

        composable(NavRoutes.ADMIN_USERS) {
            ProtectedRoute(
                sessionState = sessionState,
                isSessionInitialized = isSessionInitialized,
                route = NavRoutes.ADMIN_USERS,
                appViewModel = appViewModel,
                onAuthenticatedNavigateHome = navigateHomeAfterLogin,
                onReturnDashboard = navigateHomeAfterLogin
            ) {
                UserManagementScreen(demoUsers = container.authService.getDemoUserDirectory())
            }
        }

        composable(NavRoutes.ADMIN_ANALYTICS) {
            ProtectedRoute(
                sessionState = sessionState,
                isSessionInitialized = isSessionInitialized,
                route = NavRoutes.ADMIN_ANALYTICS,
                appViewModel = appViewModel,
                onAuthenticatedNavigateHome = navigateHomeAfterLogin,
                onReturnDashboard = navigateHomeAfterLogin
            ) {
                AnalyticsPlaceholderScreen()
            }
        }

        composable(NavRoutes.NOTIFICATIONS) {
            ProtectedRoute(
                sessionState = sessionState,
                isSessionInitialized = isSessionInitialized,
                route = NavRoutes.NOTIFICATIONS,
                appViewModel = appViewModel,
                onAuthenticatedNavigateHome = navigateHomeAfterLogin,
                onReturnDashboard = navigateHomeAfterLogin
            ) { authSession ->
                NotificationsScreen(
                    activeRole = authSession.effectiveRole,
                    readNotificationIds = preferences.readNotificationIds,
                    onBack = {
                        if (!navController.popBackStack()) {
                            navigateToTopLevel(navController, NavRoutes.HOME)
                        }
                    },
                    onMarkRead = appViewModel::markNotificationRead,
                    onMarkAllRead = appViewModel::markAllNotificationsRead,
                    onOpenIncident = { id -> navController.navigate(NavRoutes.incidentDetail(id)) },
                    onOpenTask = { id -> navController.navigate(NavRoutes.taskDetail(id)) }
                )
            }
        }

        composable(
            route = NavRoutes.INCIDENT_DETAIL,
            arguments = listOf(navArgument(NavRoutes.ARG_INCIDENT_ID) { type = NavType.StringType })
        ) { backStackEntry ->
            val incidentId = backStackEntry.arguments?.getString(NavRoutes.ARG_INCIDENT_ID).orEmpty()
            ProtectedRoute(
                sessionState = sessionState,
                isSessionInitialized = isSessionInitialized,
                route = NavRoutes.incidentDetail(incidentId),
                appViewModel = appViewModel,
                onAuthenticatedNavigateHome = navigateHomeAfterLogin,
                onReturnDashboard = navigateHomeAfterLogin
            ) { authSession ->
                val canManage = PermissionService.hasAnyPermission(
                    authSession.effectiveRole,
                    Permission.VIEW_ASSIGNED_INCIDENTS,
                    Permission.VIEW_ALL_INCIDENTS
                )
                IncidentDetailScreen(
                    incidentId = incidentId,
                    incidentService = container.incidentService,
                    activeRole = authSession.effectiveRole,
                    userId = authSession.user.id,
                    canManageIncident = canManage,
                    onBack = { navController.popBackStack() },
                    onReturnDashboard = navigateHomeAfterLogin
                )
            }
        }

        composable(
            route = NavRoutes.CITIZEN_REPORT_DETAIL,
            arguments = listOf(navArgument(NavRoutes.ARG_INCIDENT_ID) { type = NavType.StringType })
        ) { backStackEntry ->
            val incidentId = backStackEntry.arguments?.getString(NavRoutes.ARG_INCIDENT_ID).orEmpty()
            ProtectedRoute(
                sessionState = sessionState,
                isSessionInitialized = isSessionInitialized,
                route = NavRoutes.citizenReportDetail(incidentId),
                appViewModel = appViewModel,
                onAuthenticatedNavigateHome = navigateHomeAfterLogin,
                onReturnDashboard = navigateHomeAfterLogin
            ) { authSession ->
                CitizenReportDetailScreen(
                    incidentId = incidentId,
                    incidentService = container.incidentService,
                    authSession = authSession,
                    onBack = { navController.popBackStack() },
                    onReturnDashboard = navigateHomeAfterLogin
                )
            }
        }

        composable(
            route = NavRoutes.TASK_DETAIL,
            arguments = listOf(navArgument(NavRoutes.ARG_TASK_ID) { type = NavType.StringType })
        ) { backStackEntry ->
            val taskId = backStackEntry.arguments?.getString(NavRoutes.ARG_TASK_ID).orEmpty()
            ProtectedRoute(
                sessionState = sessionState,
                isSessionInitialized = isSessionInitialized,
                route = NavRoutes.taskDetail(taskId),
                appViewModel = appViewModel,
                onAuthenticatedNavigateHome = navigateHomeAfterLogin,
                onReturnDashboard = navigateHomeAfterLogin
            ) { authSession ->
                val canUpdate = PermissionService.hasPermission(
                    authSession.effectiveRole,
                    Permission.UPDATE_TASK_STATUS_MOCK
                )
                TaskDetailScreen(
                    taskId = taskId,
                    taskService = container.taskService,
                    canUpdateStatus = canUpdate,
                    onTaskUpdated = {
                        tasksViewModel.loadTasks()
                        dashboardViewModel.loadDashboard()
                    },
                    onBack = { navController.popBackStack() },
                    onOpenIncident = { id -> navController.navigate(NavRoutes.incidentDetail(id)) }
                )
            }
        }

        composable(
            route = NavRoutes.CITIZEN_REPORT,
            arguments = listOf(
                navArgument(NavRoutes.ARG_CATEGORY) {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            )
        ) { backStackEntry ->
            val category = backStackEntry.arguments?.getString(NavRoutes.ARG_CATEGORY)
            ProtectedRoute(
                sessionState = sessionState,
                isSessionInitialized = isSessionInitialized,
                route = NavRoutes.citizenReport(category),
                appViewModel = appViewModel,
                onAuthenticatedNavigateHome = navigateHomeAfterLogin,
                onReturnDashboard = navigateHomeAfterLogin
            ) { authSession ->
                CitizenReportScreen(
                    viewModel = citizenReportViewModel,
                    authSession = authSession,
                    onNavigateToReview = { navController.navigate(NavRoutes.REPORT_REVIEW) },
                    onNavigateToMapPicker = { navController.navigate(NavRoutes.MAP_LOCATION_PICKER) },
                    onBack = { navController.popBackStack() },
                    onReturnDashboard = navigateHomeAfterLogin
                )
            }
        }

        composable(NavRoutes.MAP_LOCATION_PICKER) {
            ProtectedRoute(
                sessionState = sessionState,
                isSessionInitialized = isSessionInitialized,
                route = NavRoutes.MAP_LOCATION_PICKER,
                appViewModel = appViewModel,
                onAuthenticatedNavigateHome = navigateHomeAfterLogin,
                onReturnDashboard = navigateHomeAfterLogin
            ) { authSession ->
                MapLocationPickerScreen(
                    viewModel = citizenReportViewModel,
                    mapConfiguration = container.mapConfiguration,
                    authSession = authSession,
                    onLocationConfirmed = { navController.popBackStack() },
                    onBack = { navController.popBackStack() },
                    onReturnDashboard = navigateHomeAfterLogin
                )
            }
        }

        composable(NavRoutes.REPORT_REVIEW) {
            ProtectedRoute(
                sessionState = sessionState,
                isSessionInitialized = isSessionInitialized,
                route = NavRoutes.REPORT_REVIEW,
                appViewModel = appViewModel,
                onAuthenticatedNavigateHome = navigateHomeAfterLogin,
                onReturnDashboard = navigateHomeAfterLogin
            ) { authSession ->
                ReportReviewScreen(
                    viewModel = citizenReportViewModel,
                    authSession = authSession,
                    onEditReport = { navController.popBackStack() },
                    onSubmitted = { created ->
                        navController.navigate(NavRoutes.reportSuccess(created.id)) {
                            popUpTo(NavRoutes.CITIZEN_REPORT) { inclusive = true }
                            launchSingleTop = true
                        }
                    },
                    onReturnDashboard = navigateHomeAfterLogin
                )
            }
        }

        composable(
            route = NavRoutes.REPORT_SUCCESS,
            arguments = listOf(navArgument(NavRoutes.ARG_INCIDENT_ID) { type = NavType.StringType })
        ) { backStackEntry ->
            val incidentId = backStackEntry.arguments?.getString(NavRoutes.ARG_INCIDENT_ID).orEmpty()
            ProtectedRoute(
                sessionState = sessionState,
                isSessionInitialized = isSessionInitialized,
                route = NavRoutes.reportSuccess(incidentId),
                appViewModel = appViewModel,
                onAuthenticatedNavigateHome = navigateHomeAfterLogin,
                onReturnDashboard = navigateHomeAfterLogin
            ) { authSession ->
                ReportSubmissionSuccessScreen(
                    incidentId = incidentId,
                    incidentService = container.incidentService,
                    authSession = authSession,
                    onViewDetails = { id ->
                        navController.navigate(NavRoutes.citizenReportDetail(id)) {
                            popUpTo(NavRoutes.HOME)
                        }
                    },
                    onGoToMyReports = { navigateToTopLevel(navController, NavRoutes.MY_REPORTS) },
                    onBackToDashboard = { navigateToTopLevel(navController, NavRoutes.HOME) }
                )
            }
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
            ProtectedRoute(
                sessionState = sessionState,
                isSessionInitialized = isSessionInitialized,
                route = NavRoutes.reportPlaceholder(category),
                appViewModel = appViewModel,
                onAuthenticatedNavigateHome = navigateHomeAfterLogin,
                onReturnDashboard = navigateHomeAfterLogin
            ) {
                ReportPlaceholderScreen(
                    selectedCategory = category,
                    onBack = { navController.popBackStack() }
                )
            }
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
