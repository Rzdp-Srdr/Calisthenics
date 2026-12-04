package com.example.data.local

import android.content.Context
import android.util.Log
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.withTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray

@Database(
    entities = [
        ExerciseEntity::class,
        WorkoutLogEntity::class,
        SleepLogEntity::class,
        WaterLogEntity::class,
        StudyLogEntity::class,
        MeditationLogEntity::class,
        SkillProgressEntity::class,
        DownloadedTrainingEntity::class,
        DietChartEntity::class,
        CalendarDayEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun exerciseDao(): ExerciseDao
    abstract fun lifestyleDao(): LifestyleDao

    companion object {
        private const val TAG = "AppDatabase"

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "calisthenics_coach.db"
                ).build().also { INSTANCE = it }
            }
        }

        suspend fun seedExercisesIfNeeded(context: Context) = withContext(Dispatchers.IO) {
            val db = getInstance(context)
            val dao = db.exerciseDao()
            if (dao.getCount() < 1000) {
                try {
                    val jsonText = context.assets.open("exercises_seed.json")
                        .bufferedReader(Charsets.UTF_8)
                        .use { it.readText() }
                    val parsed = parseExercisesJson(jsonText)
                    if (parsed.isNotEmpty()) {
                        db.withTransaction {
                            parsed.chunked(250).forEach { chunk ->
                                dao.insertAll(chunk)
                            }
                        }
                        Log.d(TAG, "Seeded ${parsed.size} verified exercises into Room.")
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Failed seeding exercises_seed.json", e)
                }
            }
            seedCuratedExercisesIfNeeded(db, dao)
        }

        private suspend fun seedCuratedExercisesIfNeeded(db: AppDatabase, dao: ExerciseDao) {
            try {
                val missing = com.example.domain.EquipmentCatalog.curatedExercises.filter { ex ->
                    dao.getById(ex.id) == null
                }
                if (missing.isNotEmpty()) {
                    db.withTransaction {
                        dao.insertAll(missing)
                    }
                    Log.d(TAG, "Inserted ${missing.size} curated equipment/foundation exercises.")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed seeding curated exercises", e)
            }
        }

        suspend fun importExercisesFromJson(context: Context, jsonText: String): Int =
            withContext(Dispatchers.IO) {
                val parsed = parseExercisesJson(jsonText)
                if (parsed.isNotEmpty()) {
                    val db = getInstance(context)
                    db.withTransaction {
                        parsed.chunked(250).forEach { db.exerciseDao().insertAll(it) }
                    }
                }
                parsed.size
            }

        private fun parseExercisesJson(jsonText: String): List<ExerciseEntity> {
            val arr = JSONArray(jsonText)
            val list = ArrayList<ExerciseEntity>(arr.length())
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val name = o.optString("name").trim()
                if (name.isEmpty()) continue
                val rawId = o.optString("id").ifBlank {
                    "custom_${name.lowercase().replace(Regex("[^a-z0-9]+"), "_")}_$i"
                }
                list.add(
                    ExerciseEntity(
                        id = rawId,
                        name = name,
                        category = o.optString("category", "Upper Body"),
                        subcategory = o.optString("subcategory", "General"),
                        exerciseType = o.optString("exerciseType", "Strength"),
                        difficulty = o.optString("difficulty", "Beginner"),
                        muscles = o.optString("muscles", "Full Body"),
                        equipment = o.optString("equipment", "No Equipment"),
                        startingPosition = o.optString("startingPosition", "Stand tall with core braced."),
                        instructions = o.optString("instructions", "Perform controlled repetitions."),
                        breathing = o.optString("breathing", "Inhale eccentric, exhale concentric."),
                        commonMistakes = o.optString("commonMistakes", "Rushing tempo."),
                        safetyNotes = o.optString("safetyNotes", "Stop if sharp joint pain occurs."),
                        prerequisites = o.optString("prerequisites", "None"),
                        progressions = o.optString("progressions", "Increase controlled tempo."),
                        easierAlternatives = o.optString("easierAlternatives", "Reduce range of motion."),
                        recommendedSetsReps = o.optString("recommendedSetsReps", "3 sets of 8-12 reps"),
                        cameraAngle = o.optString("cameraAngle", "SIDE"),
                        requiredLandmarks = o.optString("requiredLandmarks", "FULL_BODY"),
                        animProfile = o.optString("animProfile", "PUSH_UP"),
                        isWarmUp = o.optBoolean("isWarmUp", false)
                    )
                )
            }
            return list
        }
    }
}
