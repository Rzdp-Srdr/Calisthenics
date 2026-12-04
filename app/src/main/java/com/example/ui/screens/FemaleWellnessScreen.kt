package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.WaterLogEntity
import com.example.data.remote.GenderOption
import com.example.data.remote.UserProfileDoc
import com.example.domain.CyclePhase
import com.example.domain.FemaleWellnessEngine
import com.example.ui.theme.ChampionGold
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldPulse
import com.example.ui.theme.VioletFocus
import com.example.util.DateUtils
import kotlinx.coroutines.delay

@Composable
fun FemaleWellnessOverlayScreen(
    profile: UserProfileDoc?,
    todayIso: String,
    waterLogs: List<WaterLogEntity>,
    onLogPeriodStartedToday: () -> Unit,
    onUpdateCycleAndSos: (cycleLen: Int, periodLen: Int, sosNumber: String) -> Unit,
    onAddWater: (Int) -> Unit,
    onSpeakCue: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    // Hard safety guard: strictly women-only feature
    if (GenderOption.fromId(profile?.gender) != GenderOption.FEMALE) {
        LaunchedEffect(Unit) { onBack() }
        return
    }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Text(
                    "Women's Periodic Circle & SOS",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color(0xFFFF7AA8),
                    fontWeight = FontWeight.Bold
                )
            }
            FemaleWellnessTabContent(
                profile = profile,
                todayIso = todayIso,
                waterLogs = waterLogs,
                onLogPeriodStartedToday = onLogPeriodStartedToday,
                onUpdateCycleAndSos = onUpdateCycleAndSos,
                onAddWater = onAddWater,
                onSpeakCue = onSpeakCue
            )
        }
    }
}

@Composable
fun FemaleWellnessTabContent(
    profile: UserProfileDoc?,
    todayIso: String,
    waterLogs: List<WaterLogEntity>,
    onLogPeriodStartedToday: () -> Unit,
    onUpdateCycleAndSos: (cycleLen: Int, periodLen: Int, sosNumber: String) -> Unit,
    onAddWater: (Int) -> Unit,
    onSpeakCue: (String) -> Unit
) {
    // Hard women-only guard
    if (GenderOption.fromId(profile?.gender) != GenderOption.FEMALE) return

    val context = LocalContext.current
    val rosePink = Color(0xFFFF7AA8)

    val snapshot = remember(
        profile?.periodLastStartIso,
        profile?.cycleLengthDays,
        profile?.periodLengthDays,
        todayIso
    ) {
        FemaleWellnessEngine.calculateCycleSnapshot(
            periodLastStartIso = profile?.periodLastStartIso.orEmpty(),
            cycleLengthDaysRaw = profile?.cycleLengthDays ?: 28L,
            periodLengthDaysRaw = profile?.periodLengthDays ?: 5L,
            todayIso = todayIso
        )
    }

    var cycleLenDraft by remember(profile?.cycleLengthDays) {
        mutableIntStateOf((profile?.cycleLengthDays ?: 28L).toInt().coerceIn(20, 45))
    }
    var periodLenDraft by remember(profile?.periodLengthDays) {
        mutableIntStateOf((profile?.periodLengthDays ?: 5L).toInt().coerceIn(2, 10))
    }
    var sosDraft by remember(profile?.sosContactNumber) {
        mutableStateOf(profile?.sosContactNumber.orEmpty())
    }

    var activeReliefPoseId by remember { mutableStateOf<String?>(null) }
    var reliefRemainingSec by remember { mutableIntStateOf(0) }
    var reliefRunning by remember { mutableStateOf(false) }

    LaunchedEffect(reliefRunning, activeReliefPoseId) {
        while (reliefRunning && reliefRemainingSec > 0) {
            delay(1000L)
            reliefRemainingSec--
        }
        if (reliefRunning && reliefRemainingSec == 0) {
            reliefRunning = false
            onSpeakCue("Period relief stretch complete. Stay warm and sip water.")
        }
    }

    fun launchDialer(rawNumber: String) {
        val clean = rawNumber.filter { it.isDigit() || it == '+' }.trim()
        if (clean.isEmpty()) return
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$clean"))
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
        }
    }

    val phaseColor = when (snapshot.phase) {
        CyclePhase.MENSTRUAL -> rosePink
        CyclePhase.FOLLICULAR -> EmeraldPulse
        CyclePhase.OVULATORY -> ChampionGold
        CyclePhase.LUTEAL -> VioletFocus
    }

    val todayWater = waterLogs.firstOrNull { it.dateIso == todayIso }
    val waterCurrentMl = todayWater?.amountMl ?: 0
    val baseWaterGoal = (todayWater?.goalMl ?: (profile?.waterGoalMl?.toInt() ?: 2500))
    val recommendedGoalWithBoost = baseWaterGoal + snapshot.phase.hydrationBonusMl

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Periodic Circle Ring Card
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.5.dp, phaseColor.copy(alpha = 0.5f), RoundedCornerShape(22.dp))
                .testTag("female_periodic_circle_card")
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    "Periodic Circle Tracker",
                    style = MaterialTheme.typography.titleMedium,
                    color = rosePink,
                    fontWeight = FontWeight.Bold
                )

                Box(modifier = Modifier.size(176.dp), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
                        drawArc(
                            color = phaseColor.copy(alpha = 0.18f),
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(width = 18.dp.toPx(), cap = StrokeCap.Round)
                        )
                        val periodSweep = (snapshot.periodLengthDays.toFloat() / snapshot.cycleLengthDays.toFloat()) * 360f
                        drawArc(
                            color = rosePink.copy(alpha = 0.55f),
                            startAngle = -90f,
                            sweepAngle = periodSweep,
                            useCenter = false,
                            style = Stroke(width = 18.dp.toPx(), cap = StrokeCap.Round)
                        )
                        val progressSweep = if (snapshot.hasLoggedStart) {
                            (snapshot.cycleDay.toFloat() / snapshot.cycleLengthDays.toFloat()) * 360f
                        } else 45f
                        drawArc(
                            color = phaseColor,
                            startAngle = -90f,
                            sweepAngle = progressSweep,
                            useCenter = false,
                            style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (snapshot.hasLoggedStart) "Day ${snapshot.cycleDay}" else "Track Cycle",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = phaseColor
                        )
                        Text(
                            text = snapshot.phase.title,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (snapshot.hasLoggedStart) {
                                "Next in ${snapshot.daysUntilNextPeriod}d"
                            } else {
                                "Tap below to log start"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Text(snapshot.phase.summary, style = MaterialTheme.typography.bodySmall)
                Surface(
                    color = phaseColor.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        snapshot.phase.trainingGuidance,
                        style = MaterialTheme.typography.labelMedium,
                        color = phaseColor,
                        modifier = Modifier.padding(10.dp)
                    )
                }

                Button(
                    onClick = onLogPeriodStartedToday,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("log_period_today_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = rosePink, contentColor = Color(0xFF280010))
                ) {
                    Icon(Icons.Default.Favorite, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Period Started Today", fontWeight = FontWeight.Bold)
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Cycle: ${cycleLenDraft}d", style = MaterialTheme.typography.labelMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(onClick = { cycleLenDraft = (cycleLenDraft - 1).coerceIn(20, 45) }) { Text("-1") }
                            OutlinedButton(onClick = { cycleLenDraft = (cycleLenDraft + 1).coerceIn(20, 45) }) { Text("+1") }
                        }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Period: ${periodLenDraft}d", style = MaterialTheme.typography.labelMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(onClick = { periodLenDraft = (periodLenDraft - 1).coerceIn(2, 10) }) { Text("-1") }
                            OutlinedButton(onClick = { periodLenDraft = (periodLenDraft + 1).coerceIn(2, 10) }) { Text("+1") }
                        }
                    }
                }
                OutlinedButton(
                    onClick = { onUpdateCycleAndSos(cycleLenDraft, periodLenDraft, sosDraft) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Save Cycle Lengths")
                }
            }
        }

        // 2. Period & Cycle Water Intake Boost Card
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.WaterDrop, contentDescription = null, tint = ElectricCyan)
                    Text("Cycle Hydration Boost", style = MaterialTheme.typography.titleMedium, color = ElectricCyan, fontWeight = FontWeight.Bold)
                }
                Text(
                    "Today: $waterCurrentMl ml • Recommended with +${snapshot.phase.hydrationBonusMl} ml ${snapshot.phase.title} hydration boost: $recommendedGoalWithBoost ml",
                    style = MaterialTheme.typography.bodySmall
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { onAddWater(250) },
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text("+250 ml Water")
                    }
                    Button(
                        onClick = { onAddWater(500) },
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text("+500 ml Water")
                    }
                }
            }
        }

        // 3. Gentle Period-Relief Exercises (Women-Only)
        Text("Period Cramps Relief Exercises", style = MaterialTheme.typography.titleMedium, color = EmeraldPulse, fontWeight = FontWeight.Bold)
        FemaleWellnessEngine.periodReliefPoses.forEach { pose ->
            val isThisActive = activeReliefPoseId == pose.id
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (isThisActive) rosePink.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surface
                ),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.SelfImprovement, contentDescription = null, tint = rosePink)
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text("${pose.title} (${pose.sanskritName})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    "Duration: ${DateUtils.formatTimerSeconds(if (isThisActive) reliefRemainingSec else pose.durationSeconds)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = EmeraldPulse
                                )
                            }
                        }
                        IconButton(onClick = {
                            onSpeakCue("${pose.title}. ${pose.instructions}. ${pose.breathCue}")
                        }) {
                            Icon(Icons.Default.VolumeUp, contentDescription = "Voice guidance", tint = ElectricCyan)
                        }
                    }
                    Text(pose.targetBenefit, style = MaterialTheme.typography.labelMedium, color = ChampionGold)
                    Text(pose.instructions, style = MaterialTheme.typography.bodySmall)
                    Text("Breath: ${pose.breathCue}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                    Button(
                        onClick = {
                            if (isThisActive) {
                                reliefRunning = !reliefRunning
                            } else {
                                activeReliefPoseId = pose.id
                                reliefRemainingSec = pose.durationSeconds
                                reliefRunning = true
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isThisActive && reliefRunning) ChampionGold else EmeraldPulse,
                            contentColor = Color(0xFF002111)
                        )
                    ) {
                        Icon(
                            if (isThisActive && reliefRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = null
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            when {
                                isThisActive && reliefRunning -> "Pause Pose (${DateUtils.formatTimerSeconds(reliefRemainingSec)})"
                                isThisActive && reliefRemainingSec > 0 -> "Resume Pose (${DateUtils.formatTimerSeconds(reliefRemainingSec)})"
                                else -> "Start ${pose.durationSeconds / 60}m Relief Timer"
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // 4. Women-Only Emergency SOS Helpline Card (uses safe ACTION_DIAL, zero dangerous permissions)
        Card(
            colors = CardDefaults.cardColors(containerColor = CoralAlert.copy(alpha = 0.12f)),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.5.dp, CoralAlert.copy(alpha = 0.6f), RoundedCornerShape(20.dp))
                .testTag("female_sos_helpline_card")
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.LocalHospital, contentDescription = null, tint = CoralAlert)
                    Text("Women's Emergency SOS Helpline", style = MaterialTheme.typography.titleMedium, color = CoralAlert, fontWeight = FontWeight.Bold)
                }
                Text(
                    "One-tap opens your phone dialer immediately — fast and safe anytime.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                FemaleWellnessEngine.helplines.forEach { line ->
                    Button(
                        onClick = { launchDialer(line.number) },
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("sos_dial_${line.number}"),
                        colors = ButtonDefaults.buttonColors(containerColor = CoralAlert, contentColor = Color.White)
                    ) {
                        Icon(Icons.Default.Call, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("SOS ${line.number} — ${line.label}", fontWeight = FontWeight.Bold)
                    }
                }

                OutlinedTextField(
                    value = sosDraft,
                    onValueChange = { sosDraft = it.filter { ch -> ch.isDigit() || ch == '+' || ch == ' ' }.take(20) },
                    label = { Text("Trusted Emergency Contact Number") },
                    placeholder = { Text("+91 98XXXXXXXX") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { onUpdateCycleAndSos(cycleLenDraft, periodLenDraft, sosDraft) },
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text("Save Number")
                    }
                    Button(
                        onClick = { launchDialer(sosDraft) },
                        enabled = sosDraft.any { it.isDigit() },
                        modifier = Modifier.weight(1f).height(48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ChampionGold, contentColor = Color(0xFF1F1600))
                    ) {
                        Icon(Icons.Default.Call, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Dial Trusted", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
