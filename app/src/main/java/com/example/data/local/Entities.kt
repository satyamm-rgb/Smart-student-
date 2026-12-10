package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "student_profile")
data class StudentProfileEntity(
    @PrimaryKey val id: Int = 1,
    val name: String = "",
    val collegeName: String = "",
    val course: String = "",
    val semester: String = "",
    val monthlyBudget: Double = 0.0,
    val dailyStudyTargetHours: Double = 3.0,
    val onboardingCompleted: Boolean = false
)

@Entity(tableName = "expenses")
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val amount: Double,
    val category: String,
    val timestampMillis: Long,
    val paymentMethod: String,
    val notes: String = ""
)

@Entity(tableName = "subjects")
data class SubjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val code: String = "",
    val colorIndex: Int = 0,
    val initialAttended: Int = 0,
    val initialTotal: Int = 0,
    val targetStudyHours: Double = 20.0
)

@Entity(
    tableName = "attendance_records",
    foreignKeys = [
        ForeignKey(
            entity = SubjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["subjectId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("subjectId"), Index("dateIso")]
)
data class AttendanceRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subjectId: Long,
    val dateIso: String,
    val status: String,
    val note: String = "",
    val timestampMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "routine_tasks")
data class RoutineTaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String = "",
    val startMinute: Int,
    val endMinute: Int,
    val priority: String,
    val daysMask: Int = 127 // Bit 0 = Mon .. Bit 6 = Sun; 127 = all 7 days
)

@Entity(
    tableName = "routine_completions",
    primaryKeys = ["taskId", "dateIso"],
    foreignKeys = [
        ForeignKey(
            entity = RoutineTaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("dateIso")]
)
data class RoutineCompletionEntity(
    val taskId: Long,
    val dateIso: String,
    val completedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "study_goals")
data class StudyGoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subjectName: String,
    val title: String,
    val targetHours: Double,
    val completedHours: Double = 0.0,
    val isCompleted: Boolean = false,
    val dueDateIso: String = ""
)

@Entity(tableName = "study_sessions")
data class StudySessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subjectName: String,
    val dateIso: String,
    val durationMinutes: Int,
    val notes: String = "",
    val timestampMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "assignments")
data class AssignmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subjectName: String,
    val title: String,
    val description: String = "",
    val dueDateIso: String,
    val priority: String = "MEDIUM",
    val isCompleted: Boolean = false
)

@Entity(tableName = "exams")
data class ExamEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subjectName: String,
    val title: String,
    val examDateIso: String,
    val syllabusNotes: String = "",
    val preparationProgress: Int = 0
)
