package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Stop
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.DietChartEntity
import com.example.data.local.SleepLogEntity
import com.example.data.local.StudyLogEntity
import com.example.data.local.WaterLogEntity
import com.example.data.remote.GenderOption
import com.example.data.remote.UserProfileDoc
import com.example.domain.DietCatalog
import com.example.domain.DietMeal
import com.example.ui.components.BarMetricChart
import com.example.ui.components.VisualWaterBottle
import com.example.ui.theme.ChampionGold
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldPulse
import com.example.ui.theme.VioletFocus
import com.example.util.DateUtils
import kotlinx.coroutines.delay

@Composable
fun LifestyleHubScreen(
    initialTab: Int,
    todayIso: String,
    profile: UserProfileDoc?,
    sleepLogs: List<SleepLogEntity>,
    waterLogs: List<WaterLogEntity>,
    dietCharts: List<DietChartEntity>,
    studyLogs: List<StudyLogEntity>,
    onLogSleep: (bedH: Int, bedM: Int, wakeH: Int, wakeM: Int, note: String) -> Unit,
    onAddWater: (Int) -> Unit,
    onUpdateWaterGoal: (Int) -> Unit,
    onShuffleDiet: (isVeg: Boolean, allergies: String) -> Unit,
    onReplaceMeal: (DietChartEntity, DietMeal) -> Unit,
    onToggleSaveDiet: (DietChartEntity) -> Unit,
    onLogStudy: (seconds: Int, mode: String, pomodoros: Int) -> Unit,
    onLogPeriodStartedToday: () -> Unit = {},
    onUpdateCycleAndSos: (Int, Int, String) -> Unit = { _, _, _ -> },
    onSpeakCue: (String) -> Unit = {},
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val isFemale = GenderOption.fromId(profile?.gender) == GenderOption.FEMALE
    var tab by remember(initialTab, isFemale) {
        mutableIntStateOf(initialTab.coerceIn(0, if (isFemale) 4 else 3))
    }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Text("Lifestyle & Wellness Trackers", style = MaterialTheme.typography.titleLarge, color = ElectricCyan)
            }
            TabRow(selectedTabIndex = tab) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Sleep") })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Water") })
                Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("AI Diet") })
                Tab(selected = tab == 3, onClick = { tab = 3 }, text = { Text("Study") })
                if (isFemale) {
                    Tab(selected = tab == 4, onClick = { tab = 4 }, text = { Text("Cycle & SOS") })
                }
            }
            when (tab) {
                0 -> SleepTrackerTab(sleepLogs = sleepLogs, onLogSleep = onLogSleep)
                1 -> WaterTrackerTab(
                    todayIso = todayIso,
                    waterLogs = waterLogs,
                    defaultGoal = (profile?.waterGoalMl ?: 2500L).toInt(),
                    onAddWater = onAddWater,
                    onUpdateGoal = onUpdateWaterGoal
                )
                2 -> DietChartTab(
                    profile = profile,
                    charts = dietCharts,
                    onShuffle = onShuffleDiet,
                    onReplaceMeal = onReplaceMeal,
                    onToggleSave = onToggleSaveDiet
                )
                3 -> StudyFocusTab(
                    todayIso = todayIso,
                    studyLogs = studyLogs,
                    onLogStudy = onLogStudy
                )
                4 -> if (isFemale) {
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
    }
}

@Composable
private fun SleepTrackerTab(
    sleepLogs: List<SleepLogEntity>,
    onLogSleep: (Int, Int, Int, Int, String) -> Unit
) {
    var bedHour by remember { mutableIntStateOf(22) }
    var bedMin by remember { mutableIntStateOf(30) }
    var wakeHour by remember { mutableIntStateOf(6) }
    var wakeMin by remember { mutableIntStateOf(30) }
    var qualityNote by remember { mutableStateOf("Rested well") }

    val previewMins = DateUtils.computeSleepMinutes(bedHour, bedMin, wakeHour, wakeMin)
    val last7 = remember(sleepLogs) {
        DateUtils.lastNDatesIso(7).map { iso ->
            val mins = sleepLogs.firstOrNull { it.dateIso == iso }?.durationMinutes ?: 0
            DateUtils.formatShortDate(iso).substringBefore(" ") to (mins / 60f)
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(18.dp)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Log Tonight's / Today's Sleep", style = MaterialTheme.typography.titleMedium, color = VioletFocus)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    TimeStepper("Bedtime", bedHour, bedMin, { bedHour = (bedHour + it + 24) % 24 }, { bedMin = (bedMin + it + 60) % 60 })
                    TimeStepper("Wake-Up", wakeHour, wakeMin, { wakeHour = (wakeHour + it + 24) % 24 }, { wakeMin = (wakeMin + it + 60) % 60 })
                }
                Text("Calculated Duration: ${DateUtils.formatDurationMinutes(previewMins)}", style = MaterialTheme.typography.titleSmall, color = ElectricCyan, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = qualityNote,
                    onValueChange = { qualityNote = it },
                    label = { Text("Sleep Quality / Recovery Note") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = { onLogSleep(bedHour, bedMin, wakeHour, wakeMin, qualityNote) },
                    modifier = Modifier.fillMaxWidth().testTag("save_sleep_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = VioletFocus, contentColor = Color.White)
                ) {
                    Text("SAVE SLEEP LOG", fontWeight = FontWeight.Bold)
                }
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(18.dp)) {
            BarMetricChart(
                title = "Weekly Sleep Hours (Last 7 Days)",
                values = last7,
                barColor = VioletFocus,
                unitSuffix = "h",
                modifier = Modifier.padding(16.dp)
            )
        }

        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(18.dp)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Healthy Sleep Guide by Age", style = MaterialTheme.typography.titleSmall, color = ChampionGold, fontWeight = FontWeight.Bold)
                Text("• Children (6–13 yrs): 9–11 hours/night", style = MaterialTheme.typography.bodySmall)
                Text("• Teens (14–17 yrs): 8–10 hours/night", style = MaterialTheme.typography.bodySmall)
                Text("• Adults (18+ yrs): 7–9 hours/night for optimal tendon & nervous system recovery.", style = MaterialTheme.typography.bodySmall)
            }
        }

        sleepLogs.take(5).forEach { s ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("${DateUtils.formatShortDate(s.dateIso)} • ${s.bedtimeLabel}–${s.wakeTimeLabel}", fontWeight = FontWeight.SemiBold)
                        Text(s.qualityNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(DateUtils.formatDurationMinutes(s.durationMinutes), color = VioletFocus, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun TimeStepper(
    label: String,
    hour: Int,
    min: Int,
    onHourDelta: (Int) -> Unit,
    onMinDelta: (Int) -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelMedium)
        Text(String.format("%02d:%02d", hour, min), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            OutlinedButton(onClick = { onHourDelta(-1) }) { Text("-1h") }
            OutlinedButton(onClick = { onHourDelta(1) }) { Text("+1h") }
            OutlinedButton(onClick = { onMinDelta(15) }) { Text("+15m") }
        }
    }
}

@Composable
private fun WaterTrackerTab(
    todayIso: String,
    waterLogs: List<WaterLogEntity>,
    defaultGoal: Int,
    onAddWater: (Int) -> Unit,
    onUpdateGoal: (Int) -> Unit
) {
    val todayWater = waterLogs.firstOrNull { it.dateIso == todayIso }
    val currentMl = todayWater?.amountMl ?: 0
    val goalMl = todayWater?.goalMl ?: defaultGoal
    var goalDraft by remember(goalMl) { mutableStateOf(goalMl.toString()) }

    val last7 = remember(waterLogs) {
        DateUtils.lastNDatesIso(7).map { iso ->
            val ml = waterLogs.firstOrNull { it.dateIso == iso }?.amountMl ?: 0
            DateUtils.formatShortDate(iso).substringBefore(" ") to (ml / 1000f)
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                VisualWaterBottle(currentMl = currentMl, goalMl = goalMl, modifier = Modifier.size(width = 130.dp, height = 190.dp))
                Text("$currentMl / $goalMl ml", style = MaterialTheme.typography.headlineSmall, color = ElectricCyan, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(onClick = { onAddWater(250) }, modifier = Modifier.weight(1f).testTag("add_water_250_button")) { Text("+250 ml") }
                    Button(onClick = { onAddWater(500) }, modifier = Modifier.weight(1f).testTag("add_water_500_button")) { Text("+500 ml") }
                    OutlinedButton(onClick = { onAddWater(-250) }, modifier = Modifier.weight(0.9f)) { Text("-250") }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = goalDraft,
                        onValueChange = { goalDraft = it.filter(Char::isDigit) },
                        label = { Text("Daily Goal (ml)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(onClick = { goalDraft.toIntOrNull()?.let(onUpdateGoal) }) {
                        Text("Set Goal")
                    }
                }
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
            BarMetricChart(
                title = "Hydration Trend (Liters / Day)",
                values = last7,
                barColor = ElectricCyan,
                unitSuffix = "L",
                modifier = Modifier.padding(16.dp)
            )
        }
    }
}

@Composable
private fun DietChartTab(
    profile: UserProfileDoc?,
    charts: List<DietChartEntity>,
    onShuffle: (isVeg: Boolean, allergies: String) -> Unit,
    onReplaceMeal: (DietChartEntity, DietMeal) -> Unit,
    onToggleSave: (DietChartEntity) -> Unit
) {
    val activeChart = charts.firstOrNull()
    var isVeg by remember(activeChart?.preference, profile?.dietPreference) {
        mutableStateOf((activeChart?.preference ?: profile?.dietPreference ?: "VEG") == "VEG")
    }
    var allergies by remember(activeChart?.allergies, profile?.allergies) {
        mutableStateOf(activeChart?.allergies ?: profile?.allergies ?: "")
    }
    val meals = remember(activeChart?.mealsJson) {
        if (activeChart != null) DietCatalog.parseMeals(activeChart.mealsJson)
        else DietCatalog.shuffleDailyChart(isVeg, allergies)
    }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(18.dp)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Vegetarian Only", style = MaterialTheme.typography.titleSmall)
                    Switch(checked = isVeg, onCheckedChange = { isVeg = it })
                }
                OutlinedTextField(
                    value = allergies,
                    onValueChange = { allergies = it },
                    label = { Text("Allergies / Avoid (e.g., nuts, dairy, eggs)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { onShuffle(isVeg, allergies) },
                        modifier = Modifier.weight(1f).testTag("shuffle_diet_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPulse, contentColor = Color(0xFF002111))
                    ) {
                        Icon(Icons.Default.Shuffle, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("SHUFFLE MY DIET", fontWeight = FontWeight.Bold)
                    }
                    if (activeChart != null) {
                        IconButton(onClick = { onToggleSave(activeChart) }) {
                            Icon(
                                if (activeChart.savedFlag) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                contentDescription = "Save diet chart",
                                tint = ChampionGold
                            )
                        }
                    }
                }
            }
        }

        meals.forEach { meal ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${meal.slot.label.uppercase()} • ${meal.accentTag}", style = MaterialTheme.typography.labelSmall, color = ChampionGold, fontWeight = FontWeight.Bold)
                            Text(meal.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        if (activeChart != null) {
                            IconButton(onClick = { onReplaceMeal(activeChart, meal) }) {
                                Icon(Icons.Default.Refresh, contentDescription = "Replace meal", tint = ElectricCyan)
                            }
                        }
                    }
                    Text("Ingredients: ${meal.ingredients.joinToString(", ")}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Prep: ${meal.prepInstructions}", style = MaterialTheme.typography.bodySmall)
                    Text(meal.nutritionSummary, style = MaterialTheme.typography.labelMedium, color = EmeraldPulse)
                }
            }
        }
    }
}

@Composable
private fun StudyFocusTab(
    todayIso: String,
    studyLogs: List<StudyLogEntity>,
    onLogStudy: (seconds: Int, mode: String, pomodoros: Int) -> Unit
) {
    var targetMinutes by remember { mutableIntStateOf(25) }
    var remainingSeconds by remember(targetMinutes) { mutableIntStateOf(targetMinutes * 60) }
    var elapsedSeconds by remember { mutableIntStateOf(0) }
    var isRunning by remember { mutableStateOf(false) }

    LaunchedEffect(isRunning) {
        while (isRunning && remainingSeconds > 0) {
            delay(1000L)
            remainingSeconds--
            elapsedSeconds++
        }
        if (isRunning && remainingSeconds == 0) {
            isRunning = false
            onLogStudy(elapsedSeconds.coerceAtLeast(targetMinutes * 60), "Pomodoro ${targetMinutes}m", 1)
            elapsedSeconds = 0
            remainingSeconds = targetMinutes * 60
        }
    }

    val todayMins = studyLogs.filter { it.dateIso == todayIso }.sumOf { it.durationSeconds } / 60
    val totalPomodoros = studyLogs.sumOf { it.completedPomodoros }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Study Focus Pomodoro", style = MaterialTheme.typography.titleMedium, color = ChampionGold, fontWeight = FontWeight.Bold)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(15, 25, 45, 60).forEach { mins ->
                        FilterChip(
                            selected = targetMinutes == mins,
                            onClick = {
                                isRunning = false
                                targetMinutes = mins
                                remainingSeconds = mins * 60
                                elapsedSeconds = 0
                            },
                            label = { Text("${mins}m") }
                        )
                    }
                }
                Text(
                    DateUtils.formatTimerSeconds(remainingSeconds),
                    style = MaterialTheme.typography.displaySmall,
                    color = ElectricCyan,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { isRunning = !isRunning },
                        modifier = Modifier.weight(1f).testTag("study_start_pause_button")
                    ) {
                        Icon(if (isRunning) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (isRunning) "Pause" else "Start")
                    }
                    OutlinedButton(
                        onClick = {
                            isRunning = false
                            if (elapsedSeconds >= 10) {
                                onLogStudy(elapsedSeconds, "Custom Focus", if (elapsedSeconds >= targetMinutes * 60) 1 else 0)
                            }
                            elapsedSeconds = 0
                            remainingSeconds = targetMinutes * 60
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Stop, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Stop & Save")
                    }
                }
                Text("Today: ${todayMins} min • Total Pomodoros: $totalPomodoros", style = MaterialTheme.typography.labelMedium, color = EmeraldPulse)
            }
        }

        studyLogs.take(6).forEach { st ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("${DateUtils.formatShortDate(st.dateIso)} • ${st.mode}", fontWeight = FontWeight.SemiBold)
                        Text("Pomodoros: ${st.completedPomodoros}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text("${st.durationSeconds / 60}m ${st.durationSeconds % 60}s", color = ChampionGold, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
