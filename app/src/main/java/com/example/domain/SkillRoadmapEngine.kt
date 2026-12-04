package com.example.domain

import com.example.data.local.ExerciseDao
import com.example.data.local.SkillProgressEntity
import com.example.data.remote.CalisthenicsLevel
import com.example.data.remote.UserProfileDoc
import org.json.JSONArray
import org.json.JSONObject

data class SkillStage(
    val index: Int,
    val title: String,
    val description: String,
    val completionCriteria: String,
    val safetyCue: String,
    val exerciseId: String,
    val animProfile: String,
    val cameraAngle: String,
    val completed: Boolean = false,
    val durationEstimate: String = "2-4 Weeks",
    val sessionMinutes: Int = 10,
    val requiredSeconds: Int = sessionMinutes * 60,
    val practicedSeconds: Int = 0
)

data class SkillTimelineInfo(
    val skillName: String,
    val tierLabel: String,
    val totalTimeline: String,
    val foundationSummary: String
)

object SkillRoadmapEngine {

    val featuredSkills = listOf(
        "Handstand",
        "Handstand Push-up",
        "Muscle-up",
        "Planche",
        "Front Lever",
        "Back Lever",
        "Human Flag",
        "L-Sit",
        "V-Sit",
        "Dragon Flag",
        "Pistol Squat",
        "One-Arm Push-up"
    )

    fun getSkillTimeline(skillName: String): SkillTimelineInfo {
        val s = skillName.lowercase()
        return when {
            "handstand push" in s -> SkillTimelineInfo(
                skillName, "Intermediate -> Advanced", "12–24 Weeks (3–6 Months)",
                "Requires solid push-ups, pike strength & stable wall handstand before vertical pressing."
            )
            "handstand" in s -> SkillTimelineInfo(
                skillName, "Beginner -> Intermediate", "12–24 Weeks (3–6 Months)",
                "Focus on wrist prep, hollow body alignment & chest-to-wall balance before freestanding."
            )
            "muscle" in s -> SkillTimelineInfo(
                skillName, "Intermediate", "12–36 Weeks (3–9 Months)",
                "Requires 10+ strict pull-ups & 12+ dips before explosive chest-to-bar transitions."
            )
            "planche" in s -> SkillTimelineInfo(
                skillName, "Advanced / Elite", "18 Months – 4+ Years",
                "Extreme straight-arm shoulder leverage; strictly progress through leans and tuck holds."
            )
            "front lever" in s -> SkillTimelineInfo(
                skillName, "Intermediate -> Advanced", "12–24 Months",
                "Develop straight-arm lat depression, hollow core, and tuck holds before extending legs."
            )
            "back lever" in s -> SkillTimelineInfo(
                skillName, "Intermediate", "6–12 Months",
                "Prioritize German hang biceps tendon conditioning before holding horizontal."
            )
            "human flag" in s -> SkillTimelineInfo(
                skillName, "Advanced", "12–24 Months",
                "Builds overhead bottom-arm push + top-arm pull strength and intense lateral core control."
            )
            "l-sit" in s || "v-sit" in s -> SkillTimelineInfo(
                skillName, "Beginner -> Intermediate", "4–16 Weeks",
                "Quickest static skill to start: train scapular depression and seated pike compressions."
            )
            "dragon flag" in s -> SkillTimelineInfo(
                skillName, "Intermediate -> Advanced", "4–8 Months",
                "Starts from strict hollow holds and tucked eccentrics pivoting cleanly from upper back."
            )
            "pistol" in s -> SkillTimelineInfo(
                skillName, "Beginner -> Intermediate", "3–6 Months",
                "Build ankle mobility, deep bodyweight squats, and box split squats first."
            )
            "one-arm push" in s || "one arm push" in s -> SkillTimelineInfo(
                skillName, "Intermediate -> Advanced", "6–12 Months",
                "Master standard & diamond push-ups, then archer push-ups before unilateral pressing."
            )
            else -> SkillTimelineInfo(
                skillName, "Progressive Skill", "8–16 Weeks",
                "Follow Stage 1 to Stage 4 sequentially to avoid joint overload."
            )
        }
    }

    fun buildLevelCapabilityGuidance(
        skillName: String,
        level: CalisthenicsLevel,
        profile: UserProfileDoc?
    ): String {
        val currentAbilities = buildList {
            if (profile?.canPushUp == true) add("Standard Push-ups")
            if (profile?.canSquat == true) add("Bodyweight Squats")
            if (profile?.canPlank == true) add("30s Plank")
            if (profile?.canPullUp == true) add("Pull-ups")
        }
        val canDoNow = when {
            level == CalisthenicsLevel.COMPLETE_BEGINNER ->
                "Wall Push-ups, Knee Push-ups & Dead Bug Core Holds"
            level == CalisthenicsLevel.BEGINNER ->
                if (currentAbilities.isNotEmpty()) {
                    currentAbilities.joinToString(", ") + ", Wall Push-ups & Knee Push-ups"
                } else {
                    "Wall Push-ups, Knee Push-ups, Incline Push-ups & 30s Plank"
                }
            level == CalisthenicsLevel.INTERMEDIATE ->
                "Diamond Push-ups, Pike Push-ups, Inverted Rows & Hanging Knee Raises"
            else ->
                "Chest-to-Wall Handstand, Strict Pull-ups & Weighted / Archer Variations"
        }

        val timeline = getSkillTimeline(skillName)
        return when (level) {
            CalisthenicsLevel.COMPLETE_BEGINNER, CalisthenicsLevel.BEGINNER ->
                "You are at ${level.title} level (Target: ${timeline.totalTimeline}). Right now you can safely do: $canDoNow. Complete Stage 1 first to unlock Stage 2 and build safely toward $skillName."
            CalisthenicsLevel.INTERMEDIATE ->
                "You are Intermediate (Est. timeline: ${timeline.totalTimeline}). Safe working base: $canDoNow. Finish each locked stage in order before attempting peak $skillName drills."
            CalisthenicsLevel.ADVANCED ->
                "Advanced track (${timeline.totalTimeline}). Keep Stage 1 joint prep fresh and pass each stage checkpoint in sequence."
        }
    }

    fun canCompleteStage(stages: List<SkillStage>, index: Int): Boolean {
        if (index < 0 || index >= stages.size) return false
        if (index == 0) return true
        return stages.take(index).all { it.completed }
    }

    fun isStageDurationMet(stage: SkillStage): Boolean =
        stage.practicedSeconds >= stage.requiredSeconds.coerceAtLeast(60)

    fun remainingDurationSeconds(stage: SkillStage): Int =
        (stage.requiredSeconds.coerceAtLeast(60) - stage.practicedSeconds).coerceAtLeast(0)

    suspend fun generateRoadmap(
        requestedSkill: String,
        userId: String,
        profile: UserProfileDoc?,
        exerciseDao: ExerciseDao
    ): SkillProgressEntity {
        val cleanName = requestedSkill.trim().ifBlank { "Handstand" }
        val level = CalisthenicsLevel.fromId(profile?.level)
        val rawStages = buildStagesForSkill(cleanName, level)

        val matched = exerciseDao.findMatching(cleanName, limit = 12)
        val linkedStages = rawStages.mapIndexed { idx, st ->
            val match = matched.getOrNull(idx % matched.size.coerceAtLeast(1))
            val targetId = if (match != null && st.exerciseId.isBlank()) match.id else st.exerciseId
            st.copy(
                exerciseId = targetId,
                requiredSeconds = (st.sessionMinutes * 60).coerceAtLeast(60),
                practicedSeconds = 0
            )
        }

        // Strict step-by-step progression: always start at Stage 0 unlocked, Stages 1..N locked until completed sequentially!
        val startIndex = determineStartingStageIndex(level)
        val finalStages = linkedStages.mapIndexed { idx, st ->
            st.copy(completed = idx < startIndex)
        }
        val stagesJson = serializeStages(finalStages)
        val slug = cleanName.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')
        val pct = ((startIndex.toFloat() / finalStages.size.coerceAtLeast(1)) * 100).toInt()

        return SkillProgressEntity(
            id = "skill_$slug",
            userId = userId,
            skillName = cleanName,
            startStage = finalStages.getOrNull(startIndex)?.title ?: finalStages.first().title,
            currentStageIndex = startIndex,
            totalStages = finalStages.size,
            stagesJson = stagesJson,
            completionPercent = pct,
            updatedAtMs = System.currentTimeMillis(),
            syncedToCloud = false
        )
    }

    fun parseStages(json: String): List<SkillStage> {
        return try {
            val arr = JSONArray(json)
            (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    val sessMin = o.optInt("sessionMinutes", 10).coerceIn(3, 45)
                    val reqSec = o.optInt("requiredSeconds", sessMin * 60).coerceAtLeast(60)
                    SkillStage(
                        index = o.optInt("index", i),
                        title = o.optString("title", "Stage ${i + 1}"),
                        description = o.optString("description", ""),
                        completionCriteria = o.optString("completionCriteria", ""),
                        safetyCue = o.optString("safetyCue", ""),
                        exerciseId = o.optString("exerciseId", ""),
                        animProfile = o.optString("animProfile", "HANDSTAND"),
                        cameraAngle = o.optString("cameraAngle", "SIDE"),
                        completed = o.optBoolean("completed", false),
                        durationEstimate = o.optString("durationEstimate", "2-4 Weeks"),
                        sessionMinutes = sessMin,
                        requiredSeconds = reqSec,
                        practicedSeconds = o.optInt("practicedSeconds", 0).coerceAtLeast(0)
                    )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun serializeStages(stages: List<SkillStage>): String {
        val arr = JSONArray()
        stages.forEach { st ->
            arr.put(
                JSONObject().apply {
                    put("index", st.index)
                    put("title", st.title)
                    put("description", st.description)
                    put("completionCriteria", st.completionCriteria)
                    put("safetyCue", st.safetyCue)
                    put("exerciseId", st.exerciseId)
                    put("animProfile", st.animProfile)
                    put("cameraAngle", st.cameraAngle)
                    put("completed", st.completed)
                    put("durationEstimate", st.durationEstimate)
                    put("sessionMinutes", st.sessionMinutes)
                    put("requiredSeconds", st.requiredSeconds.coerceAtLeast(60))
                    put("practicedSeconds", st.practicedSeconds.coerceAtLeast(0))
                }
            )
        }
        return arr.toString()
    }

    private fun determineStartingStageIndex(level: CalisthenicsLevel): Int = when (level) {
        // Beginners always unlock from Stage 0 -> must complete Stage 1 to unlock Stage 2, etc.
        CalisthenicsLevel.COMPLETE_BEGINNER,
        CalisthenicsLevel.BEGINNER,
        CalisthenicsLevel.INTERMEDIATE,
        CalisthenicsLevel.ADVANCED -> 0
    }

    private fun buildStagesForSkill(
        skill: String,
        level: CalisthenicsLevel
    ): List<SkillStage> {
        val s = skill.lowercase()
        return when {
            "handstand push" in s -> listOf(
                SkillStage(0, "Wrist & Knee/Wall Push-up Base", "Safe starting step: Wrist Circles + Wall Push-ups + Knee Push-ups for joint readiness.", "2x30s wrist prep & 3x12 wall/knee push-ups", "Never rush wrist loading.", "", "WRIST_PREP", "SIDE", durationEstimate = "2-3 Weeks", sessionMinutes = 10),
                SkillStage(1, "Standard Push-up & Plank Control", "Progress to floor Standard Push-ups and Hollow/Plank Holds.", "3x12 clean push-ups & 40s plank", "Keep lower back flat.", "", "PUSH_UP", "SIDE", durationEstimate = "3-4 Weeks", sessionMinutes = 12),
                SkillStage(2, "Pike Push-ups", "Inverted V Pike Push-ups lowering crown forward ahead of hands.", "3x10 full-depth reps", "Track elbows backward, not sideways.", "", "PIKE_PUSH_UP", "SIDE", durationEstimate = "3-5 Weeks", sessionMinutes = 12),
                SkillStage(3, "Elevated Box Pike Push-ups", "Feet elevated on a sturdy box to load shoulders vertically.", "3x8 controlled reps", "Use a folded mat under head.", "", "PIKE_PUSH_UP", "SIDE", durationEstimate = "3-5 Weeks", sessionMinutes = 14),
                SkillStage(4, "Chest-to-Wall Handstand", "Hold clean vertical alignment with fingertips gripping floor.", "3x45s solid line", "Master pirouette bail safely.", "", "HANDSTAND", "SIDE", durationEstimate = "4-6 Weeks", sessionMinutes = 15),
                SkillStage(5, "Wall HSPU Negatives & Full Reps", "4-second lowering to head touch, then press vertically overhead.", "3x5 strict wall HSPUs", "Avoid neck compression.", "", "PIKE_PUSH_UP", "SIDE", durationEstimate = "4-8 Weeks", sessionMinutes = 15)
            )
            "handstand" in s -> listOf(
                SkillStage(0, "Wrist Conditioning & Scapular Shrugs", "Prepare wrists and learn active shoulder elevation.", "3x30s wrist prep", "Stop if sharp wrist pinching occurs.", "", "WRIST_PREP", "SIDE", durationEstimate = "2 Weeks", sessionMinutes = 8),
                SkillStage(1, "Wall Plank & Hollow Line", "Walk feet partway up wall with hollow core and locked elbows.", "3x35s holds", "Avoid banana-back arching.", "", "PLANK", "SIDE", durationEstimate = "3-4 Weeks", sessionMinutes = 10),
                SkillStage(2, "Frog Stand / Crow Balance", "Learn fingertip counterbalance shifts on bent arms.", "3x25s holds", "Look slightly ahead of hands.", "", "FROG_STAND", "SIDE", durationEstimate = "3-5 Weeks", sessionMinutes = 12),
                SkillStage(3, "Chest-to-Wall Handstand", "Full vertical line stacked over wrists with active toe-taps.", "4x45s holds", "Practice safe side pirouette bail.", "", "HANDSTAND", "SIDE", durationEstimate = "4-8 Weeks", sessionMinutes = 15),
                SkillStage(4, "Freestanding Balance & Heel Pulls", "Pull lightly off wall using finger pressure for 15-30s freestanding holds.", "3x20s freestanding", "Keep gaze fixed between thumbs.", "", "HANDSTAND", "SIDE", durationEstimate = "6-12 Weeks", sessionMinutes = 15)
            )
            "muscle" in s -> listOf(
                SkillStage(0, "Active Hang & Scapular Pulls", "Build baseline shoulder depression and grip endurance.", "3x10 scapular pulls & 45s dead hang", "Keep shoulders away from ears.", "", "PULL_UP", "FRONT", durationEstimate = "3-4 Weeks", sessionMinutes = 10),
                SkillStage(1, "Strict Pull-ups & Straight Bar Dips", "Build vertical pull and push strength separately.", "10 strict pull-ups & 12 bar dips", "No leg kipping on pull-ups.", "", "PULL_UP", "SIDE", durationEstimate = "6-10 Weeks", sessionMinutes = 15),
                SkillStage(2, "False-Grip & Chest-to-Bar Explosives", "Accelerate chest toward bar height using false grip.", "4x5 explosive high pulls", "Warm up elbows and wrists.", "", "MUSCLE_UP", "SIDE", durationEstimate = "4-8 Weeks", sessionMinutes = 14),
                SkillStage(3, "Transition Negatives & Banded Muscle-up", "Practice fast elbow-over-bar wrist turnover smoothly.", "3x4 smooth bilateral transitions", "Never chicken-wing one arm first.", "", "MUSCLE_UP", "SIDE", durationEstimate = "4-8 Weeks", sessionMinutes = 14),
                SkillStage(4, "Strict Bar / Ring Muscle-up", "Pull, transition cleanly, and press out to top support.", "3x3 strict reps", "Control the descent back down.", "", "MUSCLE_UP", "SIDE", durationEstimate = "6-12 Weeks", sessionMinutes = 15)
            )
            "planche" in s -> listOf(
                SkillStage(0, "Wrist Prep & Scapular Protraction", "Condition straight-arm tendons and hollow protraction.", "3x15 scapular push-ups", "Warm up wrists thoroughly.", "", "WRIST_PREP", "SIDE", durationEstimate = "4-6 Weeks", sessionMinutes = 10),
                SkillStage(1, "Planche Lean Holds", "Hands turned out 45°, lean shoulders steadily ahead of wrists.", "4x25s leans", "Keep elbows 100% locked.", "", "PLANCHE_LEAN", "SIDE", durationEstimate = "8-12 Weeks", sessionMinutes = 12),
                SkillStage(2, "Pseudo Planche Push-ups", "Press while maintaining forward shoulder lean.", "4x8 clean reps", "Do not rock shoulders back.", "", "PLANCHE_LEAN", "SIDE", durationEstimate = "10-16 Weeks", sessionMinutes = 15),
                SkillStage(3, "Tuck & Advanced Tuck Planche", "Lift knees off floor on parallettes with flat protracted back.", "5x12s holds", "Rest 48h between heavy sessions.", "", "PLANCHE_LEAN", "SIDE", durationEstimate = "4-9 Months", sessionMinutes = 15),
                SkillStage(4, "Straddle & Full Planche", "Extend legs straight backward maintaining horizontal alignment.", "4x8s holds", "Use Live Side Camera to verify hip height.", "", "PLANCHE_LEAN", "SIDE", durationEstimate = "12-24+ Months", sessionMinutes = 18)
            )
            "front lever" in s -> listOf(
                SkillStage(0, "Scapular Pulls & Hollow Body Hold", "Synchronize lat depression with posterior pelvic tilt.", "3x35s hollow hold & 3x10 scap pulls", "Keep ribs knitted down.", "", "HOLLOW_HOLD", "SIDE", durationEstimate = "3-5 Weeks", sessionMinutes = 10),
                SkillStage(1, "Strict Pull-ups & Skin the Cat", "Build pulling base and inverted shoulder control.", "10 strict pull-ups", "Control inverted transitions.", "", "PULL_UP", "SIDE", durationEstimate = "6-10 Weeks", sessionMinutes = 14),
                SkillStage(2, "Tuck Front Lever Hold", "Suspend horizontal back with knees tightly tucked and arms straight.", "4x20s holds", "Never bend elbows.", "", "FRONT_LEVER", "SIDE", durationEstimate = "8-14 Weeks", sessionMinutes = 14),
                SkillStage(3, "Adv Tuck & Single-Leg Front Lever", "Open hip angle and extend one leg straight horizontally.", "4x12s/side", "Keep hips level with shoulders.", "", "FRONT_LEVER", "SIDE", durationEstimate = "4-8 Months", sessionMinutes = 15),
                SkillStage(4, "Straddle & Full Front Lever", "Full horizontal straight-arm hold with pointed toes.", "4x8s holds", "Stop if elbow tendon pain appears.", "", "FRONT_LEVER", "SIDE", durationEstimate = "6-12 Months", sessionMinutes = 16)
            )
            "back lever" in s -> listOf(
                SkillStage(0, "German Hang Conditioning", "Gently stretch anterior shoulders and biceps tendons safely.", "3x20s controlled hangs", "Exit via feet if shoulder pinches.", "", "BACK_LEVER", "SIDE", durationEstimate = "4-6 Weeks", sessionMinutes = 10),
                SkillStage(1, "Skin the Cat Smooth Reps", "Rotate cleanly through inverted tuck into German Hang and return.", "3x5 slow reps", "Keep rings close to hips.", "", "BACK_LEVER", "SIDE", durationEstimate = "4-8 Weeks", sessionMinutes = 12),
                SkillStage(2, "Tuck Back Lever", "Lower from inverted hang to horizontal tucked position.", "4x15s holds", "Brace core and glutes.", "", "BACK_LEVER", "SIDE", durationEstimate = "6-12 Weeks", sessionMinutes = 12),
                SkillStage(3, "Straddle & Full Back Lever", "Extend legs horizontally face-down with straight elbows.", "4x10s holds", "Avoid overarching lower back.", "", "BACK_LEVER", "SIDE", durationEstimate = "3-6 Months", sessionMinutes = 14)
            )
            "human flag" in s -> listOf(
                SkillStage(0, "Side Plank & Overhead Scapular Strength", "Build lateral core endurance and bottom-arm push stability.", "3x45s side planks/side", "Train both left and right equally.", "", "SIDE_PLANK", "FRONT", durationEstimate = "4-6 Weeks", sessionMinutes = 10),
                SkillStage(1, "Vertical Pole Chamber Hold", "Hold body angled steeply with straight arms pressing/pulling.", "4x15s/side", "Lock bottom elbow completely.", "", "HUMAN_FLAG", "FRONT", durationEstimate = "8-14 Weeks", sessionMinutes = 14),
                SkillStage(2, "Tuck & Straddle Human Flag", "Hold horizontal torso with tucked or straddled legs.", "4x10s/side", "Avoid twisting ribcage.", "", "HUMAN_FLAG", "FRONT", durationEstimate = "4-8 Months", sessionMinutes = 15),
                SkillStage(3, "Full Human Flag", "Full straight horizontal flag hold on vertical pole.", "3x8s/side", "Step down smoothly.", "", "HUMAN_FLAG", "FRONT", durationEstimate = "6-12 Months", sessionMinutes = 16)
            )
            "l-sit" in s || "v-sit" in s -> listOf(
                SkillStage(0, "Seated Pike Compression & Support Hold", "Strengthen hip flexors and scapular depression on parallettes.", "3x30s support & 3x15 leg lifts", "Keep knees locked straight.", "", "L_SIT", "SIDE", durationEstimate = "2-3 Weeks", sessionMinutes = 8),
                SkillStage(1, "Tuck & Single-Leg L-Sit", "Lift hips and alternate extending one straight leg.", "4x20s holds", "Push shoulders down away from ears.", "", "L_SIT", "SIDE", durationEstimate = "2-4 Weeks", sessionMinutes = 10),
                SkillStage(2, "Full Floor / Parallette L-Sit", "Hold both legs horizontal at 90° to torso.", "4x20s holds", "Keep toes pointed forward.", "", "L_SIT", "SIDE", durationEstimate = "3-6 Weeks", sessionMinutes = 10),
                SkillStage(3, "Tuck to Full V-Sit", "Lift legs higher past 45° toward chest compression.", "4x10s holds", "Pair with daily hamstring stretching.", "", "L_SIT", "SIDE", durationEstimate = "6-12 Weeks", sessionMinutes = 12)
            )
            "dragon flag" in s -> listOf(
                SkillStage(0, "Hollow Body Hold & Reverse Crunch", "Master posterior pelvic tilt and lower-back control.", "3x40s hollow hold", "Keep lower back pressed down.", "", "HOLLOW_HOLD", "SIDE", durationEstimate = "3-4 Weeks", sessionMinutes = 8),
                SkillStage(1, "Tuck Dragon Flag", "Lower tucked body cleanly pivoting from upper shoulders.", "3x8 reps", "Never place weight on neck.", "", "DRAGON_FLAG", "SIDE", durationEstimate = "4-6 Weeks", sessionMinutes = 10),
                SkillStage(2, "Single-Leg & Straddle Dragon Flag", "Extend leverage slowly with rigid hip line.", "3x6 reps", "Do not bend at hips.", "", "DRAGON_FLAG", "SIDE", durationEstimate = "6-10 Weeks", sessionMinutes = 12),
                SkillStage(3, "Full Dragon Flag", "Slow 4-second negative and full concentric lift.", "3x5 reps", "Keep upper back anchored.", "", "DRAGON_FLAG", "SIDE", durationEstimate = "8-14 Weeks", sessionMinutes = 12)
            )
            "pistol" in s -> listOf(
                SkillStage(0, "Ankle Dorsiflexion & Bodyweight Squats", "Build deep knee travel and balanced squat depth.", "3x15 full-depth squats", "Keep heels planted.", "", "SQUAT", "FRONT", durationEstimate = "2-4 Weeks", sessionMinutes = 10),
                SkillStage(1, "Bulgarian Split Squats & Box Pistols", "Train unilateral leg strength sitting softly to a box.", "3x10/leg", "Keep knee tracking over toes.", "", "LUNGE", "FRONT", durationEstimate = "3-6 Weeks", sessionMinutes = 12),
                SkillStage(2, "Counterbalance & Assisted Pistol Squats", "Full depth single-leg squat with light wall/pole touch.", "3x6/leg", "Control the bottom pause.", "", "PISTOL_SQUAT", "FRONT", durationEstimate = "4-6 Weeks", sessionMinutes = 12),
                SkillStage(3, "Full Unassisted Pistol Squat", "Smooth full-range pistol squat on both legs.", "3x6/leg", "Train weakest leg first.", "", "PISTOL_SQUAT", "FRONT", durationEstimate = "4-8 Weeks", sessionMinutes = 12)
            )
            "one-arm push" in s || "one arm push" in s -> listOf(
                SkillStage(0, "Standard & Diamond Push-ups", "Build strong bilateral pressing and triceps lockout.", "3x15 clean reps", "Keep torso rigid.", "", "PUSH_UP", "SIDE", durationEstimate = "4-6 Weeks", sessionMinutes = 10),
                SkillStage(1, "Archer & Typewriter Push-ups", "Shift load predominantly onto one arm at a time.", "3x8/side", "Keep assisting arm straight.", "", "PUSH_UP", "FRONT", durationEstimate = "6-10 Weeks", sessionMinutes = 12),
                SkillStage(2, "Elevated One-Arm Push-up", "Practice one-arm pressing with hand elevated on a bench.", "3x6/side", "Square shoulders to floor.", "", "PUSH_UP", "FRONT", durationEstimate = "6-10 Weeks", sessionMinutes = 12),
                SkillStage(3, "Full Floor One-Arm Push-up", "Strict floor one-arm push-up with wide anti-rotation stance.", "3x4/side", "Avoid torso twisting.", "", "PUSH_UP", "FRONT", durationEstimate = "8-16 Weeks", sessionMinutes = 14)
            )
            else -> listOf(
                SkillStage(0, "Joint Preparation & Mobility", "Prepare wrists, shoulders, hips, and core for $skill.", "2x30s joint prep", "Stay completely pain-free.", "", "WRIST_PREP", "SIDE", durationEstimate = "2 Weeks", sessionMinutes = 8),
                SkillStage(1, "Foundational Strength Base", "Build baseline control matching your ${level.title} starting point.", "3x10 clean foundation reps", "Maintain steady breathing.", "", "PUSH_UP", "SIDE", durationEstimate = "3-4 Weeks", sessionMinutes = 10),
                SkillStage(2, "Progressive Scaled Drill", "Practice assisted or tempo variations of $skill.", "3x6-8 controlled reps", "Stop before form breaks.", "", "PLANK", "SIDE", durationEstimate = "4-6 Weeks", sessionMinutes = 12),
                SkillStage(3, "Full $skill Mastery", "Perform full unassisted $skill with verified posture.", "3x5 reps or 20s hold", "Verify form using Live Camera.", "", "HANDSTAND", "SIDE", durationEstimate = "4-8 Weeks", sessionMinutes = 14)
            )
        }
    }
}
