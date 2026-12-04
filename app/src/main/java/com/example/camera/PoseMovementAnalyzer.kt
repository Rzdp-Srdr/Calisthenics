package com.example.camera

import android.graphics.PointF
import com.google.mlkit.vision.pose.Pose
import com.google.mlkit.vision.pose.PoseLandmark
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.min

enum class RepPhase { READY, DESCENDING, PEAK, COMPLETED }

data class TrackedJoint(
    val type: Int,
    val normX: Float, // 0..1 in display space
    val normY: Float, // 0..1 in display space
    val confidence: Float
)

data class PoseTrackingSnapshot(
    val joints: Map<Int, TrackedJoint> = emptyMap(),
    val trackingConfidencePct: Int = 0,
    val feedbackMessage: String = "Step into frame to begin tracking",
    val isAlertFeedback: Boolean = false,
    val fallDetected: Boolean = false,
    val countingPaused: Boolean = true,
    val totalReps: Int = 0,
    val correctReps: Int = 0,
    val incompleteReps: Int = 0,
    val holdSeconds: Int = 0,
    val primaryAngleDeg: Int? = null,
    val currentPhase: RepPhase = RepPhase.READY
)

class PoseMovementAnalyzer(
    private val animProfile: String,
    private val expectedAngle: String, // SIDE, FRONT, ANGLE_45
    private val requiredLandmarks: String // FULL_BODY, UPPER_BODY, LOWER_BODY, CORE_TORSO
) {
    private var totalReps = 0
    private var correctReps = 0
    private var incompleteReps = 0
    private var holdAccumulatorMs = 0L
    private var lastFrameMs = System.currentTimeMillis()

    private var phase = RepPhase.READY
    private var reachedPeakInAttempt = false
    private var enteredMovementPhase = false
    private var postureCleanDuringAttempt = true

    private var prevShoulderMidY: Float? = null
    private var movementStartedAtMs: Long = 0L
    private var lastFallTriggerMs: Long = 0L

    fun resetCounts() {
        totalReps = 0
        correctReps = 0
        incompleteReps = 0
        holdAccumulatorMs = 0L
        phase = RepPhase.READY
        reachedPeakInAttempt = false
        enteredMovementPhase = false
        postureCleanDuringAttempt = true
        prevShoulderMidY = null
        movementStartedAtMs = 0L
    }

    fun addManualRep() {
        totalReps++
        correctReps++
    }

    fun analyze(
        pose: Pose,
        imageWidth: Int,
        imageHeight: Int,
        isFrontCamera: Boolean,
        avgLuminance: Double
    ): PoseTrackingSnapshot {
        val now = System.currentTimeMillis()
        val dtMs = (now - lastFrameMs).coerceIn(0L, 500L)
        lastFrameMs = now

        val allLandmarks = pose.allPoseLandmarks
        if (allLandmarks.isEmpty()) {
            return buildPausedSnapshot(
                joints = emptyMap(),
                confidencePct = 0,
                feedback = if (avgLuminance < 38.0) {
                    "Please improve the lighting so I can track your movements."
                } else {
                    "Body tracking lost. Please return to the camera frame."
                },
                isAlert = true
            )
        }

        val w = imageWidth.coerceAtLeast(1).toFloat()
        val h = imageHeight.coerceAtLeast(1).toFloat()

        val jointMap = HashMap<Int, TrackedJoint>(allLandmarks.size)
        for (lm in allLandmarks) {
            var nx = (lm.position.x / w)
            val ny = (lm.position.y / h)
            if (isFrontCamera) {
                nx = 1f - nx
            }
            jointMap[lm.landmarkType] = TrackedJoint(
                type = lm.landmarkType,
                normX = nx,
                normY = ny,
                confidence = lm.inFrameLikelihood
            )
        }

        if (avgLuminance < 36.0) {
            val avgConf = (jointMap.values.map { it.confidence }.average() * 100).toInt().coerceIn(0, 100)
            return buildPausedSnapshot(
                joints = jointMap,
                confidencePct = avgConf,
                feedback = "Please improve the lighting so I can track your movements.",
                isAlert = true
            )
        }

        val visibleCore = listOf(
            PoseLandmark.LEFT_SHOULDER,
            PoseLandmark.RIGHT_SHOULDER,
            PoseLandmark.LEFT_HIP,
            PoseLandmark.RIGHT_HIP
        ).mapNotNull { jointMap[it] }.filter { it.confidence >= 0.45f }

        val overallConf = (jointMap.values.filter { it.confidence > 0.1f }
            .map { it.confidence }.average().takeIf { !it.isNaN() } ?: 0.0)
        val confPct = (overallConf * 100).toInt().coerceIn(0, 100)

        if (visibleCore.size < 2 || confPct < 38) {
            return buildPausedSnapshot(
                joints = jointMap,
                confidencePct = confPct,
                feedback = "Body tracking lost. Please return to the camera frame.",
                isAlert = true
            )
        }

        fun isOutOfFrame(j: TrackedJoint?): Boolean {
            if (j == null) return true
            return j.normX < 0.02f || j.normX > 0.98f || j.normY < 0.02f || j.normY > 0.98f
        }

        fun isReliable(type: Int): Boolean {
            val j = jointMap[type] ?: return false
            return j.confidence >= 0.52f && !isOutOfFrame(j)
        }

        val hasLeftWrist = isReliable(PoseLandmark.LEFT_WRIST)
        val hasRightWrist = isReliable(PoseLandmark.RIGHT_WRIST)
        val hasAnyWrist = hasLeftWrist || hasRightWrist

        val hasLeftAnkle = isReliable(PoseLandmark.LEFT_ANKLE)
        val hasRightAnkle = isReliable(PoseLandmark.RIGHT_ANKLE)
        val hasLeftKnee = isReliable(PoseLandmark.LEFT_KNEE)
        val hasRightKnee = isReliable(PoseLandmark.RIGHT_KNEE)
        val hasLowerBody = (hasLeftKnee || hasRightKnee) && (hasLeftAnkle || hasRightAnkle)

        val leftWristJoint = jointMap[PoseLandmark.LEFT_WRIST]
        val rightWristJoint = jointMap[PoseLandmark.RIGHT_WRIST]
        val leftAnkleJoint = jointMap[PoseLandmark.LEFT_ANKLE]
        val rightAnkleJoint = jointMap[PoseLandmark.RIGHT_ANKLE]

        if (requiredLandmarks != "LOWER_BODY" && !hasAnyWrist) {
            if (isOutOfFrame(leftWristJoint) && isOutOfFrame(rightWristJoint)) {
                return buildPausedSnapshot(
                    joints = jointMap,
                    confidencePct = confPct,
                    feedback = "I cannot see your hand. Please move your camera so your hand is visible.",
                    isAlert = true
                )
            }
        }

        if ((requiredLandmarks == "FULL_BODY" || requiredLandmarks == "LOWER_BODY") && !hasLowerBody) {
            if (isOutOfFrame(leftAnkleJoint) && isOutOfFrame(rightAnkleJoint)) {
                return buildPausedSnapshot(
                    joints = jointMap,
                    confidencePct = confPct,
                    feedback = "I cannot see your leg. Please adjust your camera.",
                    isAlert = true
                )
            } else {
                return buildPausedSnapshot(
                    joints = jointMap,
                    confidencePct = confPct,
                    feedback = "Your full body is not visible. Please adjust your camera position.",
                    isAlert = true
                )
            }
        }

        val reliableList = jointMap.values.filter { it.confidence >= 0.5f }
        if (reliableList.size >= 6) {
            val minY = reliableList.minOf { it.normY }
            val maxY = reliableList.maxOf { it.normY }
            val minX = reliableList.minOf { it.normX }
            val maxX = reliableList.maxOf { it.normX }
            val spanY = maxY - minY
            val lSh = jointMap[PoseLandmark.LEFT_SHOULDER]
            val rSh = jointMap[PoseLandmark.RIGHT_SHOULDER]
            val shoulderSpanX = if (lSh != null && rSh != null) abs(lSh.normX - rSh.normX) else 0f

            if (spanY > 0.93f || shoulderSpanX > 0.62f || (maxX - minX) > 0.94f) {
                return buildPausedSnapshot(
                    joints = jointMap,
                    confidencePct = confPct,
                    feedback = "Move away from the camera.",
                    isAlert = true
                )
            }

            if (expectedAngle == "SIDE" && lSh != null && rSh != null && lSh.confidence > 0.55f && rSh.confidence > 0.55f) {
                val torsoHeight = run {
                    val hip = jointMap[PoseLandmark.LEFT_HIP] ?: jointMap[PoseLandmark.RIGHT_HIP]
                    if (hip != null) abs(hip.normY - lSh.normY).coerceAtLeast(0.05f) else 0.25f
                }
                val isStandingSquatOrPlankFacingCamera = shoulderSpanX > 0.26f && torsoHeight > 0.22f
                if (isStandingSquatOrPlankFacingCamera) {
                    return buildPausedSnapshot(
                        joints = jointMap,
                        confidencePct = confPct,
                        feedback = "Please position your camera from the side.",
                        isAlert = true
                    )
                }
            } else if (expectedAngle == "FRONT" && lSh != null && rSh != null) {
                if (shoulderSpanX < 0.08f && spanY > 0.45f) {
                    return buildPausedSnapshot(
                        joints = jointMap,
                        confidencePct = confPct,
                        feedback = "Please place your camera at a suitable angle for this exercise.",
                        isAlert = true
                    )
                }
            }
        }

        // Fall / sudden drop detection
        val lSh = jointMap[PoseLandmark.LEFT_SHOULDER]
        val rSh = jointMap[PoseLandmark.RIGHT_SHOULDER]
        val shoulderMidY = when {
            lSh != null && rSh != null -> (lSh.normY + rSh.normY) / 2f
            lSh != null -> lSh.normY
            rSh != null -> rSh.normY
            else -> null
        }

        var suddenCollapse = false
        if (shoulderMidY != null) {
            val prev = prevShoulderMidY
            if (prev != null && (shoulderMidY - prev) > 0.16f && shoulderMidY > 0.72f) {
                suddenCollapse = true
            }
            prevShoulderMidY = shoulderMidY
        }

        val stalledMidRep = enteredMovementPhase && movementStartedAtMs > 0L && (now - movementStartedAtMs) > 4500L
        val fallNow = (suddenCollapse || stalledMidRep) && (now - lastFallTriggerMs > 4500L)
        if (fallNow) {
            lastFallTriggerMs = now
        }

        val result = evaluateExerciseBiomechanics(jointMap, confPct, dtMs, now)
        return if (fallNow) {
            result.copy(
                fallDetected = true,
                isAlertFeedback = true,
                feedbackMessage = "Get up! Get up! Once more — 1, 2, 3 — get up again!"
            )
        } else {
            result
        }
    }

    private fun evaluateExerciseBiomechanics(
        joints: Map<Int, TrackedJoint>,
        confPct: Int,
        dtMs: Long,
        nowMs: Long
    ): PoseTrackingSnapshot {
        val elbowAngle = bestSideAngle(
            joints,
            Triple(PoseLandmark.LEFT_SHOULDER, PoseLandmark.LEFT_ELBOW, PoseLandmark.LEFT_WRIST),
            Triple(PoseLandmark.RIGHT_SHOULDER, PoseLandmark.RIGHT_ELBOW, PoseLandmark.RIGHT_WRIST)
        )
        val kneeAngle = bestSideAngle(
            joints,
            Triple(PoseLandmark.LEFT_HIP, PoseLandmark.LEFT_KNEE, PoseLandmark.LEFT_ANKLE),
            Triple(PoseLandmark.RIGHT_HIP, PoseLandmark.RIGHT_KNEE, PoseLandmark.RIGHT_ANKLE)
        )
        val torsoLineAngle = bestSideAngle(
            joints,
            Triple(PoseLandmark.LEFT_SHOULDER, PoseLandmark.LEFT_HIP, PoseLandmark.LEFT_ANKLE),
            Triple(PoseLandmark.RIGHT_SHOULDER, PoseLandmark.RIGHT_HIP, PoseLandmark.RIGHT_ANKLE)
        )

        val isHoldExercise = animProfile in setOf(
            "PLANK", "SIDE_PLANK", "HOLLOW_HOLD", "HANDSTAND", "FROG_STAND",
            "L_SIT", "PLANCHE_LEAN", "FRONT_LEVER", "BACK_LEVER", "HUMAN_FLAG"
        )

        if (isHoldExercise) {
            val aligned = when (animProfile) {
                "PLANK", "SIDE_PLANK", "HANDSTAND", "FRONT_LEVER", "BACK_LEVER", "PLANCHE_LEAN" ->
                    (torsoLineAngle ?: 175f) >= 145f
                else -> true
            }
            if (aligned) {
                holdAccumulatorMs += dtMs
            }
            val holdSecs = (holdAccumulatorMs / 1000L).toInt()
            val msg = if (aligned) {
                "Great alignment! Hold steady (${holdSecs}s)"
            } else {
                "Keep your hips aligned — avoid sagging or piking."
            }
            return PoseTrackingSnapshot(
                joints = joints,
                trackingConfidencePct = confPct,
                feedbackMessage = msg,
                isAlertFeedback = !aligned,
                countingPaused = false,
                totalReps = totalReps,
                correctReps = correctReps,
                incompleteReps = incompleteReps,
                holdSeconds = holdSecs,
                primaryAngleDeg = torsoLineAngle?.toInt(),
                currentPhase = phase
            )
        }

        val isLowerBodyRep = animProfile in setOf("SQUAT", "PISTOL_SQUAT", "LUNGE", "GLUTE_BRIDGE", "CALF_RAISE")
        val isPullRep = animProfile in setOf("PULL_UP", "ROW", "MUSCLE_UP")

        val primaryAngle = if (isLowerBodyRep) kneeAngle else elbowAngle
        if (primaryAngle == null) {
            return buildPausedSnapshot(
                joints = joints,
                confidencePct = confPct,
                feedback = "Hold steady — detecting target joint angles.",
                isAlert = false
            )
        }

        val angleInt = primaryAngle.toInt()
        var feedback = "Track clean full range of motion"
        var alert = false

        if (isLowerBodyRep) {
            if (animProfile == "GLUTE_BRIDGE") {
                val hipAngle = torsoLineAngle ?: primaryAngle
                when (phase) {
                    RepPhase.READY -> {
                        if (hipAngle > 135f) {
                            phase = RepPhase.DESCENDING
                            enteredMovementPhase = true
                            movementStartedAtMs = nowMs
                            feedback = "Driving hips upward..."
                        } else {
                            feedback = "Drive through heels to lift hips"
                        }
                    }
                    RepPhase.DESCENDING -> {
                        if (hipAngle >= 162f) {
                            phase = RepPhase.PEAK
                            reachedPeakInAttempt = true
                            feedback = "Squeeze glutes at the top!"
                        } else if (hipAngle < 120f && enteredMovementPhase) {
                            totalReps++
                            incompleteReps++
                            resetAttempt()
                            feedback = "Incomplete rep — lift hips to full bridge."
                            alert = true
                        }
                    }
                    RepPhase.PEAK, RepPhase.COMPLETED -> {
                        if (hipAngle < 128f) {
                            totalReps++
                            correctReps++
                            resetAttempt()
                            feedback = "Great bridge rep! ($correctReps correct)"
                        }
                    }
                }
            } else {
                when (phase) {
                    RepPhase.READY -> {
                        if (primaryAngle < 145f) {
                            phase = RepPhase.DESCENDING
                            enteredMovementPhase = true
                            movementStartedAtMs = nowMs
                            reachedPeakInAttempt = false
                            feedback = "Lowering smoothly — aim below parallel"
                        } else {
                            feedback = "Ready — begin your descent"
                        }
                    }
                    RepPhase.DESCENDING -> {
                        if (primaryAngle <= 104f) {
                            phase = RepPhase.PEAK
                            reachedPeakInAttempt = true
                            feedback = "Good depth! Drive back up"
                        } else if (primaryAngle > 158f && enteredMovementPhase) {
                            totalReps++
                            incompleteReps++
                            resetAttempt()
                            feedback = "Incomplete repetition — squat deeper next rep."
                            alert = true
                        } else {
                            feedback = "Keep descending (${angleInt}°)"
                        }
                    }
                    RepPhase.PEAK, RepPhase.COMPLETED -> {
                        if (primaryAngle >= 156f) {
                            totalReps++
                            correctReps++
                            resetAttempt()
                            feedback = "Clean rep counted! ($correctReps)"
                        } else {
                            feedback = "Stand all the way up to lock out"
                        }
                    }
                }
            }
        } else {
            val torsoOk = if (animProfile in setOf("PUSH_UP", "INCLINE_PUSH_UP")) {
                (torsoLineAngle ?: 175f) >= 140f
            } else true

            if (!torsoOk) {
                postureCleanDuringAttempt = false
            }

            when (phase) {
                RepPhase.READY -> {
                    if (primaryAngle < 142f) {
                        phase = RepPhase.DESCENDING
                        enteredMovementPhase = true
                        movementStartedAtMs = nowMs
                        reachedPeakInAttempt = false
                        postureCleanDuringAttempt = torsoOk
                        feedback = if (isPullRep) "Pulling upward cleanly..." else "Lowering chest with control..."
                    } else {
                        feedback = if (torsoOk) "Ready — full range of motion" else "Brace core — keep hips straight!"
                        alert = !torsoOk
                    }
                }
                RepPhase.DESCENDING -> {
                    if (primaryAngle <= 98f) {
                        phase = RepPhase.PEAK
                        reachedPeakInAttempt = true
                        feedback = if (isPullRep) "Top peak reached! Lower slowly" else "Great depth! Press to full lockout"
                    } else if (primaryAngle >= 156f && enteredMovementPhase) {
                        totalReps++
                        incompleteReps++
                        resetAttempt()
                        feedback = "Incomplete rep — reach full depth before returning."
                        alert = true
                    } else if (!torsoOk) {
                        feedback = "Keep your body straight — hips are sagging!"
                        alert = true
                    } else {
                        feedback = "Keep going (${angleInt}°)"
                    }
                }
                RepPhase.PEAK, RepPhase.COMPLETED -> {
                    if (primaryAngle >= 154f) {
                        totalReps++
                        if (postureCleanDuringAttempt) {
                            correctReps++
                            feedback = "Rep $correctReps counted! Great form."
                        } else {
                            incompleteReps++
                            feedback = "Rep incomplete due to hip sag — brace core!"
                            alert = true
                        }
                        resetAttempt()
                    } else {
                        feedback = if (isPullRep) "Lower to full arm extension" else "Press all the way to lockout"
                    }
                }
            }
        }

        return PoseTrackingSnapshot(
            joints = joints,
            trackingConfidencePct = confPct,
            feedbackMessage = feedback,
            isAlertFeedback = alert,
            countingPaused = false,
            totalReps = totalReps,
            correctReps = correctReps,
            incompleteReps = incompleteReps,
            holdSeconds = (holdAccumulatorMs / 1000L).toInt(),
            primaryAngleDeg = angleInt,
            currentPhase = phase
        )
    }

    private fun resetAttempt() {
        phase = RepPhase.READY
        enteredMovementPhase = false
        reachedPeakInAttempt = false
        postureCleanDuringAttempt = true
        movementStartedAtMs = 0L
    }

    private fun buildPausedSnapshot(
        joints: Map<Int, TrackedJoint>,
        confidencePct: Int,
        feedback: String,
        isAlert: Boolean
    ) = PoseTrackingSnapshot(
        joints = joints,
        trackingConfidencePct = confidencePct,
        feedbackMessage = feedback,
        isAlertFeedback = isAlert,
        countingPaused = true,
        totalReps = totalReps,
        correctReps = correctReps,
        incompleteReps = incompleteReps,
        holdSeconds = (holdAccumulatorMs / 1000L).toInt(),
        primaryAngleDeg = null,
        currentPhase = phase
    )

    private fun bestSideAngle(
        joints: Map<Int, TrackedJoint>,
        left: Triple<Int, Int, Int>,
        right: Triple<Int, Int, Int>
    ): Float? {
        val l1 = joints[left.first]
        val l2 = joints[left.second]
        val l3 = joints[left.third]
        val r1 = joints[right.first]
        val r2 = joints[right.second]
        val r3 = joints[right.third]

        val leftScore = if (l1 != null && l2 != null && l3 != null) min(l1.confidence, min(l2.confidence, l3.confidence)) else 0f
        val rightScore = if (r1 != null && r2 != null && r3 != null) min(r1.confidence, min(r2.confidence, r3.confidence)) else 0f

        val chosen = if (leftScore >= rightScore && leftScore >= 0.48f) {
            Triple(l1!!, l2!!, l3!!)
        } else if (rightScore >= 0.48f) {
            Triple(r1!!, r2!!, r3!!)
        } else {
            return null
        }

        return calculateAngle(
            PointF(chosen.first.normX, chosen.first.normY),
            PointF(chosen.second.normX, chosen.second.normY),
            PointF(chosen.third.normX, chosen.third.normY)
        )
    }

    private fun calculateAngle(a: PointF, b: PointF, c: PointF): Float {
        val radians = atan2((c.y - b.y).toDouble(), (c.x - b.x).toDouble()) -
            atan2((a.y - b.y).toDouble(), (a.x - b.x).toDouble())
        var deg = abs(Math.toDegrees(radians)).toFloat()
        if (deg > 180f) deg = 360f - deg
        return deg
    }
}
