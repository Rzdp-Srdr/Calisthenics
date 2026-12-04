package com.example.ui

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.audio.MeditationSoundEngine
import com.example.audio.NarrationLanguageOption
import com.example.audio.VoiceNarratorManager
import com.example.data.local.AiProviderOption
import com.example.data.local.AppDatabase
import com.example.data.local.AppPreferences
import com.example.data.local.CalendarDayEntity
import com.example.data.local.DietChartEntity
import com.example.data.local.DownloadedTrainingEntity
import com.example.data.local.ExerciseEntity
import com.example.data.local.MeditationLogEntity
import com.example.data.local.PreferencesStore
import com.example.data.local.SkillProgressEntity
import com.example.data.local.SleepLogEntity
import com.example.data.local.StudyLogEntity
import com.example.data.local.WaterLogEntity
import com.example.data.local.WorkoutLogEntity
import com.example.data.remote.AiCoachService
import com.example.data.remote.AiStreamChunk
import com.example.data.remote.ArenaRepository
import com.example.data.remote.BanRecordDoc
import com.example.data.remote.BugReportDoc
import com.example.data.remote.CalisthenicsLevel
import com.example.data.remote.ChallengeRoomDoc
import com.example.data.remote.CloudSyncRepository
import com.example.data.remote.FollowDoc
import com.example.data.remote.FriendRequestDoc
import com.example.data.remote.GenderOption
import com.example.data.remote.GitHubUpdateChecker
import com.example.data.remote.PublicProfileDoc
import com.example.data.remote.UpdateCheckOutcome
import com.example.data.remote.UserProfileDoc
import com.example.domain.BodyPartFocus
import com.example.domain.ComebackRecapData
import com.example.domain.DietCatalog
import com.example.domain.DietMeal
import com.example.domain.EquipmentCatalog
import com.example.domain.EquipmentOption
import com.example.domain.SkillRoadmapEngine
import com.example.domain.WarmUpEngine
import com.example.domain.WeekdaySlot
import com.example.domain.WeeklySplitEngine
import com.example.domain.WorkoutFocus
import com.example.domain.XpProgressionEngine
import com.example.notifications.ReminderScheduler
import com.example.util.DateUtils
import com.example.util.NetworkMonitor
import com.example.util.SyncStatus
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import kotlin.random.Random

sealed interface ProfileUiState {
    data object Loading : ProfileUiState
    data class Success(val profile: UserProfileDoc?) : ProfileUiState
    data class Error(val message: String) : ProfileUiState
}

data class ExerciseFilterState(
    val query: String = "",
    val category: String = "All",
    val difficulty: String = "All",
    val equipment: String = "All",
    val exerciseType: String = "All"
)

data class TutorChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val timestampLabel: String,
    val isOfflineBadge: Boolean = false
)

class MainViewModel(
    private val appContext: Context,
    val userId: String,
    val authDisplayName: String
) : ViewModel() {

    private val db = AppDatabase.getInstance(appContext)
    private val exerciseDao = db.exerciseDao()
    private val lifestyleDao = db.lifestyleDao()
    val preferencesStore = PreferencesStore(appContext)
    private val cloudSync = CloudSyncRepository(appContext, lifestyleDao)
    private val arenaRepo = ArenaRepository(appContext)
    private val aiCoachService = AiCoachService(exerciseDao)
    private val networkMonitor = NetworkMonitor(appContext)
    val voiceNarrator = VoiceNarratorManager(appContext)
    val meditationSound = MeditationSoundEngine()

    val isGuestMode: Boolean = PreferencesStore.isLocalUserId(userId)
    val googlePhotoUrl: String = if (!isGuestMode) Firebase.auth.currentUser?.photoUrl?.toString().orEmpty() else ""
    val googleEmail: String? = if (!isGuestMode) Firebase.auth.currentUser?.email else null
    private val _verifiedAdminClaimOwner = MutableStateFlow(false)
    val verifiedAdminClaimOwner: StateFlow<Boolean> = _verifiedAdminClaimOwner.asStateFlow()

    private fun canCloudSync(): Boolean = !isGuestMode && isOnline.value

    private fun scopedId(raw: String): String =
        if (isGuestMode) "${userId.take(16)}_$raw".take(120) else raw.take(120)

    private val _syncStatus = MutableStateFlow(
        if (isGuestMode) SyncStatus.LOCAL_ONLY
        else if (networkMonitor.isCurrentlyOnline()) SyncStatus.ONLINE else SyncStatus.OFFLINE
    )
    val syncStatus: StateFlow<SyncStatus> = _syncStatus.asStateFlow()

    val isOnline: StateFlow<Boolean> = networkMonitor.onlineFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, networkMonitor.isCurrentlyOnline())

    val prefs: StateFlow<AppPreferences> = preferencesStore.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppPreferences())

    private val _currentDateTime = MutableStateFlow(DateUtils.formatCurrentDateTime())
    val currentDateTime: StateFlow<String> = _currentDateTime.asStateFlow()

    private val _todayIso = MutableStateFlow(DateUtils.todayIso())
    val todayIso: StateFlow<String> = _todayIso.asStateFlow()

    private val _lastSyncError = MutableStateFlow<String?>(null)
    val lastSyncError: StateFlow<String?> = _lastSyncError.asStateFlow()

    private val _localProfileFlow = MutableStateFlow<UserProfileDoc?>(null)

    val profileState: StateFlow<ProfileUiState> = if (isGuestMode) {
        flow {
            val saved = preferencesStore.getLocalProfile(userId)
            _localProfileFlow.value = saved
            emitAll(_localProfileFlow.map { ProfileUiState.Success(it) })
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ProfileUiState.Loading)
    } else {
        cloudSync.observeUserProfile(userId)
            .onEach { remoteProfile ->
                _lastSyncError.value = null
                if (remoteProfile != null) {
                    preferencesStore.cacheUserProfile(remoteProfile)
                }
            }
            .map<UserProfileDoc?, ProfileUiState> { ProfileUiState.Success(it) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                val msg = fsError?.localizedMessage ?: error.localizedMessage ?: "Cloud sync temporarily unavailable"
                _lastSyncError.value = msg
                _syncStatus.value = SyncStatus.ATTENTION
                val cached = preferencesStore.getCachedUserProfile(userId)
                if (cached != null) {
                    emit(ProfileUiState.Success(cached))
                } else {
                    emit(ProfileUiState.Error(msg))
                }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ProfileUiState.Loading)
    }

    val exerciseCount: StateFlow<Int> = exerciseDao.observeCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    private val _filterState = MutableStateFlow(ExerciseFilterState())
    val filterState: StateFlow<ExerciseFilterState> = _filterState.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val filteredExercises: StateFlow<List<ExerciseEntity>> = _filterState
        .flatMapLatest { f ->
            exerciseDao.searchExercises(
                query = f.query.trim(),
                category = f.category,
                difficulty = f.difficulty,
                equipment = f.equipment,
                exerciseType = f.exerciseType
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val workouts: StateFlow<List<WorkoutLogEntity>> = lifestyleDao.observeWorkouts(userId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val sleepLogs: StateFlow<List<SleepLogEntity>> = lifestyleDao.observeSleepLogs(userId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val waterLogs: StateFlow<List<WaterLogEntity>> = lifestyleDao.observeWaterLogs(userId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val studyLogs: StateFlow<List<StudyLogEntity>> = lifestyleDao.observeStudyLogs(userId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val meditationLogs: StateFlow<List<MeditationLogEntity>> = lifestyleDao.observeMeditationLogs(userId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val skills: StateFlow<List<SkillProgressEntity>> = lifestyleDao.observeSkills(userId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val downloads: StateFlow<List<DownloadedTrainingEntity>> = lifestyleDao.observeDownloads(userId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dietCharts: StateFlow<List<DietChartEntity>> = lifestyleDao.observeDietCharts(userId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val calendarDays: StateFlow<List<CalendarDayEntity>> = lifestyleDao.observeCalendarDays(userId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val languageOptions: StateFlow<List<NarrationLanguageOption>> = voiceNarrator.languageOptions
    val isSpeaking: StateFlow<Boolean> = voiceNarrator.isSpeaking
    val isSpeechPaused: StateFlow<Boolean> = voiceNarrator.isPaused

    private val _selectedEquipment = MutableStateFlow(setOf(EquipmentOption.NO_EQUIPMENT))
    val selectedEquipment: StateFlow<Set<EquipmentOption>> = _selectedEquipment.asStateFlow()

    private val _weeklySchedule = MutableStateFlow(WeeklySplitEngine.defaultSchedule())
    val weeklySchedule: StateFlow<Map<WeekdaySlot, BodyPartFocus>> = _weeklySchedule.asStateFlow()

    private val _selectedFocus = MutableStateFlow(
        WeeklySplitEngine.focusForDay(WeeklySplitEngine.defaultSchedule()).workoutFocus
    )
    val selectedFocus: StateFlow<WorkoutFocus> = _selectedFocus.asStateFlow()

    private val _activeWarmUp = MutableStateFlow<List<ExerciseEntity>>(emptyList())
    val activeWarmUp: StateFlow<List<ExerciseEntity>> = _activeWarmUp.asStateFlow()

    private val _activeWorkoutPlan = MutableStateFlow<List<ExerciseEntity>>(emptyList())
    val activeWorkoutPlan: StateFlow<List<ExerciseEntity>> = _activeWorkoutPlan.asStateFlow()

    private val _isCheckingUpdates = MutableStateFlow(false)
    val isCheckingUpdates: StateFlow<Boolean> = _isCheckingUpdates.asStateFlow()

    private val _updateCheckStatus = MutableStateFlow<String?>(null)
    val updateCheckStatus: StateFlow<String?> = _updateCheckStatus.asStateFlow()

    private val _tutorMessages = MutableStateFlow<List<TutorChatMessage>>(
        listOf(
            TutorChatMessage(
                id = "welcome",
                isUser = false,
                text = "Welcome! I'm Coach Arjun, your calisthenics coach. Ask me how to learn Handstand Pushups, Pull-ups, Muscle-ups, Planche, or form checks.",
                timestampLabel = "Coach Arjun"
            )
        )
    )
    val tutorMessages: StateFlow<List<TutorChatMessage>> = _tutorMessages.asStateFlow()

    private val _isTutorStreaming = MutableStateFlow(false)
    val isTutorStreaming: StateFlow<Boolean> = _isTutorStreaming.asStateFlow()

    private val _tutorProviderUnavailable = MutableStateFlow(false)
    val tutorProviderUnavailable: StateFlow<Boolean> = _tutorProviderUnavailable.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    // Arena, Leaderboard, Friends & Live Multiplayer States
    private val _leaderboardTier = MutableStateFlow("ALL")
    val leaderboardTier: StateFlow<String> = _leaderboardTier.asStateFlow()

    private val _leaderboardWeeklyOnly = MutableStateFlow(true)
    val leaderboardWeeklyOnly: StateFlow<Boolean> = _leaderboardWeeklyOnly.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val leaderboardEntries: StateFlow<List<PublicProfileDoc>> = combine(
        _leaderboardTier,
        _leaderboardWeeklyOnly
    ) { tier, weekly -> tier to weekly }
        .flatMapLatest { (tier, weekly) -> arenaRepo.observeLeaderboard(tier, weekly) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val incomingFriendRequests: StateFlow<List<FriendRequestDoc>> = arenaRepo.observeIncomingFriendRequests(userId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val outgoingFriendRequests: StateFlow<List<FriendRequestDoc>> = arenaRepo.observeOutgoingFriendRequests(userId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val myFollowers: StateFlow<List<FollowDoc>> = arenaRepo.observeFollowers(userId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val myFollowing: StateFlow<List<FollowDoc>> = arenaRepo.observeFollowing(userId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _inspectedUserId = MutableStateFlow("")
    @OptIn(ExperimentalCoroutinesApi::class)
    val inspectedFollowers: StateFlow<List<FollowDoc>> = _inspectedUserId
        .flatMapLatest { uid -> arenaRepo.observeFollowers(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val inspectedFollowing: StateFlow<List<FollowDoc>> = _inspectedUserId
        .flatMapLatest { uid -> arenaRepo.observeFollowing(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _userSearchResults = MutableStateFlow<List<PublicProfileDoc>>(emptyList())
    val userSearchResults: StateFlow<List<PublicProfileDoc>> = _userSearchResults.asStateFlow()

    private val _isSearchingUsers = MutableStateFlow(false)
    val isSearchingUsers: StateFlow<Boolean> = _isSearchingUsers.asStateFlow()

    private val _activeRoomCode = MutableStateFlow("")
    @OptIn(ExperimentalCoroutinesApi::class)
    val activeChallengeRoom: StateFlow<ChallengeRoomDoc?> = _activeRoomCode
        .flatMapLatest { code -> arenaRepo.observeRoom(code) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _comebackRecap = MutableStateFlow<ComebackRecapData?>(null)
    val comebackRecap: StateFlow<ComebackRecapData?> = _comebackRecap.asStateFlow()

    private val _showPostLoginDeveloperCard = MutableStateFlow(false)
    val showPostLoginDeveloperCard: StateFlow<Boolean> = _showPostLoginDeveloperCard.asStateFlow()

    val myBanRecord: StateFlow<BanRecordDoc?> = if (isGuestMode) {
        MutableStateFlow<BanRecordDoc?>(null).asStateFlow()
    } else {
        arenaRepo.observeMyBanStatus(userId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    }

    private val isVerifiedAdminFlow: StateFlow<Boolean> = combine(
        profileState,
        _verifiedAdminClaimOwner
    ) { state, claimOwner ->
        if (isGuestMode) false
        else {
            val prof = (state as? ProfileUiState.Success)?.profile
            claimOwner || (prof?.adminRole == true)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    @OptIn(ExperimentalCoroutinesApi::class)
    val allUsersForAdmin: StateFlow<List<PublicProfileDoc>> = isVerifiedAdminFlow
        .flatMapLatest { isAdmin ->
            if (isAdmin) arenaRepo.observeAllUsersForAdmin() else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val adminBugReports: StateFlow<List<BugReportDoc>> = isVerifiedAdminFlow
        .flatMapLatest { isAdmin ->
            if (isAdmin) arenaRepo.observeBugReportsForAdmin() else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val myBugReports: StateFlow<List<BugReportDoc>> = if (isGuestMode) {
        MutableStateFlow<List<BugReportDoc>>(emptyList()).asStateFlow()
    } else {
        arenaRepo.observeMyBugReports(userId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    }

    private var comebackCheckedOnce = false
    private val notifiedFriendRequestIds = mutableSetOf<String>()

    init {
        if (!isGuestMode) {
            viewModelScope.launch {
                val ownerUid = arenaRepo.fetchAdminClaimOwnerUid()
                _verifiedAdminClaimOwner.value = (ownerUid != null && ownerUid == userId)
            }
        }
        viewModelScope.launch {
            preferencesStore.setLastActiveUserId(userId)
            ReminderScheduler.scheduleAllFromPreferences(appContext, preferencesStore.getSnapshot())
            AppDatabase.seedExercisesIfNeeded(appContext)
            refreshDailyWorkoutBundle()
            markPastUpcomingDaysMissed(DateUtils.todayIso())
        }

        // Real-time clock ticker & day rollover missed-day check
        viewModelScope.launch {
            while (true) {
                _currentDateTime.value = DateUtils.formatCurrentDateTime()
                val newToday = DateUtils.todayIso()
                if (_todayIso.value != newToday) {
                    _todayIso.value = newToday
                    markPastUpcomingDaysMissed(newToday)
                }
                delay(30_000L)
            }
        }

        // Apply Male Coach Arjun TTS configuration automatically
        viewModelScope.launch {
            prefs.collectLatest { p ->
                voiceNarrator.applyConfig(p.narrationLanguageCode, "MALE", p.narrationSpeed)
            }
        }

        // Notify immediately when a new incoming friend request arrives
        viewModelScope.launch {
            if (!isGuestMode) {
                incomingFriendRequests.collectLatest { reqs ->
                    reqs.filter { it.status == "PENDING" }.forEach { req ->
                        if (req.id.isNotBlank() && notifiedFriendRequestIds.add(req.id)) {
                            ReminderScheduler.postFriendRequestNotification(
                                context = appContext,
                                fromName = req.fromName,
                                fromUsername = req.fromUsername
                            )
                        }
                    }
                }
            }
        }

        // Connectivity -> Conflict-aware automatic multi-device Cloud Sync
        viewModelScope.launch {
            if (isGuestMode) {
                _syncStatus.value = SyncStatus.LOCAL_ONLY
                return@launch
            }
            isOnline.collectLatest { online ->
                if (online) {
                    _syncStatus.value = SyncStatus.SYNCING
                    val res = cloudSync.syncAllForUser(userId)
                    if (res.isSuccess) {
                        _lastSyncError.value = null
                        _syncStatus.value = SyncStatus.SYNC_COMPLETE
                        delay(2500L)
                        if (isOnline.value && _syncStatus.value == SyncStatus.SYNC_COMPLETE) {
                            _syncStatus.value = SyncStatus.ONLINE
                        }
                    } else {
                        _lastSyncError.value = res.exceptionOrNull()?.localizedMessage ?: "Cloud sync requires attention"
                        _syncStatus.value = SyncStatus.ATTENTION
                    }
                } else {
                    _syncStatus.value = SyncStatus.OFFLINE
                }
            }
        }

        // Refresh adaptive bundle, calendar, equipment, weekly split, and comeback inactivity recap on profile load
        viewModelScope.launch {
            var initializedTodayFocusFromProfile = false
            profileState.collectLatest { state ->
                if (state is ProfileUiState.Success) {
                    val profile = state.profile
                    if (profile != null) {
                        _selectedEquipment.value = EquipmentCatalog.parseEquipmentCsv(profile.equipmentCsv)
                        val schedule = WeeklySplitEngine.parseSchedule(profile.weeklyScheduleJson)
                        _weeklySchedule.value = schedule
                        if (!initializedTodayFocusFromProfile) {
                            initializedTodayFocusFromProfile = true
                            _selectedFocus.value = WeeklySplitEngine.focusForDay(schedule).workoutFocus
                        }
                    }
                    refreshDailyWorkoutBundle()
                    if (profile != null && profile.onboardingDone) {
                        if (calendarDays.value.isEmpty()) {
                            ensure30DayCalendar(profile.programStartDateIso.ifBlank { DateUtils.todayIso() })
                        }
                        if (!comebackCheckedOnce) {
                            comebackCheckedOnce = true
                            val now = System.currentTimeMillis()
                            if (XpProgressionEngine.shouldShowComebackRecap(profile.lastActiveEpochMs, now)) {
                                _comebackRecap.value = XpProgressionEngine.buildComebackRecap(
                                    profile = profile,
                                    workouts = workouts.value,
                                    skills = skills.value,
                                    nowMs = now
                                )
                            }
                            if (profile.lastActiveEpochMs == 0L || (now - profile.lastActiveEpochMs) > 5 * 60 * 1000L) {
                                persistProfile(
                                    profile.copy(
                                        lastActiveEpochMs = now,
                                        updatedAtClientMs = now
                                    ),
                                    "Activity timestamp update deferred"
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    fun clearBanner() {
        _statusBanner.value = null
    }

    fun clearSyncError() {
        _lastSyncError.value = null
    }

    fun showBanner(msg: String) {
        _statusBanner.value = msg
    }

    fun dismissComebackRecap() {
        _comebackRecap.value = null
    }

    fun notifyFreshLoginCompleted() {
        _showPostLoginDeveloperCard.value = true
    }

    fun dismissPostLoginDeveloperCard() {
        _showPostLoginDeveloperCard.value = false
    }

    fun openComebackRecapManually() {
        val prof = currentProfileOrNull() ?: return
        _comebackRecap.value = XpProgressionEngine.buildComebackRecap(
            profile = prof,
            workouts = workouts.value,
            skills = skills.value
        )
    }

    fun updateFilters(transform: (ExerciseFilterState) -> ExerciseFilterState) {
        _filterState.value = transform(_filterState.value)
    }

    fun currentProfileOrNull(): UserProfileDoc? =
        (profileState.value as? ProfileUiState.Success)?.profile

    fun selectWorkoutFocus(focus: WorkoutFocus) {
        _selectedFocus.value = focus
        viewModelScope.launch { refreshDailyWorkoutBundle() }
    }

    suspend fun refreshDailyWorkoutBundle() {
        val level = CalisthenicsLevel.fromId(currentProfileOrNull()?.level)
        val focus = _selectedFocus.value
        val equip = _selectedEquipment.value
        _activeWarmUp.value = WarmUpEngine.buildAdaptiveWarmUp(level, focus, exerciseDao)
        _activeWorkoutPlan.value = WarmUpEngine.buildDailyWorkoutPlan(level, focus, exerciseDao, equip)
    }

    fun updateEquipmentSelection(selection: Set<EquipmentOption>) {
        val normalized = if (selection.isEmpty()) setOf(EquipmentOption.NO_EQUIPMENT) else selection
        _selectedEquipment.value = normalized
        viewModelScope.launch {
            val csv = EquipmentCatalog.formatEquipmentCsv(normalized)
            currentProfileOrNull()?.let { prof ->
                persistProfile(
                    prof.copy(
                        equipmentCsv = csv,
                        updatedAtClientMs = System.currentTimeMillis()
                    ),
                    "Equipment preference sync deferred"
                )
            }
            refreshDailyWorkoutBundle()
            _statusBanner.value = "Training equipment set: ${EquipmentCatalog.describeSelection(normalized)}"
        }
    }

    fun updateWeeklySplitDay(day: WeekdaySlot, part: BodyPartFocus) {
        val updatedSchedule = _weeklySchedule.value.toMutableMap().apply {
            this[day] = part
        }
        _weeklySchedule.value = updatedSchedule
        if (day == WeekdaySlot.today()) {
            _selectedFocus.value = part.workoutFocus
        }
        viewModelScope.launch {
            val json = WeeklySplitEngine.serializeSchedule(updatedSchedule)
            currentProfileOrNull()?.let { prof ->
                persistProfile(
                    prof.copy(
                        weeklyScheduleJson = json,
                        updatedAtClientMs = System.currentTimeMillis()
                    ),
                    "Weekly split sync deferred"
                )
            }
            refreshDailyWorkoutBundle()
            _statusBanner.value = "${day.fullLabel} set to ${part.label}"
        }
    }

    fun logPeriodStartedToday() {
        val prof = currentProfileOrNull() ?: return
        if (GenderOption.fromId(prof.gender) != GenderOption.FEMALE) return
        viewModelScope.launch {
            val today = DateUtils.todayIso()
            persistProfile(
                prof.copy(
                    periodLastStartIso = today,
                    updatedAtClientMs = System.currentTimeMillis()
                ),
                "Period start sync deferred"
            )
            _statusBanner.value = "Period start logged for today. Gentle relief exercises & hydration boost ready."
        }
    }

    fun updateFemaleCycleAndSos(cycleLengthDays: Int, periodLengthDays: Int, sosNumber: String) {
        val prof = currentProfileOrNull() ?: return
        if (GenderOption.fromId(prof.gender) != GenderOption.FEMALE) return
        viewModelScope.launch {
            persistProfile(
                prof.copy(
                    cycleLengthDays = cycleLengthDays.coerceIn(20, 45).toLong(),
                    periodLengthDays = periodLengthDays.coerceIn(2, 10).toLong(),
                    sosContactNumber = sosNumber.trim().take(24),
                    updatedAtClientMs = System.currentTimeMillis()
                ),
                "Cycle settings sync deferred"
            )
            _statusBanner.value = "Periodic circle & trusted SOS contact saved."
        }
    }

    fun checkForAppUpdates(repoSlugInput: String = prefs.value.githubRepoSlug) {
        if (_isCheckingUpdates.value) return
        viewModelScope.launch {
            _isCheckingUpdates.value = true
            val cleanSlug = repoSlugInput.trim().ifBlank { GitHubUpdateChecker.DEFAULT_REPO_SLUG }
            preferencesStore.setGithubRepoSlug(cleanSlug)
            val now = System.currentTimeMillis()
            when (val outcome = GitHubUpdateChecker.checkLatestRelease(cleanSlug)) {
                is UpdateCheckOutcome.UpdateAvailable -> {
                    preferencesStore.setPendingApkUpdate(
                        version = outcome.latestVersion,
                        url = outcome.apkDownloadUrl,
                        notes = outcome.releaseNotes,
                        checkedAtMs = now
                    )
                    val msg = "New APK update found: ${outcome.latestVersion}"
                    _updateCheckStatus.value = msg
                    _statusBanner.value = msg
                }
                is UpdateCheckOutcome.UpToDate -> {
                    preferencesStore.recordUpdateCheckedNoUpdate(now)
                    val msg = "No update has come yet — you're on latest v${outcome.currentVersion}."
                    _updateCheckStatus.value = msg
                    _statusBanner.value = msg
                }
                is UpdateCheckOutcome.NoReleasesYet -> {
                    preferencesStore.recordUpdateCheckedNoUpdate(now)
                    val msg = "No update has come yet on $cleanSlug (v${outcome.currentVersion} active)."
                    _updateCheckStatus.value = msg
                    _statusBanner.value = msg
                }
                is UpdateCheckOutcome.Error -> {
                    val msg = "Update check failed: ${outcome.message}"
                    _updateCheckStatus.value = msg
                    _statusBanner.value = msg
                }
            }
            _isCheckingUpdates.value = false
        }
    }

    fun dismissPendingAppUpdate() {
        viewModelScope.launch {
            preferencesStore.clearPendingApkUpdate()
        }
    }

    private suspend fun persistProfile(doc: UserProfileDoc, syncFailureMessage: String = "Profile sync deferred") {
        if (isGuestMode) {
            preferencesStore.saveLocalProfile(doc)
            _localProfileFlow.value = doc
            _lastSyncError.value = null
            _syncStatus.value = SyncStatus.LOCAL_ONLY
            return
        }
        preferencesStore.cacheUserProfile(doc)
        val res = cloudSync.saveUserProfile(doc)
        if (res.isFailure) {
            Log.w(TAG, syncFailureMessage, res.exceptionOrNull())
            _lastSyncError.value = res.exceptionOrNull()?.localizedMessage ?: syncFailureMessage
            _syncStatus.value = if (isOnline.value) SyncStatus.ATTENTION else SyncStatus.OFFLINE
        } else {
            _lastSyncError.value = null
        }
    }

    suspend fun checkUsernameAvailability(rawUsername: String): Boolean {
        val lower = XpProgressionEngine.normalizeUsernameLower(rawUsername)
        if (lower.length < 3 || lower.length > 24) return false
        if (lower == XpProgressionEngine.ADMIN_USERNAME_LOWER) {
            if (isGuestMode) return false
            return arenaRepo.checkUsernameAvailability(lower, userId).getOrDefault(false)
        }
        if (lower in XpProgressionEngine.RESERVED_USERNAMES) return false
        return if (isGuestMode) {
            !preferencesStore.isLocalUsernameTakenByOther(lower, userId)
        } else {
            arenaRepo.checkUsernameAvailability(lower, userId).getOrDefault(false)
        }
    }

    fun saveOnboarding(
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
        equipmentSet: Set<EquipmentOption> = setOf(EquipmentOption.NO_EQUIPMENT),
        skipped: Boolean = false
    ) {
        viewModelScope.launch {
            val today = DateUtils.todayIso()
            val now = System.currentTimeMillis()
            val cleanNick = nickname.trim().ifBlank { authDisplayName.ifBlank { "Athlete" } }
            val normalizedInput = XpProgressionEngine.normalizeUsernameLower(username)
            val wantsExactAdmin = !isGuestMode && XpProgressionEngine.isExactAdminUsername(normalizedInput)
            val alreadyAdminOwner = if (!isGuestMode) {
                arenaRepo.fetchAdminClaimOwnerUid() == userId
            } else false

            var grantAdmin = alreadyAdminOwner
            if (wantsExactAdmin && !alreadyAdminOwner) {
                val claimRes = arenaRepo.claimAdminPrimaryIfAvailable()
                if (claimRes.isFailure || claimRes.getOrDefault(false) != true) {
                    _statusBanner.value = "Username @raj02347 is already linked to another Google account."
                    return@launch
                }
                grantAdmin = true
                _verifiedAdminClaimOwner.value = true
            }

            val shortUid = XpProgressionEngine.generateShortUid(
                userId = userId,
                grantExactAdminUid = grantAdmin
            )
            val cleanUsernameLower = when {
                grantAdmin && wantsExactAdmin -> XpProgressionEngine.ADMIN_USERNAME_LOWER
                normalizedInput == XpProgressionEngine.ADMIN_USERNAME_LOWER && !grantAdmin ->
                    "athlete_${shortUid.lowercase()}"
                normalizedInput.isBlank() -> XpProgressionEngine.generateRandomUsernameCandidate(cleanNick)
                else -> normalizedInput
            }
            val formattedUsername = "@$cleanUsernameLower"
            val effectivePhoto = photoUrl.ifBlank { googlePhotoUrl }
            val normalizedEq = if (equipmentSet.isEmpty()) setOf(EquipmentOption.NO_EQUIPMENT) else equipmentSet
            val equipmentCsv = EquipmentCatalog.formatEquipmentCsv(normalizedEq)
            val defaultSplitJson = WeeklySplitEngine.serializeSchedule(WeeklySplitEngine.defaultSchedule())

            if (!isGuestMode) {
                val claimUnameRes = arenaRepo.claimUsername(cleanUsernameLower, shortUid)
                if (claimUnameRes.isFailure) {
                    _statusBanner.value = claimUnameRes.exceptionOrNull()?.localizedMessage ?: "Username is unavailable."
                    return@launch
                }
            }

            val currentPrefs = prefs.value
            val doc = UserProfileDoc(
                id = userId,
                userId = userId,
                shortUid = shortUid,
                nickname = cleanNick.take(40),
                username = formattedUsername.take(32),
                usernameLower = cleanUsernameLower.take(30),
                gender = gender.id,
                level = level.id,
                onboardingDone = true,
                canPushUp = canPushUp,
                canSquat = canSquat,
                canPullUp = canPullUp,
                canPlank = canPlank,
                practicedHandstand = practicedHandstand,
                priorTraining = priorTraining,
                waterGoalMl = 2500L,
                dietPreference = "VEG",
                allergies = "",
                narrationLang = currentPrefs.narrationLanguageCode,
                narrationVoice = "MALE",
                narrationSpeed = currentPrefs.narrationSpeed.toDouble(),
                darkThemeEnabled = currentPrefs.darkTheme,
                programStartDateIso = today,
                programPaused = false,
                xp = 50L,
                weeklyXp = 50L,
                streakDays = 1L,
                adminRole = grantAdmin,
                photoUrl = effectivePhoto.take(512),
                avatarId = avatarId.ifBlank { "spark" },
                unlockedSkillsCsv = "",
                equipmentCsv = equipmentCsv,
                weeklyScheduleJson = defaultSplitJson,
                lastActiveEpochMs = now,
                updatedAtClientMs = now
            )
            _selectedEquipment.value = normalizedEq
            persistProfile(doc, "Profile cloud save deferred")
            ensure30DayCalendar(today)
            ensureInitialDietChart(doc)
            refreshDailyWorkoutBundle()
            _showPostLoginDeveloperCard.value = true
            _statusBanner.value = if (skipped) "Beginner profile ready (+50 XP)!" else "Welcome $cleanNick ($formattedUsername)! +50 Starter XP!"
        }
    }

    fun updateCalisthenicsLevelAndAbilities(
        nickname: String,
        level: CalisthenicsLevel,
        canPushUp: Boolean,
        canSquat: Boolean,
        canPullUp: Boolean,
        canPlank: Boolean,
        practicedHandstand: Boolean,
        priorTraining: Boolean
    ) {
        viewModelScope.launch {
            val existing = currentProfileOrNull() ?: UserProfileDoc(userId = userId, programStartDateIso = DateUtils.todayIso())
            val updated = existing.copy(
                id = userId,
                userId = userId,
                nickname = nickname.trim().ifBlank { existing.nickname }.take(40),
                level = level.id,
                onboardingDone = true,
                canPushUp = canPushUp,
                canSquat = canSquat,
                canPullUp = canPullUp,
                canPlank = canPlank,
                practicedHandstand = practicedHandstand,
                priorTraining = priorTraining,
                updatedAtClientMs = System.currentTimeMillis()
            )
            persistProfile(updated, "Profile update sync failed")
            refreshDailyWorkoutBundle()
            _statusBanner.value = "Level & abilities updated."
        }
    }

    fun updateSocialLinks(instagram: String, facebook: String) {
        viewModelScope.launch {
            val existing = currentProfileOrNull() ?: return@launch
            val updated = existing.copy(
                instagramHandle = instagram.trim().take(80),
                facebookHandle = facebook.trim().take(80),
                updatedAtClientMs = System.currentTimeMillis()
            )
            persistProfile(updated, "Social links sync deferred")
            _statusBanner.value = "Optional social handles saved."
        }
    }

    fun updateAvatar(photoUrl: String, avatarId: String) {
        viewModelScope.launch {
            val existing = currentProfileOrNull() ?: return@launch
            val updated = existing.copy(
                photoUrl = photoUrl.take(512),
                avatarId = avatarId.ifBlank { existing.avatarId },
                updatedAtClientMs = System.currentTimeMillis()
            )
            persistProfile(updated, "Avatar update sync deferred")
            _statusBanner.value = "Profile picture updated."
        }
    }

    private suspend fun ensure30DayCalendar(startIso: String) {
        if (calendarDays.value.isNotEmpty()) return
        generate30DayCalendarFrom(startIso)
    }

    fun generateNext30DaysProgram() {
        viewModelScope.launch {
            val today = DateUtils.todayIso()
            val existing = currentProfileOrNull()
            if (existing != null) {
                persistProfile(
                    existing.copy(
                        programStartDateIso = today,
                        programPaused = false,
                        updatedAtClientMs = System.currentTimeMillis()
                    )
                )
            }
            generate30DayCalendarFrom(today)
            _statusBanner.value = "New 30-day calendar generated starting today!"
        }
    }

    private suspend fun generate30DayCalendarFrom(startIso: String) {
        val now = System.currentTimeMillis()
        val days = (1..30).map { dayNum ->
            val dateIso = DateUtils.addDaysIso(startIso, dayNum - 1)
            val isRest = dayNum % 7 == 0
            val summary = when {
                isRest -> "Active Recovery & Mobility"
                dayNum % 5 == 1 -> "Push Strength & Core"
                dayNum % 5 == 2 -> "Pull & Scapular Control"
                dayNum % 5 == 3 -> "Leg Power & Balance"
                dayNum % 5 == 4 -> "Handstand & Wrist Skill"
                else -> "Full Body Conditioning"
            }
            CalendarDayEntity(
                id = scopedId("day_${dateIso}"),
                userId = userId,
                dateIso = dateIso,
                dayNumber = dayNum,
                status = if (isRest) "REST" else "UPCOMING",
                workoutSummary = summary,
                updatedAtMs = now,
                syncedToCloud = false
            )
        }
        lifestyleDao.upsertCalendarDays(days)
        if (canCloudSync()) {
            val batchRes = cloudSync.pushCalendarDaysBatch(userId, days)
            if (batchRes.isFailure) {
                _lastSyncError.value = batchRes.exceptionOrNull()?.localizedMessage ?: "Calendar sync error"
                _syncStatus.value = SyncStatus.ATTENTION
            }
        }
    }

    private suspend fun markPastUpcomingDaysMissed(today: String) {
        val pastUpcoming = lifestyleDao.getPastUpcomingDays(userId, today)
        if (pastUpcoming.isEmpty()) return
        val now = System.currentTimeMillis()
        val updated = pastUpcoming.map {
            it.copy(status = "MISSED", updatedAtMs = now, syncedToCloud = false)
        }
        lifestyleDao.upsertCalendarDays(updated)
        if (canCloudSync()) {
            cloudSync.pushCalendarDaysBatch(userId, updated)
        }
    }

    fun toggleProgramPaused() {
        viewModelScope.launch {
            val prof = currentProfileOrNull() ?: return@launch
            val updated = prof.copy(
                programPaused = !prof.programPaused,
                updatedAtClientMs = System.currentTimeMillis()
            )
            persistProfile(updated, "Pause toggle sync deferred")
            _statusBanner.value = if (updated.programPaused) "Training program paused." else "Training program resumed!"
        }
    }

    fun updateCalendarDayStatus(day: CalendarDayEntity, newStatus: String) {
        viewModelScope.launch {
            val today = DateUtils.todayIso()
            if (day.dateIso > today && newStatus == "COMPLETED") {
                _statusBanner.value = "Future days cannot be marked completed ahead of real dates."
                return@launch
            }
            val updated = day.copy(
                status = newStatus,
                updatedAtMs = System.currentTimeMillis(),
                syncedToCloud = false
            )
            lifestyleDao.upsertCalendarDay(updated)
            if (canCloudSync()) cloudSync.pushCalendarDay(updated)
        }
    }

    fun logWorkout(
        exercise: ExerciseEntity,
        totalReps: Int,
        correctReps: Int,
        incompleteReps: Int,
        setsCompleted: Int,
        durationSeconds: Int,
        cameraVerified: Boolean,
        wonDuel: Boolean = false
    ) {
        viewModelScope.launch {
            val today = DateUtils.todayIso()
            val yesterday = DateUtils.addDaysIso(today, -1)
            val now = System.currentTimeMillis()
            val alreadyWorkedOutToday = workouts.value.any { it.dateIso == today }
            val workedOutYesterday = workouts.value.any { it.dateIso == yesterday }

            val slug = exercise.id.take(40).replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
            val entity = WorkoutLogEntity(
                id = scopedId("w_${today}_${slug}_$now"),
                userId = userId,
                dateIso = today,
                exerciseId = exercise.id,
                exerciseName = exercise.name,
                totalReps = totalReps.coerceAtLeast(0),
                correctReps = correctReps.coerceAtLeast(0),
                incompleteReps = incompleteReps.coerceAtLeast(0),
                setsCompleted = setsCompleted.coerceAtLeast(1),
                durationSeconds = durationSeconds.coerceAtLeast(1),
                cameraVerified = cameraVerified,
                updatedAtMs = now,
                syncedToCloud = false
            )
            lifestyleDao.upsertWorkout(entity)

            val todayCal = calendarDays.value.firstOrNull { it.dateIso == today }
            if (todayCal != null && todayCal.status != "COMPLETED") {
                val updatedCal = todayCal.copy(
                    status = "COMPLETED",
                    workoutSummary = "${exercise.name} ($correctReps reps)",
                    updatedAtMs = now,
                    syncedToCloud = false
                )
                lifestyleDao.upsertCalendarDay(updatedCal)
                if (canCloudSync()) cloudSync.pushCalendarDay(updatedCal)
            }

            if (canCloudSync()) {
                cloudSync.pushWorkout(entity)
            }

            // Award XP & Daily Streak
            val existingProfile = currentProfileOrNull()
            var earnedXp = 0L
            if (existingProfile != null) {
                val newStreak = when {
                    alreadyWorkedOutToday -> existingProfile.streakDays.coerceAtLeast(1L)
                    workedOutYesterday -> (existingProfile.streakDays + 1L).coerceAtLeast(1L)
                    else -> 1L
                }
                earnedXp = XpProgressionEngine.xpForWorkout(
                    correctReps = correctReps,
                    cameraVerified = cameraVerified,
                    streakDays = newStreak,
                    wonMultiplayer = wonDuel
                )
                val unlockedCsv = skills.value
                    .filter { it.completionPercent >= 25 || it.currentStageIndex > 0 }
                    .joinToString(", ") { it.skillName }
                    .ifBlank { existingProfile.unlockedSkillsCsv }

                val updatedProfile = existingProfile.copy(
                    xp = existingProfile.xp + earnedXp,
                    weeklyXp = existingProfile.weeklyXp + earnedXp,
                    streakDays = newStreak,
                    unlockedSkillsCsv = unlockedCsv,
                    lastActiveEpochMs = now,
                    updatedAtClientMs = now
                )
                persistProfile(updatedProfile, "XP & streak cloud sync deferred")
            }

            // Credit Live Camera or tracked workout duration toward matching active skill stages
            if (durationSeconds > 0) {
                creditCameraDurationToSkills(exercise, durationSeconds)
            }

            _statusBanner.value = if (earnedXp > 0) {
                "Saved ${exercise.name}: $correctReps/$totalReps clean reps! +$earnedXp XP"
            } else {
                "Saved ${exercise.name}: $correctReps/$totalReps clean reps!"
            }
        }
    }

    private suspend fun creditCameraDurationToSkills(exercise: ExerciseEntity, durationSeconds: Int) {
        if (durationSeconds <= 0) return
        val exTokens = "${exercise.id} ${exercise.name} ${exercise.animProfile}".lowercase()
        val now = System.currentTimeMillis()
        skills.value.forEach { sk ->
            val stages = SkillRoadmapEngine.parseStages(sk.stagesJson).toMutableList()
            val activeIdx = stages.indexOfFirst { !it.completed }
            if (activeIdx in stages.indices) {
                val activeStage = stages[activeIdx]
                val matchesSkill = sk.skillName.lowercase() in exTokens ||
                    (activeStage.exerciseId.isNotBlank() && activeStage.exerciseId == exercise.id) ||
                    (activeStage.animProfile.isNotBlank() && activeStage.animProfile.equals(exercise.animProfile, ignoreCase = true))
                if (matchesSkill) {
                    stages[activeIdx] = activeStage.copy(
                        practicedSeconds = activeStage.practicedSeconds + durationSeconds
                    )
                    val updated = sk.copy(
                        stagesJson = SkillRoadmapEngine.serializeStages(stages),
                        updatedAtMs = now,
                        syncedToCloud = false
                    )
                    lifestyleDao.upsertSkill(updated)
                    if (canCloudSync()) cloudSync.pushSkill(updated)
                }
            }
        }
    }

    fun logSleep(bedHour: Int, bedMin: Int, wakeHour: Int, wakeMin: Int, qualityNote: String) {
        viewModelScope.launch {
            val today = DateUtils.todayIso()
            val now = System.currentTimeMillis()
            val mins = DateUtils.computeSleepMinutes(bedHour, bedMin, wakeHour, wakeMin)
            val bedStr = String.format("%02d:%02d", bedHour, bedMin)
            val wakeStr = String.format("%02d:%02d", wakeHour, wakeMin)
            val entity = SleepLogEntity(
                id = scopedId("sleep_$today"),
                userId = userId,
                dateIso = today,
                bedtimeLabel = bedStr,
                wakeTimeLabel = wakeStr,
                durationMinutes = mins,
                qualityNote = qualityNote.trim().take(250),
                updatedAtMs = now,
                syncedToCloud = false
            )
            lifestyleDao.upsertSleep(entity)
            if (canCloudSync()) cloudSync.pushSleep(entity)
            _statusBanner.value = "Sleep logged: ${DateUtils.formatDurationMinutes(mins)}"
        }
    }

    fun addWaterIntake(deltaMl: Int) {
        viewModelScope.launch {
            val today = DateUtils.todayIso()
            val now = System.currentTimeMillis()
            val goal = (currentProfileOrNull()?.waterGoalMl ?: 2500L).toInt().coerceIn(500, 10000)
            val existing = lifestyleDao.getWaterForDate(userId, today)
            val updated = WaterLogEntity(
                id = scopedId("water_$today"),
                userId = userId,
                dateIso = today,
                amountMl = ((existing?.amountMl ?: 0) + deltaMl).coerceIn(0, 20000),
                goalMl = existing?.goalMl ?: goal,
                entriesCount = (existing?.entriesCount ?: 0) + if (deltaMl > 0) 1 else 0,
                updatedAtMs = now,
                syncedToCloud = false
            )
            lifestyleDao.upsertWater(updated)
            if (canCloudSync()) cloudSync.pushWater(updated)
        }
    }

    fun updateWaterGoal(newGoalMl: Int) {
        viewModelScope.launch {
            val safeGoal = newGoalMl.coerceIn(1000, 8000)
            val today = DateUtils.todayIso()
            val now = System.currentTimeMillis()
            val existing = lifestyleDao.getWaterForDate(userId, today)
            val waterEntity = (existing ?: WaterLogEntity(
                id = scopedId("water_$today"),
                userId = userId,
                dateIso = today,
                amountMl = 0,
                goalMl = safeGoal,
                entriesCount = 0,
                updatedAtMs = now
            )).copy(goalMl = safeGoal, updatedAtMs = now, syncedToCloud = false)
            lifestyleDao.upsertWater(waterEntity)
            if (canCloudSync()) cloudSync.pushWater(waterEntity)

            currentProfileOrNull()?.let { prof ->
                persistProfile(prof.copy(waterGoalMl = safeGoal.toLong(), updatedAtClientMs = now))
            }
            _statusBanner.value = "Daily water goal set to ${safeGoal} ml."
        }
    }

    fun logStudySession(durationSeconds: Int, mode: String, completedPomodoros: Int) {
        viewModelScope.launch {
            if (durationSeconds < 5) return@launch
            val today = DateUtils.todayIso()
            val now = System.currentTimeMillis()
            val entity = StudyLogEntity(
                id = scopedId("study_${today}_$now"),
                userId = userId,
                dateIso = today,
                durationSeconds = durationSeconds,
                mode = mode,
                completedPomodoros = completedPomodoros,
                updatedAtMs = now,
                syncedToCloud = false
            )
            lifestyleDao.upsertStudy(entity)
            if (canCloudSync()) cloudSync.pushStudy(entity)
            _statusBanner.value = "Study focus logged (${durationSeconds / 60}m ${durationSeconds % 60}s)."
        }
    }

    fun logMeditationSession(durationSeconds: Int, breathPattern: String) {
        viewModelScope.launch {
            if (durationSeconds < 5) return@launch
            val today = DateUtils.todayIso()
            val now = System.currentTimeMillis()
            val entity = MeditationLogEntity(
                id = scopedId("med_${today}_$now"),
                userId = userId,
                dateIso = today,
                durationSeconds = durationSeconds,
                breathPattern = breathPattern,
                updatedAtMs = now,
                syncedToCloud = false
            )
            lifestyleDao.upsertMeditation(entity)
            if (canCloudSync()) cloudSync.pushMeditation(entity)
            _statusBanner.value = "Meditation complete (${durationSeconds / 60}m)."
        }
    }

    suspend fun getOrInitSkill(requestedSkill: String): SkillProgressEntity {
        val cleanName = requestedSkill.trim().ifBlank { "Handstand" }
        val existing = skills.value.firstOrNull { it.skillName.equals(cleanName, ignoreCase = true) }
        if (existing != null) return existing

        val rawRoadmap = SkillRoadmapEngine.generateRoadmap(
            requestedSkill = cleanName,
            userId = userId,
            profile = currentProfileOrNull(),
            exerciseDao = exerciseDao
        )
        val roadmap = rawRoadmap.copy(id = scopedId(rawRoadmap.id))
        lifestyleDao.upsertSkill(roadmap)
        if (canCloudSync()) cloudSync.pushSkill(roadmap)
        currentProfileOrNull()?.let { p ->
            val list = (skills.value.map { it.skillName } + roadmap.skillName).distinct().joinToString(", ")
            persistProfile(p.copy(unlockedSkillsCsv = list, updatedAtClientMs = System.currentTimeMillis()))
        }
        return roadmap
    }

    fun unlockSkill(requestedSkill: String) {
        viewModelScope.launch {
            val roadmap = getOrInitSkill(requestedSkill)
            _statusBanner.value = "${roadmap.skillName} opened at ${roadmap.startStage}."
        }
    }

    fun addSkillStagePracticeSeconds(skillId: String, stageIdx: Int, deltaSeconds: Int) {
        if (deltaSeconds <= 0) return
        viewModelScope.launch {
            val skill = skills.value.firstOrNull { it.id == skillId } ?: return@launch
            val stages = SkillRoadmapEngine.parseStages(skill.stagesJson).toMutableList()
            if (stageIdx !in stages.indices) return@launch
            val cur = stages[stageIdx]
            val wasMet = SkillRoadmapEngine.isStageDurationMet(cur)
            val updatedStage = cur.copy(practicedSeconds = cur.practicedSeconds + deltaSeconds)
            stages[stageIdx] = updatedStage
            val nowMet = SkillRoadmapEngine.isStageDurationMet(updatedStage)
            val updated = skill.copy(
                stagesJson = SkillRoadmapEngine.serializeStages(stages),
                updatedAtMs = System.currentTimeMillis(),
                syncedToCloud = false
            )
            lifestyleDao.upsertSkill(updated)
            if (canCloudSync()) cloudSync.pushSkill(updated)
            if (!wasMet && nowMet) {
                _statusBanner.value = "Stage ${stageIdx + 1} practice duration completed! Tap Complete to unlock next stage."
            }
        }
    }

    fun toggleSkillStageCompleted(skill: SkillProgressEntity, stageIdx: Int) {
        viewModelScope.launch {
            val stages = SkillRoadmapEngine.parseStages(skill.stagesJson).toMutableList()
            if (stageIdx !in stages.indices) return@launch
            val cur = stages[stageIdx]
            if (!cur.completed && !SkillRoadmapEngine.canCompleteStage(stages, stageIdx)) {
                _statusBanner.value = "Locked! Complete Stage $stageIdx first to unlock Stage ${stageIdx + 1}."
                return@launch
            }
            if (!cur.completed && !SkillRoadmapEngine.isStageDurationMet(cur)) {
                val remSec = SkillRoadmapEngine.remainingDurationSeconds(cur)
                val remMin = remSec / 60
                val remS = remSec % 60
                val remLabel = if (remMin > 0) "${remMin}m ${remS}s" else "${remS}s"
                _statusBanner.value = "Practice ${cur.title} for $remLabel more via Timer or Live Camera to unlock!"
                return@launch
            }
            val nowCompleted = !cur.completed
            stages[stageIdx] = cur.copy(completed = nowCompleted)
            // If resetting an earlier stage, re-lock subsequent stages sequentially
            if (!nowCompleted) {
                for (i in (stageIdx + 1) until stages.size) {
                    stages[i] = stages[i].copy(completed = false)
                }
            }
            val completedCount = stages.count { it.completed }
            val nextIdx = stages.indexOfFirst { !it.completed }.let { if (it < 0) stages.lastIndex else it }
            val pct = ((completedCount.toFloat() / stages.size.coerceAtLeast(1)) * 100).toInt()
            val updated = skill.copy(
                currentStageIndex = nextIdx,
                startStage = stages.getOrNull(nextIdx)?.title ?: skill.startStage,
                stagesJson = SkillRoadmapEngine.serializeStages(stages),
                completionPercent = pct,
                updatedAtMs = System.currentTimeMillis(),
                syncedToCloud = false
            )
            lifestyleDao.upsertSkill(updated)
            if (canCloudSync()) cloudSync.pushSkill(updated)
            if (nowCompleted) {
                _statusBanner.value = if (pct >= 100) {
                    "Mastered ${skill.skillName}! All ${stages.size} stages complete."
                } else {
                    "Stage ${stageIdx + 1} complete! Stage ${stageIdx + 2} unlocked."
                }
            }
        }
    }

    fun downloadSkillByName(skillName: String) {
        viewModelScope.launch {
            val skill = getOrInitSkill(skillName)
            saveSkillPackOffline(skill)
        }
    }

    fun downloadSkillOffline(skill: SkillProgressEntity) {
        viewModelScope.launch {
            saveSkillPackOffline(skill)
        }
    }

    private suspend fun saveSkillPackOffline(skill: SkillProgressEntity) {
        val stages = SkillRoadmapEngine.parseStages(skill.stagesJson)
        val arr = JSONArray()
        stages.forEach { st ->
            arr.put(JSONObject().apply {
                put("title", st.title)
                put("description", st.description)
                put("criteria", st.completionCriteria)
                put("safety", st.safetyCue)
                put("durationMinutes", st.sessionMinutes)
            })
        }
        val json = arr.toString()
        val pack = DownloadedTrainingEntity(
            id = scopedId("dl_skill_${skill.id}"),
            userId = userId,
            title = "${skill.skillName} Roadmap",
            trainingType = "SKILL_ROADMAP",
            level = CalisthenicsLevel.fromId(currentProfileOrNull()?.level).title,
            contentJson = json,
            exerciseCount = stages.size,
            sizeKb = (json.toByteArray().size / 1024).coerceAtLeast(4),
            downloadedAtMs = System.currentTimeMillis()
        )
        lifestyleDao.upsertDownload(pack)
        _statusBanner.value = "${skill.skillName} downloaded for 100% offline use."
    }

    fun downloadDailyPlanOffline(title: String, exercises: List<ExerciseEntity>) {
        viewModelScope.launch {
            if (exercises.isEmpty()) return@launch
            val arr = JSONArray()
            exercises.forEach { ex ->
                arr.put(JSONObject().apply {
                    put("id", ex.id)
                    put("name", ex.name)
                    put("category", ex.category)
                    put("subcategory", ex.subcategory)
                    put("exerciseType", ex.exerciseType)
                    put("difficulty", ex.difficulty)
                    put("muscles", ex.muscles)
                    put("equipment", ex.equipment)
                    put("startingPosition", ex.startingPosition)
                    put("instructions", ex.instructions)
                    put("breathing", ex.breathing)
                    put("commonMistakes", ex.commonMistakes)
                    put("safetyNotes", ex.safetyNotes)
                    put("safety", ex.safetyNotes)
                    put("prerequisites", ex.prerequisites)
                    put("progressions", ex.progressions)
                    put("easierAlternatives", ex.easierAlternatives)
                    put("recommendedSetsReps", ex.recommendedSetsReps)
                    put("setsReps", ex.recommendedSetsReps)
                    put("cameraAngle", ex.cameraAngle)
                    put("requiredLandmarks", ex.requiredLandmarks)
                    put("animProfile", ex.animProfile)
                    put("isWarmUp", ex.isWarmUp)
                })
            }
            val json = arr.toString()
            val slug = title.lowercase().replace(Regex("[^a-z0-9]+"), "_").take(36)
            val pack = DownloadedTrainingEntity(
                id = scopedId("dl_plan_$slug"),
                userId = userId,
                title = title,
                trainingType = "WORKOUT_PROGRAM",
                level = CalisthenicsLevel.fromId(currentProfileOrNull()?.level).title,
                contentJson = json,
                exerciseCount = exercises.size,
                sizeKb = (json.toByteArray().size / 1024).coerceAtLeast(6),
                downloadedAtMs = System.currentTimeMillis()
            )
            lifestyleDao.upsertDownload(pack)
            _statusBanner.value = "$title downloaded! Playable anytime offline with Live Camera & Coach Arjun."
        }
    }

    fun downloadExerciseOffline(exercise: ExerciseEntity) {
        downloadDailyPlanOffline(exercise.name, listOf(exercise))
    }

    fun deleteDownload(downloadId: String) {
        viewModelScope.launch {
            lifestyleDao.deleteDownload(downloadId, userId)
            _statusBanner.value = "Downloaded pack removed. Your workout & skill progress remain intact."
        }
    }

    private suspend fun ensureInitialDietChart(profile: UserProfileDoc) {
        if (dietCharts.value.isNotEmpty()) return
        val isVeg = profile.dietPreference == "VEG"
        val meals = DietCatalog.shuffleDailyChart(isVeg, profile.allergies)
        val today = DateUtils.todayIso()
        val chart = DietChartEntity(
            id = scopedId("diet_$today"),
            userId = userId,
            dateIso = today,
            preference = profile.dietPreference,
            allergies = profile.allergies,
            mealsJson = DietCatalog.serializeMeals(meals),
            savedFlag = false,
            updatedAtMs = System.currentTimeMillis(),
            syncedToCloud = false
        )
        lifestyleDao.upsertDietChart(chart)
        if (canCloudSync()) cloudSync.pushDietChart(chart)
    }

    fun shuffleDietChart(isVegOnly: Boolean, allergies: String) {
        viewModelScope.launch {
            val today = DateUtils.todayIso()
            val now = System.currentTimeMillis()
            val meals = DietCatalog.shuffleDailyChart(isVegOnly, allergies, now)
            val pref = if (isVegOnly) "VEG" else "NON_VEG"
            val chart = DietChartEntity(
                id = scopedId("diet_$today"),
                userId = userId,
                dateIso = today,
                preference = pref,
                allergies = allergies.trim().take(200),
                mealsJson = DietCatalog.serializeMeals(meals),
                savedFlag = false,
                updatedAtMs = now,
                syncedToCloud = false
            )
            lifestyleDao.upsertDietChart(chart)
            if (canCloudSync()) cloudSync.pushDietChart(chart)

            currentProfileOrNull()?.let { p ->
                persistProfile(
                    p.copy(
                        dietPreference = pref,
                        allergies = allergies.trim().take(200),
                        updatedAtClientMs = now
                    )
                )
            }
        }
    }

    fun replaceSingleMealInChart(chart: DietChartEntity, targetMeal: DietMeal) {
        viewModelScope.launch {
            val currentMeals = DietCatalog.parseMeals(chart.mealsJson)
            val isVeg = chart.preference == "VEG"
            val replacement = DietCatalog.replaceSingleMeal(targetMeal, isVeg, chart.allergies)
            val updatedMeals = currentMeals.map { if (it.id == targetMeal.id) replacement else it }
            val updatedChart = chart.copy(
                mealsJson = DietCatalog.serializeMeals(updatedMeals),
                updatedAtMs = System.currentTimeMillis(),
                syncedToCloud = false
            )
            lifestyleDao.upsertDietChart(updatedChart)
            if (canCloudSync()) cloudSync.pushDietChart(updatedChart)
        }
    }

    fun toggleSaveDietChart(chart: DietChartEntity) {
        viewModelScope.launch {
            val updated = chart.copy(
                savedFlag = !chart.savedFlag,
                updatedAtMs = System.currentTimeMillis(),
                syncedToCloud = false
            )
            lifestyleDao.upsertDietChart(updated)
            if (canCloudSync()) cloudSync.pushDietChart(updated)
            _statusBanner.value = if (updated.savedFlag) "Diet chart saved to your profile." else "Diet chart unsaved."
        }
    }

    fun askTutor(question: String) {
        val clean = question.trim()
        if (clean.isEmpty() || _isTutorStreaming.value) return
        _tutorProviderUnavailable.value = false

        val userMsg = TutorChatMessage(
            id = "u_${System.currentTimeMillis()}",
            isUser = true,
            text = clean,
            timestampLabel = "You"
        )
        val assistantId = "a_${System.currentTimeMillis() + 1}"
        val historyPairs = _tutorMessages.value
            .filter { it.id != "welcome" }
            .windowed(2, 2, partialWindows = false)
            .mapNotNull { pair ->
                if (pair[0].isUser && !pair[1].isUser) pair[0].text to pair[1].text else null
            }

        _tutorMessages.value = _tutorMessages.value + userMsg + TutorChatMessage(
            id = assistantId,
            isUser = false,
            text = "Thinking...",
            timestampLabel = "Coach Arjun"
        )
        _isTutorStreaming.value = true

        viewModelScope.launch {
            aiCoachService.askTutorStream(
                question = clean,
                profile = currentProfileOrNull(),
                isOnline = isOnline.value,
                prefs = prefs.value,
                historyPairs = historyPairs
            ).collect { chunk ->
                when (chunk) {
                    is AiStreamChunk.Delta -> {
                        _tutorMessages.value = _tutorMessages.value.map {
                            if (it.id == assistantId) it.copy(text = chunk.accumulated) else it
                        }
                    }
                    is AiStreamChunk.Complete -> {
                        _tutorMessages.value = _tutorMessages.value.map {
                            if (it.id == assistantId) {
                                it.copy(text = chunk.fullText, isOfflineBadge = chunk.usedOfflineFallback)
                            } else it
                        }
                        _isTutorStreaming.value = false
                    }
                    is AiStreamChunk.Error -> {
                        if (chunk.providerUnavailable) _tutorProviderUnavailable.value = true
                        _tutorMessages.value = _tutorMessages.value.map {
                            if (it.id == assistantId) it.copy(text = chunk.message) else it
                        }
                        _isTutorStreaming.value = false
                    }
                }
            }
        }
    }

    fun clearTutorProviderError() {
        _tutorProviderUnavailable.value = false
    }

    fun importExercisesJson(jsonText: String) {
        viewModelScope.launch {
            try {
                val count = AppDatabase.importExercisesFromJson(appContext, jsonText)
                _statusBanner.value = if (count > 0) "Imported $count verified exercises!" else "No valid exercises found in JSON."
            } catch (e: Exception) {
                _statusBanner.value = "Invalid JSON format: ${e.localizedMessage}"
            }
        }
    }

    fun setDarkTheme(enabled: Boolean) {
        viewModelScope.launch {
            preferencesStore.setDarkTheme(enabled)
            currentProfileOrNull()?.let { p ->
                persistProfile(p.copy(darkThemeEnabled = enabled, updatedAtClientMs = System.currentTimeMillis()))
            }
        }
    }

    fun updateNarrationSettings(langCode: String, @Suppress("UNUSED_PARAMETER") voiceType: String, speed: Float) {
        viewModelScope.launch {
            preferencesStore.setNarrationSettings(langCode, "MALE", speed)
            voiceNarrator.applyConfig(langCode, "MALE", speed)
            currentProfileOrNull()?.let { p ->
                persistProfile(
                    p.copy(
                        narrationLang = langCode,
                        narrationVoice = "MALE",
                        narrationSpeed = speed.toDouble(),
                        updatedAtClientMs = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    fun previewNarration(langCode: String, @Suppress("UNUSED_PARAMETER") voiceType: String, speed: Float) {
        voiceNarrator.previewVoice(langCode, "MALE", speed)
    }

    fun updateAiSettings(
        provider: AiProviderOption,
        apiKey: String,
        modelId: String,
        customUrl: String
    ) {
        viewModelScope.launch {
            preferencesStore.setAiSettings(provider, apiKey, modelId, customUrl)
            _tutorProviderUnavailable.value = false
            _statusBanner.value = "AI Provider updated: ${provider.displayName}"
        }
    }

    fun setReminder(type: String, enabled: Boolean) {
        viewModelScope.launch {
            preferencesStore.setReminder(type, enabled)
            ReminderScheduler.setReminder(appContext, type, enabled)
        }
    }

    fun updateMissedWorkoutAlert(enabled: Boolean, hour: Int, minute: Int) {
        viewModelScope.launch {
            val safeHour = hour.coerceIn(0, 23)
            val safeMin = minute.coerceIn(0, 59)
            preferencesStore.setMissedWorkoutSchedule(enabled, safeHour, safeMin)
            ReminderScheduler.scheduleMissedWorkoutCheck(appContext, enabled, safeHour, safeMin)
            val timeStr = String.format("%02d:%02d", safeHour, safeMin)
            _statusBanner.value = if (enabled) {
                "Missed-workout check scheduled daily at $timeStr."
            } else {
                "Missed-workout automatic alert turned off."
            }
        }
    }

    // Arena Leaderboard & Friends Actions
    fun setLeaderboardTier(tier: String) {
        _leaderboardTier.value = tier
    }

    fun setLeaderboardWeeklyOnly(weekly: Boolean) {
        _leaderboardWeeklyOnly.value = weekly
    }

    fun searchFriends(query: String) {
        viewModelScope.launch {
            _isSearchingUsers.value = true
            try {
                arenaRepo.searchUsers(query).onSuccess {
                    _userSearchResults.value = it
                }.onFailure {
                    _statusBanner.value = "Search failed: ${it.localizedMessage}"
                }
            } finally {
                _isSearchingUsers.value = false
            }
        }
    }

    fun sendFriendRequest(target: PublicProfileDoc) {
        val me = currentProfileOrNull() ?: return
        viewModelScope.launch {
            arenaRepo.sendFriendRequest(me, target).onSuccess {
                _statusBanner.value = "Friend request sent to ${target.nickname}!"
            }.onFailure {
                _statusBanner.value = it.localizedMessage ?: "Could not send friend request."
            }
        }
    }

    fun respondFriendRequest(req: FriendRequestDoc, accept: Boolean) {
        viewModelScope.launch {
            arenaRepo.respondFriendRequest(req.id, accept).onSuccess {
                _statusBanner.value = if (accept) "Accepted ${req.fromName} as a friend!" else "Declined friend request."
            }
        }
    }

    fun loadFollowLists(targetUid: String) {
        _inspectedUserId.value = targetUid
    }

    fun toggleFollow(target: PublicProfileDoc, currentlyFollowing: Boolean) {
        val me = currentProfileOrNull() ?: return
        viewModelScope.launch {
            arenaRepo.toggleFollow(me, target, currentlyFollowing).onSuccess {
                _statusBanner.value = if (currentlyFollowing) "Unfollowed ${target.nickname}" else "Following ${target.nickname}!"
            }
        }
    }

    private fun pickRandomBattleExercise(tier: CalisthenicsLevel): ExerciseEntity {
        val all = filteredExercises.value
        val candidates = all.filter { !it.isWarmUp && it.difficulty.equals(tier.title, ignoreCase = true) }
            .ifEmpty { all.filter { !it.isWarmUp } }
        return if (candidates.isNotEmpty()) {
            candidates[Random.nextInt(candidates.size)]
        } else {
            ExerciseEntity(
                id = "push_up",
                name = "Standard Push-up",
                category = "Push",
                subcategory = "Horizontal Push",
                exerciseType = "REPS",
                difficulty = "Beginner",
                muscles = "Chest, Triceps, Front Delts",
                equipment = "None",
                startingPosition = "High plank shoulder-width hands",
                instructions = "Lower chest toward the floor with tucked elbows, then press to full lockout.",
                breathing = "Inhale down, exhale up",
                commonMistakes = "Sagging hips",
                safetyNotes = "Brace core",
                prerequisites = "Wall push-up",
                progressions = "Diamond push-up",
                easierAlternatives = "Incline push-up",
                recommendedSetsReps = "10 reps",
                cameraAngle = "Side",
                requiredLandmarks = "Shoulders, Elbows, Wrists, Hips",
                animProfile = "push_up",
                isWarmUp = false
            )
        }
    }

    fun startQuickMatch(tier: CalisthenicsLevel) {
        val me = currentProfileOrNull() ?: return
        viewModelScope.launch {
            val ex = pickRandomBattleExercise(tier)
            arenaRepo.findOrCreateQuickMatch(me, tier.id, ex.id, ex.name, 10)
                .onSuccess { room ->
                    _activeRoomCode.value = room.roomCode
                    _statusBanner.value = if (room.status == "JOINED") "Matched in Room ${room.roomCode}!" else "Waiting for player in Room ${room.roomCode}..."
                }
                .onFailure {
                    _statusBanner.value = it.localizedMessage ?: "Could not start Quick Match."
                }
        }
    }

    fun createFriendRoom() {
        val me = currentProfileOrNull() ?: return
        viewModelScope.launch {
            val tier = CalisthenicsLevel.fromId(me.level)
            val ex = pickRandomBattleExercise(tier)
            arenaRepo.createChallengeRoom(me, tier.id, ex.id, ex.name, 10, aiMatch = false)
                .onSuccess { room ->
                    _activeRoomCode.value = room.roomCode
                    _statusBanner.value = "Room ${room.roomCode} created! Share code with a friend."
                }
                .onFailure {
                    _statusBanner.value = it.localizedMessage ?: "Could not create room."
                }
        }
    }

    fun joinRoomByCode(code: String) {
        val me = currentProfileOrNull() ?: return
        viewModelScope.launch {
            arenaRepo.joinChallengeRoom(code, me)
                .onSuccess { room ->
                    _activeRoomCode.value = room.roomCode
                    _statusBanner.value = "Joined Room ${room.roomCode} successfully!"
                }
                .onFailure {
                    _statusBanner.value = it.localizedMessage ?: "Room code not found."
                }
        }
    }

    fun switchRoomToAiRival(roomCode: String) {
        viewModelScope.launch {
            arenaRepo.upgradeWaitingRoomToAiRival(roomCode)
                .onSuccess { _statusBanner.value = "Coach Arjun (AI Rival) joined the battle!" }
        }
    }

    fun challengePlayer(target: PublicProfileDoc) {
        val me = currentProfileOrNull() ?: return
        viewModelScope.launch {
            val tier = CalisthenicsLevel.fromId(target.level)
            val ex = pickRandomBattleExercise(tier)
            arenaRepo.createChallengeRoom(me, tier.id, ex.id, ex.name, 10, aiMatch = false)
                .onSuccess { room ->
                    _activeRoomCode.value = room.roomCode
                    arenaRepo.sendFriendRequest(me, target, "Challenged you in Live Arena! Room Code: ${room.roomCode}")
                    _statusBanner.value = "Challenge Room ${room.roomCode} created for ${target.nickname}!"
                }
        }
    }

    fun publishMultiplayerReps(reps: Int, finished: Boolean = false) {
        val room = activeChallengeRoom.value ?: return
        val isHost = room.hostUid == userId
        viewModelScope.launch {
            arenaRepo.updateRoomReps(
                roomCode = room.roomCode,
                isHost = isHost,
                reps = reps,
                status = if (finished) "FINISHED" else "ACTIVE"
            )
        }
    }

    fun leaveChallengeRoom() {
        _activeRoomCode.value = ""
    }

    fun manualSyncNow() {
        viewModelScope.launch {
            if (isGuestMode) {
                _syncStatus.value = SyncStatus.LOCAL_ONLY
                _statusBanner.value = "Using Local Name-Only mode. Connect Google in Profile Settings for cloud sync."
                return@launch
            }
            if (!isOnline.value) {
                _syncStatus.value = SyncStatus.OFFLINE
                _statusBanner.value = "Device is offline. Changes are saved locally and will sync automatically when online."
                return@launch
            }
            _syncStatus.value = SyncStatus.SYNCING
            val res = cloudSync.syncAllForUser(userId)
            if (res.isSuccess) {
                _lastSyncError.value = null
                _syncStatus.value = SyncStatus.SYNC_COMPLETE
                _statusBanner.value = "Multi-device cloud sync complete!"
                delay(2500L)
                if (isOnline.value && _syncStatus.value == SyncStatus.SYNC_COMPLETE) {
                    _syncStatus.value = SyncStatus.ONLINE
                }
            } else {
                val err = res.exceptionOrNull()?.localizedMessage ?: "Cloud sync error"
                _lastSyncError.value = err
                _syncStatus.value = SyncStatus.ATTENTION
                _statusBanner.value = "Sync needs attention: $err"
            }
        }
    }

    fun banUser(target: PublicProfileDoc, reason: String) {
        viewModelScope.launch {
            arenaRepo.banUser(target, reason)
                .onSuccess {
                    _statusBanner.value = "${target.nickname} (${target.username}) has been banned."
                }
                .onFailure {
                    _statusBanner.value = it.localizedMessage ?: "Failed to ban user."
                }
        }
    }

    fun unbanUser(target: PublicProfileDoc) {
        viewModelScope.launch {
            arenaRepo.unbanUser(target)
                .onSuccess {
                    _statusBanner.value = "${target.nickname} has been unbanned."
                }
                .onFailure {
                    _statusBanner.value = it.localizedMessage ?: "Failed to unban user."
                }
        }
    }

    fun submitBugReport(category: String, description: String) {
        val prof = currentProfileOrNull() ?: return
        viewModelScope.launch {
            if (isGuestMode) {
                _statusBanner.value = "Please sign in with Google in Profile Settings to send bug reports."
                return@launch
            }
            arenaRepo.submitBugReport(prof, category, description)
                .onSuccess {
                    _statusBanner.value = "Bug report sent! Our admin team will review it soon."
                }
                .onFailure {
                    _statusBanner.value = it.localizedMessage ?: "Failed to send bug report."
                }
        }
    }

    fun toggleBugResolved(report: BugReportDoc, adminNote: String = "") {
        viewModelScope.launch {
            val nextResolved = report.status != "RESOLVED"
            arenaRepo.updateBugStatus(report.id, nextResolved, adminNote)
                .onSuccess {
                    _statusBanner.value = if (nextResolved) "Bug marked as Fixed." else "Bug reopened."
                }
                .onFailure {
                    _statusBanner.value = it.localizedMessage ?: "Failed to update bug report."
                }
        }
    }

    suspend fun migrateGuestToGoogle(googleUid: String, googleDisplayName: String) {
        if (!isGuestMode || googleUid.isBlank()) return
        val localProfile = preferencesStore.getLocalProfile(userId) ?: currentProfileOrNull()
        lifestyleDao.migrateLocalUserToGoogle(userId, googleUid)
        if (localProfile != null) {
            val claimedOwnerUid = arenaRepo.fetchAdminClaimOwnerUid()
            val isVerifiedAdmin = claimedOwnerUid != null && claimedOwnerUid == googleUid
            val newShortUid = XpProgressionEngine.generateShortUid(googleUid, isVerifiedAdmin)
            val gPhoto = Firebase.auth.currentUser?.photoUrl?.toString().orEmpty()
            val chosenPhoto = gPhoto.ifBlank { localProfile.photoUrl }
            val migrated = localProfile.copy(
                id = googleUid,
                userId = googleUid,
                shortUid = newShortUid,
                adminRole = isVerifiedAdmin,
                photoUrl = chosenPhoto.take(512),
                nickname = localProfile.nickname.ifBlank { googleDisplayName.ifBlank { "Athlete" } },
                updatedAtClientMs = System.currentTimeMillis()
            )
            if (migrated.usernameLower.isNotBlank()) {
                arenaRepo.claimUsername(migrated.usernameLower, newShortUid)
            }
            preferencesStore.cacheUserProfile(migrated)
            cloudSync.saveUserProfile(migrated)
        }
        preferencesStore.removeLocalProfile(userId)
        preferencesStore.clearActiveLocalUser()
        preferencesStore.setLastActiveUserId(googleUid)
        cloudSync.syncAllForUser(googleUid)
    }

    suspend fun switchLocalName(newName: String): Pair<String, String> {
        val clean = newName.trim().take(40).ifBlank { "Athlete" }
        val newLocalUid = PreferencesStore.buildLocalUserId(clean)
        preferencesStore.setActiveLocalUser(newLocalUid, clean)
        return newLocalUid to clean
    }

    override fun onCleared() {
        super.onCleared()
        voiceNarrator.shutdown()
        meditationSound.stop()
    }

    class Factory(
        private val appContext: Context,
        private val userId: String,
        private val authDisplayName: String
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(appContext.applicationContext, userId, authDisplayName) as T
        }
    }

    companion object {
        private const val TAG = "MainViewModel"
    }
}
