package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.domain.XpProgressionEngine
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.random.Random

class ArenaRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    fun observeLeaderboard(
        tierFilter: String?,
        weeklyOnly: Boolean
    ): Flow<List<PublicProfileDoc>> = flow {
        if (auth.currentUser == null) {
            emit(emptyList())
            return@flow
        }
        val orderField = if (weeklyOnly) "weeklyXp" else "xp"
        val query = db.collection("publicProfiles")
            .orderBy(orderField, Query.Direction.DESCENDING)
            .limit(100)
        emitAll(
            query.snapshots()
                .map { snap ->
                    val all = snap.toObjects(
                        PublicProfileDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                    if (tierFilter.isNullOrBlank() || tierFilter == "ALL") {
                        all
                    } else {
                        all.filter {
                            if (tierFilter == CalisthenicsLevel.BEGINNER.id) {
                                it.level == CalisthenicsLevel.BEGINNER.id ||
                                    it.level == CalisthenicsLevel.COMPLETE_BEGINNER.id
                            } else {
                                it.level == tierFilter
                            }
                        }
                    }
                }
                .catch { e ->
                    if (e is CancellationException) throw e
                    emit(emptyList())
                }
        )
    }

    suspend fun fetchAdminClaimOwnerUid(): String? {
        if (auth.currentUser == null) return null
        return try {
            val snap = db.collection("adminClaim").document("primary").get().await()
            if (snap.exists()) snap.getString("adminUid") else null
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    suspend fun claimAdminPrimaryIfAvailable(): Result<Boolean> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Google Sign-In required."))
        if (user.email.isNullOrBlank() || !user.isEmailVerified) {
            return Result.failure(IllegalStateException("Verified Google account required."))
        }
        return try {
            val ref = db.collection("adminClaim").document("primary")
            val snap = ref.get().await()
            if (snap.exists()) {
                return Result.success(snap.getString("adminUid") == user.uid)
            }
            ref.set(
                mapOf(
                    "adminUid" to user.uid,
                    "claimedUsername" to XpProgressionEngine.ADMIN_USERNAME_LOWER,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(true)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun checkUsernameAvailability(
        rawUsername: String,
        currentUid: String
    ): Result<Boolean> {
        val lower = XpProgressionEngine.normalizeUsernameLower(rawUsername)
        if (lower.length < 3 || lower.length > 24) return Result.success(false)
        val user = auth.currentUser

        if (lower == XpProgressionEngine.ADMIN_USERNAME_LOWER) {
            // Only authenticated Google users with verified email can claim RAJ02347, and only if unclaimed or already owned by them
            val hasVerifiedGoogleEmail = user != null && !user.email.isNullOrBlank() && user.isEmailVerified
            if (!hasVerifiedGoogleEmail) return Result.success(false)
            return try {
                val claimSnap = db.collection("adminClaim").document("primary").get().await()
                if (claimSnap.exists()) {
                    return Result.success(claimSnap.getString("adminUid") == currentUid)
                }
                val unameSnap = db.collection("usernames").document(lower).get().await()
                val available = !unameSnap.exists() || unameSnap.getString("userId") == currentUid
                Result.success(available)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
        if (lower in XpProgressionEngine.RESERVED_USERNAMES) {
            return Result.success(false)
        }
        if (user == null) {
            // Name-Only local validation falls back cleanly to reserved/local check
            return Result.success(true)
        }
        return try {
            val snap = db.collection("usernames").document(lower).get().await()
            val available = !snap.exists() || snap.getString("userId") == currentUid
            Result.success(available)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun claimUsername(
        rawUsername: String,
        shortUid: String
    ): Result<Unit> {
        val user = auth.currentUser ?: return Result.success(Unit)
        val lower = XpProgressionEngine.normalizeUsernameLower(rawUsername)
        if (lower.length < 3 || lower.length > 24) {
            return Result.failure(IllegalArgumentException("Username must be 3 to 24 letters, numbers, or underscores."))
        }
        return try {
            val ref = db.collection("usernames").document(lower)
            val snap = ref.get().await()
            if (snap.exists() && snap.getString("userId") != user.uid) {
                return Result.failure(IllegalStateException("Username @$lower is already taken."))
            }
            if (!snap.exists()) {
                ref.set(
                    mapOf(
                        "userId" to user.uid,
                        "username" to "@$lower",
                        "shortUid" to shortUid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun searchUsers(query: String): Result<List<PublicProfileDoc>> {
        if (auth.currentUser == null) return Result.success(emptyList())
        val trimmed = query.trim()
        if (trimmed.isBlank()) return Result.success(emptyList())
        return try {
            val uidUpper = trimmed.uppercase()
            val unameLower = XpProgressionEngine.normalizeUsernameLower(trimmed)
            val snap = db.collection("publicProfiles")
                .limit(120)
                .get()
                .await()
            val all = snap.toObjects(
                PublicProfileDoc::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )
            val matches = all.filter { p ->
                p.shortUid.equals(uidUpper, ignoreCase = true) ||
                    p.shortUid.contains(uidUpper, ignoreCase = true) ||
                    (unameLower.isNotBlank() && p.usernameLower.contains(unameLower, ignoreCase = true)) ||
                    p.nickname.contains(trimmed, ignoreCase = true)
            }.sortedByDescending {
                it.shortUid.equals(uidUpper, ignoreCase = true) || it.usernameLower == unameLower
            }
            Result.success(matches)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun observeIncomingFriendRequests(uid: String): Flow<List<FriendRequestDoc>> = flow {
        if (auth.currentUser == null || uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("friendRequests")
                .whereEqualTo("toUid", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        FriendRequestDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAtClientMs }
                }
                .catch { e ->
                    if (e is CancellationException) throw e
                    emit(emptyList())
                }
        )
    }

    fun observeOutgoingFriendRequests(uid: String): Flow<List<FriendRequestDoc>> = flow {
        if (auth.currentUser == null || uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("friendRequests")
                .whereEqualTo("fromUid", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        FriendRequestDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAtClientMs }
                }
                .catch { e ->
                    if (e is CancellationException) throw e
                    emit(emptyList())
                }
        )
    }

    suspend fun sendFriendRequest(
        fromProfile: UserProfileDoc,
        toUser: PublicProfileDoc,
        note: String = "Let's train together!"
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Google Sign-In required."))
        if (toUser.userId == uid) return Result.failure(IllegalArgumentException("Cannot add yourself."))
        return try {
            val reqId = "${uid}_${toUser.userId}"
            val ref = db.collection("friendRequests").document(reqId)
            val snap = ref.get().await()
            val nowMs = System.currentTimeMillis()
            if (snap.exists()) {
                ref.update(
                    mapOf(
                        "status" to "PENDING",
                        "note" to note.take(200),
                        "updatedAtClientMs" to nowMs,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "fromUid" to uid,
                        "fromName" to fromProfile.nickname.ifBlank { "Athlete" }.take(40),
                        "fromUsername" to fromProfile.username.take(32),
                        "fromShortUid" to fromProfile.shortUid.take(24),
                        "fromPhotoUrl" to fromProfile.photoUrl.take(512),
                        "toUid" to toUser.userId,
                        "toName" to toUser.nickname.ifBlank { "Athlete" }.take(40),
                        "toUsername" to toUser.username.take(32),
                        "toShortUid" to toUser.shortUid.take(24),
                        "status" to "PENDING",
                        "note" to note.take(200),
                        "updatedAtClientMs" to nowMs,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun respondFriendRequest(requestId: String, accept: Boolean): Result<Unit> {
        if (auth.currentUser == null) return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val status = if (accept) "ACCEPTED" else "DECLINED"
            db.collection("friendRequests").document(requestId).update(
                mapOf(
                    "status" to status,
                    "updatedAtClientMs" to System.currentTimeMillis(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun observeFollowers(targetUid: String): Flow<List<FollowDoc>> = flow {
        if (auth.currentUser == null || targetUid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("follows")
                .whereEqualTo("targetUid", targetUid)
                .snapshots()
                .map { it.toObjects(FollowDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { e ->
                    if (e is CancellationException) throw e
                    emit(emptyList())
                }
        )
    }

    fun observeFollowing(followerUid: String): Flow<List<FollowDoc>> = flow {
        if (auth.currentUser == null || followerUid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("follows")
                .whereEqualTo("followerUid", followerUid)
                .snapshots()
                .map { it.toObjects(FollowDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { e ->
                    if (e is CancellationException) throw e
                    emit(emptyList())
                }
        )
    }

    suspend fun toggleFollow(
        myProfile: UserProfileDoc,
        targetUser: PublicProfileDoc,
        currentlyFollowing: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Google Sign-In required."))
        if (targetUser.userId == uid) return Result.success(Unit)
        return try {
            val followId = "${uid}_${targetUser.userId}"
            val ref = db.collection("follows").document(followId)
            if (currentlyFollowing) {
                ref.delete().await()
            } else {
                ref.set(
                    mapOf(
                        "followerUid" to uid,
                        "followerName" to myProfile.nickname.ifBlank { "Athlete" }.take(40),
                        "followerUsername" to myProfile.username.take(32),
                        "targetUid" to targetUser.userId,
                        "targetName" to targetUser.nickname.ifBlank { "Athlete" }.take(40),
                        "targetUsername" to targetUser.username.take(32),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun generateRoomCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return (1..6).map { chars[Random.nextInt(chars.length)] }.joinToString("")
    }

    suspend fun createChallengeRoom(
        host: UserProfileDoc,
        tier: String,
        exerciseId: String,
        exerciseName: String,
        targetReps: Int,
        aiMatch: Boolean = false,
        customCode: String? = null
    ): Result<ChallengeRoomDoc> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Google Sign-In required."))
        return try {
            val code = customCode?.uppercase()?.filter { it.isLetterOrDigit() }?.take(12)?.ifBlank { generateRoomCode() }
                ?: generateRoomCode()
            val nowMs = System.currentTimeMillis()
            val status = if (aiMatch) "JOINED" else "WAITING"
            val guestName = if (aiMatch) "Coach Arjun (AI Rival)" else ""
            val guestUid = if (aiMatch) "AI_RIVAL_BOT" else ""
            val guestUser = if (aiMatch) "@coach_arjun_ai" else ""
            val map = mapOf(
                "roomCode" to code,
                "hostUid" to uid,
                "hostName" to host.nickname.ifBlank { "Athlete" }.take(40),
                "hostUsername" to host.username.take(32),
                "hostPhotoUrl" to host.photoUrl.take(512),
                "hostReps" to 0L,
                "guestUid" to guestUid,
                "guestName" to guestName,
                "guestUsername" to guestUser,
                "guestPhotoUrl" to "",
                "guestReps" to 0L,
                "tier" to tier,
                "exerciseId" to exerciseId,
                "exerciseName" to exerciseName,
                "targetReps" to targetReps.coerceIn(1, 200),
                "status" to status,
                "aiMatch" to aiMatch,
                "updatedAtClientMs" to nowMs,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("challengeRooms").document(code).set(map).await()
            Result.success(
                ChallengeRoomDoc(
                    id = code,
                    roomCode = code,
                    hostUid = uid,
                    hostName = host.nickname.ifBlank { "Athlete" },
                    hostUsername = host.username,
                    hostPhotoUrl = host.photoUrl,
                    hostReps = 0L,
                    guestUid = guestUid,
                    guestName = guestName,
                    guestUsername = guestUser,
                    guestReps = 0L,
                    tier = tier,
                    exerciseId = exerciseId,
                    exerciseName = exerciseName,
                    targetReps = targetReps.toLong(),
                    status = status,
                    aiMatch = aiMatch,
                    updatedAtClientMs = nowMs
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun joinChallengeRoom(
        roomCode: String,
        guest: UserProfileDoc
    ): Result<ChallengeRoomDoc> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Google Sign-In required."))
        val cleanCode = roomCode.trim().uppercase().filter { it.isLetterOrDigit() }
        if (cleanCode.length < 4) return Result.failure(IllegalArgumentException("Enter a valid room code."))
        return try {
            val ref = db.collection("challengeRooms").document(cleanCode)
            val snap = ref.get().await()
            if (!snap.exists()) return Result.failure(IllegalStateException("Room $cleanCode not found."))
            val room = snap.toObject(ChallengeRoomDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalStateException("Room unavailable."))
            if (room.hostUid == uid) return Result.success(room)
            if (room.guestUid.isNotBlank() && room.guestUid != uid) {
                return Result.failure(IllegalStateException("Room $cleanCode already has 2 players."))
            }
            val nowMs = System.currentTimeMillis()
            ref.update(
                mapOf(
                    "guestUid" to uid,
                    "guestName" to guest.nickname.ifBlank { "Athlete" }.take(40),
                    "guestUsername" to guest.username.take(32),
                    "guestPhotoUrl" to guest.photoUrl.take(512),
                    "guestReps" to 0L,
                    "status" to "JOINED",
                    "updatedAtClientMs" to nowMs,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(
                room.copy(
                    guestUid = uid,
                    guestName = guest.nickname.ifBlank { "Athlete" },
                    guestUsername = guest.username,
                    guestPhotoUrl = guest.photoUrl,
                    status = "JOINED",
                    updatedAtClientMs = nowMs
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun findOrCreateQuickMatch(
        user: UserProfileDoc,
        tier: String,
        exerciseId: String,
        exerciseName: String,
        targetReps: Int
    ): Result<ChallengeRoomDoc> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Google Sign-In required."))
        return try {
            val snap = db.collection("challengeRooms")
                .whereEqualTo("status", "WAITING")
                .whereEqualTo("tier", tier)
                .limit(20)
                .get()
                .await()
            val candidate = snap.toObjects(
                ChallengeRoomDoc::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ).firstOrNull {
                it.hostUid != uid &&
                    it.guestUid.isBlank() &&
                    (System.currentTimeMillis() - it.updatedAtClientMs) < 10 * 60 * 1000L
            }
            if (candidate != null) {
                joinChallengeRoom(candidate.roomCode, user)
            } else {
                createChallengeRoom(
                    host = user,
                    tier = tier,
                    exerciseId = exerciseId,
                    exerciseName = exerciseName,
                    targetReps = targetReps,
                    aiMatch = false
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun upgradeWaitingRoomToAiRival(roomCode: String): Result<Unit> {
        if (auth.currentUser == null) return Result.failure(IllegalStateException("Not signed in"))
        return try {
            db.collection("challengeRooms").document(roomCode).update(
                mapOf(
                    "guestUid" to "AI_RIVAL_BOT",
                    "guestName" to "Coach Arjun (AI Rival)",
                    "guestUsername" to "@coach_arjun_ai",
                    "guestReps" to 0L,
                    "status" to "JOINED",
                    "aiMatch" to true,
                    "updatedAtClientMs" to System.currentTimeMillis(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun observeRoom(roomCode: String): Flow<ChallengeRoomDoc?> = flow {
        if (auth.currentUser == null || roomCode.isBlank()) {
            emit(null)
            return@flow
        }
        emitAll(
            db.collection("challengeRooms").document(roomCode)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(
                            ChallengeRoomDoc::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { e ->
                    if (e is CancellationException) throw e
                    emit(null)
                }
        )
    }

    suspend fun updateRoomReps(
        roomCode: String,
        isHost: Boolean,
        reps: Int,
        status: String? = null
    ): Result<Unit> {
        if (auth.currentUser == null || roomCode.isBlank()) return Result.success(Unit)
        return try {
            val map = mutableMapOf<String, Any>(
                (if (isHost) "hostReps" else "guestReps") to reps.toLong().coerceAtLeast(0L),
                "updatedAtClientMs" to System.currentTimeMillis(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!status.isNullOrBlank()) {
                map["status"] = status
            }
            db.collection("challengeRooms").document(roomCode).update(map).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun observeMyBanStatus(uid: String): Flow<BanRecordDoc?> = flow {
        if (auth.currentUser == null || uid.isBlank()) {
            emit(null)
            return@flow
        }
        emitAll(
            db.collection("bannedUsers").document(uid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        val rec = snap.toObject(
                            BanRecordDoc::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                        if (rec?.banned == true) rec else null
                    } else null
                }
                .catch { e ->
                    if (e is CancellationException) throw e
                    emit(null)
                }
        )
    }

    fun observeAllUsersForAdmin(): Flow<List<PublicProfileDoc>> = flow {
        if (auth.currentUser == null) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("publicProfiles")
                .orderBy("updatedAtClientMs", Query.Direction.DESCENDING)
                .limit(200)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        PublicProfileDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { e ->
                    if (e is CancellationException) throw e
                    emit(emptyList())
                }
        )
    }

    suspend fun banUser(target: PublicProfileDoc, reason: String): Result<Unit> {
        val adminUid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Admin sign-in required."))
        if (target.userId.isBlank() || target.userId == adminUid) {
            return Result.failure(IllegalArgumentException("Cannot ban your own admin account."))
        }
        return try {
            val cleanReason = reason.trim().ifBlank { "Suspended by Admin" }.take(200)
            val now = System.currentTimeMillis()
            val banRef = db.collection("bannedUsers").document(target.userId)
            val snap = banRef.get().await()
            if (snap.exists()) {
                banRef.update(
                    mapOf(
                        "banned" to true,
                        "reason" to cleanReason,
                        "bannedByUid" to adminUid,
                        "updatedAtClientMs" to now,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                banRef.set(
                    mapOf(
                        "userId" to target.userId,
                        "banned" to true,
                        "reason" to cleanReason,
                        "targetNickname" to target.nickname.take(40),
                        "targetUsername" to target.username.take(32),
                        "bannedByUid" to adminUid,
                        "updatedAtClientMs" to now,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            db.collection("publicProfiles").document(target.userId).update(
                mapOf(
                    "banned" to true,
                    "banReason" to cleanReason,
                    "updatedAtClientMs" to now,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun unbanUser(target: PublicProfileDoc): Result<Unit> {
        val adminUid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Admin sign-in required."))
        if (target.userId.isBlank() || target.userId == adminUid) {
            return Result.failure(IllegalArgumentException("Invalid target user."))
        }
        return try {
            val now = System.currentTimeMillis()
            db.collection("bannedUsers").document(target.userId).delete().await()
            db.collection("publicProfiles").document(target.userId).update(
                mapOf(
                    "banned" to false,
                    "banReason" to "",
                    "updatedAtClientMs" to now,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun submitBugReport(
        profile: UserProfileDoc,
        category: String,
        description: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Google Sign-In required to send bug reports."))
        val cleanDesc = description.trim()
        if (cleanDesc.length < 3) {
            return Result.failure(IllegalArgumentException("Please describe the issue in at least a few words."))
        }
        return try {
            val now = System.currentTimeMillis()
            val reportId = "bug_${now}_${uid.take(8)}".replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
            db.collection("bugReports").document(reportId).set(
                mapOf(
                    "reporterUid" to uid,
                    "reporterName" to profile.nickname.ifBlank { "Athlete" }.take(40),
                    "reporterUsername" to profile.username.take(32),
                    "reporterShortUid" to profile.shortUid.take(24),
                    "category" to category.ifBlank { "App Bug" }.take(40),
                    "description" to cleanDesc.take(1500),
                    "status" to "OPEN",
                    "adminNote" to "",
                    "updatedAtClientMs" to now,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun observeBugReportsForAdmin(): Flow<List<BugReportDoc>> = flow {
        if (auth.currentUser == null) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("bugReports")
                .orderBy("updatedAtClientMs", Query.Direction.DESCENDING)
                .limit(100)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        BugReportDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { e ->
                    if (e is CancellationException) throw e
                    emit(emptyList())
                }
        )
    }

    fun observeMyBugReports(uid: String): Flow<List<BugReportDoc>> = flow {
        if (auth.currentUser == null || uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("bugReports")
                .whereEqualTo("reporterUid", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        BugReportDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAtClientMs }
                }
                .catch { e ->
                    if (e is CancellationException) throw e
                    emit(emptyList())
                }
        )
    }

    suspend fun updateBugStatus(
        reportId: String,
        resolved: Boolean,
        adminNote: String = ""
    ): Result<Unit> {
        if (auth.currentUser == null || reportId.isBlank()) {
            return Result.failure(IllegalStateException("Admin sign-in required."))
        }
        return try {
            db.collection("bugReports").document(reportId).update(
                mapOf(
                    "status" to if (resolved) "RESOLVED" else "OPEN",
                    "adminNote" to adminNote.trim().take(500),
                    "updatedAtClientMs" to System.currentTimeMillis(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
