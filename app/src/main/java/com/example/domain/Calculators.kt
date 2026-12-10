package com.example.domain

import com.example.data.local.AttendanceRecordEntity
import com.example.data.local.ExpenseEntity
import com.example.data.local.RoutineCompletionEntity
import com.example.data.local.RoutineTaskEntity
import com.example.data.local.StudentProfileEntity
import com.example.data.local.StudySessionEntity
import com.example.data.local.SubjectEntity
import com.example.data.model.AttendanceStatus
import com.example.data.model.AttendanceTier
import com.example.data.model.CurrencyOption
import com.example.data.model.ExpenseCategory
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max

object DateTimeUtils {
    private val isoFormat get() = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val displayDateFormat get() = SimpleDateFormat("EEE, d MMM yyyy", Locale.US)
    private val shortDateFormat get() = SimpleDateFormat("d MMM", Locale.US)
    private val monthYearFormat get() = SimpleDateFormat("MMMM yyyy", Locale.US)
    private val timeFormat get() = SimpleDateFormat("h:mm a", Locale.US)
    private val dateTimeFormat get() = SimpleDateFormat("d MMM, h:mm a", Locale.US)

    fun todayIso(): String = isoFormat.format(Date())

    fun millisToIso(millis: Long): String = isoFormat.format(Date(millis))

    fun formatDisplayDate(millis: Long = System.currentTimeMillis()): String =
        displayDateFormat.format(Date(millis))

    fun formatShortDate(iso: String): String {
        val date = parseIsoDate(iso) ?: return iso
        return shortDateFormat.format(date)
    }

    fun formatMonthYear(year: Int, monthZeroBased: Int): String {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        return monthYearFormat.format(cal.time)
    }

    fun formatDateTime(millis: Long): String = dateTimeFormat.format(Date(millis))

    fun formatTime(millis: Long): String = timeFormat.format(Date(millis))

    fun parseIsoDate(iso: String): Date? = runCatching { isoFormat.parse(iso) }.getOrNull()

    fun currentYearMonth(): Pair<Int, Int> {
        val cal = Calendar.getInstance()
        return cal.get(Calendar.YEAR) to cal.get(Calendar.MONTH)
    }

    fun shiftYearMonth(year: Int, monthZeroBased: Int, deltaMonths: Int): Pair<Int, Int> {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, deltaMonths)
        }
        return cal.get(Calendar.YEAR) to cal.get(Calendar.MONTH)
    }

    fun monthBoundsMillis(year: Int, monthZeroBased: Int): Pair<Long, Long> {
        val start = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val end = (start.clone() as Calendar).apply {
            add(Calendar.MONTH, 1)
        }
        return start.timeInMillis to end.timeInMillis
    }

    fun daysInMonth(year: Int, monthZeroBased: Int): Int {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    /** Returns 0 for Monday .. 6 for Sunday for the first day of the month */
    fun firstDayOfWeekOffset(year: Int, monthZeroBased: Int): Int {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        return calendarDayToMondayIndex(cal.get(Calendar.DAY_OF_WEEK))
    }

    fun isoForDate(year: Int, monthZeroBased: Int, dayOfMonth: Int): String {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, dayOfMonth)
        }
        return isoFormat.format(cal.time)
    }

    fun lastNDaysIso(count: Int): List<String> {
        val cal = Calendar.getInstance()
        val result = mutableListOf<String>()
        cal.add(Calendar.DAY_OF_YEAR, -(count - 1))
        repeat(count) {
            result.add(isoFormat.format(cal.time))
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return result
    }

    fun dayOfWeekShortLabel(iso: String): String {
        val date = parseIsoDate(iso) ?: return ""
        return SimpleDateFormat("EEE", Locale.US).format(date)
    }

    /** Mon=0 .. Sun=6 */
    fun mondayBasedDayIndex(iso: String): Int {
        val date = parseIsoDate(iso) ?: Date()
        val cal = Calendar.getInstance().apply { time = date }
        return calendarDayToMondayIndex(cal.get(Calendar.DAY_OF_WEEK))
    }

    fun isTaskScheduledForDay(daysMask: Int, mondayBasedIndex: Int): Boolean {
        val bit = 1 shl mondayBasedIndex
        return (daysMask and bit) != 0
    }

    fun daysUntil(iso: String): Int? {
        val target = parseIsoDate(iso) ?: return null
        val today = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val targetCal = Calendar.getInstance().apply {
            time = target
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        return ((targetCal - today) / (24L * 60L * 60L * 1000L)).toInt()
    }

    fun formatMinuteOfDay(minute: Int): String {
        val clamped = minute.coerceIn(0, 1439)
        val hour24 = clamped / 60
        val min = clamped % 60
        val suffix = if (hour24 < 12) "AM" else "PM"
        val hour12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        return String.format(Locale.US, "%d:%02d %s", hour12, min, suffix)
    }

    fun greetingForHour(hourOfDay: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)): String =
        when (hourOfDay) {
            in 5..11 -> "Good Morning"
            in 12..16 -> "Good Afternoon"
            else -> "Good Evening"
        }

    fun currentWeekStartMillis(): Long {
        val cal = Calendar.getInstance().apply {
            firstDayOfWeek = Calendar.MONDAY
            set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun todayStartMillis(): Long {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    private fun calendarDayToMondayIndex(calendarDayOfWeek: Int): Int = when (calendarDayOfWeek) {
        Calendar.MONDAY -> 0
        Calendar.TUESDAY -> 1
        Calendar.WEDNESDAY -> 2
        Calendar.THURSDAY -> 3
        Calendar.FRIDAY -> 4
        Calendar.SATURDAY -> 5
        Calendar.SUNDAY -> 6
        else -> 0
    }
}

object CurrencyFormatter {
    fun format(amount: Double, currency: CurrencyOption): String {
        val locale = if (currency == CurrencyOption.INR) Locale("en", "IN") else Locale.US
        val nf = NumberFormat.getNumberInstance(locale).apply {
            minimumFractionDigits = if (amount % 1.0 == 0.0) 0 else 2
            maximumFractionDigits = 2
        }
        val sign = if (amount < 0) "-" else ""
        return "$sign${currency.symbol}${nf.format(kotlin.math.abs(amount))}"
    }
}

data class AttendanceSummary(
    val attended: Int,
    val missed: Int,
    val total: Int,
    val percentage: Double,
    val tier: AttendanceTier,
    val classesNeededFor75: Int,
    val safeToMissFor75: Int
)

object AttendanceCalculator {
    fun calculate(attended: Int, total: Int): AttendanceSummary {
        val safeTotal = max(0, total)
        val safeAttended = attended.coerceIn(0, safeTotal)
        val missed = safeTotal - safeAttended
        if (safeTotal == 0) {
            return AttendanceSummary(
                attended = 0,
                missed = 0,
                total = 0,
                percentage = 0.0,
                tier = AttendanceTier.NONE,
                classesNeededFor75 = 0,
                safeToMissFor75 = 0
            )
        }
        val pct = (safeAttended.toDouble() / safeTotal.toDouble()) * 100.0
        val tier = when {
            pct >= 75.0 -> AttendanceTier.SAFE
            pct >= 65.0 -> AttendanceTier.WARNING
            else -> AttendanceTier.DANGER
        }
        // Solve (attended + x) / (total + x) >= 0.75 => x >= 3 * total - 4 * attended
        val classesNeeded = if (pct < 75.0) {
            max(0, ceil((0.75 * safeTotal - safeAttended) / 0.25).toInt())
        } else 0
        // Solve attended / (total + y) >= 0.75 => y <= (attended / 0.75) - total
        val safeToMiss = if (pct >= 75.0) {
            max(0, floor((safeAttended / 0.75) - safeTotal).toInt())
        } else 0

        return AttendanceSummary(
            attended = safeAttended,
            missed = missed,
            total = safeTotal,
            percentage = pct,
            tier = tier,
            classesNeededFor75 = classesNeeded,
            safeToMissFor75 = safeToMiss
        )
    }

    fun calculateForSubject(
        subject: SubjectEntity,
        records: List<AttendanceRecordEntity>
    ): AttendanceSummary {
        val subjectRecords = records.filter { it.subjectId == subject.id }
        val loggedPresent = subjectRecords.count {
            AttendanceStatus.fromName(it.status) == AttendanceStatus.PRESENT
        }
        val total = subject.initialTotal + subjectRecords.size
        val attended = subject.initialAttended + loggedPresent
        return calculate(attended = attended, total = total)
    }

    fun calculateOverall(
        subjects: List<SubjectEntity>,
        records: List<AttendanceRecordEntity>
    ): AttendanceSummary {
        var totalAttended = 0
        var totalClasses = 0
        for (subject in subjects) {
            val s = calculateForSubject(subject, records)
            totalAttended += s.attended
            totalClasses += s.total
        }
        return calculate(attended = totalAttended, total = totalClasses)
    }
}

data class InsightSuggestion(
    val title: String,
    val detail: String,
    val category: String,
    val isWarning: Boolean
)

data class SmartInsightsReport(
    val hasAnyData: Boolean,
    val monthlySpent: Double,
    val monthlyBudget: Double,
    val budgetUsagePercent: Double?,
    val topExpenseCategory: ExpenseCategory?,
    val topExpenseCategoryAmount: Double,
    val attendanceSummary: AttendanceSummary,
    val atRiskSubjects: List<Pair<String, AttendanceSummary>>,
    val todayRoutinePercent: Double?,
    val weeklyRoutineAveragePercent: Double?,
    val weeklyStudyHours: Double,
    val studyDaysActiveLast7: Int,
    val dailyStudyTargetHours: Double,
    val suggestions: List<InsightSuggestion>
)

object SmartInsightsEngine {
    fun buildReport(
        profile: StudentProfileEntity?,
        expenses: List<ExpenseEntity>,
        subjects: List<SubjectEntity>,
        attendanceRecords: List<AttendanceRecordEntity>,
        routineTasks: List<RoutineTaskEntity>,
        routineCompletions: List<RoutineCompletionEntity>,
        studySessions: List<StudySessionEntity>,
        currency: CurrencyOption
    ): SmartInsightsReport {
        val (year, month) = DateTimeUtils.currentYearMonth()
        val (monthStart, monthEnd) = DateTimeUtils.monthBoundsMillis(year, month)
        val monthlyExpenses = expenses.filter { it.timestampMillis in monthStart until monthEnd }
        val monthlySpent = monthlyExpenses.sumOf { it.amount }
        val budget = profile?.monthlyBudget ?: 0.0
        val budgetPct = if (budget > 0.0) (monthlySpent / budget) * 100.0 else null

        val categoryTotals = monthlyExpenses
            .groupBy { ExpenseCategory.fromName(it.category) }
            .mapValues { (_, list) -> list.sumOf { it.amount } }
        val topCategoryEntry = categoryTotals.maxByOrNull { it.value }

        val overallAttendance = AttendanceCalculator.calculateOverall(subjects, attendanceRecords)
        val atRisk = subjects.map { subject ->
            subject.name to AttendanceCalculator.calculateForSubject(subject, attendanceRecords)
        }.filter { it.second.total > 0 && it.second.percentage < 75.0 }
            .sortedBy { it.second.percentage }

        val last7 = DateTimeUtils.lastNDaysIso(7)
        val todayIso = last7.last()
        val completionsByDate = routineCompletions.groupBy { it.dateIso }
            .mapValues { (_, list) -> list.map { it.taskId }.toSet() }

        val dailyRates = last7.mapNotNull { iso ->
            val dayIdx = DateTimeUtils.mondayBasedDayIndex(iso)
            val scheduled = routineTasks.filter { DateTimeUtils.isTaskScheduledForDay(it.daysMask, dayIdx) }
            if (scheduled.isEmpty()) null else {
                val done = completionsByDate[iso].orEmpty()
                val completedCount = scheduled.count { it.id in done }
                (completedCount.toDouble() / scheduled.size.toDouble()) * 100.0
            }
        }
        val todayScheduled = routineTasks.filter {
            DateTimeUtils.isTaskScheduledForDay(it.daysMask, DateTimeUtils.mondayBasedDayIndex(todayIso))
        }
        val todayRoutinePct = if (todayScheduled.isNotEmpty()) {
            val done = completionsByDate[todayIso].orEmpty()
            (todayScheduled.count { it.id in done }.toDouble() / todayScheduled.size.toDouble()) * 100.0
        } else null
        val weeklyRoutineAvg = if (dailyRates.isNotEmpty()) dailyRates.average() else null

        val last7Set = last7.toSet()
        val recentSessions = studySessions.filter { it.dateIso in last7Set }
        val weeklyStudyHours = recentSessions.sumOf { it.durationMinutes } / 60.0
        val studyDaysActive = recentSessions.map { it.dateIso }.distinct().size
        val dailyStudyTarget = profile?.dailyStudyTargetHours ?: 3.0

        val suggestions = mutableListOf<InsightSuggestion>()

        // Budget suggestions (strictly from real expenses & budget)
        if (budget > 0 && monthlySpent > 0) {
            val pct = budgetPct ?: 0.0
            if (pct >= 100.0) {
                suggestions += InsightSuggestion(
                    title = "Monthly budget exceeded",
                    detail = "You spent ${CurrencyFormatter.format(monthlySpent, currency)} against a ${CurrencyFormatter.format(budget, currency)} budget (${pct.toInt()}%). Review discretionary categories to rebalance.",
                    category = "Budget",
                    isWarning = true
                )
            } else if (pct >= 80.0) {
                val remaining = max(0.0, budget - monthlySpent)
                suggestions += InsightSuggestion(
                    title = "Approaching monthly budget limit",
                    detail = "You have used ${pct.toInt()}% of your monthly budget with ${CurrencyFormatter.format(remaining, currency)} remaining.",
                    category = "Budget",
                    isWarning = true
                )
            } else {
                suggestions += InsightSuggestion(
                    title = "Healthy budget pacing",
                    detail = "You are at ${pct.toInt()}% of your monthly budget with ${CurrencyFormatter.format(budget - monthlySpent, currency)} remaining.",
                    category = "Budget",
                    isWarning = false
                )
            }
        }

        if (topCategoryEntry != null && monthlySpent > 0) {
            val share = ((topCategoryEntry.value / monthlySpent) * 100.0).toInt()
            suggestions += InsightSuggestion(
                title = "Top spend: ${topCategoryEntry.key.label}",
                detail = "${topCategoryEntry.key.label} accounts for $share% (${CurrencyFormatter.format(topCategoryEntry.value, currency)}) of your spending this month.",
                category = "Expenses",
                isWarning = share >= 45
            )
        }

        // Attendance suggestions
        if (atRisk.isNotEmpty()) {
            val worst = atRisk.first()
            suggestions += InsightSuggestion(
                title = "${worst.first} is below 75%",
                detail = "Currently at ${String.format(Locale.US, "%.1f", worst.second.percentage)}%. Attend the next ${worst.second.classesNeededFor75} consecutive class${if (worst.second.classesNeededFor75 == 1) "" else "es"} to cross 75%.",
                category = "Attendance",
                isWarning = true
            )
        } else if (overallAttendance.total > 0) {
            suggestions += InsightSuggestion(
                title = "All subjects on track",
                detail = "Overall attendance is ${String.format(Locale.US, "%.1f", overallAttendance.percentage)}% across ${overallAttendance.total} conducted classes.",
                category = "Attendance",
                isWarning = false
            )
        }

        // Study consistency suggestions
        if (recentSessions.isNotEmpty()) {
            val avgPerDay = weeklyStudyHours / 7.0
            if (avgPerDay >= dailyStudyTarget) {
                suggestions += InsightSuggestion(
                    title = "Strong study consistency",
                    detail = "You logged ${String.format(Locale.US, "%.1f", weeklyStudyHours)} hrs across $studyDaysActive day(s) this week, meeting your ${String.format(Locale.US, "%.1f", dailyStudyTarget)} hr/day target.",
                    category = "Study",
                    isWarning = false
                )
            } else {
                val gap = max(0.0, dailyStudyTarget * 7.0 - weeklyStudyHours)
                suggestions += InsightSuggestion(
                    title = "Close your weekly study gap",
                    detail = "You logged ${String.format(Locale.US, "%.1f", weeklyStudyHours)} hrs over the last 7 days (${String.format(Locale.US, "%.1f", gap)} hrs below your weekly target).",
                    category = "Study",
                    isWarning = true
                )
            }
        }

        // Routine productivity suggestions
        if (todayRoutinePct != null) {
            suggestions += InsightSuggestion(
                title = if (todayRoutinePct >= 75.0) "Productive day in motion" else "Keep your daily routine moving",
                detail = "Today's routine completion is ${todayRoutinePct.toInt()}%${weeklyRoutineAvg?.let { " (7-day avg: ${it.toInt()}%)" } ?: ""}.",
                category = "Routine",
                isWarning = todayRoutinePct < 40.0
            )
        }

        val hasAnyData = monthlyExpenses.isNotEmpty() ||
            overallAttendance.total > 0 ||
            routineTasks.isNotEmpty() ||
            studySessions.isNotEmpty()

        return SmartInsightsReport(
            hasAnyData = hasAnyData,
            monthlySpent = monthlySpent,
            monthlyBudget = budget,
            budgetUsagePercent = budgetPct,
            topExpenseCategory = topCategoryEntry?.key,
            topExpenseCategoryAmount = topCategoryEntry?.value ?: 0.0,
            attendanceSummary = overallAttendance,
            atRiskSubjects = atRisk,
            todayRoutinePercent = todayRoutinePct,
            weeklyRoutineAveragePercent = weeklyRoutineAvg,
            weeklyStudyHours = weeklyStudyHours,
            studyDaysActiveLast7 = studyDaysActive,
            dailyStudyTargetHours = dailyStudyTarget,
            suggestions = suggestions
        )
    }
}
