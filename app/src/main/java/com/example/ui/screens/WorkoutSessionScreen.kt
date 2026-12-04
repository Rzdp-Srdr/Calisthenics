package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.audio.MeditationSoundEngine
import com.example.data.local.ExerciseEntity
import com.example.domain.EquipmentCatalog
import com.example.domain.EquipmentOption
import com.example.domain.WorkoutFocus
import com.example.domain.XpProgressionEngine
import com.example.ui.components.StickmanTeacherPlayer
import com.example.ui.theme.ChampionGold
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldPulse
import com.example.util.DateUtils
import kotlinx.coroutines.delay

enum class SessionStage {
    CHOOSE_PRE_START,
    MEDITATION,
    WARM_UP,
    DAILY_WORKOUT
}

@Composable
fun WorkoutSessionScreen(
    focus: WorkoutFocus,
    warmUpExercises: List<ExerciseEntity>,
    dailyWorkoutPlan: List<ExerciseEntity>,
    meditationSoundEngine: MeditationSoundEngine,
    selectedEquipment: Set<EquipmentOption> = setOf(EquipmentOption.NO_EQUIPMENT),
    onSpeakExercise: (ExerciseEntity) -> Unit,
    onOpenCameraTracker: (ExerciseEntity) -> Unit,
    onSaveMeditation: (durationSeconds: Int, breathPattern: String) -> Unit,
    onLogManualSet: (ExerciseEntity, Int) -> Unit,
    onDownloadDailyPlan: (String, List<ExerciseEntity>) -> Unit,
    onBack: () -> Unit,
    initialStage: SessionStage = SessionStage.CHOOSE_PRE_START
) {
    BackHandler {
        meditationSoundEngine.stop()
        onBack()
    }

    DisposableEffect(Unit) {
        onDispose { meditationSoundEngine.stop() }
    }

    var stage by remember(initialStage) { mutableStateOf(initialStage) }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = {
                        meditationSoundEngine.stop()
                        onBack()
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                    Text(focus.title, style = MaterialTheme.typography.titleMedium, color = ElectricCyan)
                }
                if (stage != SessionStage.DAILY_WORKOUT) {
                    OutlinedButton(onClick = {
                        meditationSoundEngine.stop()
                        stage = SessionStage.DAILY_WORKOUT
                    }) {
                        Text("Skip to Workout")
                    }
                }
            }

            when (stage) {
                SessionStage.CHOOSE_PRE_START -> ChoosePreStartView(
                    warmUpCount = warmUpExercises.size,
                    onChooseMeditation = { stage = SessionStage.MEDITATION },
                    onChooseWarmUp = { stage = SessionStage.WARM_UP },
                    onDirectWorkout = { stage = SessionStage.DAILY_WORKOUT }
                )

                SessionStage.MEDITATION -> MeditationSessionView(
                    meditationSoundEngine = meditationSoundEngine,
                    onComplete = { secs, pattern ->
                        onSaveMeditation(secs, pattern)
                        stage = SessionStage.WARM_UP
                    }
                )

                SessionStage.WARM_UP -> AdaptiveWarmUpView(
                    warmUps = warmUpExercises,
                    onSpeakExercise = onSpeakExercise,
                    onTrackCamera = onOpenCameraTracker,
                    onCompleteWarmUp = { stage = SessionStage.DAILY_WORKOUT }
                )

                SessionStage.DAILY_WORKOUT -> DailyWorkoutRunnerView(
                    focus = focus,
                    selectedEquipment = selectedEquipment,
                    plan = dailyWorkoutPlan,
                    onSpeakExercise = onSpeakExercise,
                    onTrackCamera = onOpenCameraTracker,
                    onLogManualSet = onLogManualSet,
                    onDownloadPlan = {
                        onDownloadDailyPlan("${focus.title} Routine", warmUpExercises + dailyWorkoutPlan)
                    }
                )
            }
        }
    }
}

@Composable
private fun ChoosePreStartView(
    warmUpCount: Int,
    onChooseMeditation: () -> Unit,
    onChooseWarmUp: () -> Unit,
    onDirectWorkout: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Prepare Body & Mind", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text(
            "Choose a 2–5 min breathing meditation or jump straight into your adaptive joint warm-up before training.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth().border(1.dp, EmeraldPulse.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.SelfImprovement, contentDescription = null, tint = EmeraldPulse, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.width(10.dp))
                    Text("Meditation & Breathing (2–5 min)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Text("Optional relaxing ambient sound, box breathing cadence, and nervous-system focus.", style = MaterialTheme.typography.bodyMedium)
                Button(
                    onClick = onChooseMeditation,
                    modifier = Modifier.fillMaxWidth().testTag("choose_meditation_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPulse, contentColor = Color(0xFF002111))
                ) {
                    Text("START MEDITATION", fontWeight = FontWeight.Bold)
                }
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth().border(1.dp, ElectricCyan.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.FitnessCenter, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.width(10.dp))
                    Text("Adaptive Joint Warm-Up ($warmUpCount drills)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Text("Targeted wrist, shoulder, hip & dynamic prep adapted to your level and today's focus.", style = MaterialTheme.typography.bodyMedium)
                Button(
                    onClick = onChooseWarmUp,
                    modifier = Modifier.fillMaxWidth().testTag("choose_warmup_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = Color(0xFF001E28))
                ) {
                    Text("START WARM-UP", fontWeight = FontWeight.Bold)
                }
            }
        }

        OutlinedButton(onClick = onDirectWorkout, modifier = Modifier.fillMaxWidth().height(50.dp)) {
            Text("Go Directly to Today's Workout")
        }
    }
}

@Composable
private fun MeditationSessionView(
    meditationSoundEngine: MeditationSoundEngine,
    onComplete: (durationSeconds: Int, breathPattern: String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var durationMinutes by remember { mutableIntStateOf(3) }
    var remainingSeconds by remember(durationMinutes) { mutableIntStateOf(durationMinutes * 60) }
    var isRunning by remember { mutableStateOf(false) }
    var ambientOn by remember { mutableStateOf(true) }
    var elapsedSeconds by remember { mutableIntStateOf(0) }

    val transition = rememberInfiniteTransition(label = "breath")
    val pulse by transition.animateFloat(
        initialValue = 0.72f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(tween(4000), RepeatMode.Reverse),
        label = "breathScale"
    )

    LaunchedEffect(isRunning, ambientOn) {
        if (isRunning && ambientOn) {
            meditationSoundEngine.startAmbientTone(scope)
        } else {
            meditationSoundEngine.stop()
        }
    }

    LaunchedEffect(isRunning) {
        while (isRunning && remainingSeconds > 0) {
            delay(1000L)
            remainingSeconds--
            elapsedSeconds++
        }
        if (isRunning && remainingSeconds == 0) {
            isRunning = false
            meditationSoundEngine.stop()
            onComplete(elapsedSeconds.coerceAtLeast(30), "4-4-6 Box Calm")
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(2, 3, 5).forEach { mins ->
                FilterChip(
                    selected = durationMinutes == mins,
                    onClick = {
                        isRunning = false
                        durationMinutes = mins
                        remainingSeconds = mins * 60
                    },
                    label = { Text("${mins} min") }
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(190.dp)
                    .scale(if (isRunning) pulse else 0.9f)
                    .background(EmeraldPulse.copy(alpha = 0.16f), CircleShape)
                    .border(3.dp, EmeraldPulse, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    DateUtils.formatTimerSeconds(remainingSeconds),
                    style = MaterialTheme.typography.headlineLarge,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.height(16.dp))
            Text(
                text = if (isRunning) "Inhale slowly 4s • Hold 4s • Exhale 6s" else "Tap Play to begin guided breathing",
                style = MaterialTheme.typography.titleMedium,
                color = ElectricCyan
            )
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.MusicNote, contentDescription = null, tint = ChampionGold)
                Spacer(Modifier.width(8.dp))
                Text("Soft Relaxing Sound")
                Spacer(Modifier.width(12.dp))
                Switch(checked = ambientOn, onCheckedChange = { ambientOn = it })
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = { isRunning = !isRunning },
                modifier = Modifier.weight(1f).height(52.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = Color(0xFF001E28))
            ) {
                Icon(if (isRunning) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(if (isRunning) "Pause" else "Start", fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
                onClick = {
                    isRunning = false
                    meditationSoundEngine.stop()
                    onComplete(elapsedSeconds.coerceAtLeast(30), "4-4-6 Box Calm")
                },
                modifier = Modifier.weight(1f).height(52.dp)
            ) {
                Text("Finish & Warm Up")
            }
        }
    }
}

@Composable
private fun AdaptiveWarmUpView(
    warmUps: List<ExerciseEntity>,
    onSpeakExercise: (ExerciseEntity) -> Unit,
    onTrackCamera: (ExerciseEntity) -> Unit,
    onCompleteWarmUp: () -> Unit
) {
    var index by remember { mutableIntStateOf(0) }
    val current = warmUps.getOrNull(index)

    if (current == null) {
        onCompleteWarmUp()
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("WARM-UP ${index + 1} OF ${warmUps.size}", style = MaterialTheme.typography.labelLarge, color = ChampionGold, fontWeight = FontWeight.Bold)
        Text(current.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)

        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(20.dp)) {
            StickmanTeacherPlayer(animProfile = current.animProfile, defaultAngle = current.cameraAngle, modifier = Modifier.padding(12.dp))
        }

        Button(
            onClick = { onSpeakExercise(current) },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = Color(0xFF001E28))
        ) {
            Icon(Icons.Default.VolumeUp, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("${current.name} 🔊", fontWeight = FontWeight.Bold)
        }

        Text("${current.recommendedSetsReps} • ${current.instructions}", style = MaterialTheme.typography.bodyMedium)

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(onClick = { onTrackCamera(current) }, modifier = Modifier.weight(1f)) {
                Icon(Icons.Default.Videocam, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Camera")
            }
            Button(
                onClick = {
                    if (index < warmUps.lastIndex) index++ else onCompleteWarmUp()
                },
                modifier = Modifier.weight(1f)
            ) {
                Text(if (index < warmUps.lastIndex) "Next Drill" else "Start Workout")
                Spacer(Modifier.width(4.dp))
                Icon(Icons.Default.SkipNext, contentDescription = null)
            }
        }
    }
}

@Composable
private fun DailyWorkoutRunnerView(
    focus: WorkoutFocus,
    selectedEquipment: Set<EquipmentOption>,
    plan: List<ExerciseEntity>,
    onSpeakExercise: (ExerciseEntity) -> Unit,
    onTrackCamera: (ExerciseEntity) -> Unit,
    onLogManualSet: (ExerciseEntity, Int) -> Unit,
    onDownloadPlan: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Today's Workout Plan", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(
                    "Gear: ${EquipmentCatalog.describeSelection(selectedEquipment)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = ElectricCyan
                )
            }
            IconButton(onClick = onDownloadPlan) {
                Icon(Icons.Default.Download, contentDescription = "Download Workout Offline", tint = ElectricCyan)
            }
        }
        Text("Tailored to your level for ${focus.title}. Use Live Camera for automatic white-skeleton rep tracking.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

        plan.forEachIndexed { idx, ex ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${idx + 1}. ${ex.name}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("${ex.difficulty} • ${ex.recommendedSetsReps} • ${XpProgressionEngine.formatExerciseDuration(ex)}", style = MaterialTheme.typography.labelMedium, color = ChampionGold)
                            Text(XpProgressionEngine.estimateBeginnerDuration(ex), style = MaterialTheme.typography.labelSmall, color = EmeraldPulse)
                        }
                        IconButton(onClick = { onSpeakExercise(ex) }) {
                            Icon(Icons.Default.VolumeUp, contentDescription = "Speak ${ex.name}", tint = ElectricCyan)
                        }
                    }
                    Text(ex.instructions, style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { onTrackCamera(ex) },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = Color(0xFF001E28))
                        ) {
                            Icon(Icons.Default.Videocam, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Live Camera", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { onLogManualSet(ex, 10) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("+Log 10 Reps")
                        }
                    }
                }
            }
        }
    }
}
