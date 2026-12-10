package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        StudentProfileEntity::class,
        ExpenseEntity::class,
        SubjectEntity::class,
        AttendanceRecordEntity::class,
        RoutineTaskEntity::class,
        RoutineCompletionEntity::class,
        StudyGoalEntity::class,
        StudySessionEntity::class,
        AssignmentEntity::class,
        ExamEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class SmartStudentDatabase : RoomDatabase() {
    abstract fun profileDao(): ProfileDao
    abstract fun expenseDao(): ExpenseDao
    abstract fun attendanceDao(): AttendanceDao
    abstract fun routineDao(): RoutineDao
    abstract fun studyDao(): StudyDao

    companion object {
        @Volatile
        private var INSTANCE: SmartStudentDatabase? = null

        fun getInstance(context: Context): SmartStudentDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SmartStudentDatabase::class.java,
                    "smart_student.db"
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
