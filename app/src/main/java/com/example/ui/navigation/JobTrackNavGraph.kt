package com.example.ui.navigation

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Work
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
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
import com.example.AppContainer
import com.example.core.i18n.LocalAppStrings
import com.example.core.model.AppLanguage
import com.example.ui.components.viewModelFactory
import com.example.ui.screens.calendar.CalendarScreen
import com.example.ui.screens.calendar.CalendarViewModel
import com.example.ui.screens.dashboard.DashboardScreen
import com.example.ui.screens.dashboard.DashboardViewModel
import com.example.ui.screens.jobs.ExamFormScreen
import com.example.ui.screens.jobs.ExamFormViewModel
import com.example.ui.screens.jobs.JobDetailScreen
import com.example.ui.screens.jobs.JobDetailViewModel
import com.example.ui.screens.jobs.JobFormScreen
import com.example.ui.screens.jobs.JobFormViewModel
import com.example.ui.screens.jobs.JobsListScreen
import com.example.ui.screens.jobs.JobsListViewModel
import com.example.ui.screens.notifications.NotificationsScreen
import com.example.ui.screens.notifications.NotificationsViewModel
import com.example.ui.screens.settings.SettingsScreen
import com.example.ui.screens.settings.SettingsViewModel

object Routes {
    const val DASHBOARD = "dashboard"
    const val JOBS = "jobs"
    const val CALENDAR = "calendar"
    const val NOTIFICATIONS = "notifications"
    const val SETTINGS = "settings"
    const val JOB_FORM = "job_form?jobId={jobId}"
    const val JOB_DETAIL = "job_detail/{jobId}"
    const val EXAM_FORM = "exam_form/{jobId}?examId={examId}"

    fun jobForm(jobId: Long? = null): String =
        if (jobId != null && jobId > 0L) "job_form?jobId=$jobId" else "job_form?jobId=-1"

    fun jobDetail(jobId: Long): String = "job_detail/$jobId"

    fun examForm(jobId: Long, examId: Long? = null): String =
        if (examId != null && examId > 0L) "exam_form/$jobId?examId=$examId" else "exam_form/$jobId?examId=-1"
}

private data class BottomNavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

@Composable
fun JobTrackAppRoot(
    container: AppContainer,
    language: AppLanguage,
    deepLinkJobId: Long?,
    onDeepLinkConsumed: () -> Unit
) {
    val navController = rememberNavController()
    val strings = LocalAppStrings.current

    LaunchedEffect(deepLinkJobId) {
        if (deepLinkJobId != null && deepLinkJobId > 0L) {
            navController.navigate(Routes.jobDetail(deepLinkJobId)) {
                launchSingleTop = true
            }
            onDeepLinkConsumed()
        }
    }

    val tabs = listOf(
        BottomNavTab(Routes.DASHBOARD, strings.navHome, Icons.Filled.Home, Icons.Outlined.Home),
        BottomNavTab(Routes.JOBS, strings.navJobs, Icons.Filled.Work, Icons.Outlined.WorkOutline),
        BottomNavTab(Routes.CALENDAR, strings.navCalendar, Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth),
        BottomNavTab(Routes.NOTIFICATIONS, strings.navNotifications, Icons.Filled.Notifications, Icons.Outlined.Notifications),
        BottomNavTab(Routes.SETTINGS, strings.navSettings, Icons.Filled.Settings, Icons.Outlined.Settings)
    )

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val isTopLevelRoute = tabs.any { tab ->
        currentDestination?.hierarchy?.any { it.route == tab.route } == true
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (isTopLevelRoute && !useNavRail) {
                    NavigationBar(windowInsets = WindowInsets.navigationBars) {
                        tabs.forEach { tab ->
                            val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.testTag("nav_tab_${tab.route}")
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
                if (isTopLevelRoute && useNavRail) {
                    NavigationRail {
                        tabs.forEach { tab ->
                            val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                modifier = Modifier.testTag("rail_tab_${tab.route}")
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = Routes.DASHBOARD,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(Routes.DASHBOARD) {
                        val vm: DashboardViewModel = viewModel(
                            factory = viewModelFactory { DashboardViewModel(container.repository) }
                        )
                        DashboardScreen(
                            viewModel = vm,
                            language = language,
                            onAddCircular = { navController.navigate(Routes.jobForm()) },
                            onOpenJobDetail = { jobId -> navController.navigate(Routes.jobDetail(jobId)) },
                            onOpenAllJobs = {
                                navController.navigate(Routes.JOBS) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        )
                    }

                    composable(Routes.JOBS) {
                        val vm: JobsListViewModel = viewModel(
                            factory = viewModelFactory { JobsListViewModel(container.repository) }
                        )
                        JobsListScreen(
                            viewModel = vm,
                            language = language,
                            onAddJob = { navController.navigate(Routes.jobForm()) },
                            onOpenJobDetail = { jobId -> navController.navigate(Routes.jobDetail(jobId)) }
                        )
                    }

                    composable(Routes.CALENDAR) {
                        val vm: CalendarViewModel = viewModel(
                            factory = viewModelFactory { CalendarViewModel(container.repository) }
                        )
                        CalendarScreen(
                            viewModel = vm,
                            language = language,
                            onOpenJobDetail = { jobId -> navController.navigate(Routes.jobDetail(jobId)) }
                        )
                    }

                    composable(Routes.NOTIFICATIONS) {
                        val vm: NotificationsViewModel = viewModel(
                            factory = viewModelFactory {
                                NotificationsViewModel(
                                    container.repository,
                                    container.preferencesManager,
                                    container.reminderScheduler
                                )
                            }
                        )
                        NotificationsScreen(
                            viewModel = vm,
                            language = language,
                            onOpenJobDetail = { jobId -> navController.navigate(Routes.jobDetail(jobId)) }
                        )
                    }

                    composable(Routes.SETTINGS) {
                        val vm: SettingsViewModel = viewModel(
                            factory = viewModelFactory {
                                SettingsViewModel(
                                    container.preferencesManager,
                                    container.backupManager,
                                    container.reminderScheduler
                                )
                            }
                        )
                        SettingsScreen(viewModel = vm)
                    }

                    composable(
                        route = Routes.JOB_FORM,
                        arguments = listOf(navArgument("jobId") {
                            type = NavType.LongType
                            defaultValue = -1L
                        })
                    ) { entry ->
                        val jobIdArg = entry.arguments?.getLong("jobId")?.takeIf { it > 0L }
                        val vm: JobFormViewModel = viewModel(
                            factory = viewModelFactory {
                                JobFormViewModel(container.repository, jobIdArg)
                            }
                        )
                        JobFormScreen(
                            viewModel = vm,
                            language = language,
                            isEditMode = jobIdArg != null,
                            onNavigateBack = { navController.popBackStack() },
                            onSaved = { savedId ->
                                if (jobIdArg == null) {
                                    navController.navigate(Routes.jobDetail(savedId)) {
                                        popUpTo(Routes.JOB_FORM) { inclusive = true }
                                    }
                                } else {
                                    navController.popBackStack()
                                }
                            }
                        )
                    }

                    composable(
                        route = Routes.JOB_DETAIL,
                        arguments = listOf(navArgument("jobId") { type = NavType.LongType })
                    ) { entry ->
                        val jobId = entry.arguments?.getLong("jobId") ?: 0L
                        val vm: JobDetailViewModel = viewModel(
                            factory = viewModelFactory {
                                JobDetailViewModel(container.repository, jobId)
                            }
                        )
                        JobDetailScreen(
                            viewModel = vm,
                            language = language,
                            onNavigateBack = { navController.popBackStack() },
                            onEditJob = { id -> navController.navigate(Routes.jobForm(id)) },
                            onAddExam = { id -> navController.navigate(Routes.examForm(id)) },
                            onEditExam = { id, examId -> navController.navigate(Routes.examForm(id, examId)) }
                        )
                    }

                    composable(
                        route = Routes.EXAM_FORM,
                        arguments = listOf(
                            navArgument("jobId") { type = NavType.LongType },
                            navArgument("examId") {
                                type = NavType.LongType
                                defaultValue = -1L
                            }
                        )
                    ) { entry ->
                        val jobId = entry.arguments?.getLong("jobId") ?: 0L
                        val examIdArg = entry.arguments?.getLong("examId")?.takeIf { it > 0L }
                        val vm: ExamFormViewModel = viewModel(
                            factory = viewModelFactory {
                                ExamFormViewModel(container.repository, jobId, examIdArg)
                            }
                        )
                        ExamFormScreen(
                            viewModel = vm,
                            language = language,
                            isEditMode = examIdArg != null,
                            onNavigateBack = { navController.popBackStack() }
                        )
                    }
                }
            }
        }
    }
}
