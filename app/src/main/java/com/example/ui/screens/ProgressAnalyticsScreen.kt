package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.CalendarDayEntity
import com.example.data.local.MeditationLogEntity
import com.example.data.local.SkillProgressEntity
import com.example.data.local.SleepLogEntity
import com.example.data.local.StudyLogEntity
import com.example.data.local.WaterLogEntity
import com.example.data.local.WorkoutLogEntity
import com.example.data.remote.UserProfileDoc
import com.example.ui.components.BarMetricChart
import com.example.ui.components.TrainingCalendarGrid
import com.example.ui.theme.ChampionGold
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldPulse
import com.example.ui.theme.VioletFocus
import com.example.util.DateUtils

@Composable
fun ProgressAnalyticsScreen(
    todayIso: String,
    profile: UserProfileDoc?,
    calendarDays: List<CalendarDayEntity>,
    workouts: List<WorkoutLogEntity>,
    skills: List<SkillProgressEntity>,
    sleepLogs: List<SleepLogEntity>,
    waterLogs: List<WaterLogEntity>,
    studyLogs: List<StudyLogEntity>,
    meditationLogs: List<MeditationLogEntity>,
    onToggleProgramPaused: () -> Unit,
    onGenerateNext30Days: () -> Unit,
    onUpdateDayStatus: (CalendarDayEntity, String) -> Unit
) {
    var rangeDays by remember { mutableIntStateOf(7) }
    var selectedDay by remember { mutableStateOf<CalendarDayEntity?>(null) }

    val dateWindow = remember(rangeDays, todayIso) { DateUtils.lastNDatesIso(rangeDays) }

    val workoutSeries = remember(workouts, dateWindow) {
        dateWindow.map { iso ->
            val reps = workouts.filter { it.dateIso == iso }.sumOf { it.correctReps }
            DateUtils.formatShortDate(iso).substringBefore(" ") to reps.toFloat()
        }
    }
    val sleepSeries = remember(sleepLogs, dateWindow) {
        dateWindow.map { iso ->
            val hrs = (sleepLogs.firstOrNull { it.dateIso == iso }?.durationMinutes ?: 0) / 60f
            DateUtils.formatShortDate(iso).substringBefore(" ") to hrs
        }
    }
    val waterSeries = remember(waterLogs, dateWindow) {
        dateWindow.map { iso ->
            val liters = (waterLogs.firstOrNull { it.dateIso == iso }?.amountMl ?: 0) / 1000f
            DateUtils.formatShortDate(iso).substringBefore(" ") to liters
        }
    }
    val studySeries = remember(studyLogs, dateWindow) {
        dateWindow.map { iso ->
            val mins = studyLogs.filter { it.dateIso == iso }.sumOf { it.durationSeconds } / 60f
            DateUtils.formatShortDate(iso).substringBefore(" ") to mins
        }
    }

    val totalWorkouts = workouts.size
    val totalCleanReps = workouts.sumOf { it.correctReps }
    val totalSets = workouts.sumOf { it.setsCompleted }
    val totalMedMins = meditationLogs.sumOf { it.durationSeconds } / 60
    val completedDays = calendarDays.count { it.status == "COMPLETED" }
    val restDays = calendarDays.count { it.status == "REST" }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier.widthIn(max = 720.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Progress & 30-Day Analytics", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)

            // Summary KPI Row
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SummaryStatCard("Workouts", "$totalWorkouts", "${totalSets} sets", ElectricCyan, Modifier.weight(1f))
                SummaryStatCard("Clean Reps", "$totalCleanReps", "${skills.size} skills", EmeraldPulse, Modifier.weight(1f))
                SummaryStatCard("Mindfulness", "${totalMedMins}m", "$restDays rest days", ChampionGold, Modifier.weight(1f))
            }

            // 30-Day Calendar Card
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(20.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text("30-Day Training Calendar", style = MaterialTheme.typography.titleMedium, color = ElectricCyan)
                            Text("$completedDays completed • Real calendar dates enforced", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }

                    TrainingCalendarGrid(
                        days = calendarDays,
                        todayIso = todayIso,
                        onDayClick = { selectedDay = it }
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = onToggleProgramPaused, modifier = Modifier.weight(1f)) {
                            Icon(if (profile?.programPaused == true) Icons.Default.PlayArrow else Icons.Default.Pause, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(if (profile?.programPaused == true) "Resume Program" else "Pause Program")
                        }
                        OutlinedButton(onClick = onGenerateNext30Days, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.Refresh, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Next 30 Days")
                        }
                    }
                }
            }

            // Range Filter (Daily / Weekly / 14-Day)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(1 to "Today", 7 to "7 Days", 14 to "14 Days").forEach { (d, label) ->
                    FilterChip(
                        selected = rangeDays == d,
                        onClick = { rangeDays = d },
                        label = { Text(label) }
                    )
                }
            }

            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(18.dp)) {
                BarMetricChart("Workout Clean Reps", workoutSeries, ElectricCyan, "", Modifier.padding(16.dp))
            }
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(18.dp)) {
                BarMetricChart("Sleep Duration (hrs)", sleepSeries, VioletFocus, "h", Modifier.padding(16.dp))
            }
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(18.dp)) {
                BarMetricChart("Water Intake (Liters)", waterSeries, EmeraldPulse, "L", Modifier.padding(16.dp))
            }
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(18.dp)) {
                BarMetricChart("Study Focus (mins)", studySeries, ChampionGold, "m", Modifier.padding(16.dp))
            }
        }
    }

    selectedDay?.let { day ->
        AlertDialog(
            onDismissRequest = { selectedDay = null },
            title = { Text("Day ${day.dayNumber} (${DateUtils.formatShortDate(day.dateIso)})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Plan: ${day.workoutSummary}")
                    Text("Status: ${day.status}", color = ElectricCyan, fontWeight = FontWeight.Bold)
                }
            },
            confirmButton = {
                if (day.dateIso <= todayIso) {
                    Button(onClick = {
                        onUpdateDayStatus(day, "COMPLETED")
                        selectedDay = null
                    }) { Text("Mark Done") }
                }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        onUpdateDayStatus(day, "REST")
                        selectedDay = null
                    }) { Text("Set Rest Day") }
                    TextButton(onClick = { selectedDay = null }) { Text("Close") }
                }
            }
        )
    }
}

@Composable
private fun SummaryStatCard(
    title: String,
    value: String,
    sub: String,
    tint: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.headlineSmall, color = tint, fontWeight = FontWeight.Bold)
            Text(sub, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
