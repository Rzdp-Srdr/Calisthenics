package com.example.domain

import com.example.data.local.ExerciseEntity

enum class EquipmentOption(
    val id: String,
    val label: String,
    val shortHint: String,
    val roomEquipmentTag: String
) {
    NO_EQUIPMENT("NO_EQUIPMENT", "No Equipment", "100% Bodyweight", "No Equipment"),
    BACKPACK("BACKPACK", "Backpack", "Loaded backpack curls, rows & squats", "Backpack"),
    DUMBBELLS("DUMBBELLS", "Dumbbells", "Dumbbell curls, rows & overhead presses", "Dumbbells"),
    PULL_UP_BAR("PULL_UP_BAR", "Pull-Up Bar", "Pull-ups, hangs & leg raises", "Pull-Up Bar"),
    RESISTANCE_BANDS("RESISTANCE_BANDS", "Resistance Bands", "Band curls, pull-aparts & assisted reps", "Resistance Band");

    companion object {
        fun fromId(raw: String): EquipmentOption? =
            entries.firstOrNull { it.id.equals(raw.trim(), ignoreCase = true) }
    }
}

object EquipmentCatalog {

    fun parseEquipmentCsv(csv: String?): Set<EquipmentOption> {
        if (csv.isNullOrBlank()) return setOf(EquipmentOption.NO_EQUIPMENT)
        val parsed = csv.split(",")
            .mapNotNull { EquipmentOption.fromId(it) }
            .toSet()
        return if (parsed.isEmpty()) setOf(EquipmentOption.NO_EQUIPMENT) else parsed
    }

    fun formatEquipmentCsv(selected: Set<EquipmentOption>): String {
        val normalized = if (selected.isEmpty()) setOf(EquipmentOption.NO_EQUIPMENT) else selected
        return normalized.joinToString(",") { it.id }
    }

    fun describeSelection(selected: Set<EquipmentOption>): String {
        if (selected.isEmpty() || (selected.size == 1 && EquipmentOption.NO_EQUIPMENT in selected)) {
            return "Bodyweight Only"
        }
        return selected.filter { it != EquipmentOption.NO_EQUIPMENT }
            .ifEmpty { listOf(EquipmentOption.NO_EQUIPMENT) }
            .joinToString(" + ") { it.label }
    }

    fun matchesEquipment(exercise: ExerciseEntity, selected: Set<EquipmentOption>): Boolean {
        val active = if (selected.isEmpty()) setOf(EquipmentOption.NO_EQUIPMENT) else selected
        val eq = exercise.equipment.trim().lowercase()
        if (eq.isBlank() || eq == "none" || eq == "no equipment" || eq == "bodyweight" || eq == "wall") {
            return true
        }
        if ("backpack" in eq || "bag" in eq) return EquipmentOption.BACKPACK in active
        if ("dumbbell" in eq) return EquipmentOption.DUMBBELLS in active
        if ("band" in eq) return EquipmentOption.RESISTANCE_BANDS in active
        if ("bar" in eq || "ring" in eq || "parallettes" in eq || "pole" in eq) {
            return EquipmentOption.PULL_UP_BAR in active
        }
        if ("chair" in eq || "bench" in eq || "box" in eq || "step" in eq || "mat" in eq) {
            return true
        }
        return EquipmentOption.NO_EQUIPMENT !in active || active.size > 1
    }

    val curatedExercises: List<ExerciseEntity> = listOf(
        // Beginner Foundational Prerequisites
        ExerciseEntity(
            id = "curated_wall_push_up",
            name = "Wall Push-up",
            category = "Upper Body",
            subcategory = "Push Progression",
            exerciseType = "Strength",
            difficulty = "Beginner",
            muscles = "Chest, Anterior Shoulders, Triceps, Core",
            equipment = "No Equipment",
            startingPosition = "Stand an arm's length from a wall, palms flat at shoulder height, body in a straight plank line.",
            instructions = "Bend elbows at 45° to lower your chest gently toward the wall, pause 1 second, and press smoothly back.",
            breathing = "Inhale toward the wall, exhale as you press away.",
            commonMistakes = "Sagging lower back or flaring elbows up near ears.",
            safetyNotes = "Ideal safe first step for Complete Beginners before knee or floor push-ups.",
            prerequisites = "None",
            progressions = "Incline Push-up -> Knee Push-up -> Standard Push-up",
            easierAlternatives = "Stand closer to the wall",
            recommendedSetsReps = "3 sets of 10-15 reps",
            cameraAngle = "SIDE",
            requiredLandmarks = "UPPER_BODY",
            animProfile = "PUSH_UP",
            isWarmUp = false
        ),
        ExerciseEntity(
            id = "curated_knee_push_up",
            name = "Knee Push-up",
            category = "Upper Body",
            subcategory = "Push Progression",
            exerciseType = "Strength",
            difficulty = "Beginner",
            muscles = "Chest, Triceps, Shoulders, Core",
            equipment = "No Equipment",
            startingPosition = "Kneel on a mat with hands under shoulders and a straight line from knees to head.",
            instructions = "Lower your chest smoothly until elbows reach 90°, keeping glutes and core tight, then press back up.",
            breathing = "Inhale on the descent, exhale on the press.",
            commonMistakes = "Bending at the hips so glutes stick backward.",
            safetyNotes = "Place a folded towel under knees for comfort.",
            prerequisites = "Wall Push-up",
            progressions = "Incline Push-up -> Standard Push-up -> Pike Push-up",
            easierAlternatives = "Wall Push-up",
            recommendedSetsReps = "3 sets of 8-12 reps",
            cameraAngle = "SIDE",
            requiredLandmarks = "FULL_BODY",
            animProfile = "PUSH_UP",
            isWarmUp = false
        ),
        ExerciseEntity(
            id = "curated_incline_push_up",
            name = "Incline Push-up",
            category = "Upper Body",
            subcategory = "Push Progression",
            exerciseType = "Strength",
            difficulty = "Beginner",
            muscles = "Chest, Shoulders, Triceps, Core",
            equipment = "No Equipment",
            startingPosition = "Place hands on a sturdy bench, desk, or step; walk feet back into a rigid plank.",
            instructions = "Lower your chest cleanly to the edge of the bench with elbows tucked at 45°, then press up.",
            breathing = "Inhale down, exhale up.",
            commonMistakes = "Dropping hips before chest reaches the bench.",
            safetyNotes = "Make sure the bench or table cannot slide.",
            prerequisites = "Wall Push-up",
            progressions = "Standard Push-up -> Diamond Push-up -> Pike Push-up",
            easierAlternatives = "Wall Push-up",
            recommendedSetsReps = "3 sets of 10-12 reps",
            cameraAngle = "SIDE",
            requiredLandmarks = "FULL_BODY",
            animProfile = "PUSH_UP",
            isWarmUp = false
        ),

        // Backpack Curated Strength Library
        ExerciseEntity(
            id = "bp_bicep_curl",
            name = "Backpack Bicep Curl",
            category = "Arms",
            subcategory = "Biceps",
            exerciseType = "Strength",
            difficulty = "Beginner",
            muscles = "Biceps Brachii, Brachialis, Forearms",
            equipment = "Backpack",
            startingPosition = "Load a backpack with books or water bottles; hold the top handle or straps palms-up with elbows pinned to ribs.",
            instructions = "Curl the backpack smoothly toward your chest without swinging your torso, squeeze at top, and lower for 3 seconds.",
            breathing = "Exhale as you curl up, inhale slowly lowering.",
            commonMistakes = "Using lower back swing or letting elbows drift forward.",
            safetyNotes = "Zip the backpack securely and add weight gradually.",
            prerequisites = "None",
            progressions = "Single-Arm Backpack Curl -> Slow Eccentric Backpack Curl",
            easierAlternatives = "Lighter backpack load",
            recommendedSetsReps = "3 sets of 12-15 reps",
            cameraAngle = "FRONT",
            requiredLandmarks = "UPPER_BODY",
            animProfile = "BICEP_CURL",
            isWarmUp = false
        ),
        ExerciseEntity(
            id = "bp_hammer_curl",
            name = "Backpack Hammer Curl",
            category = "Arms",
            subcategory = "Biceps & Forearms",
            exerciseType = "Strength",
            difficulty = "Beginner",
            muscles = "Brachioradialis, Biceps, Forearms",
            equipment = "Backpack",
            startingPosition = "Grip the side straps or handle of a loaded backpack with neutral palms facing each other.",
            instructions = "Keep upper arms stationary against ribs and curl up cleanly to shoulder level, then lower under control.",
            breathing = "Exhale curling up, inhale lowering down.",
            commonMistakes = "Rolling wrists inward at the top.",
            safetyNotes = "Keep shoulders relaxed away from ears.",
            prerequisites = "None",
            progressions = "Backpack Towel Grip Curl",
            easierAlternatives = "Lighter backpack load",
            recommendedSetsReps = "3 sets of 12 reps",
            cameraAngle = "SIDE",
            requiredLandmarks = "UPPER_BODY",
            animProfile = "BICEP_CURL",
            isWarmUp = false
        ),
        ExerciseEntity(
            id = "bp_overhead_tricep_ext",
            name = "Backpack Overhead Tricep Extension",
            category = "Arms",
            subcategory = "Triceps",
            exerciseType = "Strength",
            difficulty = "Beginner",
            muscles = "Triceps Long Head, Shoulders",
            equipment = "Backpack",
            startingPosition = "Hold a weighted backpack overhead by both sides of the bag or top strap with elbows pointing forward.",
            instructions = "Lower the backpack slowly behind your head by bending only at the elbows, then extend fully overhead.",
            breathing = "Inhale bending elbows, exhale extending overhead.",
            commonMistakes = "Flaring elbows wide or overarching your ribs.",
            safetyNotes = "Keep core braced to protect the lower back.",
            prerequisites = "Wall Push-up",
            progressions = "Diamond Push-up -> Heavier Backpack Extension",
            easierAlternatives = "Bench Tricep Dip",
            recommendedSetsReps = "3 sets of 10-12 reps",
            cameraAngle = "SIDE",
            requiredLandmarks = "UPPER_BODY",
            animProfile = "OVERHEAD_PRESS",
            isWarmUp = false
        ),
        ExerciseEntity(
            id = "bp_bent_over_row",
            name = "Backpack Bent-Over Row",
            category = "Back & Pull",
            subcategory = "Upper Back",
            exerciseType = "Strength",
            difficulty = "Beginner",
            muscles = "Lats, Rhomboids, Rear Delts, Biceps",
            equipment = "Backpack",
            startingPosition = "Hinge at the hips with a flat back, holding the loaded backpack in front of shins.",
            instructions = "Pull the backpack toward your lower ribs while squeezing shoulder blades together; hold 1 second and lower.",
            breathing = "Exhale pulling up, inhale lowering.",
            commonMistakes = "Rounding the spine or jerking with hips.",
            safetyNotes = "Stop if lower back rounds; reduce load or hinge less.",
            prerequisites = "None",
            progressions = "Single-Arm Backpack Row -> Inverted Row",
            easierAlternatives = "One-hand supported Backpack Row",
            recommendedSetsReps = "3 sets of 12-15 reps",
            cameraAngle = "SIDE",
            requiredLandmarks = "FULL_BODY",
            animProfile = "ROW",
            isWarmUp = false
        ),
        ExerciseEntity(
            id = "bp_goblet_squat",
            name = "Backpack Goblet Squat",
            category = "Lower Body",
            subcategory = "Quads & Glutes",
            exerciseType = "Strength",
            difficulty = "Beginner",
            muscles = "Quadriceps, Glutes, Core, Upper Back",
            equipment = "Backpack",
            startingPosition = "Hug a loaded backpack high against your chest with feet slightly wider than shoulder width.",
            instructions = "Sit hips back and down until thighs are at least parallel to floor, keep chest tall, and drive through heels.",
            breathing = "Inhale on the descent, exhale standing tall.",
            commonMistakes = "Heels lifting off the floor or knees caving inward.",
            safetyNotes = "You can also wear the backpack snugly on your back for hands-free balance.",
            prerequisites = "Bodyweight Squat",
            progressions = "Backpack Split Squat -> Pistol Squat",
            easierAlternatives = "Bodyweight Squat",
            recommendedSetsReps = "3 sets of 12-15 reps",
            cameraAngle = "FRONT",
            requiredLandmarks = "FULL_BODY",
            animProfile = "SQUAT",
            isWarmUp = false
        ),
        ExerciseEntity(
            id = "bp_weighted_push_up",
            name = "Backpack Weighted Push-up",
            category = "Upper Body",
            subcategory = "Push Strength",
            exerciseType = "Strength",
            difficulty = "Intermediate",
            muscles = "Chest, Anterior Delts, Triceps, Core",
            equipment = "Backpack",
            startingPosition = "Strap a snug weighted backpack onto your upper back and take a strong high plank.",
            instructions = "Lower your chest smoothly toward the floor over 2 seconds, pause, and press strongly to lockout.",
            breathing = "Inhale lowering, exhale pressing.",
            commonMistakes = "Loosely buckled straps sliding toward the neck.",
            safetyNotes = "Tighten chest and waist straps before starting.",
            prerequisites = "15 Standard Push-ups",
            progressions = "Heavier Backpack Push-up -> Archer Push-up",
            easierAlternatives = "Standard Push-up",
            recommendedSetsReps = "3 sets of 8-12 reps",
            cameraAngle = "SIDE",
            requiredLandmarks = "FULL_BODY",
            animProfile = "PUSH_UP",
            isWarmUp = false
        ),
        ExerciseEntity(
            id = "bp_overhead_press",
            name = "Backpack Overhead Press",
            category = "Shoulders",
            subcategory = "Overhead Strength",
            exerciseType = "Strength",
            difficulty = "Beginner",
            muscles = "Deltoids, Upper Chest, Triceps, Core",
            equipment = "Backpack",
            startingPosition = "Hold the loaded backpack at chest height with elbows tucked slightly forward and glutes squeezed.",
            instructions = "Press the backpack straight overhead until biceps align by ears, pause, then lower gently to chest.",
            breathing = "Exhale pressing up, inhale lowering down.",
            commonMistakes = "Leaning backward from the lumbar spine.",
            safetyNotes = "A great beginner shoulder builder on your way to Pike Push-ups & Handstands.",
            prerequisites = "Wall Push-up",
            progressions = "Single-Arm Backpack Press -> Pike Push-up",
            easierAlternatives = "Pike Hold",
            recommendedSetsReps = "3 sets of 10-12 reps",
            cameraAngle = "FRONT",
            requiredLandmarks = "UPPER_BODY",
            animProfile = "OVERHEAD_PRESS",
            isWarmUp = false
        ),

        // Dumbbell Curated Strength Library
        ExerciseEntity(
            id = "db_bicep_curl",
            name = "Dumbbell Bicep Curl",
            category = "Arms",
            subcategory = "Biceps",
            exerciseType = "Strength",
            difficulty = "Beginner",
            muscles = "Biceps Brachii, Forearms",
            equipment = "Dumbbells",
            startingPosition = "Stand tall holding dumbbells by your sides with elbows tucked comfortably near ribs.",
            instructions = "Rotate palms upward as you curl the dumbbells to shoulder height without swinging torso; lower for 3 seconds.",
            breathing = "Exhale curling up, inhale lowering.",
            commonMistakes = "Swinging hips or raising shoulders upward.",
            safetyNotes = "Choose a weight you can control smoothly on the lowering phase.",
            prerequisites = "None",
            progressions = "Zottman Curl -> Chin-up",
            easierAlternatives = "Alternating Dumbbell Curl",
            recommendedSetsReps = "3 sets of 10-12 reps",
            cameraAngle = "FRONT",
            requiredLandmarks = "UPPER_BODY",
            animProfile = "BICEP_CURL",
            isWarmUp = false
        ),
        ExerciseEntity(
            id = "db_hammer_curl",
            name = "Dumbbell Hammer Curl",
            category = "Arms",
            subcategory = "Biceps & Forearms",
            exerciseType = "Strength",
            difficulty = "Beginner",
            muscles = "Brachialis, Brachioradialis, Biceps",
            equipment = "Dumbbells",
            startingPosition = "Hold dumbbells at sides with palms facing thighs (neutral grip).",
            instructions = "Keep elbows locked at sides and curl dumbbells cleanly up while maintaining neutral thumbs-up wrists.",
            breathing = "Exhale up, inhale down.",
            commonMistakes = "Twisting wrists or rocking backward.",
            safetyNotes = "Strengthens elbow tendons for pull-up & muscle-up prep.",
            prerequisites = "None",
            progressions = "Cross-Body Hammer Curl",
            easierAlternatives = "Alternating Hammer Curl",
            recommendedSetsReps = "3 sets of 12 reps",
            cameraAngle = "FRONT",
            requiredLandmarks = "UPPER_BODY",
            animProfile = "BICEP_CURL",
            isWarmUp = false
        ),
        ExerciseEntity(
            id = "db_overhead_tricep_ext",
            name = "Dumbbell Overhead Tricep Extension",
            category = "Arms",
            subcategory = "Triceps",
            exerciseType = "Strength",
            difficulty = "Beginner",
            muscles = "Triceps Long Head, Core",
            equipment = "Dumbbells",
            startingPosition = "Hold one dumbbell vertically by the top plate with both hands overhead.",
            instructions = "Bend elbows smoothly to lower the dumbbell behind your head, feel the triceps stretch, and press to lockout.",
            breathing = "Inhale lowering, exhale locking out overhead.",
            commonMistakes = "Allowing elbows to flare out sideways.",
            safetyNotes = "Brace abs so lower back stays neutral.",
            prerequisites = "None",
            progressions = "Single-Arm Dumbbell Overhead Extension",
            easierAlternatives = "Bench Tricep Dip",
            recommendedSetsReps = "3 sets of 10-12 reps",
            cameraAngle = "SIDE",
            requiredLandmarks = "UPPER_BODY",
            animProfile = "OVERHEAD_PRESS",
            isWarmUp = false
        ),
        ExerciseEntity(
            id = "db_one_arm_row",
            name = "Dumbbell One-Arm Row",
            category = "Back & Pull",
            subcategory = "Lats & Mid-Back",
            exerciseType = "Strength",
            difficulty = "Beginner",
            muscles = "Latissimus Dorsi, Rhomboids, Rear Delts, Biceps",
            equipment = "Dumbbells",
            startingPosition = "Place one hand on a sturdy bench/chair, flat back parallel to floor, holding a dumbbell in the other hand.",
            instructions = "Drive your elbow toward your back hip pocket, squeeze your lat for 1 second, and lower cleanly.",
            breathing = "Exhale pulling dumbbell up, inhale lowering.",
            commonMistakes = "Twisting shoulders open to heave heavy weight.",
            safetyNotes = "Keep neck neutral looking slightly ahead of your hand.",
            prerequisites = "None",
            progressions = "Inverted Row -> Pull-up",
            easierAlternatives = "Lighter dumbbell weight",
            recommendedSetsReps = "3 sets of 10-12 reps/arm",
            cameraAngle = "SIDE",
            requiredLandmarks = "FULL_BODY",
            animProfile = "ROW",
            isWarmUp = false
        ),
        ExerciseEntity(
            id = "db_goblet_squat",
            name = "Dumbbell Goblet Squat",
            category = "Lower Body",
            subcategory = "Quads & Glutes",
            exerciseType = "Strength",
            difficulty = "Beginner",
            muscles = "Quadriceps, Glutes, Adductors, Core",
            equipment = "Dumbbells",
            startingPosition = "Hold one dumbbell vertically at chest height with elbows tucked inside knees.",
            instructions = "Descend deep between knees with upright torso, pause briefly at bottom, and drive back up.",
            breathing = "Inhale down, exhale up.",
            commonMistakes = "Collapsing chest forward or heels lifting.",
            safetyNotes = "Great postural counter-weight to master full squat depth.",
            prerequisites = "Bodyweight Squat",
            progressions = "Dumbbell Bulgarian Split Squat -> Pistol Squat",
            easierAlternatives = "Box Goblet Squat",
            recommendedSetsReps = "3 sets of 10-12 reps",
            cameraAngle = "FRONT",
            requiredLandmarks = "FULL_BODY",
            animProfile = "SQUAT",
            isWarmUp = false
        ),
        ExerciseEntity(
            id = "db_arnold_press",
            name = "Dumbbell Arnold Press",
            category = "Shoulders",
            subcategory = "Overhead Strength",
            exerciseType = "Strength",
            difficulty = "Intermediate",
            muscles = "Anterior/Lateral/Rear Deltoids, Triceps, Upper Traps",
            equipment = "Dumbbells",
            startingPosition = "Hold dumbbells in front of shoulders with palms facing toward you and elbows tucked.",
            instructions = "Rotate palms forward as you press smoothly overhead to full lockout, then reverse the arc down.",
            breathing = "Exhale pressing up, inhale lowering down.",
            commonMistakes = "Rib flare or incomplete shoulder rotation.",
            safetyNotes = "Stop if pinching occurs at shoulder top; use strict overhead press instead.",
            prerequisites = "Dumbbell Overhead Press",
            progressions = "Pike Push-up -> Handstand Push-up",
            easierAlternatives = "Seated Dumbbell Overhead Press",
            recommendedSetsReps = "3 sets of 8-12 reps",
            cameraAngle = "FRONT",
            requiredLandmarks = "UPPER_BODY",
            animProfile = "OVERHEAD_PRESS",
            isWarmUp = false
        ),

        // Resistance Band Curated Strength Library
        ExerciseEntity(
            id = "rb_bicep_curl",
            name = "Resistance Band Bicep Curl",
            category = "Arms",
            subcategory = "Biceps",
            exerciseType = "Strength",
            difficulty = "Beginner",
            muscles = "Biceps, Forearms",
            equipment = "Resistance Band",
            startingPosition = "Stand on the center of a resistance band with feet hip-width apart and hold handles palms-up.",
            instructions = "Curl hands smoothly toward shoulders against rising band tension, squeeze, and lower slowly.",
            breathing = "Exhale curling up, inhale lowering.",
            commonMistakes = "Snapping back quickly on the descent.",
            safetyNotes = "Ensure band sits securely under the arches of both shoes.",
            prerequisites = "None",
            progressions = "Wider stance band curl",
            easierAlternatives = "Narrower stance / lighter band",
            recommendedSetsReps = "3 sets of 15 reps",
            cameraAngle = "FRONT",
            requiredLandmarks = "UPPER_BODY",
            animProfile = "BICEP_CURL",
            isWarmUp = false
        ),
        ExerciseEntity(
            id = "rb_face_pull",
            name = "Resistance Band Pull-Apart",
            category = "Back & Pull",
            subcategory = "Posture & Rear Delts",
            exerciseType = "Strength",
            difficulty = "Beginner",
            muscles = "Rear Deltoids, Rhomboids, Mid Traps",
            equipment = "Resistance Band",
            startingPosition = "Hold band at shoulder height with straight arms slightly wider than shoulders.",
            instructions = "Pull band apart cleanly until it touches your chest by squeezing shoulder blades together.",
            breathing = "Exhale pulling wide, inhale returning.",
            commonMistakes = "Shrugging shoulders upward toward ears.",
            safetyNotes = "Protects rotator cuffs during push-up and handstand phases.",
            prerequisites = "None",
            progressions = "Higher tension band",
            easierAlternatives = "Wider grip on band",
            recommendedSetsReps = "3 sets of 15-20 reps",
            cameraAngle = "FRONT",
            requiredLandmarks = "UPPER_BODY",
            animProfile = "ROW",
            isWarmUp = false
        )
    )
}
