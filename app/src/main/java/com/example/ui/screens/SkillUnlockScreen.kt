package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Videocam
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.SkillProgressEntity
import com.example.data.remote.CalisthenicsLevel
import com.example.data.remote.UserProfileDoc
import com.example.domain.SkillRoadmapEngine
import com.example.domain.SkillStage
import com.example.ui.components.StickmanTeacherCanvas
import com.example.ui.theme.ChampionGold
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldPulse
import com.example.util.DateUtils
import kotlinx.coroutines.delay

@Composable
fun SkillUnlockOverlayScreen(
    skills: List<SkillProgressEntity>,
    userProfile: UserProfileDoc? = null,
    downloadedTitles: Set<String> = emptySet(),
    onUnlockSkill: (String) -> Unit,
    onToggleStage: (SkillProgressEntity, Int) -> Unit,
    onAddStagePracticeTime: (String, Int, Int) -> Unit = { _, _, _ -> },
    onDownloadSkill: (SkillProgressEntity) -> Unit,
    onDownloadSkillByName: (String) -> Unit = {},
    onSpeakCue: (String) -> Unit,
    onLaunchStageCamera: ((SkillStage) -> Unit)? = null,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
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
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Text("Skill Roadmaps", style = MaterialTheme.typography.titleLarge, color = ElectricCyan)
            }
            SkillUnlockContent(
                skills = skills,
                userProfile = userProfile,
                downloadedTitles = downloadedTitles,
                onUnlockSkill = onUnlockSkill,
                onToggleStage = onToggleStage,
                onAddStagePracticeTime = onAddStagePracticeTime,
                onDownloadSkill = onDownloadSkill,
                onDownloadSkillByName = onDownloadSkillByName,
                onSpeakCue = onSpeakCue,
                onLaunchStageCamera = onLaunchStageCamera
            )
        }
    }
}

@Composable
fun SkillUnlockContent(
    skills: List<SkillProgressEntity>,
    userProfile: UserProfileDoc? = null,
    downloadedTitles: Set<String> = emptySet(),
    onUnlockSkill: (String) -> Unit,
    onToggleStage: (SkillProgressEntity, Int) -> Unit,
    onAddStagePracticeTime: (String, Int, Int) -> Unit = { _, _, _ -> },
    onDownloadSkill: (SkillProgressEntity) -> Unit,
    onDownloadSkillByName: (String) -> Unit = {},
    onSpeakCue: (String) -> Unit,
    onLaunchStageCamera: ((SkillStage) -> Unit)? = null
) {
    var expandedSkillName by remember { mutableStateOf<String?>(null) }
    var pendingExpandSkillName by remember { mutableStateOf<String?>(null) }
    val userLevel = CalisthenicsLevel.fromId(userProfile?.level)

    var timerSkillId by remember { mutableStateOf<String?>(null) }
    var timerStageIdx by remember { mutableIntStateOf(-1) }
    var timerRequiredSec by remember { mutableIntStateOf(0) }
    var timerBasePracticedSec by remember { mutableIntStateOf(0) }
    var timerUnsavedDeltaSec by remember { mutableIntStateOf(0) }
    var timerRunning by remember { mutableStateOf(false) }

    fun flushPendingPractice() {
        val sId = timerSkillId
        val stIdx = timerStageIdx
        val delta = timerUnsavedDeltaSec
        if (sId != null && stIdx >= 0 && delta > 0) {
            onAddStagePracticeTime(sId, stIdx, delta)
            timerBasePracticedSec += delta
            timerUnsavedDeltaSec = 0
        }
    }

    LaunchedEffect(skills, pendingExpandSkillName) {
        val pending = pendingExpandSkillName ?: return@LaunchedEffect
        if (skills.any { it.skillName.equals(pending, ignoreCase = true) }) {
            expandedSkillName = pending
            pendingExpandSkillName = null
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            flushPendingPractice()
        }
    }

    LaunchedEffect(timerRunning, timerSkillId, timerStageIdx) {
        while (timerRunning && timerSkillId != null && timerStageIdx >= 0) {
            delay(1000L)
            timerUnsavedDeltaSec++
            val totalPracticed = timerBasePracticedSec + timerUnsavedDeltaSec
            if (totalPracticed >= timerRequiredSec || timerUnsavedDeltaSec >= 5) {
                val sId = timerSkillId
                val stIdx = timerStageIdx
                val delta = timerUnsavedDeltaSec
                if (sId != null && stIdx >= 0 && delta > 0) {
                    onAddStagePracticeTime(sId, stIdx, delta)
                    timerBasePracticedSec += delta
                    timerUnsavedDeltaSec = 0
                }
            }
            if (totalPracticed >= timerRequiredSec) {
                timerRunning = false
                onSpeakCue("Required stage time completed! You can now mark this stage complete to unlock the next stage.")
            }
        }
    }

    val allCatalogNames = remember(skills) {
        val extras = skills.map { it.skillName }.filter { name ->
            SkillRoadmapEngine.featuredSkills.none { it.equals(name, ignoreCase = true) }
        }
        SkillRoadmapEngine.featuredSkills + extras
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, ElectricCyan.copy(alpha = 0.25f), RoundedCornerShape(20.dp))
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Star, contentDescription = null, tint = ChampionGold)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "ALL CALISTHENICS SKILLS (${allCatalogNames.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = ChampionGold,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    "Tap Open on any skill to train stage-by-stage, or Download to save it offline. Each stage stays locked until you finish its required practice timer or Live Camera duration.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        allCatalogNames.forEach { skillName ->
            val existingSkill = skills.firstOrNull { it.skillName.equals(skillName, ignoreCase = true) }
            val timeline = remember(skillName) { SkillRoadmapEngine.getSkillTimeline(skillName) }
            val isExpanded = expandedSkillName.equals(skillName, ignoreCase = true)
            val isDownloaded = downloadedTitles.any {
                it.equals("${skillName} Roadmap", ignoreCase = true) || it.equals(skillName, ignoreCase = true)
            }
            val pct = existingSkill?.completionPercent ?: 0
            val slugTag = skillName.lowercase().replace(Regex("[^a-z0-9]+"), "_")

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = if (isExpanded) 1.5.dp else 1.dp,
                        color = if (isExpanded) ElectricCyan.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(18.dp)
                    )
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(skillName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                "${timeline.tierLabel} • ${timeline.totalTimeline}",
                                style = MaterialTheme.typography.labelMedium,
                                color = ChampionGold
                            )
                            Text(
                                if (existingSkill != null) "Active Step: ${existingSkill.startStage}" else timeline.foundationSummary,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (existingSkill != null) ElectricCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            color = if (pct >= 100) EmeraldPulse.copy(alpha = 0.2f) else ChampionGold.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                "$pct%",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (pct >= 100) EmeraldPulse else ChampionGold,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    LinearProgressIndicator(
                        progress = { (pct / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape),
                        color = if (pct >= 100) EmeraldPulse else ElectricCyan,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )

                    // Direct Open & Download Buttons for every skill up front
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = {
                                if (existingSkill == null) {
                                    pendingExpandSkillName = skillName
                                    onUnlockSkill(skillName)
                                } else {
                                    expandedSkillName = if (isExpanded) null else skillName
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .testTag("open_skill_$slugTag"),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = if (isExpanded) ElectricCyan else ElectricCyan.copy(alpha = 0.16f),
                                contentColor = if (isExpanded) Color(0xFF001E28) else ElectricCyan
                            )
                        ) {
                            Icon(
                                if (isExpanded) Icons.Default.ExpandLess else Icons.Default.FolderOpen,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                if (isExpanded) "Close" else "Open",
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                if (existingSkill != null) {
                                    onDownloadSkill(existingSkill)
                                } else {
                                    onDownloadSkillByName(skillName)
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .testTag("download_skill_$slugTag")
                        ) {
                            Icon(
                                if (isDownloaded) Icons.Default.DownloadDone else Icons.Default.Download,
                                contentDescription = null,
                                tint = if (isDownloaded) EmeraldPulse else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                if (isDownloaded) "Saved ✓" else "Download",
                                color = if (isDownloaded) EmeraldPulse else MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }

                    if (isExpanded && existingSkill != null) {
                        val stages = remember(existingSkill.stagesJson) {
                            SkillRoadmapEngine.parseStages(existingSkill.stagesJson)
                        }
                        val guidance = remember(existingSkill.skillName, userLevel, userProfile) {
                            SkillRoadmapEngine.buildLevelCapabilityGuidance(existingSkill.skillName, userLevel, userProfile)
                        }

                        Surface(
                            color = ChampionGold.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, ChampionGold.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    "Your Level Check & Safe Capabilities",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ChampionGold,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(guidance, style = MaterialTheme.typography.bodySmall)
                            }
                        }

                        stages.forEachIndexed { idx, st ->
                            val isSeqUnlocked = SkillRoadmapEngine.canCompleteStage(stages, idx)
                            val isSeqLocked = !st.completed && !isSeqUnlocked
                            val isThisTimerActive = timerSkillId == existingSkill.id && timerStageIdx == idx
                            val livePracticedSec = if (isThisTimerActive) {
                                maxOf(st.practicedSeconds, timerBasePracticedSec + timerUnsavedDeltaSec)
                            } else {
                                st.practicedSeconds
                            }
                            val reqSec = st.requiredSeconds.coerceAtLeast(60)
                            val remainingSec = (reqSec - livePracticedSec).coerceAtLeast(0)
                            val isDurationMet = remainingSec == 0

                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = when {
                                        st.completed -> EmeraldPulse.copy(alpha = 0.10f)
                                        isSeqUnlocked -> ElectricCyan.copy(alpha = 0.09f)
                                        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                                    }
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(
                                        width = if (idx == existingSkill.currentStageIndex && isSeqUnlocked) 1.5.dp else 1.dp,
                                        color = when {
                                            st.completed -> EmeraldPulse.copy(alpha = 0.4f)
                                            isSeqUnlocked -> ElectricCyan.copy(alpha = 0.45f)
                                            else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                                        },
                                        shape = RoundedCornerShape(14.dp)
                                    )
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable {
                                                    flushPendingPractice()
                                                    onToggleStage(existingSkill, idx)
                                                }
                                        ) {
                                            Icon(
                                                imageVector = when {
                                                    st.completed -> Icons.Default.CheckCircle
                                                    isSeqLocked || !isDurationMet -> Icons.Default.Lock
                                                    else -> Icons.Default.RadioButtonUnchecked
                                                },
                                                contentDescription = if (isSeqLocked || !isDurationMet) "Locked stage" else "Toggle stage completion",
                                                tint = when {
                                                    st.completed -> EmeraldPulse
                                                    isSeqLocked -> CoralAlert
                                                    !isDurationMet -> ChampionGold
                                                    else -> ElectricCyan
                                                }
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Column {
                                                Text(
                                                    "Stage ${idx + 1}: ${st.title}",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isSeqLocked) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                                                )
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    Icon(Icons.Default.Schedule, contentDescription = null, tint = ChampionGold, modifier = Modifier.size(13.dp))
                                                    Text(
                                                        "${st.durationEstimate} • ${st.sessionMinutes} min required" + if (isSeqLocked) " (LOCKED — Finish Stage $idx)" else "",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (isSeqLocked) CoralAlert else ChampionGold
                                                    )
                                                }
                                            }
                                        }
                                        IconButton(onClick = { onSpeakCue("${st.title}. ${st.description}. Criteria: ${st.completionCriteria}. Required duration: ${st.sessionMinutes} minutes. Safety: ${st.safetyCue}") }) {
                                            Icon(Icons.Default.VolumeUp, contentDescription = "Speak stage guide", tint = ElectricCyan, modifier = Modifier.size(20.dp))
                                        }
                                    }

                                    if (idx == existingSkill.currentStageIndex) {
                                        Box(modifier = Modifier.fillMaxWidth().height(150.dp)) {
                                            StickmanTeacherCanvas(
                                                animProfile = st.animProfile,
                                                isPlaying = true,
                                                speedMultiplier = 0.85f,
                                                viewAngle = st.cameraAngle,
                                                showAlignmentGuides = true,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                    }

                                    Text(st.description, style = MaterialTheme.typography.bodySmall)
                                    Text("Goal: ${st.completionCriteria}", style = MaterialTheme.typography.labelSmall, color = EmeraldPulse)
                                    Text("Safety: ${st.safetyCue}", style = MaterialTheme.typography.labelSmall, color = ChampionGold)

                                    // Practice Duration Gate Indicator
                                    if (!isSeqLocked) {
                                        Surface(
                                            color = if (isDurationMet) EmeraldPulse.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text(
                                                        if (isDurationMet) "Required Duration Completed ✓" else "Time Practiced",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (isDurationMet) EmeraldPulse else ElectricCyan,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    Text(
                                                        "${DateUtils.formatTimerSeconds(livePracticedSec.coerceAtMost(reqSec))} / ${DateUtils.formatTimerSeconds(reqSec)}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (isDurationMet) EmeraldPulse else ChampionGold,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                                LinearProgressIndicator(
                                                    progress = { (livePracticedSec.toFloat() / reqSec).coerceIn(0f, 1f) },
                                                    modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape),
                                                    color = if (isDurationMet) EmeraldPulse else ChampionGold
                                                )
                                            }
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            OutlinedButton(
                                                onClick = {
                                                    if (isThisTimerActive) {
                                                        if (timerRunning) {
                                                            timerRunning = false
                                                            flushPendingPractice()
                                                        } else {
                                                            timerBasePracticedSec = st.practicedSeconds
                                                            timerUnsavedDeltaSec = 0
                                                            timerRunning = true
                                                        }
                                                    } else {
                                                        flushPendingPractice()
                                                        timerSkillId = existingSkill.id
                                                        timerStageIdx = idx
                                                        timerRequiredSec = reqSec
                                                        timerBasePracticedSec = st.practicedSeconds
                                                        timerUnsavedDeltaSec = 0
                                                        timerRunning = true
                                                    }
                                                },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(44.dp)
                                            ) {
                                                Icon(
                                                    if (isThisTimerActive && timerRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(Modifier.width(4.dp))
                                                Text(
                                                    when {
                                                        isThisTimerActive && timerRunning -> DateUtils.formatTimerSeconds(remainingSec)
                                                        isDurationMet -> "Done (${st.sessionMinutes}m)"
                                                        livePracticedSec > 0 -> "Resume (${DateUtils.formatTimerSeconds(remainingSec)})"
                                                        else -> "Start Timer (${st.sessionMinutes}m)"
                                                    },
                                                    style = MaterialTheme.typography.labelMedium,
                                                    maxLines = 1
                                                )
                                            }
                                            if (onLaunchStageCamera != null) {
                                                OutlinedButton(
                                                    onClick = {
                                                        flushPendingPractice()
                                                        timerRunning = false
                                                        onLaunchStageCamera(st)
                                                    },
                                                    modifier = Modifier
                                                        .weight(0.9f)
                                                        .height(44.dp)
                                                ) {
                                                    Icon(Icons.Default.Videocam, contentDescription = null, tint = EmeraldPulse, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("Camera", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                                                }
                                            }
                                        }

                                        Button(
                                            onClick = {
                                                flushPendingPractice()
                                                timerRunning = false
                                                onToggleStage(existingSkill, idx)
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(44.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = when {
                                                    st.completed -> MaterialTheme.colorScheme.surfaceVariant
                                                    isDurationMet -> EmeraldPulse
                                                    else -> MaterialTheme.colorScheme.surfaceVariant
                                                },
                                                contentColor = when {
                                                    st.completed -> MaterialTheme.colorScheme.onSurface
                                                    isDurationMet -> Color(0xFF002111)
                                                    else -> ChampionGold
                                                }
                                            )
                                        ) {
                                            if (!st.completed && !isDurationMet) {
                                                Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(6.dp))
                                            }
                                            Text(
                                                when {
                                                    st.completed -> "Completed ✓ (Tap to Re-open)"
                                                    isDurationMet -> "Mark Stage ${idx + 1} Complete & Unlock Next"
                                                    else -> "Locked • ${DateUtils.formatTimerSeconds(remainingSec)} remaining"
                                                },
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
