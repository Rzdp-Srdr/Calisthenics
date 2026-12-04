package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.SyncProblem
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.audio.NarrationLanguageOption
import com.example.data.local.AiProviderOption
import com.example.data.local.AppPreferences
import com.example.data.remote.BugReportDoc
import com.example.data.remote.CalisthenicsLevel
import com.example.data.remote.GenderOption
import com.example.data.remote.PublicProfileDoc
import com.example.data.remote.UserProfileDoc
import com.example.domain.EquipmentCatalog
import com.example.domain.EquipmentOption
import com.example.notifications.ReminderScheduler
import com.example.ui.components.AthleteAvatarBadge
import com.example.ui.components.DeveloperCreditsCard
import com.example.ui.theme.ChampionGold
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldPulse
import com.example.util.SyncStatus
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ProfileSettingsScreen(
    profile: UserProfileDoc?,
    prefs: AppPreferences,
    syncStatus: SyncStatus,
    lastSyncError: String?,
    isGuestMode: Boolean,
    isLinkingGoogle: Boolean,
    languageOptions: List<NarrationLanguageOption>,
    downloadsCount: Int,
    followersCount: Int,
    followingCount: Int,
    selectedEquipment: Set<EquipmentOption> = setOf(EquipmentOption.NO_EQUIPMENT),
    onUpdateEquipment: (Set<EquipmentOption>) -> Unit = {},
    isCheckingUpdates: Boolean = false,
    updateCheckStatus: String? = null,
    onCheckUpdates: (String) -> Unit = {},
    onOpenFemaleWellness: () -> Unit = {},
    allUsersForAdmin: List<PublicProfileDoc> = emptyList(),
    adminBugReports: List<BugReportDoc> = emptyList(),
    myBugReports: List<BugReportDoc> = emptyList(),
    onBanUser: (PublicProfileDoc, String) -> Unit = { _, _ -> },
    onUnbanUser: (PublicProfileDoc) -> Unit = {},
    onSubmitBugReport: (String, String) -> Unit = { _, _ -> },
    onToggleBugResolved: (BugReportDoc, String) -> Unit = { _, _ -> },
    onUpdateLevelAndAbilities: (
        nickname: String,
        level: CalisthenicsLevel,
        canPushUp: Boolean,
        canSquat: Boolean,
        canPullUp: Boolean,
        canPlank: Boolean,
        practicedHandstand: Boolean,
        priorTraining: Boolean
    ) -> Unit,
    onUpdateSocialLinks: (instagram: String, facebook: String) -> Unit,
    onUpdateAvatar: (photoUrl: String, avatarId: String) -> Unit,
    onOpenComebackRecap: () -> Unit,
    onOpenProgressCalendar: () -> Unit,
    onToggleDarkTheme: (Boolean) -> Unit,
    onUpdateNarration: (langCode: String, voiceType: String, speed: Float) -> Unit,
    onPreviewNarration: (langCode: String, voiceType: String, speed: Float) -> Unit,
    onUpdateAiSettings: (AiProviderOption, apiKey: String, modelId: String, customUrl: String) -> Unit,
    onToggleReminder: (type: String, enabled: Boolean) -> Unit,
    onUpdateMissedWorkoutAlert: (enabled: Boolean, hour: Int, minute: Int) -> Unit,
    onOpenOfflineManager: () -> Unit,
    onManualSync: () -> Unit,
    onConnectGoogleAccount: () -> Unit,
    onSwitchName: (String) -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    var showEditAbilitiesDialog by remember { mutableStateOf(false) }
    var showMissedTimePicker by remember { mutableStateOf(false) }
    var showSwitchNameDialog by remember { mutableStateOf(false) }
    var adminUserSearchQuery by remember { mutableStateOf("") }
    var showAllAdminUsers by remember { mutableStateOf(false) }
    var inspectedUserForBan by remember { mutableStateOf<PublicProfileDoc?>(null) }
    var banReasonDraft by remember { mutableStateOf("") }
    var bugCategoryDraft by remember { mutableStateOf("App Bug") }
    var bugDescriptionDraft by remember { mutableStateOf("") }
    var hasNotifPermission by remember { mutableStateOf(ReminderScheduler.hasNotificationPermission(context)) }
    var permissionDeniedOnce by remember { mutableStateOf(false) }

    var pendingReminderType by remember { mutableStateOf<String?>(null) }
    var pendingMissedEnable by remember { mutableStateOf(false) }
    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted || ReminderScheduler.hasNotificationPermission(context)
        permissionDeniedOnce = !granted
        val type = pendingReminderType
        pendingReminderType = null
        val enableMissed = pendingMissedEnable
        pendingMissedEnable = false
        if (granted) {
            if (type != null) onToggleReminder(type, true)
            if (enableMissed) onUpdateMissedWorkoutAlert(true, prefs.missedWorkoutHour, prefs.missedWorkoutMinute)
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (_: Exception) {
            }
            onUpdateAvatar(uri.toString(), profile?.avatarId ?: "spark")
        }
    }

    fun requestNotificationPermissionOrOpenSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (!permissionDeniedOnce) {
                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                    putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                try {
                    context.startActivity(intent)
                } catch (_: Exception) {
                    val fallback = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(fallback)
                }
            }
        }
    }

    fun handleReminderToggle(type: String, enable: Boolean) {
        if (!enable) {
            onToggleReminder(type, false)
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !ReminderScheduler.hasNotificationPermission(context)) {
            pendingReminderType = type
            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            hasNotifPermission = true
            onToggleReminder(type, true)
        }
    }

    fun handleMissedWorkoutToggle(enable: Boolean) {
        if (!enable) {
            onUpdateMissedWorkoutAlert(false, prefs.missedWorkoutHour, prefs.missedWorkoutMinute)
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !ReminderScheduler.hasNotificationPermission(context)) {
            pendingMissedEnable = true
            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            hasNotifPermission = true
            onUpdateMissedWorkoutAlert(true, prefs.missedWorkoutHour, prefs.missedWorkoutMinute)
        }
    }

    var igDraft by remember(profile?.instagramHandle) { mutableStateOf(profile?.instagramHandle.orEmpty()) }
    var fbDraft by remember(profile?.facebookHandle) { mutableStateOf(profile?.facebookHandle.orEmpty()) }
    var apiKeyDraft by remember(prefs.aiApiKey) { mutableStateOf(prefs.aiApiKey) }
    var modelIdDraft by remember(prefs.aiModelId) { mutableStateOf(prefs.aiModelId) }
    var customUrlDraft by remember(prefs.aiCustomBaseUrl) { mutableStateOf(prefs.aiCustomBaseUrl) }
    var speechSpeedDraft by remember(prefs.narrationSpeed) { mutableFloatStateOf(prefs.narrationSpeed) }
    var repoSlugDraft by remember(prefs.githubRepoSlug) { mutableStateOf(prefs.githubRepoSlug) }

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
            Text("Profile & Settings", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)

            // Athlete Profile Summary Card
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(18.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AthleteAvatarBadge(
                            photoUrl = profile?.photoUrl.orEmpty(),
                            avatarId = profile?.avatarId ?: "spark",
                            nickname = profile?.nickname ?: "Athlete",
                            xp = profile?.xp ?: 0L,
                            adminRole = profile?.adminRole == true,
                            sizeDp = 64.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(profile?.nickname ?: "Athlete", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                if (profile?.adminRole == true) AdminPill()
                            }
                            Text(
                                "${profile?.username?.ifBlank { "@athlete" } ?: "@athlete"} • UID: ${profile?.shortUid?.ifBlank { "Local" } ?: "Local"}",
                                style = MaterialTheme.typography.labelMedium,
                                color = ElectricCyan
                            )
                            Text(
                                "Level: ${CalisthenicsLevel.fromId(profile?.level).title} • ${profile?.streakDays ?: 0}d streak",
                                style = MaterialTheme.typography.bodySmall,
                                color = ChampionGold
                            )
                            Text(
                                "$followersCount Followers • $followingCount Following",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = { showEditAbilitiesDialog = true }, modifier = Modifier.weight(1f).height(44.dp)) {
                            Text("Edit Level", maxLines = 1)
                        }
                        OutlinedButton(onClick = onOpenProgressCalendar, modifier = Modifier.weight(1f).height(44.dp)) {
                            Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("30d Plan", maxLines = 1)
                        }
                        OutlinedButton(onClick = onOpenComebackRecap, modifier = Modifier.weight(1f).height(44.dp).testTag("open_recap_button")) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = ChampionGold, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Recap", maxLines = 1)
                        }
                    }

                    if (isGuestMode) {
                        OutlinedButton(
                            onClick = {
                                photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            modifier = Modifier.fillMaxWidth().height(46.dp)
                        ) {
                            Icon(Icons.Default.PhotoLibrary, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Change Profile Photo")
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Dark Theme (Obsidian Cyan & Gold)", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = prefs.darkTheme, onCheckedChange = onToggleDarkTheme, modifier = Modifier.testTag("theme_toggle_switch"))
                    }

                    if (isGuestMode) {
                        Surface(
                            color = ChampionGold.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, ChampionGold.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Default.Person, contentDescription = null, tint = ChampionGold, modifier = Modifier.size(18.dp))
                                    Text(
                                        "Login with your Google account to sync",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = ChampionGold,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    "Don't forget your progress! Connect your Google account to sync workouts, XP, friends, and Global Leaderboard rankings across devices.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    onClick = onConnectGoogleAccount,
                                    enabled = !isLinkingGoogle,
                                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("connect_google_button"),
                                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = Color(0xFF001E28))
                                ) {
                                    if (isLinkingGoogle) {
                                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color(0xFF001E28))
                                        Spacer(Modifier.width(8.dp))
                                        Text("Connecting Google...", fontWeight = FontWeight.Bold)
                                    } else {
                                        Icon(Icons.Default.Security, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text("Login with Google Account", fontWeight = FontWeight.Bold)
                                    }
                                }
                                OutlinedButton(
                                    onClick = { showSwitchNameDialog = true },
                                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("switch_name_button")
                                ) {
                                    Icon(Icons.Default.SwapHoriz, contentDescription = null, tint = ChampionGold, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Switch Name / Profile")
                                }
                            }
                        }
                    } else {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Cloud Sync (${syncStatus.label})", style = MaterialTheme.typography.bodyMedium)
                            OutlinedButton(onClick = onManualSync) {
                                Icon(Icons.Default.CloudSync, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Sync Now")
                            }
                        }
                        if (!lastSyncError.isNullOrBlank()) {
                            Surface(color = CoralAlert.copy(alpha = 0.14f), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                                Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Default.SyncProblem, contentDescription = null, tint = CoralAlert, modifier = Modifier.size(18.dp))
                                    Text("Last sync notice: $lastSyncError", style = MaterialTheme.typography.bodySmall, color = CoralAlert)
                                }
                            }
                        }
                    }

                    OutlinedButton(onClick = onOpenOfflineManager, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.Download, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Downloaded Offline Training ($downloadsCount packs)")
                    }
                }
            }

            // Training Equipment Selection Card
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(18.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.FitnessCenter, contentDescription = null, tint = EmeraldPulse)
                        Text("Training Equipment", style = MaterialTheme.typography.titleMedium, color = EmeraldPulse, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        "Active: ${EquipmentCatalog.describeSelection(selectedEquipment)}. Workouts filter to match your gear.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        EquipmentOption.entries.forEach { option ->
                            val isSelected = option in selectedEquipment
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    val next = if (option == EquipmentOption.NO_EQUIPMENT) {
                                        setOf(EquipmentOption.NO_EQUIPMENT)
                                    } else {
                                        val base = selectedEquipment - EquipmentOption.NO_EQUIPMENT
                                        if (isSelected) (base - option).ifEmpty { setOf(EquipmentOption.NO_EQUIPMENT) }
                                        else base + option
                                    }
                                    onUpdateEquipment(next)
                                },
                                label = { Text(option.label) }
                            )
                        }
                    }
                }
            }

            // Strictly Women-Only Cycle, Relief & Emergency SOS Shortcut
            if (GenderOption.fromId(profile?.gender) == GenderOption.FEMALE) {
                val rosePink = Color(0xFFFF7AA8)
                Card(
                    colors = CardDefaults.cardColors(containerColor = rosePink.copy(alpha = 0.12f)),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, rosePink.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.Favorite, contentDescription = null, tint = rosePink)
                            Text("Women's Periodic Circle & Emergency SOS", style = MaterialTheme.typography.titleMedium, color = rosePink, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            "Manage your period circle dates, hydration boost, gentle relief poses, and quick-dial trusted SOS number.",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Button(
                            onClick = onOpenFemaleWellness,
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = rosePink, contentColor = Color(0xFF280012))
                        ) {
                            Text("Open Cycle Tracker & SOS", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Optional Social Media Accounts Card
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(18.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Share, contentDescription = null, tint = ChampionGold)
                        Text("Social Media Handles (Optional)", style = MaterialTheme.typography.titleMedium, color = ChampionGold, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        "Optional: Add Instagram or Facebook handles so friends can connect with you from your Arena profile.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = igDraft,
                        onValueChange = { igDraft = it.take(60) },
                        label = { Text("Instagram Handle (Optional)") },
                        placeholder = { Text("@your_instagram") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("instagram_input")
                    )
                    OutlinedTextField(
                        value = fbDraft,
                        onValueChange = { fbDraft = it.take(60) },
                        label = { Text("Facebook Profile / Name (Optional)") },
                        placeholder = { Text("Your Facebook handle") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("facebook_input")
                    )
                    OutlinedButton(
                        onClick = { onUpdateSocialLinks(igDraft, fbDraft) },
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_socials_button")
                    ) {
                        Text("Save Optional Social Links")
                    }
                }
            }

            // Narration Settings (Male AI Teacher Only)
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(18.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("AI Teacher Voice & Language", style = MaterialTheme.typography.titleMedium, color = ElectricCyan, fontWeight = FontWeight.Bold)
                    Surface(
                        color = ElectricCyan.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.RecordVoiceOver, contentDescription = null, tint = ElectricCyan)
                            Text("AI Teacher Voice: Coach Arjun (Male Coach)", style = MaterialTheme.typography.labelLarge, color = ElectricCyan, fontWeight = FontWeight.Bold)
                        }
                    }

                    Text("Narration Speed (${String.format("%.1fx", speechSpeedDraft)})", style = MaterialTheme.typography.labelLarge)
                    Slider(
                        value = speechSpeedDraft,
                        onValueChange = { speechSpeedDraft = it },
                        onValueChangeFinished = { onUpdateNarration(prefs.narrationLanguageCode, "MALE", speechSpeedDraft) },
                        valueRange = 0.7f..1.4f
                    )

                    Text("Narration Languages", style = MaterialTheme.typography.labelLarge, color = ChampionGold)
                    languageOptions.forEach { lang ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = lang.isSupported) { onUpdateNarration(lang.code, "MALE", speechSpeedDraft) }
                                .padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("${lang.displayName} (${lang.nativeLabel})", fontWeight = FontWeight.Medium)
                                Text(
                                    if (lang.isSupported) "Supported on device" else "Coming Soon",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (lang.isSupported) EmeraldPulse else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (lang.isSupported) {
                                FilterChip(
                                    selected = prefs.narrationLanguageCode == lang.code,
                                    onClick = { onUpdateNarration(lang.code, "MALE", speechSpeedDraft) },
                                    label = { Text(if (prefs.narrationLanguageCode == lang.code) "Active" else "Select") }
                                )
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = { onPreviewNarration(prefs.narrationLanguageCode, "MALE", speechSpeedDraft) },
                        modifier = Modifier.fillMaxWidth().testTag("voice_preview_button")
                    ) {
                        Icon(Icons.Default.VolumeUp, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Preview Male Coach Voice")
                    }
                }
            }

            // AI API & Provider Settings
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(18.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("AI API & Provider Settings", style = MaterialTheme.typography.titleMedium, color = ChampionGold, fontWeight = FontWeight.Bold)
                    AiProviderOption.entries.forEach { opt ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onUpdateAiSettings(opt, apiKeyDraft, modelIdDraft, customUrlDraft) }
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(opt.displayName, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            FilterChip(
                                selected = prefs.aiProvider == opt,
                                onClick = { onUpdateAiSettings(opt, apiKeyDraft, modelIdDraft, customUrlDraft) },
                                label = { Text(if (prefs.aiProvider == opt) "Selected" else "Use") }
                            )
                        }
                    }
                    if (prefs.aiProvider.requiresKey) {
                        OutlinedTextField(value = apiKeyDraft, onValueChange = { apiKeyDraft = it }, label = { Text("Provider API Key") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = modelIdDraft, onValueChange = { modelIdDraft = it }, label = { Text("Model ID") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        if (prefs.aiProvider == AiProviderOption.CUSTOM_OPENAI) {
                            OutlinedTextField(value = customUrlDraft, onValueChange = { customUrlDraft = it }, label = { Text("Chat Completions Endpoint URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        }
                        Button(onClick = { onUpdateAiSettings(prefs.aiProvider, apiKeyDraft, modelIdDraft, customUrlDraft) }, modifier = Modifier.fillMaxWidth()) {
                            Text("Save AI Provider Settings")
                        }
                    }
                }
            }

            // Notifications & Missed Workout Check
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(18.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Daily Reminders & Notifications", style = MaterialTheme.typography.titleMedium, color = ElectricCyan, fontWeight = FontWeight.Bold)
                    if (!hasNotifPermission) {
                        Surface(color = CoralAlert.copy(alpha = 0.14f), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = CoralAlert, modifier = Modifier.size(18.dp))
                                    Text("Notification permission is needed for missed-workout and friend alerts.", style = MaterialTheme.typography.bodySmall, color = CoralAlert)
                                }
                                OutlinedButton(onClick = { requestNotificationPermissionOrOpenSettings() }, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                                    Text(if (permissionDeniedOnce) "Open App Notification Settings" else "Allow Notifications")
                                }
                            }
                        }
                    }
                    Surface(
                        color = ElectricCyan.copy(alpha = 0.10f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().border(1.dp, ElectricCyan.copy(alpha = 0.3f), RoundedCornerShape(14.dp))
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text("Missed Workout Auto-Alert", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = ElectricCyan)
                                    Text("Notifies you automatically if you didn't work out today.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Switch(checked = prefs.missedWorkoutAlertEnabled, onCheckedChange = { handleMissedWorkoutToggle(it) }, modifier = Modifier.testTag("missed_workout_switch"))
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Daily Check Time", style = MaterialTheme.typography.bodyMedium)
                                OutlinedButton(onClick = { showMissedTimePicker = true }, modifier = Modifier.height(48.dp).testTag("missed_workout_time_button")) {
                                    Icon(Icons.Default.Schedule, contentDescription = null, tint = ChampionGold, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(formatDisplayTime(prefs.missedWorkoutHour, prefs.missedWorkoutMinute), fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    ReminderRow("Workout Reminder (6:00 PM)", prefs.reminderWorkout) { handleReminderToggle("workout", it) }
                    ReminderRow("Water Intake Reminder (11:00 AM)", prefs.reminderWater) { handleReminderToggle("water", it) }
                    ReminderRow("Sleep Wind-Down (10:00 PM)", prefs.reminderSleep) { handleReminderToggle("sleep", it) }
                    ReminderRow("Study Focus Reminder (4:00 PM)", prefs.reminderStudy) { handleReminderToggle("study", it) }
                    ReminderRow("Meditation Reminder (7:30 AM)", prefs.reminderMeditation) { handleReminderToggle("meditation", it) }
                    ReminderRow("Rest & Mobility Check-in (7:00 PM)", prefs.reminderRest) { handleReminderToggle("rest", it) }
                }
            }

            // Check Updates Card (GitHub Releases APK Checker)
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, ElectricCyan.copy(alpha = 0.3f), RoundedCornerShape(18.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.SystemUpdate, contentDescription = null, tint = ElectricCyan)
                        Text("App Updates (GitHub Releases)", style = MaterialTheme.typography.titleMedium, color = ElectricCyan, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        "Installed Version: v${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.labelLarge,
                        color = ChampionGold
                    )
                    OutlinedTextField(
                        value = repoSlugDraft,
                        onValueChange = { repoSlugDraft = it.trim().take(80) },
                        label = { Text("GitHub Repo (owner/repo)") },
                        placeholder = { Text("Rzdp-Srdr/Calisthenics") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("github_repo_input")
                    )
                    Button(
                        onClick = { onCheckUpdates(repoSlugDraft) },
                        enabled = !isCheckingUpdates,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("check_updates_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = Color(0xFF001E28))
                    ) {
                        if (isCheckingUpdates) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color(0xFF001E28))
                            Spacer(Modifier.width(8.dp))
                            Text("Checking GitHub...", fontWeight = FontWeight.Bold)
                        } else {
                            Icon(Icons.Default.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Check Updates", fontWeight = FontWeight.Bold)
                        }
                    }
                    if (!updateCheckStatus.isNullOrBlank()) {
                        Text(
                            text = updateCheckStatus,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (updateCheckStatus.contains("New APK", ignoreCase = true)) EmeraldPulse else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (prefs.pendingUpdateUrl.isNotBlank() && prefs.pendingUpdateVersion.isNotBlank()) {
                        Surface(
                            color = EmeraldPulse.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    "Pending Update Ready: v${prefs.pendingUpdateVersion}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = EmeraldPulse,
                                    fontWeight = FontWeight.Bold
                                )
                                if (prefs.pendingUpdateNotes.isNotBlank()) {
                                    Text(prefs.pendingUpdateNotes, style = MaterialTheme.typography.bodySmall)
                                }
                                Button(
                                    onClick = {
                                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(prefs.pendingUpdateUrl))
                                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        context.startActivity(intent)
                                    },
                                    modifier = Modifier.fillMaxWidth().height(46.dp)
                                ) {
                                    Icon(Icons.Default.Download, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Download APK")
                                }
                            }
                        }
                    }
                }
            }

            if (profile?.adminRole == true) {
                // Admin-Only: Manage & Ban Users
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, ChampionGold.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                        .testTag("admin_moderation_card")
                ) {
                    val filteredUsers = remember(allUsersForAdmin, adminUserSearchQuery) {
                        val q = adminUserSearchQuery.trim().lowercase()
                        if (q.isBlank()) allUsersForAdmin
                        else allUsersForAdmin.filter { u ->
                            u.nickname.lowercase().contains(q) ||
                                u.username.lowercase().contains(q) ||
                                u.shortUid.lowercase().contains(q)
                        }
                    }
                    val bannedCount = remember(allUsersForAdmin) { allUsersForAdmin.count { it.banned } }

                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.Security, contentDescription = null, tint = ChampionGold)
                                Text("Admin: Manage Users", style = MaterialTheme.typography.titleMedium, color = ChampionGold, fontWeight = FontWeight.Bold)
                            }
                            Surface(
                                color = ChampionGold.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    "${allUsersForAdmin.size} users • $bannedCount banned",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ChampionGold,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        OutlinedTextField(
                            value = adminUserSearchQuery,
                            onValueChange = { adminUserSearchQuery = it.take(40) },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = ElectricCyan) },
                            label = { Text("Search users by name, @username, or UID") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("admin_user_search_input")
                        )

                        if (filteredUsers.isEmpty()) {
                            Text(
                                "No registered users match your search yet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            val visibleUsers = if (showAllAdminUsers) filteredUsers else filteredUsers.take(8)
                            visibleUsers.forEach { target ->
                                val isSelf = target.userId == profile.userId || target.adminRole
                                Surface(
                                    color = if (target.banned) CoralAlert.copy(alpha = 0.12f)
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable(enabled = !isSelf) {
                                            banReasonDraft = target.banReason
                                            inspectedUserForBan = target
                                        }
                                        .testTag("admin_user_row_${target.userId}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        AthleteAvatarBadge(
                                            photoUrl = target.photoUrl,
                                            avatarId = target.avatarId,
                                            nickname = target.nickname,
                                            xp = target.xp,
                                            adminRole = target.adminRole,
                                            sizeDp = 42.dp
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Text(target.nickname.ifBlank { "Athlete" }, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                                if (target.adminRole) AdminPill()
                                                if (target.banned) {
                                                    Surface(color = CoralAlert, shape = RoundedCornerShape(50)) {
                                                        Text(
                                                            "BANNED",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = Color.White,
                                                            fontWeight = FontWeight.Bold,
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            Text(
                                                "${target.username.ifBlank { "@athlete" }} • UID: ${target.shortUid} • ${target.xp} XP",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (!isSelf) {
                                            Icon(
                                                imageVector = Icons.Default.Block,
                                                contentDescription = if (target.banned) "Manage unban" else "Manage ban",
                                                tint = if (target.banned) EmeraldPulse else CoralAlert,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            if (filteredUsers.size > 8) {
                                TextButton(
                                    onClick = { showAllAdminUsers = !showAllAdminUsers },
                                    modifier = Modifier.align(Alignment.End)
                                ) {
                                    Text(if (showAllAdminUsers) "Show fewer" else "Show all ${filteredUsers.size} users")
                                }
                            }
                        }
                    }
                }

                // Admin-Only: Receive Bugs Box (Replaces Report Bug for Admin)
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, ElectricCyan.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                        .testTag("admin_receive_bugs_card")
                ) {
                    val openCount = remember(adminBugReports) { adminBugReports.count { it.status != "RESOLVED" } }
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.Inbox, contentDescription = null, tint = ElectricCyan)
                                Text("Receive Bugs", style = MaterialTheme.typography.titleMedium, color = ElectricCyan, fontWeight = FontWeight.Bold)
                            }
                            Surface(
                                color = if (openCount > 0) CoralAlert.copy(alpha = 0.18f) else EmeraldPulse.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    "$openCount open • ${adminBugReports.size} total",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (openCount > 0) CoralAlert else EmeraldPulse,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        if (adminBugReports.isEmpty()) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    "Inbox empty — user bug reports will appear here automatically so you can inspect and fix them.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        } else {
                            adminBugReports.forEach { report ->
                                val isResolved = report.status == "RESOLVED"
                                Surface(
                                    color = if (isResolved) EmeraldPulse.copy(alpha = 0.08f) else CoralAlert.copy(alpha = 0.08f),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(
                                            1.dp,
                                            if (isResolved) EmeraldPulse.copy(alpha = 0.35f) else CoralAlert.copy(alpha = 0.35f),
                                            RoundedCornerShape(14.dp)
                                        )
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                "${report.category} • ${report.reporterName.ifBlank { "User" }} (${report.reporterUsername})",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Surface(
                                                color = if (isResolved) EmeraldPulse else CoralAlert,
                                                shape = RoundedCornerShape(50)
                                            ) {
                                                Text(
                                                    if (isResolved) "FIXED" else "OPEN",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color.White,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            report.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                formatBugDate(report.updatedAtClientMs),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            OutlinedButton(
                                                onClick = { onToggleBugResolved(report, "") },
                                                modifier = Modifier.height(40.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.CheckCircle,
                                                    contentDescription = null,
                                                    tint = if (isResolved) ChampionGold else EmeraldPulse,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(Modifier.width(6.dp))
                                                Text(if (isResolved) "Reopen" else "Mark Fixed")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // Normal Users ONLY: Report Bug Card
                val bugCategories = listOf("App Bug", "Camera Tracking", "Skills", "Leaderboard & Friends", "Schedule & Wellness")
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, CoralAlert.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                        .testTag("user_report_bug_card")
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.BugReport, contentDescription = null, tint = CoralAlert)
                            Text("Report Bug", style = MaterialTheme.typography.titleMedium, color = CoralAlert, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            "Spotted an issue or glitch? Describe it below and it goes straight to the admin's Receive Bugs inbox.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            bugCategories.forEach { cat ->
                                FilterChip(
                                    selected = bugCategoryDraft == cat,
                                    onClick = { bugCategoryDraft = cat },
                                    label = { Text(cat) }
                                )
                            }
                        }
                        OutlinedTextField(
                            value = bugDescriptionDraft,
                            onValueChange = { bugDescriptionDraft = it.take(500) },
                            label = { Text("Describe the issue") },
                            placeholder = { Text("What happened and which screen were you on?") },
                            minLines = 3,
                            maxLines = 5,
                            modifier = Modifier.fillMaxWidth().testTag("bug_description_input")
                        )
                        Button(
                            onClick = {
                                val cleanDesc = bugDescriptionDraft.trim()
                                if (cleanDesc.length >= 6) {
                                    onSubmitBugReport(bugCategoryDraft, cleanDesc)
                                    bugDescriptionDraft = ""
                                }
                            },
                            enabled = !isGuestMode && bugDescriptionDraft.trim().length >= 6,
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("send_bug_report_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = CoralAlert, contentColor = Color.White)
                        ) {
                            Icon(Icons.Default.BugReport, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                if (isGuestMode) "Connect Google Account to Send Bug Report" else "Send Bug Report",
                                fontWeight = FontWeight.Bold
                            )
                        }

                        if (myBugReports.isNotEmpty()) {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                            Text("Your Sent Reports", style = MaterialTheme.typography.labelLarge, color = ElectricCyan, fontWeight = FontWeight.Bold)
                            myBugReports.take(5).forEach { mine ->
                                val fixed = mine.status == "RESOLVED"
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(mine.category, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                            Text(
                                                if (fixed) "FIXED" else "OPEN",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (fixed) EmeraldPulse else ChampionGold,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Text(mine.description, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            DeveloperCreditsCard(compact = false)

            OutlinedButton(
                onClick = onSignOut,
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("sign_out_button"),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = CoralAlert)
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(if (isGuestMode) "Switch Account / Return to Login" else "Sign Out of Google Account")
            }

            Spacer(Modifier.height(16.dp))
        }
    }

    if (showEditAbilitiesDialog) {
        EditAbilitiesDialog(
            profile = profile,
            onDismiss = { showEditAbilitiesDialog = false },
            onSave = { nick, lvl, push, sq, pull, plk, hs, prior ->
                onUpdateLevelAndAbilities(nick, lvl, push, sq, pull, plk, hs, prior)
                showEditAbilitiesDialog = false
            }
        )
    }

    if (showMissedTimePicker) {
        MissedWorkoutTimePickerDialog(
            initialHour = prefs.missedWorkoutHour,
            initialMinute = prefs.missedWorkoutMinute,
            onDismiss = { showMissedTimePicker = false },
            onConfirm = { hour, minute ->
                showMissedTimePicker = false
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !ReminderScheduler.hasNotificationPermission(context)) {
                    onUpdateMissedWorkoutAlert(true, hour, minute)
                    notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    onUpdateMissedWorkoutAlert(true, hour, minute)
                }
            }
        )
    }

    if (showSwitchNameDialog) {
        SwitchNameDialog(
            currentName = profile?.nickname.orEmpty(),
            onDismiss = { showSwitchNameDialog = false },
            onConfirm = { newName ->
                showSwitchNameDialog = false
                onSwitchName(newName)
            },
            onReturnToLogin = {
                showSwitchNameDialog = false
                onSignOut()
            }
        )
    }

    inspectedUserForBan?.let { target ->
        AlertDialog(
            onDismissRequest = { inspectedUserForBan = null },
            icon = {
                Icon(
                    imageVector = Icons.Default.Block,
                    contentDescription = null,
                    tint = if (target.banned) EmeraldPulse else CoralAlert
                )
            },
            title = {
                Text(
                    if (target.banned) "Unban ${target.nickname}?" else "Ban ${target.nickname}?",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "${target.username.ifBlank { "@athlete" }} • UID: ${target.shortUid} • ${target.xp} XP",
                        style = MaterialTheme.typography.bodySmall,
                        color = ElectricCyan
                    )
                    if (target.banned) {
                        Text(
                            "Reason: ${target.banReason.ifBlank { "Suspended by Admin" }}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            "Unbanning will immediately restore full app access for this user.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        OutlinedTextField(
                            value = banReasonDraft,
                            onValueChange = { banReasonDraft = it.take(160) },
                            label = { Text("Ban Reason (Optional)") },
                            placeholder = { Text("e.g., Violating community rules") },
                            singleLine = false,
                            maxLines = 3,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (target.banned) {
                            onUnbanUser(target)
                        } else {
                            onBanUser(target, banReasonDraft.trim().ifBlank { "Suspended by Administrator" })
                        }
                        inspectedUserForBan = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (target.banned) EmeraldPulse else CoralAlert,
                        contentColor = Color.White
                    )
                ) {
                    Text(if (target.banned) "Unban User" else "Ban User", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { inspectedUserForBan = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

private fun formatBugDate(epochMs: Long): String {
    if (epochMs <= 0L) return "Just now"
    return try {
        SimpleDateFormat("MMM d, h:mm a", Locale.US).format(Date(epochMs))
    } catch (_: Exception) {
        "Recent"
    }
}

private fun formatDisplayTime(hour24: Int, minute: Int): String {
    val amPm = if (hour24 >= 12) "PM" else "AM"
    val h12 = when {
        hour24 == 0 -> 12
        hour24 > 12 -> hour24 - 12
        else -> hour24
    }
    return String.format("%d:%02d %s", h12, minute, amPm)
}

@Composable
private fun ReminderRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
