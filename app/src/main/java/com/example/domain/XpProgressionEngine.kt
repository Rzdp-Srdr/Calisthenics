package com.example.domain

import com.example.data.local.ExerciseEntity
import com.example.data.local.SkillProgressEntity
import com.example.data.local.WorkoutLogEntity
import com.example.data.remote.CalisthenicsLevel
import com.example.data.remote.UserProfileDoc
import kotlin.math.abs

data class LevelGateCheck(
    val isAboveUserLevel: Boolean,
    val userLevel: CalisthenicsLevel,
    val targetLevel: CalisthenicsLevel,
    val currentXp: Long,
    val requiredXp: Long,
    val xpRemaining: Long
)

data class ComebackRecapData(
    val athleteName: String,
    val awayDurationLabel: String,
    val totalWorkouts: Int,
    val totalReps: Long,
    val currentXp: Long,
    val streakDays: Long,
    val unlockedSkills: List<String>,
    val highlightClips: List<String>
)

data class AvatarOption(
    val id: String,
    val label: String,
    val glyph: String
)

object XpProgressionEngine {
    const val ADMIN_UID_CODE = "RAJ02347"
    const val ADMIN_USERNAME_LOWER = "raj02347"

    const val INACTIVITY_RECAP_THRESHOLD_MS = 28L * 24L * 60L * 60L * 1000L

    val PRESET_AVATARS = listOf(
        AvatarOption("spark", "Titan", "⚡"),
        AvatarOption("phoenix", "Phoenix", "🔥"),
        AvatarOption("wolf", "Wolf", "🐺"),
        AvatarOption("eagle", "Falcon", "🦅"),
        AvatarOption("shield", "Vanguard", "🛡️"),
        AvatarOption("crown", "Champion", "🏆")
    )

    val RESERVED_USERNAMES = setOf(
        "admin",
        "administrator",
        "calisthenics",
        "ai_coach",
        "moderator"
    )

    fun isExactAdminUsername(raw: String): Boolean =
        normalizeUsernameLower(raw) == ADMIN_USERNAME_LOWER

    fun generateShortUid(userId: String, grantExactAdminUid: Boolean = false): String {
        if (grantExactAdminUid) {
            return ADMIN_UID_CODE
        }
        val cleanHash = abs(userId.hashCode())
        val digits = (10000 + (cleanHash % 90000)).toString()
        val prefix = userId.filter { it.isLetter() }.uppercase().take(3).padEnd(3, 'X')
        val candidate = "$prefix$digits"
        return if (candidate == ADMIN_UID_CODE) "CLX90234" else candidate
    }

    fun normalizeUsernameLower(raw: String): String =
        raw.trim().removePrefix("@").lowercase().replace(Regex("[^a-z0-9_]"), "")

    fun formatUsernameHandle(raw: String): String {
        val clean = normalizeUsernameLower(raw)
        return if (clean.isBlank()) "" else "@$clean"
    }

    fun generateRandomUsernameCandidate(seedName: String = ""): String {
        val adjectives = listOf("iron", "zen", "swift", "solar", "apex", "pulse", "nova", "titan", "aura", "core")
        val stem = normalizeUsernameLower(seedName).take(8).ifBlank { adjectives.random() }
        val num = (1000..9999).random()
        val candidate = "${stem}_${num}".take(20)
        return if (candidate in RESERVED_USERNAMES) "athlete_$num" else candidate
    }

    fun requiredXpForLevel(level: CalisthenicsLevel): Long = when (level) {
        CalisthenicsLevel.COMPLETE_BEGINNER -> 0L
        CalisthenicsLevel.BEGINNER -> 0L
        CalisthenicsLevel.INTERMEDIATE -> 500L
        CalisthenicsLevel.ADVANCED -> 1500L
    }

    fun nextLevelInfo(currentLevel: CalisthenicsLevel, currentXp: Long): Pair<CalisthenicsLevel?, Long> = when (currentLevel) {
        CalisthenicsLevel.COMPLETE_BEGINNER, CalisthenicsLevel.BEGINNER ->
            CalisthenicsLevel.INTERMEDIATE to (500L - currentXp).coerceAtLeast(0L)
        CalisthenicsLevel.INTERMEDIATE ->
            CalisthenicsLevel.ADVANCED to (1500L - currentXp).coerceAtLeast(0L)
        CalisthenicsLevel.ADVANCED -> null to 0L
    }

    fun checkExerciseLevelGate(
        userLevelRaw: String,
        userXp: Long,
        exerciseDifficulty: String
    ): LevelGateCheck {
        val userLvl = CalisthenicsLevel.fromId(userLevelRaw)
        val targetLvl = when (exerciseDifficulty.lowercase()) {
            "advanced" -> CalisthenicsLevel.ADVANCED
            "intermediate" -> CalisthenicsLevel.INTERMEDIATE
            else -> CalisthenicsLevel.BEGINNER
        }
        val rankUser = levelRank(userLvl)
        val rankTarget = levelRank(targetLvl)
        val reqXp = requiredXpForLevel(targetLvl)
        val remaining = (reqXp - userXp).coerceAtLeast(0L)
        val blocked = rankUser < rankTarget && remaining > 0L
        return LevelGateCheck(
            isAboveUserLevel = blocked,
            userLevel = userLvl,
            targetLevel = targetLvl,
            currentXp = userXp,
            requiredXp = reqXp,
            xpRemaining = remaining
        )
    }

    private fun levelRank(lvl: CalisthenicsLevel): Int = when (lvl) {
        CalisthenicsLevel.COMPLETE_BEGINNER, CalisthenicsLevel.BEGINNER -> 1
        CalisthenicsLevel.INTERMEDIATE -> 2
        CalisthenicsLevel.ADVANCED -> 3
    }

    fun estimateDurationMinutes(ex: ExerciseEntity): Int = when {
        ex.difficulty.equals("Advanced", ignoreCase = true) -> 16
        ex.difficulty.equals("Intermediate", ignoreCase = true) -> 12
        ex.isWarmUp -> 5
        ex.exerciseType.equals("HOLD", ignoreCase = true) -> 8
        else -> 9
    }

    fun formatExerciseDuration(ex: ExerciseEntity): String {
        val mins = estimateDurationMinutes(ex)
        return "$mins–${mins + 3} min"
    }

    fun estimateBeginnerDuration(ex: ExerciseEntity): String {
        val baseMins = estimateDurationMinutes(ex)
        return "~$baseMins-${baseMins + 4} min for Beginners (form prep + rest)"
    }

    fun xpForWorkout(
        correctReps: Int,
        cameraVerified: Boolean,
        streakDays: Long,
        wonMultiplayer: Boolean = false
    ): Long {
        val base = 25L
        val repPoints = (correctReps.coerceAtLeast(1) * 3L).coerceAtMost(150L)
        val cameraBonus = if (cameraVerified) 25L else 0L
        val streakBonus = (streakDays.coerceAtLeast(0L) * 10L).coerceAtMost(100L)
        val arenaBonus = if (wonMultiplayer) 75L else 0L
        return base + repPoints + cameraBonus + streakBonus + arenaBonus
    }

    fun shouldShowComebackRecap(lastActiveEpochMs: Long, nowMs: Long = System.currentTimeMillis()): Boolean {
        if (lastActiveEpochMs <= 0L) return false
        return (nowMs - lastActiveEpochMs) >= INACTIVITY_RECAP_THRESHOLD_MS
    }

    fun buildComebackRecap(
        profile: UserProfileDoc,
        workouts: List<WorkoutLogEntity>,
        skills: List<SkillProgressEntity>,
        nowMs: Long = System.currentTimeMillis()
    ): ComebackRecapData {
        val awayMs = if (profile.lastActiveEpochMs > 0L) (nowMs - profile.lastActiveEpochMs).coerceAtLeast(0L) else 0L
        val daysAway = (awayMs / (24L * 60L * 60L * 1000L)).toInt()
        val awayLabel = when {
            daysAway >= 360 -> "${daysAway / 365} year${if (daysAway / 365 > 1) "s" else ""} away"
            daysAway >= 28 -> {
                val months = (daysAway / 30).coerceAtLeast(1)
                "$months month${if (months > 1) "s" else ""} away"
            }
            daysAway >= 1 -> "$daysAway day${if (daysAway > 1) "s" else ""} away"
            else -> "Your Calisthenics Journey"
        }

        val totalReps = workouts.sumOf { it.correctReps.toLong() }
        val unlocked = skills.filter { it.completionPercent >= 25 || it.currentStageIndex > 0 }
            .map { "${it.skillName} (${it.completionPercent}%)" }
            .ifEmpty {
                profile.unlockedSkillsCsv.split(",").map { it.trim() }.filter { it.isNotBlank() }
            }

        val clips = buildList {
            val topWorkout = workouts.maxByOrNull { it.correctReps }
            if (topWorkout != null) {
                add("Best Form Moment: ${topWorkout.correctReps} clean ${topWorkout.exerciseName} reps on ${topWorkout.dateIso}")
            }
            val camSessions = workouts.count { it.cameraVerified }
            if (camSessions > 0) {
                add("AI Camera Coach verified $camSessions live form sessions")
            }
            if (profile.streakDays > 0L) {
                add("Streak Peak: ${profile.streakDays}-day training streak • ${profile.xp} Total XP")
            }
            if (unlocked.isNotEmpty()) {
                add("Unlocked Skill Milestones: ${unlocked.joinToString(", ")}")
            }
            if (isEmpty()) {
                add("Ready for your comeback set with Coach Arjun — let's earn +50 XP today!")
            }
        }

        return ComebackRecapData(
            athleteName = profile.nickname.ifBlank { "Athlete" },
            awayDurationLabel = awayLabel,
            totalWorkouts = workouts.size,
            totalReps = totalReps,
            currentXp = profile.xp,
            streakDays = profile.streakDays,
            unlockedSkills = unlocked,
            highlightClips = clips
        )
    }
}
