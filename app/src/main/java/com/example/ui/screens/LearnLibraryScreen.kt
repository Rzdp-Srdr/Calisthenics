package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.DownloadedTrainingEntity
import com.example.data.local.ExerciseEntity
import com.example.data.local.SkillProgressEntity
import com.example.data.remote.UserProfileDoc
import com.example.domain.LevelGateCheck
import com.example.domain.XpProgressionEngine
import com.example.ui.ExerciseFilterState
import com.example.ui.components.StickmanTeacherPlayer
import com.example.ui.theme.ChampionGold
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldPulse
import com.example.util.DateUtils
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject

@Composable
fun LearnLibraryScreen(
    totalCount: Int,
    userProfile: UserProfileDoc?,
    filterState: ExerciseFilterState,
    exercises: List<ExerciseEntity>,
    skills: List<SkillProgressEntity>,
    downloads: List<DownloadedTrainingEntity>,
    isSpeaking: Boolean,
    isSpeechPaused: Boolean,
    onUpdateFilter: ((ExerciseFilterState) -> ExerciseFilterState) -> Unit,
    onSpeakExercise: (ExerciseEntity) -> Unit,
    onPauseSpeech: () -> Unit,
    onReplaySpeech: () -> Unit,
    onTrackExerciseCamera: (ExerciseEntity) -> Unit,
    onOpenAiTutor: () -> Unit,
    onDownloadExercise: (ExerciseEntity) -> Unit,
    onUnlockSkill: (String) -> Unit,
    onToggleSkillStage: (SkillProgressEntity, Int) -> Unit,
    onAddSkillStagePracticeTime: (String, Int, Int) -> Unit = { _, _, _ -> },
    onDownloadSkill: (SkillProgressEntity) -> Unit,
    onDownloadSkillByName: (String) -> Unit = {},
    onDeleteDownload: (String) -> Unit,
    onImportJson: (String) -> Unit,
    initialTab: Int = 0
) {
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 2)) }
    var selectedExercise by remember { mutableStateOf<ExerciseEntity?>(null) }
    var pendingLevelGate by remember { mutableStateOf<Pair<ExerciseEntity, LevelGateCheck>?>(null) }
    var showImportDialog by remember { mutableStateOf(false) }
    var viewingDownload by remember { mutableStateOf<DownloadedTrainingEntity?>(null) }

    if (selectedExercise != null) {
        ExerciseDetailOverlay(
            exercise = selectedExercise!!,
            isSpeaking = isSpeaking,
            isSpeechPaused = isSpeechPaused,
            onSpeak = { onSpeakExercise(selectedExercise!!) },
            onPauseSpeech = onPauseSpeech,
            onReplaySpeech = onReplaySpeech,
            onTrackCamera = {
                val ex = selectedExercise!!
                selectedExercise = null
                onTrackExerciseCamera(ex)
            },
            onOpenAiTutor = {
                selectedExercise = null
                onOpenAiTutor()
            },
            onDownloadOffline = { onDownloadExercise(selectedExercise!!) },
            onDismiss = { selectedExercise = null }
        )
        return
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Library ($totalCount)", maxLines = 1) })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Skills", maxLines = 1) })
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = { Text("Offline (${downloads.size})", maxLines = 1) },
                modifier = Modifier.testTag("learn_offline_tab")
            )
        }

        when (selectedTab) {
            0 -> ExerciseBrowserTab(
                filterState = filterState,
                exercises = exercises,
                onUpdateFilter = onUpdateFilter,
                onSelectExercise = { ex ->
                    val gate = XpProgressionEngine.checkExerciseLevelGate(
                        userLevelRaw = userProfile?.level ?: "BEGINNER",
                        userXp = userProfile?.xp ?: 0L,
                        exerciseDifficulty = ex.difficulty
                    )
                    if (gate.isAboveUserLevel) {
                        pendingLevelGate = ex to gate
                    } else {
                        selectedExercise = ex
                    }
                },
                onShowImport = { showImportDialog = true }
            )
            1 -> SkillUnlockContent(
                skills = skills,
                userProfile = userProfile,
                downloadedTitles = downloads.map { it.title }.toSet(),
                onUnlockSkill = onUnlockSkill,
                onToggleStage = onToggleSkillStage,
                onAddStagePracticeTime = onAddSkillStagePracticeTime,
                onDownloadSkill = onDownloadSkill,
                onDownloadSkillByName = onDownloadSkillByName,
                onSpeakCue = { txt ->
                    onSpeakExercise(buildSyntheticExercise("skill_cue", "Skill Coaching", txt))
                },
                onLaunchStageCamera = { st ->
                    onTrackExerciseCamera(
                        buildSyntheticExercise(
                            id = st.exerciseId.ifBlank { "stage_${st.index}" },
                            name = st.title,
                            text = "${st.description} Criteria: ${st.completionCriteria}"
                        ).copy(animProfile = st.animProfile, cameraAngle = st.cameraAngle)
                    )
                }
            )
            else -> OfflineDownloadsTab(
                downloads = downloads,
                onOpenPack = { viewingDownload = it },
                onPlayFirstCamera = { dl ->
                    val first = parseOfflineExercises(dl).firstOrNull()
                    if (first != null) {
                        onTrackExerciseCamera(first)
                    } else {
                        viewingDownload = dl
                    }
                },
                onPlayFirstTutor = { dl ->
                    val first = parseOfflineExercises(dl).firstOrNull()
                    if (first != null) {
                        onSpeakExercise(first)
                    } else {
                        viewingDownload = dl
                    }
                },
                onDelete = onDeleteDownload
            )
        }
    }

    pendingLevelGate?.let { (ex, gate) ->
        AlertDialog(
            onDismissRequest = { pendingLevelGate = null },
            icon = {
                Icon(Icons.Default.WarningAmber, contentDescription = null, tint = ChampionGold, modifier = Modifier.size(34.dp))
            },
            title = {
                Text("Still ${gate.userLevel.title}", fontWeight = FontWeight.Bold)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "You are still at ${gate.userLevel.title} and haven't leveled up to ${gate.targetLevel.title} yet.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Surface(
                        color = ChampionGold.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "Need ${gate.xpRemaining} more XP (${gate.currentXp} / ${gate.requiredXp} XP) from daily streaks and workouts to unlock ${gate.targetLevel.title}.",
                            style = MaterialTheme.typography.labelLarge,
                            color = ChampionGold,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                    Text(
                        "You can preview & practice ${ex.name} anyway with Coach Arjun watching your form.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingLevelGate = null
                        selectedExercise = ex
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = Color(0xFF001E28))
                ) {
                    Icon(Icons.Default.LockOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Preview & Practice", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingLevelGate = null }) {
                    Text("Go Back")
                }
            }
        )
    }

    if (showImportDialog) {
        ImportExercisesDialog(
            onDismiss = { showImportDialog = false },
            onImport = { json ->
                onImportJson(json)
                showImportDialog = false
            }
        )
    }

    viewingDownload?.let { dl ->
        OfflinePackPlayerDialog(
            pack = dl,
            onPlayCamera = { ex ->
                viewingDownload = null
                onTrackExerciseCamera(ex)
            },
            onSpeakTeacher = { ex ->
                onSpeakExercise(ex)
            },
            onOpenAiTutor = {
                viewingDownload = null
                onOpenAiTutor()
            },
            onDismiss = { viewingDownload = null }
        )
    }
}

@Composable
private fun ExerciseBrowserTab(
    filterState: ExerciseFilterState,
    exercises: List<ExerciseEntity>,
    onUpdateFilter: ((ExerciseFilterState) -> ExerciseFilterState) -> Unit,
    onSelectExercise: (ExerciseEntity) -> Unit,
    onShowImport: () -> Unit
) {
    val categories = listOf("All", "Upper Body", "Arms", "Back & Pull", "Lower Body", "Shoulders", "Core", "Full Body", "Mobility & Flexibility", "Warm-Up", "Skill")
    val difficulties = listOf("All", "Beginner", "Intermediate", "Advanced")
    val equipments = listOf("All", "No Equipment", "Backpack", "Dumbbells", "Resistance Band", "Pull-Up Bar", "Wall", "Dip Bars", "Parallettes", "Rings")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = filterState.query,
                onValueChange = { q -> onUpdateFilter { it.copy(query = q) } },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                placeholder = { Text("Search exercises, handstand pushups, muscles...") },
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("exercise_search_input")
            )
            IconButton(onClick = onShowImport) {
                Icon(Icons.Default.Add, contentDescription = "Import exercise JSON", tint = ChampionGold)
            }
        }

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            categories.forEach { cat ->
                FilterChip(
                    selected = filterState.category == cat,
                    onClick = { onUpdateFilter { it.copy(category = cat) } },
                    label = { Text(cat, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            difficulties.forEach { diff ->
                FilterChip(
                    selected = filterState.difficulty == diff,
                    onClick = { onUpdateFilter { it.copy(difficulty = diff) } },
                    label = { Text(diff, style = MaterialTheme.typography.labelSmall) }
                )
            }
            equipments.forEach { eq ->
                if (eq != "All") {
                    FilterChip(
                        selected = filterState.equipment == eq,
                        onClick = { onUpdateFilter { it.copy(equipment = if (it.equipment == eq) "All" else eq) } },
                        label = { Text(eq, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(exercises, key = { it.id }) { ex ->
                val beginnerEta = remember(ex.id) { XpProgressionEngine.estimateBeginnerDuration(ex) }
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectExercise(ex) }
                        .testTag("exercise_card_${ex.id}")
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(ex.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            Surface(
                                color = ElectricCyan.copy(alpha = 0.15f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    ex.difficulty,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ElectricCyan,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Text(
                            "${ex.category} • ${ex.subcategory} • ${ex.equipment}",
                            style = MaterialTheme.typography.labelMedium,
                            color = ChampionGold
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Default.Schedule, contentDescription = null, tint = EmeraldPulse, modifier = Modifier.size(14.dp))
                            Text(
                                beginnerEta,
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldPulse
                            )
                        }
                        Text(
                            "Targets: ${ex.muscles}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ExerciseDetailOverlay(
    exercise: ExerciseEntity,
    isSpeaking: Boolean,
    isSpeechPaused: Boolean,
    onSpeak: () -> Unit,
    onPauseSpeech: () -> Unit,
    onReplaySpeech: () -> Unit,
    onTrackCamera: () -> Unit,
    onOpenAiTutor: () -> Unit,
    onDownloadOffline: () -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }
    val beginnerEta = remember(exercise.id) { XpProgressionEngine.estimateBeginnerDuration(exercise) }
    val durationMins = remember(exercise.id) { XpProgressionEngine.estimateDurationMinutes(exercise) }
    var remainingSeconds by remember(exercise.id) { mutableIntStateOf(durationMins * 60) }
    var timerRunning by remember(exercise.id) { mutableStateOf(false) }

    LaunchedEffect(timerRunning, exercise.id) {
        while (timerRunning && remainingSeconds > 0) {
            delay(1000L)
            remainingSeconds--
        }
        if (timerRunning && remainingSeconds == 0) {
            timerRunning = false
            onSpeak()
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                IconButton(onClick = onDismiss) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(exercise.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("${exercise.category} • ${exercise.difficulty} • $beginnerEta", style = MaterialTheme.typography.labelMedium, color = ChampionGold)
                }
                IconButton(onClick = onDownloadOffline) {
                    Icon(Icons.Default.Download, contentDescription = "Download for Offline Use", tint = ElectricCyan)
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                StickmanTeacherPlayer(
                    animProfile = exercise.animProfile,
                    defaultAngle = exercise.cameraAngle,
                    modifier = Modifier.padding(12.dp)
                )
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = ElectricCyan.copy(alpha = 0.12f)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Button(
                        onClick = onSpeak,
                        modifier = Modifier.weight(1f).testTag("speak_exercise_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = Color(0xFF001E28))
                    ) {
                        Icon(Icons.Default.VolumeUp, contentDescription = "Male AI Teacher voice explanation")
                        Spacer(Modifier.width(8.dp))
                        Text("Coach Arjun: ${exercise.name} 🔊", maxLines = 1, fontWeight = FontWeight.Bold)
                    }
                    if (isSpeaking || isSpeechPaused) {
                        IconButton(onClick = if (isSpeaking) onPauseSpeech else onReplaySpeech) {
                            Icon(if (isSpeaking) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = "Pause or resume narration")
                        }
                        IconButton(onClick = onReplaySpeech) {
                            Icon(Icons.Default.Replay, contentDescription = "Replay narration")
                        }
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onTrackCamera,
                    modifier = Modifier.weight(1f).height(52.dp).testTag("track_with_camera_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPulse, contentColor = Color(0xFF002111))
                ) {
                    Icon(Icons.Default.Videocam, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("LIVE CAMERA", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onOpenAiTutor,
                    modifier = Modifier.weight(1f).height(52.dp)
                ) {
                    Icon(Icons.Default.SmartToy, contentDescription = null, tint = ElectricCyan)
                    Spacer(Modifier.width(6.dp))
                    Text("Ask AI Teacher", fontWeight = FontWeight.Bold)
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().border(1.dp, ChampionGold.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Exercise Duration Timer", style = MaterialTheme.typography.labelLarge, color = ChampionGold, fontWeight = FontWeight.Bold)
                        Text(
                            "${DateUtils.formatTimerSeconds(remainingSeconds)} (${durationMins}m target)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = ElectricCyan
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { timerRunning = !timerRunning },
                            modifier = Modifier.height(44.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (timerRunning) ChampionGold else ElectricCyan,
                                contentColor = Color(0xFF001E28)
                            )
                        ) {
                            Icon(if (timerRunning) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (timerRunning) "Pause" else "Start", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = {
                                timerRunning = false
                                remainingSeconds = durationMins * 60
                            },
                            modifier = Modifier.height(44.dp)
                        ) {
                            Text("Reset")
                        }
                    }
                }
            }

            DetailInfoBlock("Beginner Estimate & Recommended", "$beginnerEta • ${exercise.recommendedSetsReps}")
            DetailInfoBlock("Target Muscles", exercise.muscles)
            DetailInfoBlock("Starting Position", exercise.startingPosition)
            DetailInfoBlock("Step-by-Step Form", exercise.instructions)
            DetailInfoBlock("Breathing", exercise.breathing)
            DetailInfoBlock("Common Mistakes", exercise.commonMistakes)
            DetailInfoBlock("Safety & Joint Care", exercise.safetyNotes)
            DetailInfoBlock("Prerequisites", exercise.prerequisites)
            DetailInfoBlock("Easier Alternative", exercise.easierAlternatives)
            DetailInfoBlock("Harder Progression", exercise.progressions)

            OutlinedButton(
                onClick = onDownloadOffline,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Download, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Download for Offline Play & Live Camera")
            }
        }
    }
}

@Composable
private fun DetailInfoBlock(label: String, content: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, style = MaterialTheme.typography.labelLarge, color = ElectricCyan, fontWeight = FontWeight.Bold)
            Text(content, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun OfflineDownloadsTab(
    downloads: List<DownloadedTrainingEntity>,
    onOpenPack: (DownloadedTrainingEntity) -> Unit,
    onPlayFirstCamera: (DownloadedTrainingEntity) -> Unit,
    onPlayFirstTutor: (DownloadedTrainingEntity) -> Unit,
    onDelete: (String) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Offline Playable Workouts & Live Camera", style = MaterialTheme.typography.titleMedium, color = ElectricCyan, fontWeight = FontWeight.Bold)
        Text(
            "Every downloaded workout or skill pack runs 100% offline — tap Live Camera to track reps locally or Male AI Teacher for voice coaching.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (downloads.isEmpty()) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
                Text(
                    "No downloaded workouts yet. Open any Exercise, Daily Workout, or Skill Roadmap and tap Download for Offline Play.",
                    modifier = Modifier.padding(16.dp),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(downloads, key = { it.id }) { dl ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, ElectricCyan.copy(alpha = 0.25f), RoundedCornerShape(18.dp))
                            .clickable { onOpenPack(dl) }
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(dl.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text("${dl.trainingType} • ${dl.exerciseCount} drills • ${dl.sizeKb} KB • ${dl.level}", style = MaterialTheme.typography.labelSmall, color = ChampionGold)
                                }
                                IconButton(onClick = { onDelete(dl.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete download", tint = CoralAlert)
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { onPlayFirstCamera(dl) },
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("offline_live_camera_${dl.id}"),
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPulse, contentColor = Color(0xFF002111))
                                ) {
                                    Icon(Icons.Default.Videocam, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Live Camera", fontWeight = FontWeight.Bold, maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = { onPlayFirstTutor(dl) },
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Icon(Icons.Default.VolumeUp, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("AI Teacher", maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OfflinePackPlayerDialog(
    pack: DownloadedTrainingEntity,
    onPlayCamera: (ExerciseEntity) -> Unit,
    onSpeakTeacher: (ExerciseEntity) -> Unit,
    onOpenAiTutor: () -> Unit,
    onDismiss: () -> Unit
) {
    val exercises = remember(pack.contentJson, pack.id) { parseOfflineExercises(pack) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(pack.title, fontWeight = FontWeight.Bold)
                Text("100% Offline Ready • Male AI Teacher + Camera", style = MaterialTheme.typography.labelSmall, color = EmeraldPulse)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                exercises.forEachIndexed { idx, ex ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("${idx + 1}. ${ex.name}", fontWeight = FontWeight.Bold, color = ElectricCyan)
                            Text(ex.recommendedSetsReps, style = MaterialTheme.typography.labelSmall, color = ChampionGold)
                            Text(ex.instructions, style = MaterialTheme.typography.bodySmall)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(
                                    onClick = { onPlayCamera(ex) },
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPulse, contentColor = Color(0xFF002111))
                                ) {
                                    Icon(Icons.Default.Videocam, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Camera", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = { onSpeakTeacher(ex) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Speak", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val first = exercises.firstOrNull()
                    if (first != null) onPlayCamera(first) else onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = Color(0xFF001E28))
            ) {
                Text("Start Live Camera")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = onOpenAiTutor) { Text("Ask AI Coach") }
                TextButton(onClick = onDismiss) { Text("Close") }
            }
        }
    )
}

fun parseOfflineExercises(pack: DownloadedTrainingEntity): List<ExerciseEntity> {
    return try {
        val arr = JSONArray(pack.contentJson)
        (0 until arr.length()).map { i ->
            val o: JSONObject = arr.getJSONObject(i)
            val name = o.optString("name").ifBlank { o.optString("title").ifBlank { "${pack.title} Drill ${i + 1}" } }
            val instr = o.optString("instructions").ifBlank { o.optString("description").ifBlank { "Perform with full control and proper alignment." } }
            ExerciseEntity(
                id = o.optString("id").ifBlank { "offline_${pack.id}_$i" },
                name = name,
                category = o.optString("category").ifBlank { "Full Body" },
                subcategory = o.optString("subcategory").ifBlank { "Offline Pack" },
                exerciseType = o.optString("exerciseType").ifBlank { "REP" },
                difficulty = o.optString("difficulty").ifBlank { pack.level },
                muscles = o.optString("muscles").ifBlank { "Full Body & Core" },
                equipment = o.optString("equipment").ifBlank { "Bodyweight" },
                startingPosition = o.optString("startingPosition").ifBlank { "Set a stable athletic base with shoulders packed and core braced." },
                instructions = instr,
                breathing = o.optString("breathing").ifBlank { "Inhale during lowering, exhale on exertion." },
                commonMistakes = o.optString("commonMistakes").ifBlank { "Cutting depth short or losing hip alignment." },
                safetyNotes = o.optString("safety").ifBlank { o.optString("safetyNotes").ifBlank { "Warm up wrists and shoulders before starting." } },
                prerequisites = o.optString("prerequisites").ifBlank { "Controlled warm-up" },
                progressions = o.optString("progressions").ifBlank { "Increase clean reps or pause at peak" },
                easierAlternatives = o.optString("easierAlternatives").ifBlank { "Incline or tempo-assisted variation" },
                recommendedSetsReps = o.optString("setsReps").ifBlank { "3 sets x 10 reps" },
                cameraAngle = o.optString("cameraAngle").ifBlank { "SIDE" },
                requiredLandmarks = o.optString("requiredLandmarks").ifBlank { "FULL_BODY" },
                animProfile = o.optString("animProfile").ifBlank { inferAnimProfileFromName(name) },
                isWarmUp = o.optBoolean("isWarmUp", false)
            )
        }
    } catch (_: Exception) {
        listOf(buildSyntheticExercise("offline_${pack.id}", pack.title, "Follow Coach Arjun with Live Camera."))
    }
}

private fun inferAnimProfileFromName(name: String): String {
    val n = name.lowercase()
    return when {
        "squat" in n -> "SQUAT"
        "pull" in n || "chin" in n -> "PULL_UP"
        "plank" in n -> "PLANK"
        "handstand" in n -> "HANDSTAND"
        "dip" in n -> "DIP"
        "lunge" in n -> "LUNGE"
        else -> "PUSH_UP"
    }
}

private fun buildSyntheticExercise(id: String, name: String, text: String) = ExerciseEntity(
    id = id,
    name = name,
    category = "Skill",
    subcategory = "Progression",
    exerciseType = "REP",
    difficulty = "Adaptive",
    muscles = "Full Body",
    equipment = "Bodyweight",
    startingPosition = text,
    instructions = text,
    breathing = "Steady controlled breathing",
    commonMistakes = "Rushing progression",
    safetyNotes = "Stop if sharp joint pain occurs",
    prerequisites = "Foundational prep",
    progressions = "Next stage",
    easierAlternatives = "Scaled drill",
    recommendedSetsReps = "3 sets x 10 reps",
    cameraAngle = "SIDE",
    requiredLandmarks = "FULL_BODY",
    animProfile = inferAnimProfileFromName(name),
    isWarmUp = false
)

@Composable
private fun ImportExercisesDialog(
    onDismiss: () -> Unit,
    onImport: (String) -> Unit
) {
    var jsonInput by remember {
        mutableStateOf(
            """[{"name":"Custom Weighted Scapular Dip","category":"Upper Body","subcategory":"Scapula","exerciseType":"Strength","difficulty":"Intermediate","muscles":"Lower Traps, Triceps","equipment":"Dip Bars","instructions":"Depress shoulders down cleanly with straight arms and return smoothly.","animProfile":"DIP"}]"""
        )
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Import Exercise Dataset (JSON)") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Paste a JSON array of exercises to expand your offline library:", style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(
                    value = jsonInput,
                    onValueChange = { jsonInput = it },
                    minLines = 5,
                    maxLines = 8,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onImport(jsonInput) }) { Text("Import") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
