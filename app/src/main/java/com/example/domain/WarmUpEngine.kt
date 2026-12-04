package com.example.domain

import com.example.data.local.ExerciseDao
import com.example.data.local.ExerciseEntity
import com.example.data.remote.CalisthenicsLevel

enum class WorkoutFocus(val title: String, val preferredSubcategories: List<String>) {
    PUSH_DAY("Push-up & Upper Push Day", listOf("Wrist Prep", "Shoulder Prep", "Elbow Prep", "Exercise-Specific Warm-Up", "General Warm-Up")),
    PULL_DAY("Pull-up & Back Day", listOf("Shoulder Prep", "Wrist Prep", "Elbow Prep", "Neck Mobility", "General Warm-Up")),
    LEG_DAY("Lower Body & Leg Day", listOf("Hip Mobility", "Knee Prep", "Ankle Mobility", "Dynamic Stretching", "General Warm-Up")),
    ARMS_DAY("Arms (Biceps & Triceps) Day", listOf("Wrist Prep", "Elbow Prep", "Shoulder Prep", "General Warm-Up")),
    HANDSTAND_DAY("Handstand & Shoulder Day", listOf("Wrist Prep", "Shoulder Prep", "Neck Mobility", "Exercise-Specific Warm-Up")),
    CORE_DAY("Core & Stability Day", listOf("Dynamic Stretching", "Hip Mobility", "Shoulder Prep", "General Warm-Up")),
    FULL_BODY_DAY("Full Body Calisthenics", listOf("General Warm-Up", "Wrist Prep", "Shoulder Prep", "Hip Mobility")),
    REST_DAY("Active Recovery & Mobility", listOf("Dynamic Stretching", "Hip Mobility", "Shoulder Prep", "Neck Mobility"))
}

object WarmUpEngine {
    suspend fun buildAdaptiveWarmUp(
        level: CalisthenicsLevel,
        focus: WorkoutFocus,
        exerciseDao: ExerciseDao
    ): List<ExerciseEntity> {
        val allWarmUps = exerciseDao.getAllWarmUps()
        if (allWarmUps.isEmpty()) return emptyList()

        val allowedDifficulties = when (level) {
            CalisthenicsLevel.COMPLETE_BEGINNER, CalisthenicsLevel.BEGINNER -> setOf("Beginner")
            CalisthenicsLevel.INTERMEDIATE -> setOf("Beginner", "Intermediate")
            CalisthenicsLevel.ADVANCED -> setOf("Beginner", "Intermediate", "Advanced")
        }

        val prioritized = allWarmUps.filter { it.difficulty in allowedDifficulties }
            .sortedBy { ex ->
                val idx = focus.preferredSubcategories.indexOfFirst {
                    it.equals(ex.subcategory, ignoreCase = true)
                }
                if (idx >= 0) idx else 99
            }

        val count = when {
            focus == WorkoutFocus.REST_DAY -> 4
            level == CalisthenicsLevel.COMPLETE_BEGINNER -> 5
            level == CalisthenicsLevel.BEGINNER -> 6
            level == CalisthenicsLevel.INTERMEDIATE -> 7
            else -> 8
        }
        return prioritized.take(count)
    }

    suspend fun buildDailyWorkoutPlan(
        level: CalisthenicsLevel,
        focus: WorkoutFocus,
        exerciseDao: ExerciseDao,
        equipmentSet: Set<EquipmentOption> = setOf(EquipmentOption.NO_EQUIPMENT)
    ): List<ExerciseEntity> {
        val activeEq = if (equipmentSet.isEmpty()) setOf(EquipmentOption.NO_EQUIPMENT) else equipmentSet
        val hasBackpack = EquipmentOption.BACKPACK in activeEq
        val hasDumbbells = EquipmentOption.DUMBBELLS in activeEq
        val hasBands = EquipmentOption.RESISTANCE_BANDS in activeEq

        val queryKeywords = when (focus) {
            WorkoutFocus.PUSH_DAY -> buildList {
                if (hasBackpack) add("Backpack Weighted Push-up")
                if (hasBackpack) add("Backpack Overhead Press")
                addAll(listOf("Wall Push-up", "Knee Push-up", "Push-up", "Dip", "Pike"))
            }
            WorkoutFocus.PULL_DAY -> buildList {
                if (hasBackpack) add("Backpack Bent-Over Row")
                if (hasDumbbells) add("Dumbbell One-Arm Row")
                if (hasBands) add("Resistance Band Pull-Apart")
                addAll(listOf("Inverted Row", "Pull-up", "Chin-up", "Face Pull"))
            }
            WorkoutFocus.LEG_DAY -> buildList {
                if (hasBackpack) add("Backpack Goblet Squat")
                if (hasDumbbells) add("Dumbbell Goblet Squat")
                addAll(listOf("Squat", "Lunge", "Glute Bridge", "Calf Raise"))
            }
            WorkoutFocus.ARMS_DAY -> buildList {
                if (hasBackpack) addAll(listOf("Backpack Bicep Curl", "Backpack Hammer Curl", "Backpack Overhead Tricep"))
                if (hasDumbbells) addAll(listOf("Dumbbell Bicep Curl", "Dumbbell Hammer Curl", "Dumbbell Overhead Tricep"))
                if (hasBands) add("Resistance Band Bicep Curl")
                addAll(listOf("Diamond Push-up", "Tricep Dip", "Chin-up", "Push-up"))
            }
            WorkoutFocus.HANDSTAND_DAY -> buildList {
                if (hasDumbbells) add("Dumbbell Arnold Press")
                if (hasBackpack) add("Backpack Overhead Press")
                addAll(listOf("Wall Push-up", "Pike Push-up", "Handstand", "Hollow Body"))
            }
            WorkoutFocus.CORE_DAY -> listOf("Dead Bug", "Bird Dog", "Plank", "Hollow Body")
            WorkoutFocus.FULL_BODY_DAY -> buildList {
                if (hasBackpack) addAll(listOf("Backpack Bicep Curl", "Backpack Goblet Squat", "Backpack Bent-Over Row"))
                if (hasDumbbells) addAll(listOf("Dumbbell Bicep Curl", "Dumbbell Goblet Squat", "Dumbbell One-Arm Row"))
                addAll(listOf("Push-up", "Squat", "Plank", "Inverted Row"))
            }
            WorkoutFocus.REST_DAY -> listOf("Child", "Cat-Cow", "Bridge", "Stretch")
        }

        val candidates = mutableListOf<ExerciseEntity>()
        for (kw in queryKeywords) {
            candidates.addAll(exerciseDao.findMatching(kw, limit = 12))
        }

        val allowedDifficulties = when (level) {
            CalisthenicsLevel.COMPLETE_BEGINNER, CalisthenicsLevel.BEGINNER -> setOf("Beginner")
            CalisthenicsLevel.INTERMEDIATE -> setOf("Beginner", "Intermediate")
            CalisthenicsLevel.ADVANCED -> setOf("Intermediate", "Advanced", "Beginner")
        }

        // Equipment-specific curated matches always appear first so Backpack/Dumbbell selection takes immediate effect
        val curatedMatches = EquipmentCatalog.curatedExercises.filter { ex ->
            !ex.isWarmUp &&
                ex.difficulty in allowedDifficulties &&
                EquipmentCatalog.matchesEquipment(ex, activeEq) &&
                matchesFocusCategory(ex, focus) &&
                prefersSelectedGear(ex, activeEq)
        }

        val combined = (curatedMatches + candidates)
            .filter { ex ->
                (if (focus == WorkoutFocus.REST_DAY) true else !ex.isWarmUp) &&
                    ex.difficulty in allowedDifficulties &&
                    EquipmentCatalog.matchesEquipment(ex, activeEq)
            }
            .distinctBy { it.id }

        // If user selected Backpack or Dumbbells, keep at least 2 gear exercises near the top when available
        val sorted = combined.sortedByDescending { ex ->
            val eqLower = ex.equipment.lowercase()
            when {
                hasDumbbells && "dumbbell" in eqLower -> 3
                hasBackpack && "backpack" in eqLower -> 3
                hasBands && "band" in eqLower -> 2
                else -> 0
            }
        }
        return sorted.take(5)
    }

    private fun prefersSelectedGear(ex: ExerciseEntity, activeEq: Set<EquipmentOption>): Boolean {
        val eq = ex.equipment.lowercase()
        return ("backpack" in eq && EquipmentOption.BACKPACK in activeEq) ||
            ("dumbbell" in eq && EquipmentOption.DUMBBELLS in activeEq) ||
            ("band" in eq && EquipmentOption.RESISTANCE_BANDS in activeEq)
    }

    private fun matchesFocusCategory(ex: ExerciseEntity, focus: WorkoutFocus): Boolean = when (focus) {
        WorkoutFocus.ARMS_DAY -> ex.category.equals("Arms", ignoreCase = true) ||
            "bicep" in ex.muscles.lowercase() || "tricep" in ex.muscles.lowercase()
        WorkoutFocus.PUSH_DAY -> "chest" in ex.muscles.lowercase() || "push" in ex.name.lowercase()
        WorkoutFocus.PULL_DAY -> "back" in ex.category.lowercase() || "lat" in ex.muscles.lowercase() || "row" in ex.name.lowercase()
        WorkoutFocus.LEG_DAY -> "lower" in ex.category.lowercase() || "squat" in ex.name.lowercase()
        WorkoutFocus.HANDSTAND_DAY -> "shoulder" in ex.category.lowercase() || "deltoid" in ex.muscles.lowercase()
        WorkoutFocus.FULL_BODY_DAY -> true
        else -> false
    }
}
