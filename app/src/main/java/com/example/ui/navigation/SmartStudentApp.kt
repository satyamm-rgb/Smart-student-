package com.example.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.screens.AttendanceScreen
import com.example.ui.screens.ExpenseTrackerScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.ProfileSettingsScreen
import com.example.ui.screens.RoutineScreen
import com.example.ui.screens.SmartInsightsScreen
import com.example.ui.screens.StudyPlannerScreen
import com.example.ui.viewmodel.SmartStudentViewModel

object Routes {
    const val HOME = "home"
    const val EXPENSES = "expenses"
    const val ATTENDANCE = "attendance"
    const val ROUTINE = "routine"
    const val PROFILE = "profile"
    const val STUDY_PLANNER = "study_planner"
    const val SMART_INSIGHTS = "smart_insights"
}

private data class NavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val PrimaryTabs = listOf(
    NavTab(Routes.HOME, "Home", Icons.Filled.Home, Icons.Outlined.Home, "tab_home"),
    NavTab(Routes.EXPENSES, "Expenses", Icons.Filled.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet, "tab_expenses"),
    NavTab(Routes.ATTENDANCE, "Attendance", Icons.Filled.EventAvailable, Icons.Outlined.EventAvailable, "tab_attendance"),
    NavTab(Routes.ROUTINE, "Routine", Icons.Filled.Schedule, Icons.Outlined.Schedule, "tab_routine"),
    NavTab(Routes.PROFILE, "Profile", Icons.Filled.Person, Icons.Outlined.Person, "tab_profile")
)

@Composable
fun SmartStudentApp(viewModel: SmartStudentViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val selectedExpenseMonth by viewModel.selectedExpenseMonth.collectAsStateWithLifecycle()
    val selectedExpenseCategory by viewModel.selectedExpenseCategory.collectAsStateWithLifecycle()
    val expenseSearchQuery by viewModel.expenseSearchQuery.collectAsStateWithLifecycle()
    val selectedAttendanceMonth by viewModel.selectedAttendanceMonth.collectAsStateWithLifecycle()
    val selectedAttendanceDate by viewModel.selectedAttendanceDate.collectAsStateWithLifecycle()
    val selectedRoutineDate by viewModel.selectedRoutineDate.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.snackbarMessage) {
        val msg = state.snackbarMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeSnackbar()
        }
    }

    when {
        state.isLoading -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.secondary)
            }
        }

        state.onboardingRequired -> {
            OnboardingScreen(
                currency = state.currency,
                onComplete = { name, college, course, semester, budget, studyTarget, loadRoutine ->
                    viewModel.completeOnboarding(
                        name = name,
                        collegeName = college,
                        course = course,
                        semester = semester,
                        monthlyBudget = budget,
                        dailyStudyTarget = studyTarget,
                        loadStarterRoutine = loadRoutine
                    )
                }
            )
        }

        else -> {
            val navController = rememberNavController()
            val backStackEntry by navController.currentBackStackEntryAsState()
            val currentRoute = backStackEntry?.destination?.route ?: Routes.HOME
            val isTopLevel = PrimaryTabs.any { it.route == currentRoute }

            fun navigateTab(route: String) {
                navController.navigate(route) {
                    popUpTo(navController.graph.findStartDestination().id) {
                        saveState = true
                    }
                    launchSingleTop = true
                    restoreState = true
                }
            }

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useRail = maxWidth >= 700.dp

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = MaterialTheme.colorScheme.background,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    bottomBar = {
                        if (isTopLevel && !useRail) {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface,
                                tonalElevation = 4.dp
                            ) {
                                PrimaryTabs.forEach { tab ->
                                    val selected = currentRoute == tab.route
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { navigateTab(tab.route) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = tab.label,
                                                style = MaterialTheme.typography.labelSmall,
                                                maxLines = 1
                                            )
                                        },
                                        modifier = Modifier.testTag(tab.testTag)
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
                        if (isTopLevel && useRail) {
                            NavigationRail(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .statusBarsPadding(),
                                containerColor = MaterialTheme.colorScheme.surface
                            ) {
                                PrimaryTabs.forEach { tab ->
                                    val selected = currentRoute == tab.route
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { navigateTab(tab.route) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label
                                            )
                                        },
                                        label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                        modifier = Modifier.testTag(tab.testTag)
                                    )
                                }
                            }
                        }

                        NavHost(
                            navController = navController,
                            startDestination = Routes.HOME,
                            modifier = Modifier.weight(1f)
                        ) {
                            composable(Routes.HOME) {
                                HomeDashboardScreen(
                                    state = state,
                                    onNavigateExpenses = { navigateTab(Routes.EXPENSES) },
                                    onNavigateAttendance = { navigateTab(Routes.ATTENDANCE) },
                                    onNavigateRoutine = { navigateTab(Routes.ROUTINE) },
                                    onNavigateStudyPlanner = { navController.navigate(Routes.STUDY_PLANNER) },
                                    onNavigateInsights = { navController.navigate(Routes.SMART_INSIGHTS) },
                                    onToggleRoutineTask = { taskId, completed ->
                                        viewModel.toggleRoutineCompletion(taskId, state.todayIso, completed)
                                    }
                                )
                            }

                            composable(Routes.EXPENSES) {
                                ExpenseTrackerScreen(
                                    state = state,
                                    selectedMonth = selectedExpenseMonth,
                                    selectedCategory = selectedExpenseCategory,
                                    searchQuery = expenseSearchQuery,
                                    onShiftMonth = viewModel::shiftExpenseMonth,
                                    onSelectCategory = viewModel::setExpenseCategoryFilter,
                                    onSearchChange = viewModel::setExpenseSearchQuery,
                                    onSaveExpense = viewModel::saveExpense,
                                    onDeleteExpense = viewModel::deleteExpense,
                                    onUpdateBudget = viewModel::updateMonthlyBudget
                                )
                            }

                            composable(Routes.ATTENDANCE) {
                                AttendanceScreen(
                                    state = state,
                                    selectedMonth = selectedAttendanceMonth,
                                    selectedDateIso = selectedAttendanceDate,
                                    onShiftMonth = viewModel::shiftAttendanceMonth,
                                    onSelectDate = viewModel::selectAttendanceDate,
                                    onSaveSubject = viewModel::saveSubject,
                                    onDeleteSubject = viewModel::deleteSubject,
                                    onMarkAttendance = { subjectId, dateIso, status ->
                                        viewModel.markAttendance(subjectId, dateIso, status)
                                    },
                                    onToggleRecord = viewModel::toggleAttendanceRecordStatus,
                                    onDeleteRecord = viewModel::deleteAttendanceRecord
                                )
                            }

                            composable(Routes.ROUTINE) {
                                RoutineScreen(
                                    state = state,
                                    selectedDateIso = selectedRoutineDate,
                                    onSelectDate = viewModel::selectRoutineDate,
                                    onSaveTask = viewModel::saveRoutineTask,
                                    onDeleteTask = viewModel::deleteRoutineTask,
                                    onToggleCompletion = viewModel::toggleRoutineCompletion,
                                    onLoadStarterRoutine = viewModel::loadDefaultRoutineTemplate
                                )
                            }

                            composable(Routes.PROFILE) {
                                ProfileSettingsScreen(
                                    state = state,
                                    onUpdateProfile = viewModel::updateProfile,
                                    onSetThemeMode = viewModel::setThemeMode,
                                    onSetCurrency = viewModel::setCurrency,
                                    onNavigateStudyPlanner = { navController.navigate(Routes.STUDY_PLANNER) },
                                    onNavigateInsights = { navController.navigate(Routes.SMART_INSIGHTS) },
                                    onExportBackupJson = viewModel::generateBackupJson,
                                    onImportBackupJson = viewModel::restoreFromBackupJson,
                                    onExportExpensesCsv = viewModel::generateExpensesCsv,
                                    onExportAttendanceCsv = viewModel::generateAttendanceCsv,
                                    onResetAllData = viewModel::resetAllData,
                                    onNotify = viewModel::showMessage
                                )
                            }

                            composable(Routes.STUDY_PLANNER) {
                                StudyPlannerScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onUpdateDailyTarget = viewModel::updateDailyStudyTarget,
                                    onLogSession = viewModel::logStudySession,
                                    onDeleteSession = viewModel::deleteStudySession,
                                    onSaveGoal = viewModel::saveStudyGoal,
                                    onToggleGoal = viewModel::toggleStudyGoalCompleted,
                                    onDeleteGoal = viewModel::deleteStudyGoal,
                                    onSaveAssignment = viewModel::saveAssignment,
                                    onToggleAssignment = viewModel::toggleAssignmentCompleted,
                                    onDeleteAssignment = viewModel::deleteAssignment,
                                    onSaveExam = viewModel::saveExam,
                                    onDeleteExam = viewModel::deleteExam
                                )
                            }

                            composable(Routes.SMART_INSIGHTS) {
                                SmartInsightsScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
