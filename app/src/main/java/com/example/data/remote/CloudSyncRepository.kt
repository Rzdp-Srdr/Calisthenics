package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.data.local.CalendarDayEntity
import com.example.data.local.DietChartEntity
import com.example.data.local.LifestyleDao
import com.example.data.local.MeditationLogEntity
import com.example.data.local.SkillProgressEntity
import com.example.data.local.SleepLogEntity
import com.example.data.local.StudyLogEntity
import com.example.data.local.WaterLogEntity
import com.example.data.local.WorkoutLogEntity
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class CloudSyncRepository(
    private val db: FirebaseFirestore,
    private val localDao: LifestyleDao,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context, localDao: LifestyleDao) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        localDao
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to sync.")
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    fun observeUserProfile(userId: String): Flow<UserProfileDoc?> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId"
        emitAll(
            userDoc(userId).snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(
                            UserProfileDoc::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveUserProfile(profile: UserProfileDoc): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            check(uid == profile.userId || profile.userId.isBlank()) { "Cross-user write rejected" }
            val verifiedEmail = auth.currentUser?.isEmailVerified == true &&
                !auth.currentUser?.email.isNullOrBlank()
            val claimSnap = db.collection("adminClaim").document("primary").get().await()
            val isVerifiedAdmin = verifiedEmail &&
                claimSnap.exists() &&
                claimSnap.getString("adminUid") == uid

            val resolvedShortUid = when {
                isVerifiedAdmin -> com.example.domain.XpProgressionEngine.ADMIN_UID_CODE
                profile.shortUid.equals(com.example.domain.XpProgressionEngine.ADMIN_UID_CODE, ignoreCase = true) ->
                    com.example.domain.XpProgressionEngine.generateShortUid(uid, false)
                profile.shortUid.isNotBlank() -> profile.shortUid.take(24)
                else -> com.example.domain.XpProgressionEngine.generateShortUid(uid, false)
            }
            val resolvedUsernameLower = com.example.domain.XpProgressionEngine
                .normalizeUsernameLower(profile.usernameLower.ifBlank { profile.username })
                .let { raw ->
                    if (raw == com.example.domain.XpProgressionEngine.ADMIN_USERNAME_LOWER && !isVerifiedAdmin) {
                        "athlete_${resolvedShortUid.lowercase()}"
                    } else raw
                }
            val resolvedUsername = if (resolvedUsernameLower.isNotBlank()) "@$resolvedUsernameLower" else ""
            val resolvedAdminRole = isVerifiedAdmin

            val ref = userDoc(uid)
            val existingSnap = ref.get().await()
            val nowMs = System.currentTimeMillis()
            if (existingSnap.exists()) {
                val remoteUpdatedMs = existingSnap.getLong("updatedAtClientMs") ?: 0L
                if (remoteUpdatedMs > profile.updatedAtClientMs && profile.updatedAtClientMs > 0L) {
                    return Result.success(Unit)
                }
                val updateMap = mapOf(
                    "shortUid" to resolvedShortUid,
                    "nickname" to profile.nickname.take(40),
                    "username" to resolvedUsername.take(32),
                    "usernameLower" to resolvedUsernameLower.take(30),
                    "gender" to profile.gender,
                    "level" to profile.level,
                    "onboardingDone" to profile.onboardingDone,
                    "canPushUp" to profile.canPushUp,
                    "canSquat" to profile.canSquat,
                    "canPullUp" to profile.canPullUp,
                    "canPlank" to profile.canPlank,
                    "practicedHandstand" to profile.practicedHandstand,
                    "priorTraining" to profile.priorTraining,
                    "waterGoalMl" to profile.waterGoalMl.coerceIn(500L, 10000L),
                    "dietPreference" to profile.dietPreference,
                    "allergies" to profile.allergies.take(200),
                    "narrationLang" to profile.narrationLang.take(16),
                    "narrationVoice" to "MALE",
                    "narrationSpeed" to profile.narrationSpeed.coerceIn(0.5, 2.0),
                    "darkThemeEnabled" to profile.darkThemeEnabled,
                    "programStartDateIso" to profile.programStartDateIso.take(20),
                    "programPaused" to profile.programPaused,
                    "xp" to profile.xp.coerceIn(0L, 10_000_000L),
                    "weeklyXp" to profile.weeklyXp.coerceIn(0L, 1_000_000L),
                    "streakDays" to profile.streakDays.coerceIn(0L, 10_000L),
                    "adminRole" to resolvedAdminRole,
                    "photoUrl" to profile.photoUrl.take(512),
                    "avatarId" to profile.avatarId.take(40),
                    "instagramHandle" to profile.instagramHandle.take(80),
                    "facebookHandle" to profile.facebookHandle.take(80),
                    "unlockedSkillsCsv" to profile.unlockedSkillsCsv.take(1000),
                    "equipmentCsv" to profile.equipmentCsv.ifBlank { "NO_EQUIPMENT" }.take(200),
                    "weeklyScheduleJson" to profile.weeklyScheduleJson.take(600),
                    "periodLastStartIso" to profile.periodLastStartIso.take(20),
                    "cycleLengthDays" to profile.cycleLengthDays.coerceIn(20L, 45L),
                    "periodLengthDays" to profile.periodLengthDays.coerceIn(2L, 10L),
                    "sosContactNumber" to profile.sosContactNumber.take(30),
                    "lastActiveEpochMs" to profile.lastActiveEpochMs.coerceAtLeast(0L),
                    "updatedAtClientMs" to nowMs,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.update(updateMap).await()
            } else {
                val createMap = mapOf(
                    "userId" to uid,
                    "shortUid" to resolvedShortUid,
                    "nickname" to profile.nickname.take(40),
                    "username" to resolvedUsername.take(32),
                    "usernameLower" to resolvedUsernameLower.take(30),
                    "gender" to profile.gender,
                    "level" to profile.level,
                    "onboardingDone" to profile.onboardingDone,
                    "canPushUp" to profile.canPushUp,
                    "canSquat" to profile.canSquat,
                    "canPullUp" to profile.canPullUp,
                    "canPlank" to profile.canPlank,
                    "practicedHandstand" to profile.practicedHandstand,
                    "priorTraining" to profile.priorTraining,
                    "waterGoalMl" to profile.waterGoalMl.coerceIn(500L, 10000L),
                    "dietPreference" to profile.dietPreference,
                    "allergies" to profile.allergies.take(200),
                    "narrationLang" to profile.narrationLang.take(16),
                    "narrationVoice" to "MALE",
                    "narrationSpeed" to profile.narrationSpeed.coerceIn(0.5, 2.0),
                    "darkThemeEnabled" to profile.darkThemeEnabled,
                    "programStartDateIso" to profile.programStartDateIso.take(20),
                    "programPaused" to profile.programPaused,
                    "xp" to profile.xp.coerceIn(0L, 10_000_000L),
                    "weeklyXp" to profile.weeklyXp.coerceIn(0L, 1_000_000L),
                    "streakDays" to profile.streakDays.coerceIn(0L, 10_000L),
                    "adminRole" to resolvedAdminRole,
                    "photoUrl" to profile.photoUrl.take(512),
                    "avatarId" to profile.avatarId.take(40),
                    "instagramHandle" to profile.instagramHandle.take(80),
                    "facebookHandle" to profile.facebookHandle.take(80),
                    "unlockedSkillsCsv" to profile.unlockedSkillsCsv.take(1000),
                    "equipmentCsv" to profile.equipmentCsv.ifBlank { "NO_EQUIPMENT" }.take(200),
                    "weeklyScheduleJson" to profile.weeklyScheduleJson.take(600),
                    "periodLastStartIso" to profile.periodLastStartIso.take(20),
                    "cycleLengthDays" to profile.cycleLengthDays.coerceIn(20L, 45L),
                    "periodLengthDays" to profile.periodLengthDays.coerceIn(2L, 10L),
                    "sosContactNumber" to profile.sosContactNumber.take(30),
                    "lastActiveEpochMs" to profile.lastActiveEpochMs.coerceAtLeast(0L),
                    "updatedAtClientMs" to nowMs,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(createMap).await()
            }

            if (profile.onboardingDone && resolvedUsernameLower.isNotBlank()) {
                val pubRef = db.collection("publicProfiles").document(uid)
                val pubSnap = pubRef.get().await()
                if (pubSnap.exists()) {
                    pubRef.update(
                        mapOf(
                            "shortUid" to resolvedShortUid,
                            "nickname" to profile.nickname.ifBlank { "Athlete" }.take(40),
                            "username" to resolvedUsername.take(32),
                            "usernameLower" to resolvedUsernameLower.take(30),
                            "gender" to profile.gender,
                            "level" to profile.level,
                            "xp" to profile.xp.coerceIn(0L, 10_000_000L),
                            "weeklyXp" to profile.weeklyXp.coerceIn(0L, 1_000_000L),
                            "streakDays" to profile.streakDays.coerceIn(0L, 10_000L),
                            "adminRole" to resolvedAdminRole,
                            "photoUrl" to profile.photoUrl.take(512),
                            "avatarId" to profile.avatarId.take(40),
                            "unlockedSkillsCsv" to profile.unlockedSkillsCsv.take(1000),
                            "instagramHandle" to profile.instagramHandle.take(80),
                            "facebookHandle" to profile.facebookHandle.take(80),
                            "updatedAtClientMs" to nowMs,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } else {
                    pubRef.set(
                        mapOf(
                            "userId" to uid,
                            "shortUid" to resolvedShortUid,
                            "nickname" to profile.nickname.ifBlank { "Athlete" }.take(40),
                            "username" to resolvedUsername.take(32),
                            "usernameLower" to resolvedUsernameLower.take(30),
                            "gender" to profile.gender,
                            "level" to profile.level,
                            "xp" to profile.xp.coerceIn(0L, 10_000_000L),
                            "weeklyXp" to profile.weeklyXp.coerceIn(0L, 1_000_000L),
                            "streakDays" to profile.streakDays.coerceIn(0L, 10_000L),
                            "adminRole" to resolvedAdminRole,
                            "banned" to false,
                            "banReason" to "",
                            "photoUrl" to profile.photoUrl.take(512),
                            "avatarId" to profile.avatarId.take(40),
                            "unlockedSkillsCsv" to profile.unlockedSkillsCsv.take(1000),
                            "instagramHandle" to profile.instagramHandle.take(80),
                            "facebookHandle" to profile.facebookHandle.take(80),
                            "updatedAtClientMs" to nowMs,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // Conflict-aware bidirectional sync between Room and Firestore for all subcollections
    suspend fun syncAllForUser(userId: String): Result<Unit> {
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Mismatched user ID" }

            val errors = mutableListOf<String>()
            fun recordFailure(label: String, res: Result<Unit>) {
                res.exceptionOrNull()?.let { err ->
                    errors.add("$label: ${err.localizedMessage ?: err.javaClass.simpleName}")
                }
            }

            // 1. Push any unsynced local records (track failures accurately)
            localDao.getUnsyncedWorkouts(uid).forEach { recordFailure("workout", pushWorkout(it)) }
            localDao.getUnsyncedSleep(uid).forEach { recordFailure("sleep", pushSleep(it)) }
            localDao.getUnsyncedWater(uid).forEach { recordFailure("water", pushWater(it)) }
            localDao.getUnsyncedStudy(uid).forEach { recordFailure("study", pushStudy(it)) }
            localDao.getUnsyncedMeditation(uid).forEach { recordFailure("meditation", pushMeditation(it)) }
            localDao.getUnsyncedSkills(uid).forEach { recordFailure("skill", pushSkill(it)) }
            localDao.getUnsyncedDietCharts(uid).forEach { recordFailure("diet", pushDietChart(it)) }

            val unsyncedDays = localDao.getUnsyncedCalendarDays(uid)
            if (unsyncedDays.isNotEmpty()) {
                recordFailure("calendar", pushCalendarDaysBatch(uid, unsyncedDays))
            }

            // 2. Pull remote collections and merge into Room (conflict-aware: never overwrite newer local!)
            pullWorkouts(uid)
            pullSleep(uid)
            pullWater(uid)
            pullStudy(uid)
            pullMeditation(uid)
            pullSkills(uid)
            pullDietCharts(uid)
            pullCalendarDays(uid)

            if (errors.isNotEmpty()) {
                Result.failure(IllegalStateException(errors.first()))
            } else {
                Result.success(Unit)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "users/$userId")
            Result.failure(e)
        }
    }

    suspend fun pushCalendarDaysBatch(userId: String, days: List<CalendarDayEntity>): Result<Unit> {
        if (days.isEmpty()) return Result.success(Unit)
        val path = "users/$userId/calendarDays"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Refusing cross-user batch write" }
            val existingSnap = userDoc(uid).collection("calendarDays").get().await()
            val remoteById = existingSnap.documents.associateBy { it.id }

            val toMarkSynced = mutableListOf<CalendarDayEntity>()
            val chunks = days.chunked(400)
            for (chunk in chunks) {
                val batch = db.batch()
                var opsInBatch = 0
                for (item in chunk) {
                    if (!item.id.matches(Regex("^[a-zA-Z0-9_\\-]{1,128}$"))) continue
                    val ref = userDoc(uid).collection("calendarDays").document(item.id)
                    val remoteDoc = remoteById[item.id]
                    if (remoteDoc != null && remoteDoc.exists()) {
                        val remoteMs = remoteDoc.getLong("updatedAtClientMs") ?: 0L
                        if (remoteMs > item.updatedAtMs) {
                            toMarkSynced.add(item.copy(syncedToCloud = true))
                            continue
                        }
                        batch.update(
                            ref,
                            mapOf(
                                "status" to item.status,
                                "workoutSummary" to item.workoutSummary.take(200),
                                "updatedAtClientMs" to item.updatedAtMs,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    } else {
                        batch.set(
                            ref,
                            mapOf(
                                "userId" to uid,
                                "dateIso" to item.dateIso,
                                "dayNumber" to item.dayNumber.coerceIn(1, 365),
                                "status" to item.status,
                                "workoutSummary" to item.workoutSummary.take(200),
                                "updatedAtClientMs" to item.updatedAtMs,
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    toMarkSynced.add(item.copy(syncedToCloud = true))
                    opsInBatch++
                }
                if (opsInBatch > 0) {
                    batch.commit().await()
                }
            }
            if (toMarkSynced.isNotEmpty()) {
                localDao.upsertCalendarDays(toMarkSynced)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun pushWorkout(item: WorkoutLogEntity): Result<Unit> = safeSubWrite(
        userId = item.userId,
        collection = "workouts",
        docId = item.id,
        clientUpdatedMs = item.updatedAtMs,
        createMap = mapOf(
            "userId" to item.userId,
            "dateIso" to item.dateIso,
            "exerciseId" to item.exerciseId.take(128),
            "exerciseName" to item.exerciseName.take(160),
            "totalReps" to item.totalReps.coerceIn(0, 10000),
            "correctReps" to item.correctReps.coerceIn(0, 10000),
            "incompleteReps" to item.incompleteReps.coerceIn(0, 10000),
            "setsCompleted" to item.setsCompleted.coerceIn(0, 200),
            "durationSeconds" to item.durationSeconds.coerceIn(0, 86400),
            "cameraVerified" to item.cameraVerified,
            "updatedAtClientMs" to item.updatedAtMs,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ),
        updateMap = mapOf(
            "totalReps" to item.totalReps.coerceIn(0, 10000),
            "correctReps" to item.correctReps.coerceIn(0, 10000),
            "incompleteReps" to item.incompleteReps.coerceIn(0, 10000),
            "setsCompleted" to item.setsCompleted.coerceIn(0, 200),
            "durationSeconds" to item.durationSeconds.coerceIn(0, 86400),
            "cameraVerified" to item.cameraVerified,
            "updatedAtClientMs" to item.updatedAtMs,
            "updatedAt" to FieldValue.serverTimestamp()
        ),
        onSynced = { localDao.upsertWorkout(item.copy(syncedToCloud = true)) }
    )

    suspend fun pushSleep(item: SleepLogEntity): Result<Unit> = safeSubWrite(
        userId = item.userId,
        collection = "sleepLogs",
        docId = item.id,
        clientUpdatedMs = item.updatedAtMs,
        createMap = mapOf(
            "userId" to item.userId,
            "dateIso" to item.dateIso,
            "bedtimeLabel" to item.bedtimeLabel.take(20),
            "wakeTimeLabel" to item.wakeTimeLabel.take(20),
            "durationMinutes" to item.durationMinutes.coerceIn(0, 1440),
            "qualityNote" to item.qualityNote.take(300),
            "updatedAtClientMs" to item.updatedAtMs,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ),
        updateMap = mapOf(
            "bedtimeLabel" to item.bedtimeLabel.take(20),
            "wakeTimeLabel" to item.wakeTimeLabel.take(20),
            "durationMinutes" to item.durationMinutes.coerceIn(0, 1440),
            "qualityNote" to item.qualityNote.take(300),
            "updatedAtClientMs" to item.updatedAtMs,
            "updatedAt" to FieldValue.serverTimestamp()
        ),
        onSynced = { localDao.upsertSleep(item.copy(syncedToCloud = true)) }
    )

    suspend fun pushWater(item: WaterLogEntity): Result<Unit> = safeSubWrite(
        userId = item.userId,
        collection = "waterLogs",
        docId = item.id,
        clientUpdatedMs = item.updatedAtMs,
        createMap = mapOf(
            "userId" to item.userId,
            "dateIso" to item.dateIso,
            "amountMl" to item.amountMl.coerceIn(0, 20000),
            "goalMl" to item.goalMl.coerceIn(500, 10000),
            "entriesCount" to item.entriesCount.coerceIn(0, 200),
            "updatedAtClientMs" to item.updatedAtMs,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ),
        updateMap = mapOf(
            "amountMl" to item.amountMl.coerceIn(0, 20000),
            "goalMl" to item.goalMl.coerceIn(500, 10000),
            "entriesCount" to item.entriesCount.coerceIn(0, 200),
            "updatedAtClientMs" to item.updatedAtMs,
            "updatedAt" to FieldValue.serverTimestamp()
        ),
        onSynced = { localDao.upsertWater(item.copy(syncedToCloud = true)) }
    )

    suspend fun pushStudy(item: StudyLogEntity): Result<Unit> = safeSubWrite(
        userId = item.userId,
        collection = "studyLogs",
        docId = item.id,
        clientUpdatedMs = item.updatedAtMs,
        createMap = mapOf(
            "userId" to item.userId,
            "dateIso" to item.dateIso,
            "durationSeconds" to item.durationSeconds.coerceIn(0, 86400),
            "mode" to item.mode.take(40),
            "completedPomodoros" to item.completedPomodoros.coerceIn(0, 100),
            "updatedAtClientMs" to item.updatedAtMs,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ),
        updateMap = mapOf(
            "durationSeconds" to item.durationSeconds.coerceIn(0, 86400),
            "mode" to item.mode.take(40),
            "completedPomodoros" to item.completedPomodoros.coerceIn(0, 100),
            "updatedAtClientMs" to item.updatedAtMs,
            "updatedAt" to FieldValue.serverTimestamp()
        ),
        onSynced = { localDao.upsertStudy(item.copy(syncedToCloud = true)) }
    )

    suspend fun pushMeditation(item: MeditationLogEntity): Result<Unit> = safeSubWrite(
        userId = item.userId,
        collection = "meditationLogs",
        docId = item.id,
        clientUpdatedMs = item.updatedAtMs,
        createMap = mapOf(
            "userId" to item.userId,
            "dateIso" to item.dateIso,
            "durationSeconds" to item.durationSeconds.coerceIn(0, 7200),
            "breathPattern" to item.breathPattern.take(60),
            "updatedAtClientMs" to item.updatedAtMs,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ),
        updateMap = mapOf(
            "durationSeconds" to item.durationSeconds.coerceIn(0, 7200),
            "breathPattern" to item.breathPattern.take(60),
            "updatedAtClientMs" to item.updatedAtMs,
            "updatedAt" to FieldValue.serverTimestamp()
        ),
        onSynced = { localDao.upsertMeditation(item.copy(syncedToCloud = true)) }
    )

    suspend fun pushSkill(item: SkillProgressEntity): Result<Unit> = safeSubWrite(
        userId = item.userId,
        collection = "skills",
        docId = item.id,
        clientUpdatedMs = item.updatedAtMs,
        createMap = mapOf(
            "userId" to item.userId,
            "skillName" to item.skillName.take(120),
            "startStage" to item.startStage.take(160),
            "currentStageIndex" to item.currentStageIndex.coerceIn(0, 50),
            "totalStages" to item.totalStages.coerceIn(1, 50),
            "stagesJson" to item.stagesJson.take(40000),
            "completionPercent" to item.completionPercent.coerceIn(0, 100),
            "updatedAtClientMs" to item.updatedAtMs,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ),
        updateMap = mapOf(
            "startStage" to item.startStage.take(160),
            "currentStageIndex" to item.currentStageIndex.coerceIn(0, 50),
            "totalStages" to item.totalStages.coerceIn(1, 50),
            "stagesJson" to item.stagesJson.take(40000),
            "completionPercent" to item.completionPercent.coerceIn(0, 100),
            "updatedAtClientMs" to item.updatedAtMs,
            "updatedAt" to FieldValue.serverTimestamp()
        ),
        onSynced = { localDao.upsertSkill(item.copy(syncedToCloud = true)) }
    )

    suspend fun pushDietChart(item: DietChartEntity): Result<Unit> = safeSubWrite(
        userId = item.userId,
        collection = "dietCharts",
        docId = item.id,
        clientUpdatedMs = item.updatedAtMs,
        createMap = mapOf(
            "userId" to item.userId,
            "dateIso" to item.dateIso,
            "preference" to item.preference,
            "allergies" to item.allergies.take(200),
            "mealsJson" to item.mealsJson.take(50000),
            "savedFlag" to item.savedFlag,
            "updatedAtClientMs" to item.updatedAtMs,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ),
        updateMap = mapOf(
            "preference" to item.preference,
            "allergies" to item.allergies.take(200),
            "mealsJson" to item.mealsJson.take(50000),
            "savedFlag" to item.savedFlag,
            "updatedAtClientMs" to item.updatedAtMs,
            "updatedAt" to FieldValue.serverTimestamp()
        ),
        onSynced = { localDao.upsertDietChart(item.copy(syncedToCloud = true)) }
    )

    suspend fun pushCalendarDay(item: CalendarDayEntity): Result<Unit> = safeSubWrite(
        userId = item.userId,
        collection = "calendarDays",
        docId = item.id,
        clientUpdatedMs = item.updatedAtMs,
        createMap = mapOf(
            "userId" to item.userId,
            "dateIso" to item.dateIso,
            "dayNumber" to item.dayNumber.coerceIn(1, 365),
            "status" to item.status,
            "workoutSummary" to item.workoutSummary.take(200),
            "updatedAtClientMs" to item.updatedAtMs,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ),
        updateMap = mapOf(
            "status" to item.status,
            "workoutSummary" to item.workoutSummary.take(200),
            "updatedAtClientMs" to item.updatedAtMs,
            "updatedAt" to FieldValue.serverTimestamp()
        ),
        onSynced = { localDao.upsertCalendarDay(item.copy(syncedToCloud = true)) }
    )

    private suspend fun safeSubWrite(
        userId: String,
        collection: String,
        docId: String,
        clientUpdatedMs: Long,
        createMap: Map<String, Any>,
        updateMap: Map<String, Any>,
        onSynced: suspend () -> Unit
    ): Result<Unit> {
        val path = "users/$userId/$collection/$docId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Refusing cross-user write" }
            require(docId.matches(Regex("^[a-zA-Z0-9_\\-]{1,128}$"))) { "Invalid docId" }
            val ref = userDoc(uid).collection(collection).document(docId)
            val snap = ref.get().await()
            if (snap.exists()) {
                val remoteMs = snap.getLong("updatedAtClientMs") ?: 0L
                if (remoteMs > clientUpdatedMs) {
                    onSynced()
                    return Result.success(Unit)
                }
                ref.update(updateMap).await()
            } else {
                ref.set(createMap).await()
            }
            onSynced()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private suspend fun pullWorkouts(uid: String) {
        val docs = userDoc(uid).collection("workouts").get().await()
            .toObjects(WorkoutLogDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        val entities = docs.map {
            WorkoutLogEntity(
                id = it.id,
                userId = uid,
                dateIso = it.dateIso,
                exerciseId = it.exerciseId,
                exerciseName = it.exerciseName,
                totalReps = it.totalReps.toInt(),
                correctReps = it.correctReps.toInt(),
                incompleteReps = it.incompleteReps.toInt(),
                setsCompleted = it.setsCompleted.toInt(),
                durationSeconds = it.durationSeconds.toInt(),
                cameraVerified = it.cameraVerified,
                updatedAtMs = it.updatedAtClientMs,
                syncedToCloud = true
            )
        }
        if (entities.isNotEmpty()) localDao.upsertWorkouts(entities)
    }

    private suspend fun pullSleep(uid: String) {
        val docs = userDoc(uid).collection("sleepLogs").get().await()
            .toObjects(SleepLogDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        val entities = docs.map {
            SleepLogEntity(
                id = it.id,
                userId = uid,
                dateIso = it.dateIso,
                bedtimeLabel = it.bedtimeLabel,
                wakeTimeLabel = it.wakeTimeLabel,
                durationMinutes = it.durationMinutes.toInt(),
                qualityNote = it.qualityNote,
                updatedAtMs = it.updatedAtClientMs,
                syncedToCloud = true
            )
        }
        if (entities.isNotEmpty()) localDao.upsertSleepLogs(entities)
    }

    private suspend fun pullWater(uid: String) {
        val docs = userDoc(uid).collection("waterLogs").get().await()
            .toObjects(WaterLogDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        val entities = docs.map {
            WaterLogEntity(
                id = it.id,
                userId = uid,
                dateIso = it.dateIso,
                amountMl = it.amountMl.toInt(),
                goalMl = it.goalMl.toInt(),
                entriesCount = it.entriesCount.toInt(),
                updatedAtMs = it.updatedAtClientMs,
                syncedToCloud = true
            )
        }
        if (entities.isNotEmpty()) localDao.upsertWaterLogs(entities)
    }

    private suspend fun pullStudy(uid: String) {
        val docs = userDoc(uid).collection("studyLogs").get().await()
            .toObjects(StudyLogDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        val entities = docs.map {
            StudyLogEntity(
                id = it.id,
                userId = uid,
                dateIso = it.dateIso,
                durationSeconds = it.durationSeconds.toInt(),
                mode = it.mode,
                completedPomodoros = it.completedPomodoros.toInt(),
                updatedAtMs = it.updatedAtClientMs,
                syncedToCloud = true
            )
        }
        if (entities.isNotEmpty()) localDao.upsertStudyLogs(entities)
    }

    private suspend fun pullMeditation(uid: String) {
        val docs = userDoc(uid).collection("meditationLogs").get().await()
            .toObjects(MeditationLogDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        val entities = docs.map {
            MeditationLogEntity(
                id = it.id,
                userId = uid,
                dateIso = it.dateIso,
                durationSeconds = it.durationSeconds.toInt(),
                breathPattern = it.breathPattern,
                updatedAtMs = it.updatedAtClientMs,
                syncedToCloud = true
            )
        }
        if (entities.isNotEmpty()) localDao.upsertMeditationLogs(entities)
    }

    private suspend fun pullSkills(uid: String) {
        val docs = userDoc(uid).collection("skills").get().await()
            .toObjects(SkillProgressDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        val entities = docs.map {
            SkillProgressEntity(
                id = it.id,
                userId = uid,
                skillName = it.skillName,
                startStage = it.startStage,
                currentStageIndex = it.currentStageIndex.toInt(),
                totalStages = it.totalStages.toInt(),
                stagesJson = it.stagesJson,
                completionPercent = it.completionPercent.toInt(),
                updatedAtMs = it.updatedAtClientMs,
                syncedToCloud = true
            )
        }
        if (entities.isNotEmpty()) localDao.upsertSkills(entities)
    }

    private suspend fun pullDietCharts(uid: String) {
        val docs = userDoc(uid).collection("dietCharts").get().await()
            .toObjects(DietChartDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        val entities = docs.map {
            DietChartEntity(
                id = it.id,
                userId = uid,
                dateIso = it.dateIso,
                preference = it.preference,
                allergies = it.allergies,
                mealsJson = it.mealsJson,
                savedFlag = it.savedFlag,
                updatedAtMs = it.updatedAtClientMs,
                syncedToCloud = true
            )
        }
        if (entities.isNotEmpty()) localDao.upsertDietCharts(entities)
    }

    private suspend fun pullCalendarDays(uid: String) {
        val docs = userDoc(uid).collection("calendarDays").get().await()
            .toObjects(CalendarDayDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        val entities = docs.map {
            CalendarDayEntity(
                id = it.id,
                userId = uid,
                dateIso = it.dateIso,
                dayNumber = it.dayNumber.toInt(),
                status = it.status,
                workoutSummary = it.workoutSummary,
                updatedAtMs = it.updatedAtClientMs,
                syncedToCloud = true
            )
        }
        if (entities.isNotEmpty()) localDao.upsertCalendarDays(entities)
    }
}
