package com.example

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.camera.LiveCameraTrackerScreen
import com.example.data.local.ExerciseEntity
import com.example.data.local.PreferencesStore
import com.example.data.remote.ChallengeRoomDoc
import com.example.data.remote.GenderOption
import com.example.domain.EquipmentOption
import com.example.notifications.ReminderReceiver
import com.example.notifications.ReminderScheduler
import com.example.ui.MainViewModel
import com.example.ui.ProfileUiState
import com.example.ui.components.PostLoginDeveloperDialog
import com.example.ui.components.WelcomeBackRecapDialog
import com.example.ui.theme.CoralAlert
import com.example.ui.screens.AiTutorScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.FemaleWellnessOverlayScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.LeaderboardArenaScreen
import com.example.ui.screens.LearnLibraryScreen
import com.example.ui.screens.LifestyleHubScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.ProfileSettingsScreen
import com.example.ui.screens.ProgressAnalyticsScreen
import com.example.ui.screens.SessionStage
import com.example.ui.screens.SkillUnlockOverlayScreen
import com.example.ui.screens.WorkoutSessionScreen
import com.example.ui.screens.performGoogleSignIn
import com.example.ui.theme.CalisthenicsTheme
import com.example.ui.theme.ElectricCyan
import com.example.util.configureAppCheck
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    private val openWorkoutTriggerState = mutableIntStateOf(0)
    private val openArenaTriggerState = mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Must be called immediately after super.onCreate and before setContent / any Firebase call
        configureAppCheck(this, intent)
        ReminderScheduler.ensureChannelCreated(this)
        if (intent?.getBooleanExtra(ReminderReceiver.EXTRA_OPEN_WORKOUT, false) == true) {
            openWorkoutTriggerState.intValue += 1
        }
        if (intent?.getBooleanExtra(ReminderScheduler.EXTRA_OPEN_ARENA, false) == true) {
            openArenaTriggerState.intValue += 1
        }
        enableEdgeToEdge()

        setContent {
            val context = LocalContext.current
            val scope = rememberCoroutineScope()
            val auth = Firebase.auth
            val prefsStore = remember(context) { PreferencesStore(context.applicationContext) }

            var firebaseUserId by remember { mutableStateOf(auth.currentUser?.uid) }
            var firebaseDisplayName by remember { mutableStateOf(auth.currentUser?.displayName.orEmpty()) }
            var activeLocalUid by remember { mutableStateOf("") }
            var activeLocalName by remember { mutableStateOf("") }
            var sessionChecked by remember { mutableStateOf(false) }
            var pendingFreshLoginPopup by remember { mutableStateOf(false) }
            val openWorkoutTrigger by openWorkoutTriggerState
            val openArenaTrigger by openArenaTriggerState

            DisposableEffect(auth) {
                val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
                    firebaseUserId = firebaseAuth.currentUser?.uid
                    firebaseDisplayName = firebaseAuth.currentUser?.displayName.orEmpty()
                }
                auth.addAuthStateListener(listener)
                onDispose { auth.removeAuthStateListener(listener) }
            }

            LaunchedEffect(Unit) {
                val snap = prefsStore.getSnapshot()
                activeLocalUid = snap.activeLocalUserId
                activeLocalName = snap.activeLocalDisplayName
                if (auth.currentUser == null && activeLocalUid.isBlank()) {
                    androidx.compose.runtime.withFrameNanos { }
                    kotlinx.coroutines.delay(350L)
                    kotlinx.coroutines.withTimeoutOrNull(3000L) {
                        attemptAutoSignIn(context)
                    }
                    firebaseUserId = auth.currentUser?.uid
                    firebaseDisplayName = auth.currentUser?.displayName.orEmpty()
                }
                sessionChecked = true
            }

            val uid = firebaseUserId ?: activeLocalUid.takeIf { it.isNotBlank() }
            val effectiveDisplayName = if (firebaseUserId != null) firebaseDisplayName else activeLocalName

            if (!sessionChecked && uid == null) {
                CalisthenicsTheme(darkTheme = true) {
                    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = ElectricCyan)
                        }
                    }
                }
            } else if (uid == null) {
                CalisthenicsTheme(darkTheme = true) {
                    AuthScreen(
                        onSignedIn = { signedUid ->
                            pendingFreshLoginPopup = true
                            activeLocalUid = ""
                            activeLocalName = ""
                            firebaseUserId = signedUid
                            firebaseDisplayName = auth.currentUser?.displayName.orEmpty()
                        },
                        onContinueWithName = { enteredName ->
                            val localUid = PreferencesStore.buildLocalUserId(enteredName)
                            scope.launch {
                                pendingFreshLoginPopup = true
                                prefsStore.setActiveLocalUser(localUid, enteredName)
                                activeLocalUid = localUid
                                activeLocalName = enteredName
                            }
                        }
                    )
                }
            } else {
                key(uid) {
                    val vm: MainViewModel = viewModel(
                        key = uid,
                        factory = MainViewModel.Factory(context.applicationContext, uid, effectiveDisplayName)
                    )
                    AppMainHost(
                        vm = vm,
                        openWorkoutTrigger = openWorkoutTrigger,
                        openArenaTrigger = openArenaTrigger,
                        freshLoginCompleted = pendingFreshLoginPopup,
                        onConsumedFreshLogin = { pendingFreshLoginPopup = false },
                        onLinkedGoogle = { gUid, gName ->
                            activeLocalUid = ""
                            activeLocalName = ""
                            firebaseUserId = gUid
                            firebaseDisplayName = gName
                        },
                        onSwitchedLocal = { newLocalUid, newLocalName ->
                            activeLocalUid = newLocalUid
                            activeLocalName = newLocalName
                        },
                        onSignedOut = {
                            pendingFreshLoginPopup = false
                            firebaseUserId = null
                            firebaseDisplayName = ""
                            activeLocalUid = ""
                            activeLocalName = ""
                        }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra(ReminderReceiver.EXTRA_OPEN_WORKOUT, false)) {
            openWorkoutTriggerState.intValue += 1
        }
        if (intent.getBooleanExtra(ReminderScheduler.EXTRA_OPEN_ARENA, false)) {
            openArenaTriggerState.intValue += 1
        }
    }
}

private suspend fun attemptAutoSignIn(context: Context) {
    try {
        val cm = CredentialManager.create(context)
        val option = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(true)
            .setServerClientId(context.getString(R.string.default_web_client_id))
            .setAutoSelectEnabled(true)
            .build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(option)
            .build()
        val result = cm.getCredential(context, request)
        val cred = GoogleIdTokenCredential.createFrom(result.credential.data)
        Firebase.auth.signInWithCredential(
            GoogleAuthProvider.getCredential(cred.idToken, null)
        ).await()
    } catch (e: GetCredentialCancellationException) {
        Log.d("Auth", "Auto sign-in cancelled by user")
    } catch (e: GetCredentialException) {
        Log.d("Auth", "No authorized silent Google credential available")
    } catch (e: Exception) {
        Log.w("Auth", "Silent auto sign-in skipped", e)
    }
}

private enum class MainTab(val title: String, val testTag: String) {
    HOME("Home", "nav_home"),
    LEARN("Learn", "nav_learn"),
    LEADERBOARD("Leaderboard", "nav_leaderboard"),
    WORKOUT("Workout", "nav_workout"),
    PROFILE("Profile", "nav_profile")
}

private sealed interface ActiveOverlay {
    data object None : ActiveOverlay
    data class LiveCamera(val exercise: ExerciseEntity, val challengeRoom: ChallengeRoomDoc? = null) : ActiveOverlay
    data class WorkoutSession(val stage: SessionStage) : ActiveOverlay
    data object AiTutor : ActiveOverlay
    data class LifestyleHub(val tabIndex: Int) : ActiveOverlay
    data object SkillUnlock : ActiveOverlay
    data object ProgressCalendar : ActiveOverlay
    data object FemaleWellness : ActiveOverlay
}

@Composable
private fun AppMainHost(
    vm: MainViewModel,
    openWorkoutTrigger: Int,
    openArenaTrigger: Int,
    freshLoginCompleted: Boolean,
    onConsumedFreshLogin: () -> Unit,
    onLinkedGoogle: (googleUid: String, displayName: String) -> Unit,
    onSwitchedLocal: (localUid: String, displayName: String) -> Unit,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var isLinkingGoogle by remember { mutableStateOf(false) }

    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val profileState by vm.profileState.collectAsStateWithLifecycle()
    val syncStatus by vm.syncStatus.collectAsStateWithLifecycle()
    val lastSyncError by vm.lastSyncError.collectAsStateWithLifecycle()
    val isOnline by vm.isOnline.collectAsStateWithLifecycle()
    val currentDateTime by vm.currentDateTime.collectAsStateWithLifecycle()
    val todayIso by vm.todayIso.collectAsStateWithLifecycle()

    val exerciseCount by vm.exerciseCount.collectAsStateWithLifecycle()
    val filterState by vm.filterState.collectAsStateWithLifecycle()
    val filteredExercises by vm.filteredExercises.collectAsStateWithLifecycle()
    val activeWarmUp by vm.activeWarmUp.collectAsStateWithLifecycle()
    val activeWorkoutPlan by vm.activeWorkoutPlan.collectAsStateWithLifecycle()
    val selectedFocus by vm.selectedFocus.collectAsStateWithLifecycle()
    val selectedEquipment by vm.selectedEquipment.collectAsStateWithLifecycle()
    val weeklySchedule by vm.weeklySchedule.collectAsStateWithLifecycle()
    val isCheckingUpdates by vm.isCheckingUpdates.collectAsStateWithLifecycle()
    val updateCheckStatus by vm.updateCheckStatus.collectAsStateWithLifecycle()

    val workouts by vm.workouts.collectAsStateWithLifecycle()
    val sleepLogs by vm.sleepLogs.collectAsStateWithLifecycle()
    val waterLogs by vm.waterLogs.collectAsStateWithLifecycle()
    val studyLogs by vm.studyLogs.collectAsStateWithLifecycle()
    val meditationLogs by vm.meditationLogs.collectAsStateWithLifecycle()
    val skills by vm.skills.collectAsStateWithLifecycle()
    val downloads by vm.downloads.collectAsStateWithLifecycle()
    val dietCharts by vm.dietCharts.collectAsStateWithLifecycle()
    val calendarDays by vm.calendarDays.collectAsStateWithLifecycle()

    val languageOptions by vm.languageOptions.collectAsStateWithLifecycle()
    val isSpeaking by vm.isSpeaking.collectAsStateWithLifecycle()
    val isSpeechPaused by vm.isSpeechPaused.collectAsStateWithLifecycle()

    val tutorMessages by vm.tutorMessages.collectAsStateWithLifecycle()
    val isTutorStreaming by vm.isTutorStreaming.collectAsStateWithLifecycle()
    val tutorProviderUnavailable by vm.tutorProviderUnavailable.collectAsStateWithLifecycle()
    val statusBanner by vm.statusBanner.collectAsStateWithLifecycle()

    val leaderboardTier by vm.leaderboardTier.collectAsStateWithLifecycle()
    val leaderboardWeeklyOnly by vm.leaderboardWeeklyOnly.collectAsStateWithLifecycle()
    val leaderboardEntries by vm.leaderboardEntries.collectAsStateWithLifecycle()
    val incomingFriendRequests by vm.incomingFriendRequests.collectAsStateWithLifecycle()
    val outgoingFriendRequests by vm.outgoingFriendRequests.collectAsStateWithLifecycle()
    val myFollowers by vm.myFollowers.collectAsStateWithLifecycle()
    val myFollowing by vm.myFollowing.collectAsStateWithLifecycle()
    val inspectedFollowers by vm.inspectedFollowers.collectAsStateWithLifecycle()
    val inspectedFollowing by vm.inspectedFollowing.collectAsStateWithLifecycle()
    val userSearchResults by vm.userSearchResults.collectAsStateWithLifecycle()
    val isSearchingUsers by vm.isSearchingUsers.collectAsStateWithLifecycle()
    val activeChallengeRoom by vm.activeChallengeRoom.collectAsStateWithLifecycle()
    val comebackRecap by vm.comebackRecap.collectAsStateWithLifecycle()
    val showPostLoginDeveloperCard by vm.showPostLoginDeveloperCard.collectAsStateWithLifecycle()
    val myBanRecord by vm.myBanRecord.collectAsStateWithLifecycle()
    val allUsersForAdmin by vm.allUsersForAdmin.collectAsStateWithLifecycle()
    val adminBugReports by vm.adminBugReports.collectAsStateWithLifecycle()
    val myBugReports by vm.myBugReports.collectAsStateWithLifecycle()

    LaunchedEffect(statusBanner) {
        statusBanner?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            vm.clearBanner()
        }
    }

    var currentTab by remember { mutableStateOf(MainTab.HOME) }
    var learnInitialTab by remember { mutableIntStateOf(0) }
    var overlay by remember { mutableStateOf<ActiveOverlay>(ActiveOverlay.None) }

    LaunchedEffect(openWorkoutTrigger) {
        if (openWorkoutTrigger > 0) {
            overlay = ActiveOverlay.WorkoutSession(SessionStage.CHOOSE_PRE_START)
        }
    }

    LaunchedEffect(openArenaTrigger) {
        if (openArenaTrigger > 0) {
            overlay = ActiveOverlay.None
            currentTab = MainTab.LEADERBOARD
        }
    }

    val isExpandedScreen = LocalConfiguration.current.screenWidthDp >= 700

    CalisthenicsTheme(darkTheme = prefs.darkTheme) {
        when (val pState = profileState) {
            ProfileUiState.Loading -> {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            CircularProgressIndicator(color = ElectricCyan)
                            Text("Syncing your Calisthenics Coach...", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }

            is ProfileUiState.Error -> {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Sync Notice", style = MaterialTheme.typography.headlineSmall)
                            Text(pState.message, style = MaterialTheme.typography.bodyMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(onClick = { vm.manualSyncNow() }) { Text("Retry") }
                                OutlinedButton(onClick = {
                                    scope.launch {
                                        withContext(NonCancellable) {
                                            vm.preferencesStore.clearCachedProfile()
                                            try {
                                                CredentialManager.create(context)
                                                    .clearCredentialState(ClearCredentialStateRequest())
                                            } catch (_: Exception) {
                                            }
                                        }
                                        Firebase.auth.signOut()
                                        onSignedOut()
                                    }
                                }) {
                                    Text("Sign Out")
                                }
                            }
                        }
                    }
                }
            }

            is ProfileUiState.Success -> {
                val profile = pState.profile
                if (profile == null || !profile.onboardingDone) {
                    OnboardingScreen(
                        initialNickname = vm.authDisplayName,
                        isGuestMode = vm.isGuestMode,
                        googlePhotoUrl = vm.googlePhotoUrl,
                        onCheckUsernameAvailability = { raw -> vm.checkUsernameAvailability(raw) },
                        onSaveOnboarding = { nick, gender, lvl, push, sq, pull, plk, hs, prior, uname, photo, avatarId, eqSet, skipped ->
                            onConsumedFreshLogin()
                            vm.saveOnboarding(nick, gender, lvl, push, sq, pull, plk, hs, prior, uname, photo, avatarId, eqSet, skipped)
                        }
                    )
                } else {
                    val isBanned = !vm.isGuestMode && profile.adminRole != true && (myBanRecord?.banned == true)

                    LaunchedEffect(freshLoginCompleted, profile.onboardingDone, isBanned) {
                        if (freshLoginCompleted && profile.onboardingDone) {
                            if (!isBanned) {
                                vm.notifyFreshLoginCompleted()
                            }
                            onConsumedFreshLogin()
                        }
                    }

                    if (isBanned) {
                        Surface(
                            modifier = Modifier.fillMaxSize(),
                            color = MaterialTheme.colorScheme.background
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .windowInsetsPadding(WindowInsets.safeDrawing)
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    modifier = Modifier.fillMaxWidth().testTag("banned_lock_card")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Block,
                                            contentDescription = "Account Suspended",
                                            tint = CoralAlert
                                        )
                                        Text(
                                            text = "Account Suspended",
                                            style = MaterialTheme.typography.headlineSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = CoralAlert
                                        )
                                        Text(
                                            text = "Your account (${profile.username}) has been banned by the administrator.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            textAlign = TextAlign.Center
                                        )
                                        val reason = myBanRecord?.reason?.takeIf { it.isNotBlank() }
                                        if (reason != null) {
                                            Text(
                                                text = "Reason: $reason",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                        Button(
                                            onClick = {
                                                scope.launch {
                                                    withContext(NonCancellable) {
                                                        vm.preferencesStore.clearCachedProfile()
                                                        try {
                                                            CredentialManager.create(context)
                                                                .clearCredentialState(ClearCredentialStateRequest())
                                                        } catch (_: Exception) {
                                                        }
                                                    }
                                                    Firebase.auth.signOut()
                                                    onSignedOut()
                                                }
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = CoralAlert, contentColor = Color.White),
                                            modifier = Modifier.fillMaxWidth().testTag("banned_sign_out_button")
                                        ) {
                                            Text("Sign Out", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        if (showPostLoginDeveloperCard) {
                            PostLoginDeveloperDialog(
                                onDismiss = { vm.dismissPostLoginDeveloperCard() }
                            )
                        }
                        if (comebackRecap != null) {
                            WelcomeBackRecapDialog(
                                recap = comebackRecap!!,
                                onDismiss = { vm.dismissComebackRecap() },
                                onStartWorkout = { overlay = ActiveOverlay.WorkoutSession(SessionStage.CHOOSE_PRE_START) }
                            )
                        }

                    when (val active = overlay) {
                        is ActiveOverlay.LiveCamera -> {
                            LiveCameraTrackerScreen(
                                exercise = active.exercise,
                                challengeRoom = active.challengeRoom ?: activeChallengeRoom?.takeIf { active.challengeRoom != null },
                                currentUserId = vm.userId,
                                onPublishMultiplayerReps = { reps -> vm.publishMultiplayerReps(reps) },
                                onVoiceFeedback = { msg -> vm.voiceNarrator.speakText(msg) },
                                onSaveSession = { total, correct, inc, sets, secs, verified, wonDuel ->
                                    if (active.challengeRoom != null) {
                                        vm.publishMultiplayerReps(correct, finished = true)
                                        vm.leaveChallengeRoom()
                                    }
                                    vm.logWorkout(active.exercise, total, correct, inc, sets, secs, verified, wonDuel)
                                    overlay = ActiveOverlay.None
                                },
                                onBack = { overlay = ActiveOverlay.None }
                            )
                        }

                        is ActiveOverlay.WorkoutSession -> {
                            WorkoutSessionScreen(
                                focus = selectedFocus,
                                warmUpExercises = activeWarmUp,
                                dailyWorkoutPlan = activeWorkoutPlan,
                                meditationSoundEngine = vm.meditationSound,
                                selectedEquipment = selectedEquipment,
                                onSpeakExercise = { ex -> vm.voiceNarrator.speakExercise(ex) },
                                onOpenCameraTracker = { ex -> overlay = ActiveOverlay.LiveCamera(ex) },
                                onSaveMeditation = { secs, pattern -> vm.logMeditationSession(secs, pattern) },
                                onLogManualSet = { ex, reps ->
                                    vm.logWorkout(ex, reps, reps, 0, 1, 45, false)
                                },
                                onDownloadDailyPlan = { title, exList ->
                                    vm.downloadDailyPlanOffline(title, exList)
                                },
                                onBack = { overlay = ActiveOverlay.None },
                                initialStage = active.stage
                            )
                        }

                        ActiveOverlay.AiTutor -> {
                            AiTutorScreen(
                                messages = tutorMessages,
                                isStreaming = isTutorStreaming,
                                providerUnavailable = tutorProviderUnavailable,
                                activeProvider = prefs.aiProvider,
                                isOnline = isOnline,
                                onSendQuestion = { vm.askTutor(it) },
                                onSpeakMessage = { vm.voiceNarrator.speakText(it) },
                                onOpenAiSettings = {
                                    overlay = ActiveOverlay.None
                                    currentTab = MainTab.PROFILE
                                },
                                onBack = { overlay = ActiveOverlay.None }
                            )
                        }

                        is ActiveOverlay.LifestyleHub -> {
                            LifestyleHubScreen(
                                initialTab = active.tabIndex,
                                todayIso = todayIso,
                                profile = profile,
                                sleepLogs = sleepLogs,
                                waterLogs = waterLogs,
                                dietCharts = dietCharts,
                                studyLogs = studyLogs,
                                onLogSleep = { bh, bm, wh, wm, note -> vm.logSleep(bh, bm, wh, wm, note) },
                                onAddWater = { vm.addWaterIntake(it) },
                                onUpdateWaterGoal = { vm.updateWaterGoal(it) },
                                onShuffleDiet = { veg, allergies -> vm.shuffleDietChart(veg, allergies) },
                                onReplaceMeal = { chart, meal -> vm.replaceSingleMealInChart(chart, meal) },
                                onToggleSaveDiet = { vm.toggleSaveDietChart(it) },
                                onLogStudy = { secs, mode, pomos -> vm.logStudySession(secs, mode, pomos) },
                                onLogPeriodStartedToday = { vm.logPeriodStartedToday() },
                                onUpdateCycleAndSos = { cyc, per, sos -> vm.updateFemaleCycleAndSos(cyc, per, sos) },
                                onSpeakCue = { txt -> vm.voiceNarrator.speakText(txt) },
                                onBack = { overlay = ActiveOverlay.None }
                            )
                        }

                        ActiveOverlay.SkillUnlock -> {
                            SkillUnlockOverlayScreen(
                                skills = skills,
                                userProfile = profile,
                                downloadedTitles = downloads.map { it.title }.toSet(),
                                onUnlockSkill = { vm.unlockSkill(it) },
                                onToggleStage = { sk, idx -> vm.toggleSkillStageCompleted(sk, idx) },
                                onAddStagePracticeTime = { skId, idx, secs -> vm.addSkillStagePracticeSeconds(skId, idx, secs) },
                                onDownloadSkill = { vm.downloadSkillOffline(it) },
                                onDownloadSkillByName = { vm.downloadSkillByName(it) },
                                onSpeakCue = { txt -> vm.voiceNarrator.speakText(txt) },
                                onLaunchStageCamera = { stage ->
                                    val stageEx = ExerciseEntity(
                                        id = stage.exerciseId.ifBlank { "stage_${stage.index}" },
                                        name = stage.title,
                                        category = "Skill",
                                        subcategory = "Roadmap",
                                        exerciseType = if ("hold" in stage.completionCriteria.lowercase() || "sec" in stage.completionCriteria.lowercase()) "HOLD" else "REPS",
                                        difficulty = "Progressive",
                                        muscles = "Full Body",
                                        equipment = "None",
                                        startingPosition = stage.description,
                                        instructions = "${stage.description} (${stage.completionCriteria})",
                                        breathing = "Steady controlled breathing",
                                        commonMistakes = "Skipping prerequisite stage",
                                        safetyNotes = stage.safetyCue,
                                        prerequisites = "",
                                        progressions = "",
                                        easierAlternatives = "",
                                        recommendedSetsReps = "${stage.completionCriteria} (~${stage.sessionMinutes} min)",
                                        cameraAngle = stage.cameraAngle,
                                        requiredLandmarks = "Shoulders, Elbows, Hips, Knees",
                                        animProfile = stage.animProfile,
                                        isWarmUp = false
                                    )
                                    overlay = ActiveOverlay.LiveCamera(stageEx)
                                },
                                onBack = { overlay = ActiveOverlay.None }
                            )
                        }

                        ActiveOverlay.FemaleWellness -> {
                            FemaleWellnessOverlayScreen(
                                profile = profile,
                                todayIso = todayIso,
                                waterLogs = waterLogs,
                                onLogPeriodStartedToday = { vm.logPeriodStartedToday() },
                                onUpdateCycleAndSos = { cyc, per, sos -> vm.updateFemaleCycleAndSos(cyc, per, sos) },
                                onAddWater = { vm.addWaterIntake(it) },
                                onSpeakCue = { txt -> vm.voiceNarrator.speakText(txt) },
                                onBack = { overlay = ActiveOverlay.None }
                            )
                        }

                        ActiveOverlay.ProgressCalendar -> {
                            BackHandler { overlay = ActiveOverlay.None }
                            Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .windowInsetsPadding(WindowInsets.safeDrawing)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        IconButton(onClick = { overlay = ActiveOverlay.None }) {
                                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                                        }
                                        Spacer(Modifier.width(6.dp))
                                        Text("30-Day Progress & Analytics", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                    }
                                    Box(modifier = Modifier.weight(1f)) {
                                        ProgressAnalyticsScreen(
                                            todayIso = todayIso,
                                            profile = profile,
                                            calendarDays = calendarDays,
                                            workouts = workouts,
                                            skills = skills,
                                            sleepLogs = sleepLogs,
                                            waterLogs = waterLogs,
                                            studyLogs = studyLogs,
                                            meditationLogs = meditationLogs,
                                            onToggleProgramPaused = { vm.toggleProgramPaused() },
                                            onGenerateNext30Days = { vm.generateNext30DaysProgram() },
                                            onUpdateDayStatus = { day, st -> vm.updateCalendarDayStatus(day, st) }
                                        )
                                    }
                                }
                            }
                        }

                        ActiveOverlay.None -> {
                            Scaffold(
                                snackbarHost = { SnackbarHost(snackbarHostState) },
                                contentWindowInsets = WindowInsets.safeDrawing,
                                bottomBar = {
                                    if (!isExpandedScreen) {
                                        NavigationBar {
                                            MainTab.entries.forEach { tab ->
                                                NavigationBarItem(
                                                    selected = currentTab == tab,
                                                    onClick = {
                                                        if (tab == MainTab.WORKOUT) {
                                                            overlay = ActiveOverlay.WorkoutSession(SessionStage.CHOOSE_PRE_START)
                                                        } else {
                                                            currentTab = tab
                                                        }
                                                    },
                                                    icon = { Icon(tabIcon(tab), contentDescription = tab.title) },
                                                    label = { Text(tab.title, maxLines = 1) },
                                                    modifier = Modifier.testTag(tab.testTag)
                                                )
                                            }
                                        }
                                    }
                                }
                            ) { innerPadding ->
                                Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                                    if (isExpandedScreen) {
                                        NavigationRail(modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing)) {
                                            MainTab.entries.forEach { tab ->
                                                NavigationRailItem(
                                                    selected = currentTab == tab,
                                                    onClick = {
                                                        if (tab == MainTab.WORKOUT) {
                                                            overlay = ActiveOverlay.WorkoutSession(SessionStage.CHOOSE_PRE_START)
                                                        } else {
                                                            currentTab = tab
                                                        }
                                                    },
                                                    icon = { Icon(tabIcon(tab), contentDescription = tab.title) },
                                                    label = { Text(tab.title) }
                                                )
                                            }
                                        }
                                    }

                                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                                        when (currentTab) {
                                            MainTab.HOME -> HomeDashboardScreen(
                                                profile = profile,
                                                syncStatus = syncStatus,
                                                lastSyncError = lastSyncError,
                                                currentDateTime = currentDateTime,
                                                todayIso = todayIso,
                                                selectedFocus = selectedFocus,
                                                selectedEquipment = selectedEquipment,
                                                weeklySchedule = weeklySchedule,
                                                calendarDays = calendarDays,
                                                workouts = workouts,
                                                skills = skills,
                                                sleepLogs = sleepLogs,
                                                waterLogs = waterLogs,
                                                studyLogs = studyLogs,
                                                meditationLogs = meditationLogs,
                                                dietCharts = dietCharts,
                                                onSelectFocus = { vm.selectWorkoutFocus(it) },
                                                onToggleEquipment = { eq ->
                                                    val next = if (eq == EquipmentOption.NO_EQUIPMENT) {
                                                        setOf(EquipmentOption.NO_EQUIPMENT)
                                                    } else {
                                                        val base = selectedEquipment - EquipmentOption.NO_EQUIPMENT
                                                        if (eq in selectedEquipment) (base - eq).ifEmpty { setOf(EquipmentOption.NO_EQUIPMENT) }
                                                        else base + eq
                                                    }
                                                    vm.updateEquipmentSelection(next)
                                                },
                                                onSelectWeekdaySplit = { day, part -> vm.updateWeeklySplitDay(day, part) },
                                                onOpenFemaleWellness = {
                                                    if (GenderOption.fromId(profile.gender) == GenderOption.FEMALE) {
                                                        overlay = ActiveOverlay.FemaleWellness
                                                    }
                                                },
                                                onStartToday = { overlay = ActiveOverlay.WorkoutSession(SessionStage.CHOOSE_PRE_START) },
                                                onOpenLiveCameraQuick = {
                                                    val quickEx = activeWorkoutPlan.firstOrNull()
                                                        ?: filteredExercises.firstOrNull()
                                                    if (quickEx != null) {
                                                        overlay = ActiveOverlay.LiveCamera(quickEx)
                                                    } else {
                                                        currentTab = MainTab.LEARN
                                                    }
                                                },
                                                onOpenAiTutor = { overlay = ActiveOverlay.AiTutor },
                                                onOpenSkillUnlock = { overlay = ActiveOverlay.SkillUnlock },
                                                onOpenLifestyleTab = { tabIdx -> overlay = ActiveOverlay.LifestyleHub(tabIdx) },
                                                onOpenProgressCalendar = { overlay = ActiveOverlay.ProgressCalendar },
                                                onManualSync = { vm.manualSyncNow() }
                                            )

                                            MainTab.LEARN -> LearnLibraryScreen(
                                                totalCount = exerciseCount,
                                                userProfile = profile,
                                                filterState = filterState,
                                                exercises = filteredExercises,
                                                skills = skills,
                                                downloads = downloads,
                                                isSpeaking = isSpeaking,
                                                isSpeechPaused = isSpeechPaused,
                                                onUpdateFilter = { vm.updateFilters(it) },
                                                onSpeakExercise = { vm.voiceNarrator.speakExercise(it) },
                                                onPauseSpeech = { vm.voiceNarrator.pause() },
                                                onReplaySpeech = { vm.voiceNarrator.resumeOrReplay() },
                                                onTrackExerciseCamera = { ex -> overlay = ActiveOverlay.LiveCamera(ex) },
                                                onOpenAiTutor = { overlay = ActiveOverlay.AiTutor },
                                                onDownloadExercise = { vm.downloadExerciseOffline(it) },
                                                onUnlockSkill = { vm.unlockSkill(it) },
                                                onToggleSkillStage = { sk, idx -> vm.toggleSkillStageCompleted(sk, idx) },
                                                onAddSkillStagePracticeTime = { skId, idx, secs -> vm.addSkillStagePracticeSeconds(skId, idx, secs) },
                                                onDownloadSkill = { vm.downloadSkillOffline(it) },
                                                onDownloadSkillByName = { vm.downloadSkillByName(it) },
                                                onDeleteDownload = { vm.deleteDownload(it) },
                                                onImportJson = { vm.importExercisesJson(it) },
                                                initialTab = learnInitialTab
                                            )

                                            MainTab.LEADERBOARD -> LeaderboardArenaScreen(
                                                isGuestMode = vm.isGuestMode,
                                                myProfile = profile,
                                                leaderboard = leaderboardEntries,
                                                selectedTier = leaderboardTier,
                                                weeklyOnly = leaderboardWeeklyOnly,
                                                incomingRequests = incomingFriendRequests,
                                                outgoingRequests = outgoingFriendRequests,
                                                searchResults = userSearchResults,
                                                isSearching = isSearchingUsers,
                                                inspectedFollowers = inspectedFollowers,
                                                inspectedFollowing = inspectedFollowing,
                                                myFollowingUids = myFollowing.map { it.targetUid }.toSet(),
                                                activeRoom = activeChallengeRoom,
                                                availableExercises = filteredExercises,
                                                onSelectTier = { vm.setLeaderboardTier(it) },
                                                onToggleWeekly = { vm.setLeaderboardWeeklyOnly(it) },
                                                onSearchFriends = { vm.searchFriends(it) },
                                                onSendFriendRequest = { vm.sendFriendRequest(it) },
                                                onRespondFriendRequest = { req, accept -> vm.respondFriendRequest(req, accept) },
                                                onLoadFollowLists = { uid -> vm.loadFollowLists(uid) },
                                                onToggleFollow = { target, following -> vm.toggleFollow(target, following) },
                                                onStartQuickMatch = { tier -> vm.startQuickMatch(tier) },
                                                onCreateFriendRoom = { vm.createFriendRoom() },
                                                onJoinRoomCode = { code -> vm.joinRoomByCode(code) },
                                                onSwitchRoomToAiRival = { code -> vm.switchRoomToAiRival(code) },
                                                onChallengePlayer = { target -> vm.challengePlayer(target) },
                                                onLaunchLiveMatchCamera = { room, ex ->
                                                    overlay = ActiveOverlay.LiveCamera(ex, room)
                                                },
                                                onLeaveRoom = { vm.leaveChallengeRoom() },
                                                onOpenGoogleSignInSettings = { currentTab = MainTab.PROFILE }
                                            )

                                            MainTab.WORKOUT -> {
                                                HomeDashboardScreen(
                                                    profile = profile,
                                                    syncStatus = syncStatus,
                                                    lastSyncError = lastSyncError,
                                                    currentDateTime = currentDateTime,
                                                    todayIso = todayIso,
                                                    selectedFocus = selectedFocus,
                                                    selectedEquipment = selectedEquipment,
                                                    weeklySchedule = weeklySchedule,
                                                    calendarDays = calendarDays,
                                                    workouts = workouts,
                                                    skills = skills,
                                                    sleepLogs = sleepLogs,
                                                    waterLogs = waterLogs,
                                                    studyLogs = studyLogs,
                                                    meditationLogs = meditationLogs,
                                                    dietCharts = dietCharts,
                                                    onSelectFocus = { vm.selectWorkoutFocus(it) },
                                                    onToggleEquipment = { eq ->
                                                        val next = if (eq == EquipmentOption.NO_EQUIPMENT) {
                                                            setOf(EquipmentOption.NO_EQUIPMENT)
                                                        } else {
                                                            val base = selectedEquipment - EquipmentOption.NO_EQUIPMENT
                                                            if (eq in selectedEquipment) (base - eq).ifEmpty { setOf(EquipmentOption.NO_EQUIPMENT) }
                                                            else base + eq
                                                        }
                                                        vm.updateEquipmentSelection(next)
                                                    },
                                                    onSelectWeekdaySplit = { day, part -> vm.updateWeeklySplitDay(day, part) },
                                                    onOpenFemaleWellness = {
                                                        if (GenderOption.fromId(profile.gender) == GenderOption.FEMALE) {
                                                            overlay = ActiveOverlay.FemaleWellness
                                                        }
                                                    },
                                                    onStartToday = { overlay = ActiveOverlay.WorkoutSession(SessionStage.CHOOSE_PRE_START) },
                                                    onOpenLiveCameraQuick = {
                                                        activeWorkoutPlan.firstOrNull()?.let { overlay = ActiveOverlay.LiveCamera(it) }
                                                    },
                                                    onOpenAiTutor = { overlay = ActiveOverlay.AiTutor },
                                                    onOpenSkillUnlock = { overlay = ActiveOverlay.SkillUnlock },
                                                    onOpenLifestyleTab = { tabIdx -> overlay = ActiveOverlay.LifestyleHub(tabIdx) },
                                                    onOpenProgressCalendar = { overlay = ActiveOverlay.ProgressCalendar },
                                                    onManualSync = { vm.manualSyncNow() }
                                                )
                                            }

                                            MainTab.PROFILE -> ProfileSettingsScreen(
                                                profile = profile,
                                                prefs = prefs,
                                                syncStatus = syncStatus,
                                                lastSyncError = lastSyncError,
                                                isGuestMode = vm.isGuestMode,
                                                isLinkingGoogle = isLinkingGoogle,
                                                languageOptions = languageOptions,
                                                downloadsCount = downloads.size,
                                                followersCount = myFollowers.size,
                                                followingCount = myFollowing.size,
                                                selectedEquipment = selectedEquipment,
                                                onUpdateEquipment = { eqSet -> vm.updateEquipmentSelection(eqSet) },
                                                isCheckingUpdates = isCheckingUpdates,
                                                updateCheckStatus = updateCheckStatus,
                                                onCheckUpdates = { repoSlug -> vm.checkForAppUpdates(repoSlug) },
                                                onOpenFemaleWellness = {
                                                    if (GenderOption.fromId(profile.gender) == GenderOption.FEMALE) {
                                                        overlay = ActiveOverlay.FemaleWellness
                                                    }
                                                },
                                                allUsersForAdmin = allUsersForAdmin,
                                                adminBugReports = adminBugReports,
                                                myBugReports = myBugReports,
                                                onBanUser = { target, reason -> vm.banUser(target, reason) },
                                                onUnbanUser = { target -> vm.unbanUser(target) },
                                                onSubmitBugReport = { cat, desc -> vm.submitBugReport(cat, desc) },
                                                onToggleBugResolved = { report, note -> vm.toggleBugResolved(report, note) },
                                                onUpdateLevelAndAbilities = { nick, lvl, push, sq, pull, plk, hs, prior ->
                                                    vm.updateCalisthenicsLevelAndAbilities(nick, lvl, push, sq, pull, plk, hs, prior)
                                                },
                                                onUpdateSocialLinks = { ig, fb -> vm.updateSocialLinks(ig, fb) },
                                                onUpdateAvatar = { photo, av -> vm.updateAvatar(photo, av) },
                                                onOpenComebackRecap = { vm.openComebackRecapManually() },
                                                onOpenProgressCalendar = { overlay = ActiveOverlay.ProgressCalendar },
                                                onToggleDarkTheme = { vm.setDarkTheme(it) },
                                                onUpdateNarration = { l, v, s -> vm.updateNarrationSettings(l, v, s) },
                                                onPreviewNarration = { l, v, s -> vm.previewNarration(l, v, s) },
                                                onUpdateAiSettings = { p, k, m, u -> vm.updateAiSettings(p, k, m, u) },
                                                onToggleReminder = { t, e -> vm.setReminder(t, e) },
                                                onUpdateMissedWorkoutAlert = { en, h, m -> vm.updateMissedWorkoutAlert(en, h, m) },
                                                onOpenOfflineManager = {
                                                    learnInitialTab = 2
                                                    currentTab = MainTab.LEARN
                                                },
                                                onManualSync = { vm.manualSyncNow() },
                                                onConnectGoogleAccount = {
                                                    if (!isLinkingGoogle) {
                                                        isLinkingGoogle = true
                                                        scope.launch {
                                                            try {
                                                                val (gUid, gName) = performGoogleSignIn(context)
                                                                withContext(NonCancellable) {
                                                                    vm.migrateGuestToGoogle(gUid, gName)
                                                                }
                                                                onLinkedGoogle(gUid, gName)
                                                            } catch (_: GetCredentialCancellationException) {
                                                                vm.showBanner("Google connection cancelled.")
                                                            } catch (e: Exception) {
                                                                vm.showBanner("Could not connect Google: ${e.localizedMessage ?: "Retry"}")
                                                            } finally {
                                                                isLinkingGoogle = false
                                                            }
                                                        }
                                                    }
                                                },
                                                onSwitchName = { newName ->
                                                    scope.launch {
                                                        val (newLocalUid, cleanName) = vm.switchLocalName(newName)
                                                        onSwitchedLocal(newLocalUid, cleanName)
                                                    }
                                                },
                                                onSignOut = {
                                                    scope.launch {
                                                        if (vm.isGuestMode) {
                                                            withContext(NonCancellable) {
                                                                vm.preferencesStore.clearActiveLocalUser()
                                                            }
                                                            onSignedOut()
                                                        } else {
                                                            try {
                                                                withContext(NonCancellable) {
                                                                    vm.preferencesStore.clearCachedProfile()
                                                                    CredentialManager.create(context)
                                                                        .clearCredentialState(ClearCredentialStateRequest())
                                                                }
                                                            } catch (_: Exception) {
                                                            }
                                                            Firebase.auth.signOut()
                                                            onSignedOut()
                                                        }
                                                    }
                                                }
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
}

private fun tabIcon(tab: MainTab) = when (tab) {
    MainTab.HOME -> Icons.Default.Home
    MainTab.LEARN -> Icons.Default.MenuBook
    MainTab.LEADERBOARD -> Icons.Default.EmojiEvents
    MainTab.WORKOUT -> Icons.Default.FitnessCenter
    MainTab.PROFILE -> Icons.Default.Person
}
