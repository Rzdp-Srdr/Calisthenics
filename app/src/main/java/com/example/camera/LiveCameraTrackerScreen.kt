package com.example.camera

import android.Manifest
import android.content.pm.PackageManager
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SportsKabaddi
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.local.ExerciseEntity
import com.example.data.remote.ChallengeRoomDoc
import com.example.ui.components.StickmanTeacherCanvas
import com.example.ui.theme.ChampionGold
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldPulse
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.pose.PoseDetection
import com.google.mlkit.vision.pose.PoseLandmark
import com.google.mlkit.vision.pose.defaults.PoseDetectorOptions
import kotlinx.coroutines.delay
import java.util.concurrent.Executors

private val SKELETON_CONNECTIONS = listOf(
    PoseLandmark.LEFT_EAR to PoseLandmark.LEFT_EYE,
    PoseLandmark.LEFT_EYE to PoseLandmark.NOSE,
    PoseLandmark.NOSE to PoseLandmark.RIGHT_EYE,
    PoseLandmark.RIGHT_EYE to PoseLandmark.RIGHT_EAR,
    PoseLandmark.LEFT_SHOULDER to PoseLandmark.RIGHT_SHOULDER,
    PoseLandmark.LEFT_SHOULDER to PoseLandmark.LEFT_HIP,
    PoseLandmark.RIGHT_SHOULDER to PoseLandmark.RIGHT_HIP,
    PoseLandmark.LEFT_HIP to PoseLandmark.RIGHT_HIP,
    PoseLandmark.LEFT_SHOULDER to PoseLandmark.LEFT_ELBOW,
    PoseLandmark.LEFT_ELBOW to PoseLandmark.LEFT_WRIST,
    PoseLandmark.LEFT_WRIST to PoseLandmark.LEFT_INDEX,
    PoseLandmark.LEFT_WRIST to PoseLandmark.LEFT_PINKY,
    PoseLandmark.LEFT_WRIST to PoseLandmark.LEFT_THUMB,
    PoseLandmark.RIGHT_SHOULDER to PoseLandmark.RIGHT_ELBOW,
    PoseLandmark.RIGHT_ELBOW to PoseLandmark.RIGHT_WRIST,
    PoseLandmark.RIGHT_WRIST to PoseLandmark.RIGHT_INDEX,
    PoseLandmark.RIGHT_WRIST to PoseLandmark.RIGHT_PINKY,
    PoseLandmark.RIGHT_WRIST to PoseLandmark.RIGHT_THUMB,
    PoseLandmark.LEFT_HIP to PoseLandmark.LEFT_KNEE,
    PoseLandmark.LEFT_KNEE to PoseLandmark.LEFT_ANKLE,
    PoseLandmark.LEFT_ANKLE to PoseLandmark.LEFT_HEEL,
    PoseLandmark.LEFT_HEEL to PoseLandmark.LEFT_FOOT_INDEX,
    PoseLandmark.LEFT_ANKLE to PoseLandmark.LEFT_FOOT_INDEX,
    PoseLandmark.RIGHT_HIP to PoseLandmark.RIGHT_KNEE,
    PoseLandmark.RIGHT_KNEE to PoseLandmark.RIGHT_ANKLE,
    PoseLandmark.RIGHT_ANKLE to PoseLandmark.RIGHT_HEEL,
    PoseLandmark.RIGHT_HEEL to PoseLandmark.RIGHT_FOOT_INDEX,
    PoseLandmark.RIGHT_ANKLE to PoseLandmark.RIGHT_FOOT_INDEX
)

fun parseTargetReps(setsRepsRaw: String, overrideTarget: Int? = null): Int {
    if (overrideTarget != null && overrideTarget > 0) return overrideTarget
    val match = Regex("(\\d+)\\s*(?:reps|sec|s)?", RegexOption.IGNORE_CASE).findAll(setsRepsRaw).toList()
    val candidate = match.lastOrNull()?.groupValues?.getOrNull(1)?.toIntOrNull()
    return (candidate ?: 10).coerceIn(5, 50)
}

@Composable
fun LiveCameraTrackerScreen(
    exercise: ExerciseEntity,
    challengeRoom: ChallengeRoomDoc? = null,
    currentUserId: String = "",
    onPublishMultiplayerReps: (Int) -> Unit = {},
    onVoiceFeedback: (String) -> Unit,
    onSaveSession: (totalReps: Int, correctReps: Int, incompleteReps: Int, sets: Int, durationSecs: Int, cameraVerified: Boolean, wonDuel: Boolean) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var permissionDeniedOnce by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted
        if (!granted) permissionDeniedOnce = true
    }

    val effectiveTargetReps = remember(exercise.recommendedSetsReps, challengeRoom?.targetReps) {
        parseTargetReps(exercise.recommendedSetsReps, challengeRoom?.targetReps?.toInt())
    }

    var setupComplete by remember { mutableStateOf(false) }
    var useFrontCamera by remember { mutableStateOf(true) }
    var voiceCoachEnabled by remember { mutableStateOf(true) }

    var setNumber by remember { mutableIntStateOf(1) }
    var restSecondsLeft by remember { mutableIntStateOf(0) }
    var elapsedSeconds by remember { mutableIntStateOf(0) }
    var manualFallbackMode by remember { mutableStateOf(false) }

    // AI Rival pacing for AI Quick Match
    var aiRivalReps by remember { mutableIntStateOf(0) }
    val isHostInRoom = challengeRoom == null || challengeRoom.hostUid == currentUserId
    val opponentName = when {
        challengeRoom == null -> ""
        isHostInRoom -> challengeRoom.guestName.ifBlank { "Rival" }
        else -> challengeRoom.hostName.ifBlank { "Host" }
    }
    val opponentReps = when {
        challengeRoom == null -> 0
        challengeRoom.aiMatch -> aiRivalReps
        isHostInRoom -> challengeRoom.guestReps.toInt()
        else -> challengeRoom.hostReps.toInt()
    }

    val analyzer = remember(exercise.id) {
        PoseMovementAnalyzer(
            animProfile = exercise.animProfile,
            expectedAngle = exercise.cameraAngle,
            requiredLandmarks = exercise.requiredLandmarks
        )
    }

    var snapshot by remember { mutableStateOf(PoseTrackingSnapshot()) }
    var lastSpokenFeedback by remember { mutableStateOf("") }
    var lastSpokenTimeMs by remember { mutableLongStateOf(0L) }
    var announcedTargetGoal by remember { mutableStateOf(false) }

    // Workout & Rest Timer + AI Rival simulation
    LaunchedEffect(setupComplete, manualFallbackMode, challengeRoom?.aiMatch) {
        if (setupComplete || manualFallbackMode) {
            var aiTick = 0
            while (true) {
                delay(1000L)
                elapsedSeconds++
                if (restSecondsLeft > 0) restSecondsLeft--
                if (challengeRoom?.aiMatch == true && aiRivalReps < effectiveTargetReps) {
                    aiTick++
                    if (aiTick % 4 == 0) {
                        aiRivalReps++
                    }
                }
            }
        }
    }

    // Publish live reps to multiplayer Firestore room (never any video/camera frames!)
    LaunchedEffect(snapshot.correctReps, challengeRoom?.roomCode) {
        if (challengeRoom != null && !challengeRoom.aiMatch && snapshot.correctReps > 0) {
            onPublishMultiplayerReps(snapshot.correctReps)
        }
    }

    // Voice cue announcements: fall recovery ("Get up, 1, 2, 3"), posture alerts, and target completion
    LaunchedEffect(snapshot.feedbackMessage, snapshot.correctReps, snapshot.fallDetected, voiceCoachEnabled, setupComplete) {
        if ((!setupComplete && !manualFallbackMode) || !voiceCoachEnabled) return@LaunchedEffect
        val now = System.currentTimeMillis()
        if (snapshot.fallDetected && now - lastSpokenTimeMs > 3800L) {
            lastSpokenFeedback = "fall_cue"
            lastSpokenTimeMs = now
            onVoiceFeedback("Get up! Get up! Once more! One, two, three — get up again!")
        } else if (snapshot.correctReps >= effectiveTargetReps && !announcedTargetGoal) {
            announcedTargetGoal = true
            lastSpokenTimeMs = now
            onVoiceFeedback("Awesome work! $effectiveTargetReps out of $effectiveTargetReps complete!")
        } else if (snapshot.isAlertFeedback &&
            snapshot.feedbackMessage != lastSpokenFeedback &&
            now - lastSpokenTimeMs > 4500L
        ) {
            lastSpokenFeedback = snapshot.feedbackMessage
            lastSpokenTimeMs = now
            onVoiceFeedback(snapshot.feedbackMessage)
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Color(0xFF05080F)
    ) {
        if (!hasPermission && !manualFallbackMode) {
            CameraPermissionGate(
                exercise = exercise,
                deniedOnce = permissionDeniedOnce,
                onRequestPermission = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                onUseManualFallback = { manualFallbackMode = true },
                onBack = onBack
            )
        } else if (!setupComplete && !manualFallbackMode) {
            CameraSetupGuideScreen(
                exercise = exercise,
                challengeRoom = challengeRoom,
                targetReps = effectiveTargetReps,
                onCompleteSetup = { setupComplete = true },
                onUseManualFallback = { manualFallbackMode = true },
                onBack = onBack
            )
        } else if (manualFallbackMode) {
            ManualRepFallbackView(
                exercise = exercise,
                targetReps = effectiveTargetReps,
                challengeRoom = challengeRoom,
                opponentName = opponentName,
                opponentReps = opponentReps,
                snapshot = snapshot,
                setNumber = setNumber,
                restSecondsLeft = restSecondsLeft,
                onAddRep = {
                    analyzer.addManualRep()
                    snapshot = snapshot.copy(
                        totalReps = snapshot.totalReps + 1,
                        correctReps = snapshot.correctReps + 1,
                        feedbackMessage = "Rep ${snapshot.correctReps + 1} out of $effectiveTargetReps logged"
                    )
                },
                onNextSet = {
                    setNumber++
                    restSecondsLeft = 60
                },
                onFinishAndSave = {
                    val won = challengeRoom != null && snapshot.correctReps >= opponentReps && snapshot.correctReps > 0
                    onSaveSession(
                        snapshot.totalReps,
                        snapshot.correctReps,
                        snapshot.incompleteReps,
                        setNumber,
                        elapsedSeconds,
                        false,
                        won
                    )
                },
                onBack = onBack
            )
        } else {
            LiveTrackingActiveView(
                exercise = exercise,
                targetReps = effectiveTargetReps,
                challengeRoom = challengeRoom,
                opponentName = opponentName,
                opponentReps = opponentReps,
                analyzer = analyzer,
                snapshot = snapshot,
                onSnapshot = { snapshot = it },
                useFrontCamera = useFrontCamera,
                onToggleCamera = { useFrontCamera = !useFrontCamera },
                voiceEnabled = voiceCoachEnabled,
                onToggleVoice = { voiceCoachEnabled = !voiceCoachEnabled },
                setNumber = setNumber,
                restSecondsLeft = restSecondsLeft,
                onNextSet = {
                    setNumber++
                    restSecondsLeft = 60
                },
                onResetCounts = {
                    analyzer.resetCounts()
                    announcedTargetGoal = false
                    snapshot = PoseTrackingSnapshot()
                },
                onManualRep = {
                    analyzer.addManualRep()
                    snapshot = snapshot.copy(
                        totalReps = snapshot.totalReps + 1,
                        correctReps = snapshot.correctReps + 1
                    )
                },
                onFinishAndSave = {
                    val won = challengeRoom != null && snapshot.correctReps >= opponentReps && snapshot.correctReps > 0
                    onSaveSession(
                        snapshot.totalReps,
                        snapshot.correctReps,
                        snapshot.incompleteReps,
                        setNumber,
                        elapsedSeconds,
                        true,
                        won
                    )
                },
                onBack = onBack
            )
        }
    }
}

@Composable
private fun CameraPermissionGate(
    exercise: ExerciseEntity,
    deniedOnce: Boolean,
    onRequestPermission: () -> Unit,
    onUseManualFallback: () -> Unit,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(88.dp)
                    .background(ElectricCyan.copy(alpha = 0.14f), CircleShape)
                    .border(2.dp, ElectricCyan, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.Videocam,
                    contentDescription = "Camera permission",
                    tint = ElectricCyan,
                    modifier = Modifier.size(42.dp)
                )
            }
            Spacer(Modifier.height(20.dp))
            Text(
                text = "Live Body Tracking Camera",
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = if (deniedOnce) {
                    "Camera permission was denied. You can grant Camera access in system settings or log ${exercise.name} manually."
                } else {
                    "Your camera stays 100% private on your own screen — opponents in Multiplayer ONLY see your rep counter, never your video feed."
                },
                style = MaterialTheme.typography.bodyLarge,
                color = Color(0xFFB6C6DC),
                textAlign = TextAlign.Center
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(
                onClick = onRequestPermission,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("grant_camera_button"),
                colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = Color(0xFF001E28))
            ) {
                Text("ALLOW CAMERA TRACKING", fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
                onClick = onUseManualFallback,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text("Log Repetitions Manually Instead", color = Color.White)
            }
        }
    }
}

@Composable
private fun CameraSetupGuideScreen(
    exercise: ExerciseEntity,
    challengeRoom: ChallengeRoomDoc?,
    targetReps: Int,
    onCompleteSetup: () -> Unit,
    onUseManualFallback: () -> Unit,
    onBack: () -> Unit
) {
    val angleGuide = when (exercise.cameraAngle) {
        "SIDE" -> "Place your phone on the floor or stand 2–2.5 meters away facing your SIDE profile so your head, torso, arms, and legs fit fully in frame."
        "FRONT" -> "Place your phone facing your FRONT view 2 meters away with enough space to show your full body clearly."
        else -> "Position your phone at a 45° angle 2 meters away with bright even lighting."
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(20.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
            }
            Spacer(Modifier.width(8.dp))
            Column {
                Text(
                    if (challengeRoom != null) "LIVE ARENA MATCH • $targetReps REPS" else "SET UP YOUR CAMERA",
                    style = MaterialTheme.typography.titleLarge,
                    color = ElectricCyan
                )
                Text(
                    exercise.name,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFB6C6DC)
                )
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF0F1623)),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    "Target: 0 out of $targetReps • Angle: ${exercise.cameraAngle}",
                    style = MaterialTheme.typography.labelLarge,
                    color = ChampionGold
                )
                Spacer(Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                        .background(Color(0xFF070B12), RoundedCornerShape(16.dp))
                ) {
                    StickmanTeacherCanvas(
                        animProfile = exercise.animProfile,
                        isPlaying = true,
                        speedMultiplier = 0.8f,
                        viewAngle = exercise.cameraAngle,
                        showAlignmentGuides = true,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    text = angleGuide,
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Coach Arjun (Male AI Teacher) guides your reps & fall recovery live.",
                    style = MaterialTheme.typography.labelMedium,
                    color = ElectricCyan,
                    textAlign = TextAlign.Center
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = onCompleteSetup,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("complete_camera_setup_button"),
                colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = Color(0xFF001E28))
            ) {
                Icon(Icons.Default.CheckCircle, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("COMPLETE SETUP", fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
                onClick = onUseManualFallback,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text("Switch to Manual Repetition Mode", color = Color(0xFFB6C6DC))
            }
        }
    }
}

@OptIn(ExperimentalGetImage::class)
@Composable
private fun LiveTrackingActiveView(
    exercise: ExerciseEntity,
    targetReps: Int,
    challengeRoom: ChallengeRoomDoc?,
    opponentName: String,
    opponentReps: Int,
    analyzer: PoseMovementAnalyzer,
    snapshot: PoseTrackingSnapshot,
    onSnapshot: (PoseTrackingSnapshot) -> Unit,
    useFrontCamera: Boolean,
    onToggleCamera: () -> Unit,
    voiceEnabled: Boolean,
    onToggleVoice: () -> Unit,
    setNumber: Int,
    restSecondsLeft: Int,
    onNextSet: () -> Unit,
    onResetCounts: () -> Unit,
    onManualRep: () -> Unit,
    onFinishAndSave: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember {
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    val poseDetector = remember {
        val options = PoseDetectorOptions.Builder()
            .setDetectorMode(PoseDetectorOptions.STREAM_MODE)
            .build()
        PoseDetection.getClient(options)
    }

    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }

    var pipAngle by remember { mutableStateOf("FRONT") }
    var pipCyclingPaused by remember { mutableStateOf(false) }

    LaunchedEffect(pipCyclingPaused) {
        while (!pipCyclingPaused) {
            kotlinx.coroutines.delay(3000L)
            pipAngle = if (pipAngle == "FRONT") "SIDE" else "FRONT"
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            try {
                poseDetector.close()
                cameraExecutor.shutdown()
            } catch (_: Exception) {
            }
        }
    }

    LaunchedEffect(useFrontCamera) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        cameraProviderFuture.addListener({
            try {
                val cameraProvider = cameraProviderFuture.get()
                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }
                val imageAnalysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()

                imageAnalysis.setAnalyzer(cameraExecutor) { imageProxy ->
                    processPoseFrame(
                        imageProxy = imageProxy,
                        poseDetector = poseDetector,
                        analyzer = analyzer,
                        isFrontCamera = useFrontCamera,
                        onResult = onSnapshot
                    )
                }

                val selector = if (useFrontCamera) {
                    CameraSelector.DEFAULT_FRONT_CAMERA
                } else {
                    CameraSelector.DEFAULT_BACK_CAMERA
                }

                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    selector,
                    preview,
                    imageAnalysis
                )
            } catch (e: Exception) {
                Log.e("LiveCameraTracker", "Camera binding failed", e)
            }
        }, ContextCompat.getMainExecutor(context))
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(
            factory = { previewView },
            modifier = Modifier.fillMaxSize()
        )

        Canvas(modifier = Modifier.fillMaxSize()) {
            val joints = snapshot.joints
            if (joints.isNotEmpty()) {
                val nose = joints[PoseLandmark.NOSE]
                val lSh = joints[PoseLandmark.LEFT_SHOULDER]
                val rSh = joints[PoseLandmark.RIGHT_SHOULDER]
                if (nose != null && lSh != null && rSh != null &&
                    nose.confidence > 0.35f && lSh.confidence > 0.35f && rSh.confidence > 0.35f
                ) {
                    val neckX = ((lSh.normX + rSh.normX) / 2f) * size.width
                    val neckY = ((lSh.normY + rSh.normY) / 2f) * size.height
                    drawLine(
                        color = Color.White,
                        start = Offset(nose.normX * size.width, nose.normY * size.height),
                        end = Offset(neckX, neckY),
                        strokeWidth = 6f,
                        cap = StrokeCap.Round
                    )
                }

                val lHip = joints[PoseLandmark.LEFT_HIP]
                val rHip = joints[PoseLandmark.RIGHT_HIP]
                if (lSh != null && rSh != null && lHip != null && rHip != null &&
                    lSh.confidence > 0.35f && rSh.confidence > 0.35f &&
                    lHip.confidence > 0.35f && rHip.confidence > 0.35f
                ) {
                    val shMid = Offset(((lSh.normX + rSh.normX) / 2f) * size.width, ((lSh.normY + rSh.normY) / 2f) * size.height)
                    val hipMid = Offset(((lHip.normX + rHip.normX) / 2f) * size.width, ((lHip.normY + rHip.normY) / 2f) * size.height)
                    drawLine(
                        color = Color.White.copy(alpha = 0.65f),
                        start = shMid,
                        end = hipMid,
                        strokeWidth = 4f,
                        cap = StrokeCap.Round
                    )
                }

                for ((startId, endId) in SKELETON_CONNECTIONS) {
                    val a = joints[startId] ?: continue
                    val b = joints[endId] ?: continue
                    if (a.confidence >= 0.38f && b.confidence >= 0.38f) {
                        val p1 = Offset(a.normX * size.width, a.normY * size.height)
                        val p2 = Offset(b.normX * size.width, b.normY * size.height)
                        drawLine(
                            color = Color.White,
                            start = p1,
                            end = p2,
                            strokeWidth = 6.5f,
                            cap = StrokeCap.Round
                        )
                    }
                }

                for (joint in joints.values) {
                    if (joint.confidence >= 0.42f) {
                        val center = Offset(joint.normX * size.width, joint.normY * size.height)
                        drawCircle(
                            color = ElectricCyan.copy(alpha = 0.55f),
                            radius = 12f,
                            center = center
                        )
                        drawCircle(
                            color = Color.White,
                            radius = 7.5f,
                            center = center
                        )
                    }
                }
            }
        }

        // Top Overlay: Navigation, Prominent "X out of Y" Rep Counter, Optional Private Multiplayer Duel HUD, & Coach Feedback
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.background(Color.Black.copy(alpha = 0.55f), CircleShape)
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        exercise.name,
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Confidence: ${snapshot.trackingConfidencePct}% • ${if (snapshot.countingPaused) "PAUSED" else "LIVE"}",
                        color = if (snapshot.countingPaused) ChampionGold else EmeraldPulse,
                        style = MaterialTheme.typography.labelSmall
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    IconButton(
                        onClick = onToggleVoice,
                        modifier = Modifier.background(Color.Black.copy(alpha = 0.55f), CircleShape)
                    ) {
                        Icon(
                            if (voiceEnabled) Icons.Default.VolumeUp else Icons.Default.VolumeOff,
                            contentDescription = "Toggle male voice coach",
                            tint = ElectricCyan
                        )
                    }
                    IconButton(
                        onClick = onToggleCamera,
                        modifier = Modifier.background(Color.Black.copy(alpha = 0.55f), CircleShape)
                    ) {
                        Icon(Icons.Default.Cameraswitch, contentDescription = "Switch camera", tint = Color.White)
                    }
                }
            }

            // Top "X out of Y" Rep Counter Card
            Surface(
                color = Color(0xD90A1220),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, ElectricCyan.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${snapshot.correctReps} out of $targetReps",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (snapshot.correctReps >= targetReps) EmeraldPulse else ElectricCyan,
                            modifier = Modifier.testTag("camera_rep_out_of_target")
                        )
                        Text(
                            text = "SET $setNumber",
                            style = MaterialTheme.typography.labelLarge,
                            color = ChampionGold,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    LinearProgressIndicator(
                        progress = { (snapshot.correctReps.toFloat() / targetReps.coerceAtLeast(1)).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(7.dp),
                        color = if (snapshot.correctReps >= targetReps) EmeraldPulse else ElectricCyan,
                        trackColor = Color(0xFF1A2436)
                    )
                }
            }

            // Multiplayer Live Battle Bar (Your camera video stays private!)
            if (challengeRoom != null) {
                Surface(
                    color = Color(0xD9121B2D),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, ChampionGold.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Default.SportsKabaddi, contentDescription = null, tint = ChampionGold, modifier = Modifier.size(16.dp))
                                Text("YOU: ${snapshot.correctReps}", color = ElectricCyan, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                            }
                            Text("VS", color = ChampionGold, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.labelMedium)
                            Text("${opponentName.uppercase()}: $opponentReps", color = CoralAlert, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Default.Lock, contentDescription = null, tint = EmeraldPulse, modifier = Modifier.size(12.dp))
                            Text(
                                "Private Camera • Opponent only sees rep count (Room ${challengeRoom.roomCode})",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFAEC0D8)
                            )
                        }
                    }
                }
            }

            // Immediate Feedback / Fall Rescue Banner
            Surface(
                color = if (snapshot.fallDetected || snapshot.isAlertFeedback) CoralAlert.copy(alpha = 0.92f) else Color(0xCC0A1220),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = snapshot.feedbackMessage,
                    color = Color.White,
                    style = MaterialTheme.typography.titleSmall,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }
        }

        // Live AI Stickman Corner PiP Overlay (cycles FRONT <-> SIDE every 3s)
        Surface(
            onClick = { pipCyclingPaused = !pipCyclingPaused },
            color = Color(0xD90A1220),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(end = 12.dp, bottom = 166.dp)
                .size(width = 124.dp, height = 148.dp)
                .border(1.dp, ElectricCyan.copy(alpha = 0.65f), RoundedCornerShape(16.dp))
                .testTag("live_camera_pip_stickman")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(6.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "AI COACH",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricCyan,
                        fontWeight = FontWeight.Bold
                    )
                    Surface(
                        color = if (pipCyclingPaused) ChampionGold.copy(alpha = 0.25f) else ElectricCyan.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = if (pipCyclingPaused) "$pipAngle ⏸" else "$pipAngle ↻",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (pipCyclingPaused) ChampionGold else Color.White,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(top = 2.dp)
                ) {
                    StickmanTeacherCanvas(
                        animProfile = exercise.animProfile,
                        isPlaying = true,
                        speedMultiplier = 1.0f,
                        viewAngle = pipAngle,
                        showAlignmentGuides = true,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }

        // Bottom Telemetry HUD & Actions
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xE60B111C)),
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    HudStat("TOTAL", "${snapshot.totalReps}", Color.White)
                    HudStat("CLEAN", "${snapshot.correctReps}/$targetReps", EmeraldPulse)
                    HudStat("INCOMPLETE", "${snapshot.incompleteReps}", CoralAlert)
                    if (snapshot.holdSeconds > 0) {
                        HudStat("HOLD", "${snapshot.holdSeconds}s", ElectricCyan)
                    } else {
                        HudStat("REST", if (restSecondsLeft > 0) "${restSecondsLeft}s" else "--", ElectricCyan)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onManualRep,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("+Rep", maxLines = 1)
                    }
                    FilledTonalButton(
                        onClick = onNextSet,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Next Set", maxLines = 1)
                    }
                    IconButton(onClick = onResetCounts) {
                        Icon(Icons.Default.Refresh, contentDescription = "Reset counts", tint = Color.White)
                    }
                    Button(
                        onClick = onFinishAndSave,
                        modifier = Modifier.weight(1.2f).testTag("finish_camera_workout_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = Color(0xFF001E28))
                    ) {
                        Text("Save", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun HudStat(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.headlineSmall, color = color, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color(0xFF94A3B8))
    }
}

@Composable
private fun ManualRepFallbackView(
    exercise: ExerciseEntity,
    targetReps: Int,
    challengeRoom: ChallengeRoomDoc?,
    opponentName: String,
    opponentReps: Int,
    snapshot: PoseTrackingSnapshot,
    setNumber: Int,
    restSecondsLeft: Int,
    onAddRep: () -> Unit,
    onNextSet: () -> Unit,
    onFinishAndSave: () -> Unit,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(20.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
                Text("Manual Tracker", style = MaterialTheme.typography.titleLarge, color = Color.White)
            }
            Surface(color = ElectricCyan.copy(alpha = 0.16f), shape = RoundedCornerShape(12.dp)) {
                Text(
                    "${snapshot.correctReps} out of $targetReps",
                    color = ElectricCyan,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }

        if (challengeRoom != null) {
            Surface(
                color = Color(0xFF121B2D),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("YOU: ${snapshot.correctReps}", color = ElectricCyan, fontWeight = FontWeight.Bold)
                    Text("VS", color = ChampionGold, fontWeight = FontWeight.Bold)
                    Text("$opponentName: $opponentReps", color = CoralAlert, fontWeight = FontWeight.Bold)
                }
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            Text(exercise.name, style = MaterialTheme.typography.headlineMedium, color = ElectricCyan, textAlign = TextAlign.Center)
            Spacer(Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .background(Color(0xFF0F1623), RoundedCornerShape(20.dp))
            ) {
                StickmanTeacherCanvas(
                    animProfile = exercise.animProfile,
                    isPlaying = true,
                    speedMultiplier = 1.0f,
                    viewAngle = exercise.cameraAngle,
                    showAlignmentGuides = true,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Spacer(Modifier.height(20.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                HudStat("REPS", "${snapshot.correctReps}/$targetReps", EmeraldPulse)
                HudStat("SET", "$setNumber", ChampionGold)
                HudStat("REST", if (restSecondsLeft > 0) "${restSecondsLeft}s" else "--", ElectricCyan)
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = onAddRep,
                    modifier = Modifier.weight(1f).height(52.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = Color(0xFF001E28))
                ) {
                    Text("+1 Rep", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onNextSet,
                    modifier = Modifier.weight(1f).height(52.dp)
                ) {
                    Text("Next Set + Rest", color = Color.White)
                }
            }
            Button(
                onClick = onFinishAndSave,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPulse, contentColor = Color(0xFF002111))
            ) {
                Text("Save Workout Log", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@OptIn(ExperimentalGetImage::class)
private fun processPoseFrame(
    imageProxy: ImageProxy,
    poseDetector: com.google.mlkit.vision.pose.PoseDetector,
    analyzer: PoseMovementAnalyzer,
    isFrontCamera: Boolean,
    onResult: (PoseTrackingSnapshot) -> Unit
) {
    val mediaImage = imageProxy.image
    if (mediaImage == null) {
        imageProxy.close()
        return
    }

    val avgLuma = try {
        val yBuffer = imageProxy.planes[0].buffer
        val size = yBuffer.remaining()
        var sum = 0L
        var count = 0
        val step = 16
        var idx = 0
        while (idx < size) {
            sum += (yBuffer.get(idx).toInt() and 0xFF)
            count++
            idx += step
        }
        if (count > 0) sum.toDouble() / count else 128.0
    } catch (_: Exception) {
        128.0
    }

    val rotation = imageProxy.imageInfo.rotationDegrees
    val rotatedWidth = if (rotation == 90 || rotation == 270) imageProxy.height else imageProxy.width
    val rotatedHeight = if (rotation == 90 || rotation == 270) imageProxy.width else imageProxy.height

    val inputImage = InputImage.fromMediaImage(mediaImage, rotation)
    poseDetector.process(inputImage)
        .addOnSuccessListener { pose ->
            val result = analyzer.analyze(
                pose = pose,
                imageWidth = rotatedWidth,
                imageHeight = rotatedHeight,
                isFrontCamera = isFrontCamera,
                avgLuminance = avgLuma
            )
            onResult(result)
        }
        .addOnFailureListener { e ->
            Log.w("LiveCameraTracker", "Pose detection frame error", e)
        }
        .addOnCompleteListener {
            imageProxy.close()
        }
}
