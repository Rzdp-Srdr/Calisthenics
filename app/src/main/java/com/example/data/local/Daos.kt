package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface ExerciseDao {
    @Query("SELECT COUNT(*) FROM exercises")
    fun observeCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM exercises")
    suspend fun getCount(): Int

    @Query("SELECT * FROM exercises ORDER BY isWarmUp ASC, difficulty ASC, name ASC")
    fun observeAll(): Flow<List<ExerciseEntity>>

    @Query("SELECT * FROM exercises WHERE isWarmUp = 1 ORDER BY difficulty ASC, name ASC")
    fun observeWarmUps(): Flow<List<ExerciseEntity>>

    @Query("SELECT * FROM exercises WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ExerciseEntity?

    @Query(
        """
        SELECT * FROM exercises
        WHERE (:query = '' OR name LIKE '%' || :query || '%' OR muscles LIKE '%' || :query || '%' OR subcategory LIKE '%' || :query || '%' OR instructions LIKE '%' || :query || '%')
          AND (:category = 'All' OR category = :category)
          AND (:difficulty = 'All' OR difficulty = :difficulty)
          AND (:equipment = 'All' OR equipment = :equipment)
          AND (:exerciseType = 'All' OR exerciseType = :exerciseType)
        ORDER BY isWarmUp ASC, name ASC
        LIMIT 300
        """
    )
    fun searchExercises(
        query: String,
        category: String,
        difficulty: String,
        equipment: String,
        exerciseType: String
    ): Flow<List<ExerciseEntity>>

    @Query("SELECT * FROM exercises WHERE name LIKE '%' || :query || '%' OR subcategory LIKE '%' || :query || '%' OR muscles LIKE '%' || :query || '%' LIMIT :limit")
    suspend fun findMatching(query: String, limit: Int = 25): List<ExerciseEntity>

    @Query("SELECT * FROM exercises WHERE isWarmUp = 1")
    suspend fun getAllWarmUps(): List<ExerciseEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<ExerciseEntity>)
}

@Dao
interface LifestyleDao {
    // Workouts
    @Query("SELECT * FROM workout_logs WHERE userId = :userId ORDER BY updatedAtMs DESC")
    fun observeWorkouts(userId: String): Flow<List<WorkoutLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWorkout(item: WorkoutLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWorkouts(items: List<WorkoutLogEntity>)

    @Query("SELECT * FROM workout_logs WHERE userId = :userId AND syncedToCloud = 0")
    suspend fun getUnsyncedWorkouts(userId: String): List<WorkoutLogEntity>

    // Sleep
    @Query("SELECT * FROM sleep_logs WHERE userId = :userId ORDER BY dateIso DESC, updatedAtMs DESC")
    fun observeSleepLogs(userId: String): Flow<List<SleepLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSleep(item: SleepLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSleepLogs(items: List<SleepLogEntity>)

    @Query("SELECT * FROM sleep_logs WHERE userId = :userId AND syncedToCloud = 0")
    suspend fun getUnsyncedSleep(userId: String): List<SleepLogEntity>

    // Water
    @Query("SELECT * FROM water_logs WHERE userId = :userId ORDER BY dateIso DESC")
    fun observeWaterLogs(userId: String): Flow<List<WaterLogEntity>>

    @Query("SELECT * FROM water_logs WHERE userId = :userId AND dateIso = :dateIso LIMIT 1")
    suspend fun getWaterForDate(userId: String, dateIso: String): WaterLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWater(item: WaterLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWaterLogs(items: List<WaterLogEntity>)

    @Query("SELECT * FROM water_logs WHERE userId = :userId AND syncedToCloud = 0")
    suspend fun getUnsyncedWater(userId: String): List<WaterLogEntity>

    // Study
    @Query("SELECT * FROM study_logs WHERE userId = :userId ORDER BY updatedAtMs DESC")
    fun observeStudyLogs(userId: String): Flow<List<StudyLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStudy(item: StudyLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStudyLogs(items: List<StudyLogEntity>)

    @Query("SELECT * FROM study_logs WHERE userId = :userId AND syncedToCloud = 0")
    suspend fun getUnsyncedStudy(userId: String): List<StudyLogEntity>

    // Meditation
    @Query("SELECT * FROM meditation_logs WHERE userId = :userId ORDER BY updatedAtMs DESC")
    fun observeMeditationLogs(userId: String): Flow<List<MeditationLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMeditation(item: MeditationLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMeditationLogs(items: List<MeditationLogEntity>)

    @Query("SELECT * FROM meditation_logs WHERE userId = :userId AND syncedToCloud = 0")
    suspend fun getUnsyncedMeditation(userId: String): List<MeditationLogEntity>

    // Skills
    @Query("SELECT * FROM skill_progress WHERE userId = :userId ORDER BY updatedAtMs DESC")
    fun observeSkills(userId: String): Flow<List<SkillProgressEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSkill(item: SkillProgressEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSkills(items: List<SkillProgressEntity>)

    @Query("SELECT * FROM skill_progress WHERE userId = :userId AND syncedToCloud = 0")
    suspend fun getUnsyncedSkills(userId: String): List<SkillProgressEntity>

    // Downloaded Offline Content
    @Query("SELECT * FROM downloaded_trainings WHERE userId = :userId ORDER BY downloadedAtMs DESC")
    fun observeDownloads(userId: String): Flow<List<DownloadedTrainingEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDownload(item: DownloadedTrainingEntity)

    @Query("DELETE FROM downloaded_trainings WHERE id = :id AND userId = :userId")
    suspend fun deleteDownload(id: String, userId: String)

    // Diet Charts
    @Query("SELECT * FROM diet_charts WHERE userId = :userId ORDER BY updatedAtMs DESC")
    fun observeDietCharts(userId: String): Flow<List<DietChartEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDietChart(item: DietChartEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDietCharts(items: List<DietChartEntity>)

    @Query("SELECT * FROM diet_charts WHERE userId = :userId AND syncedToCloud = 0")
    suspend fun getUnsyncedDietCharts(userId: String): List<DietChartEntity>

    @Query("SELECT COUNT(*) FROM workout_logs WHERE userId = :userId AND dateIso = :dateIso")
    suspend fun countWorkoutsForDate(userId: String, dateIso: String): Int

    @Query("SELECT COUNT(*) FROM workout_logs WHERE dateIso = :dateIso")
    suspend fun countAnyUserWorkoutsForDate(dateIso: String): Int

    // Calendar Days
    @Query("SELECT * FROM calendar_days WHERE userId = :userId ORDER BY dayNumber ASC")
    fun observeCalendarDays(userId: String): Flow<List<CalendarDayEntity>>

    @Query("SELECT * FROM calendar_days WHERE userId = :userId AND dateIso = :dateIso LIMIT 1")
    suspend fun getCalendarDayForDate(userId: String, dateIso: String): CalendarDayEntity?

    @Query("SELECT * FROM calendar_days WHERE dateIso = :dateIso LIMIT 1")
    suspend fun getAnyCalendarDayForDate(dateIso: String): CalendarDayEntity?

    @Query("SELECT * FROM calendar_days WHERE userId = :userId AND dateIso < :todayIso AND status = 'UPCOMING'")
    suspend fun getPastUpcomingDays(userId: String, todayIso: String): List<CalendarDayEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCalendarDay(item: CalendarDayEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCalendarDays(items: List<CalendarDayEntity>)

    @Query("SELECT * FROM calendar_days WHERE userId = :userId AND syncedToCloud = 0")
    suspend fun getUnsyncedCalendarDays(userId: String): List<CalendarDayEntity>

    @Query("UPDATE OR REPLACE workout_logs SET userId = :toUid, syncedToCloud = 0 WHERE userId = :fromUid")
    suspend fun migrateWorkoutsOwner(fromUid: String, toUid: String)

    @Query("UPDATE OR REPLACE sleep_logs SET userId = :toUid, syncedToCloud = 0 WHERE userId = :fromUid")
    suspend fun migrateSleepOwner(fromUid: String, toUid: String)

    @Query("UPDATE OR REPLACE water_logs SET userId = :toUid, syncedToCloud = 0 WHERE userId = :fromUid")
    suspend fun migrateWaterOwner(fromUid: String, toUid: String)

    @Query("UPDATE OR REPLACE study_logs SET userId = :toUid, syncedToCloud = 0 WHERE userId = :fromUid")
    suspend fun migrateStudyOwner(fromUid: String, toUid: String)

    @Query("UPDATE OR REPLACE meditation_logs SET userId = :toUid, syncedToCloud = 0 WHERE userId = :fromUid")
    suspend fun migrateMeditationOwner(fromUid: String, toUid: String)

    @Query("UPDATE OR REPLACE skill_progress SET userId = :toUid, syncedToCloud = 0 WHERE userId = :fromUid")
    suspend fun migrateSkillsOwner(fromUid: String, toUid: String)

    @Query("UPDATE OR REPLACE downloaded_trainings SET userId = :toUid WHERE userId = :fromUid")
    suspend fun migrateDownloadsOwner(fromUid: String, toUid: String)

    @Query("UPDATE OR REPLACE diet_charts SET userId = :toUid, syncedToCloud = 0 WHERE userId = :fromUid")
    suspend fun migrateDietChartsOwner(fromUid: String, toUid: String)

    @Query("UPDATE OR REPLACE calendar_days SET userId = :toUid, syncedToCloud = 0 WHERE userId = :fromUid")
    suspend fun migrateCalendarDaysOwner(fromUid: String, toUid: String)

    @Transaction
    suspend fun migrateLocalUserToGoogle(fromLocalUid: String, toGoogleUid: String) {
        if (fromLocalUid == toGoogleUid || fromLocalUid.isBlank() || toGoogleUid.isBlank()) return
        migrateWorkoutsOwner(fromLocalUid, toGoogleUid)
        migrateSleepOwner(fromLocalUid, toGoogleUid)
        migrateWaterOwner(fromLocalUid, toGoogleUid)
        migrateStudyOwner(fromLocalUid, toGoogleUid)
        migrateMeditationOwner(fromLocalUid, toGoogleUid)
        migrateSkillsOwner(fromLocalUid, toGoogleUid)
        migrateDownloadsOwner(fromLocalUid, toGoogleUid)
        migrateDietChartsOwner(fromLocalUid, toGoogleUid)
        migrateCalendarDaysOwner(fromLocalUid, toGoogleUid)
    }
}
