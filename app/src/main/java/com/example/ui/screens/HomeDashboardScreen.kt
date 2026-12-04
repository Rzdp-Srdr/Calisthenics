package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.SyncProblem
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.CalendarDayEntity
import com.example.data.local.DietChartEntity
import com.example.data.local.MeditationLogEntity
import com.example.data.local.SkillProgressEntity
import com.example.data.local.SleepLogEntity
import com.example.data.local.StudyLogEntity
import com.example.data.local.WaterLogEntity
import com.example.data.local.WorkoutLogEntity
import com.example.data.remote.CalisthenicsLevel
import com.example.data.remote.GenderOption
import com.example.data.remote.UserProfileDoc
import com.example.domain.BodyPartFocus
import com.example.domain.EquipmentCatalog
import com.example.domain.EquipmentOption
import com.example.domain.FemaleWellnessEngine
import com.example.domain.WeekdaySlot
import com.example.domain.WeeklySplitEngine
import com.example.domain.WorkoutFocus
import com.example.ui.components.AthleteAvatarBadge
import com.example.ui.theme.ChampionGold
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldPulse
import com.example.ui.theme.VioletFocus
import com.example.util.DateUtils
import com.example.util.SyncStatus

@Composable
fun HomeDashboardScreen(
    profile: UserProfileDoc?,
    syncStatus: SyncStatus,
    lastSyncError: String? = null,
    currentDateTime: String,
    todayIso: String,
    selectedFocus: WorkoutFocus,
    selectedEquipment: Set<EquipmentOption> = setOf(EquipmentOption.NO_EQUIPMENT),
    weeklySchedule: Map<WeekdaySlot, BodyPartFocus> = WeeklySplitEngine.defaultSchedule(),
    calendarDays: List<CalendarDayEntity>,
    workouts: List<WorkoutLogEntity>,
    skills: List<SkillProgressEntity>,
    sleepLogs: List<SleepLogEntity>,
    waterLogs: List<WaterLogEntity>,
    studyLogs: List<StudyLogEntity>,
    meditationLogs: List<MeditationLogEntity>,
    dietCharts: List<DietChartEntity>,
    onSelectFocus: (WorkoutFocus) -> Unit,
    onToggleEquipment: (EquipmentOption) -> Unit = {},
    onSelectWeekdaySplit: (WeekdaySlot, BodyPartFocus) -> Unit = { _, _ -> },
    onOpenFemaleWellness: () -> Unit = {},
    onStartToday: () -> Unit,
    onOpenLiveCameraQuick: () -> Unit,
    onOpenAiTutor: () -> Unit,
    onOpenSkillUnlock: () -> Unit,
    onOpenLifestyleTab: (Int) -> Unit,
    onOpenProgressCalendar: () -> Unit,
    onManualSync: () -> Unit
) {
    val nickname = profile?.nickname?.ifBlank { "Athlete" } ?: "Athlete"
    val level = CalisthenicsLevel.fromId(profile?.level)
    val todayDay = calendarDays.firstOrNull { it.dateIso == todayIso } ?: calendarDays.firstOrNull()
    val completedDaysCount = calendarDays.count { it.status == "COMPLETED" }

    val todayWater = waterLogs.firstOrNull { it.dateIso == todayIso }
    val waterGoal = todayWater?.goalMl ?: (profile?.waterGoalMl?.toInt() ?: 2500)
    val todaySleep = sleepLogs.firstOrNull { it.dateIso == todayIso }
    val todayStudyMins = studyLogs.filter { it.dateIso == todayIso }.sumOf { it.durationSeconds } / 60
    val todayMedMins = meditationLogs.filter { it.dateIso == todayIso }.sumOf { it.durationSeconds } / 60
    val todayReps = workouts.filter { it.dateIso == todayIso }.sumOf { it.correctReps }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier.widthIn(max = 720.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Header: Personalized Avatar + XP + Welcome + Live Date/Time + Sync Pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    AthleteAvatarBadge(
                        photoUrl = profile?.photoUrl.orEmpty(),
                        avatarId = profile?.avatarId ?: "spark",
                        nickname = nickname,
                        xp = profile?.xp ?: 0L,
                        adminRole = profile?.adminRole == true,
                        sizeDp = 48.dp
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Welcome, $nickname",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            if (profile?.adminRole == true) AdminPill()
                        }
                        Text(
                            text = "${profile?.username?.ifBlank { "@athlete" } ?: "@athlete"} • ${profile?.streakDays ?: 0}d streak",
                            style = MaterialTheme.typography.labelSmall,
                            color = ChampionGold
                        )
                        Text(
                            text = currentDateTime,
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricCyan
                        )
                    }
                }
                SyncStatusChip(status = syncStatus, onClick = onManualSync)
            }

            if (lastSyncError != null && syncStatus == SyncStatus.ATTENTION) {
                Surface(
                    color = CoralAlert.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, CoralAlert.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                        .clickable { onManualSync() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.SyncProblem, contentDescription = null, tint = CoralAlert, modifier = Modifier.size(18.dp))
                        Text(
                            text = "Cloud sync needs attention: $lastSyncError (Tap to retry)",
                            style = MaterialTheme.typography.bodySmall,
                            color = CoralAlert,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Hero START TODAY Card
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF0A2438), Color(0xFF10192B), Color(0xFF1B1910))
                        ),
                        RoundedCornerShape(24.dp)
                    )
                    .border(1.dp, ElectricCyan.copy(alpha = 0.45f), RoundedCornerShape(24.dp))
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "DAY ${todayDay?.dayNumber ?: 1} OF 30 • ${level.title.uppercase()}",
                                style = MaterialTheme.typography.labelMedium,
                                color = ChampionGold,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = selectedFocus.title,
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (profile?.programPaused == true) {
                            Surface(color = ChampionGold.copy(alpha = 0.2f), shape = RoundedCornerShape(10.dp)) {
                                Text("PAUSED", color = ChampionGold, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        WorkoutFocus.entries.forEach { focus ->
                            FilterChip(
                                selected = focus == selectedFocus,
                                onClick = { onSelectFocus(focus) },
                                label = {
                                    Text(
                                        focus.name.replace("_DAY", "").lowercase().replaceFirstChar { it.uppercase() },
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            )
                        }
                    }

                    // Active Training Equipment Filter Strip
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Equipment: ${EquipmentCatalog.describeSelection(selectedEquipment)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldPulse,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            EquipmentOption.entries.forEach { eq ->
                                FilterChip(
                                    selected = eq in selectedEquipment,
                                    onClick = { onToggleEquipment(eq) },
                                    label = { Text(eq.label, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                    }

                    Button(
                        onClick = onStartToday,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("start_today_button"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = Color(0xFF001E28))
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("START TODAY", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = onOpenLiveCameraQuick,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("home_live_camera_button")
                        ) {
                            Icon(Icons.Default.Videocam, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Live Camera", color = Color.White)
                        }
                        OutlinedButton(
                            onClick = onOpenAiTutor,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("home_ai_tutor_button")
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = ChampionGold, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("AI Tutor", color = Color.White)
                        }
                    }
                }
            }

            // 30-Day Training Calendar Preview Card
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenProgressCalendar() }
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = ElectricCyan)
                            Spacer(Modifier.width(8.dp))
                            Text("30-Day Training Calendar", style = MaterialTheme.typography.titleMedium)
                        }
                        Text("$completedDaysCount/30 Done", style = MaterialTheme.typography.labelLarge, color = EmeraldPulse)
                    }
                    LinearProgressIndicator(
                        progress = { (completedDaysCount / 30f).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
                        color = EmeraldPulse
                    )
                    Text(
                        text = "Today (${DateUtils.formatShortDate(todayIso)}): ${todayDay?.workoutSummary ?: "Adaptive Bodyweight Session"} • $todayReps clean reps logged today",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Skill Progress & Unlock Card
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenSkillUnlock() }
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.FitnessCenter, contentDescription = null, tint = ChampionGold)
                            Spacer(Modifier.width(8.dp))
                            Text("Skill Roadmaps & Unlocks", style = MaterialTheme.typography.titleMedium)
                        }
                        Text("Unlock New →", style = MaterialTheme.typography.labelLarge, color = ElectricCyan)
                    }
                    if (skills.isEmpty()) {
                        Text(
                            "Tap to unlock custom step-by-step roadmaps (Handstand, Muscle-up, Planche, Front Lever, Pistol Squat).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        skills.take(2).forEach { sk ->
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(sk.skillName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                    Text("${sk.completionPercent}%", style = MaterialTheme.typography.labelMedium, color = ChampionGold)
                                }
                                LinearProgressIndicator(
                                    progress = { (sk.completionPercent / 100f).coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                                    color = ChampionGold
                                )
                            }
                        }
                    }
                }
            }

            // Monday-Sunday Body-Part Split Planner Card
            val todaySlot = WeekdaySlot.today()
            var selectedSplitDay by remember(todaySlot) { mutableStateOf(todaySlot) }
            val currentDayFocus = weeklySchedule[selectedSplitDay] ?: BodyPartFocus.FULL_BODY

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, ElectricCyan.copy(alpha = 0.25f), RoundedCornerShape(20.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Weekly Body-Part Split (Mon–Sun)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            "${selectedSplitDay.fullLabel}: ${currentDayFocus.label}",
                            style = MaterialTheme.typography.labelMedium,
                            color = ElectricCyan,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        WeekdaySlot.entries.forEach { day ->
                            val isToday = day == todaySlot
                            val assigned = weeklySchedule[day] ?: BodyPartFocus.FULL_BODY
                            FilterChip(
                                selected = day == selectedSplitDay,
                                onClick = { selectedSplitDay = day },
                                label = {
                                    Text(
                                        "${if (isToday) "Today " else ""}${day.shortLabel}: ${assigned.label.substringBefore(" ")}",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            )
                        }
                    }
                    Text(
                        "Assign focus for ${selectedSplitDay.fullLabel}:",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        BodyPartFocus.entries.forEach { part ->
                            FilterChip(
                                selected = part == currentDayFocus,
                                onClick = { onSelectWeekdaySplit(selectedSplitDay, part) },
                                label = { Text(part.label, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
            }

            // Strictly Women-Only Periodic Circle, Period Relief & Emergency SOS Card
            if (GenderOption.fromId(profile?.gender) == GenderOption.FEMALE) {
                val cycleSnap = remember(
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
                val rosePink = Color(0xFFFF7AA8)
                Card(
                    colors = CardDefaults.cardColors(containerColor = rosePink.copy(alpha = 0.12f)),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, rosePink.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
                        .clickable { onOpenFemaleWellness() }
                        .testTag("home_female_wellness_card")
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.Favorite, contentDescription = null, tint = rosePink)
                                Text("Women's Periodic Circle & SOS", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = rosePink)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Default.LocalHospital, contentDescription = null, tint = CoralAlert, modifier = Modifier.size(16.dp))
                                Text("SOS Ready", style = MaterialTheme.typography.labelSmall, color = CoralAlert, fontWeight = FontWeight.Bold)
                            }
                        }
                        val cycleSummaryText = if (cycleSnap.hasLoggedStart) {
                            "Day ${cycleSnap.cycleDay}/${cycleSnap.cycleLengthDays} • ${cycleSnap.phase.title} • Next in ${cycleSnap.daysUntilNextPeriod}d • +${cycleSnap.phase.hydrationBonusMl} ml hydration"
                        } else {
                            "Log your period start date to track cycle phase • +${cycleSnap.phase.hydrationBonusMl} ml hydration tip"
                        }
                        Text(
                            text = cycleSummaryText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Tap for Periodic Circle ring, Period-Relief gentle poses & emergency SOS helplines (112 / 181 / 1091) →",
                            style = MaterialTheme.typography.labelMedium,
                            color = ElectricCyan
                        )
                    }
                }
            }

            // Lifestyle Grid Cards (Sleep, Water, Diet, Study, Meditation)
            Text("Daily Lifestyle & Recovery", style = MaterialTheme.typography.titleMedium)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                LifestyleTileCard(
                    title = "Sleep",
                    value = todaySleep?.let { DateUtils.formatDurationMinutes(it.durationMinutes) } ?: "Log Sleep",
                    subtitle = todaySleep?.let { "${it.bedtimeLabel}–${it.wakeTimeLabel}" } ?: "7.5–9h target",
                    icon = Icons.Default.Bedtime,
                    accent = VioletFocus,
                    onClick = { onOpenLifestyleTab(0) },
                    modifier = Modifier.weight(1f).testTag("home_sleep_card")
                )
                LifestyleTileCard(
                    title = "Water Intake",
                    value = "${todayWater?.amountMl ?: 0} ml",
                    subtitle = "Goal: ${waterGoal} ml",
                    icon = Icons.Default.WaterDrop,
                    accent = ElectricCyan,
                    onClick = { onOpenLifestyleTab(1) },
                    modifier = Modifier.weight(1f).testTag("home_water_card")
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                LifestyleTileCard(
                    title = "AI Diet Chart",
                    value = dietCharts.firstOrNull()?.preference ?: "Indian Meals",
                    subtitle = "Tap to Shuffle / Plan",
                    icon = Icons.Default.Restaurant,
                    accent = EmeraldPulse,
                    onClick = { onOpenLifestyleTab(2) },
                    modifier = Modifier.weight(1f).testTag("home_diet_card")
                )
                LifestyleTileCard(
                    title = "Study Focus",
                    value = "${todayStudyMins} min",
                    subtitle = "Pomodoro Timer",
                    icon = Icons.Default.MenuBook,
                    accent = ChampionGold,
                    onClick = { onOpenLifestyleTab(3) },
                    modifier = Modifier.weight(1f).testTag("home_study_card")
                )
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onStartToday() }
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.SelfImprovement, contentDescription = null, tint = EmeraldPulse)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("Meditation & Breathing", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text("Today: $todayMedMins min • Ambient tone + breathing guide", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Text("Open →", color = ElectricCyan, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun SyncStatusChip(
    status: SyncStatus,
    onClick: () -> Unit
) {
    val (icon, tint) = when (status) {
        SyncStatus.ONLINE -> Icons.Default.CloudDone to EmeraldPulse
        SyncStatus.OFFLINE -> Icons.Default.CloudOff to CoralAlert
        SyncStatus.SYNCING -> Icons.Default.CloudSync to ChampionGold
        SyncStatus.SYNC_COMPLETE -> Icons.Default.CloudDone to ElectricCyan
        SyncStatus.ATTENTION -> Icons.Default.SyncProblem to CoralAlert
        SyncStatus.LOCAL_ONLY -> Icons.Default.PhoneAndroid to ChampionGold
    }
    Surface(
        color = tint.copy(alpha = 0.16f),
        shape = RoundedCornerShape(50),
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .clickable { onClick() }
            .testTag("sync_status_chip")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = status.label, tint = tint, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(5.dp))
            Text(status.label, style = MaterialTheme.typography.labelSmall, color = tint, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun LifestyleTileCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(18.dp),
        modifier = modifier
            .border(1.dp, accent.copy(alpha = 0.3f), RoundedCornerShape(18.dp))
            .clickable { onClick() }
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .background(accent.copy(alpha = 0.16f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(8.dp))
                Text(title, style = MaterialTheme.typography.titleSmall)
            }
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = accent)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
