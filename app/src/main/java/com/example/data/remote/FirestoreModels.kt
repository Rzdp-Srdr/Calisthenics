package com.example.data.remote

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class CalisthenicsLevel(val id: String, val title: String, val subtitle: String) {
    COMPLETE_BEGINNER("COMPLETE_BEGINNER", "Complete Beginner", "Starting from zero."),
    BEGINNER("BEGINNER", "Beginner", "Knows a few basic exercises."),
    INTERMEDIATE("INTERMEDIATE", "Intermediate", "Can perform several bodyweight movements."),
    ADVANCED("ADVANCED", "Advanced", "Has experience with challenging calisthenics skills.");

    companion object {
        fun fromId(raw: String?): CalisthenicsLevel =
            entries.firstOrNull { it.id == raw } ?: BEGINNER
    }
}

enum class GenderOption(val id: String, val label: String) {
    MALE("MALE", "Male"),
    FEMALE("FEMALE", "Female"),
    OTHER("OTHER", "Other");

    companion object {
        fun fromId(raw: String?): GenderOption =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: MALE
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfileDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val shortUid: String = "",
    val nickname: String = "Athlete",
    val username: String = "",
    val usernameLower: String = "",
    val gender: String = "",
    val level: String = CalisthenicsLevel.BEGINNER.id,
    val onboardingDone: Boolean = false,
    val canPushUp: Boolean = false,
    val canSquat: Boolean = false,
    val canPullUp: Boolean = false,
    val canPlank: Boolean = false,
    val practicedHandstand: Boolean = false,
    val priorTraining: Boolean = false,
    val waterGoalMl: Long = 2500L,
    val dietPreference: String = "VEG",
    val allergies: String = "",
    val narrationLang: String = "en",
    val narrationVoice: String = "MALE",
    val narrationSpeed: Double = 1.0,
    val darkThemeEnabled: Boolean = true,
    val programStartDateIso: String = "",
    val programPaused: Boolean = false,
    val xp: Long = 0L,
    val weeklyXp: Long = 0L,
    val streakDays: Long = 0L,
    val adminRole: Boolean = false,
    val photoUrl: String = "",
    val avatarId: String = "spark",
    val instagramHandle: String = "",
    val facebookHandle: String = "",
    val unlockedSkillsCsv: String = "",
    val equipmentCsv: String = "NO_EQUIPMENT",
    val weeklyScheduleJson: String = "",
    val periodLastStartIso: String = "",
    val cycleLengthDays: Long = 28L,
    val periodLengthDays: Long = 5L,
    val sosContactNumber: String = "",
    val lastActiveEpochMs: Long = 0L,
    val updatedAtClientMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PublicProfileDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val shortUid: String = "",
    val nickname: String = "Athlete",
    val username: String = "",
    val usernameLower: String = "",
    val gender: String = "",
    val level: String = CalisthenicsLevel.BEGINNER.id,
    val xp: Long = 0L,
    val weeklyXp: Long = 0L,
    val streakDays: Long = 0L,
    val adminRole: Boolean = false,
    val banned: Boolean = false,
    val banReason: String = "",
    val photoUrl: String = "",
    val avatarId: String = "spark",
    val unlockedSkillsCsv: String = "",
    val instagramHandle: String = "",
    val facebookHandle: String = "",
    val updatedAtClientMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FriendRequestDoc(
    @DocumentId val id: String = "",
    val fromUid: String = "",
    val fromName: String = "",
    val fromUsername: String = "",
    val fromShortUid: String = "",
    val fromPhotoUrl: String = "",
    val toUid: String = "",
    val toName: String = "",
    val toUsername: String = "",
    val toShortUid: String = "",
    val status: String = "PENDING",
    val note: String = "",
    val updatedAtClientMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FollowDoc(
    @DocumentId val id: String = "",
    val followerUid: String = "",
    val followerName: String = "",
    val followerUsername: String = "",
    val targetUid: String = "",
    val targetName: String = "",
    val targetUsername: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChallengeRoomDoc(
    @DocumentId val id: String = "",
    val roomCode: String = "",
    val hostUid: String = "",
    val hostName: String = "",
    val hostUsername: String = "",
    val hostPhotoUrl: String = "",
    val hostReps: Long = 0L,
    val guestUid: String = "",
    val guestName: String = "",
    val guestUsername: String = "",
    val guestPhotoUrl: String = "",
    val guestReps: Long = 0L,
    val tier: String = CalisthenicsLevel.BEGINNER.id,
    val exerciseId: String = "push_up",
    val exerciseName: String = "Standard Push-up",
    val targetReps: Long = 10L,
    val status: String = "WAITING", // WAITING, JOINED, ACTIVE, FINISHED
    val aiMatch: Boolean = false,
    val updatedAtClientMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WorkoutLogDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateIso: String = "",
    val exerciseId: String = "",
    val exerciseName: String = "",
    val totalReps: Long = 0L,
    val correctReps: Long = 0L,
    val incompleteReps: Long = 0L,
    val setsCompleted: Long = 0L,
    val durationSeconds: Long = 0L,
    val cameraVerified: Boolean = false,
    val updatedAtClientMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SleepLogDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateIso: String = "",
    val bedtimeLabel: String = "22:30",
    val wakeTimeLabel: String = "06:30",
    val durationMinutes: Long = 480L,
    val qualityNote: String = "",
    val updatedAtClientMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WaterLogDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateIso: String = "",
    val amountMl: Long = 0L,
    val goalMl: Long = 2500L,
    val entriesCount: Long = 0L,
    val updatedAtClientMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudyLogDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateIso: String = "",
    val durationSeconds: Long = 0L,
    val mode: String = "Pomodoro 25m",
    val completedPomodoros: Long = 0L,
    val updatedAtClientMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MeditationLogDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateIso: String = "",
    val durationSeconds: Long = 0L,
    val breathPattern: String = "4-4-6 Box Calm",
    val updatedAtClientMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SkillProgressDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val skillName: String = "",
    val startStage: String = "",
    val currentStageIndex: Long = 0L,
    val totalStages: Long = 1L,
    val stagesJson: String = "[]",
    val completionPercent: Long = 0L,
    val updatedAtClientMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DietChartDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateIso: String = "",
    val preference: String = "VEG",
    val allergies: String = "",
    val mealsJson: String = "[]",
    val savedFlag: Boolean = false,
    val updatedAtClientMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CalendarDayDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateIso: String = "",
    val dayNumber: Long = 1L,
    val status: String = "UPCOMING",
    val workoutSummary: String = "",
    val updatedAtClientMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminClaimDoc(
    @DocumentId val id: String = "",
    val adminUid: String = "",
    val claimedUsername: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BanRecordDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val banned: Boolean = false,
    val reason: String = "",
    val targetNickname: String = "",
    val targetUsername: String = "",
    val bannedByUid: String = "",
    val updatedAtClientMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BugReportDoc(
    @DocumentId val id: String = "",
    val reporterUid: String = "",
    val reporterName: String = "",
    val reporterUsername: String = "",
    val reporterShortUid: String = "",
    val category: String = "App Bug",
    val description: String = "",
    val status: String = "OPEN",
    val adminNote: String = "",
    val updatedAtClientMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
