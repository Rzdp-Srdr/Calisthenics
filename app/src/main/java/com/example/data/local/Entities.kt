package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "exercises",
    indices = [
        Index(value = ["category"]),
        Index(value = ["difficulty"]),
        Index(value = ["equipment"]),
        Index(value = ["isWarmUp"])
    ]
)
data class ExerciseEntity(
    @PrimaryKey val id: String,
    val name: String,
    val category: String,
    val subcategory: String,
    val exerciseType: String,
    val difficulty: String,
    val muscles: String,
    val equipment: String,
    val startingPosition: String,
    val instructions: String,
    val breathing: String,
    val commonMistakes: String,
    val safetyNotes: String,
    val prerequisites: String,
    val progressions: String,
    val easierAlternatives: String,
    val recommendedSetsReps: String,
    val cameraAngle: String,
    val requiredLandmarks: String,
    val animProfile: String,
    val isWarmUp: Boolean
)

@Entity(tableName = "workout_logs", indices = [Index(value = ["userId", "dateIso"])])
data class WorkoutLogEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val dateIso: String,
    val exerciseId: String,
    val exerciseName: String,
    val totalReps: Int,
    val correctReps: Int,
    val incompleteReps: Int,
    val setsCompleted: Int,
    val durationSeconds: Int,
    val cameraVerified: Boolean,
    val updatedAtMs: Long,
    val syncedToCloud: Boolean = false
)

@Entity(tableName = "sleep_logs", indices = [Index(value = ["userId", "dateIso"])])
data class SleepLogEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val dateIso: String,
    val bedtimeLabel: String,
    val wakeTimeLabel: String,
    val durationMinutes: Int,
    val qualityNote: String,
    val updatedAtMs: Long,
    val syncedToCloud: Boolean = false
)

@Entity(tableName = "water_logs", indices = [Index(value = ["userId", "dateIso"])])
data class WaterLogEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val dateIso: String,
    val amountMl: Int,
    val goalMl: Int,
    val entriesCount: Int,
    val updatedAtMs: Long,
    val syncedToCloud: Boolean = false
)

@Entity(tableName = "study_logs", indices = [Index(value = ["userId", "dateIso"])])
data class StudyLogEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val dateIso: String,
    val durationSeconds: Int,
    val mode: String,
    val completedPomodoros: Int,
    val updatedAtMs: Long,
    val syncedToCloud: Boolean = false
)

@Entity(tableName = "meditation_logs", indices = [Index(value = ["userId", "dateIso"])])
data class MeditationLogEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val dateIso: String,
    val durationSeconds: Int,
    val breathPattern: String,
    val updatedAtMs: Long,
    val syncedToCloud: Boolean = false
)

@Entity(tableName = "skill_progress", indices = [Index(value = ["userId"])])
data class SkillProgressEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val skillName: String,
    val startStage: String,
    val currentStageIndex: Int,
    val totalStages: Int,
    val stagesJson: String,
    val completionPercent: Int,
    val updatedAtMs: Long,
    val syncedToCloud: Boolean = false
)

@Entity(tableName = "downloaded_trainings", indices = [Index(value = ["userId"])])
data class DownloadedTrainingEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val title: String,
    val trainingType: String,
    val level: String,
    val contentJson: String,
    val exerciseCount: Int,
    val sizeKb: Int,
    val downloadedAtMs: Long
)

@Entity(tableName = "diet_charts", indices = [Index(value = ["userId", "dateIso"])])
data class DietChartEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val dateIso: String,
    val preference: String,
    val allergies: String,
    val mealsJson: String,
    val savedFlag: Boolean,
    val updatedAtMs: Long,
    val syncedToCloud: Boolean = false
)

@Entity(tableName = "calendar_days", indices = [Index(value = ["userId", "dateIso"])])
data class CalendarDayEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val dateIso: String,
    val dayNumber: Int,
    val status: String, // COMPLETED, REST, PAUSED, MISSED, UPCOMING
    val workoutSummary: String,
    val updatedAtMs: Long,
    val syncedToCloud: Boolean = false
)
