package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.AssignmentEntity
import com.example.data.local.AttendanceRecordEntity
import com.example.data.local.ExamEntity
import com.example.data.local.ExpenseEntity
import com.example.data.local.RoutineCompletionEntity
import com.example.data.local.RoutineTaskEntity
import com.example.data.local.StudentProfileEntity
import com.example.data.local.StudyGoalEntity
import com.example.data.local.StudySessionEntity
import com.example.data.local.SubjectEntity
import com.example.data.model.AttendanceStatus
import com.example.data.model.CurrencyOption
import com.example.data.model.ExpenseCategory
import com.example.data.model.ThemeMode
import com.example.data.preferences.AppPreferences
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.SmartStudentRepository
import com.example.domain.AttendanceCalculator
import com.example.domain.AttendanceSummary
import com.example.domain.DateTimeUtils
import com.example.domain.SmartInsightsEngine
import com.example.domain.SmartInsightsReport
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class WeeklyProductivityDay(
    val dateIso: String,
    val dayLabel: String,
    val routinePercent: Float,
    val studyHours: Float
)

data class TodayRoutineItem(
    val task: RoutineTaskEntity,
    val isCompleted: Boolean
)

data class SubjectAttendanceItem(
    val subject: SubjectEntity,
    val summary: AttendanceSummary,
    val records: List<AttendanceRecordEntity>
)

data class AppUiState(
    val isLoading: Boolean = true,
    val profile: StudentProfileEntity? = null,
    val preferences: AppPreferences = AppPreferences(),
    val expenses: List<ExpenseEntity> = emptyList(),
    val subjects: List<SubjectEntity> = emptyList(),
    val attendanceRecords: List<AttendanceRecordEntity> = emptyList(),
    val routineTasks: List<RoutineTaskEntity> = emptyList(),
    val routineCompletions: List<RoutineCompletionEntity> = emptyList(),
    val studyGoals: List<StudyGoalEntity> = emptyList(),
    val studySessions: List<StudySessionEntity> = emptyList(),
    val assignments: List<AssignmentEntity> = emptyList(),
    val exams: List<ExamEntity> = emptyList(),
    val snackbarMessage: String? = null
) {
    val currency: CurrencyOption get() = preferences.currency
    val onboardingRequired: Boolean get() = !isLoading && (profile == null || !profile.onboardingCompleted)

    val todayIso: String get() = DateTimeUtils.todayIso()

    val currentMonthExpenses: List<ExpenseEntity>
        get() {
            val (y, m) = DateTimeUtils.currentYearMonth()
            val (start, end) = DateTimeUtils.monthBoundsMillis(y, m)
            return expenses.filter { it.timestampMillis in start until end }
        }

    val currentMonthSpent: Double get() = currentMonthExpenses.sumOf { it.amount }
    val monthlyBudget: Double get() = profile?.monthlyBudget ?: 0.0
    val remainingBudget: Double get() = monthlyBudget - currentMonthSpent

    val overallAttendance: AttendanceSummary
        get() = AttendanceCalculator.calculateOverall(subjects, attendanceRecords)

    val subjectAttendanceItems: List<SubjectAttendanceItem>
        get() = subjects.map { subject ->
            val recs = attendanceRecords.filter { it.subjectId == subject.id }
            SubjectAttendanceItem(
                subject = subject,
                summary = AttendanceCalculator.calculateForSubject(subject, attendanceRecords),
                records = recs
            )
        }

    fun routineItemsForDate(dateIso: String): List<TodayRoutineItem> {
        val dayIdx = DateTimeUtils.mondayBasedDayIndex(dateIso)
        val completedIds = routineCompletions
            .filter { it.dateIso == dateIso }
            .map { it.taskId }
            .toSet()
        return routineTasks
            .filter { DateTimeUtils.isTaskScheduledForDay(it.daysMask, dayIdx) }
            .sortedBy { it.startMinute }
            .map { task -> TodayRoutineItem(task = task, isCompleted = task.id in completedIds) }
    }

    val todayRoutineItems: List<TodayRoutineItem> get() = routineItemsForDate(todayIso)

    val todayRoutineProgress: Float
        get() {
            val items = todayRoutineItems
            if (items.isEmpty()) return 0f
            return items.count { it.isCompleted }.toFloat() / items.size.toFloat()
        }

    val weeklyProductivity: List<WeeklyProductivityDay>
        get() {
            val days = DateTimeUtils.lastNDaysIso(7)
            return days.map { iso ->
                val items = routineItemsForDate(iso)
                val pct = if (items.isEmpty()) 0f else (items.count { it.isCompleted }.toFloat() / items.size.toFloat()) * 100f
                val hrs = studySessions.filter { it.dateIso == iso }.sumOf { it.durationMinutes } / 60f
                WeeklyProductivityDay(
                    dateIso = iso,
                    dayLabel = DateTimeUtils.dayOfWeekShortLabel(iso),
                    routinePercent = pct,
                    studyHours = hrs
                )
            }
        }

    val insightsReport: SmartInsightsReport
        get() = SmartInsightsEngine.buildReport(
            profile = profile,
            expenses = expenses,
            subjects = subjects,
            attendanceRecords = attendanceRecords,
            routineTasks = routineTasks,
            routineCompletions = routineCompletions,
            studySessions = studySessions,
            currency = currency
        )
}

class SmartStudentViewModel(
    private val repository: SmartStudentRepository,
    private val preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val _snackbarMessage = MutableStateFlow<String?>(null)

    private val coreDataFlow = combine(
        repository.profileFlow,
        preferencesRepository.preferencesFlow,
        repository.expensesFlow,
        repository.subjectsFlow,
        repository.attendanceRecordsFlow
    ) { profile, prefs, expenses, subjects, records ->
        CoreDataBundle(profile, prefs, expenses, subjects, records)
    }

    private val plannerDataFlow = combine(
        repository.routineTasksFlow,
        repository.routineCompletionsFlow,
        repository.studyGoalsFlow,
        repository.studySessionsFlow,
        repository.assignmentsFlow
    ) { tasks, completions, goals, sessions, assignments ->
        PlannerDataBundle(tasks, completions, goals, sessions, assignments)
    }

    val uiState: StateFlow<AppUiState> = combine(
        coreDataFlow,
        plannerDataFlow,
        repository.examsFlow,
        _snackbarMessage
    ) { core, planner, exams, snackbar ->
        AppUiState(
            isLoading = false,
            profile = core.profile,
            preferences = core.prefs,
            expenses = core.expenses,
            subjects = core.subjects,
            attendanceRecords = core.records,
            routineTasks = planner.tasks,
            routineCompletions = planner.completions,
            studyGoals = planner.goals,
            studySessions = planner.sessions,
            assignments = planner.assignments,
            exams = exams,
            snackbarMessage = snackbar
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AppUiState(isLoading = true)
    )

    // Expense filter state
    private val _selectedExpenseMonth = MutableStateFlow(DateTimeUtils.currentYearMonth())
    val selectedExpenseMonth: StateFlow<Pair<Int, Int>> = _selectedExpenseMonth.asStateFlow()

    private val _selectedExpenseCategory = MutableStateFlow<ExpenseCategory?>(null)
    val selectedExpenseCategory: StateFlow<ExpenseCategory?> = _selectedExpenseCategory.asStateFlow()

    private val _expenseSearchQuery = MutableStateFlow("")
    val expenseSearchQuery: StateFlow<String> = _expenseSearchQuery.asStateFlow()

    // Attendance filter state
    private val _selectedAttendanceMonth = MutableStateFlow(DateTimeUtils.currentYearMonth())
    val selectedAttendanceMonth: StateFlow<Pair<Int, Int>> = _selectedAttendanceMonth.asStateFlow()

    private val _selectedAttendanceDate = MutableStateFlow(DateTimeUtils.todayIso())
    val selectedAttendanceDate: StateFlow<String> = _selectedAttendanceDate.asStateFlow()

    // Routine selected date
    private val _selectedRoutineDate = MutableStateFlow(DateTimeUtils.todayIso())
    val selectedRoutineDate: StateFlow<String> = _selectedRoutineDate.asStateFlow()

    fun consumeSnackbar() {
        _snackbarMessage.value = null
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    // Onboarding & Profile
    fun completeOnboarding(
        name: String,
        collegeName: String,
        course: String,
        semester: String,
        monthlyBudget: Double,
        dailyStudyTarget: Double,
        loadStarterRoutine: Boolean
    ) {
        viewModelScope.launch {
            repository.completeOnboarding(
                profile = StudentProfileEntity(
                    id = 1,
                    name = name.trim(),
                    collegeName = collegeName.trim(),
                    course = course.trim(),
                    semester = semester.trim(),
                    monthlyBudget = monthlyBudget.coerceAtLeast(0.0),
                    dailyStudyTargetHours = dailyStudyTarget.coerceIn(0.5, 16.0),
                    onboardingCompleted = true
                ),
                seedDefaultRoutine = loadStarterRoutine
            )
            _snackbarMessage.value = "Welcome to Smart Student, ${name.trim()}!"
        }
    }

    fun updateProfile(profile: StudentProfileEntity) {
        viewModelScope.launch {
            repository.saveProfile(profile.copy(id = 1, onboardingCompleted = true))
            _snackbarMessage.value = "Profile updated"
        }
    }

    fun updateMonthlyBudget(budget: Double) {
        viewModelScope.launch {
            val current = uiState.value.profile ?: StudentProfileEntity(onboardingCompleted = true)
            repository.saveProfile(current.copy(monthlyBudget = budget.coerceAtLeast(0.0)))
            _snackbarMessage.value = "Monthly budget updated"
        }
    }

    fun updateDailyStudyTarget(hours: Double) {
        viewModelScope.launch {
            val current = uiState.value.profile ?: StudentProfileEntity(onboardingCompleted = true)
            repository.saveProfile(current.copy(dailyStudyTargetHours = hours.coerceIn(0.5, 16.0)))
            _snackbarMessage.value = "Daily study target updated"
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferencesRepository.setThemeMode(mode) }
    }

    fun setCurrency(currency: CurrencyOption) {
        viewModelScope.launch {
            preferencesRepository.setCurrency(currency)
            _snackbarMessage.value = "Currency changed to ${currency.displayName}"
        }
    }

    // Expense actions
    fun shiftExpenseMonth(delta: Int) {
        val (y, m) = _selectedExpenseMonth.value
        _selectedExpenseMonth.value = DateTimeUtils.shiftYearMonth(y, m, delta)
    }

    fun setExpenseCategoryFilter(category: ExpenseCategory?) {
        _selectedExpenseCategory.value = category
    }

    fun setExpenseSearchQuery(query: String) {
        _expenseSearchQuery.value = query
    }

    fun saveExpense(expense: ExpenseEntity) {
        viewModelScope.launch {
            if (expense.id == 0L) {
                repository.addExpense(expense)
                _snackbarMessage.value = "Expense added"
            } else {
                repository.updateExpense(expense)
                _snackbarMessage.value = "Expense updated"
            }
        }
    }

    fun deleteExpense(expense: ExpenseEntity) {
        viewModelScope.launch {
            repository.deleteExpense(expense)
            _snackbarMessage.value = "Expense deleted"
        }
    }

    // Attendance actions
    fun shiftAttendanceMonth(delta: Int) {
        val (y, m) = _selectedAttendanceMonth.value
        _selectedAttendanceMonth.value = DateTimeUtils.shiftYearMonth(y, m, delta)
    }

    fun selectAttendanceDate(dateIso: String) {
        _selectedAttendanceDate.value = dateIso
    }

    fun saveSubject(subject: SubjectEntity) {
        viewModelScope.launch {
            if (subject.id == 0L) {
                repository.addSubject(subject)
                _snackbarMessage.value = "Subject added"
            } else {
                repository.updateSubject(subject)
                _snackbarMessage.value = "Subject updated"
            }
        }
    }

    fun deleteSubject(subject: SubjectEntity) {
        viewModelScope.launch {
            repository.deleteSubject(subject)
            _snackbarMessage.value = "Subject deleted"
        }
    }

    fun markAttendance(subjectId: Long, dateIso: String, status: AttendanceStatus, note: String = "") {
        viewModelScope.launch {
            repository.markAttendance(subjectId, dateIso, status, note)
            _snackbarMessage.value = "Marked ${status.label} for ${DateTimeUtils.formatShortDate(dateIso)}"
        }
    }

    fun toggleAttendanceRecordStatus(record: AttendanceRecordEntity) {
        viewModelScope.launch {
            val next = if (AttendanceStatus.fromName(record.status) == AttendanceStatus.PRESENT) {
                AttendanceStatus.ABSENT
            } else {
                AttendanceStatus.PRESENT
            }
            repository.updateAttendanceRecord(record.copy(status = next.name))
            _snackbarMessage.value = "Updated to ${next.label}"
        }
    }

    fun deleteAttendanceRecord(record: AttendanceRecordEntity) {
        viewModelScope.launch {
            repository.deleteAttendanceRecord(record)
            _snackbarMessage.value = "Attendance record removed"
        }
    }

    // Routine actions
    fun selectRoutineDate(dateIso: String) {
        _selectedRoutineDate.value = dateIso
    }

    fun saveRoutineTask(task: RoutineTaskEntity) {
        viewModelScope.launch {
            if (task.id == 0L) {
                repository.addRoutineTask(task)
                _snackbarMessage.value = "Activity added to routine"
            } else {
                repository.updateRoutineTask(task)
                _snackbarMessage.value = "Activity updated"
            }
        }
    }

    fun deleteRoutineTask(task: RoutineTaskEntity) {
        viewModelScope.launch {
            repository.deleteRoutineTask(task)
            _snackbarMessage.value = "Activity removed"
        }
    }

    fun toggleRoutineCompletion(taskId: Long, dateIso: String, completed: Boolean) {
        viewModelScope.launch {
            repository.setRoutineTaskCompleted(taskId, dateIso, completed)
        }
    }

    fun loadDefaultRoutineTemplate() {
        viewModelScope.launch {
            repository.seedStarterRoutineIfEmpty()
            _snackbarMessage.value = "Starter routine loaded"
        }
    }

    // Study Planner actions
    fun saveStudyGoal(goal: StudyGoalEntity) {
        viewModelScope.launch {
            if (goal.id == 0L) {
                repository.addStudyGoal(goal)
                _snackbarMessage.value = "Study goal created"
            } else {
                repository.updateStudyGoal(goal)
                _snackbarMessage.value = "Study goal updated"
            }
        }
    }

    fun toggleStudyGoalCompleted(goal: StudyGoalEntity) {
        viewModelScope.launch {
            repository.updateStudyGoal(goal.copy(isCompleted = !goal.isCompleted))
        }
    }

    fun deleteStudyGoal(goal: StudyGoalEntity) {
        viewModelScope.launch {
            repository.deleteStudyGoal(goal)
            _snackbarMessage.value = "Study goal deleted"
        }
    }

    fun logStudySession(subjectName: String, durationMinutes: Int, dateIso: String, notes: String) {
        viewModelScope.launch {
            repository.addStudySession(
                StudySessionEntity(
                    subjectName = subjectName.trim(),
                    dateIso = dateIso,
                    durationMinutes = durationMinutes,
                    notes = notes.trim()
                )
            )
            _snackbarMessage.value = "Logged $durationMinutes min study session"
        }
    }

    fun deleteStudySession(session: StudySessionEntity) {
        viewModelScope.launch {
            repository.deleteStudySession(session)
            _snackbarMessage.value = "Study session removed"
        }
    }

    fun saveAssignment(assignment: AssignmentEntity) {
        viewModelScope.launch {
            if (assignment.id == 0L) {
                repository.addAssignment(assignment)
                _snackbarMessage.value = "Assignment added"
            } else {
                repository.updateAssignment(assignment)
                _snackbarMessage.value = "Assignment updated"
            }
        }
    }

    fun toggleAssignmentCompleted(assignment: AssignmentEntity) {
        viewModelScope.launch {
            repository.updateAssignment(assignment.copy(isCompleted = !assignment.isCompleted))
        }
    }

    fun deleteAssignment(assignment: AssignmentEntity) {
        viewModelScope.launch {
            repository.deleteAssignment(assignment)
            _snackbarMessage.value = "Assignment removed"
        }
    }

    fun saveExam(exam: ExamEntity) {
        viewModelScope.launch {
            if (exam.id == 0L) {
                repository.addExam(exam)
                _snackbarMessage.value = "Exam scheduled"
            } else {
                repository.updateExam(exam)
                _snackbarMessage.value = "Exam updated"
            }
        }
    }

    fun deleteExam(exam: ExamEntity) {
        viewModelScope.launch {
            repository.deleteExam(exam)
            _snackbarMessage.value = "Exam removed"
        }
    }

    // Backup / Restore / Export / Reset
    suspend fun generateBackupJson(): String = repository.exportFullBackupJson()

    fun restoreFromBackupJson(json: String) {
        viewModelScope.launch {
            val result = repository.importFullBackupJson(json)
            result.onSuccess { count ->
                _snackbarMessage.value = "Restored $count records from backup"
            }.onFailure { err ->
                _snackbarMessage.value = "Restore failed: ${err.localizedMessage ?: "Invalid file"}"
            }
        }
    }

    suspend fun generateExpensesCsv(): String = repository.exportExpensesCsv(uiState.value.currency)

    suspend fun generateAttendanceCsv(): String = repository.exportAttendanceCsv()

    fun resetAllData() {
        viewModelScope.launch {
            repository.resetAllData()
            _snackbarMessage.value = "All local data has been reset"
        }
    }

    private data class CoreDataBundle(
        val profile: StudentProfileEntity?,
        val prefs: AppPreferences,
        val expenses: List<ExpenseEntity>,
        val subjects: List<SubjectEntity>,
        val records: List<AttendanceRecordEntity>
    )

    private data class PlannerDataBundle(
        val tasks: List<RoutineTaskEntity>,
        val completions: List<RoutineCompletionEntity>,
        val goals: List<StudyGoalEntity>,
        val sessions: List<StudySessionEntity>,
        val assignments: List<AssignmentEntity>
    )

    class Factory(
        private val repository: SmartStudentRepository,
        private val preferencesRepository: UserPreferencesRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(SmartStudentViewModel::class.java)) {
                return SmartStudentViewModel(repository, preferencesRepository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
