package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.AssignmentEntity
import com.example.data.local.AttendanceRecordEntity
import com.example.data.local.ExamEntity
import com.example.data.local.ExpenseEntity
import com.example.data.local.RoutineCompletionEntity
import com.example.data.local.RoutineTaskEntity
import com.example.data.local.SmartStudentDatabase
import com.example.data.local.StudentProfileEntity
import com.example.data.local.StudyGoalEntity
import com.example.data.local.StudySessionEntity
import com.example.data.local.SubjectEntity
import com.example.data.model.AttendanceStatus
import com.example.data.model.CurrencyOption
import com.example.data.model.ExpenseCategory
import com.example.data.model.PaymentMethod
import com.example.data.model.TaskPriority
import com.example.domain.AttendanceCalculator
import com.example.domain.DateTimeUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

class SmartStudentRepository(private val db: SmartStudentDatabase) {
    private val profileDao = db.profileDao()
    private val expenseDao = db.expenseDao()
    private val attendanceDao = db.attendanceDao()
    private val routineDao = db.routineDao()
    private val studyDao = db.studyDao()

    val profileFlow: Flow<StudentProfileEntity?> = profileDao.observeProfile()
    val expensesFlow: Flow<List<ExpenseEntity>> = expenseDao.observeAllExpenses()
    val subjectsFlow: Flow<List<SubjectEntity>> = attendanceDao.observeSubjects()
    val attendanceRecordsFlow: Flow<List<AttendanceRecordEntity>> = attendanceDao.observeAllRecords()
    val routineTasksFlow: Flow<List<RoutineTaskEntity>> = routineDao.observeAllTasks()
    val routineCompletionsFlow: Flow<List<RoutineCompletionEntity>> = routineDao.observeAllCompletions()
    val studyGoalsFlow: Flow<List<StudyGoalEntity>> = studyDao.observeGoals()
    val studySessionsFlow: Flow<List<StudySessionEntity>> = studyDao.observeSessions()
    val assignmentsFlow: Flow<List<AssignmentEntity>> = studyDao.observeAssignments()
    val examsFlow: Flow<List<ExamEntity>> = studyDao.observeExams()

    suspend fun saveProfile(profile: StudentProfileEntity) {
        profileDao.upsertProfile(profile.copy(id = 1))
    }

    suspend fun completeOnboarding(
        profile: StudentProfileEntity,
        seedDefaultRoutine: Boolean
    ) {
        db.withTransaction {
            profileDao.upsertProfile(profile.copy(id = 1, onboardingCompleted = true))
            if (seedDefaultRoutine && routineDao.getAllTasksOnce().isEmpty()) {
                routineDao.insertTasks(defaultStarterRoutineTasks())
            }
        }
    }

    suspend fun seedStarterRoutineIfEmpty() {
        if (routineDao.getAllTasksOnce().isEmpty()) {
            routineDao.insertTasks(defaultStarterRoutineTasks())
        }
    }

    // Expenses
    suspend fun addExpense(expense: ExpenseEntity): Long = expenseDao.insertExpense(expense)
    suspend fun updateExpense(expense: ExpenseEntity) = expenseDao.updateExpense(expense)
    suspend fun deleteExpense(expense: ExpenseEntity) = expenseDao.deleteExpense(expense)

    // Attendance
    suspend fun addSubject(subject: SubjectEntity): Long = attendanceDao.insertSubject(subject)
    suspend fun updateSubject(subject: SubjectEntity) = attendanceDao.updateSubject(subject)
    suspend fun deleteSubject(subject: SubjectEntity) = attendanceDao.deleteSubject(subject)
    suspend fun markAttendance(
        subjectId: Long,
        dateIso: String,
        status: AttendanceStatus,
        note: String = ""
    ): Long = attendanceDao.insertRecord(
        AttendanceRecordEntity(
            subjectId = subjectId,
            dateIso = dateIso,
            status = status.name,
            note = note
        )
    )

    suspend fun updateAttendanceRecord(record: AttendanceRecordEntity) =
        attendanceDao.updateRecord(record)

    suspend fun deleteAttendanceRecord(record: AttendanceRecordEntity) =
        attendanceDao.deleteRecord(record)

    // Routine
    suspend fun addRoutineTask(task: RoutineTaskEntity): Long = routineDao.insertTask(task)
    suspend fun updateRoutineTask(task: RoutineTaskEntity) = routineDao.updateTask(task)
    suspend fun deleteRoutineTask(task: RoutineTaskEntity) = routineDao.deleteTask(task)

    suspend fun setRoutineTaskCompleted(taskId: Long, dateIso: String, completed: Boolean) {
        if (completed) {
            routineDao.markCompleted(RoutineCompletionEntity(taskId = taskId, dateIso = dateIso))
        } else {
            routineDao.unmarkCompleted(taskId = taskId, dateIso = dateIso)
        }
    }

    // Study Planner
    suspend fun addStudyGoal(goal: StudyGoalEntity): Long = studyDao.insertGoal(goal)
    suspend fun updateStudyGoal(goal: StudyGoalEntity) = studyDao.updateGoal(goal)
    suspend fun deleteStudyGoal(goal: StudyGoalEntity) = studyDao.deleteGoal(goal)

    suspend fun addStudySession(session: StudySessionEntity): Long = studyDao.insertSession(session)
    suspend fun deleteStudySession(session: StudySessionEntity) = studyDao.deleteSession(session)

    suspend fun addAssignment(assignment: AssignmentEntity): Long = studyDao.insertAssignment(assignment)
    suspend fun updateAssignment(assignment: AssignmentEntity) = studyDao.updateAssignment(assignment)
    suspend fun deleteAssignment(assignment: AssignmentEntity) = studyDao.deleteAssignment(assignment)

    suspend fun addExam(exam: ExamEntity): Long = studyDao.insertExam(exam)
    suspend fun updateExam(exam: ExamEntity) = studyDao.updateExam(exam)
    suspend fun deleteExam(exam: ExamEntity) = studyDao.deleteExam(exam)

    suspend fun resetAllData() {
        db.withTransaction {
            routineDao.clearCompletions()
            routineDao.clearTasks()
            attendanceDao.clearRecords()
            attendanceDao.clearSubjects()
            expenseDao.clear()
            studyDao.clearGoals()
            studyDao.clearSessions()
            studyDao.clearAssignments()
            studyDao.clearExams()
            profileDao.clear()
        }
    }

    suspend fun exportFullBackupJson(): String = withContext(Dispatchers.IO) {
        val root = JSONObject()
        root.put("version", 1)
        root.put("exportedAtMillis", System.currentTimeMillis())

        profileDao.getProfileOnce()?.let { p ->
            root.put("profile", JSONObject().apply {
                put("name", p.name)
                put("collegeName", p.collegeName)
                put("course", p.course)
                put("semester", p.semester)
                put("monthlyBudget", p.monthlyBudget)
                put("dailyStudyTargetHours", p.dailyStudyTargetHours)
                put("onboardingCompleted", p.onboardingCompleted)
            })
        }

        root.put("expenses", JSONArray().apply {
            expenseDao.getAllExpensesOnce().forEach { e ->
                put(JSONObject().apply {
                    put("id", e.id)
                    put("title", e.title)
                    put("amount", e.amount)
                    put("category", e.category)
                    put("timestampMillis", e.timestampMillis)
                    put("paymentMethod", e.paymentMethod)
                    put("notes", e.notes)
                })
            }
        })

        root.put("subjects", JSONArray().apply {
            attendanceDao.getAllSubjectsOnce().forEach { s ->
                put(JSONObject().apply {
                    put("id", s.id)
                    put("name", s.name)
                    put("code", s.code)
                    put("colorIndex", s.colorIndex)
                    put("initialAttended", s.initialAttended)
                    put("initialTotal", s.initialTotal)
                    put("targetStudyHours", s.targetStudyHours)
                })
            }
        })

        root.put("attendanceRecords", JSONArray().apply {
            attendanceDao.getAllRecordsOnce().forEach { r ->
                put(JSONObject().apply {
                    put("id", r.id)
                    put("subjectId", r.subjectId)
                    put("dateIso", r.dateIso)
                    put("status", r.status)
                    put("note", r.note)
                    put("timestampMillis", r.timestampMillis)
                })
            }
        })

        root.put("routineTasks", JSONArray().apply {
            routineDao.getAllTasksOnce().forEach { t ->
                put(JSONObject().apply {
                    put("id", t.id)
                    put("title", t.title)
                    put("description", t.description)
                    put("startMinute", t.startMinute)
                    put("endMinute", t.endMinute)
                    put("priority", t.priority)
                    put("daysMask", t.daysMask)
                })
            }
        })

        root.put("routineCompletions", JSONArray().apply {
            routineDao.getAllCompletionsOnce().forEach { c ->
                put(JSONObject().apply {
                    put("taskId", c.taskId)
                    put("dateIso", c.dateIso)
                    put("completedAtMillis", c.completedAtMillis)
                })
            }
        })

        root.put("studyGoals", JSONArray().apply {
            studyDao.getAllGoalsOnce().forEach { g ->
                put(JSONObject().apply {
                    put("id", g.id)
                    put("subjectName", g.subjectName)
                    put("title", g.title)
                    put("targetHours", g.targetHours)
                    put("completedHours", g.completedHours)
                    put("isCompleted", g.isCompleted)
                    put("dueDateIso", g.dueDateIso)
                })
            }
        })

        root.put("studySessions", JSONArray().apply {
            studyDao.getAllSessionsOnce().forEach { s ->
                put(JSONObject().apply {
                    put("id", s.id)
                    put("subjectName", s.subjectName)
                    put("dateIso", s.dateIso)
                    put("durationMinutes", s.durationMinutes)
                    put("notes", s.notes)
                    put("timestampMillis", s.timestampMillis)
                })
            }
        })

        root.put("assignments", JSONArray().apply {
            studyDao.getAllAssignmentsOnce().forEach { a ->
                put(JSONObject().apply {
                    put("id", a.id)
                    put("subjectName", a.subjectName)
                    put("title", a.title)
                    put("description", a.description)
                    put("dueDateIso", a.dueDateIso)
                    put("priority", a.priority)
                    put("isCompleted", a.isCompleted)
                })
            }
        })

        root.put("exams", JSONArray().apply {
            studyDao.getAllExamsOnce().forEach { ex ->
                put(JSONObject().apply {
                    put("id", ex.id)
                    put("subjectName", ex.subjectName)
                    put("title", ex.title)
                    put("examDateIso", ex.examDateIso)
                    put("syllabusNotes", ex.syllabusNotes)
                    put("preparationProgress", ex.preparationProgress)
                })
            }
        })

        root.toString(2)
    }

    suspend fun importFullBackupJson(jsonString: String): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val root = JSONObject(jsonString)
            if (!root.has("version")) {
                error("Invalid Smart Student backup file.")
            }
            var restoredCount = 0
            db.withTransaction {
                routineDao.clearCompletions()
                routineDao.clearTasks()
                attendanceDao.clearRecords()
                attendanceDao.clearSubjects()
                expenseDao.clear()
                studyDao.clearGoals()
                studyDao.clearSessions()
                studyDao.clearAssignments()
                studyDao.clearExams()

                root.optJSONObject("profile")?.let { p ->
                    profileDao.upsertProfile(
                        StudentProfileEntity(
                            id = 1,
                            name = p.optString("name", ""),
                            collegeName = p.optString("collegeName", ""),
                            course = p.optString("course", ""),
                            semester = p.optString("semester", ""),
                            monthlyBudget = p.optDouble("monthlyBudget", 0.0),
                            dailyStudyTargetHours = p.optDouble("dailyStudyTargetHours", 3.0),
                            onboardingCompleted = p.optBoolean("onboardingCompleted", true)
                        )
                    )
                    restoredCount++
                }

                root.optJSONArray("expenses")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        expenseDao.insertExpense(
                            ExpenseEntity(
                                id = o.optLong("id", 0),
                                title = o.optString("title", "Expense"),
                                amount = o.optDouble("amount", 0.0),
                                category = ExpenseCategory.fromName(o.optString("category")).name,
                                timestampMillis = o.optLong("timestampMillis", System.currentTimeMillis()),
                                paymentMethod = PaymentMethod.fromName(o.optString("paymentMethod")).name,
                                notes = o.optString("notes", "")
                            )
                        )
                        restoredCount++
                    }
                }

                val subjectIdMap = mutableMapOf<Long, Long>()
                root.optJSONArray("subjects")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        val oldId = o.optLong("id", 0)
                        val newId = attendanceDao.insertSubject(
                            SubjectEntity(
                                id = if (oldId > 0) oldId else 0,
                                name = o.optString("name", "Subject"),
                                code = o.optString("code", ""),
                                colorIndex = o.optInt("colorIndex", 0),
                                initialAttended = o.optInt("initialAttended", 0),
                                initialTotal = o.optInt("initialTotal", 0),
                                targetStudyHours = o.optDouble("targetStudyHours", 20.0)
                            )
                        )
                        if (oldId > 0) subjectIdMap[oldId] = newId
                        restoredCount++
                    }
                }

                root.optJSONArray("attendanceRecords")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        val oldSubjectId = o.optLong("subjectId", 0)
                        val mappedSubjectId = subjectIdMap[oldSubjectId] ?: continue
                        attendanceDao.insertRecord(
                            AttendanceRecordEntity(
                                subjectId = mappedSubjectId,
                                dateIso = o.optString("dateIso", DateTimeUtils.todayIso()),
                                status = AttendanceStatus.fromName(o.optString("status")).name,
                                note = o.optString("note", ""),
                                timestampMillis = o.optLong("timestampMillis", System.currentTimeMillis())
                            )
                        )
                        restoredCount++
                    }
                }

                val taskIdMap = mutableMapOf<Long, Long>()
                root.optJSONArray("routineTasks")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        val oldId = o.optLong("id", 0)
                        val newId = routineDao.insertTask(
                            RoutineTaskEntity(
                                id = if (oldId > 0) oldId else 0,
                                title = o.optString("title", "Activity"),
                                description = o.optString("description", ""),
                                startMinute = o.optInt("startMinute", 480),
                                endMinute = o.optInt("endMinute", 540),
                                priority = TaskPriority.fromName(o.optString("priority")).name,
                                daysMask = o.optInt("daysMask", 127)
                            )
                        )
                        if (oldId > 0) taskIdMap[oldId] = newId
                        restoredCount++
                    }
                }

                root.optJSONArray("routineCompletions")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        val mappedTaskId = taskIdMap[o.optLong("taskId", 0)] ?: continue
                        routineDao.markCompleted(
                            RoutineCompletionEntity(
                                taskId = mappedTaskId,
                                dateIso = o.optString("dateIso", DateTimeUtils.todayIso()),
                                completedAtMillis = o.optLong("completedAtMillis", System.currentTimeMillis())
                            )
                        )
                    }
                }

                root.optJSONArray("studyGoals")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        studyDao.insertGoal(
                            StudyGoalEntity(
                                subjectName = o.optString("subjectName", ""),
                                title = o.optString("title", "Goal"),
                                targetHours = o.optDouble("targetHours", 5.0),
                                completedHours = o.optDouble("completedHours", 0.0),
                                isCompleted = o.optBoolean("isCompleted", false),
                                dueDateIso = o.optString("dueDateIso", "")
                            )
                        )
                        restoredCount++
                    }
                }

                root.optJSONArray("studySessions")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        studyDao.insertSession(
                            StudySessionEntity(
                                subjectName = o.optString("subjectName", "General"),
                                dateIso = o.optString("dateIso", DateTimeUtils.todayIso()),
                                durationMinutes = o.optInt("durationMinutes", 30),
                                notes = o.optString("notes", ""),
                                timestampMillis = o.optLong("timestampMillis", System.currentTimeMillis())
                            )
                        )
                        restoredCount++
                    }
                }

                root.optJSONArray("assignments")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        studyDao.insertAssignment(
                            AssignmentEntity(
                                subjectName = o.optString("subjectName", ""),
                                title = o.optString("title", "Assignment"),
                                description = o.optString("description", ""),
                                dueDateIso = o.optString("dueDateIso", DateTimeUtils.todayIso()),
                                priority = TaskPriority.fromName(o.optString("priority")).name,
                                isCompleted = o.optBoolean("isCompleted", false)
                            )
                        )
                        restoredCount++
                    }
                }

                root.optJSONArray("exams")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        studyDao.insertExam(
                            ExamEntity(
                                subjectName = o.optString("subjectName", ""),
                                title = o.optString("title", "Exam"),
                                examDateIso = o.optString("examDateIso", DateTimeUtils.todayIso()),
                                syllabusNotes = o.optString("syllabusNotes", ""),
                                preparationProgress = o.optInt("preparationProgress", 0)
                            )
                        )
                        restoredCount++
                    }
                }
            }
            restoredCount
        }
    }

    suspend fun exportExpensesCsv(currency: CurrencyOption): String = withContext(Dispatchers.IO) {
        val sb = StringBuilder()
        sb.appendLine("Date,Title,Category,Amount (${currency.code}),Payment Method,Notes")
        expenseDao.getAllExpensesOnce().forEach { e ->
            val date = DateTimeUtils.formatDateTime(e.timestampMillis)
            val category = ExpenseCategory.fromName(e.category).label
            val payment = PaymentMethod.fromName(e.paymentMethod).label
            sb.appendLine(
                listOf(
                    csvEscape(date),
                    csvEscape(e.title),
                    csvEscape(category),
                    String.format(Locale.US, "%.2f", e.amount),
                    csvEscape(payment),
                    csvEscape(e.notes)
                ).joinToString(",")
            )
        }
        sb.toString()
    }

    suspend fun exportAttendanceCsv(): String = withContext(Dispatchers.IO) {
        val subjects = attendanceDao.getAllSubjectsOnce()
        val records = attendanceDao.getAllRecordsOnce()
        val sb = StringBuilder()
        sb.appendLine("Subject,Code,Attended,Missed,Total Classes,Attendance %,Classes Needed For 75%")
        subjects.forEach { subject ->
            val summary = AttendanceCalculator.calculateForSubject(subject, records)
            sb.appendLine(
                listOf(
                    csvEscape(subject.name),
                    csvEscape(subject.code),
                    summary.attended.toString(),
                    summary.missed.toString(),
                    summary.total.toString(),
                    String.format(Locale.US, "%.1f", summary.percentage),
                    summary.classesNeededFor75.toString()
                ).joinToString(",")
            )
        }
        sb.toString()
    }

    private fun csvEscape(value: String): String {
        val cleaned = value.replace("\"", "\"\"")
        return "\"$cleaned\""
    }

    companion object {
        fun defaultStarterRoutineTasks(): List<RoutineTaskEntity> = listOf(
            RoutineTaskEntity(
                title = "Wake Up",
                description = "Hydrate, freshen up, and review today's goals",
                startMinute = 6 * 60 + 30,
                endMinute = 7 * 60,
                priority = TaskPriority.HIGH.name,
                daysMask = 127
            ),
            RoutineTaskEntity(
                title = "Morning Exercise",
                description = "Stretching, walk, or workout to boost focus",
                startMinute = 7 * 60,
                endMinute = 7 * 60 + 45,
                priority = TaskPriority.MEDIUM.name,
                daysMask = 127
            ),
            RoutineTaskEntity(
                title = "College",
                description = "Attend scheduled lectures, labs, and tutorials",
                startMinute = 9 * 60,
                endMinute = 15 * 60 + 30,
                priority = TaskPriority.HIGH.name,
                daysMask = 63 // Mon-Sat
            ),
            RoutineTaskEntity(
                title = "Self Study",
                description = "Deep-focus study block on core subjects",
                startMinute = 16 * 60 + 30,
                endMinute = 18 * 60,
                priority = TaskPriority.HIGH.name,
                daysMask = 127
            ),
            RoutineTaskEntity(
                title = "Assignment Work",
                description = "Complete lab records, problem sets, and projects",
                startMinute = 18 * 60 + 15,
                endMinute = 19 * 60 + 30,
                priority = TaskPriority.MEDIUM.name,
                daysMask = 127
            ),
            RoutineTaskEntity(
                title = "Revision",
                description = "Recap today's lecture notes and key formulas",
                startMinute = 20 * 60 + 30,
                endMinute = 21 * 60 + 30,
                priority = TaskPriority.HIGH.name,
                daysMask = 127
            ),
            RoutineTaskEntity(
                title = "Personal Time",
                description = "Unwind, hobbies, family call, or reading",
                startMinute = 21 * 60 + 30,
                endMinute = 22 * 60 + 30,
                priority = TaskPriority.LOW.name,
                daysMask = 127
            ),
            RoutineTaskEntity(
                title = "Sleep",
                description = "Screen-free wind down and restful sleep",
                startMinute = 23 * 60,
                endMinute = 23 * 60 + 59,
                priority = TaskPriority.HIGH.name,
                daysMask = 127
            )
        )
    }
}
