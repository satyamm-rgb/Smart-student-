package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.ExpenseEntity
import com.example.data.local.SmartStudentDatabase
import com.example.data.local.StudentProfileEntity
import com.example.data.local.SubjectEntity
import com.example.data.model.AttendanceStatus
import com.example.data.model.CurrencyOption
import com.example.data.model.ExpenseCategory
import com.example.data.model.PaymentMethod
import com.example.data.repository.SmartStudentRepository
import com.example.domain.DateTimeUtils
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    private lateinit var db: SmartStudentDatabase
    private lateinit var repo: SmartStudentRepository

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, SmartStudentDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = SmartStudentRepository(db)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `app name matches Smart Student`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Smart Student", context.getString(R.string.app_name))
    }

    @Test
    fun `onboarding seeds starter routine and json backup restores all tables`() = runBlocking {
        repo.completeOnboarding(
            profile = StudentProfileEntity(
                name = "Riya Patel",
                collegeName = "IIT Delhi",
                course = "B.Tech CSE",
                semester = "Sem 5",
                monthlyBudget = 12000.0
            ),
            seedDefaultRoutine = true
        )

        val tasks = repo.routineTasksFlow.first()
        assertEquals(8, tasks.size)

        repo.addExpense(
            ExpenseEntity(
                title = "Mess Bill",
                amount = 3200.0,
                category = ExpenseCategory.FOOD.name,
                timestampMillis = System.currentTimeMillis(),
                paymentMethod = PaymentMethod.UPI.name
            )
        )
        val subId = repo.addSubject(SubjectEntity(name = "DBMS", code = "CS301", initialAttended = 8, initialTotal = 10))
        repo.markAttendance(subId, DateTimeUtils.todayIso(), AttendanceStatus.PRESENT)

        val backupJson = repo.exportFullBackupJson()
        val expensesCsv = repo.exportExpensesCsv(CurrencyOption.INR)
        assertTrue(expensesCsv.contains("Mess Bill"))

        repo.resetAllData()
        assertEquals(0, repo.expensesFlow.first().size)
        assertEquals(0, repo.routineTasksFlow.first().size)

        val restoreResult = repo.importFullBackupJson(backupJson)
        assertTrue(restoreResult.isSuccess)
        assertEquals("Riya Patel", repo.profileFlow.first()?.name)
        assertEquals(1, repo.expensesFlow.first().size)
        assertEquals(8, repo.routineTasksFlow.first().size)
        assertEquals(1, repo.attendanceRecordsFlow.first().size)
    }
}
