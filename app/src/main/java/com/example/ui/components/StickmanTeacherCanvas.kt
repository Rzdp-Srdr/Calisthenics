package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.SlowMotionVideo
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ChampionGold
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldPulse
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class StickPose(
    val head: Offset,
    val neck: Offset,
    val lShoulder: Offset,
    val rShoulder: Offset,
    val lElbow: Offset,
    val rElbow: Offset,
    val lWrist: Offset,
    val rWrist: Offset,
    val lHip: Offset,
    val rHip: Offset,
    val lKnee: Offset,
    val rKnee: Offset,
    val lAnkle: Offset,
    val rAnkle: Offset,
    val highlightJoints: Set<String> = emptySet(),
    val floorY: Float = 0.85f,
    val barLine: Pair<Offset, Offset>? = null
)

private fun lerpPt(a: Offset, b: Offset, t: Float): Offset =
    Offset(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t)

private fun lerpPose(a: StickPose, b: StickPose, t: Float): StickPose = StickPose(
    head = lerpPt(a.head, b.head, t),
    neck = lerpPt(a.neck, b.neck, t),
    lShoulder = lerpPt(a.lShoulder, b.lShoulder, t),
    rShoulder = lerpPt(a.rShoulder, b.rShoulder, t),
    lElbow = lerpPt(a.lElbow, b.lElbow, t),
    rElbow = lerpPt(a.rElbow, b.rElbow, t),
    lWrist = lerpPt(a.lWrist, b.lWrist, t),
    rWrist = lerpPt(a.rWrist, b.rWrist, t),
    lHip = lerpPt(a.lHip, b.lHip, t),
    rHip = lerpPt(a.rHip, b.rHip, t),
    lKnee = lerpPt(a.lKnee, b.lKnee, t),
    rKnee = lerpPt(a.rKnee, b.rKnee, t),
    lAnkle = lerpPt(a.lAnkle, b.lAnkle, t),
    rAnkle = lerpPt(a.rAnkle, b.rAnkle, t),
    highlightJoints = b.highlightJoints,
    floorY = a.floorY + (b.floorY - a.floorY) * t,
    barLine = b.barLine ?: a.barLine
)

@Composable
fun StickmanTeacherPlayer(
    animProfile: String,
    defaultAngle: String = "SIDE",
    modifier: Modifier = Modifier
) {
    var isPlaying by remember { mutableStateOf(true) }
    var slowMotion by remember { mutableStateOf(false) }
    var viewAngle by remember(defaultAngle) { mutableStateOf(defaultAngle) }
    var showAlignment by remember { mutableStateOf(true) }
    var resetTrigger by remember { mutableStateOf(0) }

    Column(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
        ) {
            StickmanTeacherCanvas(
                animProfile = animProfile,
                isPlaying = isPlaying,
                speedMultiplier = if (slowMotion) 0.45f else 1.0f,
                viewAngle = viewAngle,
                showAlignmentGuides = showAlignment,
                resetKey = resetTrigger,
                modifier = Modifier.fillMaxSize()
            )
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { isPlaying = !isPlaying }) {
                    Icon(
                        if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (isPlaying) "Pause animation" else "Play animation",
                        tint = ElectricCyan
                    )
                }
                IconButton(onClick = {
                    resetTrigger++
                    isPlaying = true
                }) {
                    Icon(Icons.Default.Replay, contentDescription = "Replay animation", tint = Color.White)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(
                    selected = slowMotion,
                    onClick = { slowMotion = !slowMotion },
                    label = { Text(if (slowMotion) "0.5x" else "1.0x", style = MaterialTheme.typography.labelSmall) },
                    leadingIcon = { Icon(Icons.Default.SlowMotionVideo, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
                FilterChip(
                    selected = viewAngle == "FRONT",
                    onClick = { viewAngle = if (viewAngle == "SIDE") "FRONT" else "SIDE" },
                    label = { Text(viewAngle, style = MaterialTheme.typography.labelSmall) }
                )
                FilterChip(
                    selected = showAlignment,
                    onClick = { showAlignment = !showAlignment },
                    label = { Text("Guides", style = MaterialTheme.typography.labelSmall) }
                )
            }
        }
    }
}

@Composable
fun StickmanTeacherCanvas(
    animProfile: String,
    isPlaying: Boolean,
    speedMultiplier: Float,
    viewAngle: String,
    showAlignmentGuides: Boolean,
    resetKey: Int = 0,
    modifier: Modifier = Modifier
) {
    var phase by remember(animProfile, resetKey) { mutableFloatStateOf(0f) }

    LaunchedEffect(isPlaying, speedMultiplier, animProfile, resetKey) {
        if (!isPlaying) return@LaunchedEffect
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastNanos != 0L) {
                    val dtSec = (frameNanos - lastNanos) / 1_000_000_000f
                    phase = (phase + dtSec * 0.55f * speedMultiplier) % 1f
                }
                lastNanos = frameNanos
            }
        }
    }

    val wave = (0.5f - 0.5f * cos(phase * 2f * PI.toFloat()))

    Canvas(modifier = modifier) {
        val pose = buildProceduralPose(animProfile, viewAngle, wave, phase)

        // Floor / Ground line
        val floorPixelY = pose.floorY * size.height
        drawLine(
            color = Color(0xFF283852),
            start = Offset(size.width * 0.08f, floorPixelY),
            end = Offset(size.width * 0.92f, floorPixelY),
            strokeWidth = 3f,
            cap = StrokeCap.Round
        )

        // Pull-up bar / Parallel bar if applicable
        pose.barLine?.let { (b1, b2) ->
            drawLine(
                color = ChampionGold.copy(alpha = 0.85f),
                start = Offset(b1.x * size.width, b1.y * size.height),
                end = Offset(b2.x * size.width, b2.y * size.height),
                strokeWidth = 6f,
                cap = StrokeCap.Round
            )
        }

        // Alignment Guide Line (Shoulder -> Hip -> Ankle axis)
        if (showAlignmentGuides) {
            val shMid = lerpPt(pose.lShoulder, pose.rShoulder, 0.5f)
            val hipMid = lerpPt(pose.lHip, pose.rHip, 0.5f)
            drawLine(
                color = ElectricCyan.copy(alpha = 0.4f),
                start = Offset(shMid.x * size.width, shMid.y * size.height),
                end = Offset(hipMid.x * size.width, hipMid.y * size.height),
                strokeWidth = 3f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
            )
        }

        fun pt(o: Offset) = Offset(o.x * size.width, o.y * size.height)
        fun limb(a: Offset, b: Offset, color: Color = Color.White, width: Float = 7f) {
            drawLine(color = color, start = pt(a), end = pt(b), strokeWidth = width, cap = StrokeCap.Round)
        }

        // Back limbs (slightly dimmed for 3D depth)
        limb(pose.rShoulder, pose.rElbow, Color(0xFFA8B8D0), 6f)
        limb(pose.rElbow, pose.rWrist, Color(0xFFA8B8D0), 6f)
        limb(pose.rHip, pose.rKnee, Color(0xFFA8B8D0), 6.5f)
        limb(pose.rKnee, pose.rAnkle, Color(0xFFA8B8D0), 6.5f)

        // Torso & Neck
        val shMid = lerpPt(pose.lShoulder, pose.rShoulder, 0.5f)
        val hipMid = lerpPt(pose.lHip, pose.rHip, 0.5f)
        limb(pose.lShoulder, pose.rShoulder, Color.White, 6f)
        limb(pose.lHip, pose.rHip, Color.White, 6f)
        limb(shMid, hipMid, Color.White, 8f)
        limb(pose.neck, pose.head, Color.White, 6f)

        // Front limbs (bright white)
        limb(pose.lShoulder, pose.lElbow, Color.White, 7.5f)
        limb(pose.lElbow, pose.lWrist, Color.White, 7.5f)
        limb(pose.lHip, pose.lKnee, Color.White, 8f)
        limb(pose.lKnee, pose.lAnkle, Color.White, 8f)

        // Head
        drawCircle(
            color = Color(0xFF0F1623),
            radius = size.minDimension * 0.075f,
            center = pt(pose.head)
        )
        drawCircle(
            color = Color.White,
            radius = size.minDimension * 0.075f,
            center = pt(pose.head),
            style = Stroke(width = 5f)
        )

        // Joint points + highlighted active muscle joints
        drawJoint(pt(pose.lShoulder), "shoulder" in pose.highlightJoints)
        drawJoint(pt(pose.rShoulder), "shoulder" in pose.highlightJoints)
        drawJoint(pt(pose.lElbow), "elbow" in pose.highlightJoints)
        drawJoint(pt(pose.lWrist), "wrist" in pose.highlightJoints)
        drawJoint(pt(pose.lHip), "hip" in pose.highlightJoints)
        drawJoint(pt(pose.lKnee), "knee" in pose.highlightJoints)
        drawJoint(pt(pose.lAnkle), "ankle" in pose.highlightJoints)
    }
}

private fun DrawScope.drawJoint(center: Offset, highlighted: Boolean) {
    if (highlighted) {
        drawCircle(color = ChampionGold.copy(alpha = 0.35f), radius = 15f, center = center)
        drawCircle(color = ChampionGold, radius = 7.5f, center = center)
    } else {
        drawCircle(color = ElectricCyan, radius = 6.5f, center = center)
    }
}

private fun buildProceduralPose(
    animProfile: String,
    viewAngle: String,
    wave: Float,
    phase: Float
): StickPose {
    if (viewAngle == "FRONT" && animProfile in setOf("SQUAT", "PISTOL_SQUAT", "JUMPING_WARMUP", "PULL_UP", "SHOULDER_PREP", "HUMAN_FLAG")) {
        return when (animProfile) {
            "SQUAT", "PISTOL_SQUAT" -> {
                val drop = wave * 0.16f
                val isPistol = animProfile == "PISTOL_SQUAT"
                StickPose(
                    head = Offset(0.50f, 0.22f + drop),
                    neck = Offset(0.50f, 0.30f + drop),
                    lShoulder = Offset(0.42f, 0.33f + drop),
                    rShoulder = Offset(0.58f, 0.33f + drop),
                    lElbow = Offset(0.36f, 0.42f + drop * 0.5f),
                    rElbow = Offset(0.64f, 0.42f + drop * 0.5f),
                    lWrist = Offset(0.43f, 0.37f + drop * 0.4f),
                    rWrist = Offset(0.57f, 0.37f + drop * 0.4f),
                    lHip = Offset(0.45f, 0.54f + drop),
                    rHip = Offset(0.55f, 0.54f + drop),
                    lKnee = Offset(0.40f - wave * 0.04f, 0.69f + drop * 0.3f),
                    rKnee = if (isPistol) Offset(0.57f, 0.58f + drop * 0.5f) else Offset(0.60f + wave * 0.04f, 0.69f + drop * 0.3f),
                    lAnkle = Offset(0.42f, 0.85f),
                    rAnkle = if (isPistol) Offset(0.64f, 0.63f + drop * 0.3f) else Offset(0.58f, 0.85f),
                    highlightJoints = setOf("knee", "hip")
                )
            }
            "PULL_UP" -> {
                val lift = wave * 0.18f
                StickPose(
                    head = Offset(0.50f, 0.34f - lift),
                    neck = Offset(0.50f, 0.40f - lift),
                    lShoulder = Offset(0.42f, 0.42f - lift),
                    rShoulder = Offset(0.58f, 0.42f - lift),
                    lElbow = Offset(0.38f - wave * 0.05f, 0.30f - lift * 0.2f),
                    rElbow = Offset(0.62f + wave * 0.05f, 0.30f - lift * 0.2f),
                    lWrist = Offset(0.38f, 0.18f),
                    rWrist = Offset(0.62f, 0.18f),
                    lHip = Offset(0.46f, 0.62f - lift),
                    rHip = Offset(0.54f, 0.62f - lift),
                    lKnee = Offset(0.46f, 0.76f - lift),
                    rKnee = Offset(0.54f, 0.76f - lift),
                    lAnkle = Offset(0.46f, 0.89f - lift),
                    rAnkle = Offset(0.54f, 0.89f - lift),
                    highlightJoints = setOf("shoulder", "elbow"),
                    floorY = 0.94f,
                    barLine = Offset(0.24f, 0.18f) to Offset(0.76f, 0.18f)
                )
            }
            "HUMAN_FLAG" -> {
                val sway = wave * 0.05f
                StickPose(
                    head = Offset(0.38f, 0.44f - sway),
                    neck = Offset(0.42f, 0.46f - sway),
                    lShoulder = Offset(0.42f, 0.42f),
                    rShoulder = Offset(0.42f, 0.54f),
                    lElbow = Offset(0.32f, 0.36f),
                    rElbow = Offset(0.32f, 0.56f),
                    lWrist = Offset(0.24f, 0.30f),
                    rWrist = Offset(0.24f, 0.58f),
                    lHip = Offset(0.58f, 0.45f - sway),
                    rHip = Offset(0.58f, 0.52f - sway),
                    lKnee = Offset(0.72f, 0.43f - sway),
                    rKnee = Offset(0.72f, 0.53f - sway),
                    lAnkle = Offset(0.86f, 0.42f - sway),
                    rAnkle = Offset(0.86f, 0.54f - sway),
                    highlightJoints = setOf("shoulder", "hip"),
                    barLine = Offset(0.24f, 0.14f) to Offset(0.24f, 0.85f)
                )
            }
            else -> {
                val lift = wave * 0.20f
                val legOut = wave * 0.11f
                StickPose(
                    head = Offset(0.50f, 0.22f - wave * 0.04f),
                    neck = Offset(0.50f, 0.30f - wave * 0.04f),
                    lShoulder = Offset(0.43f, 0.33f - wave * 0.04f),
                    rShoulder = Offset(0.57f, 0.33f - wave * 0.04f),
                    lElbow = Offset(0.33f, 0.36f - lift),
                    rElbow = Offset(0.67f, 0.36f - lift),
                    lWrist = Offset(0.27f + wave * 0.10f, 0.44f - lift * 1.4f),
                    rWrist = Offset(0.73f - wave * 0.10f, 0.44f - lift * 1.4f),
                    lHip = Offset(0.46f, 0.54f - wave * 0.04f),
                    rHip = Offset(0.54f, 0.54f - wave * 0.04f),
                    lKnee = Offset(0.45f - legOut * 0.6f, 0.69f - wave * 0.03f),
                    rKnee = Offset(0.55f + legOut * 0.6f, 0.69f - wave * 0.03f),
                    lAnkle = Offset(0.45f - legOut, 0.85f - wave * 0.03f),
                    rAnkle = Offset(0.55f + legOut, 0.85f - wave * 0.03f),
                    highlightJoints = setOf("shoulder")
                )
            }
        }
    }

    // SIDE / 3/4 VIEW PROFILES
    return when (animProfile) {
        "PUSH_UP", "INCLINE_PUSH_UP" -> {
            val isIncline = animProfile == "INCLINE_PUSH_UP"
            val top = StickPose(
                head = Offset(0.70f, if (isIncline) 0.33f else 0.49f),
                neck = Offset(0.66f, if (isIncline) 0.38f else 0.54f),
                lShoulder = Offset(0.64f, if (isIncline) 0.40f else 0.56f),
                rShoulder = Offset(0.62f, if (isIncline) 0.41f else 0.57f),
                lElbow = Offset(0.66f, if (isIncline) 0.52f else 0.70f),
                rElbow = Offset(0.64f, if (isIncline) 0.53f else 0.71f),
                lWrist = Offset(0.67f, if (isIncline) 0.64f else 0.84f),
                rWrist = Offset(0.65f, if (isIncline) 0.64f else 0.84f),
                lHip = Offset(0.44f, if (isIncline) 0.56f else 0.66f),
                rHip = Offset(0.43f, if (isIncline) 0.57f else 0.67f),
                lKnee = Offset(0.30f, if (isIncline) 0.70f else 0.76f),
                rKnee = Offset(0.29f, if (isIncline) 0.71f else 0.77f),
                lAnkle = Offset(0.18f, 0.85f),
                rAnkle = Offset(0.17f, 0.85f),
                highlightJoints = setOf("elbow", "shoulder")
            )
            val bottom = top.copy(
                head = Offset(0.71f, if (isIncline) 0.43f else 0.68f),
                neck = Offset(0.67f, if (isIncline) 0.48f else 0.72f),
                lShoulder = Offset(0.65f, if (isIncline) 0.50f else 0.74f),
                rShoulder = Offset(0.63f, if (isIncline) 0.51f else 0.75f),
                lElbow = Offset(0.56f, if (isIncline) 0.56f else 0.72f),
                rElbow = Offset(0.55f, if (isIncline) 0.57f else 0.73f),
                lHip = Offset(0.44f, if (isIncline) 0.63f else 0.77f),
                rHip = Offset(0.43f, if (isIncline) 0.64f else 0.78f),
                lKnee = Offset(0.30f, if (isIncline) 0.74f else 0.81f),
                rKnee = Offset(0.29f, if (isIncline) 0.75f else 0.82f)
            )
            lerpPose(top, bottom, wave)
        }

        "PIKE_PUSH_UP" -> {
            val top = StickPose(
                head = Offset(0.62f, 0.50f),
                neck = Offset(0.60f, 0.44f),
                lShoulder = Offset(0.60f, 0.46f),
                rShoulder = Offset(0.58f, 0.47f),
                lElbow = Offset(0.63f, 0.65f),
                rElbow = Offset(0.61f, 0.66f),
                lWrist = Offset(0.65f, 0.84f),
                rWrist = Offset(0.63f, 0.84f),
                lHip = Offset(0.45f, 0.28f),
                rHip = Offset(0.44f, 0.29f),
                lKnee = Offset(0.34f, 0.56f),
                rKnee = Offset(0.33f, 0.57f),
                lAnkle = Offset(0.24f, 0.85f),
                rAnkle = Offset(0.23f, 0.85f),
                highlightJoints = setOf("shoulder", "elbow")
            )
            val bottom = top.copy(
                head = Offset(0.72f, 0.76f),
                neck = Offset(0.68f, 0.68f),
                lShoulder = Offset(0.66f, 0.64f),
                rShoulder = Offset(0.64f, 0.65f),
                lElbow = Offset(0.56f, 0.70f),
                rElbow = Offset(0.55f, 0.71f),
                lHip = Offset(0.46f, 0.36f),
                rHip = Offset(0.45f, 0.37f)
            )
            lerpPose(top, bottom, wave)
        }

        "SQUAT", "PISTOL_SQUAT" -> {
            val top = StickPose(
                head = Offset(0.50f, 0.20f),
                neck = Offset(0.50f, 0.28f),
                lShoulder = Offset(0.49f, 0.31f),
                rShoulder = Offset(0.51f, 0.31f),
                lElbow = Offset(0.55f, 0.44f),
                rElbow = Offset(0.57f, 0.44f),
                lWrist = Offset(0.62f, 0.44f),
                rWrist = Offset(0.64f, 0.44f),
                lHip = Offset(0.48f, 0.52f),
                rHip = Offset(0.50f, 0.52f),
                lKnee = Offset(0.50f, 0.69f),
                rKnee = Offset(0.51f, 0.69f),
                lAnkle = Offset(0.49f, 0.85f),
                rAnkle = Offset(0.50f, 0.85f),
                highlightJoints = setOf("knee", "hip")
            )
            val isPistol = animProfile == "PISTOL_SQUAT"
            val bottom = top.copy(
                head = Offset(0.47f, 0.42f),
                neck = Offset(0.44f, 0.49f),
                lShoulder = Offset(0.43f, 0.52f),
                rShoulder = Offset(0.45f, 0.52f),
                lElbow = Offset(0.56f, 0.53f),
                rElbow = Offset(0.58f, 0.53f),
                lWrist = Offset(0.68f, 0.52f),
                rWrist = Offset(0.70f, 0.52f),
                lHip = Offset(0.36f, 0.70f),
                rHip = Offset(0.38f, 0.70f),
                lKnee = Offset(0.56f, 0.68f),
                rKnee = if (isPistol) Offset(0.56f, 0.72f) else Offset(0.57f, 0.68f),
                lAnkle = Offset(0.49f, 0.85f),
                rAnkle = if (isPistol) Offset(0.74f, 0.74f) else Offset(0.50f, 0.85f)
            )
            lerpPose(top, bottom, wave)
        }

        "LUNGE" -> {
            val top = StickPose(
                head = Offset(0.50f, 0.22f),
                neck = Offset(0.50f, 0.29f),
                lShoulder = Offset(0.49f, 0.32f),
                rShoulder = Offset(0.51f, 0.32f),
                lElbow = Offset(0.48f, 0.45f),
                rElbow = Offset(0.52f, 0.45f),
                lWrist = Offset(0.52f, 0.54f),
                rWrist = Offset(0.54f, 0.54f),
                lHip = Offset(0.49f, 0.52f),
                rHip = Offset(0.51f, 0.52f),
                lKnee = Offset(0.58f, 0.68f),
                rKnee = Offset(0.38f, 0.68f),
                lAnkle = Offset(0.63f, 0.85f),
                rAnkle = Offset(0.32f, 0.85f),
                highlightJoints = setOf("knee", "hip")
            )
            val bottom = top.copy(
                head = Offset(0.50f, 0.34f),
                neck = Offset(0.50f, 0.41f),
                lShoulder = Offset(0.49f, 0.44f),
                rShoulder = Offset(0.51f, 0.44f),
                lHip = Offset(0.48f, 0.64f),
                rHip = Offset(0.50f, 0.64f),
                lKnee = Offset(0.64f, 0.65f),
                rKnee = Offset(0.42f, 0.81f)
            )
            lerpPose(top, bottom, wave)
        }

        "PLANK", "SIDE_PLANK" -> {
            val breath = sin(phase * 2f * PI.toFloat()) * 0.008f
            StickPose(
                head = Offset(0.73f, 0.64f + breath),
                neck = Offset(0.67f, 0.67f + breath),
                lShoulder = Offset(0.65f, 0.68f + breath),
                rShoulder = Offset(0.63f, 0.69f + breath),
                lElbow = Offset(0.65f, 0.83f),
                rElbow = Offset(0.63f, 0.83f),
                lWrist = Offset(0.73f, 0.84f),
                rWrist = Offset(0.71f, 0.84f),
                lHip = Offset(0.44f, 0.72f + breath),
                rHip = Offset(0.43f, 0.73f + breath),
                lKnee = Offset(0.30f, 0.78f),
                rKnee = Offset(0.29f, 0.79f),
                lAnkle = Offset(0.18f, 0.85f),
                rAnkle = Offset(0.17f, 0.85f),
                highlightJoints = setOf("hip", "shoulder")
            )
        }

        "DEAD_BUG" -> {
            val ext = wave * 0.18f
            StickPose(
                head = Offset(0.24f, 0.76f),
                neck = Offset(0.30f, 0.79f),
                lShoulder = Offset(0.34f, 0.80f),
                rShoulder = Offset(0.36f, 0.80f),
                lElbow = Offset(0.34f - ext * 0.7f, 0.64f + ext * 0.4f),
                rElbow = Offset(0.36f, 0.64f),
                lWrist = Offset(0.34f - ext * 1.1f, 0.50f + ext * 1.2f),
                rWrist = Offset(0.36f, 0.50f),
                lHip = Offset(0.56f, 0.80f),
                rHip = Offset(0.58f, 0.80f),
                lKnee = Offset(0.58f, 0.62f),
                rKnee = Offset(0.60f + ext * 0.5f, 0.62f + ext * 0.4f),
                lAnkle = Offset(0.70f, 0.62f),
                rAnkle = Offset(0.72f + ext * 0.9f, 0.62f + ext * 0.9f),
                highlightJoints = setOf("hip", "shoulder")
            )
        }

        "BIRD_DOG" -> {
            val reach = wave
            StickPose(
                head = Offset(0.68f, 0.52f),
                neck = Offset(0.63f, 0.55f),
                lShoulder = Offset(0.60f, 0.56f),
                rShoulder = Offset(0.58f, 0.57f),
                lElbow = lerpPt(Offset(0.60f, 0.70f), Offset(0.74f, 0.55f), reach),
                rElbow = Offset(0.58f, 0.70f),
                lWrist = lerpPt(Offset(0.60f, 0.84f), Offset(0.86f, 0.55f), reach),
                rWrist = Offset(0.58f, 0.84f),
                lHip = Offset(0.40f, 0.57f),
                rHip = Offset(0.38f, 0.58f),
                lKnee = Offset(0.40f, 0.84f),
                rKnee = lerpPt(Offset(0.38f, 0.84f), Offset(0.24f, 0.58f), reach),
                lAnkle = Offset(0.30f, 0.85f),
                rAnkle = lerpPt(Offset(0.28f, 0.85f), Offset(0.12f, 0.58f), reach),
                highlightJoints = setOf("hip", "shoulder")
            )
        }

        "HOLLOW_HOLD", "DRAGON_FLAG" -> {
            val rock = if (animProfile == "DRAGON_FLAG") wave * 0.25f else sin(phase * 2f * PI.toFloat()) * 0.03f
            StickPose(
                head = Offset(0.24f, 0.74f),
                neck = Offset(0.30f, 0.78f),
                lShoulder = Offset(0.34f, 0.80f),
                rShoulder = Offset(0.36f, 0.80f),
                lElbow = Offset(0.24f, 0.73f),
                rElbow = Offset(0.22f, 0.73f),
                lWrist = Offset(0.16f, 0.70f),
                rWrist = Offset(0.14f, 0.70f),
                lHip = Offset(0.54f, 0.80f - rock * 0.5f),
                rHip = Offset(0.56f, 0.80f - rock * 0.5f),
                lKnee = Offset(0.70f, 0.72f - rock * 0.9f),
                rKnee = Offset(0.71f, 0.72f - rock * 0.9f),
                lAnkle = Offset(0.84f, 0.64f - rock * 1.3f),
                rAnkle = Offset(0.85f, 0.64f - rock * 1.3f),
                highlightJoints = setOf("hip")
            )
        }

        "L_SIT" -> {
            val lift = wave * 0.08f
            StickPose(
                head = Offset(0.46f, 0.42f - lift * 0.3f),
                neck = Offset(0.46f, 0.49f - lift * 0.3f),
                lShoulder = Offset(0.45f, 0.52f - lift * 0.3f),
                rShoulder = Offset(0.47f, 0.52f - lift * 0.3f),
                lElbow = Offset(0.46f, 0.68f),
                rElbow = Offset(0.48f, 0.68f),
                lWrist = Offset(0.47f, 0.84f),
                rWrist = Offset(0.49f, 0.84f),
                lHip = Offset(0.48f, 0.74f - lift * 0.3f),
                rHip = Offset(0.50f, 0.74f - lift * 0.3f),
                lKnee = Offset(0.64f, 0.72f - lift),
                rKnee = Offset(0.65f, 0.72f - lift),
                lAnkle = Offset(0.79f, 0.70f - lift * 1.5f),
                rAnkle = Offset(0.80f, 0.70f - lift * 1.5f),
                highlightJoints = setOf("hip", "shoulder")
            )
        }

        "HANDSTAND", "FROG_STAND" -> {
            val microSway = sin(phase * 2f * PI.toFloat()) * 0.015f
            if (animProfile == "FROG_STAND") {
                StickPose(
                    head = Offset(0.60f, 0.64f),
                    neck = Offset(0.55f, 0.62f),
                    lShoulder = Offset(0.54f, 0.62f),
                    rShoulder = Offset(0.52f, 0.63f),
                    lElbow = Offset(0.53f, 0.73f),
                    rElbow = Offset(0.51f, 0.74f),
                    lWrist = Offset(0.54f, 0.84f),
                    rWrist = Offset(0.52f, 0.84f),
                    lHip = Offset(0.38f, 0.56f),
                    rHip = Offset(0.36f, 0.57f),
                    lKnee = Offset(0.51f, 0.67f),
                    rKnee = Offset(0.49f, 0.68f),
                    lAnkle = Offset(0.35f, 0.70f),
                    rAnkle = Offset(0.33f, 0.71f),
                    highlightJoints = setOf("wrist", "shoulder")
                )
            } else {
                StickPose(
                    head = Offset(0.52f + microSway * 0.2f, 0.74f),
                    neck = Offset(0.50f, 0.71f),
                    lShoulder = Offset(0.49f, 0.69f),
                    rShoulder = Offset(0.51f, 0.69f),
                    lElbow = Offset(0.49f, 0.77f),
                    rElbow = Offset(0.51f, 0.77f),
                    lWrist = Offset(0.49f, 0.85f),
                    rWrist = Offset(0.51f, 0.85f),
                    lHip = Offset(0.49f + microSway, 0.45f),
                    rHip = Offset(0.51f + microSway, 0.45f),
                    lKnee = Offset(0.49f + microSway * 1.2f, 0.29f),
                    rKnee = Offset(0.51f + microSway * 1.2f, 0.29f),
                    lAnkle = Offset(0.49f + microSway * 1.4f, 0.14f),
                    rAnkle = Offset(0.51f + microSway * 1.4f, 0.14f),
                    highlightJoints = setOf("wrist", "shoulder", "hip")
                )
            }
        }

        "PLANCHE_LEAN" -> {
            val lean = wave * 0.08f
            StickPose(
                head = Offset(0.68f + lean, 0.62f),
                neck = Offset(0.63f + lean, 0.65f),
                lShoulder = Offset(0.60f + lean, 0.66f),
                rShoulder = Offset(0.58f + lean, 0.67f),
                lElbow = Offset(0.57f + lean * 0.5f, 0.75f),
                rElbow = Offset(0.55f + lean * 0.5f, 0.76f),
                lWrist = Offset(0.54f, 0.84f),
                rWrist = Offset(0.52f, 0.84f),
                lHip = Offset(0.42f + lean * 0.6f, 0.67f - lean * 0.2f),
                rHip = Offset(0.40f + lean * 0.6f, 0.68f - lean * 0.2f),
                lKnee = Offset(0.28f + lean * 0.5f, 0.69f),
                rKnee = Offset(0.26f + lean * 0.5f, 0.70f),
                lAnkle = Offset(0.16f + lean * 0.4f, 0.72f),
                rAnkle = Offset(0.14f + lean * 0.4f, 0.73f),
                highlightJoints = setOf("shoulder", "wrist")
            )
        }

        "FRONT_LEVER" -> {
            val pulse = wave * 0.04f
            StickPose(
                head = Offset(0.32f, 0.47f - pulse),
                neck = Offset(0.37f, 0.49f - pulse),
                lShoulder = Offset(0.40f, 0.49f - pulse),
                rShoulder = Offset(0.41f, 0.50f - pulse),
                lElbow = Offset(0.45f, 0.34f),
                rElbow = Offset(0.46f, 0.35f),
                lWrist = Offset(0.50f, 0.20f),
                rWrist = Offset(0.51f, 0.20f),
                lHip = Offset(0.57f, 0.50f - pulse),
                rHip = Offset(0.58f, 0.51f - pulse),
                lKnee = Offset(0.71f, 0.49f - pulse),
                rKnee = Offset(0.72f, 0.50f - pulse),
                lAnkle = Offset(0.84f, 0.48f - pulse),
                rAnkle = Offset(0.85f, 0.49f - pulse),
                highlightJoints = setOf("shoulder", "hip"),
                barLine = Offset(0.30f, 0.20f) to Offset(0.70f, 0.20f)
            )
        }

        "BACK_LEVER" -> {
            val pulse = wave * 0.04f
            StickPose(
                head = Offset(0.68f, 0.50f + pulse),
                neck = Offset(0.63f, 0.49f + pulse),
                lShoulder = Offset(0.60f, 0.49f + pulse),
                rShoulder = Offset(0.59f, 0.50f + pulse),
                lElbow = Offset(0.54f, 0.34f),
                rElbow = Offset(0.53f, 0.35f),
                lWrist = Offset(0.50f, 0.20f),
                rWrist = Offset(0.49f, 0.20f),
                lHip = Offset(0.43f, 0.49f + pulse),
                rHip = Offset(0.42f, 0.50f + pulse),
                lKnee = Offset(0.29f, 0.49f + pulse),
                rKnee = Offset(0.28f, 0.50f + pulse),
                lAnkle = Offset(0.16f, 0.49f + pulse),
                rAnkle = Offset(0.15f, 0.50f + pulse),
                highlightJoints = setOf("shoulder", "elbow"),
                barLine = Offset(0.30f, 0.20f) to Offset(0.70f, 0.20f)
            )
        }

        "PULL_UP", "MUSCLE_UP", "LEG_RAISE" -> {
            val isLegRaise = animProfile == "LEG_RAISE"
            val isMuscleUp = animProfile == "MUSCLE_UP"
            val lift = if (isLegRaise) 0f else wave * 0.22f
            val legLift = if (isLegRaise) wave * 0.34f else 0f
            StickPose(
                head = Offset(0.49f, 0.32f - lift),
                neck = Offset(0.50f, 0.38f - lift),
                lShoulder = Offset(0.49f, 0.41f - lift),
                rShoulder = Offset(0.51f, 0.41f - lift),
                lElbow = Offset(0.49f - (if (isMuscleUp) wave * 0.08f else 0.04f), 0.29f - lift * 0.3f),
                rElbow = Offset(0.51f - (if (isMuscleUp) wave * 0.08f else 0.04f), 0.29f - lift * 0.3f),
                lWrist = Offset(0.50f, 0.18f),
                rWrist = Offset(0.52f, 0.18f),
                lHip = Offset(0.49f, 0.60f - lift),
                rHip = Offset(0.51f, 0.60f - lift),
                lKnee = Offset(0.50f + legLift * 0.45f, 0.74f - lift - legLift * 0.4f),
                rKnee = Offset(0.51f + legLift * 0.45f, 0.74f - lift - legLift * 0.4f),
                lAnkle = Offset(0.49f + legLift * 0.90f, 0.88f - lift - legLift * 0.8f),
                rAnkle = Offset(0.50f + legLift * 0.90f, 0.88f - lift - legLift * 0.8f),
                highlightJoints = if (isLegRaise) setOf("hip") else setOf("shoulder", "elbow"),
                floorY = 0.94f,
                barLine = Offset(0.28f, 0.18f) to Offset(0.72f, 0.18f)
            )
        }

        "ROW" -> {
            val pull = wave * 0.14f
            StickPose(
                head = Offset(0.68f, 0.64f - pull),
                neck = Offset(0.63f, 0.66f - pull),
                lShoulder = Offset(0.60f, 0.67f - pull),
                rShoulder = Offset(0.58f, 0.68f - pull),
                lElbow = Offset(0.58f - pull * 0.5f, 0.56f),
                rElbow = Offset(0.56f - pull * 0.5f, 0.57f),
                lWrist = Offset(0.58f, 0.42f),
                rWrist = Offset(0.56f, 0.42f),
                lHip = Offset(0.42f, 0.74f - pull * 0.5f),
                rHip = Offset(0.40f, 0.75f - pull * 0.5f),
                lKnee = Offset(0.28f, 0.79f),
                rKnee = Offset(0.26f, 0.80f),
                lAnkle = Offset(0.18f, 0.85f),
                rAnkle = Offset(0.17f, 0.85f),
                highlightJoints = setOf("shoulder", "elbow"),
                barLine = Offset(0.44f, 0.42f) to Offset(0.72f, 0.42f)
            )
        }

        "DIP" -> {
            val drop = wave * 0.14f
            StickPose(
                head = Offset(0.52f, 0.24f + drop),
                neck = Offset(0.50f, 0.31f + drop),
                lShoulder = Offset(0.49f, 0.34f + drop),
                rShoulder = Offset(0.51f, 0.34f + drop),
                lElbow = Offset(0.42f - wave * 0.06f, 0.45f + drop * 0.4f),
                rElbow = Offset(0.44f - wave * 0.06f, 0.45f + drop * 0.4f),
                lWrist = Offset(0.49f, 0.56f),
                rWrist = Offset(0.51f, 0.56f),
                lHip = Offset(0.49f, 0.56f + drop),
                rHip = Offset(0.51f, 0.56f + drop),
                lKnee = Offset(0.48f, 0.72f + drop * 0.5f),
                rKnee = Offset(0.50f, 0.72f + drop * 0.5f),
                lAnkle = Offset(0.44f, 0.84f + drop * 0.2f),
                rAnkle = Offset(0.46f, 0.84f + drop * 0.2f),
                highlightJoints = setOf("elbow", "shoulder"),
                barLine = Offset(0.32f, 0.56f) to Offset(0.68f, 0.56f)
            )
        }

        "GLUTE_BRIDGE" -> {
            val lift = wave * 0.14f
            StickPose(
                head = Offset(0.22f, 0.79f),
                neck = Offset(0.28f, 0.82f),
                lShoulder = Offset(0.32f, 0.82f),
                rShoulder = Offset(0.34f, 0.82f),
                lElbow = Offset(0.40f, 0.83f),
                rElbow = Offset(0.42f, 0.83f),
                lWrist = Offset(0.48f, 0.84f),
                rWrist = Offset(0.50f, 0.84f),
                lHip = Offset(0.52f, 0.82f - lift),
                rHip = Offset(0.54f, 0.82f - lift),
                lKnee = Offset(0.67f, 0.64f),
                rKnee = Offset(0.69f, 0.64f),
                lAnkle = Offset(0.71f, 0.85f),
                rAnkle = Offset(0.73f, 0.85f),
                highlightJoints = setOf("hip")
            )
        }

        "CALF_RAISE" -> {
            val lift = wave * 0.05f
            StickPose(
                head = Offset(0.50f, 0.20f - lift),
                neck = Offset(0.50f, 0.28f - lift),
                lShoulder = Offset(0.49f, 0.31f - lift),
                rShoulder = Offset(0.51f, 0.31f - lift),
                lElbow = Offset(0.49f, 0.44f - lift),
                rElbow = Offset(0.51f, 0.44f - lift),
                lWrist = Offset(0.52f, 0.54f - lift),
                rWrist = Offset(0.54f, 0.54f - lift),
                lHip = Offset(0.49f, 0.52f - lift),
                rHip = Offset(0.51f, 0.52f - lift),
                lKnee = Offset(0.50f, 0.69f - lift),
                rKnee = Offset(0.51f, 0.69f - lift),
                lAnkle = Offset(0.49f, 0.85f - lift),
                rAnkle = Offset(0.50f, 0.85f - lift),
                highlightJoints = setOf("ankle")
            )
        }

        "WRIST_PREP", "SHOULDER_PREP", "HIP_MOBILITY" -> {
            val angle = phase * 2f * PI.toFloat()
            val armOffset = Offset(0.08f * cos(angle), 0.08f * sin(angle))
            StickPose(
                head = Offset(0.50f, 0.22f),
                neck = Offset(0.50f, 0.30f),
                lShoulder = Offset(0.44f, 0.33f),
                rShoulder = Offset(0.56f, 0.33f),
                lElbow = Offset(0.36f, 0.38f) + armOffset * 0.5f,
                rElbow = Offset(0.64f, 0.38f) - armOffset * 0.5f,
                lWrist = Offset(0.30f, 0.42f) + armOffset,
                rWrist = Offset(0.70f, 0.42f) - armOffset,
                lHip = Offset(0.46f, 0.54f) + if (animProfile == "HIP_MOBILITY") armOffset * 0.4f else Offset.Zero,
                rHip = Offset(0.54f, 0.54f) + if (animProfile == "HIP_MOBILITY") armOffset * 0.4f else Offset.Zero,
                lKnee = Offset(0.46f, 0.69f),
                rKnee = Offset(0.54f, 0.69f),
                lAnkle = Offset(0.45f, 0.85f),
                rAnkle = Offset(0.55f, 0.85f),
                highlightJoints = when (animProfile) {
                    "WRIST_PREP" -> setOf("wrist")
                    "HIP_MOBILITY" -> setOf("hip", "ankle")
                    else -> setOf("shoulder", "elbow")
                }
            )
        }

        else -> {
            // Default dynamic warm-up / conditioning motion
            val kneeLift = wave * 0.16f
            StickPose(
                head = Offset(0.50f, 0.21f),
                neck = Offset(0.50f, 0.29f),
                lShoulder = Offset(0.46f, 0.32f),
                rShoulder = Offset(0.54f, 0.32f),
                lElbow = Offset(0.42f, 0.44f - kneeLift * 0.4f),
                rElbow = Offset(0.58f, 0.44f + kneeLift * 0.4f),
                lWrist = Offset(0.47f, 0.48f - kneeLift * 0.6f),
                rWrist = Offset(0.53f, 0.48f + kneeLift * 0.6f),
                lHip = Offset(0.48f, 0.53f),
                rHip = Offset(0.52f, 0.53f),
                lKnee = Offset(0.48f, 0.69f - kneeLift),
                rKnee = Offset(0.52f, 0.69f - (0.16f - kneeLift)),
                lAnkle = Offset(0.48f, 0.85f - kneeLift * 1.1f),
                rAnkle = Offset(0.52f, 0.85f - (0.16f - kneeLift) * 1.1f),
                highlightJoints = setOf("hip", "knee")
            )
        }
    }
}
