package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.remote.CalisthenicsLevel
import com.example.data.remote.GenderOption
import com.example.domain.EquipmentOption
import com.example.domain.XpProgressionEngine
import com.example.ui.theme.ChampionGold
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldPulse
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun OnboardingScreen(
    initialNickname: String,
    isGuestMode: Boolean,
    googlePhotoUrl: String,
    onCheckUsernameAvailability: suspend (String) -> Boolean,
    onSaveOnboarding: (
        nickname: String,
        gender: GenderOption,
        level: CalisthenicsLevel,
        canPushUp: Boolean,
        canSquat: Boolean,
        canPullUp: Boolean,
        canPlank: Boolean,
        practicedHandstand: Boolean,
        priorTraining: Boolean,
        username: String,
        photoUrl: String,
        avatarId: String,
        equipmentSet: Set<EquipmentOption>,
        skipped: Boolean
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var step by remember { mutableIntStateOf(0) } // 0..5 (6 pages)
    var nickname by remember { mutableStateOf(initialNickname.ifBlank { "" }) }
    var nameError by remember { mutableStateOf<String?>(null) }

    var selectedEquipment by remember { mutableStateOf(setOf(EquipmentOption.NO_EQUIPMENT)) }
    var selectedGender by remember { mutableStateOf<GenderOption?>(null) }
    var selectedLevel by remember { mutableStateOf<CalisthenicsLevel?>(null) }

    var canPushUp by remember { mutableStateOf(false) }
    var canSquat by remember { mutableStateOf(true) }
    var canPullUp by remember { mutableStateOf(false) }
    var canPlank by remember { mutableStateOf(true) }
    var practicedHandstand by remember { mutableStateOf(false) }
    var priorTraining by remember { mutableStateOf(false) }

    val defaultUsername = remember(nickname) {
        XpProgressionEngine.generateRandomUsernameCandidate(nickname)
    }
    var usernameInput by remember(defaultUsername) { mutableStateOf(defaultUsername) }
    var usernameChecking by remember { mutableStateOf(false) }
    var usernameAvailable by remember { mutableStateOf<Boolean?>(null) }
    var usernameFeedback by remember { mutableStateOf<String?>(null) }
    val shakeOffset = remember { Animatable(0f) }

    var selectedAvatarId by remember { mutableStateOf("spark") }
    var chosenPhotoUri by remember {
        mutableStateOf(if (!isGuestMode) googlePhotoUrl else "")
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {
            }
            chosenPhotoUri = uri.toString()
        }
    }

    fun triggerShake() {
        scope.launch {
            val offsets = listOf(-18f, 18f, -14f, 14f, -8f, 8f, 0f)
            offsets.forEach { target ->
                shakeOffset.animateTo(target, animationSpec = tween(42))
            }
        }
    }

    // Live debounced username availability check on final Page (step == 5)
    LaunchedEffect(step, usernameInput) {
        if (step != 5) return@LaunchedEffect
        val normalized = XpProgressionEngine.normalizeUsernameLower(usernameInput)
        if (normalized.length < 3) {
            usernameAvailable = false
            usernameFeedback = "Not available — use at least 3 letters or numbers."
            return@LaunchedEffect
        }
        usernameChecking = true
        delay(260L)
        val ok = onCheckUsernameAvailability(normalized)
        usernameChecking = false
        usernameAvailable = ok
        usernameFeedback = when {
            ok -> "Yes, @$normalized is available!"
            isGuestMode && XpProgressionEngine.isExactAdminUsername(normalized) ->
                "Google Sign-In required or unavailable — choose another username."
            else -> "Not available — choose another username."
        }
    }

    BackHandler(enabled = step > 0) {
        step -= 1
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
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.widthIn(max = 600.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header + Step Indicator
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(id = R.drawable.app_logo),
                            contentDescription = "App Logo",
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                "Step ${step + 1} of 6",
                                style = MaterialTheme.typography.labelLarge,
                                color = ChampionGold,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                when (step) {
                                    0 -> "Your Athlete Name"
                                    1 -> "Your Equipment"
                                    2 -> "Select Your Gender"
                                    3 -> "Select Your Level"
                                    4 -> "Current Abilities"
                                    else -> "Username & Avatar"
                                },
                                style = MaterialTheme.typography.titleLarge,
                                color = ElectricCyan,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    TextButton(
                        onClick = {
                            onSaveOnboarding(
                                nickname.ifBlank { "Athlete" },
                                selectedGender ?: GenderOption.MALE,
                                selectedLevel ?: CalisthenicsLevel.BEGINNER,
                                canPushUp, canSquat, canPullUp, canPlank,
                                practicedHandstand, priorTraining,
                                XpProgressionEngine.normalizeUsernameLower(defaultUsername),
                                chosenPhotoUri,
                                selectedAvatarId,
                                selectedEquipment,
                                true
                            )
                        },
                        modifier = Modifier.testTag("skip_onboarding_button")
                    ) {
                        Text("Skip")
                    }
                }

                LinearProgressIndicator(
                    progress = { (step + 1) / 6f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(CircleShape),
                    color = ElectricCyan
                )

                when (step) {
                    // PAGE 1: What should we call you?
                    0 -> {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    "What should we call you?",
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    "Coach Arjun will greet you by this name in training sessions and comeback recaps.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                OutlinedTextField(
                                    value = nickname,
                                    onValueChange = {
                                        nickname = it.take(40)
                                        nameError = null
                                    },
                                    label = { Text("Your Name") },
                                    placeholder = { Text("e.g., Raj") },
                                    singleLine = true,
                                    isError = nameError != null,
                                    supportingText = nameError?.let { err -> { Text(err, color = CoralAlert) } },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("onboarding_nickname_input")
                                )
                            }
                        }
                    }

                    // PAGE 2: Training Equipment (No Equipment / Backpack / Dumbbells / Pull-Up Bar / Resistance Bands)
                    1 -> {
                        Text(
                            "What equipment do you have?",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Your daily workouts adapt automatically: choose Bodyweight Only, add a loaded Backpack (bicep curls, rows, squats), or Dumbbells.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        EquipmentOption.entries.forEach { eq ->
                            val isSelected = eq in selectedEquipment
                            McqOptionCard(
                                title = eq.label,
                                subtitle = eq.shortHint,
                                selected = isSelected,
                                onClick = {
                                    selectedEquipment = if (eq == EquipmentOption.NO_EQUIPMENT) {
                                        setOf(EquipmentOption.NO_EQUIPMENT)
                                    } else {
                                        val withoutNone = selectedEquipment - EquipmentOption.NO_EQUIPMENT
                                        val toggled = if (eq in withoutNone) withoutNone - eq else withoutNone + eq
                                        toggled.ifEmpty { setOf(EquipmentOption.NO_EQUIPMENT) }
                                    }
                                },
                                testTag = "equipment_${eq.id.lowercase()}"
                            )
                        }
                    }

                    // PAGE 3: Gender Multiple Choice
                    2 -> {
                        Text(
                            "Select your gender",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Used to tailor recovery benchmarks. Female athletes also unlock Periodic Circle, period-relief exercises, hydration boost, and women-only SOS.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        GenderOption.entries.forEach { option ->
                            val selected = selectedGender == option
                            McqOptionCard(
                                title = option.label,
                                subtitle = when (option) {
                                    GenderOption.MALE -> "Standard upper/lower bodyweight & weighted calisthenics"
                                    GenderOption.FEMALE -> "Includes Periodic Circle, period-relief yoga, hydration boost & SOS helpline"
                                    GenderOption.OTHER -> "Balanced inclusive calisthenics progression"
                                },
                                selected = selected,
                                onClick = { selectedGender = option },
                                testTag = "gender_${option.id.lowercase()}"
                            )
                        }
                    }

                    // PAGE 4: Level ONLY (Beginner / Intermediate / Advanced MCQ)
                    3 -> {
                        Text(
                            "Choose your training level",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Pick your current calisthenics level to calibrate sets, time estimates, and Arena tier.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        listOf(
                            CalisthenicsLevel.BEGINNER,
                            CalisthenicsLevel.INTERMEDIATE,
                            CalisthenicsLevel.ADVANCED
                        ).forEach { lvl ->
                            val selected = selectedLevel == lvl
                            McqOptionCard(
                                title = lvl.title,
                                subtitle = when (lvl) {
                                    CalisthenicsLevel.BEGINNER -> "New to calisthenics or building clean push-ups, rows & squats (~9-13 min)"
                                    CalisthenicsLevel.INTERMEDIATE -> "Comfortable with strict push-ups, dips, pull-ups & L-sit basics (500 XP tier)"
                                    CalisthenicsLevel.ADVANCED -> "Training muscle-ups, handstand push-ups, levers & planche (1500 XP tier)"
                                    else -> lvl.subtitle
                                },
                                selected = selected,
                                onClick = {
                                    selectedLevel = lvl
                                },
                                testTag = "level_${lvl.id.lowercase()}"
                            )
                        }
                    }

                    // PAGE 5: What can you do right now? (MCQ cards, NOT toggles)
                    4 -> {
                        Text(
                            "What can you do right now?",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Tap all movements you can already perform with clean control.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        val abilities = listOf(
                            Triple("Standard Push-ups", canPushUp) { v: Boolean -> canPushUp = v },
                            Triple("Full Bodyweight Squats", canSquat) { v: Boolean -> canSquat = v },
                            Triple("At least 1 Strict Pull-up", canPullUp) { v: Boolean -> canPullUp = v },
                            Triple("Clean 30-Second Plank Hold", canPlank) { v: Boolean -> canPlank = v },
                            Triple("Handstand Practice / Wall Hold", practicedHandstand) { v: Boolean -> practicedHandstand = v },
                            Triple("Prior Gym or Sport Training", priorTraining) { v: Boolean -> priorTraining = v }
                        )
                        abilities.forEach { (label, checked, setter) ->
                            McqOptionCard(
                                title = label,
                                subtitle = if (checked) "Selected — included in your baseline" else "Tap to select if you can do this",
                                selected = checked,
                                onClick = { setter(!checked) },
                                testTag = "ability_${label.lowercase().replace(Regex("[^a-z0-9]+"), "_")}"
                            )
                        }
                    }

                    // PAGE 6: Random Unique Username & Profile Picture
                    5 -> {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.fillMaxWidth()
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
                                    Text(
                                        "Select Your @username",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    IconButton(
                                        onClick = {
                                            usernameInput = XpProgressionEngine.generateRandomUsernameCandidate(nickname)
                                        },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .background(ElectricCyan.copy(alpha = 0.14f))
                                            .testTag("shuffle_username_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Shuffle,
                                            contentDescription = "Generate random username",
                                            tint = ElectricCyan
                                        )
                                    }
                                }
                                Text(
                                    "Enter your preferred username or tap the shuffle icon to pick one. Friends find you globally by @username or UID.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                OutlinedTextField(
                                    value = usernameInput,
                                    onValueChange = { raw ->
                                        usernameInput = XpProgressionEngine.normalizeUsernameLower(raw).take(24)
                                    },
                                    leadingIcon = {
                                        Icon(Icons.Default.AlternateEmail, contentDescription = null, tint = ElectricCyan)
                                    },
                                    trailingIcon = {
                                        if (usernameChecking) {
                                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                        }
                                    },
                                    label = { Text("Unique Username") },
                                    placeholder = { Text("e.g., solar_4821") },
                                    singleLine = true,
                                    isError = usernameAvailable == false,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .offset { IntOffset(shakeOffset.value.roundToInt(), 0) }
                                        .testTag("onboarding_username_input")
                                )

                                val fb = usernameFeedback
                                if (!fb.isNullOrBlank()) {
                                    Text(
                                        text = fb,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = if (usernameAvailable == true) EmeraldPulse else CoralAlert,
                                        modifier = Modifier.testTag("username_availability_text")
                                    )
                                }
                            }
                        }

                        // Profile Picture Section
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                if (!isGuestMode && googlePhotoUrl.isNotBlank()) {
                                    Text(
                                        "Your Google Account Photo",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = ElectricCyan
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                                    ) {
                                        AsyncImage(
                                            model = googlePhotoUrl,
                                            contentDescription = "Google Profile Photo",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(68.dp)
                                                .clip(CircleShape)
                                                .border(2.dp, ElectricCyan, CircleShape)
                                        )
                                        Text(
                                            "Your Google profile picture is used automatically across Leaderboard & Friends.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                } else {
                                    Text(
                                        "Choose Your Profile Picture",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = ChampionGold
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(64.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xFF0E1D2E))
                                                .border(2.dp, ChampionGold, CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (chosenPhotoUri.isNotBlank()) {
                                                AsyncImage(
                                                    model = Uri.parse(chosenPhotoUri),
                                                    contentDescription = "Selected Profile Photo",
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize().clip(CircleShape)
                                                )
                                            } else {
                                                val glyph = XpProgressionEngine.PRESET_AVATARS
                                                    .firstOrNull { it.id == selectedAvatarId }?.glyph ?: "⚡"
                                                Text(glyph, fontSize = 28.sp)
                                            }
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                photoPickerLauncher.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                )
                                            },
                                            modifier = Modifier.height(48.dp).testTag("pick_profile_photo_button")
                                        ) {
                                            Icon(Icons.Default.PhotoLibrary, contentDescription = null)
                                            Spacer(Modifier.width(8.dp))
                                            Text("Pick Photo")
                                        }
                                    }

                                    Text(
                                        "Or tap a Calisthenics Avatar Icon:",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        XpProgressionEngine.PRESET_AVATARS.forEach { av ->
                                            val isSelected = chosenPhotoUri.isBlank() && selectedAvatarId == av.id
                                            Box(
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (isSelected) ElectricCyan.copy(alpha = 0.22f)
                                                        else MaterialTheme.colorScheme.surfaceVariant
                                                    )
                                                    .border(
                                                        width = if (isSelected) 2.dp else 1.dp,
                                                        color = if (isSelected) ElectricCyan else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                                                        shape = CircleShape
                                                    )
                                                    .clickable {
                                                        chosenPhotoUri = ""
                                                        selectedAvatarId = av.id
                                                    },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(av.glyph, fontSize = 20.sp)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Bottom Step Navigation Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (step > 0) {
                        OutlinedButton(
                            onClick = { step -= 1 },
                            modifier = Modifier.weight(1f).height(52.dp).testTag("onboarding_back_button"),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Back")
                        }
                    }

                    Button(
                        onClick = {
                            when (step) {
                                0 -> {
                                    if (nickname.trim().length < 2) {
                                        nameError = "Please enter at least 2 characters."
                                        triggerShake()
                                    } else {
                                        step = 1
                                    }
                                }
                                1 -> step = 2
                                2 -> {
                                    if (selectedGender == null) {
                                        selectedGender = GenderOption.MALE
                                    }
                                    step = 3
                                }
                                3 -> {
                                    if (selectedLevel == null) {
                                        selectedLevel = CalisthenicsLevel.BEGINNER
                                    }
                                    step = 4
                                }
                                4 -> step = 5
                                5 -> {
                                    val cleanUser = XpProgressionEngine.normalizeUsernameLower(usernameInput)
                                    scope.launch {
                                        usernameChecking = true
                                        val ok = onCheckUsernameAvailability(cleanUser)
                                        usernameChecking = false
                                        usernameAvailable = ok
                                        if (!ok || cleanUser.length < 3) {
                                            usernameFeedback = "Not available — choose another username."
                                            triggerShake()
                                        } else {
                                            onSaveOnboarding(
                                                nickname.trim().ifBlank { "Athlete" },
                                                selectedGender ?: GenderOption.MALE,
                                                selectedLevel ?: CalisthenicsLevel.BEGINNER,
                                                canPushUp,
                                                canSquat,
                                                canPullUp,
                                                canPlank,
                                                practicedHandstand,
                                                priorTraining,
                                                cleanUser,
                                                chosenPhotoUri,
                                                selectedAvatarId,
                                                selectedEquipment,
                                                false
                                            )
                                        }
                                    }
                                }
                            }
                        },
                        enabled = !usernameChecking &&
                            (step != 2 || selectedGender != null) &&
                            (step != 3 || selectedLevel != null),
                        modifier = Modifier
                            .weight(1.4f)
                            .height(52.dp)
                            .testTag(if (step == 5) "save_onboarding_button" else "onboarding_next_button"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricCyan,
                            contentColor = Color(0xFF001E28)
                        )
                    ) {
                        Text(
                            if (step == 5) "FINISH & ENTER ARENA" else "CONTINUE",
                            fontWeight = FontWeight.Bold
                        )
                        if (step < 5) {
                            Spacer(Modifier.width(6.dp))
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun McqOptionCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (selected) ElectricCyan.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface
        ),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) ElectricCyan else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                shape = RoundedCornerShape(16.dp)
            )
            .clickable { onClick() }
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(
                imageVector = if (selected) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                contentDescription = if (selected) "Selected" else "Not selected",
                tint = if (selected) ElectricCyan else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
