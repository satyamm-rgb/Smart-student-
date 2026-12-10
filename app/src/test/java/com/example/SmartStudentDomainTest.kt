package com.example

import com.example.data.local.AttendanceRecordEntity
import com.example.data.local.ExpenseEntity
import com.example.data.local.StudentProfileEntity
import com.example.data.local.SubjectEntity
import com.example.data.model.AttendanceStatus
import com.example.data.model.AttendanceTier
import com.example.data.model.CurrencyOption
import com.example.data.model.ExpenseCategory
import com.example.data.model.PaymentMethod
import com.example.domain.AttendanceCalculator
import com.example.domain.CurrencyFormatter
import com.example.domain.DateTimeUtils
import com.example.domain.SmartInsightsEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SmartStudentDomainTest {

    @Test
    fun `attendance calculator computes formula tiers and 75 percent recovery accurately`() {
        // 15 / 20 = 75% -> SAFE (Green)
        val safe = AttendanceCalculator.calculate(attended = 15, total = 20)
        assertEquals(75.0, safe.percentage, 0.01)
        assertEquals(AttendanceTier.SAFE, safe.tier)
        assertEquals(0, safe.classesNeededFor75)
        assertEquals(0, safe.safeToMissFor75)

        // 14 / 20 = 70% -> WARNING (Orange), needs 4 consecutive classes: (14+4)/(20+4) = 18/24 = 75%
        val warning = AttendanceCalculator.calculate(attended = 14, total = 20)
        assertEquals(70.0, warning.percentage, 0.01)
        assertEquals(AttendanceTier.WARNING, warning.tier)
        assertEquals(4, warning.classesNeededFor75)

        // 6 / 10 = 60% -> DANGER (Red), needs 6 classes: (6+6)/(10+6) = 12/16 = 75%
        val danger = AttendanceCalculator.calculate(attended = 6, total = 10)
        assertEquals(60.0, danger.percentage, 0.01)
        assertEquals(AttendanceTier.DANGER, danger.tier)
        assertEquals(6, danger.classesNeededFor75)

        // 18 / 20 = 90% -> SAFE, safe to miss 4 classes: 18 / 24 = 75%
        val high = AttendanceCalculator.calculate(attended = 18, total = 20)
        assertEquals(AttendanceTier.SAFE, high.tier)
        assertEquals(4, high.safeToMissFor75)
    }

    @Test
    fun `smart insights never fabricates statistics when storage is empty`() {
        val report = SmartInsightsEngine.buildReport(
            profile = StudentProfileEntity(name = "Aarav", monthlyBudget = 5000.0),
            expenses = emptyList(),
            subjects = emptyList(),
            attendanceRecords = emptyList(),
            routineTasks = emptyList(),
            routineCompletions = emptyList(),
            studySessions = emptyList(),
            currency = CurrencyOption.INR
        )
        assertFalse(report.hasAnyData)
        assertEquals(0.0, report.monthlySpent, 0.001)
        assertTrue(report.suggestions.isEmpty())
    }

    @Test
    fun `smart insights computes real budget warning and at risk attendance`() {
        val now = System.currentTimeMillis()
        val subject = SubjectEntity(id = 1, name = "Algorithms", initialAttended = 6, initialTotal = 10)
        val report = SmartInsightsEngine.buildReport(
            profile = StudentProfileEntity(name = "Aarav", monthlyBudget = 1000.0),
            expenses = listOf(
                ExpenseEntity(
                    id = 1,
                    title = "Hostel Mess",
                    amount = 850.0,
                    category = ExpenseCategory.FOOD.name,
                    timestampMillis = now,
                    paymentMethod = PaymentMethod.UPI.name
                )
            ),
            subjects = listOf(subject),
            attendanceRecords = listOf(
                AttendanceRecordEntity(id = 1, subjectId = 1, dateIso = DateTimeUtils.todayIso(), status = AttendanceStatus.ABSENT.name)
            ),
            routineTasks = emptyList(),
            routineCompletions = emptyList(),
            studySessions = emptyList(),
            currency = CurrencyOption.INR
        )
        assertTrue(report.hasAnyData)
        assertEquals(850.0, report.monthlySpent, 0.01)
        assertEquals(85.0, report.budgetUsagePercent!!, 0.01)
        assertEquals(ExpenseCategory.FOOD, report.topExpenseCategory)
        assertEquals(1, report.atRiskSubjects.size)
        assertTrue(report.suggestions.any { it.category == "Budget" && it.isWarning })
        assertTrue(report.suggestions.any { it.category == "Attendance" && it.isWarning })
    }

    @Test
    fun `currency formatter formats INR and USD cleanly`() {
        val inr = CurrencyFormatter.format(8500.0, CurrencyOption.INR)
        assertTrue(inr.startsWith("₹"))
        assertTrue(inr.contains("8,500"))
        val usd = CurrencyFormatter.format(125.5, CurrencyOption.USD)
        assertEquals("$125.50", usd)
    }
}
